package com.reelcounter.app.domain.detection

import com.reelcounter.app.domain.model.EmotionMeterMode
import com.reelcounter.app.domain.model.TrackedApp

/**
 * Canonical catalog of social media apps and lightweight short-video UI surface heuristics.
 * Pure Kotlin: shared conceptually with the future iOS DeviceActivity catalog.
 */
object TrackedAppCatalog {

    val defaultApps: List<TrackedApp> = listOf(
        TrackedApp(
            packageName = "com.instagram.android",
            displayName = "Instagram",
            shortCode = "IG",
            accentHex = 0xFFE1306C,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.google.android.youtube",
            displayName = "YouTube",
            shortCode = "YT",
            accentHex = 0xFFEF4444,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.zhiliaoapp.musically",
            displayName = "TikTok",
            shortCode = "TT",
            accentHex = 0xFF14B8A6,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.facebook.katana",
            displayName = "Facebook",
            shortCode = "FB",
            accentHex = 0xFF3B82F6,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.snapchat.android",
            displayName = "Snapchat",
            shortCode = "SC",
            accentHex = 0xFFEAB308,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.twitter.android",
            displayName = "X (Twitter)",
            shortCode = "X",
            accentHex = 0xFF64748B,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.reddit.frontpage",
            displayName = "Reddit",
            shortCode = "RD",
            accentHex = 0xFFF97316,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.instagram.barcelona",
            displayName = "Threads",
            shortCode = "TH",
            accentHex = 0xFF71717A,
            supportsReels = false
        ),
        TrackedApp(
            packageName = "com.linkedin.android",
            displayName = "LinkedIn",
            shortCode = "IN",
            accentHex = 0xFF0EA5E9,
            supportsReels = true
        ),
        TrackedApp(
            packageName = "com.pinterest",
            displayName = "Pinterest",
            shortCode = "PI",
            accentHex = 0xFFDC2626,
            supportsReels = true
        )
    )

    private val defaultByPackage: Map<String, TrackedApp> = defaultApps.associateBy { it.packageName }

    private val browserPackages: Set<String> = setOf(
        "com.android.chrome",
        "com.chrome.dev",
        "com.chrome.beta",
        "com.chrome.canary",
        "org.mozilla.firefox",
        "com.sec.android.app.sbrowser",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.vivaldi.browser",
        "com.duckduckgo.mobile.android"
    )

