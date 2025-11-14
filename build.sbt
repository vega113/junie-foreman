
ThisBuild / scalaVersion := "3.4.2"
ThisBuild / scalacOptions ++= Seq(
  "-deprecation",
  "-feature",
  "-unchecked",
  "-indent",
  "-new-syntax"
)

lazy val root = (project in file("."))
  .aggregate(core, cli, workers, infra, dashboard)
  .settings(name := "junie-foreman")

lazy val core = project.in(file("foreman-core"))
  .settings(
    libraryDependencies ++= Seq(
      "org.typelevel" %% "cats-effect" % "3.5.4",
      "com.github.pureconfig" %% "pureconfig-yaml" % "0.17.7",
      "com.lihaoyi" %% "ujson" % "4.0.1",
      "io.github.java-diff-utils" % "java-diff-utils" % "4.15"
    )
  )

lazy val cli = project.in(file("foreman-cli"))
  .dependsOn(core, infra, workers, dashboard)
  .settings(
    libraryDependencies ++= Seq(
      "org.typelevel" %% "cats-effect" % "3.5.4",
      "org.typelevel" %% "munit-cats-effect-3" % "1.0.7" % Test
    )
  )

lazy val workers = project.in(file("foreman-workers"))
  .dependsOn(core)
  .settings(libraryDependencies += "org.typelevel" %% "cats-effect" % "3.5.4")

lazy val infra = project.in(file("foreman-infra"))
  .dependsOn(core)
  .settings(libraryDependencies += "org.typelevel" %% "cats-effect" % "3.5.4")

lazy val dashboard = project.in(file("foreman-dashboard"))
  .dependsOn(core)
  .settings(libraryDependencies += "org.typelevel" %% "cats-effect" % "3.5.4")
