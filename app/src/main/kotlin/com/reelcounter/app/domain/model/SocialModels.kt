package com.reelcounter.app.domain.model

import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class TrackedApp(
    val packageName: String,
    val displayName: String,
    val shortCode: String,
    val accentHex: Long,
    val supportsReels: Boolean = true,
    val isEnabled: Boolean = true,
    val isCustom: Boolean = false
)

data class DailyAppStats(
    val epochDay: Long,
    val packageName: String,
    val displayName: String,
    val shortCode: String,
    val accentHex: Long,
    val screenTimeSeconds: Long,
    val reelCount: Int,
    val openCount: Int
)

data class DailyTotalSummary(
    val epochDay: Long,
    val totalScreenTimeSeconds: Long,
    val totalReels: Int,
    val totalOpens: Int,
    val appBreakdown: List<DailyAppStats>
) {
    val avgSessionSeconds: Long
        get() = if (totalOpens > 0) totalScreenTimeSeconds / totalOpens else 0L

    val avgSecondsPerReel: Long
        get() = if (totalReels > 0) totalScreenTimeSeconds / totalReels else 0L

    companion object {
        fun empty(epochDay: Long) = DailyTotalSummary(
            epochDay = epochDay,
            totalScreenTimeSeconds = 0L,
            totalReels = 0,
            totalOpens = 0,
            appBreakdown = emptyList()
        )
    }
}

data class UserGoals(
    val dailyReelLimit: Int = 50,
    val dailyScreenTimeMinutes: Int = 60,
    val sessionBingeReelThreshold: Int = 20,
    val dynamicIslandEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val limitAlertsEnabled: Boolean = true,
    val dailyDigestEnabled: Boolean = true,
    val liveStatusNotificationEnabled: Boolean = false
)

data class DynamicIslandState(
    val isVisible: Boolean = false,
    val activePackageName: String = "",
    val activeAppName: String = "",
    val activeShortCode: String = "",
    val accentHex: Long = 0xFF10B981,
    val sessionSeconds: Long = 0L,
    val sessionReels: Int = 0,
    val appTodaySeconds: Long = 0L,
    val appTodayReels: Int = 0,
    val todayTotalSeconds: Long = 0L,
    val todayTotalReels: Int = 0,
    val dailyReelLimit: Int = 50,
    val dailyTimeLimitSeconds: Long = 3600L,
    val isInReelSurface: Boolean = false,
    val emotionMeterMode: EmotionMeterMode = EmotionMeterMode.SOCIAL_REACTIVE,
    val suppressForFullscreenIdle: Boolean = false,
    val expressionScale: Float = 1.0f,
    val effectiveExpressionReels: Int = 0,
    val effectiveExpressionTimeSeconds: Long = 0L
) {
    val reelProgress: Float
        get() = if (dailyReelLimit > 0) (todayTotalReels.toFloat() / dailyReelLimit) else 0f

    val timeProgress: Float
        get() = if (dailyTimeLimitSeconds > 0L) (todayTotalSeconds.toFloat() / dailyTimeLimitSeconds) else 0f

    val activeExpressionReelLimit: Int
        get() = when {
            effectiveExpressionReels > 0 -> effectiveExpressionReels
            expressionScale < 0.999f -> kotlin.math.max(1, (dailyReelLimit.coerceAtLeast(1) * expressionScale).roundToInt())
            else -> dailyReelLimit.coerceAtLeast(1)
        }

    val activeExpressionTimeLimitSeconds: Long
        get() = when {
            effectiveExpressionTimeSeconds > 0L -> effectiveExpressionTimeSeconds
            expressionScale < 0.999f -> kotlin.math.max(30L, (dailyTimeLimitSeconds.coerceAtLeast(60L) * expressionScale).roundToLong())
            else -> dailyTimeLimitSeconds.coerceAtLeast(60L)
        }

    val isOverLimit: Boolean
        get() = (dailyReelLimit > 0 && todayTotalReels >= dailyReelLimit) ||
            (dailyTimeLimitSeconds > 0L && todayTotalSeconds >= dailyTimeLimitSeconds)
}

enum class EmotionMeterMode {
    SOCIAL_REACTIVE,
    STUDY_AND_SURF
}

data class PermissionStatus(
    val usageStatsGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val accessibilityRunning: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val overlayGranted: Boolean = false,
    val notificationsGranted: Boolean = false
) {
    val coreSetupComplete: Boolean
        get() = usageStatsGranted && accessibilityEnabled

    val accessibilityStoppedBySystem: Boolean
        get() = accessibilityEnabled && !accessibilityRunning

    val completedCount: Int
        get() = listOf(usageStatsGranted, accessibilityEnabled, overlayGranted, notificationsGranted).count { it }
}
