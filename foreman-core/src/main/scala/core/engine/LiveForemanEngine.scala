package core.engine

import cats.effect.*
import cats.syntax.all.*
import scala.concurrent.duration.*

import core.task.TaskLoader
import core.plan.Planner
import core.route.Router
import core.config.JunieConfig
import core.logs.{Logger, LogWriter}
import core.patch.PatchApplier
import core.retry.RetryPolicy
import core.state.StateStore
import core.model.*
import core.worker.{ExecutionContext, WorkerProvider, WorkerResult}
import core.checks.CheckRunner
import core.git.GitService

class LiveForemanEngine(
  config: JunieConfig,
  workerProvider: WorkerProvider,
  git: GitService,
  checks: CheckRunner
) extends ForemanEngine:
  def planTask(taskId: String): IO[ExecutionPlan] =
    for
      task <- TaskLoader.load(taskId)
      planned <- Planner.plan(task)
      routed <- planned.steps.traverse(step => Router.assign(step, task, config))
      finalPlan = planned.copy(steps = routed)
      _ <- StateStore.persist(finalPlan)
      _ <- Logger.log(s"Planned ${task.id} with ${finalPlan.steps.size} steps.")
    yield finalPlan

  def runTask(taskId: String): IO[Unit] =
    loadOrPlan(taskId).flatMap { plan =>
      ensureBranch(plan.task) *>
        executePlan(plan).flatMap { executed =>
          val succeeded = executed.steps.forall(_.status == StepStatus.Succeeded)
          LogWriter.writeSummary(plan.task.id, executed, succeeded) *>
            Logger.log(
              s"Run completed for ${plan.task.id}: ${if succeeded then "success" else "halted with failures"}."
            )
        }
    }

  def continueTask(taskId: String): IO[Unit] =
    StateStore.load(taskId).flatMap {
      case Some(plan) =>
        ensureBranch(plan.task) *>
          executePlan(plan).flatMap { executed =>
            val succeeded = executed.steps.forall(_.status == StepStatus.Succeeded)
            LogWriter.writeSummary(plan.task.id, executed, succeeded) *>
              Logger.log(
                s"Continue completed for ${plan.task.id}: ${if succeeded then "success" else "halted with failures"}."
              )
          }
      case None => IO.raiseError(new RuntimeException(s"No plan stored for $taskId. Run `plan` first."))
    }

  def showStatus(taskId: String): IO[Unit] =
    StateStore.load(taskId).flatMap {
      case Some(plan) =>
        val summary = plan.steps
          .map(step => s"${step.id}: [${step.status}] ${step.subtask.description} (worker=${step.assignedWorkerId}, attempts=${step.attempts})")
          .mkString("\n")
        Logger.log(s"Status for ${plan.task.id}:\n$summary")
      case None => Logger.log(s"No plan found for $taskId.")
    }

  private def loadOrPlan(taskId: String): IO[ExecutionPlan] =
    StateStore.load(taskId).flatMap {
      case Some(plan) => IO.pure(plan)
      case None       => planTask(taskId)
    }

  private def ensureBranch(task: Task): IO[Unit] =
    if config.policies.writeMode.toLowerCase == "branch" then
      val branch = normalizeBranchName(s"${config.policies.branchPrefix}${task.id}")
      git.createBranch(branch)
    else IO.unit

  private def normalizeBranchName(value: String): String =
    value.replaceAll("[^a-zA-Z0-9/_-]", "-")

  private def executePlan(initialPlan: ExecutionPlan): IO[ExecutionPlan] =
    def loop(currentPlan: ExecutionPlan, remaining: List[PlanStep]): IO[ExecutionPlan] =
      remaining match
        case Nil => IO.pure(currentPlan)
        case head :: tail =>
          val stepSnapshot = currentPlan.steps.find(_.id == head.id).getOrElse(head)
          if stepSnapshot.status == StepStatus.Succeeded then loop(currentPlan, tail)
          else
            executeStep(stepSnapshot, currentPlan).flatMap { updated =>
              val updatedStep = updated.steps.find(_.id == stepSnapshot.id).get
              if updatedStep.status == StepStatus.Failed && updatedStep.attempts >= RetryPolicy.maxAttempts then
                Logger.log(s"Step ${updatedStep.id} stopped after ${updatedStep.attempts} attempts.") *> IO.pure(updated)
              else loop(updated, tail)
            }
    loop(initialPlan, initialPlan.steps)

  private def executeStep(step: PlanStep, plan: ExecutionPlan): IO[ExecutionPlan] =
    def attempt(attemptNumber: Int, currentPlan: ExecutionPlan): IO[ExecutionPlan] =
      val runningStep = currentPlan.steps
        .find(_.id == step.id)
        .getOrElse(step)
        .copy(status = StepStatus.Running, attempts = attemptNumber, lastError = None)
      val planWithRunning = currentPlan.withUpdatedStep(runningStep)
      val ctx = ExecutionContext(planWithRunning.task, planWithRunning, config)
      for
        _ <- Logger.log(s"Step ${runningStep.id}: attempt $attemptNumber with worker ${runningStep.assignedWorkerId}")
        _ <- StateStore.persist(planWithRunning)
        worker <- workerProvider.workerFor(runningStep.assignedWorkerId)
        result <- worker.execute(runningStep, ctx)
        updatedPlan <- handleResult(runningStep, planWithRunning, ctx, result)
        updatedStep = updatedPlan.steps.find(_.id == runningStep.id).get
        nextPlan <-
          if updatedStep.status == StepStatus.Succeeded then IO.pure(updatedPlan)
          else if attemptNumber < RetryPolicy.maxAttempts then
            Logger.log(s"Retrying ${updatedStep.id} after failure...") *>
              IO.sleep(RetryPolicy.backoffMillis.millis) *> attempt(attemptNumber + 1, updatedPlan)
          else
            Logger.log(s"Step ${updatedStep.id} permanently failed after $attemptNumber attempts.") *> IO.pure(updatedPlan)
      yield nextPlan

    attempt(step.attempts + 1, plan)

  private def handleResult(
    runningStep: PlanStep,
    plan: ExecutionPlan,
    ctx: ExecutionContext,
    result: WorkerResult
  ): IO[ExecutionPlan] =
    val commitMessage = s"${ctx.task.id}: ${runningStep.subtask.description}"
    val action =
      result.patch match
        case Some(patch) => applyPatchWithChecks(patch, ctx, commitMessage)
        case None        => runChecksOnly(ctx)
    result.message.fold(IO.unit)(msg => Logger.log(msg)) *>
      action.attempt.flatMap {
        case Right(_) =>
          val successStep = runningStep.copy(status = StepStatus.Succeeded, lastError = None)
          val updatedPlan = plan.withUpdatedStep(successStep)
          StateStore.persist(updatedPlan) *> LogWriter.recordStep(plan.task.id, successStep) *> IO.pure(updatedPlan)
        case Left(err) =>
          val failedStep = runningStep.copy(status = StepStatus.Failed, lastError = Some(err.getMessage))
          val updatedPlan = plan.withUpdatedStep(failedStep)
          StateStore.persist(updatedPlan) *> LogWriter.recordStep(plan.task.id, failedStep) *> IO.pure(updatedPlan)
      }

  private def applyPatchWithChecks(patch: String, ctx: ExecutionContext, commitMessage: String): IO[Unit] =
    PatchApplier.applyWithRollback(patch) {
      for
        checksOk <- checks.runAll(ctx.config.checks)
        _ <-
          if checksOk then git.commitAll(commitMessage)
          else IO.raiseError(new RuntimeException("Checks failed"))
      yield ()
    }

  private def runChecksOnly(ctx: ExecutionContext): IO[Unit] =
    checks.runAll(ctx.config.checks).flatMap {
      case true  => IO.unit
      case false => IO.raiseError(new RuntimeException("Checks failed"))
    }
