package com.reelcounter.app.domain.analytics

import com.reelcounter.app.domain.model.DailyTotalSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

enum class GrowthMetric(val label: String, val unit: String) {
    REELS("Reels", "reels"),
    SCREEN_TIME_MINUTES("Screen Time", "min"),
    OPENS("App Opens", "opens")
}

data class GrowthPoint(
    val epochDay: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val value: Float,
    val rollingAverage: Float,
    val isToday: Boolean
)

data class GrowthSeries(
    val metric: GrowthMetric,
    val points: List<GrowthPoint>,
    val periodAverage: Float,
    val maxValue: Float,
    val underGoalStreakDays: Int
)

object GrowthCurveAnalyzer {

    private val shortFormatter = DateTimeFormatter.ofPattern("d/M")
    private val fullFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

    fun buildSeries(
        summariesByDay: Map<Long, DailyTotalSummary>,
        todayEpochDay: Long,
        days: Int,
        metric: GrowthMetric,
        dailyReelGoal: Int,
        dailyMinutesGoal: Int
    ): GrowthSeries {
        val safeDays = days.coerceAtLeast(2)
        val startDay = todayEpochDay - (safeDays - 1)
        val rawValues = mutableListOf<Pair<Long, Float>>()

        for (day in startDay..todayEpochDay) {
            val summary = summariesByDay[day]
            val value = when (metric) {
                GrowthMetric.REELS -> (summary?.totalReels ?: 0).toFloat()
                GrowthMetric.SCREEN_TIME_MINUTES -> ((summary?.totalScreenTimeSeconds ?: 0L) / 60f)
                GrowthMetric.OPENS -> (summary?.totalOpens ?: 0).toFloat()
            }
            rawValues += day to value
        }

        val points = rawValues.mapIndexed { idx, (day, value) ->
            val windowStart = (idx - 2).coerceAtLeast(0)
            val windowAvg = rawValues.subList(windowStart, idx + 1).map { it.second }.average().toFloat()
            val date = LocalDate.ofEpochDay(day)
            GrowthPoint(
                epochDay = day,
                shortLabel = date.format(shortFormatter),
                fullDateLabel = if (day == todayEpochDay) "Today" else date.format(fullFormatter),
                value = value,
                rollingAverage = windowAvg,
                isToday = day == todayEpochDay
            )
        }

        val avg = if (points.isNotEmpty()) points.map { it.value }.average().toFloat() else 0f
        val maxVal = (points.maxOfOrNull { maxOf(it.value, it.rollingAverage) } ?: 0f).coerceAtLeast(1f)

        var streak = 0
        for (i in points.indices.reversed()) {
            val daySummary = summariesByDay[points[i].epochDay]
            val underGoal = if (daySummary == null) {
                false
            } else {
                val underReels = dailyReelGoal <= 0 || daySummary.totalReels <= dailyReelGoal
                val underTime = dailyMinutesGoal <= 0 || (daySummary.totalScreenTimeSeconds / 60L) <= dailyMinutesGoal
                underReels && underTime
            }
            if (underGoal) streak += 1 else break
        }

        return GrowthSeries(
            metric = metric,
            points = points,
            periodAverage = (avg * 10f).roundToInt() / 10f,
            maxValue = maxVal,
            underGoalStreakDays = streak
        )
    }
}
