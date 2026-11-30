package com.reelcounter.app.domain.detection

import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class AdaptiveBudgetResult(
    val scale: Float,
    val awayRatio: Float,
    val effectiveReelLimit: Int,
    val effectiveTimeLimitSeconds: Long
)

/**
 * Computes the adaptive re-entry expression pipeline shrink factor based on:
 * - how much of the daily quota (`usageRatioAtLastExit`) was already spent, and
 * - how much of the remaining time left today (`awayMs / remainingDayMs`) elapsed before returning.
 *
 * Rules:
 * - First visit of day or <25% quota spent: `1.00f` (100% of initial limit).
 * - Moderate under-limit usage (`25%..74%`, e.g. 50%):
 *     - return under `50%` of remaining day -> `0.50f` (shrinks pipeline to 50%)
 *     - return at/after `50%` of remaining day -> `0.75f` (shrinks pipeline to 75%)
 * - Heavy under-limit usage (`75%..99%`):
 *     - early threshold = `1 - usageRatio` (at 75% used -> `25%` of remaining day)
 *     - return under `1 - usageRatio` (too early) -> `(1 - usageRatio)` (e.g. `25%` left of limit)
 *     - return between `1 - usageRatio` and `usageRatio` -> `0.50f`
 *     - return after `usageRatio` -> `0.75f`
 * - Over-limit usage (`>= 100%`, e.g. 125%+):
 *     - remaining day divided into `25` equal pieces; every piece stayed away recovers `+1%` (`0.01f`)
 *     - capped strictly at `0.25f` max recovery even for full-day wait (`10` pieces -> `10%`, e.g. `5` of `50` reels).
 *     - zero pieces waited recovers `0.00f`, guarded safely with a minimum `1` reel / `30s` floor.
 */
object AdaptiveExpressionBudget {

    const val OVER_LIMIT_RECOVERY_PIECES = 25

    fun compute(
        baseReelLimit: Int,
        baseTimeLimitMinutes: Int,
        usageRatioAtExit: Float,
        lastExitMs: Long,
        nowMs: Long,
        endOfExitDayMs: Long,
        isSameDayAsExit: Boolean
    ): AdaptiveBudgetResult {
        val safeBaseReels = baseReelLimit.coerceAtLeast(1)
        val safeBaseTimeSec = (baseTimeLimitMinutes.coerceAtLeast(1) * 60L)

        if (!isSameDayAsExit || lastExitMs <= 0L || nowMs <= lastExitMs) {
            return AdaptiveBudgetResult(
                scale = 1.0f,
                awayRatio = 1.0f,
                effectiveReelLimit = safeBaseReels,
                effectiveTimeLimitSeconds = safeBaseTimeSec
            )
        }

        val clampedUsage = usageRatioAtExit.coerceAtLeast(0f)
        if (clampedUsage < 0.25f) {
            return AdaptiveBudgetResult(
                scale = 1.0f,
                awayRatio = 1.0f,
                effectiveReelLimit = safeBaseReels,
                effectiveTimeLimitSeconds = safeBaseTimeSec
            )
        }

        val remainingDayMs = (endOfExitDayMs - lastExitMs).coerceAtLeast(1_000L)
        val awayMs = (nowMs - lastExitMs).coerceAtLeast(0L)
        val awayRatio = (awayMs.toFloat() / remainingDayMs.toFloat()).coerceIn(0f, 1f)

        val scale = when {
            clampedUsage >= 1.0f -> {
                val piecesPassed = ((awayRatio * OVER_LIMIT_RECOVERY_PIECES.toFloat()) + 0.005f)
                    .toInt()
                    .coerceIn(0, OVER_LIMIT_RECOVERY_PIECES)
                (piecesPassed / 100.0f).coerceIn(0.0f, 0.25f)
            }
            clampedUsage >= 0.75f -> {
                val earlyThreshold = (1.0f - clampedUsage).coerceIn(0.05f, 0.25f)
                when {
                    awayRatio < earlyThreshold -> earlyThreshold
                    awayRatio < clampedUsage -> 0.50f
                    else -> 0.75f
                }
            }
            else -> {
                val midThreshold = clampedUsage.coerceIn(0.45f, 0.65f)
                if (awayRatio < midThreshold) 0.50f else 0.75f
            }
        }

        val effReels = if (scale <= 0f) {
            1
        } else {
            (safeBaseReels * scale).roundToInt().coerceAtLeast(1)
        }
        val effTimeSec = if (scale <= 0f) {
            30L
        } else {
            (safeBaseTimeSec * scale).roundToLong().coerceAtLeast(30L)
        }

        return AdaptiveBudgetResult(
            scale = scale,
            awayRatio = awayRatio,
            effectiveReelLimit = effReels,
            effectiveTimeLimitSeconds = effTimeSec
        )
    }
}
