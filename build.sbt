// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
// The Scala client of the Exponential content REST API: Scala 3 (3.3 LTS) and 2.13, published to Maven Central as
// earth.exponential:exponentialcms-client-scala_3 and _2.13. The version is the one in VERSION.

val scala3 = "3.3.8"
val scala213 = "2.13.18"

ThisBuild / organization := "earth.exponential"
ThisBuild / organizationName := "7x (se7enx.com)"
ThisBuild / organizationHomepage := Some(url("https://se7enx.com"))
ThisBuild / version := IO.read(file("VERSION")).trim
ThisBuild / scalaVersion := scala3
ThisBuild / crossScalaVersions := Seq(scala3, scala213)
ThisBuild / homepage := Some(url("https://github.com/se7enxweb/exponentialcms-client-scala"))
ThisBuild / licenses := List(
  "MIT" -> url("https://spdx.org/licenses/MIT.html"),
  "LGPL-2.1-or-later" -> url("https://spdx.org/licenses/LGPL-2.1-or-later.html"),
  "GPL-2.0-or-later" -> url("https://spdx.org/licenses/GPL-2.0-or-later.html")
)
ThisBuild / scmInfo := Some(
  ScmInfo(
    url("https://github.com/se7enxweb/exponentialcms-client-scala"),
    "scm:git:https://github.com/se7enxweb/exponentialcms-client-scala.git"
  )
)
ThisBuild / developers := List(
  Developer("se7enxweb", "7x (se7enx.com)", "info@se7enx.com", url("https://se7enx.com"))
)
ThisBuild / versionScheme := Some("early-semver")

// Maven Central through the Central Portal (sbt 1.11): publishSigned stages, sonaRelease uploads and releases.
ThisBuild / publishTo := {
  if (isSnapshot.value) Some("central-snapshots" at "https://central.sonatype.com/repository/maven-snapshots/")
  else localStaging.value
}
ThisBuild / credentials ++= (for {
  user <- sys.env.get("SONATYPE_USERNAME").filter(_.nonEmpty)
  password <- sys.env.get("SONATYPE_PASSWORD").filter(_.nonEmpty)
} yield Credentials("Sonatype Nexus Repository Manager", "central.sonatype.com", user, password)).toList
ThisBuild / sonaDeploymentName := s"exponentialcms-client-scala-${version.value}"

lazy val root = (project in file("."))
  .settings(
    name := "exponentialcms-client-scala",
    description := "The Scala client of the Exponential CMS content REST API, generated from the kernel's headless " +
      "contract (OpenAPI 3.1): sttp client4 with circe, Either errors with RFC 9457 problem details, ETags.",
    libraryDependencies ++= Seq(
      "com.softwaremill.sttp.client4" %% "core" % "4.0.27",
      "io.circe" %% "circe-core" % "0.14.15",
      "io.circe" %% "circe-parser" % "0.14.15",
      "org.scalameta" %% "munit" % "1.2.1" % Test
    ),
    scalacOptions ++= Seq("-deprecation", "-feature", "-unchecked", "-encoding", "utf8") ++
      (CrossVersion.partialBinaryVersion(scalaVersion.value) match {
        case Some((2, _)) => Seq("-Wunused:imports", "-Werror")
        case _            => Seq("-Wunused:imports", "-Werror")
      }),
    Compile / doc / scalacOptions := Seq("-no-link-warnings").filter(_ => scalaBinaryVersion.value == "2.13"),
    Test / parallelExecution := false,
    pomIncludeRepository := { _ => false },
    Compile / packageBin / packageOptions += Package.ManifestAttributes(
      "Automatic-Module-Name" -> "earth.exponential.cms"
    )
  )
