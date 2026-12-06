package com.reelcounter.app.platform.tracking

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.reelcounter.app.ReelCounterApplication
import com.reelcounter.app.data.prefs.WatcherPreferences
import com.reelcounter.app.data.repository.StatsRepositoryImpl
import com.reelcounter.app.domain.detection.AdaptiveExpressionBudget
import com.reelcounter.app.domain.detection.ReelTransitionStateMachine
import com.reelcounter.app.domain.detection.TrackedAppCatalog
import com.reelcounter.app.domain.model.DailyTotalSummary
import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.EmotionMeterMode
import com.reelcounter.app.platform.notification.DoomscrollAlertManager
import com.reelcounter.app.platform.overlay.DynamicIslandOverlayController
import com.reelcounter.app.widget.ReelCounterWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * Event-driven AccessibilityService designed for <1% daily battery overhead.
 *
 * Key battery & accuracy safeguards:
 * 1. Immediate early return on non-social packages before any node inspection.
 * 2. Throttled non-sticky surface detection: checks actual fullscreen short-video player IDs / URLs
 *    and excludes comments, DMs, profile grids, search, and normal feed lists.
 * 3. Screen-off BroadcastReceiver flushes pending metrics and tears down overlay + timer immediately.
 * 4. Click & scroll-target eye tracking via OS bounds comparison (no background polling).
 */
class ReelAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val stateMachine = ReelTransitionStateMachine()
    private val tempBounds = Rect()

    private lateinit var repository: StatsRepositoryImpl
    private lateinit var watcherPrefs: WatcherPreferences
    private lateinit var alertManager: DoomscrollAlertManager
    private lateinit var islandController: DynamicIslandOverlayController

    private var tickJob: Job? = null
    private var delayedSurfaceJob: Job? = null
    private var isScreenInteractive = true
    private var screenReceiverRegistered = false
    private var cachedTodayDay: Long = -1L
    private var cachedTodayBaseSummary: DailyTotalSummary = DailyTotalSummary.empty(0L)
    private var lastWidgetUpdateMs: Long = 0L
    private var lastSurfaceInspectMs: Long = 0L
    private var currentExpressionScale: Float = 1.0f
    private var currentEffectiveReels: Int = 0
    private var currentEffectiveTimeSec: Long = 0L
    private var consecutiveSystemUiTicks: Int = 0
    private var lastScreenInteractionMs: Long = 0L
    private var wasYoutubeFullscreen: Boolean = false
    private var wasYoutubeControlsVisible: Boolean = false

    private data class ScreenSurfaceResult(
        val isInReelSurface: Boolean,
        val hasShortUrl: Boolean = false,
        val hasFullscreenVerticalPager: Boolean = false,
        val isYoutubeFullscreenWatch: Boolean = false,
        val hasVisibleYoutubeControls: Boolean = false
    )

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    stopActiveTracking()
                }
                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val container = (application as ReelCounterApplication).container
        repository = container.statsRepository
        watcherPrefs = container.watcherPreferences
        alertManager = container.alertManager
        islandController = DynamicIslandOverlayController(
            context = this,
            onStepBackClicked = {
                performGlobalAction(GLOBAL_ACTION_HOME)
            },
            onDismissSessionClicked = {
                alertManager.clearLiveSessionNotification()
            }
        )

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        isScreenInteractive = powerManager.isInteractive
        isServiceConnected = true

        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED or
                AccessibilityEvent.TYPE_VIEW_SCROLLED or
                AccessibilityEvent.TYPE_VIEW_CLICKED or
                AccessibilityEvent.TYPE_VIEW_LONG_CLICKED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 200
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }

        if (!screenReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            screenReceiverRegistered = true
        }
        refreshTodayCacheIfNeeded()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        // Recover cleanly if OS dropped ACTION_SCREEN_ON / ACTION_USER_PRESENT during Doze or overnight lock
        if (!isScreenInteractive) {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm?.isInteractive != true) return
            isScreenInteractive = true
        }
        try {
            handleAccessibilityEvent(event)
        } catch (_: Throwable) {
            // Never allow transient binder / AccessibilityNodeInfo exceptions to crash the service
        }
    }

    private fun handleAccessibilityEvent(event: AccessibilityEvent) {
        isServiceConnected = true
        val nowMs = System.currentTimeMillis()

        if (event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            val activePkg = stateMachine.snapshot().activePackage
            if (activePkg != null) {
                val fgPkg = currentForegroundWindowPackage()
                if (fgPkg != null && fgPkg != activePkg && !isTransientSystemOrIme(fgPkg) && fgPkg != packageName) {
                    recordExitSnapshot(nowMs)
                    val delta = stateMachine.onForegroundPackageChanged(fgPkg, repository.isEnabledSocialPackage(fgPkg), nowMs)
                    if (delta != null) flushDeltaAsync(delta, triggerWidget = true)
                    stopTickerAndHideOverlay()
                }
            }
            if (event.packageName == null) return
        }

        val pkg = event.packageName?.toString() ?: return
        // Ignore transient IME / SystemUI notifications cleanly without killing active session prematurely
        if (isTransientSystemOrIme(pkg) || pkg == packageName) return

        val isBrowser = TrackedAppCatalog.isBrowserPackage(pkg)
        val isExplicitTracked = repository.isEnabledSocialPackage(pkg)

        // Early return for untracked non-browser apps (e.g. Launcher / Settings / Home)
        if (!isExplicitTracked && !isBrowser) {
            val previousPkg = stateMachine.snapshot().activePackage
            if (previousPkg != null &&
                (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                    event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
            ) {
                val fgPkg = if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                    pkg
                } else {
                    currentForegroundWindowPackage()
                }
                if (fgPkg == pkg || (fgPkg != null && fgPkg != previousPkg && !isTransientSystemOrIme(fgPkg))) {
                    recordExitSnapshot(nowMs)
                    val delta = stateMachine.onForegroundPackageChanged(pkg, false, nowMs)
                    if (delta != null) flushDeltaAsync(delta, triggerWidget = true)
                    stopTickerAndHideOverlay()
                }
            }
            return
        }

        // For browsers that aren't explicitly enabled in Tracked Apps, ONLY track while at a short-video URL
        val surfaceEval = if (isBrowser && !isExplicitTracked) {
            inspectActiveScreenSurface(pkg)
        } else {
            null
        }
        val isSocial = isExplicitTracked || (surfaceEval?.hasShortUrl == true)

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val previousSnapshotPkg = stateMachine.snapshot().activePackage
                if (previousSnapshotPkg != null && (!isSocial || previousSnapshotPkg != pkg)) {
                    recordExitSnapshot(nowMs)
                }
                val delta = stateMachine.onForegroundPackageChanged(
                    newPackage = pkg,
                    isTrackedSocialApp = isSocial,
                    nowMs = nowMs
                )
                if (delta != null) {
                    flushDeltaAsync(delta, triggerWidget = true)
                }

                if (!isSocial) {
                    if (previousSnapshotPkg != null) {
                        stopTickerAndHideOverlay()
                    }
                    return
                }

                if (previousSnapshotPkg != pkg) {
                    consecutiveSystemUiTicks = 0
                    wasYoutubeFullscreen = false
                    wasYoutubeControlsVisible = false
                    lastScreenInteractionMs = nowMs
                    islandController.resetSuppression()
                    refreshTodayCacheIfNeeded()
                    computeAndApplySessionBudget(nowMs)
                }

                val activeSurface = surfaceEval ?: inspectActiveScreenSurface(pkg, event)
                lastSurfaceInspectMs = nowMs
                stateMachine.onReelSurfaceDetected(activeSurface.isInReelSurface)
                updateYoutubeFullscreenState(pkg, activeSurface, nowMs)
                ensureTickerRunning()
                publishLiveState(nowMs)
            }

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                if (!isSocial) {
                    if (isBrowser && stateMachine.snapshot().activePackage == pkg) {
                        val delta = stateMachine.onForegroundPackageChanged(pkg, false, nowMs)
                        if (delta != null) flushDeltaAsync(delta, triggerWidget = true)
                        stopTickerAndHideOverlay()
                    }
                    return
                }
                val surfaceCooldown = when {
                    isOsBatterySaverOn() -> SURFACE_RECHECK_BATTERY_SAVER_MS
                    wasYoutubeFullscreen && (nowMs - lastScreenInteractionMs <= 6_000L) ->
                        YOUTUBE_FULLSCREEN_SCAN_COOLDOWN_MS
                    else -> SURFACE_RECHECK_COOLDOWN_MS
                }
                if (nowMs - lastSurfaceInspectMs < surfaceCooldown) return
                lastSurfaceInspectMs = nowMs

                val prevInReels = stateMachine.snapshot().isInReelSurface
                val prevFs = wasYoutubeFullscreen
                val prevControls = wasYoutubeControlsVisible
                val activeSurface = surfaceEval ?: inspectActiveScreenSurface(pkg)
                stateMachine.onReelSurfaceDetected(activeSurface.isInReelSurface)
                updateYoutubeFullscreenState(pkg, activeSurface, nowMs)
                if (prevInReels != activeSurface.isInReelSurface ||
                    prevFs != wasYoutubeFullscreen ||
                    prevControls != wasYoutubeControlsVisible
                ) {
                    publishLiveState(nowMs)
                }
            }

            AccessibilityEvent.TYPE_VIEW_CLICKED,
            AccessibilityEvent.TYPE_VIEW_LONG_CLICKED -> {
                if (!isSocial) return
                lastScreenInteractionMs = nowMs
                try {
                    event.source?.let { src ->
                        try {
                            src.getBoundsInScreen(tempBounds)
                            if (!tempBounds.isEmpty) {
                                islandController.lookAtScreenPoint(
                                    tempBounds.exactCenterX(),
                                    tempBounds.exactCenterY()
                                )
                            }
                        } finally {
                            @Suppress("DEPRECATION")
                            src.recycle()
                        }
                    }
                } catch (_: Throwable) {
                }

                if (wasYoutubeFullscreen) {
                    publishLiveState(nowMs)
                }

                // Navigation clicks often open/close Reels, Shorts, or Comments right after click animation
                delayedSurfaceJob?.cancel()
                delayedSurfaceJob = serviceScope.launch {
                    delay(220L)
                    if (!isScreenInteractive || stateMachine.snapshot().activePackage != pkg) return@launch
                    val res = inspectActiveScreenSurface(pkg)
                    val resNow = System.currentTimeMillis()
                    lastSurfaceInspectMs = resNow
                    val changed = stateMachine.snapshot().isInReelSurface != res.isInReelSurface ||
                        wasYoutubeFullscreen != res.isYoutubeFullscreenWatch ||
                        wasYoutubeControlsVisible != res.hasVisibleYoutubeControls
                    stateMachine.onReelSurfaceDetected(res.isInReelSurface)
                    updateYoutubeFullscreenState(pkg, res, resNow)
                    if (changed) {
                        publishLiveState(resNow)
                    }
                }
            }

            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (!isSocial) return
                lastScreenInteractionMs = nowMs
                if (stateMachine.snapshot().activePackage != pkg) {
                    if (stateMachine.snapshot().activePackage != null) {
                        recordExitSnapshot(nowMs)
                    }
                    val delta = stateMachine.onForegroundPackageChanged(pkg, true, nowMs)
                    if (delta != null) flushDeltaAsync(delta, triggerWidget = true)
                    consecutiveSystemUiTicks = 0
                    islandController.resetSuppression()
                    refreshTodayCacheIfNeeded()
                    computeAndApplySessionBudget(nowMs)
                    ensureTickerRunning()
                }

                // Ignore pure horizontal scrolls (photo carousels, Story rows)
                val absDx = abs(event.scrollDeltaX)
                val absDy = abs(event.scrollDeltaY)
                if (absDx > absDy && absDx > 0) return

                val source = try {
                    event.source
                } catch (_: Throwable) {
                    null
                }
                var sourceId: String? = null
                var sourceClass: String? = null
                var hasLargePlayerBounds = false
                try {
                    if (source != null) {
                        sourceId = source.viewIdResourceName
                        sourceClass = source.className?.toString()
                        source.getBoundsInScreen(tempBounds)
                        val dm = resources.displayMetrics
                        if (!tempBounds.isEmpty) {
                            hasLargePlayerBounds = tempBounds.width() >= dm.widthPixels * 0.68f &&
                                tempBounds.height() >= dm.heightPixels * 0.48f
                            // Direct eye gaze gently toward dragged/scrolled content
                            val gazeTargetY = if (event.scrollDeltaY >= 0) {
                                tempBounds.top.toFloat()
                            } else {
                                tempBounds.bottom.toFloat()
                            }
                            islandController.lookAtScreenPoint(
                                tempBounds.exactCenterX(),
                                gazeTargetY,
                                holdMs = 360L
                            )
                        }
                    } else {
                        sourceClass = event.className?.toString()
                    }
                } finally {
                    try {
                        @Suppress("DEPRECATION")
                        source?.recycle()
                    } catch (_: Throwable) {
                    }
                }

                // Never count scrolls originating from Comments sheets, DMs, search bars, or carousels
                if (TrackedAppCatalog.isExcludedUiToken(sourceId) ||
                    TrackedAppCatalog.isExcludedUiToken(sourceClass)
                ) {
                    return
                }

                val isVerticalMove = event.scrollDeltaY != 0 ||
                    event.scrollY > 0 ||
                    event.fromIndex >= 0 ||
                    event.toIndex >= 0
                if (!isVerticalMove) return

                val activeSurface = surfaceEval ?: inspectActiveScreenSurface(pkg)
                lastSurfaceInspectMs = nowMs
                val isExplicitPager = TrackedAppCatalog.isExplicitReelPagerNode(pkg, sourceId, sourceClass)
                val isContainerEligible = if (source != null) {
                    hasLargePlayerBounds || isExplicitPager
                } else {
                    activeSurface.isInReelSurface
                }

                val confirmedReels = activeSurface.isInReelSurface && isContainerEligible
                val wasInReels = stateMachine.snapshot().isInReelSurface
                val counted = stateMachine.onVerticalScrollCandidate(
                    nowMs = nowMs,
                    surfaceConfirmed = confirmedReels,
                    fromIndex = event.fromIndex,
                    toIndex = event.toIndex,
                    scrollDeltaY = event.scrollDeltaY
                )
                if (counted || wasInReels != confirmedReels) {
                    publishLiveState(nowMs)
                }
            }
        }
    }

    private fun inspectActiveScreenSurface(
        pkg: String,
        event: AccessibilityEvent? = null
    ): ScreenSurfaceResult {
        val isBrowser = TrackedAppCatalog.isBrowserPackage(pkg)
        val root = try {
            rootInActiveWindow
        } catch (_: Throwable) {
            null
        }

        if (root == null) {
            val eventClass = event?.className?.toString()
            val explicitMatch = eventClass != null &&
                TrackedAppCatalog.matchesReelSurfaceHint(pkg, listOf(eventClass))
            return ScreenSurfaceResult(
                isInReelSurface = explicitMatch || TrackedAppCatalog.isAlwaysShortVideoApp(pkg)
            )
        }

        return try {
            val scan = SurfaceScanAccumulator()
            val dm = resources.displayMetrics
            scanTree(
                node = root,
                pkg = pkg,
                isBrowser = isBrowser,
                depth = 0,
                maxDepth = MAX_SCAN_DEPTH,
                screenWidthPx = dm.widthPixels,
                screenHeightPx = dm.heightPixels,
                acc = scan
            )
            if (isBrowser) {
                val activeReels = if (scan.sawAddressBar) {
                    scan.matchedShortUrl
                } else {
                    // Browser toolbar sometimes auto-hides mid-scroll; keep last URL surface if already open
                    stateMachine.snapshot().activePackage == pkg && stateMachine.snapshot().isInReelSurface
                }
                ScreenSurfaceResult(
                    isInReelSurface = activeReels,
                    hasShortUrl = activeReels,
                    hasFullscreenVerticalPager = scan.hasFullscreenVerticalPager
                )
            } else {
                val cueFallbackActive = TrackedAppCatalog.supportsStrictCueFallback(pkg) &&
                    scan.hasFullscreenVerticalPager &&
                    scan.matchedPrimaryCue &&
                    scan.matchedSecondaryCue &&
                    !scan.hasRegularWatchScreen
                val baseActive = scan.matchedPlayerToken ||
                    TrackedAppCatalog.isAlwaysShortVideoApp(pkg) ||
                    cueFallbackActive
                val isInReels = baseActive && !scan.hasExcludedOverlay
                val isYoutube = TrackedAppCatalog.canonicalPackage(pkg).lowercase().contains("youtube")
                val isLandscape = dm.widthPixels > dm.heightPixels
                val isYoutubeFullscreenWatch = isYoutube && !isInReels && (
                    scan.hasFullscreenWatchPlayer ||
                        (isLandscape && (scan.hasRegularWatchScreen || scan.hasVisibleYoutubeControls))
                    )
                ScreenSurfaceResult(
                    isInReelSurface = isInReels,
                    hasFullscreenVerticalPager = scan.hasFullscreenVerticalPager,
                    isYoutubeFullscreenWatch = isYoutubeFullscreenWatch,
                    hasVisibleYoutubeControls = scan.hasVisibleYoutubeControls
                )
            }
        } finally {
            try {
                @Suppress("DEPRECATION")
                root.recycle()
            } catch (_: Throwable) {
            }
        }
    }

    private fun updateYoutubeFullscreenState(
        pkg: String,
        surface: ScreenSurfaceResult,
        nowMs: Long
    ) {
        val isYoutubeLong = pkg.lowercase().contains("youtube") && !surface.isInReelSurface
        if (!isYoutubeLong) {
            wasYoutubeFullscreen = false
            wasYoutubeControlsVisible = false
            return
        }
        val fsNow = surface.isYoutubeFullscreenWatch
        if (fsNow && !wasYoutubeFullscreen) {
            // Entering fullscreen: match YouTube's initial ~3.8s HUD display window
            lastScreenInteractionMs = nowMs
        } else if (fsNow && surface.hasVisibleYoutubeControls && !wasYoutubeControlsVisible) {
            // YouTube controls popped back up on user tap -> wake island in sync
            lastScreenInteractionMs = nowMs
        }
        wasYoutubeFullscreen = fsNow
        wasYoutubeControlsVisible = surface.hasVisibleYoutubeControls
    }

    private class SurfaceScanAccumulator {
        var matchedPlayerToken: Boolean = false
        var hasExcludedOverlay: Boolean = false
        var matchedShortUrl: Boolean = false
        var sawAddressBar: Boolean = false
        var hasFullscreenVerticalPager: Boolean = false
        var matchedPrimaryCue: Boolean = false
        var matchedSecondaryCue: Boolean = false
        var hasRegularWatchScreen: Boolean = false
        var hasFullscreenWatchPlayer: Boolean = false
        var hasVisibleYoutubeControls: Boolean = false
        var visitedNodes: Int = 0
    }

    private fun scanTree(
        node: AccessibilityNodeInfo,
        pkg: String,
        isBrowser: Boolean,
        depth: Int,
        maxDepth: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        acc: SurfaceScanAccumulator
    ) {
        if (acc.visitedNodes >= MAX_SCAN_NODES) return
        if (!node.isVisibleToUser) return
        acc.visitedNodes += 1

        val id = node.viewIdResourceName
        val cls = node.className?.toString()

        if (isBrowser) {
            val idLower = id?.lowercase().orEmpty()
            val isAddressBar = idLower.contains("url_bar") ||
                idLower.contains("location_bar") ||
                idLower.contains("url_view") ||
                idLower.contains("address") ||
                idLower.contains("omnibox") ||
                (cls?.contains("EditText") == true && idLower.contains("url"))
            if (isAddressBar) {
                val urlText = node.text?.toString()
                if (!urlText.isNullOrBlank()) {
                    acc.sawAddressBar = true
                    if (TrackedAppCatalog.matchesShortVideoUrl(urlText)) {
                        acc.matchedShortUrl = true
                    }
                }
            }
        } else {
            val isControl = cls?.endsWith("Button") == true || cls?.endsWith("ImageView") == true
            if (!isControl && TrackedAppCatalog.isOpenOverlayExclusionToken(id)) {
                node.getBoundsInScreen(tempBounds)
                // Only treat an overlay sheet/drawer as open when it actually occupies visible screen space
                val occupiesSheetArea = tempBounds.width() >= screenWidthPx * 0.45f &&
                    tempBounds.height() >= screenHeightPx * 0.20f &&
                    tempBounds.top < screenHeightPx &&
                    tempBounds.bottom > 0
                if (occupiesSheetArea) {
                    acc.hasExcludedOverlay = true
                }
            } else {
                val tokens = listOfNotNull(id, cls)
                if (tokens.isNotEmpty() && TrackedAppCatalog.matchesReelSurfaceHint(pkg, tokens)) {
                    acc.matchedPlayerToken = true
                }
                if (!acc.hasRegularWatchScreen && TrackedAppCatalog.isRegularWatchScreenToken(id)) {
                    node.getBoundsInScreen(tempBounds)
                    if (tempBounds.width() >= screenWidthPx * 0.40f &&
                        tempBounds.height() >= screenHeightPx * 0.12f
                    ) {
                        acc.hasRegularWatchScreen = true
                    }
                }
                if (!acc.hasFullscreenWatchPlayer && TrackedAppCatalog.isYoutubeFullscreenPlayerToken(id)) {
                    node.getBoundsInScreen(tempBounds)
                    if (tempBounds.width() >= screenWidthPx * 0.82f &&
                        tempBounds.height() >= screenHeightPx * 0.72f
                    ) {
                        acc.hasFullscreenWatchPlayer = true
                    }
                }
                if (!acc.hasVisibleYoutubeControls && TrackedAppCatalog.isYoutubeControlsOverlayToken(id)) {
                    node.getBoundsInScreen(tempBounds)
                    if (tempBounds.width() > 0 && tempBounds.height() > 0) {
                        acc.hasVisibleYoutubeControls = true
                    }
                }
                if (!acc.hasFullscreenVerticalPager && node.isScrollable) {
                    val clsLower = cls?.lowercase().orEmpty()
                    val isPagerContainer = clsLower.contains("viewpager") ||
                        clsLower.contains("recyclerview") ||
                        clsLower.contains("pager")
                    if (isPagerContainer) {
                        node.getBoundsInScreen(tempBounds)
                        if (tempBounds.width() >= screenWidthPx * 0.85f &&
                            tempBounds.height() >= screenHeightPx * 0.72f
                        ) {
                            acc.hasFullscreenVerticalPager = true
                        }
                    }
                }
                if (TrackedAppCatalog.supportsStrictCueFallback(pkg) &&
                    (!acc.matchedPrimaryCue || !acc.matchedSecondaryCue)
                ) {
                    val desc = node.contentDescription?.toString()
                    val labelText = node.text?.toString()
                    if (!acc.matchedPrimaryCue &&
                        (TrackedAppCatalog.matchesPrimaryShortCue(pkg, desc) ||
                            TrackedAppCatalog.matchesPrimaryShortCue(pkg, labelText))
                    ) {
                        acc.matchedPrimaryCue = true
                    }
                    if (!acc.matchedSecondaryCue &&
                        (TrackedAppCatalog.matchesSecondaryShortCue(pkg, desc) ||
                            TrackedAppCatalog.matchesSecondaryShortCue(pkg, labelText))
                    ) {
                        acc.matchedSecondaryCue = true
                    }
                }
            }
        }

        if ((isBrowser && acc.matchedShortUrl) || acc.hasExcludedOverlay) return
        if (depth >= maxDepth) return

        val count = node.childCount.coerceAtMost(MAX_SCAN_CHILDREN)
        for (i in 0 until count) {
            if (acc.visitedNodes >= MAX_SCAN_NODES) return
            val child = node.getChild(i) ?: continue
            try {
                scanTree(
                    node = child,
                    pkg = pkg,
                    isBrowser = isBrowser,
                    depth = depth + 1,
                    maxDepth = maxDepth,
                    screenWidthPx = screenWidthPx,
                    screenHeightPx = screenHeightPx,
                    acc = acc
                )
            } finally {
                @Suppress("DEPRECATION")
                child.recycle()
            }
            if ((isBrowser && acc.matchedShortUrl) || acc.hasExcludedOverlay) return
        }
    }

    private fun ensureTickerRunning() {
        if (tickJob?.isActive == true) return
        tickJob = serviceScope.launch {
            var lastFlushTickMs = System.currentTimeMillis()
            while (isActive && isScreenInteractive) {
                val batterySaver = isOsBatterySaverOn()
                delay(if (batterySaver) TICK_INTERVAL_BATTERY_SAVER_MS else TICK_INTERVAL_NORMAL_MS)
                try {
                    val now = System.currentTimeMillis()
                    val activePkg = stateMachine.snapshot().activePackage ?: break

                    // Safeguard against missed window-exit events (e.g. closing YouTube via gesture/Recents)
                    val fgPkg = currentForegroundWindowPackage()
                    if (fgPkg != null && fgPkg != activePkg && fgPkg != packageName) {
                        if (!isTransientSystemOrIme(fgPkg)) {
                            stopActiveTracking()
                            break
                        } else if (fgPkg == "com.android.systemui") {
                            consecutiveSystemUiTicks += 1
                            if (consecutiveSystemUiTicks >= 3) {
                                stopActiveTracking()
                                break
                            }
                        }
                    } else {
                        consecutiveSystemUiTicks = 0
                    }

                    val flushIntervalMs = if (batterySaver) {
                        FLUSH_INTERVAL_BATTERY_SAVER_MS
                    } else {
                        FLUSH_INTERVAL_NORMAL_MS
                    }
                    if (now - lastFlushTickMs >= flushIntervalMs) {
                        lastFlushTickMs = now
                        stateMachine.flushIntermediate(now)?.let { delta ->
                            flushDeltaAsync(delta, triggerWidget = false)
                        }
                    }
                    publishLiveState(now)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun currentForegroundWindowPackage(): String? {
        // Check active full-screen application windows first (immune to PiP windows & Recents glitches)
        val dm = resources.displayMetrics
        val minW = dm.widthPixels * 0.60f
        val minH = dm.heightPixels * 0.45f
        val appWindows = try {
            windows
        } catch (_: Throwable) {
            null
        }
        if (appWindows != null) {
            var candidatePkg: String? = null
            for (win in appWindows) {
                if (win.type != android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION) continue
                win.getBoundsInScreen(tempBounds)
                if (tempBounds.width() < minW || tempBounds.height() < minH) continue
                val winRoot = try {
                    win.root
                } catch (_: Throwable) {
                    null
                } ?: continue
                val pkgName = try {
                    winRoot.packageName?.toString()
                } finally {
                    try {
                        @Suppress("DEPRECATION")
                        winRoot.recycle()
                    } catch (_: Throwable) {
                    }
                }
                if (!pkgName.isNullOrBlank() && pkgName != packageName) {
                    if (win.isActive || win.isFocused) return pkgName
                    if (candidatePkg == null) candidatePkg = pkgName
                }
            }
            if (candidatePkg != null) return candidatePkg
        }

        val root = try {
            rootInActiveWindow
        } catch (_: Throwable) {
            null
        } ?: return null
        return try {
            root.packageName?.toString()
        } finally {
            try {
                @Suppress("DEPRECATION")
                root.recycle()
            } catch (_: Throwable) {
            }
        }
    }

    private fun isTransientSystemOrIme(pkg: String): Boolean {
        if (pkg == "com.android.systemui") return true
        val lower = pkg.lowercase()
        return lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("gboard") ||
            lower.contains("swiftkey")
    }

    private fun computeAndApplySessionBudget(nowMs: Long) {
        val currentGoals = (application as ReelCounterApplication).container.goalsPreferences.goalsFlow.value
        val todayDay = LocalDate.now().toEpochDay()
        val lastExit = watcherPrefs.getLastExitSnapshot()
        val todaySummary = repository.getDaySummarySync(todayDay)
        cachedTodayDay = todayDay
        cachedTodayBaseSummary = todaySummary

        val snap = stateMachine.snapshot()
        val liveReels = todaySummary.totalReels + snap.unflushedReels
        val liveSec = todaySummary.totalScreenTimeSeconds
        val reelRatio = if (currentGoals.dailyReelLimit > 0) {
            liveReels.toFloat() / currentGoals.dailyReelLimit.toFloat()
        } else {
            0f
        }
        val timeRatio = if (currentGoals.dailyScreenTimeMinutes > 0) {
            liveSec.toFloat() / (currentGoals.dailyScreenTimeMinutes * 60f)
        } else {
            0f
        }
        val usageRatio = maxOf(lastExit.usageRatio, reelRatio, timeRatio)
        val result = AdaptiveExpressionBudget.compute(
            baseReelLimit = currentGoals.dailyReelLimit,
            baseTimeLimitMinutes = currentGoals.dailyScreenTimeMinutes,
            usageRatioAtExit = usageRatio,
            lastExitMs = lastExit.exitMs,
            nowMs = nowMs,
            endOfExitDayMs = lastExit.endOfDayMs,
            isSameDayAsExit = lastExit.epochDay == todayDay
        )
        currentExpressionScale = result.scale
        currentEffectiveReels = result.effectiveReelLimit
        currentEffectiveTimeSec = result.effectiveTimeLimitSeconds
    }

    private fun recordExitSnapshot(nowMs: Long) {
        if (!::watcherPrefs.isInitialized) return
        val currentGoals = (application as ReelCounterApplication).container.goalsPreferences.goalsFlow.value
        val today = LocalDate.now()
        val todayDay = today.toEpochDay()
        val endOfDayMs = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val snap = stateMachine.snapshot()
        if (TrackedAppCatalog.resolveEmotionMeterMode(snap.activePackage, snap.isInReelSurface) !=
            EmotionMeterMode.SOCIAL_REACTIVE
        ) {
            // Do not penalize social-scroll adaptive limits for YouTube long-form study/watch sessions
            return
        }
        val unflushedSec = if (snap.lastFlushMs > 0L) ((nowMs - snap.lastFlushMs).coerceAtLeast(0L)) / 1000L else 0L
        val totalReels = cachedTodayBaseSummary.totalReels + snap.unflushedReels
        val totalSec = cachedTodayBaseSummary.totalScreenTimeSeconds + unflushedSec
        val reelRatio = if (currentGoals.dailyReelLimit > 0) {
            totalReels.toFloat() / currentGoals.dailyReelLimit.toFloat()
        } else {
            0f
        }
        val timeRatio = if (currentGoals.dailyScreenTimeMinutes > 0) {
            totalSec.toFloat() / (currentGoals.dailyScreenTimeMinutes * 60f)
        } else {
            0f
        }
        watcherPrefs.saveLastExitSnapshot(
            WatcherPreferences.LastExitSnapshot(
                epochDay = todayDay,
                exitMs = nowMs,
                endOfDayMs = endOfDayMs,
                usageRatio = maxOf(reelRatio, timeRatio)
            )
        )
    }

    private fun isOsBatterySaverOn(): Boolean {
        return (application as ReelCounterApplication).container.osBatterySaverFlow.value
    }

    private fun stopActiveTracking() {
        val nowMs = System.currentTimeMillis()
        if (stateMachine.snapshot().activePackage != null) {
            recordExitSnapshot(nowMs)
        }
        val delta = stateMachine.endCurrentSession(nowMs)
        if (delta != null) {
            flushDeltaAsync(delta, triggerWidget = true)
        }
        stopTickerAndHideOverlay()
    }

    private fun stopTickerAndHideOverlay() {
        tickJob?.cancel()
        tickJob = null
        delayedSurfaceJob?.cancel()
        delayedSurfaceJob = null
        wasYoutubeFullscreen = false
        wasYoutubeControlsVisible = false
        repository.updateDynamicIslandState(DynamicIslandState(isVisible = false))
        islandController.hide()
        alertManager.clearLiveSessionNotification()
    }

    private fun publishLiveState(nowMs: Long) {
        val snap = stateMachine.snapshot()
        val pkg = snap.activePackage ?: return
        val appMeta = repository.getTrackedAppMeta(pkg)
        val currentGoals = (application as ReelCounterApplication).container.goalsPreferences.goalsFlow.value
        val todayDay = LocalDate.now().toEpochDay()
        if (cachedTodayDay != todayDay) {
            refreshTodayCacheIfNeeded()
        }

        val sessionSec = ((nowMs - snap.sessionStartMs).coerceAtLeast(0L)) / 1000L
        val unflushedSec = ((nowMs - snap.lastFlushMs).coerceAtLeast(0L)) / 1000L
        val canonicalPkg = TrackedAppCatalog.canonicalPackage(pkg)
        val appStats = cachedTodayBaseSummary.appBreakdown.firstOrNull {
            TrackedAppCatalog.canonicalPackage(it.packageName) == canonicalPkg
        }
        val meterMode = TrackedAppCatalog.resolveEmotionMeterMode(pkg, snap.isInReelSurface)
        val isYoutubeLandscape = pkg.lowercase().contains("youtube") &&
            !snap.isInReelSurface &&
            resources.displayMetrics.widthPixels > resources.displayMetrics.heightPixels
        val isFsLongVideo = (wasYoutubeFullscreen || isYoutubeLandscape) && !snap.isInReelSurface
        val hideForFullscreenIdle = isFsLongVideo &&
            !wasYoutubeControlsVisible &&
            (nowMs - lastScreenInteractionMs >= YOUTUBE_FULLSCREEN_UI_TIMEOUT_MS)

        val liveState = DynamicIslandState(
            isVisible = true,
            activePackageName = pkg,
            activeAppName = appMeta?.displayName ?: pkg.substringAfterLast('.'),
            activeShortCode = appMeta?.shortCode ?: pkg.takeLast(2).uppercase(),
            accentHex = appMeta?.accentHex ?: 0xFF10B981,
            sessionSeconds = sessionSec,
            sessionReels = snap.sessionReels,
            appTodaySeconds = (appStats?.screenTimeSeconds ?: 0L) + unflushedSec,
            appTodayReels = (appStats?.reelCount ?: 0) + snap.unflushedReels,
            todayTotalSeconds = cachedTodayBaseSummary.totalScreenTimeSeconds + unflushedSec,
            todayTotalReels = cachedTodayBaseSummary.totalReels + snap.unflushedReels,
            dailyReelLimit = currentGoals.dailyReelLimit,
            dailyTimeLimitSeconds = currentGoals.dailyScreenTimeMinutes * 60L,
            isInReelSurface = snap.isInReelSurface,
            emotionMeterMode = meterMode,
            suppressForFullscreenIdle = hideForFullscreenIdle,
            expressionScale = currentExpressionScale,
            effectiveExpressionReels = currentEffectiveReels,
            effectiveExpressionTimeSeconds = currentEffectiveTimeSec
        )

        repository.updateDynamicIslandState(liveState)

        val overlayAllowed = currentGoals.dynamicIslandEnabled &&
            android.provider.Settings.canDrawOverlays(this)
        val showLiveNotif = currentGoals.notificationsEnabled && (
            (currentGoals.liveStatusNotificationEnabled && !isOsBatterySaverOn()) ||
                (currentGoals.dynamicIslandEnabled && !overlayAllowed)
            )
        if (currentGoals.dynamicIslandEnabled && overlayAllowed) {
            islandController.update(liveState)
            alertManager.updateLiveSessionNotification(liveState, showLiveNotif = showLiveNotif)
        } else {
            islandController.hide()
            alertManager.updateLiveSessionNotification(liveState, showLiveNotif = showLiveNotif)
        }

        alertManager.evaluateThresholds(
            state = liveState,
            goals = currentGoals,
            sessionStartMs = snap.sessionStartMs,
            todayEpochDay = todayDay
        )
    }

    private fun refreshTodayCacheIfNeeded() {
        val todayDay = LocalDate.now().toEpochDay()
        val isDayRollover = cachedTodayDay != todayDay
        cachedTodayDay = todayDay
        if (isDayRollover) {
            lastWidgetUpdateMs = 0L
        }
        serviceScope.launch(Dispatchers.IO) {
            if (isDayRollover) {
                try {
                    UsageStatsSyncHelper.syncTodayAndYesterday(applicationContext, repository)
                } catch (_: Throwable) {
                }
            }
            cachedTodayBaseSummary = repository.getDaySummarySync(todayDay)
        }
    }

    private fun flushDeltaAsync(
        delta: ReelTransitionStateMachine.FlushDelta,
        triggerWidget: Boolean
    ) {
        val todayDay = LocalDate.now().toEpochDay()
        if (cachedTodayDay == todayDay) {
            cachedTodayBaseSummary = cachedTodayBaseSummary.copy(
                totalScreenTimeSeconds = cachedTodayBaseSummary.totalScreenTimeSeconds + delta.elapsedSeconds,
                totalReels = cachedTodayBaseSummary.totalReels + delta.reelDelta,
                totalOpens = cachedTodayBaseSummary.totalOpens + delta.openDelta
            )
        }
        serviceScope.launch {
            repository.recordDelta(
                epochDay = todayDay,
                packageName = delta.packageName,
                addedSeconds = delta.elapsedSeconds,
                addedReels = delta.reelDelta,
                addedOpens = delta.openDelta
            )
            cachedTodayBaseSummary = repository.getDaySummarySync(todayDay)
            if (triggerWidget) {
                val yesterdaySummary = repository.getDaySummarySync(todayDay - 1L)
                val goals = (application as ReelCounterApplication).container.goalsPreferences.goalsFlow.value
                alertManager.maybeSendDailyGrowthReminder(cachedTodayBaseSummary, yesterdaySummary, goals)
                val now = System.currentTimeMillis()
                if (now - lastWidgetUpdateMs >= WIDGET_UPDATE_COOLDOWN_MS) {
                    lastWidgetUpdateMs = now
                    ReelCounterWidgetProvider.requestUpdate(applicationContext)
                }
            }
        }
    }

    override fun onInterrupt() {
        stopActiveTracking()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isServiceConnected = false
        stopActiveTracking()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        isServiceConnected = false
        if (screenReceiverRegistered) {
            try {
                unregisterReceiver(screenReceiver)
            } catch (_: Throwable) {
            }
            screenReceiverRegistered = false
        }
        stopActiveTracking()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isServiceConnected: Boolean = false
            private set

        private const val TICK_INTERVAL_NORMAL_MS = 1_000L
        private const val TICK_INTERVAL_BATTERY_SAVER_MS = 2_000L
        private const val FLUSH_INTERVAL_NORMAL_MS = 15_000L
        private const val FLUSH_INTERVAL_BATTERY_SAVER_MS = 30_000L
        private const val WIDGET_UPDATE_COOLDOWN_MS = 60_000L
        private const val SURFACE_RECHECK_COOLDOWN_MS = 750L
        private const val SURFACE_RECHECK_BATTERY_SAVER_MS = 2_000L
        private const val YOUTUBE_FULLSCREEN_SCAN_COOLDOWN_MS = 380L
        private const val YOUTUBE_FULLSCREEN_UI_TIMEOUT_MS = 3_800L
        private const val MAX_SCAN_DEPTH = 16
        private const val MAX_SCAN_CHILDREN = 24
        private const val MAX_SCAN_NODES = 180
    }
}
