package com.reelcounter.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelcounter.app.domain.analytics.ComparisonCalculator
import com.reelcounter.app.domain.analytics.GrowthMetric
import com.reelcounter.app.domain.model.AppThemeMode
import com.reelcounter.app.platform.tracking.PermissionHelper
import com.reelcounter.app.domain.model.DailyAppStats
import com.reelcounter.app.domain.model.UserGoals
import com.reelcounter.app.domain.model.WatcherExpression
import com.reelcounter.app.domain.model.WatcherSkinId
import com.reelcounter.app.ui.ReelCounterUiState
import com.reelcounter.app.ui.components.CleanCard
import com.reelcounter.app.ui.components.ComparisonInsightCard
import com.reelcounter.app.ui.components.DynamicIslandPreviewCard
import com.reelcounter.app.ui.components.InteractiveGrowthChart
import com.reelcounter.app.ui.components.SegmentedFilterRow
import com.reelcounter.app.ui.components.WatcherEmoji
import com.reelcounter.app.ui.theme.AmberAccent
import com.reelcounter.app.ui.theme.AmberSoft
import com.reelcounter.app.ui.theme.CoralAccent
import com.reelcounter.app.ui.theme.CoralSoft
import com.reelcounter.app.ui.theme.EmeraldAccent
import com.reelcounter.app.ui.theme.EmeraldSoft
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    state: ReelCounterUiState,
    onSelectMetric: (GrowthMetric) -> Unit,
    onSelectChartPoint: (Int?) -> Unit,
    onUpdateGoals: (UserGoals) -> Unit,
    onCycleTheme: () -> Unit,
    onOpenWatcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSetup: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    val today = state.todaySummary
    val goals = state.goals
    val themeMode = state.watcherAppearance.themeMode
    val context = LocalContext.current
    val mostUsedApps = today.appBreakdown.sortedWith(
        compareByDescending<DailyAppStats> { it.screenTimeSeconds }
            .thenByDescending { it.reelCount }
            .thenByDescending { it.openCount }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean Top App Bar with 1-tap Theme Cycler, Customize & Settings Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ReelCounter",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (state.permissionStatus.coreSetupComplete) {
                        val isPaused = state.permissionStatus.accessibilityStoppedBySystem
                        val liveIsland = state.dynamicIslandState
                        Surface(
                            onClick = if (isPaused) onOpenSetup else ({}),
                            shape = RoundedCornerShape(20.dp),
                            color = if (isPaused) CoralSoft else EmeraldSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (!isPaused && liveIsland.isVisible && liveIsland.activePackageName.isNotBlank()) {
                                    WatcherEmoji(
                                        skinId = state.watcherAppearance.resolveInAppSkinForPackage(liveIsland.activePackageName),
                                        expression = WatcherExpression.WATCHING,
                                        avatarConfig = state.watcherAppearance.avatarConfig,
                                        optimized = true,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isPaused) CoralAccent else EmeraldAccent)
                                    )
                                }
                                Text(
                                    text = when {
                                        isPaused -> "Paused"
                                        liveIsland.isVisible && liveIsland.activeAppName.isNotBlank() ->
                                            "Live · ${liveIsland.activeAppName}"
                                        else -> "Live"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPaused) CoralAccent else EmeraldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val themeIcon = when (themeMode) {
                        AppThemeMode.CLEAN_LIGHT -> Icons.Rounded.LightMode
                        AppThemeMode.WARM_PAPER -> Icons.Rounded.Palette
                        AppThemeMode.MIDNIGHT_DARK -> Icons.Rounded.DarkMode
                        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                    }
                    HeaderIconPill(
                        icon = themeIcon,
                        label = null,
                        contentDesc = "Switch theme (${themeMode.label})",
                        onClick = onCycleTheme
                    )
                    HeaderIconPill(
                        icon = Icons.Rounded.Face,
                        label = "Customize",
                        contentDesc = "Customize Watcher",
                        onClick = onOpenWatcher
                    )
                    HeaderIconPill(
                        icon = Icons.Rounded.Settings,
                        label = null,
                        contentDesc = "Settings",
                        onClick = onOpenSettings
                    )
                }
            }
        }

        if (!state.permissionStatus.coreSetupComplete) {
            item {
                CleanCard(onClick = onOpenSetup) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = AmberAccent
                            )
                            Column {
                                Text(
                                    text = "Finish setup (${state.permissionStatus.completedCount}/4)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Grant Usage & Accessibility access to start counting.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Open ›",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else if (state.permissionStatus.accessibilityStoppedBySystem) {
            item {
                CleanCard(
                    onClick = { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Accessibility paused by phone",
                                style = MaterialTheme.typography.titleSmall,
                                color = CoralAccent
                            )
                            Text(
                                text = "Android/Vivo stopped ReelCounter overnight. Toggle Accessibility off & on once, then allow Unrestricted battery.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Fix ›",
                            style = MaterialTheme.typography.titleSmall,
                            color = CoralAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else if (!state.permissionStatus.batteryUnrestricted) {
            item {
                CleanCard {
                    Column {
                        Text(
                            text = "Keep active overnight (Battery)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Allow Unrestricted battery & Auto-start so Android/Vivo doesn't stop tracking next day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent(context))
                                }
                            ) {
                                Text("Battery Unrestricted", color = EmeraldAccent, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = {
                                    context.startActivity(PermissionHelper.oemBackgroundSettingsIntent(context))
                                }
                            ) {
                                Text("Auto-Start Settings", color = AmberAccent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Primary Top Feature 1: Focused Social Screen Time & Accumulated Count Today
        item {
            TodayHeroSummaryCard(
                totalTimeSeconds = today.totalScreenTimeSeconds,
                totalReels = today.totalReels,
                totalOpens = today.totalOpens,
                avgSessionSeconds = today.avgSessionSeconds,
                dailyReelLimit = goals.dailyReelLimit,
                dailyTimeLimitMinutes = goals.dailyScreenTimeMinutes
            )
        }

        // Primary Top Feature 2: Most Used Apps Today
        item {
            CleanCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Most Used Today",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (mostUsedApps.isEmpty()) {
                        TextButton(onClick = onLoadSampleData) {
                            Text("Load sample", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        Text(
                            text = "${ComparisonCalculator.formatDuration(today.totalScreenTimeSeconds)} · ${today.totalReels} reels",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (mostUsedApps.isEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No social usage recorded yet today. Open any tracked app or preview sample data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    val maxSeconds = mostUsedApps.maxOf { it.screenTimeSeconds }.coerceAtLeast(1L)
                    mostUsedApps.forEachIndexed { index, app ->
                        AppBreakdownRow(
                            app = app,
                            maxSeconds = maxSeconds,
                            accumulatedSeconds = today.totalScreenTimeSeconds,
                            accumulatedReels = today.totalReels,
                            resolvedSkin = state.watcherAppearance.resolveInAppSkinForPackage(app.packageName),
                            avatarConfig = state.watcherAppearance.avatarConfig
                        )
                        if (index != mostUsedApps.lastIndex) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }
        }

        // Clean Daily Targets Card
        item {
            DailyTargetQuickCard(
                goals = goals,
                onUpdateGoals = onUpdateGoals,
                onOpenSettings = onOpenSettings
            )
        }

        // Secondary Features Below
        item {
            DynamicIslandPreviewCard(
                islandState = state.dynamicIslandState,
                watcherAppearance = state.watcherAppearance,
                todayTotalSeconds = today.totalScreenTimeSeconds,
                todayTotalReels = today.totalReels,
                dailyReelLimit = goals.dailyReelLimit,
                bingeThreshold = goals.sessionBingeReelThreshold,
                isEnabled = goals.dynamicIslandEnabled,
                overlayReady = state.permissionStatus.overlayGranted,
                osBatterySaverActive = state.osBatterySaverActive,
                onCustomizeClick = onOpenWatcher
            )
        }

        item {
            ComparisonInsightCard(comparison = state.comparison)
        }

        item {
            CleanCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Growth Curve (${state.selectedDays}D)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    SegmentedFilterRow(
                        options = GrowthMetric.entries.map { it.label },
                        selectedIndex = GrowthMetric.entries.indexOf(state.selectedMetric),
                        onSelect = { idx -> onSelectMetric(GrowthMetric.entries[idx]) }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                InteractiveGrowthChart(
                    series = state.growthSeries,
                    selectedIndex = state.selectedPointIndex,
                    onSelectIndex = onSelectChartPoint
                )
            }
        }
    }
}

@Composable
private fun HeaderIconPill(
    icon: ImageVector,
    label: String?,
    contentDesc: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (label != null) 11.dp else 9.dp,
                vertical = 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TodayHeroSummaryCard(
    totalTimeSeconds: Long,
    totalReels: Int,
    totalOpens: Int,
    avgSessionSeconds: Long,
    dailyReelLimit: Int,
    dailyTimeLimitMinutes: Int
) {
    val timeLimitSec = (dailyTimeLimitMinutes * 60L).coerceAtLeast(60L)
    val timeProgress = (totalTimeSeconds.toFloat() / timeLimitSec.toFloat()).coerceIn(0f, 1f)
    val reelProgress = if (dailyReelLimit > 0) (totalReels.toFloat() / dailyReelLimit).coerceIn(0f, 1f) else 0f
    val ringProgress = maxOf(timeProgress, reelProgress)
    val rawPct = maxOf(
        (totalTimeSeconds.toFloat() * 100f / timeLimitSec.toFloat()),
        if (dailyReelLimit > 0) (totalReels.toFloat() * 100f / dailyReelLimit) else 0f
    ).roundToInt()

    val (statusTint, statusBg, statusLabel) = when {
        totalReels >= dailyReelLimit || totalTimeSeconds >= timeLimitSec ->
            Triple(CoralAccent, CoralSoft, "Over target")
        ringProgress >= 0.72f ->
            Triple(AmberAccent, AmberSoft, "Near target")
        else -> Triple(EmeraldAccent, EmeraldSoft, "On track")
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    CleanCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Today's Social Time",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = ComparisonCalculator.formatDuration(totalTimeSeconds),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 33.sp,
                        lineHeight = 38.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Daily goal ${dailyTimeLimitMinutes}m",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Crisp Goal Progress Ring
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    val strokeW = 7.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = statusTint,
                        startAngle = -90f,
                        sweepAngle = (ringProgress * 360f).coerceAtLeast(8f),
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$rawPct%",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactStatTile(
                label = "Reels",
                value = "$totalReels / $dailyReelLimit",
                modifier = Modifier.weight(1.1f)
            )
            CompactStatTile(
                label = "Opens",
                value = totalOpens.toString(),
                modifier = Modifier.weight(0.8f)
            )
            CompactStatTile(
                label = "Avg Open",
                value = ComparisonCalculator.formatDuration(avgSessionSeconds),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompactStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AppBreakdownRow(
    app: DailyAppStats,
    maxSeconds: Long,
    accumulatedSeconds: Long,
    accumulatedReels: Int,
    resolvedSkin: WatcherSkinId,
    avatarConfig: com.reelcounter.app.domain.model.WatcherAvatarConfig
) {
    val ratio = (app.screenTimeSeconds.toFloat() / maxSeconds.toFloat()).coerceIn(0.03f, 1f)
    val timeSharePct = if (accumulatedSeconds > 0L) {
        ((app.screenTimeSeconds * 100f) / accumulatedSeconds).toInt().coerceIn(0, 100)
    } else {
        0
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(app.accentHex).copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    WatcherEmoji(
                        skinId = resolvedSkin,
                        expression = WatcherExpression.CALM,
                        avatarConfig = avatarConfig,
                        optimized = true,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column {
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${app.openCount} opens  ·  ${app.reelCount} reels (${app.reelCount}/$accumulatedReels)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ComparisonCalculator.formatDuration(app.screenTimeSeconds),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$timeSharePct%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = Color(app.accentHex),
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun DailyTargetQuickCard(
    goals: UserGoals,
    onUpdateGoals: (UserGoals) -> Unit,
    onOpenSettings: () -> Unit
) {
    CleanCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Targets",
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = onOpenSettings) {
                Text("All settings ›", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        TargetRowStepper(
            title = "Screen Time Limit",
            valueText = "${goals.dailyScreenTimeMinutes} min",
            onDecrease = {
                val next = (goals.dailyScreenTimeMinutes - 15).coerceAtLeast(15)
                onUpdateGoals(goals.copy(dailyScreenTimeMinutes = next))
            },
            onIncrease = {
                val next = (goals.dailyScreenTimeMinutes + 15).coerceAtMost(240)
                onUpdateGoals(goals.copy(dailyScreenTimeMinutes = next))
            }
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )

        TargetRowStepper(
            title = "Daily Reels Cap",
            valueText = "${goals.dailyReelLimit} reels",
            onDecrease = {
                val next = (goals.dailyReelLimit - 10).coerceAtLeast(10)
                onUpdateGoals(goals.copy(dailyReelLimit = next))
            },
            onIncrease = {
                val next = (goals.dailyReelLimit + 10).coerceAtMost(200)
                onUpdateGoals(goals.copy(dailyReelLimit = next))
            }
        )
    }
}

@Composable
private fun TargetRowStepper(
    title: String,
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleStepIconButton(icon = Icons.Rounded.Remove, contentDescription = "Decrease", onClick = onDecrease)
            CircleStepIconButton(icon = Icons.Rounded.Add, contentDescription = "Increase", onClick = onIncrease)
        }
    }
}

@Composable
private fun CircleStepIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
