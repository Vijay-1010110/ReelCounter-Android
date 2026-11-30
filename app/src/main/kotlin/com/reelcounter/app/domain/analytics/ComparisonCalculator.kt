package com.reelcounter.app.domain.analytics

import com.reelcounter.app.domain.model.DailyTotalSummary
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TrendDirection {
    IMPROVED,
    WORSE,
    STEADY
}

data class DayOverDayComparison(
    val reelDeltaCount: Int,
    val reelDeltaPercent: Int?,
    val timeDeltaSeconds: Long,
    val timeDeltaPercent: Int?,
    val opensDeltaCount: Int,
    val avgSessionDeltaSeconds: Long,
    val trendDirection: TrendDirection,
    val headlineDescription: String,
    val secondaryDescriptions: List<String>
)

object ComparisonCalculator {

    fun compare(today: DailyTotalSummary, yesterday: DailyTotalSummary): DayOverDayComparison {
        val reelDeltaCount = today.totalReels - yesterday.totalReels
        val reelDeltaPercent = percentChange(yesterday.totalReels.toLong(), today.totalReels.toLong())

        val timeDeltaSeconds = today.totalScreenTimeSeconds - yesterday.totalScreenTimeSeconds
        val timeDeltaPercent = percentChange(yesterday.totalScreenTimeSeconds, today.totalScreenTimeSeconds)

        val opensDeltaCount = today.totalOpens - yesterday.totalOpens
        val avgSessionDeltaSeconds = today.avgSessionSeconds - yesterday.avgSessionSeconds

        val trendDirection = when {
            yesterday.totalReels == 0 && yesterday.totalScreenTimeSeconds == 0L -> TrendDirection.STEADY
            (reelDeltaPercent != null && reelDeltaPercent <= -5) ||
                (timeDeltaPercent != null && timeDeltaPercent <= -5) -> TrendDirection.IMPROVED
            (reelDeltaPercent != null && reelDeltaPercent >= 5) ||
                (timeDeltaPercent != null && timeDeltaPercent >= 5) -> TrendDirection.WORSE
            else -> TrendDirection.STEADY
        }

        val headline = buildHeadline(today, yesterday, reelDeltaPercent, timeDeltaPercent)
        val secondary = buildSecondaryDescriptions(
            today = today,
            yesterday = yesterday,
            timeDeltaSeconds = timeDeltaSeconds,
            timeDeltaPercent = timeDeltaPercent,
            opensDeltaCount = opensDeltaCount,
            avgSessionDeltaSeconds = avgSessionDeltaSeconds
        )

        return DayOverDayComparison(
            reelDeltaCount = reelDeltaCount,
            reelDeltaPercent = reelDeltaPercent,
            timeDeltaSeconds = timeDeltaSeconds,
            timeDeltaPercent = timeDeltaPercent,
            opensDeltaCount = opensDeltaCount,
            avgSessionDeltaSeconds = avgSessionDeltaSeconds,
            trendDirection = trendDirection,
            headlineDescription = headline,
            secondaryDescriptions = secondary
        )
    }

    fun percentChange(previous: Long, current: Long): Int? {
        if (previous <= 0L) return null
        return (((current - previous).toDouble() / previous.toDouble()) * 100.0).roundToInt()
    }

    private fun buildHeadline(
        today: DailyTotalSummary,
        yesterday: DailyTotalSummary,
        reelDeltaPct: Int?,
        timeDeltaPct: Int?
    ): String {
        if (yesterday.totalReels == 0 && yesterday.totalScreenTimeSeconds == 0L) {
            return if (today.totalReels == 0 && today.totalScreenTimeSeconds == 0L) {
                "Clean slate today. No social media activity logged yet."
            } else {
                "Day 1 tracking active — ${today.totalReels} reels across ${formatDuration(today.totalScreenTimeSeconds)} today."
            }
        }

        if (reelDeltaPct != null) {
            return when {
                reelDeltaPct < 0 -> "Today you watched ${abs(reelDeltaPct)}% fewer reels than yesterday."
                reelDeltaPct > 0 -> "Today you watched $reelDeltaPct% more reels than yesterday."
                else -> "Today's reel count matches yesterday (${today.totalReels} reels)."
            }
        }

        if (timeDeltaPct != null) {
            return when {
                timeDeltaPct < 0 -> "Today you spent ${abs(timeDeltaPct)}% less social time than yesterday."
                timeDeltaPct > 0 -> "Today you spent $timeDeltaPct% more social time than yesterday."
                else -> "Social screen time is steady compared to yesterday."
            }
        }

        return "Steady pace compared to yesterday."
    }

    private fun buildSecondaryDescriptions(
        today: DailyTotalSummary,
        yesterday: DailyTotalSummary,
        timeDeltaSeconds: Long,
        timeDeltaPercent: Int?,
        opensDeltaCount: Int,
        avgSessionDeltaSeconds: Long
    ): List<String> {
        val items = mutableListOf<String>()

        if (yesterday.totalScreenTimeSeconds > 0L) {
            val pctText = timeDeltaPercent?.let { " (${abs(it)}%)" } ?: ""
            when {
                timeDeltaSeconds < -30 -> items += "Screen time decreased by ${formatDuration(abs(timeDeltaSeconds))}$pctText."
                timeDeltaSeconds > 30 -> items += "Screen time increased by ${formatDuration(timeDeltaSeconds)}$pctText."
                else -> items += "Screen time is roughly unchanged vs yesterday."
            }
        }

        if (today.totalOpens > 0 && yesterday.totalOpens > 0) {
            when {
                avgSessionDeltaSeconds <= -10 ->
                    items += "Avg session time decreased by ${formatDuration(abs(avgSessionDeltaSeconds))}."
                avgSessionDeltaSeconds >= 10 ->
                    items += "Avg session time increased by ${formatDuration(avgSessionDeltaSeconds)}."
                else ->
                    items += "Avg session duration stayed around ${formatDuration(today.avgSessionSeconds)}."
            }
        }

        if (yesterday.totalOpens > 0) {
            when {
                opensDeltaCount < 0 -> items += "Opened social apps ${abs(opensDeltaCount)} fewer times than yesterday."
                opensDeltaCount > 0 -> items += "Opened social apps $opensDeltaCount more times than yesterday."
            }
        }

        return items
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun formatClock(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
