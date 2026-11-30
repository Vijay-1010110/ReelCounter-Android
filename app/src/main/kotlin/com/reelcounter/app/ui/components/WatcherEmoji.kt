package com.reelcounter.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import com.reelcounter.app.domain.model.WatcherAvatarConfig
import com.reelcounter.app.domain.model.WatcherExpression
import com.reelcounter.app.domain.model.WatcherSkinId
import com.reelcounter.app.ui.theme.ReelCounterTheme
import com.reelcounter.app.ui.watcher.EyeMode
import com.reelcounter.app.ui.watcher.WatcherCanvasRenderer
import com.reelcounter.app.ui.watcher.WatcherExpressionPoses
import com.reelcounter.app.ui.watcher.WatcherPose
import com.reelcounter.app.ui.watcher.WatcherPoseInterpolator
import kotlinx.coroutines.delay

/**
 * Root-window coordinates of any active touch or drag anywhere on screen inside the app,
 * allowing every visible WatcherEmoji to orient toward the user's finger.
 */
val LocalScreenTouchPoint = compositionLocalOf<Offset?> { null }

/**
 * Skinnable Watcher Emoji composable backed by the shared zero-allocation [WatcherCanvasRenderer].
 */
@Composable
fun WatcherEmoji(
    skinId: WatcherSkinId = WatcherSkinId.BIG_EYES,
    expression: WatcherExpression = WatcherExpression.CALM,
    avatarConfig: WatcherAvatarConfig = WatcherAvatarConfig(),
    reelScrollTrigger: Int = 0,
    statusLevel: Int? = null,
    optimized: Boolean = true,
    pointerGazeX: Float = 0f,
    pointerGazeY: Float = 0f,
    pointerActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val renderer = remember { WatcherCanvasRenderer() }
    val startPose = remember {
        WatcherPose().apply { copyFrom(WatcherExpressionPoses.poseFor(expression)) }
    }
    val currentPose = remember {
        WatcherPose().apply { copyFrom(WatcherExpressionPoses.poseFor(expression)) }
    }

    val exprAnim = remember { Animatable(1f) }
    val scrollAnim = remember { Animatable(1f) }
    val blinkAnim = remember { Animatable(0f) }
    val pointerBlend = remember { Animatable(0f) }

    var exprGen by remember { mutableIntStateOf(0) }
    var startGazeX by remember { mutableFloatStateOf(currentPose.gazeX) }
    var startGazeY by remember { mutableFloatStateOf(currentPose.gazeY) }
    var lastPointerX by remember { mutableFloatStateOf(0f) }
    var lastPointerY by remember { mutableFloatStateOf(0f) }
    var emojiCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val screenGazeRadiusPx = remember(density) { with(density) { 120.dp.toPx() } }

    val screenTouch = LocalScreenTouchPoint.current
    val (resolvedPtrX, resolvedPtrY, resolvedPtrActive) = if (pointerActive) {
        Triple(pointerGazeX, pointerGazeY, true)
    } else if (screenTouch != null && emojiCenterInRoot != Offset.Zero) {
        val nx = (screenTouch.x - emojiCenterInRoot.x) / screenGazeRadiusPx
        val ny = (screenTouch.y - emojiCenterInRoot.y) / screenGazeRadiusPx
        Triple(nx, ny, true)
    } else {
        Triple(0f, 0f, false)
    }

    if (resolvedPtrActive) {
        val len = hypot(resolvedPtrX.toDouble(), resolvedPtrY.toDouble()).toFloat()
        val (dirX, dirY) = if (len > 1f) (resolvedPtrX / len) to (resolvedPtrY / len) else resolvedPtrX to resolvedPtrY
        lastPointerX = (dirX * 0.94f).coerceIn(-1f, 1f)
        lastPointerY = (dirY * 0.90f).coerceIn(-1f, 1f)
    }

    LaunchedEffect(resolvedPtrActive) {
        if (resolvedPtrActive) {
            pointerBlend.snapTo(1f)
        } else if (pointerBlend.value > 0f) {
            pointerBlend.animateTo(
                0f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(expression) {
        val target = WatcherExpressionPoses.poseFor(expression)
        startPose.copyFrom(currentPose)
        startGazeX = startPose.gazeX
        startGazeY = startPose.gazeY
        exprAnim.snapTo(0f)
        exprAnim.animateTo(1f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
        currentPose.copyFrom(target)
        exprGen += 1
    }

    LaunchedEffect(reelScrollTrigger) {
        if (reelScrollTrigger > 0) {
            scrollAnim.snapTo(0f)
            scrollAnim.animateTo(1f, animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing))
        }
    }

    // Discrete periodic blink (event-driven; no continuous 60fps loop)
    LaunchedEffect(expression) {
        while (true) {
            delay(4200L)
            if (WatcherExpressionPoses.poseFor(expression).eyeMode == EyeMode.OPEN) {
                val dur = if (currentPose.energy < 0.5f) 290 else 155
                blinkAnim.snapTo(0f)
                blinkAnim.animateTo(1f, animationSpec = tween(durationMillis = dur))
            }
        }
    }

    Canvas(
        modifier = modifier.onGloballyPositioned { coords ->
            val origin = coords.positionInRoot()
            emojiCenterInRoot = Offset(
                origin.x + coords.size.width * 0.5f,
                origin.y + coords.size.height * 0.5f
            )
        }
    ) {
        val exprT = exprAnim.value
        val target = WatcherExpressionPoses.poseFor(expression)
        if (exprT < 1f) {
            currentPose.copyFrom(startPose)
            WatcherPoseInterpolator.blendPose(currentPose, target, exprT)
        } else {
            currentPose.copyFrom(target)
        }

        val exprGazeX = WatcherPoseInterpolator.lerp(startGazeX, target.gazeX, exprT)
        val exprGazeY = WatcherPoseInterpolator.lerp(startGazeY, target.gazeY, exprT)

        val scrollT = scrollAnim.value
        val (baseGazeY, liftBoost, browLift) = if (scrollT < 1f) {
            val sample = WatcherPoseInterpolator.sampleScrollWatch(scrollT, target.gazeY)
            Triple(sample.gazeY, sample.liftOffset, sample.browLift)
        } else {
            Triple(exprGazeY, 0f, 0f)
        }

        val ptrW = if (resolvedPtrActive) 1f else pointerBlend.value
        val finalGazeX = if (ptrW > 0.001f) {
            WatcherPoseInterpolator.lerp(exprGazeX, lastPointerX, ptrW)
        } else {
            exprGazeX
        }
        val finalGazeY = if (ptrW > 0.001f) {
            WatcherPoseInterpolator.lerp(baseGazeY, lastPointerY, ptrW)
        } else {
            baseGazeY
        }

        val blinkT = blinkAnim.value
        val blinkOpenness = if (blinkT in 0.001f..0.999f) {
            WatcherPoseInterpolator.sampleBlinkOpenness(blinkT)
        } else {
            1f
        }

        // Reference exprGen so Compose invalidates cleanly when snap completes
        @Suppress("UNUSED_EXPRESSION")
        exprGen

        drawIntoCanvas { canvas ->
            renderer.draw(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                skinId = skinId,
                pose = currentPose,
                avatarConfig = avatarConfig,
                gazeX = finalGazeX,
                gazeY = finalGazeY,
                blinkOpenness = blinkOpenness,
                headLift = liftBoost - currentPose.headDroop * 0.35f,
                scrollBrowLift = browLift,
                timeSec = 0f,
                optimized = optimized,
                statusOverride = statusLevel,
                isStartled = false
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WatcherEmojiPillScalePreview() {
    ReelCounterTheme {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WatcherEmoji(skinId = WatcherSkinId.SOCIAL_INSTAGRAM, expression = WatcherExpression.WATCHING, modifier = Modifier.size(26.dp))
            WatcherEmoji(skinId = WatcherSkinId.SOCIAL_X, expression = WatcherExpression.SUSPICIOUS, modifier = Modifier.size(26.dp))
            WatcherEmoji(skinId = WatcherSkinId.SOCIAL_TIKTOK, expression = WatcherExpression.AMUSED, modifier = Modifier.size(26.dp))
            WatcherEmoji(skinId = WatcherSkinId.SPORT_CRICKET_BAT, expression = WatcherExpression.CALM, modifier = Modifier.size(26.dp))
            WatcherEmoji(skinId = WatcherSkinId.BIG_EYES, expression = WatcherExpression.CALM, modifier = Modifier.size(26.dp))
            WatcherEmoji(skinId = WatcherSkinId.BOY_AVATAR, expression = WatcherExpression.LOVE, modifier = Modifier.size(26.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WatcherEmojiCardScalePreview() {
    ReelCounterTheme {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WatcherEmoji(skinId = WatcherSkinId.SOCIAL_X, expression = WatcherExpression.ANGRY, modifier = Modifier.size(96.dp))
            WatcherEmoji(skinId = WatcherSkinId.SPORT_CRICKET_BAT, expression = WatcherExpression.WATCHING, modifier = Modifier.size(96.dp))
            WatcherEmoji(skinId = WatcherSkinId.SPORT_TROPHY, expression = WatcherExpression.LOVE, modifier = Modifier.size(96.dp))
            WatcherEmoji(skinId = WatcherSkinId.BRILLIANT_SPARK, expression = WatcherExpression.AMUSED, modifier = Modifier.size(96.dp))
        }
    }
}
