package mdoc.parser

import scala.collection.mutable

object MarkdownPart {
  object syntax {
    private[mdoc] implicit class StringOps(private val x: String) extends AnyVal {
      def isNL: Boolean = x.forall { c => c == '\n' || c == '\r' }
    }

    private[mdoc] implicit class StringBuilderOps(private val x: StringBuilder) extends AnyVal {
      def appendLinesPrefixed(prefix: String, text: String, blankPrefix: String = ""): Unit = {
        text.linesWithSeparators foreach { line =>
          if (line.nonEmpty && !line.isNL && !line.startsWith(prefix)) x.append(prefix)
          else if (blankPrefix.nonEmpty && line.nonEmpty && line.isNL) x.append(blankPrefix)
          x.append(line)
        }
      }
    }
  }
  sealed abstract class State
  object State {
    case class CodeFence(start: Int, backticks: String, info: String, indent: Int) extends State
    case object Text extends State
  }
  class Parser(text: String, settings: ParserSettings) {
    private def newText(start: Int, end: Int): Text = {
      val adaptedEnd = math.max(start, end)
      val part = Text(text.substring(start, adaptedEnd))
      part.posBeg = start
      part.posEnd = adaptedEnd
      part
    }
    private def newCodeFence(
        state: State.CodeFence,
        backtickStart: Int,
        backtickEnd: Int
    ): CodeFence = {
      // tag is characters preceding the code fence in this line
      val tag = newText(state.start, state.start + state.indent)
      val open = newText(state.start, state.start + state.indent + state.backticks.length())
        .dropLinePrefix(state.indent)
      val info = newText(open.posEnd, open.posEnd + state.info.length())
      val adaptedBacktickStart = math.max(0, backtickStart - 1)
      val body = newText(info.posEnd, adaptedBacktickStart).dropLinePrefix(state.indent)
      val close = newText(adaptedBacktickStart, backtickEnd).dropLinePrefix(state.indent)
      val part = CodeFence(open, info, body, close, tag)
      part.posBeg = state.start
      part.posEnd = backtickEnd
      part
    }
    def acceptParts(): List[MarkdownPart] = {
      var state: State = State.Text
      val parts = mutable.ListBuffer.empty[MarkdownPart]
      var curr = 0
      text.linesWithSeparators.foreach { line =>
        val end = curr + line.length()
        state match {
          case State.Text =>
            val start = line.indexOf("```")
            // A blockquote marker is a container prefix, not indentation.
            val blockquoteFence =
              start > 0 && settings.allowCodeFenceBlockquote && {
                val prefix = line.substring(0, start)
                prefix.contains('>') && prefix.forall(c => c == '>' || c.isWhitespace)
              }
            if (start == 0 || (start > 0 && settings.allowCodeFenceIndented) || blockquoteFence) {
              val fence = line.substring(start)
              val backticks = fence.takeWhile(_ == '`')
              val info = fence.substring(backticks.length())
              state = State.CodeFence(curr, backticks, info, indent = start)
            } else {
              parts += newText(curr, end)
            }
          case s: State.CodeFence =>
            val start = line.indexOf(s.backticks)
            // Check only the fence, not a blockquote marker that may precede it.
            if (
              start == s.indent &&
              line.substring(start).forall(ch => ch == '`' || ch.isWhitespace)
            ) {
              parts += newCodeFence(s, curr, end)
              state = State.Text
            }
        }
        curr += line.length()
      }
      state match {
        case s: State.CodeFence =>
          parts += newCodeFence(s, text.length(), text.length())
        case _ =>
      }
      parts.toList
    }
  }
  def parse(text: String, settings: ParserSettings): List[MarkdownPart] = {
    new Parser(text, settings).acceptParts()
  }
}

sealed abstract class MarkdownPart {
  import MarkdownPart.syntax.*

  var posBeg: Int = 0
  var posEnd: Int = -1

