package core.worker

import cats.effect.*
import core.config.*
import core.model.*

final case class WorkerResult(patch: Option[String], message: Option[String])

final case class ExecutionContext(task: Task, plan: ExecutionPlan, config: JunieConfig)

trait Worker:
  def id: String
  def execute(step: PlanStep, ctx: ExecutionContext): IO[WorkerResult]

trait WorkerProvider:
  def defaultWorker: Worker
  def workerFor(id: String): IO[Worker]
