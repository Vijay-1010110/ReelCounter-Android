package com.reelcounter.app.platform.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.domain.model.WatcherAvatarConfig
import com.reelcounter.app.domain.model.WatcherExpression
import com.reelcounter.app.domain.model.WatcherSkinId
import com.reelcounter.app.ui.watcher.EyeMode
import com.reelcounter.app.ui.watcher.WatcherCanvasRenderer
import com.reelcounter.app.ui.watcher.WatcherExpressionPoses
import com.reelcounter.app.ui.watcher.WatcherPose
import com.reelcounter.app.ui.watcher.WatcherPoseInterpolator

/**
 * Lightweight native [View] hosting [WatcherCanvasRenderer] inside the Dynamic Island overlay.
 *
 * Battery & cost guarantees:
 * - Always renders in `optimized = true` (Cheap / No-Bloom) mode.
 * - Zero infinite 60fps loop: runs short event-driven [ValueAnimator]s ONLY for scroll-watch flicks
 *   (~460ms), expression blends (~280ms), and discrete blinks (~155ms/290ms every ~4.2s).
 * - Cancels every animator and callback immediately in [onDetachedFromWindow].
 */
class WatcherEmojiView(context: Context) : View(context) {

    private val renderer = WatcherCanvasRenderer()

    private var skinId: WatcherSkinId = WatcherSkinId.BIG_EYES
    private var avatarConfig: WatcherAvatarConfig = WatcherAvatarConfig()
    private var expression: WatcherExpression = WatcherExpression.CALM
    private var optimized: Boolean = true
    private var statusOverride: Int? = null

    private val startPose = WatcherPose().apply {
        copyFrom(WatcherExpressionPoses.poseFor(WatcherExpression.CALM))
    }
    private val currentPose = WatcherPose().apply {
        copyFrom(WatcherExpressionPoses.poseFor(WatcherExpression.CALM))
    }
    private var targetPose: WatcherPose = WatcherExpressionPoses.poseFor(WatcherExpression.CALM)

    private var gazeX: Float = currentPose.gazeX
    private var gazeY: Float = currentPose.gazeY
    private var startGazeX: Float = gazeX
    private var startGazeY: Float = gazeY
    private var blinkOpenness: Float = 1f
    private var headLift: Float = 0f
    private var scrollBrowLift: Float = 0f
    private var pointerActive: Boolean = false
    private var batterySaverPaused: Boolean = false
    private var startPointerGazeX: Float = 0f
    private var startPointerGazeY: Float = 0f

    private var scrollAnimator: ValueAnimator? = null
    private var exprAnimator: ValueAnimator? = null
    private var blinkAnimator: ValueAnimator? = null
    private var pointerReturnAnimator: ValueAnimator? = null
    private val blinkHandler = Handler(Looper.getMainLooper())
    private val glanceResetRunnable = Runnable {
        setPointerTarget(0f, 0f, active = false)
    }

