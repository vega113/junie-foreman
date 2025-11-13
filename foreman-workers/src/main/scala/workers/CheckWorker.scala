package workers

import cats.effect.*
import core.worker.*
import core.model.PlanStep

object CheckWorker extends Worker:
  override def id: String = "check"

  override def execute(step: PlanStep, ctx: ExecutionContext): IO[WorkerResult] =
    IO.pure(WorkerResult(None, Some(s"Check step ${step.id} for ${ctx.task.id}")))
