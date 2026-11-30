package com.reelcounter.app.domain.analytics

import com.reelcounter.app.domain.model.DailyTotalSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComparisonCalculatorTest {

    @Test
    fun `compare detects 15 percent fewer reels and decreased avg session time`() {
        val yesterday = DailyTotalSummary(
            epochDay = 19999L,
            totalScreenTimeSeconds = 3600L, // 60m across 10 opens -> 6m avg
            totalReels = 100,
            totalOpens = 10,
            appBreakdown = emptyList()
        )
        val today = DailyTotalSummary(
            epochDay = 20000L,
            totalScreenTimeSeconds = 2400L, // 40m across 10 opens -> 4m avg
            totalReels = 85,
            totalOpens = 10,
            appBreakdown = emptyList()
        )

        val result = ComparisonCalculator.compare(today, yesterday)

        assertEquals(-15, result.reelDeltaPercent)
        assertEquals(TrendDirection.IMPROVED, result.trendDirection)
        assertTrue(result.headlineDescription.contains("15% fewer reels than yesterday"))
        assertTrue(result.secondaryDescriptions.any { it.contains("Avg session time decreased by 2m 0s") })
    }

    @Test
    fun `compare handles increase cleanly`() {
        val yesterday = DailyTotalSummary(
            epochDay = 19999L,
            totalScreenTimeSeconds = 1200L,
            totalReels = 20,
            totalOpens = 4,
            appBreakdown = emptyList()
        )
        val today = DailyTotalSummary(
            epochDay = 20000L,
            totalScreenTimeSeconds = 1800L,
            totalReels = 30,
            totalOpens = 6,
            appBreakdown = emptyList()
        )

        val result = ComparisonCalculator.compare(today, yesterday)

        assertEquals(50, result.reelDeltaPercent)
        assertEquals(TrendDirection.WORSE, result.trendDirection)
        assertTrue(result.headlineDescription.contains("50% more reels than yesterday"))
    }

    @Test
    fun `formatDuration and formatClock format accurately`() {
        assertEquals("45s", ComparisonCalculator.formatDuration(45))
        assertEquals("12m 5s", ComparisonCalculator.formatDuration(725))
        assertEquals("1h 5m", ComparisonCalculator.formatDuration(3900))
        assertEquals("04:09", ComparisonCalculator.formatClock(249))
        assertEquals("1:02:03", ComparisonCalculator.formatClock(3723))
    }
}
