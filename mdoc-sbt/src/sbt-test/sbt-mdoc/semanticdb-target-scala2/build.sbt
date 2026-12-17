ThisBuild / scalaVersion := "2.13.18"

enablePlugins(MdocPlugin)

semanticdbEnabled := true

TaskKey[Unit]("check") := {
  val leaked = baseDirectory.value / "${OUT}"
  assert(!leaked.exists, s"$leaked exists")
}
