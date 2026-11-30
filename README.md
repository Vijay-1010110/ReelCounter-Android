# ReelCounter

A clean, low-battery native Android app (with a cross-platform architecture ready for native iOS) to track **social media screen time**, count **Reels / Shorts / TikTok videos**, monitor **app opens**, and break doomscrolling habits.

## Documentation
- [Architecture & System Design](docs/ARCHITECTURE.md)
- [Low-Battery & Low-Cost Engineering](docs/BATTERY_AND_COST_DESIGN.md)
- [Tracking Engine & UI/UX Spec](docs/TRACKING_AND_UI_SPEC.md)
- [Future Native iOS Roadmap](docs/IOS_ROADMAP.md)

## Key Features
- **Every Social Media App Detected:** Pre-configured catalog (Instagram, YouTube Shorts, TikTok, Facebook, Snapchat, X, Reddit, Threads, LinkedIn, Pinterest) + custom installed app selection.
- **Real-Time Dynamic Island Pill:** Minimalist floating pill near the camera cutout showing active app, real-time `MM:SS` timer, and live reel/short count while a social app is open.
- **Clean Setup Counter Flow:** Guided permission onboarding (Usage Access, Accessibility Service, Overlay, Notifications, Home Widget).
- **Home Screen Widget:** Displays today's total screen time, total reels/shorts watched, total app opens, top apps, and day-over-day delta.
- **Interactive Growth Curve & Day-Over-Day Insights:** Touch-scrubbable 7D/14D/30D growth curve with plain-language comparisons (e.g., *"Today you watched 15% fewer reels than yesterday"*, *"Avg session time decreased by 1m 45s"*).
- **Doomscroll Notifications:** Configurable reel/time limit nudges, binge alerts, and daily evening comparison summary.
- **Privacy & Battery First:** Zero `INTERNET` permission, zero polling loops, screen-off complete sleep, 100% on-device SQLite aggregation.

## Build & Test
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
