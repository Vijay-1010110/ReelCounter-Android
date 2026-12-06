package com.reelcounter.app.domain.detection

import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.EmotionMeterMode
import com.reelcounter.app.domain.model.WatcherExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WatcherExpressionResolverTest {

    private fun baseState(
        sessionSeconds: Long = 30L,
        sessionReels: Int = 0,
        todayTotalReels: Int = 0,
        dailyReelLimit: Int = 50,
        todayTotalSeconds: Long = 0L,
        dailyTimeLimitSeconds: Long = 3600L,
        isInReelSurface: Boolean = false
    ) = DynamicIslandState(
        isVisible = true,
        sessionSeconds = sessionSeconds,
        sessionReels = sessionReels,
        todayTotalReels = todayTotalReels,
        dailyReelLimit = dailyReelLimit,
        todayTotalSeconds = todayTotalSeconds,
        dailyTimeLimitSeconds = dailyTimeLimitSeconds,
        isInReelSurface = isInReelSurface
    )

    @Test
    fun `resolves progressive 120s same-reel fatigue stages and wakes on swipe`() {
        val watching = baseState(sessionSeconds = 30L, sessionReels = 4, isInReelSurface = true)
        assertEquals(WatcherExpression.CALM, WatcherExpressionResolver.resolve(baseState(sessionSeconds = 10L)))
        assertEquals(WatcherExpression.WATCHING, WatcherExpressionResolver.resolve(watching))
        // Brief joyful flash during active watching cycle (phase 12..16 -> AMUSED)
        assertEquals(
            WatcherExpression.AMUSED,
            WatcherExpressionResolver.resolve(watching.copy(sessionSeconds = 40L))
        )

        // Progressive dwell stages across 0s -> 120s (sleep ONLY activates at 120s+)
        assertEquals(
            WatcherExpression.SUSPICIOUS,
            WatcherExpressionResolver.resolve(watching, sameReelSeconds = 40L)
        )
        assertEquals(
            WatcherExpression.TIRED,
            WatcherExpressionResolver.resolve(watching, sameReelSeconds = 65L)
        )
        assertEquals(
            WatcherExpression.DROWSY,
            WatcherExpressionResolver.resolve(watching, sameReelSeconds = 95L)
        )
        // Still drowsy at 119s—sleeping activates only after 120 seconds!
        assertEquals(
            WatcherExpression.DROWSY,
            WatcherExpressionResolver.resolve(watching, sameReelSeconds = 119L)
        )
        assertEquals(
            WatcherExpression.SLEEPING,
            WatcherExpressionResolver.resolve(watching, sameReelSeconds = 120L)
        )

        // Swiping to a new reel wakes the Watcher cleanly with a SURPRISED perk-up reaction
        assertEquals(
            WatcherExpression.SURPRISED,
            WatcherExpressionResolver.resolve(watching, sameReelSeconds = 0L, justSwipedWake = true)
        )
    }

    @Test
    fun `exceeding 3x limit closes eyes on scroll for 3s then opens angry then sleeps at 120s`() {
        val tripleOver = baseState(
            sessionSeconds = 300L,
            sessionReels = 25,
            todayTotalReels = 155,
            dailyReelLimit = 50,
            isInReelSurface = true
        )

        // Immediately on scroll (0..2s): eyes squeeze shut in anger (FRUSTRATED)
        assertEquals(
            WatcherExpression.FRUSTRATED,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 0L)
        )
        assertEquals(
            WatcherExpression.FRUSTRATED,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 2L)
        )

        // After 3s without scrolling (3..34s): eyes open glaring fiercely (ANGRY)
        assertEquals(
            WatcherExpression.ANGRY,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 3L)
        )
        assertEquals(
            WatcherExpression.ANGRY,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 30L)
        )

        // Progressive fatigue stages if still not scrolling -> sleep only at 120s+
        assertEquals(
            WatcherExpression.WORRIED,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 40L)
        )
        assertEquals(
            WatcherExpression.TIRED,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 65L)
        )
        assertEquals(
            WatcherExpression.DROWSY,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 95L)
        )
        assertEquals(
            WatcherExpression.SLEEPING,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 120L)
        )

        // When user scrolls again -> eyes immediately squeeze shut angry again!
        assertEquals(
            WatcherExpression.FRUSTRATED,
            WatcherExpressionResolver.resolve(tripleOver, sameReelSeconds = 0L)
        )
    }

    @Test
    fun `over-limit starts gentle on app open and cycles instead of staying stuck angry`() {
        // Fresh app open even when today's total already crossed limit (1.3x): opens with WORRIED, never ANGRY
        val freshOverLimit = baseState(
            sessionSeconds = 3L,
            sessionReels = 0,
            todayTotalReels = 65,
            dailyReelLimit = 50
        )
        assertEquals(WatcherExpression.WORRIED, WatcherExpressionResolver.resolve(freshOverLimit))

        // Heavy active over-limit binge (below 3x) cycles dynamically across moods instead of locking ANGRY
        assertEquals(
            WatcherExpression.ANGRY,
            WatcherExpressionResolver.resolve(
                baseState(sessionSeconds = 56L * 1 + 2L, sessionReels = 28, todayTotalReels = 75, dailyReelLimit = 50),
                bingeThreshold = 20
            )
        )
        assertEquals(
            WatcherExpression.FRUSTRATED,
            WatcherExpressionResolver.resolve(
                baseState(sessionSeconds = 56L * 1 + 9L, sessionReels = 28, todayTotalReels = 75, dailyReelLimit = 50),
                bingeThreshold = 20
            )
        )
        assertEquals(
            WatcherExpression.SUSPICIOUS,
            WatcherExpressionResolver.resolve(
                baseState(sessionSeconds = 56L * 1 + 16L, sessionReels = 28, todayTotalReels = 75, dailyReelLimit = 50),
                bingeThreshold = 20
            )
        )
        assertEquals(
            WatcherExpression.WORRIED,
            WatcherExpressionResolver.resolve(
                baseState(sessionSeconds = 56L * 1 + 22L, sessionReels = 28, todayTotalReels = 75, dailyReelLimit = 50),
                bingeThreshold = 20
            )
        )
        assertEquals(
            WatcherExpression.DIZZY,
            WatcherExpressionResolver.resolve(
                baseState(sessionSeconds = 56L * 1 + 26L, sessionReels = 28, todayTotalReels = 75, dailyReelLimit = 50),
                bingeThreshold = 20
            )
        )

        // Ending under limit triggers LOVE
        assertEquals(
            WatcherExpression.LOVE,
            WatcherExpressionResolver.resolve(
                baseState(todayTotalReels = 30, dailyReelLimit = 50),
                isSessionJustEnded = true
            )
        )
    }

    @Test
    fun `youtube long video and surfing meter never emits antagonistic expressions`() {
        val antagonistic = setOf(
            WatcherExpression.ANGRY,
            WatcherExpression.FRUSTRATED,
            WatcherExpression.WORRIED,
            WatcherExpression.SUSPICIOUS,
            WatcherExpression.DIZZY
        )
        for (sec in listOf(2L, 15L, 28L, 120L, 600L, 3000L)) {
            val studyState = DynamicIslandState(
                isVisible = true,
                activePackageName = "com.google.android.youtube",
                sessionSeconds = sec,
                todayTotalSeconds = 9_000L,
                todayTotalReels = 220,
                dailyReelLimit = 50,
                isInReelSurface = false,
                emotionMeterMode = EmotionMeterMode.STUDY_AND_SURF,
                expressionScale = 0.20f
            )
            val expr = WatcherExpressionResolver.resolve(studyState, sameReelSeconds = 1L)
            assertFalse("Unexpected $expr during YouTube study mode at ${sec}s", expr in antagonistic)
        }
    }
}
