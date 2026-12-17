ThisBuild / scalaVersion := "3.3.9"

enablePlugins(MdocPlugin)

semanticdbEnabled := true

TaskKey[Unit]("check") := {
  val leaked = baseDirectory.value / "${OUT}"
  assert(!leaked.exists, s"$leaked exists")
}