    /**
     * Strict resource-id / class tokens proving the user is actively viewing a fullscreen
     * short-video player across all supported social media platforms (never home feeds/shelves).
     */
    private val strictReelPlayerTokens: Map<String, List<String>> = mapOf(
        "com.instagram.android" to listOf(
            "clips_viewer",
            "clips_swipe_refresh",
            "clips_right_action",
            "clips_ufi",
            "clips_item_overlay",
            "clips_action_bar"
        ),
        "com.google.android.youtube" to listOf(
            "reel_watch_fragment",
            "reel_recycler",
            "reel_player_page",
            "reel_vod_player",
            "reel_main_pager",
            "reel_watch_player",
            "reel_player_overlay",
            "reel_player_container",
            "reel_player_underlay",
            "reel_progress_bar",
            "reel_multi_format",
            "reel_pivot_button",
            "reel_dyn_",
            "reel_feedback_",
            "reel_channel_bar",
            "shorts_player",
            "shorts_screen",
            "shorts_container",
            "shorts_pivot",
            "shorts_video_player"
        ),
        "com.zhiliaoapp.musically" to listOf(
            "verticalviewpager",
            "detail_feed",
            "aweme_player",
            "recommend_feed",
            "feed_pager",
            "long_press_layout"
        ),
        "com.ss.android.ugc.trill" to listOf(
            "verticalviewpager",
            "detail_feed",
            "aweme_player",
            "recommend_feed",
            "feed_pager",
            "long_press_layout"
        ),
        "com.facebook.katana" to listOf(
            "fb_shorts",
            "reels_viewer",
            "short_form_video",
            "video_reels",
            "reels_ufi",
            "reels_player",
            "reels_tab",
            "reels_container",
            "reels_video_player"
        ),
        "com.snapchat.android" to listOf(
            "spotlight_view_pager",
            "spotlight_page",
            "spotlight_feed",
            "spotlight_player",
            "opera_spotlight",
            "opera_page",
            "opera_view_pager",
            "spotlight_cta"
        ),
        "com.twitter.android" to listOf(
            "immersive_video",
            "video_pager",
            "immersive_player",
            "vertical_video",
            "immersive_feed",
            "video_player_view",
            "av_media_controller",
            "media_pager",
            "gallery_pager",
            "playable_video",
            "tweet_video_player",
            "dockable_video",
            "video_fullscreen",
            "explore_video"
        ),
        "com.reddit.frontpage" to listOf(
            "video_feed",
            "watch_feed",
            "media_pager",
            "video_player_pager",
            "post_video_player",
            "theater_video"
        ),
        "com.instagram.barcelona" to listOf(
            "barcelona_video",
            "media_viewer",
            "video_player"
        ),
        "com.linkedin.android" to listOf(
            "short_video_player",
            "video_feed_pager",
            "vertical_video_feed",
            "full_screen_video",
            "video_tab"
        ),
        "com.pinterest" to listOf(
            "watch_feed",
            "closeup_pager",
            "video_pin",
            "idea_pin_pager",
            "story_pin"
        )
    )

    private val universalReelPlayerTokens: List<String> = listOf(
        "clips_viewer",
        "reel_watch_fragment",
        "reel_recycler",
        "reel_player_page",
        "shorts_player",
        "fb_shorts",
        "reels_viewer",
        "spotlight_feed",
        "spotlight_view_pager",
        "verticalviewpager",
        "immersive_video_player",
        "short_form_video"
    )

    /**
     * Explicit container/drawer/page tokens indicating Comments drawer, DMs, Search,
     * Profile grid, or horizontal Shelves are currently in focus—not the active short-video player.
     * Deliberately avoids broad button words like bare "comment" or "profile" so in-player HUD icons
     * (like reel_dyn_comment or profile avatar) don't falsely disable reel counting!
     */
    private val openOverlaySheetTokens: List<String> = listOf(
        "engagement_panel",
        "comment_list",
        "comments_list",
        "comments_section",
        "comment_sheet",
        "comment_bottom_sheet",
        "comment_composer",
        "layout_comment_thread",
        "direct_inbox",
        "direct_thread",
        "conversation_list",
        "message_list",
        "chat_thread",
        "chat_fragment",
        "inbox_fragment",
        "notification_list",
        "search_results",
        "search_fragment",
        "user_profile",
        "profile_fragment",
        "shop_tab",
        "ec_mall",
        "bottom_sheet_container",
        "share_sheet",
        "story_tray",
        "stories_tray"
    )

    private val excludedScrollSourceTokens: List<String> = openOverlaySheetTokens + listOf(
        "comment",
        "reply",
        "dm_",
        "chat_",
        "search_",
        "story_tray",
        "stories_tray",
        "reel_shelf",
        "shorts_shelf",
        "tab_layout"
    )

    private val shortVideoUrlMarkers: List<String> = listOf(
        "youtube.com/shorts",
        "youtu.be/shorts",
        "instagram.com/reel",
        "instagram.com/reels",
        "facebook.com/reel",
        "fb.watch/",
        "facebook.com/share/r/",
        "snapchat.com/spotlight",
        "reddit.com/watch",
        "x.com/i/immersive",
        "twitter.com/i/immersive"
    )

