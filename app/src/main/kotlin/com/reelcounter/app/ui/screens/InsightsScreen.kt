package com.reelcounter.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reelcounter.app.domain.analytics.ComparisonCalculator
import com.reelcounter.app.domain.analytics.GrowthMetric
import com.reelcounter.app.ui.ReelCounterUiState
import com.reelcounter.app.ui.components.CleanCard
import com.reelcounter.app.ui.components.ComparisonInsightCard
import com.reelcounter.app.ui.components.InteractiveGrowthChart
import com.reelcounter.app.ui.components.SegmentedFilterRow
import com.reelcounter.app.ui.theme.CoralAccent
import com.reelcounter.app.ui.theme.EmeraldAccent
import kotlin.math.abs

@Composable
fun InsightsScreen(
    state: ReelCounterUiState,
    onSelectMetric: (GrowthMetric) -> Unit,
    onSelectDays: (Int) -> Unit,
    onSelectPoint: (Int?) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearData: () -> Unit
) {
    val dayRanges = listOf(7, 14, 30)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Insights & Growth",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Touch or drag across the curve to inspect each day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            CleanCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentedFilterRow(
                        options = GrowthMetric.entries.map { it.label },
                        selectedIndex = GrowthMetric.entries.indexOf(state.selectedMetric),
                        onSelect = { idx -> onSelectMetric(GrowthMetric.entries[idx]) }
                    )
                    SegmentedFilterRow(
                        options = dayRanges.map { "${it}D" },
                        selectedIndex = dayRanges.indexOf(state.selectedDays).coerceAtLeast(0),
                        onSelect = { idx -> onSelectDays(dayRanges[idx]) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                InteractiveGrowthChart(
                    series = state.growthSeries,
                    selectedIndex = state.selectedPointIndex,
                    onSelectIndex = onSelectPoint
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Under-goal streak: ${state.growthSeries.underGoalStreakDays} days",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = EmeraldAccent
                    )
                    Text(
                        text = "Dashed line = 3-day moving avg",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            ComparisonInsightCard(comparison = state.comparison)
        }

        item {
            val today = state.todaySummary
            val yesterday = state.yesterdaySummary
            val comp = state.comparison

            CleanCard {
                Text(
                    text = "Today vs Yesterday Details",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                ComparisonMetricRow(
                    title = "Reels / Shorts",
                    todayValue = "${today.totalReels}",
                    yesterdayValue = "${yesterday.totalReels}",
                    deltaLabel = comp.reelDeltaPercent?.let {
                        if (it <= 0) "${abs(it)}% less" else "$it% more"
                    } ?: "—",
                    improved = (comp.reelDeltaPercent ?: 0) <= 0
                )
                Spacer(modifier = Modifier.height(10.dp))
                ComparisonMetricRow(
                    title = "Social Screen Time",
                    todayValue = ComparisonCalculator.formatDuration(today.totalScreenTimeSeconds),
                    yesterdayValue = ComparisonCalculator.formatDuration(yesterday.totalScreenTimeSeconds),
                    deltaLabel = comp.timeDeltaPercent?.let {
                        if (it <= 0) "${abs(it)}% less" else "$it% more"
                    } ?: "—",
                    improved = (comp.timeDeltaPercent ?: 0) <= 0
                )
                Spacer(modifier = Modifier.height(10.dp))
                ComparisonMetricRow(
                    title = "Avg Session Time",
                    todayValue = ComparisonCalculator.formatDuration(today.avgSessionSeconds),
                    yesterdayValue = ComparisonCalculator.formatDuration(yesterday.avgSessionSeconds),
                    deltaLabel = when {
                        comp.avgSessionDeltaSeconds < 0 -> "-${ComparisonCalculator.formatDuration(abs(comp.avgSessionDeltaSeconds))}"
                        comp.avgSessionDeltaSeconds > 0 -> "+${ComparisonCalculator.formatDuration(comp.avgSessionDeltaSeconds)}"
                        else -> "Steady"
                    },
                    improved = comp.avgSessionDeltaSeconds <= 0
                )
                Spacer(modifier = Modifier.height(10.dp))
                ComparisonMetricRow(
                    title = "App Opens",
                    todayValue = "${today.totalOpens}",
                    yesterdayValue = "${yesterday.totalOpens}",
                    deltaLabel = when {
                        comp.opensDeltaCount < 0 -> "${comp.opensDeltaCount} fewer"
                        comp.opensDeltaCount > 0 -> "+${comp.opensDeltaCount} more"
                        else -> "Same"
                    },
                    improved = comp.opensDeltaCount <= 0
                )
            }
        }

        item {
            CleanCard {
                Text(
                    text = "Data & Privacy",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "All data stays 100% on your device in local SQLite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onLoadSampleData) {
                        Text("Load 14D sample")
                    }
                    TextButton(onClick = onClearData) {
                        Text("Clear history", color = CoralAccent)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMetricRow(
    title: String,
    todayValue: String,
    yesterdayValue: String,
    deltaLabel: String,
    improved: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Today $todayValue  •  Yesterday $yesterdayValue",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = deltaLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = if (improved) EmeraldAccent else CoralAccent
        )
    }
}
