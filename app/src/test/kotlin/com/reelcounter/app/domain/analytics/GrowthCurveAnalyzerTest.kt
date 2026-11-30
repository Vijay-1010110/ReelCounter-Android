package com.reelcounter.app.domain.analytics

import com.reelcounter.app.domain.model.DailyTotalSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthCurveAnalyzerTest {

    @Test
    fun `buildSeries generates full 7 day series with rolling average and streak`() {
        val today = 20000L
        val summaries = (0..6).associate { offset ->
            val day = today - offset
            day to DailyTotalSummary(
                epochDay = day,
                totalScreenTimeSeconds = 1800L,
                totalReels = if (offset < 3) 30 else 70, // last 3 days under 50-reel goal
                totalOpens = 6,
                appBreakdown = emptyList()
            )
        }

        val series = GrowthCurveAnalyzer.buildSeries(
            summariesByDay = summaries,
            todayEpochDay = today,
            days = 7,
            metric = GrowthMetric.REELS,
            dailyReelGoal = 50,
            dailyMinutesGoal = 60
        )

        assertEquals(7, series.points.size)
        assertTrue(series.points.last().isToday)
        assertEquals("Today", series.points.last().fullDateLabel)
        assertEquals(3, series.underGoalStreakDays)
        assertEquals(30f, series.points.last().rollingAverage, 0.01f)
    }
}
