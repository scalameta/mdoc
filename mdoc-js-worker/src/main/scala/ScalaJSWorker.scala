package mdoc.js.worker;

import mdoc.js.interfaces._
import java.nio.file.Path
import org.scalajs.ir
import org.scalajs.linker.MemOutputDirectory
import scala.concurrent.ExecutionContext.Implicits.global
import org.scalajs.linker.StandardImpl
import org.scalajs.linker.interface.StandardConfig
import org.scalajs.linker.interface.ModuleKind
import ModuleType._
import org.scalajs.linker.PathIRContainer
import org.scalajs.linker.interface.IRFile
import scala.annotation.nowarn
import scala.concurrent.Await
import scala.concurrent.duration.Duration
import java.{util => ju}
import org.scalajs.logging.Logger
import org.scalajs.logging.Level
import org.scalajs.linker.standard.MemIRFileImpl
import org.scalajs.linker.interface.Semantics
import com.armanbilge.sjsimportmap.ImportMappedIRFile

class ScalaJSWorker(
    config: ScalajsConfig,
    logger: Logger
) extends ScalajsWorkerApi {
  case class IFile(mem: IRFile) extends ScalajsWorkerApi.IRFile

  // Scala.js deprecated the Closure Compiler without a replacement; the option still works
  @nowarn("msg=Closure Compiler")
  val linker = {
    val cfg =
      StandardConfig()
        .withSemantics {
          if (config.fullOpt) Semantics.Defaults.optimized
          else Semantics.Defaults
        }
        .withBatchMode(config.batchMode)
        .withClosureCompilerIfAvailable(config.closureCompiler)
        .withSourceMap(config.sourceMap)
        .withModuleKind {
          config.moduleType match {
            case NoModule => ModuleKind.NoModule
            case ESModule => ModuleKind.ESModule
            case CommonJSModule => ModuleKind.CommonJSModule
          }
        }
    StandardImpl.clearableLinker(cfg)
  }

  def esModuleRemapFunction: String => String = {
    val entries = config.importMap.entrySet.toArray(Array.empty[ju.Map.Entry[String, String]])
    in => entries.foldRight(in)((entry, out) => out.replace(entry.getKey, entry.getValue))
  }

  val remapImportsInIRFile: IRFile => IRFile =
    if (config.importMap.isEmpty) identity
    else ImportMappedIRFile.fromIRFile(_)(esModuleRemapFunction)

  var cachedFiles = Seq.empty[org.scalajs.linker.interface.IRFile]

  val cache = StandardImpl.irFileCache().newCache

  override def cache(x: Array[Path]): Unit =
    cachedFiles = Await.result(
      PathIRContainer
        .fromClasspath(x.toSeq)
        .map(_._1)
        .flatMap(cache.cached),
      Duration.Inf
    )

  override def link(
      in: Array[ScalajsWorkerApi.IRFile]
  ): ju.Map[String, Array[Byte]] = {
    val mem = MemOutputDirectory()
    val report = Await.result(
      linker.link(
        (
          cachedFiles.toSeq ++
            in.toSeq
              .collect { case IFile(o) =>
                o
              }
        ).map { remapImportsInIRFile },
        Seq.empty,
        mem,
        logger
      ),
      Duration.Inf
    )

    val javaMap: ju.Map[String, Array[Byte]] = new ju.HashMap[String, Array[Byte]]

    report.publicModules.foreach { m =>
      // moduleFileName needs a Scala.js 1.23 linker; jsFileName also works with older linkers
      @nowarn("cat=deprecation&msg=jsFileName")
      val fileName = m.jsFileName
      mem.content(fileName).foreach { content =>
        javaMap.put(fileName, content)
      }
    }

    javaMap
  }

  override def inMemory(path: String, contents: Array[Byte]): ScalajsWorkerApi.IRFile = IFile(
    new MemIRFileImpl(path, ir.Version.Unversioned, contents)
  )

}
