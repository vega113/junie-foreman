
package core.plan

import cats.effect.*
import core.model.*

object Planner:
  def plan(task: Task): IO[ExecutionPlan] =
    IO {
      val steps = task.subtasks.zipWithIndex.map { case (subtask, index) =>
        PlanStep(id = s"${task.id}-step-${index + 1}", subtask = subtask)
      }
      ExecutionPlan(task, steps)
    }
