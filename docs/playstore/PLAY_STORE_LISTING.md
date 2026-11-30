# Google Play Store Listing Copy & Assets (`com.reelcounter.app`)

Use these ready-to-paste fields inside **Google Play Console -> Grow -> Store presence -> Main store listing**.

---

## 1. Core Metadata

- **App Name (<= 30 chars):** `ReelCounter — Reel & Screen Time` *(30 chars? Wait: `ReelCounter — Reel & Short Cap` is 30 chars; safe exact count below)*
  - Recommended Option A (28 chars): `ReelCounter: Limit Short Video`
  - Recommended Option B (11 chars): `ReelCounter`
- **Default Language:** English (`en-US`)
- **App Category:** `Tools` (or `Health & Fitness` — both fit Digital Wellbeing utilities; `Tools` or `Productivity` works cleanly)
- **Tags:** `Digital wellbeing`, `Screen time`, `App tracker`, `Productivity`
- **Free or Paid:** Free, Contains Ads = **No**, In-app purchases = **No**

## 2. Short Description (<= 80 characters)

`Count Reels & Shorts live in an offline Dynamic Island with daily limit nudges`  
*(78 characters — fits Google Play 80-char limit)*

## 3. Full Description (<= 4000 characters)

> Take back control of mindless short-form scrolling with **ReelCounter** — a lightweight, 100% offline digital wellbeing tracker and Dynamic Island companion built for Android.
>
> Unlike cloud trackers, **ReelCounter declares zero Internet permission**. Your viewing counts, screen-time trends, and habits never leave your phone.
>
> **LIVE DYNAMIC ISLAND & EXPRESSIVE WATCHER COMPANION**
> - Watch your live session timer and total Reels/Shorts count beside your camera cutout while browsing Instagram, YouTube Shorts, TikTok, or Snapchat Spotlight.
> - Customize 29 handcrafted Watcher companions (Expressive Emojis, Boy/Girl Avatars, Sports, Geometric, and optional Social Logos) that visibly react to your pace—from Calm to Tired, Sleepy, Frustrated, and Angry when you blow past your cap.
> - Hardware-aware graphics: Mid-to-flagship devices automatically enable rich Bloom lighting, while Android Battery Saver automatically switches to zero-allocation flat rendering and throttled background cadence.
>
> **SMART LIMITS & NON-SPAMMING REMINDERS**
> - Set personal daily Reel limits and screen-time goals per day.
> - Color-coded local reminders nudge you gently at daily targets and escalate cleanly at 200% and 300% overuse without nagging every scroll.
> - Daily growth summary compares Today vs. Yesterday progress so small wins compound.
>
> **7-DAY & 30-DAY INSIGHTS + HOME WIDGET**
> - Interactive trend charts breaking down Reels/Shorts watched, screen time, and app opens per platform.
> - Compact Home Screen widget keeps your daily goal front and center.
>
> **100% PRIVACY BY ARCHITECTURE**
> - Zero `INTERNET` permission in AndroidManifest.xml — cannot upload data even in theory.
> - Zero ads, zero analytics SDKs, zero accounts required.
> - One-tap local data reset anytime in Settings -> Privacy & Docs.
>
> **PERMISSIONS & TRANSPARENCY**
> - *AccessibilityService API (optional but core for live swipe counting):* Detects active short-video feeds and scroll swipes locally on-device to count Reels/Shorts and update the Dynamic Island pill. Sleeps when the screen is off and never reads messages, passwords, keystrokes, or images.
> - *Usage Access:* Reconciles daily app opens and screen time accurately.
> - *Display Over Other Apps:* Draws the compact floating pill near the status bar.

## 4. Store Contact & Live Policy URLs *(Public Docs Host)*

> Replace `vijay-1010110.github.io/reelcounter-docs` if you choose Cloudflare Pages or Netlify from [PLAY_STORE_MASTER_GUIDE.md](./PLAY_STORE_MASTER_GUIDE.md).

- **Website:** `https://vijay-1010110.github.io/reelcounter-docs/`
- **Privacy Policy URL:** `https://vijay-1010110.github.io/reelcounter-docs/privacy-policy.html`
- **Support / Help URL:** `https://vijay-1010110.github.io/reelcounter-docs/support.html`
- **Developer Contact Email:** *(Insert your Google Play Console verified developer email before publishing)*

## 5. Required Visual Assets Checklist

- [ ] **App Icon:** `512 x 512 px` PNG (32-bit, alpha, match adaptive `ic_launcher` emerald radar/eye mark)
- [ ] **Feature Graphic:** `1024 x 500 px` PNG/JPG (highlight Dynamic Island pill + Watcher companion + "100% Offline")
- [ ] **Phone Screenshots (minimum 2, recommended 6 at 1080x2400):**
  1. Today Dashboard + Live Hero + Dynamic Island Preview
  2. Live Dynamic Island overlay over feed (compact pill with bold reel counter & reactive emoji)
  3. Watcher Customizer Studio (29 skins + Avatar hair/tone builder + Bloom preview)
  4. Insights Screen (Today vs. Yesterday + 7D/30D Growth Curve)
  5. Goals, 200%/300% Reminders & Privacy Compliance card
  6. Prominent Disclosure dialog screenshot (helpful audit trail!)
