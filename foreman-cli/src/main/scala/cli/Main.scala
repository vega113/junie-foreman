package cli

import cats.effect.*
import cats.syntax.all.*
import core.config.JunieConfigLoader
import core.engine.LiveForemanEngine
import infra.checks.LiveCheckRunner
import infra.git.LiveGitService
import workers.JunieWorkerProvider

object Main extends IOApp:
  def run(args: List[String]): IO[ExitCode] =
    for
      config <- JunieConfigLoader.load()
      workerProvider <- JunieWorkerProvider.make
      git <- LiveGitService.make
      engine = new LiveForemanEngine(config, workerProvider, git, LiveCheckRunner)
      _ <- parseCommand(args) match
        case Some(command) => executeCommand(engine, command)
        case None => printUsage(args)
    yield ExitCode.Success

  private def parseCommand(args: List[String]): Option[Command] =
    args match
      case command :: taskId :: Nil =>
        command.toLowerCase match
          case "plan"     => Some(Command.Plan(taskId))
          case "run"      => Some(Command.Run(taskId))
          case "continue" => Some(Command.Continue(taskId))
          case "status"   => Some(Command.Status(taskId))
          case _          => None
      case _ => None

  private def executeCommand(engine: LiveForemanEngine, command: Command): IO[Unit] =
    command match
      case Command.Plan(taskId)     => engine.planTask(taskId).void
      case Command.Run(taskId)      => engine.runTask(taskId)
      case Command.Continue(taskId) => engine.continueTask(taskId)
      case Command.Status(taskId)   => engine.showStatus(taskId)

  private def printUsage(args: List[String]): IO[Unit] =
    IO.println(
      s"""|Usage: junie-foreman <command> <task-id>
          |Commands: plan, run, continue, status
          |Received: ${args.mkString(" ")}
          |""".stripMargin
    )

  private enum Command:
    case Plan(taskId: String)
    case Run(taskId: String)
    case Continue(taskId: String)
    case Status(taskId: String)
