id: "demo-documentation"
title: "Document Junie Foreman"
repo: "junie-foreman"
tags:
  - "scala"
goal: |
  Create anchor documentation that describes how Junie Foreman executes tasks and logs progress.
constraints:
  - "Write short, actionable bullet points."
done_when:
  - "Artifacts mention engine, workers, and retries."
subtasks:
  - "Summarize the engine workflow in artifacts/demo-documentation.md."
  - "Describe the worker contract and scoring rules in artifacts/demo-documentation.md."
  - "Outline the retry policy and summary generation in artifacts/demo-documentation.md."