    private val defaultShortVideoHomePackages: Set<String> = setOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill"
    )

    private val packageAliases: Map<String, String> = mapOf(
        "com.ss.android.ugc.trill" to "com.zhiliaoapp.musically"
    )

    private val regularNonShortWatchTokens: List<String> = listOf(
        "watch_player",
        "next_gen_watch_layout",
        "watch_next_list",
        "search_results_list",
        "rich_grid",
        "home_feed",
        "feed_timeline",
        "row_feed_",
        "main_feed",
        "explore_grid",
        "reel_viewer_",
        "news_feed",
        "feed_recycler",
        "post_detail",
        "comment_tree",
        "tweet_text",
        "timeline_list",
        "home_timeline",
        "compose_tweet"
    )

    private val shortVideoPrimaryCues: Map<String, List<String>> = mapOf(
        "com.google.android.youtube" to listOf(
            "remix",
            "dislike this video",
            "play short",
            "pause short"
        ),
        "com.twitter.android" to listOf(
            "pause video",
            "play video",
            "replay video"
        )
    )

    private val shortVideoSecondaryCues: Map<String, List<String>> = mapOf(
        "com.google.android.youtube" to listOf(
            "like this video",
            "shorts",
            "comment"
        ),
        "com.twitter.android" to listOf(
            "mute audio",
            "unmute audio",
            "video settings",
            "playback speed",
            "mute",
            "unmute"
        )
    )

    fun canonicalPackage(packageName: String): String = packageAliases[packageName] ?: packageName

    fun supportsStrictCueFallback(packageName: String): Boolean {
        val canonical = canonicalPackage(packageName)
        return canonical == "com.google.android.youtube" || canonical == "com.twitter.android"
    }

    fun findDefault(packageName: String): TrackedApp? = defaultByPackage[canonicalPackage(packageName)]

    fun isBrowserPackage(packageName: String): Boolean = packageName in browserPackages

    fun isAlwaysShortVideoApp(packageName: String): Boolean = packageName in defaultShortVideoHomePackages

    fun isOpenOverlayExclusionToken(rawToken: String?): Boolean {
        if (rawToken.isNullOrBlank()) return false
        val lower = rawToken.lowercase()
        return openOverlaySheetTokens.any { lower.contains(it) }
    }

    fun isExcludedUiToken(rawToken: String?): Boolean {
        if (rawToken.isNullOrBlank()) return false
        val lower = rawToken.lowercase()
        return excludedScrollSourceTokens.any { lower.contains(it) }
    }

    private val youtubeControlOverlayTokens: List<String> = listOf(
        "youtube_controls_overlay",
        "player_control_play_pause",
        "time_bar_current_time",
        "fullscreen_button",
        "player_overflow_button",
        "scrubber"
    )

    private val youtubeFullscreenPlayerTokens: List<String> = listOf(
        "watch_player",
        "player_view",
        "player_fragment_container",
        "youtube_controls_overlay",
        "next_gen_watch_layout"
    )

    fun isYoutubeControlsOverlayToken(rawToken: String?): Boolean {
        if (rawToken.isNullOrBlank()) return false
        val lower = rawToken.lowercase()
        return youtubeControlOverlayTokens.any { lower.contains(it) }
    }

    fun isYoutubeFullscreenPlayerToken(rawToken: String?): Boolean {
        if (rawToken.isNullOrBlank()) return false
        val lower = rawToken.lowercase()
        return youtubeFullscreenPlayerTokens.any { lower.contains(it) }
    }

    /**
     * YouTube long-form video & normal surfing (YouTube browse/home/search or normal non-reel browser)
     * use a calm, non-antagonistic [EmotionMeterMode.STUDY_AND_SURF] meter.
     * True social media apps & YouTube Shorts retain the reactive [EmotionMeterMode.SOCIAL_REACTIVE] meter.
     */
    fun resolveEmotionMeterMode(packageName: String?, isInReelSurface: Boolean): EmotionMeterMode {
        if (isInReelSurface || packageName.isNullOrBlank()) {
            return EmotionMeterMode.SOCIAL_REACTIVE
        }
        val canonical = canonicalPackage(packageName).lowercase()
        if (canonical.contains("youtube") || isBrowserPackage(packageName)) {
            return EmotionMeterMode.STUDY_AND_SURF
        }
        return EmotionMeterMode.SOCIAL_REACTIVE
    }

    fun isRegularWatchScreenToken(rawToken: String?): Boolean {
        if (rawToken.isNullOrBlank()) return false
        val lower = rawToken.lowercase()
        return regularNonShortWatchTokens.any { lower.contains(it) }
    }

    fun matchesPrimaryShortCue(packageName: String, labelOrDesc: String?): Boolean {
        if (labelOrDesc.isNullOrBlank()) return false
        val lower = labelOrDesc.trim().lowercase()
        if (lower.length > 96) return false
        val cues = shortVideoPrimaryCues[canonicalPackage(packageName)] ?: return false
        return cues.any { lower.contains(it) }
    }

    fun matchesSecondaryShortCue(packageName: String, labelOrDesc: String?): Boolean {
        if (labelOrDesc.isNullOrBlank()) return false
        val lower = labelOrDesc.trim().lowercase()
        if (lower.length > 96) return false
        val cues = shortVideoSecondaryCues[canonicalPackage(packageName)] ?: return false
        return cues.any { lower.contains(it) }
    }

    /** Backwards-compatible convenience check used in tests for cue presence. */
    fun matchesShortVideoCueText(packageName: String, labelOrDesc: String?): Boolean =
        matchesPrimaryShortCue(packageName, labelOrDesc) ||
            matchesSecondaryShortCue(packageName, labelOrDesc)

    fun matchesShortVideoUrl(urlText: String?): Boolean {
        if (urlText.isNullOrBlank()) return false
        val lower = urlText.trim().lowercase()
        if (shortVideoUrlMarkers.any { lower.contains(it) }) return true
        // TikTok web video player or /foryou feed
        if (lower.contains("tiktok.com/") && (lower.contains("/video/") || lower.contains("/foryou"))) {
            return true
        }
        return false
    }

    private fun hintsForPackage(packageName: String): List<String> {
        strictReelPlayerTokens[packageName]?.let { return it }
        val lowerPkg = packageName.lowercase()
        return when {
            lowerPkg.contains("youtube") -> strictReelPlayerTokens.getValue("com.google.android.youtube")
            lowerPkg.contains("instagram") -> strictReelPlayerTokens.getValue("com.instagram.android")
            lowerPkg.contains("facebook") -> strictReelPlayerTokens.getValue("com.facebook.katana")
            lowerPkg.contains("musically") || lowerPkg.contains("trill") || lowerPkg.contains("tiktok") ->
                strictReelPlayerTokens.getValue("com.zhiliaoapp.musically")
            else -> universalReelPlayerTokens
        }
    }

    fun matchesReelSurfaceHint(packageName: String, tokens: List<String>): Boolean {
        val hints = hintsForPackage(packageName)
        for (raw in tokens) {
            val lower = raw.lowercase()
            if (lower.contains("shelf") || openOverlaySheetTokens.any { lower.contains(it) }) continue
            if (hints.any { lower.contains(it) }) return true
        }
        return false
    }

    fun isExplicitReelPagerNode(packageName: String, viewId: String?, className: String?): Boolean {
        if (isExcludedUiToken(viewId) || isExcludedUiToken(className)) return false
        val hints = hintsForPackage(packageName)
        val idLower = viewId?.lowercase().orEmpty()
        if (idLower.isNotEmpty() && !idLower.contains("shelf") && hints.any { idLower.contains(it) }) {
            return true
        }
        val clsLower = className?.lowercase().orEmpty()
        return clsLower.contains("verticalviewpager") || clsLower.contains("clipsviewer") || clsLower.contains("reelrecycler")
    }
}
