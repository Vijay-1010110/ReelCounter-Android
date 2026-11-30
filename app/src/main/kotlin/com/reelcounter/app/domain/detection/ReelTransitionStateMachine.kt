package com.reelcounter.app.domain.detection

/**
 * Pure Kotlin state machine for low-overhead foreground session & reel swipe detection.
 *
 * Designed for zero polling: driven strictly by OS window/scroll callbacks and screen on/off events.
 */
class ReelTransitionStateMachine(
    private val reelCooldownMs: Long = 1800L,
    private val reopenGraceMs: Long = 4000L
) {
    data class StateSnapshot(
        val activePackage: String? = null,
        val sessionStartMs: Long = 0L,
        val lastFlushMs: Long = 0L,
        val sessionReels: Int = 0,
        val unflushedReels: Int = 0,
        val isInReelSurface: Boolean = false
    )

    data class FlushDelta(
        val packageName: String,
        val elapsedSeconds: Long,
        val reelDelta: Int,
        val openDelta: Int
    )

    private var activePackage: String? = null
    private var sessionStartMs: Long = 0L
    private var lastFlushMs: Long = 0L
    private var lastExitPackage: String? = null
    private var lastExitMs: Long = 0L
    private var lastReelCountMs: Long = 0L
    private var lastCountedFromIndex: Int = -1
    private var lastCountedToIndex: Int = -1
    private var isInReelSurface: Boolean = false
    private var pendingReels: Int = 0
    private var pendingOpens: Int = 0
    private var sessionReels: Int = 0

    fun snapshot(): StateSnapshot = StateSnapshot(
        activePackage = activePackage,
        sessionStartMs = sessionStartMs,
        lastFlushMs = lastFlushMs,
        sessionReels = sessionReels,
        unflushedReels = pendingReels,
        isInReelSurface = isInReelSurface
    )

    /**
     * Called when foreground app changes.
     * Returns a [FlushDelta] for any previous active tracked app that just lost foreground.
     */
    fun onForegroundPackageChanged(
        newPackage: String?,
        isTrackedSocialApp: Boolean,
        nowMs: Long
    ): FlushDelta? {
        if (newPackage == activePackage) return null

        val previousFlush = endCurrentSession(nowMs)

        if (newPackage != null && isTrackedSocialApp) {
            val isQuickReturnToSameApp =
                newPackage == lastExitPackage && (nowMs - lastExitMs) <= reopenGraceMs
            activePackage = newPackage
            sessionStartMs = nowMs
            lastFlushMs = nowMs
            lastCountedFromIndex = -1
            lastCountedToIndex = -1
            isInReelSurface = TrackedAppCatalog.isAlwaysShortVideoApp(newPackage)
            if (!isQuickReturnToSameApp) {
                pendingOpens += 1
                sessionReels = 0
            }
        }
        return previousFlush
    }

    fun onReelSurfaceDetected(inReelSurface: Boolean) {
        if (activePackage != null) {
            isInReelSurface = inReelSurface
            if (!inReelSurface) {
                lastCountedFromIndex = -1
                lastCountedToIndex = -1
            }
        }
    }

    /**
     * Records a vertical scroll / page snap while inside a tracked app.
     * Returns true ONLY if currently inside an active short-video surface, passing index/cooldown checks.
     */
    fun onVerticalScrollCandidate(
        nowMs: Long,
        surfaceConfirmed: Boolean,
        fromIndex: Int = -1,
        toIndex: Int = -1,
        scrollDeltaY: Int = 0
    ): Boolean {
        if (activePackage == null) return false
        isInReelSurface = surfaceConfirmed
        if (!isInReelSurface) {
            lastCountedFromIndex = -1
            lastCountedToIndex = -1
            return false
        }

        // Only filter tiny intra-item micro-jitter when both pager indices stayed identical and delta is small.
        val sameIndexPair = fromIndex >= 0 &&
            lastCountedFromIndex == fromIndex &&
            (toIndex < 0 || lastCountedToIndex == toIndex)
        if (sameIndexPair && kotlin.math.abs(scrollDeltaY) < 90) {
            return false
        }
        if (nowMs - lastReelCountMs < reelCooldownMs) {
            return false
        }
        lastReelCountMs = nowMs
        if (fromIndex >= 0) {
            lastCountedFromIndex = fromIndex
        }
        if (toIndex >= 0) {
            lastCountedToIndex = toIndex
        }
        pendingReels += 1
        sessionReels += 1
        return true
    }

    /**
     * Flushes accumulated time, reels, and opens without closing the active session.
     */
    fun flushIntermediate(nowMs: Long): FlushDelta? {
        val pkg = activePackage ?: return null
        val elapsedSec = ((nowMs - lastFlushMs).coerceAtLeast(0L)) / 1000L
        if (elapsedSec == 0L && pendingReels == 0 && pendingOpens == 0) return null

        // Advance lastFlushMs only by whole seconds counted to preserve sub-second accuracy
        lastFlushMs += elapsedSec * 1000L
        val delta = FlushDelta(
            packageName = pkg,
            elapsedSeconds = elapsedSec,
            reelDelta = pendingReels,
            openDelta = pendingOpens
        )
        pendingReels = 0
        pendingOpens = 0
        return delta
    }

    /**
     * Ends the current session (e.g., screen turned off or user switched to a non-social app).
     */
    fun endCurrentSession(nowMs: Long): FlushDelta? {
        val pkg = activePackage ?: return null
        val elapsedSec = ((nowMs - lastFlushMs).coerceAtLeast(0L)) / 1000L
        val delta = if (elapsedSec > 0L || pendingReels > 0 || pendingOpens > 0) {
            FlushDelta(
                packageName = pkg,
                elapsedSeconds = elapsedSec,
                reelDelta = pendingReels,
                openDelta = pendingOpens
            )
        } else {
            null
        }
        lastExitPackage = pkg
        lastExitMs = nowMs
        activePackage = null
        sessionStartMs = 0L
        lastFlushMs = 0L
        pendingReels = 0
        pendingOpens = 0
        sessionReels = 0
        isInReelSurface = false
        return delta
    }
}
