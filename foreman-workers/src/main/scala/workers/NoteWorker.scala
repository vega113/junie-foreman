package workers

import cats.effect.*
import java.nio.file.Paths
import core.worker.*
import core.model.PlanStep

abstract class NoteWorker(val id: String, suffix: String, label: String) extends Worker:
  def artifactSuffix: String = suffix

  def entryPrefix: String = s"[$label] "

  override def execute(step: PlanStep, ctx: ExecutionContext): IO[WorkerResult] =
    val target = Paths.get("artifacts", s"${ctx.task.id}$artifactSuffix")
    val entry = s"- ${entryPrefix}${step.subtask.description}"
    ArtifactPatchWriter.buildPatch(target, entry).map { patch =>
      WorkerResult(Some(patch), Some(s"Appended note to ${target.toString}"))
    }
