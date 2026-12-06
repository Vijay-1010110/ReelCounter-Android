package com.reelcounter.app.platform.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.reelcounter.app.ReelCounterApplication
import com.reelcounter.app.domain.analytics.ComparisonCalculator
import com.reelcounter.app.domain.detection.WatcherExpressionResolver
import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.EmotionMeterMode
import com.reelcounter.app.domain.model.IslandMetricDisplayMode
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import kotlin.math.hypot

/**
 * Ultra-lightweight native WindowManager Dynamic Island pill overlay.
 *
 * - Compact pill renders ONLY the animated Watcher Emoji + timer + reel count (no app name).
 * - Tap the island to expand; tap it again OR tap anywhere outside on screen to collapse.
 * - Eye gaze follows the user's touched/dragged finger in real time and eases back on release.
 */
class DynamicIslandOverlayController(
    private val context: Context,
    private val onStepBackClicked: () -> Unit,
    private val onDismissSessionClicked: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    private var rootContainer: LinearLayout? = null
    private var emojiView: WatcherEmojiView? = null
    private var compactLabel: TextView? = null
    private var expandedPanel: LinearLayout? = null
    private var expandedStatsView: TextView? = null
    private var progressBar: ProgressBar? = null

    private var isAttached = false
    private var isExpanded = false
    private var isFullscreenHidden = false
    private var lastObservedSessionReels = -1
    private var lastActivityMs = 0L
    private var lastReelChangeMs = 0L
    private var wakeReactionUntilMs = 0L
    private var lastResolvedExpression = com.reelcounter.app.domain.model.WatcherExpression.CALM
    private val recentSwipeTimesMs = LongArray(3)
    private var swipeRingIndex = 0
    private var suppressedForPackage: String? = null
    private val tempEmojiLoc = IntArray(2)
    private val compactSpannable = SpannableStringBuilder()

    fun resetSuppression() {
        suppressedForPackage = null
    }

    /**
     * Points the Dynamic Island watcher's eyes toward any clicked or interacted element on screen
     * by comparing [screenX, screenY] with the emoji's actual window coordinates.
     */
    fun lookAtScreenPoint(screenX: Float, screenY: Float, holdMs: Long = 520L) {
        mainHandler.post {
            val emoji = emojiView ?: return@post
            if (!isAttached) return@post
            emoji.getLocationOnScreen(tempEmojiLoc)
            val centerX = tempEmojiLoc[0] + emoji.width * 0.5f
            val centerY = tempEmojiLoc[1] + emoji.height * 0.5f
            val dm = context.resources.displayMetrics
            val normX = (screenX - centerX) / maxOf(dm.widthPixels * 0.35f, dp(120).toFloat())
            val normY = (screenY - centerY) / maxOf(dm.heightPixels * 0.32f, dp(140).toFloat())
            emoji.glanceAtTarget(normX, normY, holdMs)
        }
    }

    fun update(state: DynamicIslandState) {
        mainHandler.post {
            if (!state.isVisible || !Settings.canDrawOverlays(context)) {
                detachInternal()
                return@post
            }
            if (suppressedForPackage == state.activePackageName) {
                detachInternal()
                return@post
            }

            if (!isAttached) {
                attachInternal(state)
            }
            bindState(state)

            val shouldHideFullscreen = state.suppressForFullscreenIdle && !isExpanded
            val container = rootContainer
            if (container != null) {
                if (shouldHideFullscreen && !isFullscreenHidden) {
                    isFullscreenHidden = true
                    container.animate().cancel()
                    container.animate()
                        .alpha(0f)
                        .setDuration(220L)
                        .withEndAction {
                            if (isFullscreenHidden) {
                                rootContainer?.visibility = View.GONE
                            }
                        }
                        .start()
                } else if (!shouldHideFullscreen && isFullscreenHidden) {
                    isFullscreenHidden = false
                    container.animate().cancel()
                    container.visibility = View.VISIBLE
                    container.alpha = 0f
                    container.animate()
                        .alpha(1f)
                        .setDuration(180L)
                        .start()
                }
            }
        }
    }

    fun hide() {
        mainHandler.post {
            detachInternal()
        }
    }

    private fun setExpanded(expand: Boolean) {
        if (isExpanded == expand) return
        isExpanded = expand
        expandedPanel?.visibility = if (expand) View.VISIBLE else View.GONE
    }

    private fun attachInternal(state: DynamicIslandState) {
        if (isAttached) return
        isExpanded = false

        lateinit var hideBtn: TextView
        lateinit var stepBackBtn: TextView
        lateinit var emoji: WatcherEmojiView

        val container = object : LinearLayout(context) {
            private var downRawX = 0f
            private var downRawY = 0f
            private var movedPastSlop = false
            private var startedOnActionBtn = false

            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_OUTSIDE -> {
                        if (isExpanded) {
                            setExpanded(false)
                        }
                        return false
                    }
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = ev.rawX
                        downRawY = ev.rawY
                        movedPastSlop = false
                        startedOnActionBtn = isExpanded && (
                            isRawPointInside(hideBtn, ev.rawX, ev.rawY) ||
                                isRawPointInside(stepBackBtn, ev.rawX, ev.rawY)
                            )
                        updateEmojiPointer(emoji, ev.rawX, ev.rawY, active = true)
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (hypot(ev.rawX - downRawX, ev.rawY - downRawY) > touchSlop) {
                            movedPastSlop = true
                        }
                        updateEmojiPointer(emoji, ev.rawX, ev.rawY, active = true)
                    }
                    MotionEvent.ACTION_UP -> {
                        updateEmojiPointer(emoji, ev.rawX, ev.rawY, active = false)
                        if (!movedPastSlop && !startedOnActionBtn) {
                            setExpanded(!isExpanded)
                        }
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        updateEmojiPointer(emoji, ev.rawX, ev.rawY, active = false)
                    }
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), dp(6), dp(15), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#B8101216"))
                setStroke(dp(1), Color.parseColor("#3DFFFFFF"))
            }
            elevation = dp(6).toFloat()
        }

        val compactRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val appearance = currentAppearancePrefs()
        emoji = WatcherEmojiView(context).apply {
            val size = dp(36)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = dp(9)
            }
            setAppearance(appearance, state.activePackageName, currentOsBatterySaver())
        }

        val label = TextView(context).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }

        compactRow.addView(emoji)
        compactRow.addView(label)
        container.addView(compactRow)

        val expanded = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(8), 0, dp(2))
        }

        val expandedText = TextView(context).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            fontFeatureSettings = "tnum"
        }

        val progress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(4)
            ).apply {
                topMargin = dp(6)
                bottomMargin = dp(8)
            }
        }

        val actionsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }

        hideBtn = TextView(context).apply {
            text = "Hide"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                suppressedForPackage = state.activePackageName
                detachInternal()
                onDismissSessionClicked()
            }
        }

        stepBackBtn = TextView(context).apply {
            text = "Step Back"
            setTextColor(Color.parseColor("#34D399"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(10), dp(4), dp(4), dp(4))
            setOnClickListener {
                detachInternal()
                onStepBackClicked()
            }
        }

        actionsRow.addView(hideBtn)
        actionsRow.addView(stepBackBtn)
        expanded.addView(expandedText)
        expanded.addView(progress)
        expanded.addView(actionsRow)
        container.addView(expanded)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(10)
        }

        try {
            windowManager.addView(container, params)
            rootContainer = container
            emojiView = emoji
            compactLabel = label
            expandedPanel = expanded
            expandedStatsView = expandedText
            progressBar = progress
            lastObservedSessionReels = state.sessionReels
            val nowMs = System.currentTimeMillis()
            lastActivityMs = nowMs
            lastReelChangeMs = nowMs
            wakeReactionUntilMs = 0L
            lastResolvedExpression = com.reelcounter.app.domain.model.WatcherExpression.CALM
            recentSwipeTimesMs.fill(0L)
            isAttached = true
        } catch (_: Throwable) {
            isAttached = false
        }
    }

    private fun updateEmojiPointer(
        emoji: WatcherEmojiView,
        rawX: Float,
        rawY: Float,
        active: Boolean
    ) {
        if (!active) {
            emoji.setPointerTarget(0f, 0f, active = false)
            return
        }
        val loc = IntArray(2)
        emoji.getLocationOnScreen(loc)
        val centerX = loc[0] + emoji.width * 0.5f
        val centerY = loc[1] + emoji.height * 0.5f
        val normRange = maxOf(emoji.width * 1.9f, dp(52).toFloat())
        val nx = ((rawX - centerX) / normRange).coerceIn(-1f, 1f)
        val ny = ((rawY - centerY) / normRange).coerceIn(-1f, 1f)
        emoji.setPointerTarget(nx, ny, active = true)
    }

    private fun isRawPointInside(view: View, rawX: Float, rawY: Float): Boolean {
        if (view.visibility != View.VISIBLE) return false
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        return rawX >= loc[0] && rawX <= loc[0] + view.width &&
            rawY >= loc[1] && rawY <= loc[1] + view.height
    }

    private fun bindState(state: DynamicIslandState) {
        val nowMs = System.currentTimeMillis()
        val didSwipe = lastObservedSessionReels in 0 until state.sessionReels
        if (didSwipe) {
            val wasSleepy = lastResolvedExpression == com.reelcounter.app.domain.model.WatcherExpression.SLEEPING ||
                lastResolvedExpression == com.reelcounter.app.domain.model.WatcherExpression.DROWSY ||
                lastResolvedExpression == com.reelcounter.app.domain.model.WatcherExpression.TIRED
            lastActivityMs = nowMs
            lastReelChangeMs = nowMs
            if (wasSleepy) {
                wakeReactionUntilMs = nowMs + 1400L
            }
            recentSwipeTimesMs[swipeRingIndex % recentSwipeTimesMs.size] = nowMs
            swipeRingIndex += 1
            emojiView?.triggerScrollWatch()
        } else {
            if (lastActivityMs == 0L) lastActivityMs = nowMs
            if (lastReelChangeMs == 0L) lastReelChangeMs = nowMs
        }
        lastObservedSessionReels = state.sessionReels

        val idleSeconds = ((nowMs - lastActivityMs).coerceAtLeast(0L)) / 1000L
        val sameReelSeconds = ((nowMs - lastReelChangeMs).coerceAtLeast(0L)) / 1000L
        val oldestSwipe = recentSwipeTimesMs.minOrNull() ?: 0L
        val isFastBurst = didSwipe && oldestSwipe > 0L && (nowMs - oldestSwipe) <= 4_000L
        val justSwipedWake = nowMs < wakeReactionUntilMs

        val statusLevel = if (state.emotionMeterMode == EmotionMeterMode.STUDY_AND_SURF) {
            0
        } else {
            when {
                state.reelProgress >= 3.0f || state.timeProgress >= 3.0f || state.isOverLimit -> 2
                state.reelProgress >= 0.72f || state.timeProgress >= 0.72f -> 1
                else -> 0
            }
        }
        val expression = WatcherExpressionResolver.resolve(
            state = state,
            idleSeconds = idleSeconds,
            sameReelSeconds = sameReelSeconds,
            isSessionJustEnded = false,
            bingeThreshold = currentBingeThreshold(),
            isFastBurst = isFastBurst,
            justSwipedWake = justSwipedWake
        )
        lastResolvedExpression = expression

        val appearance = currentAppearancePrefs()
        emojiView?.apply {
            setAppearance(appearance, state.activePackageName, currentOsBatterySaver())
            setStatusLevel(statusLevel)
            setExpression(expression)
        }

        // Compact pill: NO app name. Show reel count ONLY when actively watching Reels / Shorts!
        val timeText = when (appearance.islandTimeMode) {
            IslandMetricDisplayMode.ACCUMULATED_TODAY ->
                ComparisonCalculator.formatDuration(state.todayTotalSeconds)
            IslandMetricDisplayMode.CURRENT_SESSION ->
                ComparisonCalculator.formatClock(state.sessionSeconds)
        }
        val reelValue = when (appearance.islandReelMode) {
            IslandMetricDisplayMode.ACCUMULATED_TODAY -> state.todayTotalReels
            IslandMetricDisplayMode.CURRENT_SESSION -> state.sessionReels
        }
        compactLabel?.text = if (state.isInReelSurface) {
            compactSpannable.clear()
            compactSpannable.clearSpans()
            compactSpannable.append(timeText)
            compactSpannable.append("  •  ")
            val numStart = compactSpannable.length
            compactSpannable.append(reelValue.toString())
            val numEnd = compactSpannable.length
            compactSpannable.setSpan(RelativeSizeSpan(1.26f), numStart, numEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            compactSpannable.setSpan(StyleSpan(Typeface.BOLD), numStart, numEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            compactSpannable.setSpan(ForegroundColorSpan(Color.WHITE), numStart, numEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            compactSpannable
        } else {
            timeText
        }

        val sessionClock = ComparisonCalculator.formatClock(state.sessionSeconds)
        val todayTime = ComparisonCalculator.formatDuration(state.todayTotalSeconds)
        val budgetNote = if (state.expressionScale < 0.999f) {
            "  •  Pace ${state.activeExpressionReelLimit}r (${(state.expressionScale * 100).toInt()}%)"
        } else {
            ""
        }
        expandedStatsView?.text = when {
            state.isInReelSurface ->
                "Session $sessionClock  •  ${state.sessionReels} reels\n" +
                    "${state.activeAppName} today: $todayTime  •  ${state.todayTotalReels}/${state.dailyReelLimit} reels$budgetNote"
            state.emotionMeterMode == EmotionMeterMode.STUDY_AND_SURF ->
                "Session $sessionClock  •  Focus / Surf mode\n" +
                    "${state.activeAppName} today: $todayTime"
            else ->
                "Session $sessionClock  •  ${state.sessionReels} reels\n" +
                    "${state.activeAppName} today: $todayTime  •  Limit ${state.dailyTimeLimitSeconds / 60}m$budgetNote"
        }
        val activeProgress = if (state.isInReelSurface) {
            maxOf(state.reelProgress, state.timeProgress)
        } else {
            state.timeProgress
        }
        progressBar?.progress = (activeProgress * 100).toInt().coerceIn(0, 100)
    }

    private fun currentAppearancePrefs(): WatcherAppearancePrefs {
        val app = context.applicationContext as? ReelCounterApplication
        return app?.container?.watcherPreferences?.appearanceFlow?.value ?: WatcherAppearancePrefs()
    }

    private fun currentOsBatterySaver(): Boolean {
        val app = context.applicationContext as? ReelCounterApplication
        return app?.container?.osBatterySaverFlow?.value == true
    }

    private fun currentBingeThreshold(): Int {
        val app = context.applicationContext as? ReelCounterApplication
        return app?.container?.goalsPreferences?.goalsFlow?.value?.sessionBingeReelThreshold ?: 20
    }

    private fun detachInternal() {
        if (!isAttached) return
        try {
            rootContainer?.let { windowManager.removeViewImmediate(it) }
        } catch (_: Throwable) {
            // Safe cleanup if window token already detached
        } finally {
            rootContainer = null
            emojiView = null
            compactLabel = null
            expandedPanel = null
            expandedStatsView = null
            progressBar = null
            lastObservedSessionReels = -1
            isAttached = false
            isExpanded = false
            isFullscreenHidden = false
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }
}