  final def renderToString(out: StringBuilder): Unit =
    this match {
      case Text(value) =>
        out.append(value)
      case fence: CodeFence =>
        val indentation =
          if (fence.hasBlankTag || fence.isBlockquote) fence.tag.value
          else " " * fence.indent
        // A blockquote blank line keeps the marker, without its trailing space.
        val blankIndentation =
          if (fence.isBlockquote) indentation.replaceAll("\\s+$", "")
          else ""
        /* mdoc compiles a blockquote fence from a copy in which the marker `>`
         * is a space (see Processor.blockquoteSanitizedInput), and returns the
         * code with that space on each continuation line. Remove up to `indent`
         * leading spaces; appendLinesPrefixed then adds the marker again. The
         * parsed body carries no marker, so only generated code needs this. */
        def withoutMarkerIndent(code: String): String =
          if (!fence.isBlockquote) code
          else
            code.linesWithSeparators.map { line =>
              var i = 0
              while (i < fence.indent && i < line.length && line.charAt(i) == ' ') i += 1
              line.substring(i)
            }.mkString
        fence.newPart match {
          case Some(newPart) =>
            out.appendLinesPrefixed(indentation, withoutMarkerIndent(newPart), blankIndentation)
          case None =>
            fence.tag.renderToString(out)
            fence.openBackticks.renderToString(out)
            fence.newInfo match {
              case None =>
                fence.info.renderToString(out)
              case Some(newInfo) =>
                out.append(newInfo)
                if (!newInfo.endsWith("\n")) {
                  out.append("\n")
                }
            }
            fence.newBody match {
              case None =>
                out.appendLinesPrefixed(indentation, fence.body.value, blankIndentation)
              case Some(newBody) =>
                out.appendLinesPrefixed(indentation, withoutMarkerIndent(newBody), blankIndentation)
            }
            out.appendLinesPrefixed(indentation, fence.closeBackticks.value)
        }
    }
}
final case class Text(value: String) extends MarkdownPart {
  import MarkdownPart.syntax.*

  def dropLinePrefix(indent: Int): Text = {
    if (indent > 0) {
      val updatedValue = value.linesWithSeparators.map { line =>
        // Strip the prefix but never the line separator.
        val contentLen = line.length - line.reverse.takeWhile(c => c == '\n' || c == '\r').length
        line.substring(math.min(indent, contentLen))
      }.mkString
      val updatedText = Text(updatedValue)
      updatedText.posBeg = this.posBeg
      updatedText.posEnd = this.posEnd
      updatedText
    } else this
  }
}

object CodeFence {
  val tag = "scala mdoc"
  val taglen = tag.length
}

final case class CodeFence(
    openBackticks: Text,
    info: Text,
    body: Text,
    closeBackticks: Text,
    tag: Text = Text("")
) extends MarkdownPart {
  var newPart = Option.empty[String]
  var newInfo = Option.empty[String]
  var newBody = Option.empty[String]
  def indent: Int = tag.value.length
  def hasBlankTag: Boolean = tag.value.forall(_.isWhitespace)
  // The tag is a blockquote prefix: `>` and whitespace, with at least one `>`.
  def isBlockquote: Boolean =
    tag.value.contains('>') && tag.value.forall(c => c == '>' || c.isWhitespace)

  def getMdocMode: Option[String] = {
    val infoStr = info.value
    if (!infoStr.startsWith(CodeFence.tag)) None
    else if (infoStr.length == CodeFence.taglen) Some("")
    else {
      val head = infoStr.charAt(CodeFence.taglen)
      if (head == ':') {
        val idxSpace = infoStr.indexWhere(_.isWhitespace, CodeFence.taglen + 1)
        Some(
          if (idxSpace < 0) infoStr.substring(CodeFence.taglen + 1)
          else infoStr.substring(CodeFence.taglen + 1, idxSpace)
        )
      } else {
        if (head.isWhitespace) Some("") else None
      }
    }
  }
}
