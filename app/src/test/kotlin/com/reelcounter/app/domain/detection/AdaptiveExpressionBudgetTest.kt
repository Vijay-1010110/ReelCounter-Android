package com.reelcounter.app.domain.detection

import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.WatcherExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveExpressionBudgetTest {

    private val exitMs = 1_000_000L
    private val remainingMs = 10_000_000L
    private val endOfDayMs = exitMs + remainingMs

    @Test
    fun `50 percent usage shrinks pipeline to 50 percent early and 75 percent late`() {
        val early = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 0.50f,
            lastExitMs = exitMs,
            nowMs = exitMs + (remainingMs * 0.30).toLong(),
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.50f, early.scale, 0.001f)
        assertEquals(25, early.effectiveReelLimit)

        val late = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 0.50f,
            lastExitMs = exitMs,
            nowMs = exitMs + (remainingMs * 0.65).toLong(),
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.75f, late.scale, 0.001f)
        assertEquals(38, late.effectiveReelLimit)
    }

    @Test
    fun `75 percent usage applies early 25 percent penalty moderate 50 percent and late 75 percent`() {
        val tooEarly = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 0.75f,
            lastExitMs = exitMs,
            nowMs = exitMs + (remainingMs * 0.15).toLong(),
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.25f, tooEarly.scale, 0.001f)

        val moderate = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 0.75f,
            lastExitMs = exitMs,
            nowMs = exitMs + (remainingMs * 0.50).toLong(),
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.50f, moderate.scale, 0.001f)

        val longWait = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 0.75f,
            lastExitMs = exitMs,
            nowMs = exitMs + (remainingMs * 0.85).toLong(),
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.75f, longWait.scale, 0.001f)
    }

    @Test
    fun `over-limit usage divides remaining day into 25 pieces capped at 25 percent`() {
        val zeroWait = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 1.25f,
            lastExitMs = exitMs,
            nowMs = exitMs + 5_000L,
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.00f, zeroWait.scale, 0.001f)
        assertTrue(zeroWait.effectiveReelLimit >= 1)
        assertTrue(zeroWait.effectiveTimeLimitSeconds >= 30L)

        // 10/25 of remaining day -> 10% scale -> 5 reels of 50
        val tenPieces = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 1.25f,
            lastExitMs = exitMs,
            nowMs = exitMs + (remainingMs * 0.41).toLong(),
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.10f, tenPieces.scale, 0.001f)
        assertEquals(5, tenPieces.effectiveReelLimit)

        // Full remaining day wait cannot recover past 25% cap after over-limit usage
        val maxWait = AdaptiveExpressionBudget.compute(
            baseReelLimit = 50,
            baseTimeLimitMinutes = 60,
            usageRatioAtExit = 1.25f,
            lastExitMs = exitMs,
            nowMs = endOfDayMs - 100L,
            endOfExitDayMs = endOfDayMs,
            isSameDayAsExit = true
        )
        assertEquals(0.25f, maxWait.scale, 0.001f)
    }

    @Test
    fun `shrunken 10 percent pipeline progresses smoothly across expressions on re-entry`() {
        fun shrunkenState(sessionReels: Int, sessionSec: Long) = DynamicIslandState(
            isVisible = true,
            activePackageName = "com.google.android.youtube",
            sessionSeconds = sessionSec,
            sessionReels = sessionReels,
            todayTotalSeconds = 4000L + sessionSec,
            todayTotalReels = 62 + sessionReels,
            dailyReelLimit = 50,
            dailyTimeLimitSeconds = 3600L,
            isInReelSurface = true,
            expressionScale = 0.10f,
            effectiveExpressionReels = 5,
            effectiveExpressionTimeSeconds = 360L
        )

        // Re-entry start -> gentle WORRIED warning, not immediate extreme lock
        assertEquals(WatcherExpression.WORRIED, WatcherExpressionResolver.resolve(shrunkenState(0, 2L)))

        // At 4/5 reels (80% of shrunken 5-reel limit, phase < 16) -> TIRED
        assertEquals(WatcherExpression.TIRED, WatcherExpressionResolver.resolve(shrunkenState(4, 10L)))

        // At 5/5 reels (100% of shrunken limit) -> enters over-limit cycle (ANGRY / FRUSTRATED)
        val atCap = WatcherExpressionResolver.resolve(shrunkenState(5, 29L))
        assertTrue(atCap == WatcherExpression.ANGRY || atCap == WatcherExpression.FRUSTRATED)

        // At 15/5 (3x shrunken limit) -> 3s eye-close pulse on scroll (0..2s) then open glared ANGRY (3s+)
        assertEquals(
            WatcherExpression.FRUSTRATED,
            WatcherExpressionResolver.resolve(shrunkenState(15, 60L), sameReelSeconds = 1L)
        )
        assertEquals(
            WatcherExpression.ANGRY,
            WatcherExpressionResolver.resolve(shrunkenState(15, 63L), sameReelSeconds = 4L)
        )
    }
}
