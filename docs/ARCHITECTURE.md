# ReelCounter — Architecture & System Design

> **Mission:** Help users break doomscrolling habits with an ultra-lightweight, privacy-first, low-battery native tracker for social media screen time, short-video (Reels/Shorts/TikTok) consumption, and app open frequency.

---

## 1. Design Goals

1. **Zero-Bloat, Clean UI/UX:** Calm, minimalist typography, tabular numbers (`tnum`), crisp 1dp hairline cards, light & OLED dark themes. No heavy animations or distracting gamification clutter.
2. **Ultra-Low Battery & Compute Cost:** Event-driven OS hooks only. No background polling loops, no wake locks, no ML video frame capture, no network calls (`INTERNET` permission is intentionally omitted).
3. **Real-Time Awareness ("Dynamic Island" Pill):** Non-intrusive floating pill at the top cutout that appears *only* while a tracked social media app is in the foreground, showing live session duration and reel count.
4. **Actionable Comparisons:** Day-over-day comparison engine producing plain-language insights (e.g., *"Today you watched 15% fewer reels than yesterday"*, *"Avg session time decreased by 2m 10s"*).
5. **Cross-Platform Ready (Android Now → Native iOS Next):** Pure domain logic and repository contracts are decoupled from Android framework APIs so they map cleanly to Kotlin Multiplatform (KMP) or Swift `Domain` modules.

---

## 2. Layered Architecture

```
+-------------------------------------------------------------------+
|                         UI / Presentation                         |
|  Compose Screens (Today, Insights, Setup Counter, Goals & Apps)   |
|  Jetpack Glance Home Widget  |  Dynamic Island Overlay Controller |
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                      Pure Domain Layer (Portable)                 |
|  Models: TrackedApp, DailyAppStats, DayOverDayComparison, ...     |
|  State Machine: ReelTransitionStateMachine                        |
|  Analytics: ComparisonCalculator, GrowthCurveAnalyzer             |
|  Ports: UsageDataSource, StatsRepository, AlertNotifierPort       |
+-------------------------------------------------------------------+
                                  |
                 +----------------+----------------+
                 v                                 v
+---------------------------------+  +------------------------------+
|     Data Layer (On-Device)      |  |   Platform Engine (Android)  |
|  Room (SQLite) Daily Aggregates |  |  ReelAccessibilityService    |
|  DataStore User Preferences     |  |  UsageStatsReconciler        |
|  0 Network / 100% Local Storage |  |  ScreenStateReceiver         |
+---------------------------------+  +------------------------------+
```

### Package Structure (`com.reelcounter.app`)

| Package | Responsibility | Framework Dependency |
|---|---|---|
| `domain.model` | Immutable entities (`DailyAppStats`, `InsightSummary`, `GrowthPoint`, `DynamicIslandState`) | Pure Kotlin |
| `domain.analytics` | Day-over-day comparison math, pseudo-descriptions, growth curve series & rolling averages | Pure Kotlin |
| `domain.detection` | `ReelTransitionStateMachine` (debounce + cooldown), `TrackedAppCatalog` | Pure Kotlin |
| `domain.port` | Interfaces (`StatsRepository`, `UsageDataSource`, `AlertNotifierPort`) | Pure Kotlin |
| `data.db` | Room entities, DAOs, `AppDatabase` with indexed daily summary buckets | AndroidX Room |
| `data.prefs` | `UserGoals` & tracked-app toggles stored in Jetpack DataStore | AndroidX DataStore |
| `data.repository` | `StatsRepositoryImpl` merging real-time Accessibility counters + `UsageStatsManager` | Coroutines + Room |
| `platform.tracking` | `ReelAccessibilityService`, `UsageStatsSyncHelper`, `ScreenStateReceiver` | Android SDK |
| `platform.overlay` | `DynamicIslandOverlayService` / `DynamicIslandPillController` | Android `WindowManager` |
| `platform.notification` | `DoomscrollAlertManager` (binge alerts, threshold alerts, daily digest) | Android `NotificationManager` |
| `widget` | `ReelCounterWidget` & `ReelCounterWidgetReceiver` | Jetpack Glance |
| `ui.theme` | Clean monochrome + calm accent color tokens & typography | Jetpack Compose M3 |
| `ui.screens` | `TodayScreen`, `InsightsScreen`, `SetupScreen`, `GoalsScreen` | Jetpack Compose |

---

## 3. Data Flow

1. **Foreground Transition:**
   - `ReelAccessibilityService` receives `TYPE_WINDOW_STATE_CHANGED`.
   - If `packageName` is not in the enabled `TrackedAppCatalog`, it returns immediately in `< 0.05ms`.
   - If entering a tracked app, `SessionTracker` starts/resumes the foreground timer, increments `openCount` (if returning from outside the app), and attaches the **Dynamic Island** pill overlay.
2. **Reel / Short Video Detection:**
   - Inside a tracked app, `ReelAccessibilityService` evaluates lightweight surface hints (known view IDs / class signatures for Reels, Shorts, TikTok feeds) + vertical `TYPE_VIEW_SCROLLED` / page-snap events.
   - Events pass through `ReelTransitionStateMachine` (default `1800ms` dwell cooldown) to prevent bounce or micro-scroll double-counts.
3. **Persistence & Aggregation:**
   - Counters buffer in memory during an active session and flush to Room (`daily_app_usage` table keyed by `epochDay + packageName`) every 15 seconds, on app exit, or immediately on `ACTION_SCREEN_OFF`.
4. **Analytics & Surfaces:**
   - Room `Flow` pushes updated `DailyAppStats` to Compose UI (`TodayScreen`, `InsightsScreen`).
   - On session end (throttled), `ReelCounterWidget` updates via Jetpack Glance.
   - Threshold crossings trigger `DoomscrollAlertManager`.

---

## 4. Privacy & Security Guarantees

- **No `INTERNET` permission** in `AndroidManifest.xml` — user screen habits never leave the device.
- **No screen recording, screenshots, or MediaProjection** — zero pixel capture.
- **No text/content logging** — accessibility events inspect only package name, shallow view container IDs/class names, and scroll deltas; user messages, captions, and usernames are never read or stored.
