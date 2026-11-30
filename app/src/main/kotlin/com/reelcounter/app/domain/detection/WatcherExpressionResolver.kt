package com.reelcounter.app.domain.detection

import com.reelcounter.app.domain.model.DynamicIslandState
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
 *   - On every reel scroll (`sameReelSeconds < 10s`), squeezes eyes shut in anger (FRUSTRATED).
 *   - After 10s without scrolling (`10s..34s`), opens eyes glaring fiercely (ANGRY).
 *   - Scrolling again immediately closes/squeezes eyes in anger for another 10s, while lingering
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
        if (isSessionJustEnded && !state.isOverLimit) {
            return WatcherExpression.LOVE
        }

        val maxProgress = maxOf(state.reelProgress, state.timeProgress)
        val isExtreme3xOver = maxProgress >= 3.0f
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

        // At 3x+ limit, scrolling a new reel triggers a 10s squeezed-eye anger pulse,
        // then eyes open fiercely (ANGRY) at 10s..34s, then step into tired/sleep stages from 35s->120s.
        if (isExtreme3xOver) {
            return when {
                dwellSeconds < 10L -> WatcherExpression.FRUSTRATED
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
            return if (state.isOverLimit || maxProgress >= 0.72f) {
                WatcherExpression.WORRIED
            } else {
                WatcherExpression.SUSPICIOUS
            }
        }

        val phase = (state.sessionSeconds.coerceAtLeast(0L) % 28L).toInt()

        // Fresh app open grace window: don't jump straight to ANGRY at 1x..2.9x limit
        if (state.sessionSeconds < 8L && state.sessionReels <= 1) {
            return when {
                state.isOverLimit -> WatcherExpression.WORRIED
                state.isInReelSurface -> WatcherExpression.WATCHING
                else -> WatcherExpression.CALM
            }
        }

        if (state.isOverLimit) {
            val angryReelTrigger = (bingeThreshold.coerceAtLeast(6) * 1.3f).roundToInt()
            val heavyBinge = state.sessionReels >= angryReelTrigger ||
                state.sessionSeconds >= 480L ||
                maxProgress >= 2.0f
            val midSessionOver = state.sessionReels >= 6 || state.sessionSeconds >= 60L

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

        if (maxProgress >= 0.85f) {
            return if (phase < 18) WatcherExpression.WORRIED else WatcherExpression.SUSPICIOUS
        }
        if (maxProgress >= 0.72f) {
            return if (phase < 16) WatcherExpression.TIRED else WatcherExpression.WATCHING
        }

        if (state.sessionReels >= 25) {
            return when (phase) {
                in 0..10 -> WatcherExpression.DIZZY
                in 11..18 -> WatcherExpression.SUSPICIOUS
                in 19..23 -> WatcherExpression.TIRED
                else -> WatcherExpression.WATCHING
            }
        }
        if (state.sessionReels >= 12) {
            return if (phase < 18) WatcherExpression.SUSPICIOUS else WatcherExpression.WATCHING
        }
        if (state.isInReelSurface && state.sessionReels >= 3) {
            return if (phase in 12..16) WatcherExpression.AMUSED else WatcherExpression.WATCHING
        }
        if (state.sessionSeconds >= 8L && phase in 16..20) {
            return WatcherExpression.AMUSED
        }
        return WatcherExpression.CALM
    }
}
