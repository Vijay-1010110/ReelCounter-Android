package com.reelcounter.app.domain.compliance

enum class LegalDocumentType(val id: String, val title: String, val shortLabel: String) {
    PRIVACY_POLICY("privacy", "Privacy Policy", "Privacy Policy"),
    ACCESSIBILITY_DISCLOSURE("accessibility", "Accessibility & Permission Disclosure", "API Disclosure"),
    DATA_SAFETY("data-safety", "Google Play Data Safety Summary", "Data Safety"),
    TERMS_OF_USE("terms", "Terms of Use & Notices", "Terms & Notices")
}

data class LegalSection(
    val heading: String,
    val body: String
)

data class LegalDocument(
    val type: LegalDocumentType,
    val title: String,
    val effectiveDate: String,
    val liveUrl: String,
    val gitHubMirrorUrl: String,
    val sections: List<LegalSection>
)

enum class ProminentDisclosureKind(
    val badge: String,
    val title: String,
    val summary: String,
    val bulletPoints: List<String>,
    val neverCollected: String,
    val confirmLabel: String
) {
    ACCESSIBILITY(
        badge = "ACCESSIBILITY API PROMINENT DISCLOSURE",
        title = "How ReelCounter Uses AccessibilityService",
        summary = "ReelCounter requests Android Accessibility Service permission strictly to count short-form video swipes and detect active short-video feeds on-device.",
        bulletPoints = listOf(
            "Detects foreground app transitions for user-selected social apps and identifies short-video surfaces (Reels, Shorts, Spotlight) from window state and layout structure.",
            "Detects vertical swipe/scroll gestures on those video feeds to increment your local daily reel counter and update your optional Dynamic Island pill.",
            "All processing stays 100% local on your device and sleeps automatically whenever your screen turns off or you switch away from tracked apps."
        ),
        neverCollected = "ReelCounter NEVER reads private messages, keystrokes, passwords, form inputs, photos, audio, or account handles, NEVER performs automated taps, and holds ZERO internet permission.",
        confirmLabel = "Agree & Open Accessibility Settings"
    ),
    USAGE_STATS(
        badge = "USAGE ACCESS DISCLOSURE",
        title = "How ReelCounter Uses Usage Access",
        summary = "ReelCounter requests PACKAGE_USAGE_STATS strictly to measure daily screen time and app launch counts for your chosen tracked apps.",
        bulletPoints = listOf(
            "Reads aggregated foreground session intervals and launch counts from Android UsageStatsManager for apps you enable.",
            "Powers accurate Today vs. Yesterday growth insights and 7-day / 30-day trend charts."
        ),
        neverCollected = "Usage statistics remain exclusively in local encrypted-by-OS app storage (SQLite) on your phone and are never uploaded or shared.",
        confirmLabel = "Agree & Open Usage Access"
    ),
    OVERLAY(
        badge = "DISPLAY OVER OTHER APPS",
        title = "Dynamic Island Companion Overlay",
        summary = "ReelCounter uses SYSTEM_ALERT_WINDOW only when you enable the Dynamic Island pill so it can show your session timer, reel count, and animated companion near the status bar.",
        bulletPoints = listOf(
            "Renders a lightweight floating pill while a tracked social app is active.",
            "Automatically hides as soon as you leave tracked apps or lock your screen."
        ),
        neverCollected = "The overlay does not capture screenshots, record screen content, or intercept taps destined for underlying apps.",
        confirmLabel = "Agree & Open Overlay Settings"
    )
}

object PlayStoreDocuments {
    const val APP_NAME = "ReelCounter"
    const val PACKAGE_NAME = "com.reelcounter.app"
    const val VERSION_LABEL = "1.0"
    const val EFFECTIVE_DATE = "November 30, 2026"
    const val DEVELOPER_NAME = "ReelCounter Contributors (Vijay)"

    // Live GitHub Pages URLs (deployed from /docs on main)
    const val PAGES_BASE_URL = "https://vijay-1010110.github.io/ReelCounter-Android"
    const val PRIVACY_POLICY_URL = "$PAGES_BASE_URL/privacy-policy.html"
    const val ACCESSIBILITY_DISCLOSURE_URL = "$PAGES_BASE_URL/accessibility-disclosure.html"
    const val DATA_SAFETY_URL = "$PAGES_BASE_URL/data-safety.html"
    const val TERMS_OF_USE_URL = "$PAGES_BASE_URL/terms.html"

