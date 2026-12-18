// scalafmt: { maxColumn = 120 }

import sbt.*
import sbt.Keys.*
import sbt.VirtualAxis.PlatformAxis
import sbtmatrixsources.ProjectMatrixRows.*

object Extensions {

  object V {

    val scalameta = "4.17.4"

    val munit = "1.3.6"

    val scalacheck = "1.20.0"

    val pprint = "0.9.6"

    val fansi = "0.5.1"

    val fs2 = "3.13.0"

    val metaconfig = "0.18.8"

  }

  // sbt 1 took projectMatrix from a plugin; sbt 2 has it built in
  type Matrix = sbt.ProjectMatrix

  def scala212 = "2.12.21"
  def scala213 = "2.13.18"
  def scala3 = "3.3.9"
  def scala3LTS = "3.9.1-RC1"
  def scala3next = "3.10.1"
  // Scala 3 versions that are tested, never published: one row each
  def scala3Unpublished = List(scala3LTS, scala3next)
  def scala3Sbt = "3.9.1-RC1"
  def scala2Versions = List(scala212, scala213)
  def allScalaVersions = scala2Versions :+ scala3
  def releasedScalaVersions = allScalaVersions.toSet ++ scala3Unpublished + scala3Sbt

  val isScala212 = Def.setting {
    VersionNumber(scalaVersion.value).matchesSemVer(SemanticSelector("2.12.x"))
  }

  val isScala3 = Def.setting {
    // doesn't work well with >= 3.0.0 for `3.0.0-M1`
    VersionNumber(scalaVersion.value).matchesSemVer(SemanticSelector("<=1.0.0 || >=2.99.0"))
  }

  def unpublished = Def.settings(publish / skip := true)

  // sbt runs a `;`-separated list, and the leading separator is required
  def tasks(ts: Iterable[String]): String = ts.mkString("; ", "; ", "")

  def onEach(task: String, projects: Iterable[Project]): String = tasks(
    projects.map(p => s"${p.id}/$task")
  )

  def onEach(task: String, v: String, jvm: Iterable[Matrix], js: Iterable[Matrix]): String =
    onEach(task, jvm.map(_.jvm(v)) ++ js.map(_.js(v)))

  def srcWithRoot(root: File, dir: String, cfg: String) = root / dir / "src" / cfg

  // `scala-2.13.18`, then every shorter prefix of it
  def scalaVersionDirs(version: String): List[String] = {
    val res = List.newBuilder[String]
    var end = version.length
    while (end > 0) {
      res += s"scala-${version.substring(0, end)}"
      end = version.lastIndexOf('.', end - 1)
    }
    res.result()
  }

  /* `bspEnabled := false` leaves a row out of the BSP workspace, so an IDE does not import it.
   * IntelliJ can't load multiple versions, though, so force 2.13 if `ide.scala` is absent. */
  private val ideScala = {
    val prop = sys.props.getOrElse("ide.scala", "").trim
    if (prop.nonEmpty) Some(prop)
    else if (sys.props.contains("idea.managed")) Some(scala213) // this looks like IntelliJ
    else None
  }

  // this build exposes every platform; one that does not names its own set
  private val defaultPlatforms = Set.empty[String]

  // an empty set is no filter, so every platform
  private val idePlatforms = sys.props.get("ide.platform")
    .fold(defaultPlatforms)(_.split(',').map(_.trim).filter(_.nonEmpty).toSet)

  // only ever disables a row, so it never overrides another setting
  def ideSkip(platform: VirtualAxis.PlatformAxis, version: String): Seq[Setting[?]] = {
    val skip = idePlatforms.nonEmpty && !idePlatforms(platform.value) ||
      version.nonEmpty && ideScala.exists(s => s != version && s != CrossVersion.binaryScalaVersion(version))
    if (skip) Seq(bspEnabled := false) else Nil
  }

  private val allScalaAxes = CrossVersionAxes.abi(allScalaVersions*)

  implicit class MatrixExtensions(private val self: Matrix) extends AnyVal {
    private def rows(platform: PlatformAxis, axes: CrossVersionAxes)(ss: String => Def.SettingsDefinition): Matrix =
      self.addPlatformsBy(platform)(axes)((_, sv) =>
        _.settings(ss(sv.scalaVersion)).settings(ideSkip(platform, sv.scalaVersion)*)
      )

    // projectMatrix names a row after the val it is assigned to, so it arrives as the receiver
    def jvmRows(versions: Iterable[String])(ss: String => Def.SettingsDefinition): Matrix =
      rows(VirtualAxis.jvm, CrossVersionAxes.abi(versions.toSeq*))(ss)

    // one row per published version
    def crossJvm(ss: Def.SettingsDefinition*): Matrix =
      rows(VirtualAxis.jvm, allScalaAxes)(_ => Def.settings(ss*))

    def crossJs(ss: Def.SettingsDefinition*): Matrix =
      rows(VirtualAxis.js, allScalaAxes)(_ => Def.settings(ss*))

    def crossNative(ss: Def.SettingsDefinition*): Matrix =
      rows(VirtualAxis.native, allScalaAxes)(_ => Def.settings(ss*))

    // a Scala 3 row is told apart from the published one by its partial version, and never published
    def jvmScala3Unpublished(ss: String => Def.SettingsDefinition): Matrix = scala3Unpublished
      .foldLeft(self)((m, v) =>
        MatrixExtensions(m).rows(VirtualAxis.jvm, CrossVersionAxes.partial(v))(_ => Def.settings(unpublished, ss(v)))
      )

    // a row per published version, and one per unpublished Scala 3
    def allJvm(ss: Def.SettingsDefinition*): Matrix = self.crossJvm(ss*).jvmScala3Unpublished(_ => Def.settings(ss*))

    // the same rows, where each one is configured from its own version
    def allJvmRows(ss: String => Def.SettingsDefinition): Matrix =
      jvmScala3Unpublished(ss).jvmRows(allScalaVersions)(ss)

    // a row for every platform: JVM with the next Scala, JS and Native
    def crossAll: Matrix = self.allJvm().crossJs().crossNative()

  }

}
