id: "alien-invaders-sample"
title: "Build Alien Invaders MVP"
repo: "junie-foreman"
tags:
  - "scala"
goal: |
  Produce a browser-only version of Alien Invaders under examples/alien-invaders using plain JavaScript modules and HTML canvas rendering.
constraints:
  - "No backend or build tools beyond npm + a lightweight bundler (Vite/Parcel/esbuild)."
  - "Prefer deterministic file layouts listed in examples/alien-invaders/README.md."
  - "Use short, verifiable steps so retries remain cheap."
done_when:
  - "examples/alien-invaders/package.json exposes dev/build scripts."
  - "src/main.js runs a loop that spawns invaders, registers keyboard input, and renders to canvas."
  - "HUD shows score + lives, and collisions between projectiles and invaders remove enemies."
subtasks:
  - "Scaffold npm project + empty canvas shell per examples/alien-invaders/README.md."
  - "Implement render/update loop with player ship + invader march."
  - "Add scoring, life tracking, and win/lose overlays."
