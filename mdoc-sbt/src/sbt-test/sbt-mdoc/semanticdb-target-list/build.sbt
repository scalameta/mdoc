ThisBuild / scalaVersion := "3.3.9"

enablePlugins(MdocPlugin)

scalacOptions ++= Seq("-sourcepath", "${BASE}/a:${CSR_CACHE}/b,${BASE}/c")

TaskKey[Unit]("check") := {
  val file = (Compile / managedResourceDirectories).value.head / "mdoc.properties"
  val props = new java.util.Properties()
  IO.load(props, file)
  val options = props.getProperty("scalacOptions").split("\n").toList
  val sourcepath = options(options.indexOf("-sourcepath") + 1)
  assert(!sourcepath.contains("${"), s"unresolved path in $sourcepath")
  assert(sourcepath.startsWith(baseDirectory.value.toString + "/a:"), s"unexpected $sourcepath")
}
