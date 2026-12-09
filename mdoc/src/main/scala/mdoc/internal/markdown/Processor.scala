package mdoc.internal.markdown

import scala.meta.*
import mdoc.PostModifierContext
import mdoc.PostProcessContext
import mdoc.PreModifierContext
import scala.meta.dialects.{Scala213, Scala3}
import scala.util.control.NonFatal
import mdoc.internal.cli.Context
import mdoc.internal.document.MdocExceptions
import mdoc.internal.document.Printing
import mdoc.internal.markdown.Modifier.*
import mdoc.internal.pos.PositionSyntax.*
import scala.meta.io.RelativePath
import coursierapi.error.CoursierError
import coursierapi.error.MultipleResolutionError
import scala.meta.io.AbsolutePath
import scala.meta.parsers.Parsed
import mdoc.internal.BuildInfo
import mdoc.parser.CodeFence

object MdocDialect {

  def parse(path: AbsolutePath): Parsed[Source] = {
    (Input.VirtualFile(path.toString, path.readText), scala).parse[Source]
  }

  val scala =
    if (BuildInfo.scalaBinaryVersion.startsWith("3"))
      Scala3.withAllowToplevelTerms(true)
    else Scala213.withAllowToplevelTerms(true)
}

class Processor(implicit ctx: Context) {

  def processDocument(doc: MarkdownFile): MarkdownFile = {
    val docInput = doc.input
    val (scalaInputs, customInputs, preInputs) = collectFenceInputs(doc)
    val filename = docInput.toFilename(ctx.settings)
    val inputFile = doc.file.relpath
    customInputs.foreach { block => processStringInput(doc, block) }
    preInputs.foreach { block => processPreInput(doc, block) }
    if (scalaInputs.nonEmpty) {
      processScalaInputs(doc, scalaInputs, inputFile, filename)
    }
    if (preInputs.nonEmpty) {
      val post = new PostProcessContext(ctx.reporter, doc.file, ctx.settings)
      ctx.settings.preModifiers.foreach { pre =>
        runModifier(
          pre.name,
          () => {
            appendChild(doc, pre.postProcess(post))
          }
        )
      }
    }
    doc
  }

  def runModifier(name: String, fn: () => Unit): Unit = {
    try {
      fn()
    } catch {
      case NonFatal(e) =>
        ctx.reporter.error(new ModifierException(name, e))
    }
  }

  def processPreInput(doc: MarkdownFile, custom: PreFenceInput): Unit = {
    val PreFenceInput(block: CodeFence, input, Pre(mod, info)) = custom
    try {
      val inputFile = doc.file.relpath
      val preCtx = new PreModifierContext(
        info,
        block.info,
        input,
        ctx.reporter,
        doc.file,
        ctx.settings
      )
      val out = mod.process(preCtx)
      replaceNodeWithText(doc, block, out)
    } catch {
      case NonFatal(e) =>
        val pos = Position.Range(input, 0, input.chars.length)
        MdocExceptions.trimStacktrace(e)
        val exception = new ModifierException(mod.name, e)
        ctx.reporter.error(pos, exception)
    }
  }

  def processStringInput(doc: MarkdownFile, custom: StringFenceInput): Unit = {
    val StringFenceInput(block, input, Str(mod, info)) = custom
    try {
      val newText = mod.process(info, input, ctx.reporter)
      replaceNodeWithText(doc, block, newText)
    } catch {
      case NonFatal(e) =>
        val pos = Position.Range(input, 0, input.chars.length)
        MdocExceptions.trimStacktrace(e)
        val exception = new ModifierException(mod.name, e)
        ctx.reporter.error(pos, exception)
    }
  }

  def processScalaInputs(
      doc: MarkdownFile,
      inputs: List[ScalaFenceInput],
      relpath: RelativePath,
      filename: String
  ): Unit = {
    val sectionInputs = inputs.map { case ScalaFenceInput(_, input, mod) =>
      (input, MdocDialect.scala).parse[Source] match {
        case parsers.Parsed.Success(source) =>
          SectionInput(input, ParsedSource(source), mod)
        case parsers.Parsed.Error(pos, msg, _) =>
          ctx.reporter.error(pos.toUnslicedPosition, msg)
          SectionInput(input, ParsedSource.empty, mod)
      }
    }
    val instrumented = Instrumenter.instrument(doc.file, sectionInputs, ctx.settings, ctx.reporter)

    if (ctx.reporter.hasErrors) {
      return
    }
    if (ctx.settings.verbose) {
      ctx.reporter.info(s"Instrumented $filename")
      ctx.reporter.println(instrumented.source)
    }
    val compiler =
      try {
        ctx.compiler(instrumented)
      } catch {
        case e: CoursierError =>
          handleCoursierError(instrumented, e)
          ctx.compiler
      }
    processScalaInputs(
      doc,
      inputs,
      relpath,
      filename,
      sectionInputs,
      instrumented,
      compiler
    )
  }
  def handleCoursierError(instrumented: Instrumented, e: CoursierError): Unit = {
    e match {
      case m: MultipleResolutionError =>
        m.getErrors().asScala.foreach(simpleError => handleCoursierError(instrumented, simpleError))
      case _ =>
        val pos = instrumented.positionedDependencies
          .collectFirst {
            case dep if e.getMessage().contains(dep.syntax) =>
              dep.pos
          }
          .orElse(instrumented.dependencyImports.headOption.map(_.pos))
          .getOrElse(Position.None)
        ctx.reporter.error(pos, e.getMessage())
    }
  }

