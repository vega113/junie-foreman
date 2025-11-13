package infra.checks

import cats.effect.*
import core.checks.CheckRunner
import core.logs.Logger
import scala.collection.mutable.ListBuffer
import scala.sys.process.*

object LiveCheckRunner extends CheckRunner:
  def runAll(commands: List[String]): IO[Boolean] =
    commands.foldLeft(IO.pure(true)) { (acc, cmd) =>
      acc.flatMap {
        case false => IO.pure(false)
        case true  => runCommand(cmd)
      }
    }

  private def runCommand(cmd: String): IO[Boolean] =
    if cmd.trim.isEmpty then IO.pure(true)
    else
      for
        _ <- Logger.log(s"[CheckRunner] Executing: $cmd")
        (code, output) <- captureCommand(cmd)
        _ <- if output.nonEmpty then Logger.log(output) else IO.unit
        _ <- Logger.log(s"[CheckRunner] Exit code: $code")
      yield code == 0

  private def captureCommand(cmd: String): IO[(Int, String)] =
    IO.blocking {
      val output = ListBuffer[String]()
      val logger = ProcessLogger(output += _, output += _)
      val exitCode = Process(Seq("bash", "-lc", cmd)).!(logger)
      (exitCode, output.mkString("\n").trim)
    }.handleError { case err => (-1, err.getMessage) }
