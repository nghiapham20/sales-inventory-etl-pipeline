
// The simplest possible sbt build file is just one line:

scalaVersion := "2.12.18"


name := "hello-world"
organization := "ch.epfl.scala"
version := "1.0"

name := "sparketl"
//organization := "com.example.etl"


addSbtPlugin("com.eed3si9n" % "sbt-assembly" % "1.2.0")

//Compile / mainClass := Some("com.example.etl.Ingestion")

//Compile / mainClass := Some("Ingestion")

ThisBuild / evictionErrorLevel := Level.Warn

libraryDependencies ++= Seq(
	"org.apache.logging.log4j" % "log4j-api" % "2.17.0",
	"org.apache.logging.log4j" % "log4j-core" % "2.17.0",
	"org.apache.spark" %% "spark-core" % "3.3.0",
	"org.apache.spark" %% "spark-sql" % "3.3.0",

	"com.google.code.gson" % "gson" % "2.8.9"

)

//Assembly settings
assembly / assemblyMergeStrategy := {
  case PathList("META-INF", _ @ _*) => MergeStrategy.discard
  case x if x.matches(".*FastHashMap.*.class") => MergeStrategy.first
  case x if x.matches("FastHashMap.class") => MergeStrategy.first
  case x if x.matches("package-info.class") => MergeStrategy.first
  case x if x.matches("Inject.class") => MergeStrategy.first
  case x if x.matches("UnusedStubClass.class") => MergeStrategy.first
  case x if x.matches("Named.class") => MergeStrategy.first
  case x if x.matches("Provider.class") => MergeStrategy.first
  case x if x.matches("Scope.class") => MergeStrategy.first
  case x if x.matches("Qualifier.class") => MergeStrategy.first
  case x if x.matches("ArrayStack.class") => MergeStrategy.first
  case x if x.matches("BufferUnderflowException.class") => MergeStrategy.first
  case x if x.matches("Invocation.class") => MergeStrategy.first
  case x if x.matches("Interceptor.class") => MergeStrategy.first
  case x if x.matches("Singleton.class") => MergeStrategy.first
  case x if x.matches("Advice.class") => MergeStrategy.first
  case x if x.matches("AspectException.class") => MergeStrategy.first
  case x if x.matches("Joinpoint.class") => MergeStrategy.first
  case x if x.matches("Buffer.class") => MergeStrategy.first
  case x if x.matches("NoOpLog.class") => MergeStrategy.first
  case x if x.matches("AuthenticationType.class") => MergeStrategy.first
  case x if x.matches("module-info.class") => MergeStrategy.first
  case x if x.matches("Log.class") => MergeStrategy.first
  case x if x.matches("LogConfigurationException.class") => MergeStrategy.first
  case x if x.matches("LogFactory.class") => MergeStrategy.first
  case x if x.matches("SimpleLog.class") => MergeStrategy.first
  case x if x.matches("SimpleLog$1.class") => MergeStrategy.first
  case _ => MergeStrategy.first // fallback
}

lazy val utils = (project in file("."))
	.settings(
		assembly / assemblyJarName := "sparketl.jar"
	)

// Here, `libraryDependencies` is a set of dependencies, and by using `+=`,
// we're adding the scala-parser-combinators dependency to the set of dependencies
// that sbt will go and fetch when it starts up.
// Now, in any Scala file, you can import classes, objects, etc., from
// scala-parser-combinators with a regular import.

// TIP: To find the "dependency" that you need to add to the
// `libraryDependencies` set, which in the above example looks like this:

// "org.scala-lang.modules" %% "scala-parser-combinators" % "2.3.0"

// You can use Scaladex, an index of all known published Scala libraries. There,
// after you find the library you want, you can just copy/paste the dependency
// information that you need into your build file. For example, on the
// scala/scala-parser-combinators Scaladex page,
// https://index.scala-lang.org/scala/scala-parser-combinators, you can copy/paste
// the sbt dependency from the sbt box on the right-hand side of the screen.

// IMPORTANT NOTE: while build files look _kind of_ like regular Scala, it's
// important to note that syntax in *.sbt files doesn't always behave like
// regular Scala. For example, notice in this build file that it's not required
// to put our settings into an enclosing object or class. Always remember that
// sbt is a bit different, semantically, than vanilla Scala.

// ============================================================================

// Most moderately interesting Scala projects don't make use of the very simple
// build file style (called "bare style") used in this build.sbt file. Most
// intermediate Scala projects make use of so-called "multi-project" builds. A
// multi-project build makes it possible to have different folders which sbt can
// be configured differently for. That is, you may wish to have different
// dependencies or different testing frameworks defined for different parts of
// your codebase. Multi-project builds make this possible.

// Here's a quick glimpse of what a multi-project build looks like for this
// build, with only one "subproject" defined, called `root`:

// lazy val root = (project in file(".")).
//   settings(
//     inThisBuild(List(
//       organization := "ch.epfl.scala",
//       scalaVersion := "2.13.12"
//     )),
//     name := "hello-world"
//   )

// To learn more about multi-project builds, head over to the official sbt
// documentation at http://www.scala-sbt.org/documentation.html

