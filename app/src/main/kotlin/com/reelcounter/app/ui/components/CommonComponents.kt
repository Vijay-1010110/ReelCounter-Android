package com.reelcounter.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelcounter.app.domain.analytics.ComparisonCalculator
import com.reelcounter.app.domain.analytics.DayOverDayComparison
import com.reelcounter.app.domain.analytics.GrowthMetric
import com.reelcounter.app.domain.analytics.GrowthSeries
import com.reelcounter.app.domain.analytics.TrendDirection
import com.reelcounter.app.domain.detection.TrackedAppCatalog
import com.reelcounter.app.domain.detection.WatcherExpressionResolver
import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.EmotionMeterMode
import com.reelcounter.app.domain.model.IslandMetricDisplayMode
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.domain.model.WatcherExpression
import com.reelcounter.app.ui.theme.AmberAccent
import com.reelcounter.app.ui.theme.CoralAccent
import com.reelcounter.app.ui.theme.CoralSoft
import com.reelcounter.app.ui.theme.EmeraldAccent
import com.reelcounter.app.ui.theme.EmeraldSoft
import com.reelcounter.app.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@Composable
fun CleanCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val baseModifier = modifier.fillMaxWidth()
    val clickableModifier = if (onClick != null) baseModifier.clickable { onClick() } else baseModifier
    Surface(
        modifier = clickableModifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = BorderStroke(
            width = if (isDark) 0.75.dp else 0.6.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun DynamicIslandPreviewCard(
    islandState: DynamicIslandState,
    watcherAppearance: WatcherAppearancePrefs,
    todayTotalSeconds: Long,
    todayTotalReels: Int,
    dailyReelLimit: Int,
    bingeThreshold: Int,
    isEnabled: Boolean,
    overlayReady: Boolean,
    osBatterySaverActive: Boolean = false,
    onCustomizeClick: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var previewScrollTrigger by remember { mutableIntStateOf(0) }
    var previewIsReels by remember { mutableStateOf(true) }
    var pointerActive by remember { mutableStateOf(false) }
    var pointerGazeX by remember { mutableFloatStateOf(0f) }
    var pointerGazeY by remember { mutableFloatStateOf(0f) }
    var stageOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var emojiCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val normRadiusPx = remember(density) { with(density) { 80.dp.toPx() } }

    val previewPackage = islandState.activePackageName.ifBlank { "com.instagram.android" }
    val resolvedSkin = watcherAppearance.resolveSkinForPackage(previewPackage)
    val displaySessionSeconds = if (islandState.isVisible) islandState.sessionSeconds else 258L
    val displaySessionReels = if (islandState.isVisible) islandState.sessionReels else 7 + previewScrollTrigger
    val displayTodaySeconds = if (islandState.isVisible) islandState.todayTotalSeconds else todayTotalSeconds
    val displayTodayReels = if (islandState.isVisible) {
        islandState.todayTotalReels
    } else {
        todayTotalReels + previewScrollTrigger
    }

    val effectiveInReels = if (islandState.isVisible) islandState.isInReelSurface else previewIsReels

    val previewTimeText = when (watcherAppearance.islandTimeMode) {
        IslandMetricDisplayMode.ACCUMULATED_TODAY -> ComparisonCalculator.formatDuration(displayTodaySeconds)
        IslandMetricDisplayMode.CURRENT_SESSION -> ComparisonCalculator.formatClock(displaySessionSeconds)
    }
    val previewReelValue = when (watcherAppearance.islandReelMode) {
        IslandMetricDisplayMode.ACCUMULATED_TODAY -> displayTodayReels
        IslandMetricDisplayMode.CURRENT_SESSION -> displaySessionReels
    }

    val previewState = if (islandState.isVisible) {
        islandState
    } else {
        DynamicIslandState(
            isVisible = true,
            activePackageName = previewPackage,
            activeAppName = TrackedAppCatalog.findDefault(previewPackage)?.displayName ?: "Social",
            sessionSeconds = displaySessionSeconds,
            sessionReels = displaySessionReels,
            todayTotalSeconds = displayTodaySeconds,
            todayTotalReels = displayTodayReels,
            dailyReelLimit = dailyReelLimit,
            isInReelSurface = effectiveInReels
        )
    }
    val expression = WatcherExpressionResolver.resolve(
        state = previewState,
        bingeThreshold = bingeThreshold
    )
    val statusLevel = if (previewState.emotionMeterMode == EmotionMeterMode.STUDY_AND_SURF) {
        0
    } else {
        when {
            previewState.isOverLimit -> 2
            previewState.reelProgress >= 0.75f || previewState.timeProgress >= 0.75f -> 1
            else -> 0
        }
    }
    val emojiTrigger = if (islandState.isVisible) islandState.sessionReels else previewScrollTrigger

    val cardModifier = if (expanded) {
        Modifier.pointerInput(expanded) {
            awaitEachGesture {
                awaitPointerEvent(PointerEventPass.Initial)
            }
        }
    } else {
        Modifier
    }

    CleanCard(
        modifier = cardModifier,
        onClick = if (expanded) {
            { expanded = false }
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WatcherEmoji(
                    skinId = watcherAppearance.resolveInAppSkinForPackage(previewPackage),
                    expression = WatcherExpression.CALM,
                    avatarConfig = watcherAppearance.avatarConfig,
                    optimized = true,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (islandState.isVisible) "Live Dynamic Island" else "Dynamic Island Pill",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when {
                        !isEnabled -> "Paused"
                        islandState.isVisible && effectiveInReels -> "Reels live"
                        islandState.isVisible -> "Time only"
                        overlayReady -> "Ready"
                        else -> "Notification"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isEnabled && overlayReady) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onCustomizeClick != null) {
                    Surface(
                        onClick = onCustomizeClick,
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Customize",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(vertical = 14.dp, horizontal = 10.dp)
                .onGloballyPositioned { coords ->
                    stageOriginInRoot = coords.positionInRoot()
                }
                .pointerInput(normRadiusPx) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val activeChange = event.changes.firstOrNull { it.pressed }
                            if (activeChange != null) {
                                val pointerInRoot = stageOriginInRoot + activeChange.position
                                val center = if (emojiCenterInRoot == Offset.Zero) pointerInRoot else emojiCenterInRoot
                                pointerGazeX = ((pointerInRoot.x - center.x) / normRadiusPx).coerceIn(-1f, 1f)
                                pointerGazeY = ((pointerInRoot.y - center.y) / normRadiusPx).coerceIn(-1f, 1f)
                                pointerActive = true
                            } else {
                                pointerActive = false
                                break
                            }
                        }
                    }
                }
                .then(
                    if (expanded) {
                        Modifier.clickable { expanded = false }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .animateContentSize()
                    .clickable { expanded = !expanded },
                shape = RoundedCornerShape(28.dp),
                color = Color(0xBD101216),
                border = BorderStroke(1.dp, Color(0x3DFFFFFF))
            ) {
                Column(modifier = Modifier.padding(start = 11.dp, end = 16.dp, top = 7.dp, bottom = 7.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        WatcherEmoji(
                            skinId = resolvedSkin,
                            expression = expression,
                            avatarConfig = watcherAppearance.avatarConfig,
                            reelScrollTrigger = emojiTrigger,
                            statusLevel = statusLevel,
                            optimized = watcherAppearance.effectiveOptimized(osBatterySaverActive),
                            pointerGazeX = pointerGazeX,
                            pointerGazeY = pointerGazeY,
                            pointerActive = pointerActive,
                            modifier = Modifier
                                .size(36.dp)
                                .onGloballyPositioned { coords ->
                                    val origin = coords.positionInRoot()
                                    emojiCenterInRoot = Offset(
                                        origin.x + coords.size.width * 0.5f,
                                        origin.y + coords.size.height * 0.5f
                                    )
                                }
                        )
                        Text(
                            text = buildAnnotatedString {
                                append(previewTimeText)
                                if (effectiveInReels) {
                                    append("  •  ")
                                    withStyle(
                                        SpanStyle(
                                            color = Color.White,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    ) {
                                        append(previewReelValue.toString())
                                    }
                                }
                            },
                            color = Color(0xFFE2E8F0),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    if (expanded) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (effectiveInReels) {
                                "Session ${ComparisonCalculator.formatClock(displaySessionSeconds)}  •  $displaySessionReels reels\n" +
                                    "${previewState.activeAppName.ifBlank { "Social" }} today: ${ComparisonCalculator.formatDuration(displayTodaySeconds)}  •  $displayTodayReels/$dailyReelLimit reels"
                            } else {
                                "Session ${ComparisonCalculator.formatClock(displaySessionSeconds)}  •  $displaySessionReels reels\n" +
                                    "${previewState.activeAppName.ifBlank { "Social" }} today: ${ComparisonCalculator.formatDuration(displayTodaySeconds)}"
                            },
                            color = Color(0xFFCBD5E1),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (islandState.isVisible) {
                    "Reel counter shows only inside Reels / Shorts / short URLs."
                } else {
                    "Touch screen anywhere to watch · Reel count only shows in Reels."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (!islandState.isVisible) {
                Row {
                    TextButton(onClick = { previewIsReels = !previewIsReels }) {
                        Text(
                            text = if (previewIsReels) "Feed Mode" else "Reels Mode",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(
                        onClick = {
                            if (previewIsReels) previewScrollTrigger += 1
                        }
                    ) {
                        Text("Scroll ↑", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ComparisonInsightCard(comparison: DayOverDayComparison) {
    val (bgColor, tintColor, icon) = when (comparison.trendDirection) {
        TrendDirection.IMPROVED -> Triple(EmeraldSoft, EmeraldAccent, Icons.AutoMirrored.Rounded.TrendingDown)
        TrendDirection.WORSE -> Triple(CoralSoft, CoralAccent, Icons.AutoMirrored.Rounded.TrendingUp)
        TrendDirection.STEADY -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.AutoMirrored.Rounded.TrendingFlat
        )
    }

    CleanCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VS YESTERDAY",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = comparison.headlineDescription,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (comparison.secondaryDescriptions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            comparison.secondaryDescriptions.forEach { line ->
                Text(
                    text = "•  $line",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun InteractiveGrowthChart(
    series: GrowthSeries,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val points = series.points
    val activeIdx = selectedIndex?.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val activePoint = if (activeIdx != null && points.isNotEmpty()) points[activeIdx] else points.lastOrNull()

    val lineColor = when (series.metric) {
        GrowthMetric.REELS -> EmeraldAccent
        GrowthMetric.SCREEN_TIME_MINUTES -> Color(0xFF3B82F6)
        GrowthMetric.OPENS -> AmberAccent
    }
    val gridColor = MaterialTheme.colorScheme.outline
    val avgColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        if (activePoint != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = activePoint.fullDateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor
                    )
                    Text(
                        text = "${activePoint.value.roundToInt()} ${series.metric.unit}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "3-day trend: ${activePoint.rollingAverage.roundToInt()} ${series.metric.unit}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = labelColor
                    )
                    Text(
                        text = "Avg: ${series.periodAverage} ${series.metric.unit}/day",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = lineColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .pointerInput(points.size) {
                    detectTapGestures { offset ->
                        if (points.size > 1 && size.width > 0) {
                            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val idx = (ratio * (points.size - 1)).roundToInt()
                            onSelectIndex(idx)
                        }
                    }
                }
                .pointerInput(points.size) {
                    detectDragGestures(
                        onDrag = { change, _ ->
                            change.consume()
                            if (points.size > 1 && size.width > 0) {
                                val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val idx = (ratio * (points.size - 1)).roundToInt()
                                onSelectIndex(idx)
                            }
                        }
                    )
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                if (points.size < 2) return@Canvas

                val padTop = 14.dp.toPx()
                val padBottom = 10.dp.toPx()
                val padH = 8.dp.toPx()
                val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val maxVal = series.maxValue.coerceAtLeast(1f)

                // Minimalist 3 horizontal guide lines
                for (step in 0..2) {
                    val y = padTop + chartH * (step / 2f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.6f),
                        start = Offset(padH, y),
                        end = Offset(padH + chartW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun xAt(i: Int): Float = padH + (i.toFloat() / (points.size - 1)) * chartW
                fun yAt(v: Float): Float = padTop + chartH * (1f - (v / maxVal).coerceIn(0f, 1f))

                val valuePath = Path()
                val fillPath = Path()
                val avgPath = Path()

                points.forEachIndexed { idx, pt ->
                    val x = xAt(idx)
                    val y = yAt(pt.value)
                    val ay = yAt(pt.rollingAverage)
                    if (idx == 0) {
                        valuePath.moveTo(x, y)
                        fillPath.moveTo(x, padTop + chartH)
                        fillPath.lineTo(x, y)
                        avgPath.moveTo(x, ay)
                    } else {
                        val prevX = xAt(idx - 1)
                        val prevY = yAt(points[idx - 1].value)
                        val midX = (prevX + x) / 2f
                        valuePath.cubicTo(midX, prevY, midX, y, x, y)
                        fillPath.cubicTo(midX, prevY, midX, y, x, y)

                        val prevAy = yAt(points[idx - 1].rollingAverage)
                        avgPath.cubicTo(midX, prevAy, midX, ay, x, ay)
                    }
                    if (idx == points.lastIndex) {
                        fillPath.lineTo(x, padTop + chartH)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.20f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + chartH
                    )
                )

                // Dashed rolling-average trend curve
                drawPath(
                    path = avgPath,
                    color = avgColor,
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    )
                )

                // Main growth curve
                drawPath(
                    path = valuePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Points & selected vertical cursor
                val highlightIdx = activeIdx ?: points.lastIndex
                val hx = xAt(highlightIdx)
                val hy = yAt(points[highlightIdx].value)

                drawLine(
                    color = lineColor.copy(alpha = 0.35f),
                    start = Offset(hx, padTop),
                    end = Offset(hx, padTop + chartH),
                    strokeWidth = 1.dp.toPx()
                )

                points.forEachIndexed { idx, pt ->
                    val px = xAt(idx)
                    val py = yAt(pt.value)
                    if (idx == highlightIdx) {
                        drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = Offset(px, py))
                        drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(px, py))
                    } else if (points.size <= 14) {
                        drawCircle(color = lineColor.copy(alpha = 0.7f), radius = 2.5.dp.toPx(), center = Offset(px, py))
                    }
                }
            }
        }

        if (points.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = points.first().shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor
                )
                if (points.size >= 3) {
                    Text(
                        text = points[points.size / 2].shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor
                    )
                }
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SegmentedFilterRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        val rowMod = if (scrollable) {
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(3.dp)
        } else {
            Modifier.padding(3.dp)
        }
        Row(
            modifier = rowMod,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
