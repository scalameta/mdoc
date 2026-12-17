addSbtPlugin("com.eed3si9n" % "sbt-buildinfo" % "0.14.0")

addSbtPlugin("com.github.sbt" % "sbt-ci-release" % "1.12.1")

addSbtPlugin("com.github.sbt" % "sbt-matrix-sources" % "0.2.1")

addSbtPlugin("org.scala-js" % "sbt-scalajs" % "1.23.0")

addSbtPlugin("org.scala-native" % "sbt-scala-native" % "0.5.13")

/* silence the deprecation of watchSources in build.sbt; watchTriggers would replace the
 * watched sources of `~`, not extend them. @nowarn misses a warning inside sbt's macros. */
scalacOptions += "-Wconf:msg=watchSources is deprecated:s"

// the meta-build compiles the plugin's sources, whose own row enables implicit conversions
scalacOptions ++= List("-language:implicitConversions", "-Werror")

libraryDependencies ++= List(
  "org.jsoup" % "jsoup" % "1.23.2"
)
Compile / unmanagedSourceDirectories ++= {
  val dir = (ThisBuild / baseDirectory).value.getParentFile / "mdoc-sbt" / "src" / "main"
  // the meta-build is Scala 2 on sbt 1 and Scala 3 on sbt 2, and the plugin
  // keeps a compat shim for each
  val variant = if (scalaBinaryVersion.value == "3") "scala-3" else "scala-2"
  Seq(dir / "scala", dir / variant)
}

// the plugin's sources sit outside this build's base, and Scala 3 writes the SemanticDB of a source
// outside -sourceroot next to the source itself, so the root is the repository, which holds both
scalacOptions ++= {
  if (scalaBinaryVersion.value == "3")
    Seq("-sourceroot", (ThisBuild / baseDirectory).value.getParentFile.toString)
  else Nil
}
