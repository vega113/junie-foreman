package core.model

final case class Subtask(id: String, description: String)

final case class Task(
  id: String,
  title: String,
  repo: String,
  tags: List[String],
  goal: String,
  constraints: List[String],
  doneWhen: List[String],
  subtasks: List[Subtask]
)

enum StepStatus:
  case Pending, Running, Succeeded, Failed

final case class PlanStep(
  id: String,
  subtask: Subtask,
  assignedWorkerId: String = "unassigned",
  status: StepStatus = StepStatus.Pending,
  attempts: Int = 0,
  lastError: Option[String] = None
)

final case class ExecutionPlan(task: Task, steps: List[PlanStep]):
  def withUpdatedStep(updated: PlanStep): ExecutionPlan =
    copy(steps = steps.map(step => if step.id == updated.id then updated else step))
