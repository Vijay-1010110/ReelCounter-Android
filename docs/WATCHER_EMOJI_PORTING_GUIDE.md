# Watcher Emoji & Skinnable Rig — Android Porting Guide

This guide gives an implementation agent everything needed to port the **Skinnable Live Watcher Emoji** system prototyped in `playground/` into the native Android `ReelCounter` app while preserving ReelCounter's strict **< 1% daily battery budget** and **zero-Compose overlay** architecture.

---

## 1. Source Reference (Web Playground) vs. Android Targets

### Prototype Source (`playground/`)
| Concern | Playground File | Key Symbols to Port |
|---|---|---|
| Expression vocabulary & story mapping | `playground/modules/watcher-emoji/expressions.js` | `BASE_POSE`, `EXPRESSIONS` (13 states), `DOOMSCROLL_SEQUENCE` |
| Pluggable outer shells & human avatars | `playground/modules/watcher-emoji/skins.js` | `SKINS` (29 skins), `SKIN_CATEGORIES` (`social`, `sports`, `face`, `brilliant`, `emoji`, `companion`), `SOCIAL_APP_SKIN_MAP`, `AVATAR_OPTIONS` (`skinTones`, `hairColors`, `faceShapes`, `faceFeatures`, `boyHairs`, `girlHairs`), `traceFaceStructure`, `drawHumanShell`, `drawHumanHairFront` |
| Universal face rig, eyelids & spring math | `playground/modules/watcher-emoji/rig-engine.js` | `Spring`, `WatcherRigInstance`, `_traceSculptedEyePath`, `_drawSculptedEye`, `_drawSleepingEye`, `_drawSqueezedEye`, `_drawBrows`, `_drawMouth`, `_drawReactions` |
| Legacy baseline (already in Android) | `playground/modules/watcher-emoji/legacy-v1.js` | Matches current `WatcherEmoji.kt` & `WatcherEmojiView.kt` |

### Android Integration Targets (`app/src/main/kotlin/com/reelcounter/app/`)
| Layer | File | Role |
|---|---|---|
| Domain Models | `domain/model/SocialModels.kt` | Add `WatcherExpression`, `WatcherSkinId`, `WatcherSkinCategory`, `WatcherAvatarConfig`, `WatcherAppearancePrefs` |
| Preferences | `data/prefs/GoalsPreferences.kt` (or new `WatcherPreferences.kt`) | Persist selected skin, avatar config (`skinTone`, `hairColor`, `faceShape`, `faceFeature`, `boyHair`, `girlHair`), and `optimizedRender` flag in `SharedPreferences` + `StateFlow` |
| Shared Rig & Renderer | **New:** `ui/watcher/WatcherModels.kt`, `WatcherRigEngine.kt`, `WatcherSkins.kt`, `WatcherCanvasRenderer.kt` | Single source of truth for pose interpolation, skins, and `android.graphics.Canvas` drawing |
| Native Overlay View | `platform/overlay/WatcherEmojiView.kt` | Hosts `WatcherCanvasRenderer` in a plain Android `View` (event-driven invalidation only — zero 60fps idle loop!) |
| Overlay Controller | `platform/overlay/DynamicIslandOverlayController.kt` | Maps `DynamicIslandState` to `WatcherExpression` and pushes appearance prefs to `WatcherEmojiView` |
| In-App Compose UI | `ui/components/WatcherEmoji.kt`, `ui/components/CommonComponents.kt`, `ui/screens/GoalsAndAppsScreen.kt` | Renders `WatcherCanvasRenderer` via `drawIntoCanvas { it.nativeCanvas }` inside Compose `Canvas`, plus skin/avatar picker UI |

---

## 2. Critical Architectural Decisions for Android

### A. Single Canvas Renderer (Zero Duplicated Drawing Code)
Currently, `WatcherEmoji.kt` (Compose `DrawScope`) and `WatcherEmojiView.kt` (Android `Canvas`) duplicate all drawing math. With 13 skins, 13 expressions, sculpted eyelids, and 3,360+ Boy/Girl face variations, duplicating drawing code in two frameworks will drift immediately.

**Required pattern:**
1. Build **`WatcherCanvasRenderer`** directly against `android.graphics.Canvas` (with pre-allocated `Paint`, `Path`, and `RectF` fields—**never allocate `Paint` or `Path` inside `onDraw`**).
2. **`WatcherEmojiView`** (used by `DynamicIslandOverlayController` in `AccessibilityService`) calls `renderer.draw(canvas, width, height)` directly.
3. **`WatcherEmoji` (`@Composable`)** wraps a Compose `Canvas` and calls:
   ```kotlin
   drawIntoCanvas { canvas ->
       renderer.draw(canvas.nativeCanvas, size.width, size.height)
   }
   ```
   > Keep `WatchEmoji` Compose state and `WatcherCanvasRenderer` instance `remember`ed per composable so zero objects are allocated per frame.