    private val blinkRunnable = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow || batterySaverPaused) return
            if (currentPose.eyeMode == EyeMode.OPEN) {
                playBlink()
            }
            blinkHandler.postDelayed(this, BLINK_INTERVAL_MS)
        }
    }

    fun setAppearance(
        prefs: WatcherAppearancePrefs,
        activePackageName: String? = null,
        batterySaverActive: Boolean = false
    ) {
        val resolvedSkin = prefs.resolveSkinForPackage(activePackageName)
        val effectiveOpt = prefs.effectiveOptimized(batterySaverActive)
        val changed = skinId != resolvedSkin ||
            avatarConfig != prefs.avatarConfig ||
            optimized != effectiveOpt ||
            batterySaverPaused != batterySaverActive
        skinId = resolvedSkin
        avatarConfig = prefs.avatarConfig
        optimized = effectiveOpt
        val wasPaused = batterySaverPaused
        batterySaverPaused = batterySaverActive
        if (batterySaverActive) {
            blinkHandler.removeCallbacks(blinkRunnable)
            blinkAnimator?.cancel()
            blinkOpenness = 1f
        } else if (wasPaused && isAttachedToWindow) {
            blinkHandler.removeCallbacks(blinkRunnable)
            blinkHandler.postDelayed(blinkRunnable, INITIAL_BLINK_DELAY_MS)
        }
        if (changed) invalidate()
    }

    /**
     * Points the eyes directly toward touched/dragged coordinates on screen,
     * preserving diagonal direction and easing smoothly back on release.
     */
    fun setPointerTarget(normX: Float, normY: Float, active: Boolean) {
        if (active) {
            blinkHandler.removeCallbacks(glanceResetRunnable)
            pointerReturnAnimator?.cancel()
            scrollAnimator?.cancel()
            pointerActive = true
            val len = kotlin.math.hypot(normX.toDouble(), normY.toDouble()).toFloat()
            val (dirX, dirY) = if (len > 1f) (normX / len) to (normY / len) else normX to normY
            gazeX = (dirX * 0.94f).coerceIn(-1f, 1f)
            gazeY = (dirY * 0.90f).coerceIn(-1f, 1f)
            invalidate()
        } else if (pointerActive) {
            pointerActive = false
            startPointerGazeX = gazeX
            startPointerGazeY = gazeY
            pointerReturnAnimator?.cancel()
            pointerReturnAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 260L
                interpolator = DecelerateInterpolator()
                addUpdateListener { anim ->
                    val t = anim.animatedValue as Float
                    if (!pointerActive && scrollAnimator?.isRunning != true) {
                        gazeX = WatcherPoseInterpolator.lerp(startPointerGazeX, targetPose.gazeX, t)
                        gazeY = WatcherPoseInterpolator.lerp(startPointerGazeY, targetPose.gazeY, t)
                        invalidate()
                    }
                }
                start()
            }
        }
    }

    /**
     * Briefly looks toward a screen click/tap target relative to the emoji's position,
     * then smoothly eases back after [holdMs].
     */
    fun glanceAtTarget(normX: Float, normY: Float, holdMs: Long = 520L) {
        setPointerTarget(normX, normY, active = true)
        blinkHandler.removeCallbacks(glanceResetRunnable)
        blinkHandler.postDelayed(glanceResetRunnable, holdMs)
    }

    fun setStatusLevel(level: Int?) {
        if (statusOverride == level) return
        statusOverride = level
        invalidate()
    }

    fun setExpression(newExpression: WatcherExpression) {
        if (expression == newExpression) return
        expression = newExpression
        targetPose = WatcherExpressionPoses.poseFor(newExpression)
        startPose.copyFrom(currentPose)
        startGazeX = gazeX
        startGazeY = gazeY

        exprAnimator?.cancel()
        exprAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 280L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                currentPose.copyFrom(startPose)
                WatcherPoseInterpolator.blendPose(currentPose, targetPose, t)
                if (!pointerActive && scrollAnimator?.isRunning != true) {
                    gazeX = WatcherPoseInterpolator.lerp(startGazeX, targetPose.gazeX, t)
                    gazeY = WatcherPoseInterpolator.lerp(startGazeY, targetPose.gazeY, t)
                }
                headLift = -currentPose.headDroop * 0.35f
                invalidate()
            }
            start()
        }
    }

    /**
     * Plays the 460ms upward tracking eye-flick when the user scrolls to a new reel.
     */
    fun triggerScrollWatch() {
        if (pointerActive) return
        scrollAnimator?.cancel()
        scrollAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 460L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                if (pointerActive) return@addUpdateListener
                val t = anim.animatedValue as Float
                val sample = WatcherPoseInterpolator.sampleScrollWatch(t, targetPose.gazeY)
                gazeY = sample.gazeY
                headLift = sample.liftOffset - currentPose.headDroop * 0.35f
                scrollBrowLift = sample.browLift
                invalidate()
            }
            start()
        }
    }

    private fun playBlink() {
        blinkAnimator?.cancel()
        val durationMs = if (currentPose.energy < 0.5f) 290L else 155L
        blinkAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                blinkOpenness = WatcherPoseInterpolator.sampleBlinkOpenness(t)
                invalidate()
            }
            start()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        blinkHandler.removeCallbacks(blinkRunnable)
        blinkHandler.postDelayed(blinkRunnable, INITIAL_BLINK_DELAY_MS)
    }

    override fun onDetachedFromWindow() {
        blinkHandler.removeCallbacks(blinkRunnable)
        blinkHandler.removeCallbacks(glanceResetRunnable)
        scrollAnimator?.cancel()
        exprAnimator?.cancel()
        blinkAnimator?.cancel()
        pointerReturnAnimator?.cancel()
        pointerActive = false
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        renderer.draw(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            skinId = skinId,
            pose = currentPose,
            avatarConfig = avatarConfig,
            gazeX = gazeX,
            gazeY = gazeY,
            blinkOpenness = blinkOpenness,
            headLift = headLift,
            scrollBrowLift = scrollBrowLift,
            timeSec = 0f,
            optimized = optimized,
            statusOverride = statusOverride,
            isStartled = false
        )
    }

    companion object {
        private const val INITIAL_BLINK_DELAY_MS = 2600L
        private const val BLINK_INTERVAL_MS = 4200L
    }
}
