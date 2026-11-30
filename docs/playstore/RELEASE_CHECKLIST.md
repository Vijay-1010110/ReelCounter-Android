# Google Play Release, GitHub Pages & Content Rating Checklist

---

## 1. Enable Live Privacy Policy URLs on GitHub Pages (2-Click Step)

All HTML policy files are already committed in `/docs` with `.nojekyll`:
- [`docs/index.html`](../index.html)
- [`docs/privacy-policy.html`](../privacy-policy.html)
- [`docs/accessibility-disclosure.html`](../accessibility-disclosure.html)
- [`docs/data-safety.html`](../data-safety.html)
- [`docs/terms.html`](../terms.html)

To activate the live `https://vijay-1010110.github.io/ReelCounter-Android/...` URLs:
1. Open GitHub repo **Settings -> Pages**.
2. Under **Build and deployment -> Source**, choose **Deploy from a branch**.
3. Select branch **`main`** and folder **`/docs`**, then click **Save**.
4. Within ~60 seconds, verify `https://vijay-1010110.github.io/ReelCounter-Android/privacy-policy.html` loads cleanly and paste it into Play Console.

---

## 2. Signing & Building Release App Bundle (`.aab`)

> Never commit your `.jks`/`.keystore` password or signing key to git!

Generate an upload keystore (one-time) outside the repo directory:
```powershell
keytool -genkey -v -keystore "$HOME\reelcounter-upload.jks" -keyalg RSA -keysize 2048 -validity 10000 -alias reelcounter
```
Then build a release `.aab`:
```powershell
.\gradlew.bat bundleRelease
```
Output bundle: `app/build/outputs/bundle/release/app-release.aab` (configure `signingConfigs` in `app/build.gradle.kts` referencing local properties or Play App Signing).

---

## 3. Play Console "App Content" Declarations

| Section | Recommended Selection |
|---|---|
| **Privacy Policy** | `https://vijay-1010110.github.io/ReelCounter-Android/privacy-policy.html` |
| **App Access** | All functionality available without login / special credentials. Reviewers can optionally test with Accessibility + Overlay enabled on a real device or sample data mode. |
| **Ads** | No, my app does not contain ads. |
| **Content Rating (IARC)** | Utility / Productivity / Personal Wellbeing — No violence, sexual content, profanity, user-generated content, location sharing, or real-money transactions -> typically **PEGI 3 / Everyone (3+)**. |
| **Target Audience & Content** | Target **13–15, 16–17, 18+** (avoid selecting Under 13 unless completing Families Policy review). |
| **News Apps / COVID-19 / Financial / Government** | **No** for all. |
| **Data Safety** | Follow [DATA_SAFETY_FORM.md](./DATA_SAFETY_FORM.md) (Collection = **No**, Sharing = **No**). |
| **Accessibility API Declaration** | Follow [ACCESSIBILITY_API_DECLARATION.md](./ACCESSIBILITY_API_DECLARATION.md) with unlisted demo video URL. |
| **Usage Access (`PACKAGE_USAGE_STATS`)** | Mention local daily screen-time reconciliation alongside in-app Prominent Disclosure dialog. |
