package cli

import cats.effect.*
import cats.syntax.all.*
import core.config.JunieConfigLoader
import core.engine.{ForemanEngine, LiveForemanEngine}
import infra.checks.LiveCheckRunner
import infra.git.LiveGitService
import workers.JunieWorkerProvider

object Main extends IOApp:
  def run(args: List[String]): IO[ExitCode] =
    runWithRuntime(args, CliRuntime.live)

  private[cli] def runWithRuntime(args: List[String], runtime: CliRuntime): IO[ExitCode] =
    runtime.createEngine.flatMap { engine =>
      ForemanCli(engine).process(args).as(ExitCode.Success)
    }

  trait CliRuntime:
    def createEngine: IO[ForemanEngine]

  object CliRuntime:
    val live: CliRuntime = new CliRuntime:
      def createEngine: IO[ForemanEngine] =
        for
          config <- JunieConfigLoader.load()
          workerProvider <- JunieWorkerProvider.make
          git <- LiveGitService.make
        yield new LiveForemanEngine(config, workerProvider, git, LiveCheckRunner)

  private final case class ForemanCli(engine: ForemanEngine):
    def process(args: List[String]): IO[Unit] =
      parseCommand(args) match
        case Some(command) => execute(command)
        case None          => printUsage(args)

    private def execute(command: Command): IO[Unit] =
      command match
        case Command.Plan(taskId)     => engine.planTask(taskId).void
        case Command.Run(taskId)      => engine.runTask(taskId)
        case Command.Continue(taskId) => engine.continueTask(taskId)
        case Command.Status(taskId)   => engine.showStatus(taskId)

    private def parseCommand(args: List[String]): Option[Command] =
      args match
        case command :: taskId :: Nil =>
          command.toLowerCase match
            case "plan"     => Some(Command.Plan(taskId))
            case "run"      => Some(Command.Run(taskId))
            case "continue" => Some(Command.Continue(taskId))
            case "status"   => Some(Command.Status(taskId))
            case _           => None
        case _ => None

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
