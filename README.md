# Junie Foreman

Junie Foreman is a multi-agent task runner (Foreman Engine + planner/router/workers) that executes structured tasks defined in `tasks/*.md`. Use the CLI to plan, run, continue, or inspect each task while workers apply patches inside this repo.

## Alien Invaders Sample Walkthrough
Use the JavaScript-only Alien Invaders concept in `examples/alien-invaders/` to showcase how Foreman coordinates work.

### 1. Review the Backlog
- Read `examples/alien-invaders/README.md` for the desired file layout.
- Open `tasks/alien-invaders-sample.md` to see the exact goal, constraints, and subtasks.

### 2. Plan the Task
Generate the execution plan so you can inspect each step before any files change:
```bash
sbt "cli/run plan alien-invaders-sample"
```
This loads `junie.yaml`, asks the Planner for deterministic steps, and prints them to the console.

### 3. Run the Task End-to-End
```bash
sbt "cli/run run alien-invaders-sample"
```
- Foreman Engine orchestrates subtasks, calling the router + Codex worker for each.
- LiveCheckRunner runs `checks` from `junie.yaml` after every step (currently `echo Running Junie checks`).
- Generated files will appear under `examples/alien-invaders/` (package.json, src/, public/ ...).

### 4. Continue or Retry as Needed
If a step fails or you stop the process, resume from the latest checkpoint:
```bash
sbt "cli/run continue alien-invaders-sample"
```
Use `sbt "cli/run status alien-invaders-sample"` to print the latest planner + worker logs.

### 5. Inspect and Play the Game
After the task completes, run the npm dev server that the workers created (for example `cd examples/alien-invaders && npm install && npm run dev`). Because the project is JavaScript-only, everything runs in the browser with no backend services.

### Tips
- Keep additional subtasks short ("Add explosion animation" instead of "Finish level 2") so Foreman can retry efficiently.
- Update `junie.yaml` if you add new language tags or workers; the sample defaults to the Scala worker even though it emits JavaScript.
- Record anchor documentation for demos in `artifacts/` so other teams can reproduce the run.
