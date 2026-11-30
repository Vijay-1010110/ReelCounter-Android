# Google Play AccessibilityService API Declaration (`com.reelcounter.app`)

Google Play Console location: **Policy -> App content -> Permissions / Accessibility API declaration**  
Live Disclosure URL: https://vijay-1010110.github.io/ReelCounter-Android/accessibility-disclosure.html

---

## 1. IsAccessibilityTool Metadata Status

- `android:isAccessibilityTool` is **NOT set (`false`)** because ReelCounter is a **Digital Wellbeing & Short-Video Counter** app, not a primary physical-disability assistive tool.
- Under Google Play's Accessibility API Policy, non-`isAccessibilityTool` digital wellbeing apps must provide:
  1. **Clear core functionality tied directly to user awareness/wellbeing**
  2. **Prominent Disclosure + Explicit User Consent inside the app** before opening Android Accessibility Settings
  3. **Short unedited screen-recording video URL (YouTube unlisted/public)** demonstrating the Prominent Disclosure, permission grant, and visible in-app feature.

## 2. Exact Justification Text for Play Console Form

### Core Purpose / How AccessibilityService Is Used:
> ReelCounter uses `AccessibilityService` strictly to provide real-time digital wellbeing feedback while a user watches short-form video feeds (Instagram Reels, YouTube Shorts, TikTok, Snapchat Spotlight) in apps they explicitly enable. When a tracked app is in the foreground, the service inspects minimal structural UI cues (`TYPE_WINDOW_STATE_CHANGED`, `TYPE_VIEW_SCROLLED`, `TYPE_WINDOW_CONTENT_CHANGED`) solely to distinguish short-video feed surfaces from regular screens and increment the user's on-device reel counter.
>
> All counting drives two visible user features: (1) local daily limits/alerts and (2) an optional Dynamic Island pill showing live time and reel count with an expressive companion icon. ReelCounter declares zero `INTERNET` permission, never captures screenshots, never reads private messages, passwords, usernames, or keystrokes, never executes automated UI actions, and halts event processing immediately when the device screen turns off or leaves tracked apps.

### Why Alternative APIs (`UsageStatsManager`) Are Insufficient Alone:
> `UsageStatsManager` reports coarse app-foreground session duration and launch counts, but cannot detect whether a user is inside a short-video vertical feed vs. messaging/profile tabs, nor count individual Reels or Shorts swiped per session. ReelCounter uses `UsageStatsManager` for accurate daily screen time and combines it with `AccessibilityService` exclusively for in-feed short-video counting.

## 3. Video Walkthrough Checklist (Required for Play Console Submission)

Record a 30–60 second phone screen capture demonstrating:
1. Opening ReelCounter -> tapping **Setup** or **Settings -> Permissions**.
2. Tapping **Enable Accessibility** and pausing briefly on the **Prominent Disclosure Dialog** (*"ACCESSIBILITY API PROMINENT DISCLOSURE — How ReelCounter Uses AccessibilityService"* + `"Agree & Open Accessibility Settings"`).
3. Tapping **Agree & Open Accessibility Settings**, enabling ReelCounter in Android Accessibility settings, and returning to the app.
4. Opening Instagram Reels / YouTube Shorts and showing the **Dynamic Island pill** live counter incrementing smoothly.
5. Upload as an unlisted YouTube video and paste the link into the Play Console Accessibility declaration field.
