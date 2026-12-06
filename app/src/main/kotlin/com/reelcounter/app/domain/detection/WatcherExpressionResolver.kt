package com.reelcounter.app.domain.detection

import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.EmotionMeterMode
import com.reelcounter.app.domain.model.WatcherExpression
import kotlin.math.roundToInt

/**
 * Pure, time- & event-driven emotional resolver mapping [DynamicIslandState] and live dwell telemetry
 * into dynamic [WatcherExpression] states.
 *
 * Dynamics:
 * - Dwell on the same reel passes progressively through fatigue stages across 120 seconds:
 *   35s..59s (settling WORRIED/SUSPICIOUS) -> 60s..89s (TIRED) -> 90s..119s (DROWSY) -> 120s+ (SLEEPING).
 * - Swiping to a new reel wakes the Watcher (SURPRISED -> WATCHING).
 * - When daily reels or time exceed 3x (300%+) of limit:
 *   - On every reel scroll (`sameReelSeconds < 3s`), squeezes eyes shut in anger (FRUSTRATED).
 *   - After 3s without scrolling (`3s..34s`), opens eyes glaring fiercely (ANGRY).
 *   - Scrolling again immediately closes/squeezes eyes in anger for another 3s, while lingering
 *     beyond 35s->120s still moves smoothly through tired stages into sleep.
 */
object WatcherExpressionResolver {

    fun resolve(
        state: DynamicIslandState,
        idleSeconds: Long = 0L,
        sameReelSeconds: Long = idleSeconds,
        isSessionJustEnded: Boolean = false,
        bingeThreshold: Int = 20,
        isFastBurst: Boolean = false,
        justSwipedWake: Boolean = false
    ): WatcherExpression {
        if (state.emotionMeterMode == EmotionMeterMode.STUDY_AND_SURF) {
            return resolveStudyAndSurf(
                state = state,
                idleSeconds = maxOf(idleSeconds, sameReelSeconds),
                isSessionJustEnded = isSessionJustEnded,
                justSwipedWake = justSwipedWake
            )
        }

        if (isSessionJustEnded && !state.isOverLimit) {
            return WatcherExpression.LOVE
        }

        val isShrunkPipeline = state.expressionScale < 0.999f
        val todayMax = maxOf(state.reelProgress, state.timeProgress)
        val effectiveReelLimit = state.activeExpressionReelLimit.coerceAtLeast(1)
        val effectiveTimeLimitSec = state.activeExpressionTimeLimitSeconds.coerceAtLeast(30L)
        val sessionMaxProgress = maxOf(
            state.sessionReels.toFloat() / effectiveReelLimit.toFloat(),
            state.sessionSeconds.toFloat() / effectiveTimeLimitSec.toFloat()
        )
        val maxProgress = if (isShrunkPipeline) {
            maxOf(sessionMaxProgress, if (todayMax < 1.0f) todayMax else 0f)
        } else {
            todayMax
        }
        val effectiveOverLimit = if (isShrunkPipeline) {
            sessionMaxProgress >= 1.0f || state.isOverLimit
        } else {
            state.isOverLimit
        }
        val effectiveReached1xInSession = if (isShrunkPipeline) sessionMaxProgress >= 1.0f else state.isOverLimit
        val isExtreme3xOver = if (isShrunkPipeline) {
            sessionMaxProgress >= 3.0f || (todayMax >= 3.0f && sessionMaxProgress >= 1.0f)
        } else {
            todayMax >= 3.0f
        }
        val dwellSeconds = maxOf(idleSeconds, sameReelSeconds)

        // Sleep activates strictly after 120 seconds on the same reel / idle,
        // stepping through clear fatigue stages in between.
        if (dwellSeconds >= 120L) {
            return WatcherExpression.SLEEPING
        }
        if (dwellSeconds >= 90L) {
            return WatcherExpression.DROWSY
        }
        if (dwellSeconds >= 60L) {
            return WatcherExpression.TIRED
        }

        // At 3x+ limit, scrolling a new reel triggers a 3s squeezed-eye anger pulse,
        // then eyes open fiercely (ANGRY) at 3s..34s, then step into tired/sleep stages from 35s->120s.
        if (isExtreme3xOver) {
            return when {
                dwellSeconds < 3L -> WatcherExpression.FRUSTRATED
                dwellSeconds < 35L -> WatcherExpression.ANGRY
                else -> WatcherExpression.WORRIED
            }
        }

        // Wake-up reaction when swiping after TIRED/DROWSY/SLEEPING, or rapid swipe bursts
        if (justSwipedWake || isFastBurst) {
            return WatcherExpression.SURPRISED
        }

        // Intermediate linger stage (35s..59s) before TIRED (60s) -> DROWSY (90s) -> SLEEPING (120s)
        if (dwellSeconds >= 35L) {
            return if (effectiveOverLimit || maxProgress >= 0.72f) {
                WatcherExpression.WORRIED
            } else {
                WatcherExpression.SUSPICIOUS
            }
        }

        val phase = (state.sessionSeconds.coerceAtLeast(0L) % 28L).toInt()

        // Fresh app open grace window: don't jump straight to ANGRY at 1x..2.9x limit
        if (state.sessionSeconds < 8L && state.sessionReels <= 1 && !effectiveReached1xInSession) {
            return when {
                effectiveOverLimit -> WatcherExpression.WORRIED
                state.isInReelSurface -> WatcherExpression.WATCHING
                else -> WatcherExpression.CALM
            }
        }

        if (effectiveReached1xInSession || (state.isOverLimit && (!isShrunkPipeline || state.sessionReels >= effectiveReelLimit))) {
            val scaledBinge = if (isShrunkPipeline) {
                effectiveReelLimit.coerceAtLeast(2)
            } else {
                (bingeThreshold.coerceAtLeast(6) * 1.3f).roundToInt()
            }
            val heavyBinge = state.sessionReels >= scaledBinge ||
                state.sessionSeconds >= 480L ||
                maxProgress >= 2.0f
            val midSessionOver = if (isShrunkPipeline) {
                sessionMaxProgress >= 1.0f || state.sessionReels >= maxOf(2, effectiveReelLimit / 2)
            } else {
                state.sessionReels >= 6 || state.sessionSeconds >= 60L
            }

            return when {
                heavyBinge -> when (phase) {
                    in 0..5 -> WatcherExpression.ANGRY
                    in 6..12 -> WatcherExpression.FRUSTRATED
                    in 13..19 -> WatcherExpression.SUSPICIOUS
                    in 20..24 -> WatcherExpression.WORRIED
                    else -> WatcherExpression.DIZZY
                }
                midSessionOver -> when (phase) {
                    in 0..6 -> WatcherExpression.FRUSTRATED
                    in 7..13 -> WatcherExpression.SUSPICIOUS
                    in 14..21 -> WatcherExpression.WORRIED
                    else -> WatcherExpression.TIRED
                }
                else -> if (phase < 16) WatcherExpression.WORRIED else WatcherExpression.SUSPICIOUS
            }
        }

        // Already over daily total on a shrunk re-entry while still within the shrunk session allowance:
        // scale smoothly through CALM/WATCHING -> TIRED (72%) -> WORRIED (85%) instead of prematurely locking!
        if (maxProgress >= 0.85f) {
            return if (phase < 18) WatcherExpression.WORRIED else WatcherExpression.SUSPICIOUS
        }
        if (maxProgress >= 0.72f) {
            return if (phase < 16) WatcherExpression.TIRED else WatcherExpression.WATCHING
        }

        val dizzyReels = if (isShrunkPipeline) {
            maxOf(4, (effectiveReelLimit * 0.6f).roundToInt())
        } else {
            25
        }
        val sideEyeReels = if (isShrunkPipeline) {
            maxOf(2, (effectiveReelLimit * 0.4f).roundToInt())
        } else {
            12
        }

        if (state.sessionReels >= dizzyReels) {
            return when (phase) {
                in 0..10 -> WatcherExpression.DIZZY
                in 11..18 -> WatcherExpression.SUSPICIOUS
                in 19..23 -> WatcherExpression.TIRED
                else -> WatcherExpression.WATCHING
            }
        }
        if (state.sessionReels >= sideEyeReels) {
            return if (phase < 18) WatcherExpression.SUSPICIOUS else WatcherExpression.WATCHING
        }
        if (isShrunkPipeline && state.isOverLimit) {
            // Re-entered over-limit with e.g. 5-reel scaled budget, early reels 1..2
            return if (state.sessionReels >= 1) WatcherExpression.SUSPICIOUS else WatcherExpression.WORRIED
        }
        if (state.isInReelSurface && state.sessionReels >= 3) {
            return if (phase in 12..16) WatcherExpression.AMUSED else WatcherExpression.WATCHING
        }
        if (state.sessionSeconds >= 8L && phase in 16..20) {
            return WatcherExpression.AMUSED
        }
        return WatcherExpression.CALM
    }

