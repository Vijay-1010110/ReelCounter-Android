# Low-Battery & Low-Cost Engineering Design

A screen-time / reel-counter app fails if it drains the battery it is trying to protect. ReelCounter is engineered around a strict **< 1% daily battery budget** and **zero server/cloud cost**.

---

## 1. Zero Cloud Cost (100% On-Device)

- **No backend servers, no analytics SDKs, no paid APIs.**
- All aggregation, growth curves, and natural-language comparison insights run locally in Kotlin on pre-aggregated daily SQLite rows (`~365 rows/year/app`).
- Storage footprint stays under **2 MB** even after years of usage.

---

## 2. Battery Optimization Principles

### A. Strictly Event-Driven (Zero Polling Loops)
- **Never** poll `UsageStatsManager` or `ActivityManager` on a 1-second background timer.
- `ReelAccessibilityService` is woken by Android's Window Manager *only* when the UI window changes or a view scrolls.
- When the foreground package is not in `TrackedAppCatalog` (e.g., Home screen, Chrome, Messages, Settings), `onAccessibilityEvent` exits at the very first `if` check without calling `rootInActiveWindow` or allocating objects.

### B. Screen-Off Complete Sleep
- A dynamic `BroadcastReceiver` listens for `Intent.ACTION_SCREEN_OFF` and `Intent.ACTION_SCREEN_ON`.
- The instant the screen locks:
  1. The active foreground session is flushed to Room.
  2. The 1-second UI tick coroutine (used only for the live Dynamic Island timer) is **cancelled**.
  3. The Dynamic Island `WindowManager` view is **detached**, freeing GPU/compositor layers.
- Zero `PARTIAL_WAKE_LOCK` is ever held.

### C. Targeted Accessibility Filtering
- `accessibilityFlags` avoids expensive flags like `FLAG_RETRIEVE_INTERACTIVE_WINDOWS` or `FLAG_REPORT_VIEW_IDS` globally when not needed; `notificationTimeout` is set to `300ms` so rapid scroll bursts are coalesced by the OS before reaching our process.
- Surface detection checks `event.className` first (zero IPC cost) and inspects `rootInActiveWindow` only selectively with bounded depth/node checks on `TYPE_WINDOW_STATE_CHANGED`.

### D. Batched Disk Writes & Throttled Widget Refreshes
- Live reel increments update an in-memory `StateFlow` immediately for the Dynamic Island pill, while SQLite writes are batched (on session exit, screen off, or max every 15s during long sessions).
- Home screen widget updates via Jetpack Glance are triggered on session exit with a minimum cooldown (e.g., 60s) plus Android's low-power `updatePeriodMillis` (`>= 30 min`).

### E. Lightweight Visuals
- Growth charts use Jetpack Compose `Canvas` (single draw pass, no WebView, no heavy third-party charting engines).
- Minimalist UI minimizes overdraw and GPU fill rate.

---

## 3. Target Resource Budget

| Resource | Target Budget |
|---|---|
| Idle RAM (no social app open) | `< 25 MB` |
| Active RAM (with Dynamic Island pill) | `< 45 MB` |
| Daily Battery Impact | `< 0.8%` |
| Network Usage | `0 KB` (offline-only) |
| APK Size | `< 8 MB` |
