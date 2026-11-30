# ReelCounter (`com.reelcounter.app`) — Complete Google Play Publishing Master Guide

This end-to-end playbook covers **everything required** to publish **ReelCounter** cleanly on Google Play while keeping the main Android repository **100% Private**.

---

## PART 1: How to Host Live Policy URLs While Keeping `ReelCounter-Android` PRIVATE

Google Play requires a **publicly accessible HTTP 200 Privacy Policy URL** (no GitHub login wall). On a free GitHub account, a **Private** repository **cannot** publish public GitHub Pages and `github.com/<user>/ReelCounter-Android/...` returns **404** to Google reviewers.

Choose **either** of these free (`$0`) methods — both keep your Android source code completely private:

### Option A (Easiest Zero-GitHost Option): Public Docs-Only Repo (`reelcounter-docs`)
Keep `ReelCounter-Android` **Private**. Create a tiny **Public** repository named `reelcounter-docs` containing **only** the static policy files from `docs/` (`index.html`, `privacy-policy.html`, `accessibility-disclosure.html`, `data-safety.html`, `terms.html`, `support.html`, `policy-style.css`, `.nojekyll`):

1. Create a **Public** GitHub repository named **`reelcounter-docs`** (zero source code inside).
2. Copy the static policy files into it and push:
   ```powershell
   mkdir "$HOME\reelcounter-docs"
   Copy-Item "docs\*.html", "docs\policy-style.css", "docs\.nojekyll" "$HOME\reelcounter-docs\"
   cd "$HOME\reelcounter-docs"
   git init
   git branch -M main
   git add .
   git commit -m "Publish ReelCounter public privacy & policy pages"
   git remote add origin https://github.com/Vijay-1010110/reelcounter-docs.git
   git push -u origin main
   ```
3. In `reelcounter-docs` on GitHub: **Settings -> Pages -> Deploy from a branch -> `main` / `(root)` -> Save**.
4. Live public URLs work immediately:
   - Website / Portal: `https://vijay-1010110.github.io/reelcounter-docs/`
   - **Privacy Policy URL (for Play Console):** `https://vijay-1010110.github.io/reelcounter-docs/privacy-policy.html`
   - Accessibility Disclosure: `https://vijay-1010110.github.io/reelcounter-docs/accessibility-disclosure.html`
   - Data Safety & Deletion: `https://vijay-1010110.github.io/reelcounter-docs/data-safety.html`
   - Support & FAQ: `https://vijay-1010110.github.io/reelcounter-docs/support.html`

> Notice [`PlayStoreDocuments.kt`](../../app/src/main/kotlin/com/reelcounter/app/domain/compliance/PlayStoreDocuments.kt) is ALREADY configured to `https://vijay-1010110.github.io/reelcounter-docs`!