### B. Battery-First "Cheap / No-Bloom" Mode (Mandatory for System Overlay)
Per `docs/BATTERY_AND_COST_DESIGN.md`:
1. **No `shadowBlur` / `MaskFilter` / `setShadowLayer`**: Android's `BlurMaskFilter` and `shadowLayer` force software fallback or expensive offscreen passes on `WindowManager` overlays. **Always run `WatcherEmojiView` with `optimized = true`** (matching the playground's `Render: Cheap (No-Bloom)` mode):
   - Flat/2-tone cel fills instead of `RadialGradient` / `LinearGradient` allocations per frame.
   - Skip continuous ambient particle loops (`steamPuff`, `sparkles`, `sweatDrop`), scanline loops, and 36-point harmonic blob wobble.
   - Keep `Brilliant PIX`, `Brilliant Puzzle`, `Big-Eye Watcher`, `Boy Watcher`, and `Girl Watcher` — they already rely on crisp flat vector shapes and cel planes, so they look virtually identical in Cheap mode!
2. **Strictly Event-Driven Animation (NO infinite 60fps loop in Overlay)**:
   - Unlike the web playground (`requestAnimationFrame`), `WatcherEmojiView` **must NOT** run an endless 60fps loop while attached over Instagram/TikTok.
   - Only run a short `ValueAnimator` (~150ms–480ms) and call `invalidate()` during:
     - **Scroll-watch flick** (`triggerScrollWatch()`, ~460ms)
     - **Expression transition** (when `WatcherExpression` changes, ~280ms blend)
     - **Periodic blink** (one ~160ms `ValueAnimator` fired every ~4.2s via `Handler`, cancelled immediately in `onDetachedFromWindow()` and on `ACTION_SCREEN_OFF`).
   - When no animator is running, `WatcherEmojiView` consumes **0% CPU/GPU**.

### C. Hardware-Acceleration Compatibility
All paths in `WatcherCanvasRenderer` (`drawCircle`, `drawOval`, `drawArc`, `drawPath`, `clipPath(path)`) are hardware-accelerated on Android API 26+. Avoid `Canvas.saveLayer` and `BlurMaskFilter` completely.

---

## 3. Exact Math & Visual Rules to Preserve from the Playground

