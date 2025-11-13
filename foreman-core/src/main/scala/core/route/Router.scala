
package core.route

import cats.effect.*
import core.config.*
import core.model.*

object Router:
  def assign(step: PlanStep, task: Task, config: JunieConfig): IO[PlanStep] =
    IO {
      val target = config.routes
        .collectFirst { case route if matches(route.when, task) => route.worker }
        .getOrElse("codex-scala")
      step.copy(assignedWorkerId = target)
    }

  private def matches(condition: String, task: Task): Boolean =
    condition.trim.toLowerCase match
      case s if s.startsWith("tag ") =>
        val tag = s.stripPrefix("tag ").trim
        task.tags.exists(_.equalsIgnoreCase(tag))
      case "always" => true
      case _ => false
