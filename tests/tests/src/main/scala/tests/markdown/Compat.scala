package tests.markdown

import tests.BuildInfo

object Compat {
  sealed trait ScalaVersion
  case object Scala2 extends ScalaVersion
  case object Scala211 extends ScalaVersion
  case object Scala212 extends ScalaVersion
  case object Scala213 extends ScalaVersion
  case object Scala3 extends ScalaVersion
  case object Scala37 extends ScalaVersion
  case object Scala38 extends ScalaVersion
  case object Scala39 extends ScalaVersion
  case object ScalaNext extends ScalaVersion
  case class Full(ver: String) extends ScalaVersion
  case object All extends ScalaVersion

  private def isCurrent(ver: ScalaVersion): Boolean = {
    val full = BuildInfo.scalaVersion
    val binary = BuildInfo.scalaBinaryVersion

    ver match {
      case Scala2 => binary.startsWith("2.")
      case Scala211 => full.startsWith("2.11")
      case Scala212 => full.startsWith("2.12")
      case Scala213 => full.startsWith("2.13")
      case Scala37 => full.startsWith("3.7")
      case Scala38 => full.startsWith("3.8")
      case Scala39 => full.startsWith("3.9")
      case ScalaNext => binary == "3" && full.split("\\.").drop(1).head.toInt >= 8
      case Scala3 => full.startsWith("3.0") || binary == "3"
      case Full(v) => v == full
      case All => true
    }
  }

  // a Map past four entries has no order, so the most specific key that matches wins
  private def specificity(ver: ScalaVersion): Int = ver match {
    case Full(_) => 0
    case Scala211 | Scala212 | Scala213 | Scala37 | Scala38 | Scala39 => 1
    case ScalaNext => 2
    case Scala2 | Scala3 => 3
    case All => 4
  }

  private def binary: ScalaVersion = {
    BuildInfo.scalaBinaryVersion match {
      case "2.11" => Scala211
      case "2.12" => Scala212
      case "2.13" => Scala213
      case "3" => Scala3
      case s if s.startsWith("3.0") => Scala3
    }
  }

  def isScala212: Boolean = BuildInfo.scalaVersion.startsWith("2.12")
  def isScala3: Boolean =
    BuildInfo.scalaVersion.startsWith("3.0") || BuildInfo.scalaBinaryVersion == "3"

  def postProcess(default: String, compat: Map[ScalaVersion, String => String]): String = {
    val processor = compat
      .get(Full(BuildInfo.scalaVersion))
      .orElse(compat.get(binary))
      .orElse(compat.get(All))
    processor match {
      case None => default
      case Some(fn) => fn(default)
    }
  }

  def apply(
      default: String,
      compat: Map[ScalaVersion, String],
      postProcess: Map[ScalaVersion, String => String] = Map.empty
  ): String = {
    val result = compat.toList
      .filter { case (key, _) => isCurrent(key) }
      .sortBy { case (key, _) => specificity(key) }
      .headOption
      .map(_._2)
      .orElse(compat.get(All))
      .getOrElse(
        if (isCurrent(Scala211))
          default
            .replace("Predef.scala:288", "Predef.scala:230")
        else if (isCurrent(Scala212))
          default
            .replace("package.scala:219", "package.scala:220")
        else if (isCurrent(Scala213))
          default
            .replace("<init>", "<clinit>")
            .replace("Predef.scala:288", "Predef.scala:347")
        else if (isCurrent(Scala3))
          default
            .replace("<init>", "<clinit>")
            .replace("Predef.scala:288", "Predef.scala:345")
        else
          default
      )
    this.postProcess(result, postProcess)
  }
}
