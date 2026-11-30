# ReelCounter Design & Animation Playground

A zero-build, instant-feedback web laboratory for prototyping, tuning, and comparing **ReelCounter** animations, components, and visual designs before porting them to native Android (Jetpack Compose `Canvas` & `View`).

## Quick Start

- **Option 1 (Instant):** Double-click `playground/index.html` to open directly in any modern browser.
- **Option 2 (Local Server):** Run from the repo root:
  ```bash
  python -m http.server 8090 --directory playground
  ```
  Then open `http://localhost:8090`.

## Architecture: Decoupled Skin + Universal Face Rig

The **Watcher Emoji** system separates the **Outer Skin** from the **Live Face Rig**:

1. `modules/watcher-emoji/skins.js` — Defines outer vessels (`classic-orb`, `matte-minimal`, `squishy-blob`, `cyber-bot`, `neko-cat`, `ghost-boo`, `frosted-glass`, `legacy-flat`) and surface palettes/geometry tokens.
2. `modules/watcher-emoji/expressions.js` — Defines normalized facial poses (brows, eyelids, eye scale, pupil size, mouth curve/openness, reaction particles) independent of skin.
3. `modules/watcher-emoji/rig-engine.js` — Runs spring-damped eye gaze, scroll-watch tracking, autonomous blinking, micro-saccades, squash-and-stretch physics, and renders the face into any skin's normalized face box.
4. `modules/watcher-emoji/legacy-v1.js` — Exact reproduction of the original `WatcherEmoji.kt` / `WatcherEmojiView.kt` implementation for side-by-side comparison and design history sequence.

## Keyboard Shortcuts

- `Space` or `ArrowUp`: Trigger a **Reel Scroll Watch** eye-flick
- `B`: Trigger a blink
- `1`–`9`: Switch expressions quickly
- `S`: Cycle through outer skins
