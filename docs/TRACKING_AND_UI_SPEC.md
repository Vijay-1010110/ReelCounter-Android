# Tracking Engine & UI/UX Specification

## 1. Social Media Detection & Reel Counting

### Supported Social Media Apps (Default Catalog)
- **Short-Video & Social:** Instagram (`com.instagram.android`), YouTube (`com.google.android.youtube`), TikTok (`com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`), Facebook (`com.facebook.katana`), Snapchat (`com.snapchat.android`), X / Twitter (`com.twitter.android`), Reddit (`com.reddit.frontpage`), Threads (`com.instagram.barcelona`), LinkedIn (`com.linkedin.android`), Pinterest (`com.pinterest`).
- Users can toggle any app or add custom installed packages from **Goals & Apps**.

### Reel / Short-Video Detection Logic
1. **Surface Identification:** When `TYPE_WINDOW_STATE_CHANGED` or `TYPE_VIEW_SCROLLED` fires inside a tracked app:
   - Check known short-video surface hints (`reel`, `clips`, `shorts`, `spotlight`, `ViewPager2`, `VerticalViewPager`, full-screen vertical `RecyclerView`).
   - Distinguish normal feed scrolling from full-screen vertical video swiping using container signature + view-id tokens.
2. **State Machine (`ReelTransitionStateMachine`):**
   - Applies a **1.8-second dwell cooldown** between counted reels so elastic bounce, slow drags, or double-scroll events don't inflate the count.
   - Tracks `currentSessionReels`, `currentSessionSeconds`, and `isInReelSurface`.
3. **App Opens (`openCount`):**
   - Increments when transitioning into a tracked social app from a different package (or after screen unlock).

---

## 2. Dynamic Island Live Pill

- Appears **only** when an enabled social media app is in the foreground.
- Anchored cleanly near the top status bar / camera cutout.
- **Compact State:**
  - `[App Dot]  IG  •  08:24  •  14 reels`
  - Subtle color shift when approaching or exceeding the daily reel/time limit.
- **Expanded State (on tap):**
  - Today's total social time vs daily goal
  - Today's total reels vs daily goal
  - Quick `"Step Back"` button (returns to Home screen to break the loop) & `"Dismiss Pill"` toggle.
- **Fallback Mode:** If `SYSTEM_ALERT_WINDOW` is not granted, updates a quiet live ongoing notification (`chronometer` + reel count) when notifications are enabled.

---

## 3. Clean UI/UX & Interactive Visuals

- **Aesthetic:** Clean, calm, high-legibility monochrome surface (`#FAFAFA` light / `#0A0A0C` OLED dark) with crisp `1dp` borders, tabular digits, and a single muted emerald/amber/coral status accent.
- **Screens:**
  1. **Today:** Hero metrics (Screen Time, Reels/Shorts, App Opens), Comparison Card (`"Today: 15% less than yesterday"` + avg session time delta), Dynamic Island live preview, Interactive Growth Curve, and Per-App breakdown.
  2. **Insights:** Full interactive growth curve (`7D`, `14D`, `30D`) with touch scrubbing, metric switcher (`Reels`, `Screen Time`, `Opens`), rolling average overlay, and yesterday-vs-today breakdown cards.
  3. **Setup Counter:** Clean step-by-step permission checklist (Usage Access, Accessibility Service, Dynamic Island Overlay, Notifications, Pin Widget) with live status badges and privacy guarantee.
  4. **Goals & Apps:** Daily reel cap, screen time cap, continuous binge alert threshold, Dynamic Island toggle, and tracked app selector.

---

## 4. Home Screen Widget (Jetpack Glance)

- Clean 4x2 (resizable) widget showing:
  - **Screen Time Today** + delta badge (`▼ 15%` or `▲ 8%` vs yesterday)
  - **Reels / Shorts Today**
  - **App Opens Today**
  - **Top 2 Apps** (time, reels, opens)
