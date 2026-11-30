# Google Play Data Safety Form Answers (`com.reelcounter.app`)

Live public reference URL: https://vijay-1010110.github.io/ReelCounter-Android/data-safety.html

---

## Questionnaire Step-by-Step Responses

1. **Overview — Does your app collect or share any of the required user data types?**
   - Answer: **No**
   - Technical verification in source:
     - [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) omits `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE`.
     - Zero third-party analytics, crash-reporting, attribution, or ad SDKs exist in [`app/build.gradle.kts`](../../app/build.gradle.kts).
     - All counters, preferences, and hardware tier checks remain inside private app storage (`SQLiteOpenHelper` + `SharedPreferences`).

2. **Security & Deletion Practices (even when Collection = No):**
   - **Data encrypted in transit:** Not applicable (no data transmitted off-device).
   - **Do you provide a way for users to request that their data is deleted?**
     - In-app deletion: **Yes** — Settings -> Privacy & Docs -> Delete Local Data (also in Insights -> Reset All Local Data).
     - Web deletion / guidance URL: `https://vijay-1010110.github.io/ReelCounter-Android/data-safety.html`

3. **Declared Sensitive Permissions Covered in App Content:**
   - `BIND_ACCESSIBILITY_SERVICE` -> Covered separately in [ACCESSIBILITY_API_DECLARATION.md](./ACCESSIBILITY_API_DECLARATION.md).
   - `PACKAGE_USAGE_STATS` -> Local usage duration aggregation only; Prominent Disclosure dialog presented before system settings navigation.
   - `SYSTEM_ALERT_WINDOW` -> Optional user-enabled Dynamic Island pill overlay; Prominent Disclosure dialog presented before system settings navigation.
   - `QUERY_ALL_PACKAGES` -> **NOT declared**. Instead, `<queries>` declares only `<intent><action android:name="android.intent.action.MAIN" /><category android:name="android.intent.category.LAUNCHER" /></intent>` to power the manual "Add Specific App" picker.
