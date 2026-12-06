package com.reelcounter.app.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelTransitionStateMachineTest {

    @Test
    fun `counts reels with cooldown and prevents double count across intermediate flushes`() {
        val sm = ReelTransitionStateMachine(reelCooldownMs = 1800L, reopenGraceMs = 4000L)

        // Enter Instagram at t=1000ms
        assertNull(sm.onForegroundPackageChanged("com.instagram.android", true, 1_000L))
        sm.onReelSurfaceDetected(true)

        // First reel swipe at t=3000ms -> counted
        assertTrue(sm.onVerticalScrollCandidate(3_000L, surfaceConfirmed = true))
        // Bounce scroll 500ms later -> ignored by cooldown
        assertFalse(sm.onVerticalScrollCandidate(3_500L, surfaceConfirmed = true))
        // Second reel swipe 2000ms later -> counted
        assertTrue(sm.onVerticalScrollCandidate(5_500L, surfaceConfirmed = true))

        assertEquals(2, sm.snapshot().sessionReels)
        assertEquals(2, sm.snapshot().unflushedReels)

        // Intermediate flush at t=16_000ms (15s elapsed)
        val midFlush = sm.flushIntermediate(16_000L)
        assertNotNull(midFlush)
        assertEquals(15L, midFlush!!.elapsedSeconds)
        assertEquals(2, midFlush.reelDelta)
        assertEquals(1, midFlush.openDelta)

        // After flush, sessionReels stays 2 for UI, but unflushedReels resets to 0
        assertEquals(2, sm.snapshot().sessionReels)
        assertEquals(0, sm.snapshot().unflushedReels)

        // One more reel and exit at t=21_000ms
        assertTrue(sm.onVerticalScrollCandidate(18_000L, surfaceConfirmed = true))
        val endFlush = sm.endCurrentSession(21_000L)
        assertNotNull(endFlush)
        assertEquals(5L, endFlush!!.elapsedSeconds)
        assertEquals(1, endFlush.reelDelta)
        assertEquals(0, endFlush.openDelta)
    }

    @Test
    fun `quick reopen within grace period does not increment open count`() {
        val sm = ReelTransitionStateMachine(reelCooldownMs = 1800L, reopenGraceMs = 4000L)

        sm.onForegroundPackageChanged("com.google.android.youtube", true, 10_000L)
        val exitDelta = sm.onForegroundPackageChanged("com.android.launcher", false, 15_000L)
        assertEquals(1, exitDelta?.openDelta)

        // Return 2s later -> within 4s grace window
        sm.onForegroundPackageChanged("com.google.android.youtube", true, 17_000L)
        val secondExit = sm.endCurrentSession(22_000L)
        assertEquals(0, secondExit?.openDelta)
    }

    @Test
    fun `non-reel scrolling and leaving reels to home feed do not count as reels`() {
        val sm = ReelTransitionStateMachine(reelCooldownMs = 1800L, reopenGraceMs = 4000L)
        sm.onForegroundPackageChanged("com.instagram.android", true, 1_000L)

        // Home feed scroll before entering Reels -> ignored, time only
        assertFalse(sm.onVerticalScrollCandidate(3_000L, surfaceConfirmed = false, fromIndex = 1))
        assertEquals(0, sm.snapshot().sessionReels)
        assertFalse(sm.snapshot().isInReelSurface)

        // Enter Reels tab -> counts new reel at index 0
        assertTrue(sm.onVerticalScrollCandidate(6_000L, surfaceConfirmed = true, fromIndex = 0))
        // Same pager index jitter -> ignored
        assertFalse(sm.onVerticalScrollCandidate(9_000L, surfaceConfirmed = true, fromIndex = 0))
        // Next reel index 1 after cooldown -> counted
        assertTrue(sm.onVerticalScrollCandidate(9_500L, surfaceConfirmed = true, fromIndex = 1))
        assertEquals(2, sm.snapshot().sessionReels)

        // User exits back to Home feed or opens DMs/Comments -> must NOT stick as true!
        sm.onReelSurfaceDetected(false)
        assertFalse(sm.snapshot().isInReelSurface)
        assertFalse(sm.onVerticalScrollCandidate(13_000L, surfaceConfirmed = false, fromIndex = 2))
        assertEquals(2, sm.snapshot().sessionReels)
    }

    @Test
    fun `catalog matches strict short-video URLs and excludes comments or home feeds`() {
        assertTrue(TrackedAppCatalog.matchesShortVideoUrl("https://www.youtube.com/shorts/abc123"))
        assertTrue(TrackedAppCatalog.matchesShortVideoUrl("https://m.instagram.com/reels/XYZ987/"))
        assertTrue(TrackedAppCatalog.matchesShortVideoUrl("https://www.tiktok.com/@creator/video/729301"))
        assertTrue(TrackedAppCatalog.matchesShortVideoUrl("https://www.facebook.com/reel/123456"))

        assertFalse(TrackedAppCatalog.matchesShortVideoUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(TrackedAppCatalog.matchesShortVideoUrl("https://www.instagram.com/"))
        assertFalse(TrackedAppCatalog.matchesShortVideoUrl("https://www.google.com/search?q=reels"))

        assertTrue(TrackedAppCatalog.isExcludedUiToken("com.instagram.android:id/layout_comment_thread"))
        assertTrue(TrackedAppCatalog.isExcludedUiToken("com.google.android.youtube:id/engagement_panel"))
        assertTrue(TrackedAppCatalog.isExcludedUiToken("com.google.android.youtube:id/shorts_shelf"))
        assertFalse(TrackedAppCatalog.isExcludedUiToken("com.instagram.android:id/clips_viewer_view_pager"))

        // In-player icon buttons (like reel_dyn_comment) must NOT disable Shorts detection,
        // while real overlay drawers (engagement_panel, comment_list, direct_thread) DO disable it.
        assertFalse(TrackedAppCatalog.isOpenOverlayExclusionToken("com.google.android.youtube:id/reel_dyn_comment"))
        assertTrue(TrackedAppCatalog.isOpenOverlayExclusionToken("com.google.android.youtube:id/engagement_panel"))
        assertTrue(TrackedAppCatalog.isOpenOverlayExclusionToken("com.zhiliaoapp.musically:id/comment_list"))

        // Multi-app player matching across YouTube, Facebook, Snapchat, X, Reddit, Pinterest, LinkedIn
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.google.android.youtube",
                listOf("com.google.android.youtube:id/reel_recycler")
            )
        )
        assertFalse(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.google.android.youtube",
                listOf("com.google.android.youtube:id/reel_shelf")
            )
        )
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.facebook.katana",
                listOf("com.facebook.katana:id/fb_shorts_viewer")
            )
        )
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.snapchat.android",
                listOf("com.snapchat.android:id/spotlight_view_pager")
            )
        )
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.twitter.android",
                listOf("com.twitter.android:id/immersive_video_pager")
            )
        )
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.reddit.frontpage",
                listOf("com.reddit.frontpage:id/watch_feed")
            )
        )
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.pinterest",
                listOf("com.pinterest:id/watch_feed")
            )
        )

        // Strict cue fallback applies ONLY to YouTube Shorts & X Immersive Video (never Instagram/Facebook Home feeds!)
        assertFalse(TrackedAppCatalog.supportsStrictCueFallback("com.instagram.android"))
        assertFalse(TrackedAppCatalog.supportsStrictCueFallback("com.facebook.katana"))
        assertTrue(TrackedAppCatalog.supportsStrictCueFallback("com.google.android.youtube"))
        assertTrue(TrackedAppCatalog.supportsStrictCueFallback("com.twitter.android"))

        assertTrue(TrackedAppCatalog.matchesPrimaryShortCue("com.google.android.youtube", "Remix this short"))
        assertTrue(TrackedAppCatalog.matchesSecondaryShortCue("com.google.android.youtube", "Like this video"))
        assertTrue(TrackedAppCatalog.matchesPrimaryShortCue("com.twitter.android", "Pause video"))
        assertTrue(TrackedAppCatalog.matchesSecondaryShortCue("com.twitter.android", "Unmute audio"))
        assertTrue(TrackedAppCatalog.isRegularWatchScreenToken("com.google.android.youtube:id/watch_next_list"))
        assertTrue(TrackedAppCatalog.isRegularWatchScreenToken("com.instagram.android:id/feed_timeline"))
        assertTrue(TrackedAppCatalog.isRegularWatchScreenToken("com.instagram.android:id/row_feed_profile_header"))
        assertTrue(TrackedAppCatalog.isRegularWatchScreenToken("com.twitter.android:id/tweet_text"))
        assertFalse(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.instagram.android",
                listOf("com.instagram.android:id/clips_video_container")
            )
        )
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.instagram.android",
                listOf("com.instagram.android:id/clips_viewer_view_pager")
            )
        )
        assertTrue(TrackedAppCatalog.isBrowserPackage("com.chrome.dev"))
        assertFalse(TrackedAppCatalog.isExcludedUiToken("com.pinterest:id/story_pin"))
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.linkedin.android",
                listOf("com.linkedin.android:id/short_video_player")
            )
        )
        assertTrue(
            TrackedAppCatalog.matchesReelSurfaceHint(
                "com.instagram.barcelona",
                listOf("com.instagram.barcelona:id/barcelona_video")
            )
        )

        // Study/surf mode applies to YouTube long video & normal web surfing; social mode applies to Shorts & true social apps
        assertEquals(
            com.reelcounter.app.domain.model.EmotionMeterMode.STUDY_AND_SURF,
            TrackedAppCatalog.resolveEmotionMeterMode("com.google.android.youtube", isInReelSurface = false)
        )
        assertEquals(
            com.reelcounter.app.domain.model.EmotionMeterMode.SOCIAL_REACTIVE,
            TrackedAppCatalog.resolveEmotionMeterMode("com.google.android.youtube", isInReelSurface = true)
        )
        assertEquals(
            com.reelcounter.app.domain.model.EmotionMeterMode.STUDY_AND_SURF,
            TrackedAppCatalog.resolveEmotionMeterMode("com.android.chrome", isInReelSurface = false)
        )
        assertEquals(
            com.reelcounter.app.domain.model.EmotionMeterMode.SOCIAL_REACTIVE,
            TrackedAppCatalog.resolveEmotionMeterMode("com.instagram.android", isInReelSurface = false)
        )
        assertEquals(
            com.reelcounter.app.domain.model.EmotionMeterMode.SOCIAL_REACTIVE,
            TrackedAppCatalog.resolveEmotionMeterMode("com.twitter.android", isInReelSurface = false)
        )
        assertTrue(TrackedAppCatalog.isYoutubeControlsOverlayToken("com.google.android.youtube:id/youtube_controls_overlay"))
        assertTrue(TrackedAppCatalog.isYoutubeFullscreenPlayerToken("com.google.android.youtube:id/watch_player"))
    }

    @Test
    fun `recycled pager keeps counting full vertical swipes when fromIndex stays zero`() {
        val sm = ReelTransitionStateMachine() // uses default 1200ms cooldown
        sm.onForegroundPackageChanged("com.twitter.android", isTrackedSocialApp = true, nowMs = 10_000L)
        assertTrue(sm.onVerticalScrollCandidate(12_000L, surfaceConfirmed = true, fromIndex = 0, scrollDeltaY = 480))
        // Bounce inside 1200ms cooldown -> ignored
        assertFalse(sm.onVerticalScrollCandidate(12_700L, surfaceConfirmed = true, fromIndex = 0, scrollDeltaY = 480))
        // Micro jitter at same index < 90px after cooldown -> ignored
        assertFalse(sm.onVerticalScrollCandidate(14_000L, surfaceConfirmed = true, fromIndex = 0, scrollDeltaY = 20))
        // Full vertical swipe past 1200ms cooldown -> counts even if recycled pager kept fromIndex = 0
        assertTrue(sm.onVerticalScrollCandidate(14_200L, surfaceConfirmed = true, fromIndex = 0, scrollDeltaY = 520))
        assertEquals(2, sm.snapshot().sessionReels)
    }
}