    /**
     * Separate calm emotion meter for YouTube Long Video (study/learning) and normal surfing:
     * never returns ANGRY, FRUSTRATED, WORRIED, SUSPICIOUS, or DIZZY.
     */
    private fun resolveStudyAndSurf(
        state: DynamicIslandState,
        idleSeconds: Long,
        isSessionJustEnded: Boolean,
        justSwipedWake: Boolean
    ): WatcherExpression {
        if (isSessionJustEnded) return WatcherExpression.LOVE
        if (idleSeconds >= 180L) return WatcherExpression.SLEEPING
        if (idleSeconds >= 120L) return WatcherExpression.DROWSY
        if (justSwipedWake) return WatcherExpression.AMUSED

        val phase = (state.sessionSeconds.coerceAtLeast(0L) % 30L).toInt()
        // Long continuous study stretch (45m+) gives only a gentle eye-rest blink, zero anger
        if (state.sessionSeconds >= 2700L || state.timeProgress >= 1.5f) {
            return if (phase < 10) WatcherExpression.TIRED else WatcherExpression.CALM
        }
        if (state.sessionSeconds >= 20L) {
            return when {
                phase < 18 -> WatcherExpression.CALM
                phase < 26 -> WatcherExpression.WATCHING
                else -> WatcherExpression.AMUSED
            }
        }
        return WatcherExpression.CALM
    }
}
