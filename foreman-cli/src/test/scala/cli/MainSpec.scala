package cli

import cats.effect.*
import cats.effect.kernel.Ref
import core.engine.ForemanEngine
import core.model.*

class MainSpec extends munit.CatsEffectSuite:

  test("plan command delegates to engine") {
    for
      ref <- Ref.of[IO, List[String]](Nil)
      exit <- Main.runWithRuntime(List("plan", "demo-task"), new StubRuntime(new RecordingEngine(ref)))
      calls <- ref.get
    yield
      assertEquals(exit, ExitCode.Success)
      assertEquals(calls, List("plan:demo-task"))
  }

  test("run command triggers engine runTask") {
    for
      ref <- Ref.of[IO, List[String]](Nil)
      exit <- Main.runWithRuntime(List("run", "demo-task"), new StubRuntime(new RecordingEngine(ref)))
      calls <- ref.get
    yield
      assertEquals(exit, ExitCode.Success)
      assertEquals(calls, List("run:demo-task"))
  }

  test("continue command triggers engine continueTask") {
    for
      ref <- Ref.of[IO, List[String]](Nil)
      exit <- Main.runWithRuntime(List("continue", "demo-task"), new StubRuntime(new RecordingEngine(ref)))
      calls <- ref.get
    yield
      assertEquals(exit, ExitCode.Success)
      assertEquals(calls, List("continue:demo-task"))
  }

  test("invalid arguments print usage without touching engine") {
    for
      ref <- Ref.of[IO, List[String]](Nil)
      exit <- Main.runWithRuntime(Nil, new StubRuntime(new RecordingEngine(ref)))
      calls <- ref.get
    yield
      assertEquals(exit, ExitCode.Success)
      assertEquals(calls, Nil)
  }

  private final class StubRuntime(engine: ForemanEngine) extends Main.CliRuntime:
    override def createEngine: IO[ForemanEngine] = IO.pure(engine)

  private final class RecordingEngine(ref: Ref[IO, List[String]]) extends ForemanEngine:
    override def planTask(taskId: String): IO[ExecutionPlan] =
      ref.update(_ :+ s"plan:$taskId") *> IO.pure(dummyPlan(taskId))

    override def runTask(taskId: String): IO[Unit] =
      ref.update(_ :+ s"run:$taskId")

    override def continueTask(taskId: String): IO[Unit] =
      ref.update(_ :+ s"continue:$taskId")

    override def showStatus(taskId: String): IO[Unit] =
      ref.update(_ :+ s"status:$taskId")

  private def dummyPlan(taskId: String): ExecutionPlan =
    val subtask = Subtask(s"$taskId-subtask-1", "Test")
    val task = Task(
      id = taskId,
      title = "Test task",
      repo = "local",
      tags = Nil,
      goal = "Goal",
      constraints = Nil,
      doneWhen = Nil,
      subtasks = List(subtask)
    )
    ExecutionPlan(task, List(PlanStep(s"$taskId-step-1", subtask, status = StepStatus.Succeeded)))