  def processScalaInputs(
      doc: MarkdownFile,
      inputs: List[ScalaFenceInput],
      relpath: RelativePath,
      filename: String,
      sectionInputs: List[SectionInput],
      instrumented: Instrumented,
      markdownCompiler: MarkdownCompiler
  ): Unit = {
    val rendered = MarkdownBuilder.buildDocument(
      markdownCompiler,
      ctx.reporter,
      sectionInputs,
      instrumented,
      filename
    )
    rendered.sections.zip(inputs).foreach { case (section, ScalaFenceInput(block, _, mod)) =>
      block.newInfo = Some(removeMdocDirective(block.info.value))
      def defaultRender: String =
        Renderer.renderEvaluatedSection(
          rendered,
          section,
          ctx.reporter,
          ctx.settings.variablePrinter,
          markdownCompiler
        )
      mod match {
        case Modifier.Post(modifier, info) =>
          val variables = for {
            (stat, i) <- section.section.statements.zipWithIndex
            n = section.section.statements.length
            (binder, j) <- stat.binders.zipWithIndex
            m = stat.binders.length
          } yield {
            new mdoc.Variable(
              binder.name,
              Printing.typeString(binder.tpe),
              binder.value,
              binder.pos.toMeta(section),
              j,
              n,
              i,
              m,
              section.mod
            )
          }
          val postCtx = new PostModifierContext(
            info,
            section.input,
            defaultRender,
            variables,
            ctx.reporter,
            doc.file,
            ctx.settings
          )
          val postRender = modifier.process(postCtx)
          replaceNodeWithText(doc, block, postRender)
        case m: Modifier.Builtin =>
          if (m.isPassthrough) {
            replaceNodeWithText(doc, block, section.out)
          } else if (m.isInvisible) {
            replaceNodeWithText(doc, block, "")
          } else if (m.isCrash) {
            val stacktrace =
              Renderer.renderCrashSection(section, ctx.reporter, rendered.edit)
            replaceNodeWithText(doc, block, stacktrace)
          } else if (m.isSilent) {
            () // Do nothing
          } else {
            block.newBody = Some(defaultRender)
          }
        case c: Modifier.Str =>
          throw new IllegalArgumentException(c.toString)
        case c: Modifier.Pre =>
          val preCtx = new PreModifierContext(
            c.info,
            block.info,
            section.input,
            ctx.reporter,
            doc.file,
            ctx.settings
          )
          val out =
            try c.mod.process(preCtx)
            catch {
              case NonFatal(e) =>
                ctx.reporter.error(e)
                e.getMessage
            }
          replaceNodeWithText(doc, block, out)
      }
    }
  }

  def appendChild(doc: MarkdownFile, text: String): Unit = {
    if (text.nonEmpty) {
      doc.appendText(text)
    }
  }

  def replaceNodeWithText(doc: MarkdownFile, toReplace: CodeFence, text: String): Unit = {
    toReplace.newPart = Some(text)
  }

  /* The input that a fence is sliced from for compilation. A fence in a
   * blockquote carries the `> ` marker on every line. The parser removes it
   * from CodeFence.body, but Input.Slice reads the original text, so the marker
   * would reach the Scala compiler. Replace the marker `>` with a space inside
   * blockquote-fence bodies. The copy keeps the length and the path of the
   * original, so Input.Slice and toUnslicedPosition still map error positions,
   * and a leading space is valid Scala. Only the marker columns change, so a `>`
   * that a line uses as a Scala operator stays. doc.input is left as it is, so
   * the output keeps the marker. */
  private def blockquoteCompileInput(doc: MarkdownFile): Input = {
    val text = doc.input.text
    val chars = text.toCharArray
    var changed = false
    doc.parts.foreach {
      case fence: CodeFence if fence.isBlockquote =>
        val indent = fence.indent
        var i = fence.body.posBeg
        val end = math.min(fence.body.posEnd, chars.length)
        var col = 0
        while (i < end) {
          val c = chars(i)
          if (c == '\n' || c == '\r') col = 0
          else {
            if (col < indent && c == '>') {
              chars(i) = ' '
              changed = true
            }
            col += 1
          }
          i += 1
        }
      case _ =>
    }
    if (!changed) doc.input
    else
      doc.input match {
        case Input.VirtualFile(path, _) => Input.VirtualFile(path, new String(chars))
        case _ => Input.String(new String(chars))
      }
  }

  def collectFenceInputs(
      doc: MarkdownFile
  ): (List[ScalaFenceInput], List[StringFenceInput], List[PreFenceInput]) = {
    val InterestingCodeFence = new FenceInput(ctx, blockquoteCompileInput(doc))
    val inputs = List.newBuilder[ScalaFenceInput]
    val strings = List.newBuilder[StringFenceInput]
    val pres = List.newBuilder[PreFenceInput]
    doc.parts.foreach {
      case InterestingCodeFence(input) =>
        input.mod match {
          case string: Str =>
            strings += StringFenceInput(input.block, input.input, string)
          case pre: Pre =>
            pres += PreFenceInput(input.block, input.input, pre)
          case _ =>
            inputs += input
        }
      case _ =>
    }
    (inputs.result(), strings.result(), pres.result())
  }

  private def removeMdocDirective(blockInfo: String): String =
    blockInfo.replaceAll("""\s+mdoc(:\S+)?""", "")
}
