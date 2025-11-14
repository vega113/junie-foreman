package core.logs

import cats.effect.IO
import core.model.*
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths, StandardOpenOption}
import java.time.Instant
import ujson.{Arr, Obj, Value}

object LogWriter:
  private val baseDir: Path = Paths.get("target", "junie")
  private val stepsDir: Path = baseDir.resolve("steps")
  private val summariesDir: Path = baseDir.resolve("summaries")

  def recordStep(taskId: String, step: PlanStep): IO[Unit] =
    val entry = stepRecord(step)
    entry("taskId") = taskId
    entry("timestamp") = Instant.now().toString
    appendJsonLine(stepsDir.resolve(s"$taskId.jsonl"), entry)

  def writeSummary(taskId: String, plan: ExecutionPlan, succeeded: Boolean): IO[Unit] =
    val summaryObj = Obj(
      "taskId" -> taskId,
      "title" -> plan.task.title,
      "succeeded" -> succeeded,
      "completedSteps" -> plan.steps.count(_.status == StepStatus.Succeeded),
      "failedSteps" -> plan.steps.count(_.status == StepStatus.Failed),
      "steps" -> Arr(plan.steps.map(stepJson)*)
    )
    val markdown = renderMarkdown(plan, succeeded)
    writeFile(summariesDir.resolve(s"$taskId-summary.json"), ujson.write(summaryObj, indent = 2)) *>
      writeFile(summariesDir.resolve(s"$taskId-summary.md"), markdown)

  private def renderMarkdown(plan: ExecutionPlan, succeeded: Boolean): String =
    val statusLine = if succeeded then "[SUCCESS] Run succeeded" else "[WARNING] Run finished with failures"
    val stepsBlock = plan.steps
      .map(step => s"- [${step.status}] ${step.subtask.description} (worker=${step.assignedWorkerId}, attempts=${step.attempts})")
      .mkString("\n")
    s"""|# ${plan.task.id} — ${plan.task.title}
        |$statusLine
        |
        |## Steps
        |$stepsBlock
        |""".stripMargin.trim + "\n"

  private def stepRecord(step: PlanStep): Obj =
    Obj(
      "stepId" -> step.id,
      "status" -> step.status.toString,
      "attempts" -> step.attempts,
      "assignedWorkerId" -> step.assignedWorkerId,
      "subtask" -> Obj(
        "id" -> step.subtask.id,
        "description" -> step.subtask.description
      ),
      "lastError" -> step.lastError.map(ujson.Str.apply).getOrElse(ujson.Null)
    )

  private def stepJson(step: PlanStep): Value =
    stepRecord(step)

  private def appendJsonLine(path: Path, value: Value): IO[Unit] =
    IO.blocking {
      Files.createDirectories(path.getParent)
      Files.writeString(
        path,
        ujson.write(value) + System.lineSeparator(),
        StandardCharsets.UTF_8,
        StandardOpenOption.CREATE,
        StandardOpenOption.APPEND
      )
    }.void

  private def writeFile(path: Path, content: String): IO[Unit] =
    IO.blocking {
      Files.createDirectories(path.getParent)
      Files.writeString(
        path,
        content,
        StandardCharsets.UTF_8,
        StandardOpenOption.CREATE,
        StandardOpenOption.TRUNCATE_EXISTING
      )
    }.void
