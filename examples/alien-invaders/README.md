# Alien Invaders Sample (JavaScript Only)

This example describes a lightweight HTML5 canvas shooter that Foreman workers can build without any server code. The sample focuses on modular sprites, keyboard input, and retryable build steps so you can demonstrate Foreman orchestration quickly.

## Scope & Goals
- Runs entirely in the browser with `index.html` + `src/*.js` built by Vite, Parcel, or a bare `esbuild` script.
- Player ship moves horizontally, fires projectiles, and clears waves of descending invaders.
- Game state stored in plain objects; no additional frameworks beyond the browser API.
- Assets are simple vector rectangles so Foreman can generate code without image packs.

## Suggested File Layout
```
alien-invaders/
├─ package.json           # npm scripts: dev, build, lint
├─ src/
│  ├─ main.js             # bootstraps canvas + game loop
│  ├─ entities/
│  │  ├─ player.js
│  │  ├─ invader.js
│  │  └─ projectile.js
│  ├─ systems/
│  │  ├─ input.js
│  │  └─ collision.js
│  └─ ui/hud.js
└─ public/index.html      # mounts the canvas
```
> No files exist yet; Foreman workers will generate them while running the `alien-invaders-sample` task.

## Ready-Made Work Items
Use `tasks/alien-invaders-sample.md` as the backlog starter. It guides workers through:
- Scaffolding npm + base HTML shell
- Implementing the render/update loop
- Adding scoring, collisions, and balancing tweaks

Keep your own subtasks short; Foreman’s router, planner, and Codex worker perform best when each step touches one module (e.g., “Add projectile pool” vs. “Finish the game”).