    // Live GitHub Repository & Issue Tracker URLs
    const val SOURCE_REPO_URL = "https://github.com/Vijay-1010110/ReelCounter-Android"
    const val SUPPORT_ISSUES_URL = "https://github.com/Vijay-1010110/ReelCounter-Android/issues"
    const val PRIVACY_POLICY_GITHUB_URL = "$SOURCE_REPO_URL/blob/main/docs/PRIVACY_POLICY.md"
    const val ACCESSIBILITY_GITHUB_URL = "$SOURCE_REPO_URL/blob/main/docs/playstore/ACCESSIBILITY_API_DECLARATION.md"
    const val DATA_SAFETY_GITHUB_URL = "$SOURCE_REPO_URL/blob/main/docs/playstore/DATA_SAFETY_FORM.md"
    const val TERMS_GITHUB_URL = "$SOURCE_REPO_URL/blob/main/docs/TERMS_OF_USE.md"

    fun getDocument(type: LegalDocumentType): LegalDocument = when (type) {
        LegalDocumentType.PRIVACY_POLICY -> LegalDocument(
            type = LegalDocumentType.PRIVACY_POLICY,
            title = "Privacy Policy",
            effectiveDate = EFFECTIVE_DATE,
            liveUrl = PRIVACY_POLICY_URL,
            gitHubMirrorUrl = PRIVACY_POLICY_GITHUB_URL,
            sections = listOf(
                LegalSection(
                    heading = "1. Offline-First & Zero Network Transmission",
                    body = "$APP_NAME intentionally does NOT request android.permission.INTERNET in AndroidManifest.xml. The app cannot connect to remote servers, cloud analytics, advertising networks, crash-reporting endpoints, or third-party SDKs. Every number, chart, and setting stays strictly inside local app storage on your Android device."
                ),
                LegalSection(
                    heading = "2. Data Processed Locally on Your Device",
                    body = "To deliver digital-wellbeing tracking, ReelCounter stores the following records locally in an on-device SQLite database and SharedPreferences:\n" +
                        "• Daily reel/short-video counts, screen-time seconds, and app open counts per tracked app package.\n" +
                        "• Your daily reel/time limits, notification preferences, custom tracked-app selections, and Watcher companion appearance settings.\n" +
                        "• Non-identifying hardware capability tier (device brand/model/RAM tier) computed locally solely to choose Bloom vs. flat low-battery graphics."
                ),
                LegalSection(
                    heading = "3. AccessibilityService & Usage Access Boundaries",
                    body = "Accessibility events and UsageStatsManager queries are processed strictly in ephemeral memory while you browse a supported app. ReelCounter does NOT inspect, log, store, or transmit private chat messages, usernames, comments, passwords, search queries, photos, audio, or screenshots. ReelCounter is a digital-wellbeing counter and is NOT an automated-clicking or accessibility-assistance tool."
                ),
                LegalSection(
                    heading = "4. Data Sharing & Third Parties",
                    body = "None. Zero personal or usage data is collected, sold, shared, rented, or disclosed to the developer or any third party because ReelCounter has no network transport capability."
                ),
                LegalSection(
                    heading = "5. User Control & Instant Data Deletion",
                    body = "You may delete 100% of stored statistics at any time inside the app via Settings -> Privacy & Docs -> Delete All Local Data (or Insights -> Reset All Local Data), revoke any Android permission from system Settings, or uninstall ReelCounter to permanently erase all local files."
                ),
                LegalSection(
                    heading = "6. Children's Privacy",
                    body = "ReelCounter does not collect personal information from anyone, including children. It contains no ads, no accounts, and no social networking features."
                ),
                LegalSection(
                    heading = "7. Contact & Support",
                    body = "For privacy questions, bug reports, or verification of our open source code, visit:\n$SUPPORT_ISSUES_URL"
                )
            )
        )

        LegalDocumentType.ACCESSIBILITY_DISCLOSURE -> LegalDocument(
            type = LegalDocumentType.ACCESSIBILITY_DISCLOSURE,
            title = "Accessibility & Permission Disclosure",
            effectiveDate = EFFECTIVE_DATE,
            liveUrl = ACCESSIBILITY_DISCLOSURE_URL,
            gitHubMirrorUrl = ACCESSIBILITY_GITHUB_URL,
            sections = listOf(
                LegalSection(
                    heading = "AccessibilityService API (BIND_ACCESSIBILITY_SERVICE)",
                    body = "Purpose: Real-time counting of short-form video swipes (Instagram Reels, YouTube Shorts, TikTok, Snapchat Spotlight, etc.) and detection of when a tracked social app enters/exits a short-video feed.\n\n" +
                        "Strict Scope: android:canRetrieveWindowContent=\"true\" is used only to inspect minimal UI structural markers (such as video feed pager IDs or Shorts labels) inside user-enabled apps. Window content is never saved, screenshotted, or logged, and processing stops immediately when the screen turns off or you exit tracked apps."
                ),
                LegalSection(
                    heading = "Usage Access (PACKAGE_USAGE_STATS)",
                    body = "Purpose: Accurately measures daily screen-time duration and app-open counts for tracked apps to display Today vs. Yesterday growth insights and limit notifications."
                ),
                LegalSection(
                    heading = "Display Over Other Apps (SYSTEM_ALERT_WINDOW)",
                    body = "Purpose: Optional permission used exclusively to render the Dynamic Island pill near your status bar while actively using tracked apps."
                ),
                LegalSection(
                    heading = "Notifications (POST_NOTIFICATIONS)",
                    body = "Purpose: Sends user-configured binge reminders (200%/300% streak milestones), daily limit nudges, and daily growth reports. Automatically suppressed when OS Battery Saver is enabled."
                ),
                LegalSection(
                    heading = "Installed App Query (<queries> MAIN/LAUNCHER)",
                    body = "Purpose: Used only when you open 'Add Specific App' so you can pick an app installed on your phone to track. The installed app list is never stored externally or shared."
                )
            )
        )

        LegalDocumentType.DATA_SAFETY -> LegalDocument(
            type = LegalDocumentType.DATA_SAFETY,
            title = "Google Play Data Safety Summary",
            effectiveDate = EFFECTIVE_DATE,
            liveUrl = DATA_SAFETY_URL,
            gitHubMirrorUrl = DATA_SAFETY_GITHUB_URL,
            sections = listOf(
                LegalSection(
                    heading = "Data Collection & Sharing Declaration",
                    body = "• Data collected: None (0 bytes collected by developer or servers)\n" +
                        "• Data shared with third parties: None\n" +
                        "• Network permission declared: None (Offline-only binary)\n" +
                        "• Advertising / Analytics SDKs: None"
                ),
                LegalSection(
                    heading = "On-Device Storage & Retention",
                    body = "All digital-wellbeing counts (reels count, daily minutes, app opens) and preferences remain stored locally inside private Android app storage. Users can erase all recorded history in one tap using Settings -> Delete All Local Data or by uninstalling the app."
                ),
                LegalSection(
                    heading = "OS Battery Saver & Hardware Adaptation",
                    body = "ReelCounter inspects PowerManager.isPowerSaveMode and local device hardware properties (brand, model, RAM capacity) purely on-device to adjust rendering effects (Bloom vs. flat pass) and timer cadence."
                )
            )
        )

        LegalDocumentType.TERMS_OF_USE -> LegalDocument(
            type = LegalDocumentType.TERMS_OF_USE,
            title = "Terms of Use & Notices",
            effectiveDate = EFFECTIVE_DATE,
            liveUrl = TERMS_OF_USE_URL,
            gitHubMirrorUrl = TERMS_GITHUB_URL,
            sections = listOf(
                LegalSection(
                    heading = "1. Intended Purpose & Digital Wellbeing",
                    body = "$APP_NAME is a personal digital-wellbeing utility designed to help you observe and limit short-form video consumption. Count accuracy depends on platform UI patterns inside third-party apps and user-granted Android permissions."
                ),
                LegalSection(
                    heading = "2. Third-Party Trademarks & Non-Affiliation",
                    body = "Optional stylized icons and references (Instagram, YouTube, TikTok, Facebook, Snapchat, X, Reddit, Threads, LinkedIn, Pinterest) are used solely to help you identify apps installed on your device. ReelCounter is completely independent and not affiliated with, endorsed by, or sponsored by any social media platform."
                ),
                LegalSection(
                    heading = "3. No Medical Advice & No Warranty",
                    body = "$APP_NAME provides informational habit tracking only and does not provide medical or psychological diagnosis. The software is provided 'AS IS' without warranty of any kind."
                ),
                LegalSection(
                    heading = "4. Open Source & Contact",
                    body = "Source repository: $SOURCE_REPO_URL\nSupport & issues: $SUPPORT_ISSUES_URL"
                )
            )
        )
    }
}