### Option B (Auto-Deploy Straight from Private Repo): Cloudflare Pages or Netlify (`$0`)
If you prefer NOT creating a second public repo at all:
1. Sign into **Cloudflare Pages** (https://pages.cloudflare.com) or **Netlify** (https://app.netlify.com) with GitHub.
2. Grant access to the **private** `ReelCounter-Android` repo.
3. Configure:
   - **Build command:** *(leave empty)*
   - **Build output / Publish directory:** `docs`
4. Deploy! You get public HTTPS URLs (e.g. `https://reelcounter.pages.dev/privacy-policy.html`) while `ReelCounter-Android` stays completely private.
5. Update **1 single constant** `PAGES_BASE_URL` in [`PlayStoreDocuments.kt`](../../app/src/main/kotlin/com/reelcounter/app/domain/compliance/PlayStoreDocuments.kt) to match your Cloudflare/Netlify URL before building the `.aab`.

---

## PART 2: Build Your Signed Release App Bundle (`.aab`)

Google Play requires a **signed `.aab`** (Android App Bundle), NOT a debug `.apk`.

1. **Create your Upload Keystore** (one-time, stored **OUTSIDE** the repo — never commit `.jks`!):
   ```powershell
   keytool -genkey -v -keystore "$HOME\reelcounter-upload.jks" -keyalg RSA -keysize 2048 -validity 10000 -alias reelcounter
   ```
2. **Create `keystore.properties` in repo root** *(already git-ignored in `.gitignore`)*:
   ```properties
   storeFile=C:\\Users\\Vijay\\reelcounter-upload.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=reelcounter
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. **Build the signed Release `.aab`** (R8 shrinking + resource shrinking enabled in `app/build.gradle.kts`):
   ```powershell
   .\gradlew.bat bundleRelease
   ```
4. Locate your upload artifact at:
   `app\build\outputs\bundle\release\app-release.aab`
5. Also back up `reelcounter-upload.jks` and passwords in a password manager / encrypted drive! Enable **Play App Signing** (default in Play Console for new apps).

---

## PART 3: Visual Assets & Screenshots Checklist

Prepare these exact assets before completing **Main Store Listing**:
1. **App Icon (`512 x 512 px`, 32-bit PNG, max 1 MB):** Export crisp square icon matching `ic_launcher`.
2. **Feature Graphic (`1024 x 500 px`, PNG or JPG, max 15 MB):** Show the ReelCounter eye/radar emblem + Dynamic Island pill + *"Count Reels & Shorts · 100% Offline"*.
3. **Phone Screenshots (minimum 2, recommended 6–8, 9:16 portrait e.g. `1080 x 2400`):**
   - Today Dashboard (Screen time ring + `Live` badge + `Most Used Today` app logos)
   - Floating Dynamic Island overlay over Reels / Shorts (compact pill + Watcher face reacting)
   - Watcher Customizer Studio (29 skins + Boy/Girl avatar customization + Bloom preview)
   - Insights & Growth Curve (Today vs. Yesterday + 7D/30D interactive chart)
   - Settings -> Goals, 200%/300% Reminders & **Privacy & Docs** card
   - Settings -> Permissions & **Prominent Disclosure modal**
4. **Unlisted YouTube Demo Video (30–60s) — MANDATORY for AccessibilityService Review!**
   Record your phone screen showing:
   1. Opening ReelCounter -> **Settings -> Permissions** (or Setup).
   2. Tapping **Enable** on **Accessibility Counter** -> pausing 3 seconds clearly on the **ACCESSIBILITY API PROMINENT DISCLOSURE** dialog so the reviewer can read the entire disclosure + `"Agree & Open Accessibility Settings"` button.
   3. Tapping **Agree & Open Accessibility Settings**, toggling ReelCounter ON, and returning to the app.
   4. Opening Instagram Reels or YouTube Shorts and showing the **Dynamic Island counter incrementing live**.
   Upload to YouTube as **Unlisted** and paste the URL into Play Console's **Accessibility API declaration**.

---

## PART 4: Google Play Console Step-by-Step Setup

### Step 1: Developer Account & Personal Tester Requirement
- Register at https://play.google.com/console ($25 one-time fee, complete ID/phone/address verification).
- **Important for new Personal Developer Accounts (created after Nov 2023):** Google requires running a **Closed Testing** track with **at least 12 opted-in testers continuously for 14 days** before unlocking **Apply for Production**. (Organization/Company D-U-N-S accounts skip the tester requirement.)

### Step 2: Create App
- **App name:** `ReelCounter: Limit Short Video` (or `ReelCounter`)
- **Default language:** `English (United States)`
- **App or game:** `App`
- **Free or paid:** `Free`

### Step 3: Complete All "App Content" Declarations (`Policy and programs -> App content`)
Complete every single form in order:
1. **Privacy Policy:** Paste `https://vijay-1010110.github.io/reelcounter-docs/privacy-policy.html` (or your Cloudflare/Netlify live URL).
2. **App Access:** Select **"All functionality in my app is available without any access restrictions"**. Add brief reviewer instructions explaining optional Accessibility + Overlay permissions and mentioning "Load sample data" on Insights/Today if testing without social apps installed.
3. **Ads:** **"No, my app does not contain ads."**
4. **Content Rating (IARC):** Complete questionnaire cleanly -> No violence, sexual content, profanity, UGC/social feed, gambling, location sharing, or real-money purchases -> outputs **PEGI 3 / Everyone (3+)**.
5. **Target Audience & Content:** Select **13–15, 16–17, 18+** (do **not** select under-13 unless going through Google Families policy audit).
6. **News / COVID-19 / Financial Features / Health / Government:** **No** (ReelCounter is a personal digital-wellbeing & screen-time counter, not a medical/clinical/financial/news app).
7. **Data Safety:**
   - *"Does your app collect or share any of the required user data types?"* -> **No** (verified: zero `INTERNET` permission in `AndroidManifest.xml`, zero external SDKs).
   - Provide In-App Deletion confirmation (**Yes**: *Settings -> Privacy & Docs -> Delete Local Data*) + Data Safety URL `https://vijay-1010110.github.io/reelcounter-docs/data-safety.html`.
8. **Advertising ID:** *"No, does your app use advertising ID?"* -> **No**.
9. **Sensitive Permissions / AccessibilityService API Declaration:**
   - Paste exact justification from [ACCESSIBILITY_API_DECLARATION.md](./ACCESSIBILITY_API_DECLARATION.md).
   - Confirm **`isAccessibilityTool` is NOT declared (`false`)** because ReelCounter is a digital wellbeing counter.
   - Paste your **Unlisted YouTube demo video URL** showing the Prominent Disclosure dialog + live Dynamic Island counter.
   - Ensure `PACKAGE_USAGE_STATS` (Usage Access) is also explained cleanly in App Content if prompted during release review.

### Step 4: Main Store Listing (`Grow -> Main store listing`)
- Copy Title, Short Description (`78` chars <= 80), Full Description, and Contact Details from [PLAY_STORE_LISTING.md](./PLAY_STORE_LISTING.md).
- Enter **Website**: your public docs hub URL (`https://vijay-1010110.github.io/reelcounter-docs/`).
- Enter **Email**: your active Google Play support email (monitored for user inquiries and Google Play reviewer replies!).

### Step 5: Release Track Rollout
1. Upload `app-release.aab` to **Testing -> Internal testing** first to verify Play App Signing + Pre-Launch Report (Firebase Test Lab crash/ANR checks across real phones) shows **0 crashes / 0 accessibility policy flags**.
2. Promote to **Closed testing** (complete 12-tester / 14-day requirement if Personal Account).
3. Apply for & promote to **Production** (`versionCode = 1`, `versionName = "1.0"`). Remember to increment `versionCode` by `+1` on every future release update!
