addSbtPlugin("org.scalameta" % "sbt-mdoc" % sys.props("plugin.version"))
// sbt-mdoc for sbt 2 is built with a newer Scala 3 than the one sbt runs on
allowUnsafeScalaLibUpgrade := true
