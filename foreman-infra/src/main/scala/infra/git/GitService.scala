package infra.git

import cats.effect.*
import core.git.GitService
import core.logs.Logger
import scala.sys.process.*
import scala.collection.mutable.ListBuffer

object DummyGit extends GitService:
  def createBranch(n: String): IO[Unit] = Logger.log(s"Git disabled: skipping branch creation for $n")
  def commitAll(msg: String): IO[Unit] = Logger.log(s"Git disabled: skipping commit ($msg)")

object LiveGitService:
  def make: IO[GitService] =
    detectRepo.flatMap {
      case true  => IO.pure(new LiveGitService())
      case false => Logger.log("Git repo not detected, disabling git operations.") *> IO.pure(DummyGit)
    }

  private def detectRepo: IO[Boolean] =
    runGitCommand(Seq("rev-parse", "--is-inside-work-tree"))
      .map { case (code, _) => code == 0 }
      .handleError(_ => false)

  private def runGitCommand(args: Seq[String]): IO[(Int, String)] =
    IO.blocking {
      val output = ListBuffer[String]()
      val logger = ProcessLogger(output += _, output += _)
      val exitCode = Process("git" +: args).!(logger)
      (exitCode, output.mkString("\n").trim)
    }

  private[git] def runCommand(args: Seq[String]): IO[(Int, String)] =
    runGitCommand(args).handleError { case err =>
      (-1, err.getMessage)
    }

  private[git] def sanitizeMessage(message: String): String =
    message.replace("\n", " ").replace("\r", " ").trim

class LiveGitService() extends GitService:
  def createBranch(name: String): IO[Unit] =
    runCommand(Seq("checkout", "-B", name), s"checkout -B $name")

  def commitAll(message: String): IO[Unit] =
    for
      _ <- runCommand(Seq("add", "--all"), "add --all")
      staged <- hasStagedChanges
      _ <-
        if staged then runCommand(Seq("commit", "-m", sanitize(message)), s"commit -m $message")
        else Logger.log("Git: no changes to commit")
    yield ()

  private def sanitize(msg: String): String =
    LiveGitService.sanitizeMessage(msg)

  private def hasStagedChanges: IO[Boolean] =
    LiveGitService.runCommand(Seq("status", "--porcelain")).map {
      case (0, output) => output.nonEmpty
      case _            => true // assume changes if status command fails
    }

  private def runCommand(args: Seq[String], description: String): IO[Unit] =
    LiveGitService.runCommand(args).flatMap {
      case (0, output) if output.nonEmpty =>
        Logger.log(s"Git $description succeeded:\n$output")
      case (0, _) =>
        IO.unit
      case (code, output) =>
        Logger.log(s"Git $description failed ($code): ${if output.isEmpty then "no output" else output}") *>
          IO.raiseError(new RuntimeException(s"Git command failed: $description (${code})"))
    }
