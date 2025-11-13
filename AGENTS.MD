AGENTS.md
Agent definitions and collaboration protocol for Junie Foreman (Standalone D2 Edition)
1. Overview

Junie Foreman uses a multi-agent architecture where each agent has a clear responsibility.
This file defines:

agent roles

responsibilities

input/output contract

collaboration workflow

escalation paths

safety constraints

prompt templates used by workers

D2-level autonomy includes:

multi-step retries

backoff strategy

worker specialization

failure analysis

coordinated task execution

deterministic agent boundaries

Use these agents as building blocks when evolving Foreman to D3 autonomy.

2. Agent List
   2.1 Foreman Engine (Chief Orchestrator)

ID: foreman-engine
Module: core.engine.LiveForemanEngine

Purpose:
Top-level orchestrator. Reads tasks, plans steps, routes each step to a worker, performs retries, validates results, logs progress.

Responsibilities:

load task definition

create execution plan

call router

supervise execution

handle retries

terminate failures gracefully

Inputs:

taskId

task file

plan steps

Outputs:

log records

execution status

worker invocation

error summaries

2.2 Planner Agent

ID: planner
Module: core.plan.Planner

Purpose:
Convert tasks into execution steps (PlanStep).
Each subtask → one step.

Responsibilities:

read Task model

generate steps

assign initial metadata

make plans deterministic

Inputs:

Task

Outputs:

ExecutionPlan

2.3 Router Agent

ID: router
Module: core.route.Router

Purpose:
Assign the correct worker to each plan step.

Responsibilities:

route based on tags, file patterns, step descriptions

keep routing consistent

Inputs:

PlanStep

Outputs:

PlanStep with worker assigned

2.4 Codex Worker

ID: codex-scala-worker
Module: foreman-workers.CodexScalaWorker

Purpose:
Primary code-generation agent.
Produces patches, modifications, explanations, and improvements.

Responsibilities:

handle code edits, generation, refactors

output actionable changes

attempt self-correcting on failure (D2-style)

follow constraints strictly

Inputs:

plan step description

file context (future revision)

instructions

Outputs:

generated code or patch

summary of changes

2.5 Git Agent

ID: git-agent
Module: infra.git.GitService (currently DummyGit)

Purpose:
Responsible for interactions with git, committing changes, creating branches (to be implemented in D3).

Responsibilities:

stage & commit changes

manage branches

persist worker outputs

Inputs:

commit message

file changes

Outputs:

git state updates

2.6 CheckRunner Agent

ID: check-runner
Module: infra.checks.CheckRunner

Purpose:
Validation layer (compile/tests/static checks).
In D2 this is mocked true, but structure is already in place.

Responsibilities:

run validation commands

return success/failure

used for retry logic

Inputs:

nothing

Outputs:

Boolean pass/fail

2.7 Logging Agent

ID: logger
Module: core.logs.Logger

Purpose:
Uniform logging abstraction for all agents.

Responsibilities:

timestamped logs

step logs

error logs

structured output (future D3)

Inputs:

string messages

Outputs:

formatted console output

3. Agent Interaction Diagram
   flowchart TD

A[Foreman Engine] --> B[Planner]
B --> C[Plan Steps]
A --> D[Router]
D --> E[Codex Worker]
E --> F[CheckRunner]
F -->|pass| A
F -->|fail -> retry| A
A --> G[Logger]
A --> H[Git Agent]

4. Execution Protocol
   4.1 Step Lifecycle

Foreman loads task

Planner generates steps

Router selects worker

Foreman executes step

Worker runs action

CheckRunner validates

If failed → retry (up to 5)

On success → next step

On permanent failure → stop

5. Agent Contracts
   5.1 Worker Contract
   Input:
   {
   "stepId": "id-1",
   "description": "Refactor method",
   "context": {... future },
   "constraints": [...]
   }

Output:
{
"success": true,
"message": "Patch applied",
"changes": [...]
}

5.2 Git Agent Contract
To be implemented:

createBranch(name: String): IO[Unit]

commitAll(message: String): IO[Unit]

6. Prompt Templates
   6.1 Codex Worker Prompt Template

The following template guides code generation:

You are CodexScalaWorker.
Your task: perform the subtask below.

Subtask:
{{subtask.description}}

Constraints:
- Maintain compilability
- Do not break other modules
- Produce deterministic changes
- Output only the patch or new code

If applying changes:
Output a clear explanation + the new code.

7. Safety Rules

No worker may modify files outside project root.

All unsafe actions must be wrapped in Foreman retries.

Workers must not bypass the router.

CheckRunner must validate before commit.

GitAgent must not auto-push unless explicitly enabled.

Planner must not create hidden subtasks (D3 feature only).

8. Extending Agents Toward D3 Autonomy

When evolving to D3, create additional agents:

critic-agent → analyzes errors, proposes fixes

planner-llm-agent → rewrites subtasks

context-agent → extracts code context automatically

patch-validator-agent → ensures patches apply cleanly

These will plug into existing Foreman architecture without breaking D2 design.

9. Usage Notes for Junie Agents

When using Junie:

Open project in IntelliJ

Load this AGENTS.md

Ask Junie:

“Follow AGENTS.md. Implement the next agent: [router/critic/etc].”

This ensures Junie respects boundaries and produces clean modules.