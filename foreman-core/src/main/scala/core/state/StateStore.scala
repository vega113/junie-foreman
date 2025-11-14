package core.state

import cats.effect.IO
import core.logs.Logger
import core.model.*
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths, StandardOpenOption}
import scala.util.Try
import ujson.{Arr, Obj, Value}

object StateStore:
  private val stateDir: Path = Paths.get("target", "junie", "state")

  def persist(plan: ExecutionPlan): IO[Unit] =
    val path = fileFor(plan.task.id)
    val payload = ujson.write(encodePlan(plan), indent = 2)
    IO.blocking {
      Files.createDirectories(stateDir)
      Files.writeString(
        path,
        payload,
        StandardCharsets.UTF_8,
        StandardOpenOption.CREATE,
        StandardOpenOption.TRUNCATE_EXISTING
      )
    }.void

  def load(taskId: String): IO[Option[ExecutionPlan]] =
    val path = fileFor(taskId)
    if Files.notExists(path) then IO.pure(None)
    else
      IO.blocking {
        val content = Files.readString(path, StandardCharsets.UTF_8)
        val json = ujson.read(content)
        Some(decodePlan(json))
      }.handleErrorWith { err =>
        Logger.error(s"Failed to load state for $taskId", err) *> IO.pure(None)
      }

  private def fileFor(taskId: String): Path =
    stateDir.resolve(s"$taskId.json")

  private def encodePlan(plan: ExecutionPlan): Obj =
    Obj(
      "task" -> encodeTask(plan.task),
      "steps" -> Arr(plan.steps.map(encodeStep)*)
    )

  private def encodeTask(task: Task): Obj =
    Obj(
      "id" -> task.id,
      "title" -> task.title,
      "repo" -> task.repo,
      "tags" -> Arr(task.tags.map(ujson.Str.apply)*),
      "goal" -> task.goal,
      "constraints" -> Arr(task.constraints.map(ujson.Str.apply)*),
      "doneWhen" -> Arr(task.doneWhen.map(ujson.Str.apply)*),
      "subtasks" -> Arr(task.subtasks.map(encodeSubtask)*)
    )

  private def encodeSubtask(subtask: Subtask): Obj =
    Obj(
      "id" -> subtask.id,
      "description" -> subtask.description
    )

  private def encodeStep(step: PlanStep): Obj =
    Obj(
      "id" -> step.id,
      "assignedWorkerId" -> step.assignedWorkerId,
      "status" -> step.status.toString,
      "attempts" -> step.attempts,
      "lastError" -> step.lastError.map(ujson.Str.apply).getOrElse(ujson.Null),
      "subtask" -> encodeSubtask(step.subtask)
    )

  private def decodePlan(value: Value): ExecutionPlan =
    ExecutionPlan(
      task = decodeTask(value("task")),
      steps = value("steps").arr.toList.map(decodeStep)
    )

  private def decodeTask(value: Value): Task =
    Task(
      id = value("id").str,
      title = value("title").str,
      repo = value("repo").str,
      tags = decodeStringList(value("tags")),
      goal = value("goal").str,
      constraints = decodeStringList(value("constraints")),
      doneWhen = decodeStringList(value("doneWhen")),
      subtasks = value("subtasks").arr.toList.map(decodeSubtask)
    )

  private def decodeSubtask(value: Value): Subtask =
    Subtask(
      id = value("id").str,
      description = value("description").str
    )

  private def decodeStep(value: Value): PlanStep =
    PlanStep(
      id = value("id").str,
      subtask = decodeSubtask(value("subtask")),
      assignedWorkerId = value("assignedWorkerId").str,
      status = decodeStatus(value("status").str),
      attempts = value("attempts").num.toInt,
      lastError = value("lastError") match
        case ujson.Null => None
        case other      => Some(other.str)
    )

  private def decodeStatus(raw: String): StepStatus =
    Try(StepStatus.valueOf(raw)).getOrElse(StepStatus.Pending)

  private def decodeStringList(value: Value): List[String] =
    value.arr.toList.map(_.str)
