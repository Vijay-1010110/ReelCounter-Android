# Privacy Policy — ReelCounter

**Effective Date:** November 30, 2026  
**Package Name:** `com.reelcounter.app`  
**Live Policy URL:** https://vijay-1010110.github.io/reelcounter-docs/privacy-policy.html

---

## 1. Zero Network & Offline-First Guarantee

ReelCounter intentionally omits `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` from AndroidManifest.xml. At the Android OS sandbox level, the app cannot connect to remote servers, cloud analytics endpoints, advertising networks, or third-party trackers. Every metric remains strictly on your device.

## 2. Information Processed Locally on Your Device

To deliver real-time digital wellbeing insights, ReelCounter stores the following records locally inside private Android app storage (SQLite + `SharedPreferences`):

- **Usage & Reel Counters:** Daily short-video swipe counts (Reels, Shorts, Spotlight), active session seconds, and app launch totals per tracked app package.
- **User Goals & Alert Settings:** Daily reel/time limits, binge threshold, 200%/300% streak nudges, daily growth summary preferences, theme choice, and Dynamic Island customization.
- **Hardware Capability Classification:** Device brand, model, CPU core count, total RAM, and live OS Battery Saver state (`PowerManager.isPowerSaveMode`) inspected locally solely to automatically toggle Bloom rendering vs. flat battery-saver graphics.

## 3. AccessibilityService & UsageStats Boundaries

- **`BIND_ACCESSIBILITY_SERVICE` (`ReelAccessibilityService`):** Used strictly while a user-enabled social app is active to detect short-video feed surfaces and count vertical swipes. Sleeps automatically when the screen turns off. Never reads messages, usernames, comments, passwords, keystrokes, photos, audio, or screenshots, and never performs automated clicks.
- **`PACKAGE_USAGE_STATS` (`UsageStatsManager`):** Reads foreground app session intervals and launch counts for tracked apps to reconcile Today vs. Yesterday insights.
- **`SYSTEM_ALERT_WINDOW`:** Optional overlay permission used strictly to render the compact Dynamic Island pill near the status bar when enabled.
- **`POST_NOTIFICATIONS`:** Sends local wellbeing nudges and daily comparison summaries on-device.

## 4. Data Sharing & Third Parties

**None.** Zero bytes of personal or behavioral data are collected, sold, shared, or transferred to any developer server or third party.

## 5. User Control & Instant Data Deletion

You can permanently erase all locally stored statistics at any time inside the app via:
- **Settings -> Privacy & Docs -> Delete Local Data**, or
- **Insights -> Reset All Local Data**, or
- Android **App Info -> Clear Storage / Uninstall**.

## 6. Contact & Support

Visit the public Support & FAQ page at https://vijay-1010110.github.io/reelcounter-docs/support.html or reach out via the developer email shown on the Google Play Store listing.
