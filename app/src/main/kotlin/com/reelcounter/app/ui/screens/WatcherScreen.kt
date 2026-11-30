package com.reelcounter.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelcounter.app.domain.model.IslandMetricDisplayMode
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.ui.ReelCounterUiState
import com.reelcounter.app.ui.components.CleanCard
import com.reelcounter.app.ui.components.DynamicIslandPreviewCard
import com.reelcounter.app.ui.components.SegmentedFilterRow
import com.reelcounter.app.ui.components.WatcherCustomizerCard
import com.reelcounter.app.ui.theme.EmeraldAccent

@Composable
fun WatcherScreen(
    state: ReelCounterUiState,
    onUpdateWatcherAppearance: (WatcherAppearancePrefs) -> Unit,
    onOpenPerAppEmojis: () -> Unit
) {
    val today = state.todaySummary
    val goals = state.goals
    val appearance = state.watcherAppearance

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Customize Watcher",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Pick your Dynamic Island companion, face details & live readout",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live Dynamic Island Interactive Preview
        item {
            DynamicIslandPreviewCard(
                islandState = state.dynamicIslandState,
                watcherAppearance = appearance,
                todayTotalSeconds = today.totalScreenTimeSeconds,
                todayTotalReels = today.totalReels,
                dailyReelLimit = goals.dailyReelLimit,
                bingeThreshold = goals.sessionBingeReelThreshold,
                isEnabled = goals.dynamicIslandEnabled,
                overlayReady = state.permissionStatus.overlayGranted,
                osBatterySaverActive = state.osBatterySaverActive
            )
        }

        // Skin Categories, Auto-Match (Social Logos), Face Builder & Interactive Gaze
        item {
            WatcherCustomizerCard(
                appearance = appearance,
                deviceCapability = state.deviceCapability,
                osBatterySaverActive = state.osBatterySaverActive,
                onUpdateAppearance = onUpdateWatcherAppearance
            )
        }

        // Island Display Settings & Per-App Emoji Shortcut
        item {
            CleanCard {
                Text(
                    text = "Island Readout Format",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Time Shown on Pill",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                SegmentedFilterRow(
                    options = IslandMetricDisplayMode.entries.map { it.label },
                    selectedIndex = IslandMetricDisplayMode.entries.indexOf(appearance.islandTimeMode),
                    onSelect = { idx ->
                        onUpdateWatcherAppearance(
                            appearance.copy(islandTimeMode = IslandMetricDisplayMode.entries[idx])
                        )
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Reel Count Shown in Reels / Shorts",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                SegmentedFilterRow(
                    options = IslandMetricDisplayMode.entries.map { it.label },
                    selectedIndex = IslandMetricDisplayMode.entries.indexOf(appearance.islandReelMode),
                    onSelect = { idx ->
                        onUpdateWatcherAppearance(
                            appearance.copy(islandReelMode = IslandMetricDisplayMode.entries[idx])
                        )
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPerAppEmojis() },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Per-App Custom Emojis",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${appearance.appSpecificSkins.size} custom overrides configured",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onOpenPerAppEmojis) {
                            Text(
                                text = "Configure ›",
                                color = EmeraldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
