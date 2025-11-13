JunieForeman-Spec.md
Complete Build Specification for Local Codex Agent (Scala Edition)
Single-file master document — includes requirements, architecture, design, diagrams, tasks, implementation instructions.
1. Overview

Junie Foreman is a Scala-based orchestration system that turns your local AI tools (Junie IntelliJ worker, Codex CLI, MCP servers, filesystem automation, sbt/ng/flyway, git) into a mini-Devin system with:

automated planning

multi-worker routing

code generation and refactoring

continuous validation via checks

automatic branch & PR creation

task logs and summaries

optional self-correction using LLM feedback

Your Codex agent will build all components described here.

2. Goals

Transform your development workflow into a self-driving loop.

Provide a single CLI (junie-foreman) controlling planning, execution, continuation.

Use Scala 3 + Cats Effect for reliability and purity.

Integrate cleanly with:

sbt

Angular CLI

git

Context7 MCP

Junie / Codex CLI

3. Deliverables (Codex must build)
   3.1 CLI application

junie-foreman with subcommands:

plan <task-id>

run <task-id>

continue <task-id>

status <task-id>

3.2 Core modules

TaskLoader

Planner

Router

ForemanEngine

ExecutionPlan + PlanStep

State persistence & logs

3.3 Workers

CodexScalaWorker

CodexAngularWorker

FilesystemWorker

CheckWorker

optional extension hooks for MCP workers

3.4 Git integration

branch creation

commit per subtask

optional PR creation via gh

3.5 Config

junie.yaml

3.6 Task format parser

markdown → strongly typed Scala classes

4. Requirements
   4.1 Functional Requirements

Read tasks from tasks/<id>.md

Parse:

metadata

constraints

done_when

subtasks

Create plan: one PlanStep per subtask

Auto-route each step to a worker

Execute each step:

generate code / patch

apply patch

run checks

commit on success

halt on failure

Generate summary.md for each run

Backwards continuation (continue reuses state)

4.2 Non-Functional

Pure, deterministic core logic (Cats Effect IO)

Simple logging (JSONL + human summary)

Modular to allow new workers later

Linux/macOS compatible

5. Architecture
   5.1 Layer Diagram
   flowchart TD
   CLI[CLI] --> Foreman[ForemanEngine]
   Foreman --> TaskLoader
   Foreman --> Planner
   Foreman --> Router
   Foreman --> Orchestrator[Executor Loop]

Orchestrator --> WorkerRegistry
WorkerRegistry --> WScala[CodexScalaWorker]
WorkerRegistry --> WAngular[CodexAngularWorker]
WorkerRegistry --> WFS[FilesystemWorker]
WorkerRegistry --> WCheck[CheckWorker]
WorkerRegistry --> WMCP[MCP Workers]

Orchestrator --> Git[GitService]
Orchestrator --> Logs[Logs + TaskState]
Foreman --> Config[Config Loader]

6. Data Models
   6.1 Task
   final case class Task(
   id: TaskId,
   title: String,
   repo: String,
   tags: List[String],
   goal: String,
   constraints: List[String],
   doneWhen: List[String],
   subtasks: List[Subtask]
   )

6.2 ExecutionPlan
enum StepStatus:
case Pending, Running, Succeeded, Failed

final case class PlanStep(
id: String,
subtask: Subtask,
assignedWorkerId: WorkerId,
status: StepStatus,
attempts: Int = 0,
lastError: Option[String] = None
)

final case class ExecutionPlan(
task: Task,
steps: List[PlanStep]
)

6.3 Workers
trait Worker[F[_]]:
def id: WorkerId
def capabilities: WorkerCapabilities
def execute(step: PlanStep, ctx: ExecutionContext): F[WorkerResult]

7. Task Format Specification

A valid task file lives at:

tasks/<task-id>.md

Example Format
# task
id: "add-kindness-score-badge"
title: "Add kindness score badge to contact UI"
repo: "kindchat"
tags: ["scala", "angular", "feature"]

goal: |
Display kindness score badge in conversation list and chat header.

constraints: |
- Do not break existing API.
- Angular changes must be behind a feature flag.

done_when:
- "Scala tests pass"
- "Angular tests pass"

# subtasks
- "Extend domain model with kindness score"
- "Update REST API DTO"
- "Add Angular component"
- "Add unit tests"
- "Verify feature flag toggle"

8. junie.yaml Configuration

Codex must support:

routes:
- when: "tag scala"
  worker: "codex-scala"
