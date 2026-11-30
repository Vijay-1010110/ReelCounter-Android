# Future Native iOS Support & Cross-Platform Roadmap

ReelCounter is intentionally structured so that **all business logic, analytics, comparison math, and data schemas** can power a future native iOS app with minimal rework.

---

## 1. Platform Comparison: Android vs. iOS

| Capability | Android Implementation | Future Native iOS Equivalent |
|---|---|---|
| **App Screen Time & Opens** | `UsageStatsManager` + `ReelAccessibilityService` | Apple `ScreenTime` API (`FamilyControls`, `DeviceActivityReport`, `DeviceActivityMonitor`) |
| **Live Dynamic Island Counter** | `WindowManager` Floating Pill Overlay (`TYPE_APPLICATION_OVERLAY`) + Ongoing Notification | Native `ActivityKit` **Live Activities** + **Dynamic Island** (`Compact`, `Minimal`, `Expanded` views) |
| **Short-Video (Reel) Counting** | `AccessibilityService` container & scroll-snap heuristics | iOS restricts cross-app accessibility inspection; use Safari Web Extension (for mobile web Reels/Shorts) + `DeviceActivity` interval thresholds + optional Shortcut/Focus automation or user-confirmed session logging, or Screen Time category estimation |
| **Home Screen Widget** | Jetpack Glance (`AppWidgetProvider`) | `WidgetKit` (SwiftUI Small & Medium Widgets) sharing `AppGroup` `UserDefaults`/SQLite |
| **Local Persistence** | Room (SQLite) + Jetpack DataStore | SwiftData / GRDB (SQLite) inside an App Group container (accessible by Widget & DeviceActivity extensions) |
| **Alerts & Nudges** | `NotificationCompat` + `DoomscrollAlertManager` | `UserNotifications` + `DeviceActivityMonitorExtension.eventDidReachThreshold` |

---

## 2. How the Current Codebase Keeps iOS Scope Open

1. **Pure Kotlin `domain/` Package:**
   - Zero imports from `android.*` or `androidx.*`.
   - Ready to move directly into a **Kotlin Multiplatform (`shared`)** Gradle module (`commonMain`) compiled to an `XCFramework` for SwiftUI on iOS, *or* translated 1:1 to Swift `Domain` files.
2. **Port Interfaces (`domain.port`):**
   - `StatsRepository`, `UsageDataSource`, `AlertNotifierPort`, and `WidgetRefresherPort` define platform-agnostic contracts.
3. **Deterministic Models:**
   - Dates use `epochDay: Long` (`LocalDate.toEpochDay()`) and durations use `durationSeconds: Long`, avoiding Android `Parcelable` or Java-only serialization inside domain models.
4. **Canonical Insight Templates:**
   - `ComparisonCalculator` owns the exact comparison formulas and insight phrasing (`"15% less than yesterday"`, average session delta, open count delta) so Android and iOS report identical numbers and messaging.

---

## 3. Recommended Migration Path to iOS

- **Phase 1 (Current):** Ship native Android app with clean `domain/` boundary.
- **Phase 2:** Extract `com.reelcounter.app.domain` into `:shared` KMP module (`androidMain` + `iosMain` exporting `ReelCounterShared.xcframework`).
- **Phase 3:** Build SwiftUI iOS target (`ReelCounterApp`), `ActivityKit` Dynamic Island Live Activity, `DeviceActivityMonitor` extension, and `WidgetKit` home screen widgets.