1. **Sculpted Eyelid Aperture (`_traceSculptedEyePath`)**
   - Do **not** draw an opaque face-colored rectangle over the sclera to fake eyelids (that breaks gradients, `frosted-glass`, and `boy-avatar` / `girl-avatar` cel shading).
   - Instead, construct the clipped eye opening `Path` directly (`topDrop`, `botLift`, `tilt`).
   - **Sign convention for `upperLidAngle`:**
     `tilt = -sin(lidAngle) * rx * 0.52f * side`
     (`side = -1f` for left eye, `+1f` for right eye). Positive `lidAngle` (e.g. `ANGRY = 0.44f`) slopes the upper lid downward toward the nose (`\ /`), matching angry V-brows. Negative `lidAngle` (e.g. `WORRIED = -0.24f`) slopes upward toward the nose (`/ \`).
   - **Lash stroke alignment:** Only stroke the upper lid contour when `upperLid > 0.12f` (so `CALM` has smooth clean oval eyes), and trace the exact same endpoints `(leftX, topLeftY)` → `(ex, topCtrlY)` → `(rightX, topRightY)`.
   - **Pupil centering inside narrowed apertures:** Compute `visCenterY = ey + (topDrop - botLift) * 0.30f` and clamp `py` inside `visHalfH` so heart/spiral/round pupils remain centered even when `lowerLid` rises (`AMUSED`, `LOVE`).

2. **Three Eye Modes (`EyeMode`)**
   - `OPEN`: Sculpted aperture + iris + pupil + primary specular catchlight.
   - `CLOSED_SLEEP` (`SLEEPING`): Downward curved closed-eye arc with 3 tiny lash ticks + animated `Zzz` (drawn only during discrete wake/sleep transitions or slow periodic pulse if desired).
   - `SQUEEZE` (`FRUSTRATED`): Crisp `> <` chevron strokes.

3. **Pluggable `faceBox` Transform per Skin**
   - `WatcherSkin` supplies `faceBox: FaceBox(offsetX, offsetY, scale, eyeScale, eyeSpread, mouthOffsetY)`.
   - `big-eyes` uses `eyeScale = 1.32f, eyeSpread = 1.06f, mouthOffsetY = 0.06f` — prioritize this or `brilliant-geo` / `classic-orb` for `22dp`–`32dp` Dynamic Island pill legibility.
   - `boy-avatar` / `girl-avatar` use `scale = 0.82f, offsetY = 0.08f` and sync eyebrow color to the selected hair color, while keeping skin tone natural and showing limit status via collar tint + subtle red flush on `Tier 2`.

4. **Human Face Hair Clearance**
   - Keep all front hair bangs above `-0.48f * r` (relative to head center) so animated eyebrows (`SURPRISED`, `ANGRY`, `WORRIED`) never collide with hair bangs.

5. **Social Media Logo Skins + Auto-Match Foreground App Mode**
   - Port all 10 social logo skins (`social-instagram`, `social-youtube`, `social-tiktok`, `social-facebook`, `social-snapchat`, `social-x`, `social-reddit`, `social-threads`, `social-linkedin`, `social-pinterest`) matching `TrackedAppCatalog.defaultApps` package names:
     - `com.instagram.android` → `SOCIAL_INSTAGRAM`
     - `com.google.android.youtube` → `SOCIAL_YOUTUBE`
     - `com.zhiliaoapp.musically` / `com.ss.android.ugc.trill` → `SOCIAL_TIKTOK`
     - `com.facebook.katana` → `SOCIAL_FACEBOOK`
     - `com.snapchat.android` → `SOCIAL_SNAPCHAT`
     - `com.twitter.android` → `SOCIAL_X`
     - `com.reddit.frontpage` → `SOCIAL_REDDIT`
     - `com.instagram.barcelona` → `SOCIAL_THREADS`
     - `com.linkedin.android` → `SOCIAL_LINKEDIN`
     - `com.pinterest` → `SOCIAL_PINTEREST`
   - Support an **`autoMatchActiveApp: Boolean`** option in `WatcherAppearancePrefs` so `DynamicIslandOverlayController.bindState()` can automatically morph the pill's watcher into the active foreground social app's living logo emoji (falling back to the user's chosen skin for custom apps).

6. **Sculpted Silhouette Skins & Redesigned `AMUSED` Laugh Mouth**
   - `social-x` renders as the sculpted **X** letterform itself (`Path.FillType.EVEN_ODD` for true transparent hollow `/` diagonal arms, solid beveled `\` bar, and contrasting colored eyebrows `#38BDF8` / `#FBBF24` / `#FB7185` on the dark body).
   - `social-tiktok` renders as the sculpted **`♪`** music-note silhouette with cyan/pink chromatic offsets.
   - `Sports` category adds `sport-football`, `sport-basketball`, `sport-cricket-bat` (slim `0.58r` angled willow blade with pop-out eyes using `scleraOutline = true` so white eyes read on light & dark backgrounds, plus contrasting crimson eyebrows), `sport-tennis`, `sport-baseball`, and `sport-trophy`.
   - `AMUSED` uses `mouthType = LAUGH` (curved upturned bean smile with white upper teeth crescent, `#220F14` mouth cavity so open mouths read cleanly on dark shells too, and tucked pink tongue) with `lowerLid = 0.26f`.

---

## 4. Mapping `DynamicIslandState` → `WatcherExpression`

Add a pure domain mapper `WatcherExpressionResolver.resolve(state: DynamicIslandState, idleSeconds: Long, isSessionJustEnded: Boolean)`:

| Condition | Target `WatcherExpression` | Status Tier |
|---|---|---|
| `isSessionJustEnded` (under daily limit) | `LOVE` (`Goal Kept!`) | `0` |
| `idleSeconds >= 45` while attached | `SLEEPING` | `0` |
| `idleSeconds >= 20` | `DROWSY` (`Want to Sleep`) | `1` |
| `isOverLimit` & `sessionReels >= bingeThreshold * 1.5` | `ANGRY` | `2` |
| `isOverLimit` | `FRUSTRATED` | `2` |
| `reelProgress >= 0.85f || timeProgress >= 0.85f` | `WORRIED` (`Concerned`) | `1` |
| `reelProgress >= 0.75f || timeProgress >= 0.75f` | `TIRED` | `1` |
| `sessionReels >= 25` (binge trance) | `DIZZY` (`Hypnotized`) | `1` |
| `sessionReels >= 12` | `SUSPICIOUS` (`Side-Eye`) | `1` |
| `isInReelSurface` & `sessionReels >= 3` | `WATCHING` (`Locked In`) | `0` |
| Fast burst (>= 3 swipes in 4s) | `SURPRISED` (`Whoa!`) briefly | `0` |
| Default / App opened | `CALM` | `0` |

> Also preserve `DynamicIslandOverlayController.bindState()` trigger: whenever `sessionReels` increments, call `emojiView?.triggerScrollWatch()`!

---

## 5. Step-by-Step Porting Sequence

1. **Step 1 — Domain & Preferences**
   - Create `WatcherModels.kt` (`WatcherSkinId`, `WatcherSkinCategory`, `WatcherExpression`, `WatcherPose`, `WatcherAvatarConfig`, `WatcherAppearancePrefs`).
   - Add persistence to `GoalsPreferences.kt` (or `WatcherPreferences.kt`) exposing a `StateFlow<WatcherAppearancePrefs>`.

2. **Step 2 — Pure Rig Engine & Skins (`ui/watcher/`)**
   - Port `BASE_POSE` + all 13 `EXPRESSIONS` from `expressions.js`.
   - Port `WatcherPoseInterpolator` + `SpringFloat` + scroll-watch curve (`460ms`) + blink curve (`155ms` / `290ms` when low-energy).
   - Port `WatcherSkins.kt` starting with the core categories (`Emoji`, `Brilliant`, `Face`, `Companions`) and `AVATAR_OPTIONS` (`7` skin tones, `7` hair colors, `6` face shapes, `5` face features, `8` boy hairs, `8` girl hairs).
   - Implement `WatcherCanvasRenderer` (`android.graphics.Canvas`) with zero per-frame allocations and full support for `optimized = true` (mandatory for overlay).

3. **Step 3 — Wire Native Overlay (`WatcherEmojiView` + `DynamicIslandOverlayController`)**
   - Update `WatcherEmojiView.kt` to delegate drawing to `WatcherCanvasRenderer(optimized = true)`.
   - Ensure `ValueAnimator`s only run during active scroll-watch / blink / expression transitions, and cancel cleanly on `onDetachedFromWindow()`.
   - Update `DynamicIslandOverlayController.kt` to pass `WatcherExpressionResolver.resolve(...)` + user's `WatcherAppearancePrefs` (reloading prefs when overlay attaches or via `StateFlow` observer).
   - Consider bumping compact pill icon size slightly from `dp(22)` to `dp(26)`–`dp(28)` if readable alongside `compactLabel`, and verify `Big-Eye Watcher` / `Brilliant PIX` / `Boy` / `Girl` legibility at that exact size.

4. **Step 4 — Wire Compose App (`WatcherEmoji.kt` + Customization Picker)**
   - Update `WatcherEmoji.kt` to accept `skinId`, `expression`, `avatarConfig`, and `optimized`, delegating to `WatcherCanvasRenderer` via `drawIntoCanvas`.
   - Update `DynamicIslandPreviewCard` in `CommonComponents.kt` to preview the user's chosen skin + expression live.
   - Add a **Watcher Companion** customization section in `GoalsAndAppsScreen.kt` (or a dedicated modal/sheet) with the categorized skin tabs (`Face`, `Brilliant`, `Emoji`, `Companions`) and **Face Variations** (`Boy`/`Girl`, tone, structure, features/glasses, hair style, hair color).

5. **Step 5 — Verification**
   - **Unit tests** (`app/src/test/...`):
     - `WatcherExpressionResolverTest`: verify every threshold (`CALM` → `WATCHING` → `SUSPICIOUS` → `TIRED` → `WORRIED` → `FRUSTRATED` → `ANGRY` → `SLEEPING` → `LOVE`).
     - `WatcherPoseInterpolatorTest`: step all 13 expressions & scroll curves, verify finite values (no `NaN`/`Infinity`) and bounded lid/pupil ranges.
   - **Build & Test**:
     ```bash
     ./gradlew testDebugUnitTest
     ./gradlew assembleDebug
     ```
   - **Visual / Device Verification**:
     - Use Compose Previews (`compose-preview`) for `WatcherEmoji` across all categories at both `26.dp` pill scale and `120.dp` card scale.
     - Verify the live `WindowManager` overlay over a social app on device/emulator (using ARTEMIS if connected) and confirm `WatcherEmojiView` detaches & cancels all animators on screen-off and app exit.