- when: "tag angular"
  worker: "codex-angular"

checks:
- "sbt -v test"
- "ng test --watch=false"
- "flyway -dryRun"

policies:
write_mode: "branch"
branch_prefix: "junie/"
require_approval: true

preferences:
codingStyle: "scala-functional-cats"
angularStyle: "standalone-signals"
riskLevel: "low"

9. Execution Flow
   sequenceDiagram
   participant U as User
   participant CLI
   participant F as Foreman
   participant P as Planner
   participant R as Router
   participant W as Worker
   participant C as CheckRunner
   participant G as Git
   participant L as Logs

U->>CLI: run <task-id>
CLI->>F: runTask(task-id)
F->>P: plan(task)
P-->>F: ExecutionPlan

loop each step
F->>R: route(step)
R-->>F: WorkerId
F->>W: execute(step)
W-->>F: WorkerResult
F->>C: run checks
C-->>F: CheckResult
alt checks ok
F->>G: commit changes
else fail
F->>L: write failure
F-->>CLI: stop + report
CLI-->>U: show summary
break
end
end

F->>G: optional PR
F->>L: write summary
CLI-->>U: done

10. Worker Definitions (Codex must implement)
    10.1 CodexScalaWorker

Launches Codex CLI.

Supplies:

goal

subtask

relevant Scala files

context from preferences

Accepts patch output (simple or unified diff).

Applies patch via git apply.

10.2 CodexAngularWorker

Same, but for Angular.

10.3 FilesystemWorker

Create/edit files

Move files

Template generation

10.4 CheckWorker

Runs commands from junie.yaml:

sbt test

ng test

flyway dry run

11. Git Integration

Codex must implement:

trait GitService[F[_]]:
def ensureClean(): F[Unit]
def createBranch(name: String): F[Unit]
def commitAll(msg: String): F[Unit]
def branchExists(name: String): F[Boolean]
def checkout(name: String): F[Unit]


Branches look like:

junie/<task-id>

12. Logging & Summaries

Codex must produce:

logs/
junie/
<task-id>.jsonl
<task-id>-summary.md


Summary must include:

task goal

steps

worker outcomes

final result

PR link if created

13. Mini Devin Features (Phase 2)
    13.1 Replanning on failure

When a patch fails tests:

collect error output

send to Codex worker with meta-prompt:

Analyze failure and propose correction patch.


apply fix step

re-run checks

13.2 Preferences

Preferences in junie.yaml modify Codex prompts.

14. Implementation Plan (Codex must follow)
    Phase 0 — project creation

create sbt multi-module:

cli/

core/

infra/

workers/

Phase 1 — CLI + config loader

implement Main.scala

load junie.yaml via PureConfig

Phase 2 — task parser

parse tasks/*.md

extract metadata + subtasks

Phase 3 — planner + router

map subtasks → plan steps

assign workers via routes

Phase 4 — executor loop + workers

implement core ForemanEngine

implement FilesystemWorker

implement CheckWorker

Phase 5 — integrate Codex workers

call Codex CLI

apply patches

Phase 6 — git + branches + PR

add GitService

create branches

commit per step

Phase 7 — logging + summaries

add JSONL logs

add summary generation

Phase 8 — Mini Devin

replanning loops

preferences-aware prompts

15. Examples for Codex
    Codex Prompt Template (Scala Worker)
    You are CodexScalaWorker.
    Your task: implement subtask of project KindChat.

GOAL:
{{goal}}

SUBTASK:
{{subtask}}

CONSTRAINTS:
{{constraints}}

Here are the relevant files:
{{file_contents}}

You must output a unified diff patch only.

16. File + Directory Structure Codex Should Produce
    junie-foreman/
    build.sbt
    project/

cli/
src/main/scala/... Main.scala

core/
plan/
task/
router/
engine/

workers/
CodexScalaWorker.scala
CodexAngularWorker.scala
FilesystemWorker.scala
CheckWorker.scala

infra/
git/
config/

tasks/
example.md

docs/
JunieForeman-Spec.md

17. Completion Criteria

Codex must consider the project successful when:

CLI runs:

junie-foreman plan example

junie-foreman run example

A branch is created under junie/*

A commit is generated per subtask

Checks run

Summary file is produced

18. End of Specification

This single document contains all instructions required to fully implement Junie Foreman in Scala, including behavior, architecture, data models, flows, diagrams, and required operations.

Use this file as the authoritative source when generating code.