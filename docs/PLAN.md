Development Roadmap for Evolving Junie Foreman from D2 → Full D3 Autonomy
1. Overview

This document defines the strategic development plan for the Foreman system.
It outlines:

development phases

milestones

required features

agent capabilities

implementation order

completion criteria

This plan is designed so a developer (human or Junie) can take each phase as a task, with clear subtasks, boundaries, and expected output.

2. Evolution Path

The Foreman system progresses through:

D0 → D1 → D2 → D3


You currently have a fully working D2 system:

basic planning

task execution

retries

logging

worker stubs

Codex integration point

This plan guides the system to D3, which includes:

self-analysis

plan rewriting

code context awareness

patch-based development

git integration

dashboard UI

multi-agent feedback loops

error-driven re-execution

autonomous ability to improve itself

3. Phase Breakdown
   PHASE 0 — Existing foundation (DONE)

Minimal CLI foreman with:

task loader

engine

logging

codex worker stub

sequential execution

You already have this.

PHASE 1 — D1 Practical Autonomy (DONE)

Features implemented in the D2 standalone:

retry logic

backoff

router

planner

simplified validation

PHASE 2 — D2 Aggressive Autonomy (CURRENT)

Already implemented in your D2 ZIP:

aggressive retries

detailed logs

worker abstraction

multi-step execution

reusable architecture

strong Codex integration surface

The next steps build on top of this.

PHASE 3 — D3 Foundation
Goal:

Introduce essential D3 building blocks, but still controlled manually.

Subtasks:

Implement real GitService

branch creation

file staging

commit generation

Implement Patch Application System

unified diff parsing

dry-run mode

auto-rollback on failure

Integrate Codex Worker Fully

prompt generation templates

file extraction logic

deterministic outputs

Implement CheckRunner for real

sbt test

ng test

configurable in config file

Add Config Loader

YAML-based routing rules

worker parameters

safety toggles

Completion Criteria:

Foreman generates and applies patches successfully

Git commits reflect step-by-step execution

Validation is real, not mocked

Project builds automatically

PHASE 4 — D3 Self-Correction Loop
Goal:

Foreman should independently fix failures using AI.

Subtasks:

Create Error Analyzer Agent

parse compiler/test errors

generate actionable summaries

Feedback Loop
For each failure:

worker receives error info

worker proposes patch

patch applied

test rerun

Critic Agent

ranks alternative patches

vetoes low-quality diffs

suggests refinements

Structured Retry Plan

fallback to simpler patch

fallback to targeted edit

fallback to step rewrite

Completion Criteria:

Failing steps are repaired automatically

Critic prevents runaway patch cascades

Error analysis improves patches

PHASE 5 — D3 Self-Rewriting Planner
Goal:

Foreman rewrites its own plan dynamically.

Subtasks:

Add Planner-LLM Agent

reads goal

generates subtasks

modifies plan

creates new PlanSteps

Add Meta-Planner

alters order of execution

merges steps

splits steps

Add Plan Persister

updates tasks files

stores revision history

Introduce Task Reflection

recognizes redundant subtasks

marks subtasks as “complete” based on context

integrates feedback into future plans

Completion Criteria:

Plan is no longer static

AI can generate, modify, and optimize tasks

PHASE 6 — D3 Repo Context Awareness
Goal:

Agents understand the target repo.

Subtasks:

File Graph Builder

build dependency graph of repo

identify key files

Context Extractor Agent

retrieve relevant code blocks

summarize modules

provide context to workers

Semantic Search Integration

codebase queries

function-location mapping

Context Packager

compresses workspace into prompt-ready format

Completion Criteria:

Worker edits are fully context-aware

Patch quality improves dramatically

Less manual prompting required

PHASE 7 — D3 Dashboard (Interactive / Non-interactive)
Goal:

Human operator monitors progress in real-time.

Subtasks:

Simple View (E1/E2)

task list

step status

retry count

errors

Interactive View (E3)

scrollable logs

keyboard navigation

real-time updates

Error Drill-down

view failing files

view patches

view diffs

Completion Criteria:

Visual clarity

Operator can supervise autonomy

Dashboard integrated into Foreman CLI

PHASE 8 — Final D3 Autonomy
Goal:

Foreman becomes a fully autonomous engineering system.

Capabilities:

plans tasks

executes and validates code

self-corrects

rewrites plans

extracts context

interacts with Git

creates PRs

produces documentation

handles multiple languages

interactive dashboard

safe guardrails

Completion Criteria:

Foreman can complete multi-step, multi-file engineering tasks

Human supervises instead of micromanaging

System is stable, predictable, and extensible

4. Project Governance
   Branch Strategy
   main → dev → feature/*

Release Cadence

After each Phase

Release artifact built via sbt universal:packageBin

Logging Strategy

structured logs

JSONL per step

minimal chatty output

Safety Strategy

all file writes under auto-managed branches

no patch applied without validation

sandbox test mode available

5. Operator Instructions
   To start a development cycle:
   sbt run minimal

To instruct Junie to develop next phase:

Tell Junie inside IntelliJ:

"Implement PHASE 3 from PLAN.md, step by step, following AGENTS.md and PLAN.md."

Junie reads both documents → executes subtasks → writes code.

To track evolution:

Update tasks/dev-cycle.md

Re-run foreman

Let Junie implement missing modules

To test:
sbt test          (after Phase 3)
sbt run minimal    (continue evolution)

6. File Dependencies
   AGENTS.md   → defines multi-agent roles
   PLAN.md     → defines project roadmap
   tasks/*.md  → actionable tasks for foreman and Junie
   engine      → runs tasks according to plan
   CodexWorker → applies patch logic
   GitService  → persists changes

7. How Junie should use this file

Junie reads:

AGENTS.md → roles + responsibilities

PLAN.md → phases to implement

tasks/*.md → specific tasks

Junie then selects the next step from PLAN.md and autogenerates code.