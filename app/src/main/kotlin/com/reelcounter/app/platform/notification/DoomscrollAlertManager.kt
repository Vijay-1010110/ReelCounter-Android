package com.reelcounter.app.platform.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import com.reelcounter.app.MainActivity
import com.reelcounter.app.domain.analytics.ComparisonCalculator
import com.reelcounter.app.domain.analytics.TrendDirection
import com.reelcounter.app.domain.model.DailyTotalSummary
import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.EmotionMeterMode
import com.reelcounter.app.domain.model.UserGoals
import com.reelcounter.app.platform.tracking.PermissionHelper
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

class DoomscrollAlertManager(private val context: Context) {

    private val notificationManager: NotificationManager by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private val alertPrefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_ALERTS, Context.MODE_PRIVATE)
    }

    private var lastAlertEpochDay: Long = -1L
    private var sentReel100Alert: Boolean = false
    private var sentReel200Alert: Boolean = false
    private var sentReel300Alert: Boolean = false
    private var sentTime100Alert: Boolean = false
    private var sentTime200Alert: Boolean = false
    private var sentTime300Alert: Boolean = false
    private var sentBingeAlertForSessionStart: Long = -1L

    private var lastLiveNotifUpdateMs: Long = 0L
    private var lastLiveNotifTier: Int = -1
    private var lastLiveNotifReels: Int = -1

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            "Limit & Milestone Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Colored gentle reminders at 100%, 200% (double), 300% (triple), and binge thresholds."
        }

        val liveIsland = NotificationChannel(
            CHANNEL_LIVE_PILL,
            "Live Colored Progress",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Quiet colored status notification with progress emojis while using social apps."
            setShowBadge(false)
        }

        val digest = NotificationChannel(
            CHANNEL_DIGEST,
            "Daily Growth & Target Report",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Daily summary comparing today vs yesterday growth, targets, and average session time."
        }

        notificationManager.createNotificationChannels(listOf(alerts, liveIsland, digest))
    }

    fun evaluateThresholds(
        state: DynamicIslandState,
        goals: UserGoals,
        sessionStartMs: Long,
        todayEpochDay: Long
    ) {
        if (state.emotionMeterMode == EmotionMeterMode.STUDY_AND_SURF) {
            // Do not distract users during YouTube long-form study/learning or normal web surfing
            return
        }
        if (!goals.notificationsEnabled || !goals.limitAlertsEnabled || !PermissionHelper.hasNotificationPermission(context)) {
            return
        }

        if (lastAlertEpochDay != todayEpochDay) {
            lastAlertEpochDay = todayEpochDay
            sentReel100Alert = false
            sentReel200Alert = false
            sentReel300Alert = false
            sentTime100Alert = false
            sentTime200Alert = false
            sentTime300Alert = false
        }

        // Single-session continuous binge check
        if (goals.sessionBingeReelThreshold > 0 &&
            state.sessionReels >= goals.sessionBingeReelThreshold &&
            sentBingeAlertForSessionStart != sessionStartMs
        ) {
            sentBingeAlertForSessionStart = sessionStartMs
            postAlertNotification(
                id = NOTIF_ID_BINGE,
                title = "⏳ ${state.sessionReels} reels in one sitting",
                body = "You've spent ${ComparisonCalculator.formatClock(state.sessionSeconds)} in ${state.activeAppName}. Take a quick breath.",
                accentColor = COLOR_AMBER
            )
        }

        // Reel limit milestones: pick highest newly crossed tier (300% -> 200% -> 100%) to prevent burst spam
        if (goals.dailyReelLimit > 0) {
            val ratio = state.todayTotalReels.toFloat() / goals.dailyReelLimit.toFloat()
            when {
                ratio >= 3.0f && !sentReel300Alert -> {
                    sentReel300Alert = true
                    sentReel200Alert = true
                    sentReel100Alert = true
                    postAlertNotification(
                        id = NOTIF_ID_REEL_LIMIT,
                        title = "🛑 3× Reel Limit Exceeded (300%)",
                        body = "You've watched ${state.todayTotalReels} reels vs your ${goals.dailyReelLimit} target. Time for a real reset.",
                        accentColor = COLOR_CORAL
                    )
                }
                ratio >= 2.0f && !sentReel200Alert -> {
                    sentReel200Alert = true
                    sentReel100Alert = true
                    postAlertNotification(
                        id = NOTIF_ID_REEL_LIMIT,
                        title = "👀 Double Reel Limit Reached (200%)",
                        body = "You have watched more than double your daily reel cap (${state.todayTotalReels}/${goals.dailyReelLimit}). Gentle reminder to pause.",
                        accentColor = COLOR_AMBER
                    )
                }
                ratio >= 1.0f && !sentReel100Alert -> {
                    sentReel100Alert = true
                    postAlertNotification(
                        id = NOTIF_ID_REEL_LIMIT,
                        title = "⚖️ Daily Reel Target Reached (${state.todayTotalReels}/${goals.dailyReelLimit})",
                        body = "Stepping back now keeps today's count right on target.",
                        accentColor = COLOR_AMBER
                    )
                }
            }
        }

        // Time limit milestones: highest newly crossed tier (300% -> 200% -> 100%)
        val limitSec = goals.dailyScreenTimeMinutes * 60L
        if (limitSec > 0L) {
            val ratio = state.todayTotalSeconds.toFloat() / limitSec.toFloat()
            val todayFormatted = ComparisonCalculator.formatDuration(state.todayTotalSeconds)
            when {
                ratio >= 3.0f && !sentTime300Alert -> {
                    sentTime300Alert = true
                    sentTime200Alert = true
                    sentTime100Alert = true
                    postAlertNotification(
                        id = NOTIF_ID_TIME_LIMIT,
                        title = "🛑 3× Screen Time Exceeded (300%)",
                        body = "$todayFormatted spent vs your ${goals.dailyScreenTimeMinutes}m goal. Lock the feed and recharge.",
                        accentColor = COLOR_CORAL
                    )
                }
                ratio >= 2.0f && !sentTime200Alert -> {
                    sentTime200Alert = true
                    sentTime100Alert = true
                    postAlertNotification(
                        id = NOTIF_ID_TIME_LIMIT,
                        title = "👀 Double Screen Time Limit (200%)",
                        body = "$todayFormatted used today (more than double your ${goals.dailyScreenTimeMinutes}m goal). Consider taking a break.",
                        accentColor = COLOR_AMBER
                    )
                }
                ratio >= 1.0f && !sentTime100Alert -> {
                    sentTime100Alert = true
                    postAlertNotification(
                        id = NOTIF_ID_TIME_LIMIT,
                        title = "⏳ Daily Time Limit Reached (${goals.dailyScreenTimeMinutes}m)",
                        body = "You've reached your ${goals.dailyScreenTimeMinutes}m social media timeline for today.",
                        accentColor = COLOR_AMBER
                    )
                }
            }
        }
    }

    /**
     * Updates the quiet colored live progress notification cleanly, throttled by tier/reel transitions
     * or 30s cadence so it informs progress without constantly interrupting the user.
     */
    fun updateLiveSessionNotification(state: DynamicIslandState, showLiveNotif: Boolean) {
        if (!showLiveNotif || !state.isVisible || !PermissionHelper.hasNotificationPermission(context)) {
            clearLiveSessionNotification()
            return
        }

        val maxRatio = maxOf(state.reelProgress, state.timeProgress)
        val tier = when {
            maxRatio >= 3.0f -> 3
            maxRatio >= 2.0f -> 2
            maxRatio >= 1.0f -> 1
            else -> 0
        }
        val nowMs = System.currentTimeMillis()
        val milestoneChanged = tier != lastLiveNotifTier || state.sessionReels != lastLiveNotifReels
        if (!milestoneChanged && (nowMs - lastLiveNotifUpdateMs) < LIVE_UPDATE_THROTTLE_MS) {
            return
        }
        lastLiveNotifUpdateMs = nowMs
        lastLiveNotifTier = tier
        lastLiveNotifReels = state.sessionReels

        val (statusEmoji, statusTag, accentColor) = when (tier) {
            3 -> Triple("😤", "3× Over Limit", COLOR_CORAL)
            2 -> Triple("👀", "2× Double Limit", COLOR_AMBER)
            1 -> Triple("⚖️", "Over Limit", COLOR_AMBER)
            else -> if (maxRatio >= 0.72f) {
                Triple("⏳", "Near Goal", COLOR_AMBER)
            } else {
                Triple("🌿", "On Track", COLOR_TEAL)
            }
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = ComparisonCalculator.formatClock(state.sessionSeconds)
        val todayDur = ComparisonCalculator.formatDuration(state.todayTotalSeconds)
        val title = if (state.isInReelSurface) {
            "$statusEmoji $statusTag  •  ${state.activeAppName} $timeText  •  ${state.todayTotalReels} reels"
        } else {
            "$statusEmoji $statusTag  •  ${state.activeAppName} $timeText"
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_LIVE_PILL)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setColor(accentColor)
            .setContentTitle(title)
            .setContentText(
                "Today: $todayDur  •  ${state.todayTotalReels}/${state.dailyReelLimit} reels"
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .build()

        notificationManager.notify(NOTIF_ID_LIVE_PILL, notif)
    }

    fun clearLiveSessionNotification() {
        lastLiveNotifTier = -1
        lastLiveNotifReels = -1
        lastLiveNotifUpdateMs = 0L
        notificationManager.cancel(NOTIF_ID_LIVE_PILL)
    }

    fun sendDailyComparisonDigest(
        today: DailyTotalSummary,
        yesterday: DailyTotalSummary,
        goals: UserGoals = UserGoals()
    ) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val comparison = ComparisonCalculator.compare(today, yesterday)
        val underGoal = today.totalReels <= goals.dailyReelLimit &&
            today.totalScreenTimeSeconds <= goals.dailyScreenTimeMinutes * 60L

        val (emoji, accentColor) = when {
            comparison.trendDirection == TrendDirection.IMPROVED -> "✨" to COLOR_TEAL
            underGoal -> "🌿" to COLOR_TEAL
            else -> "📊" to COLOR_AMBER
        }
        val pctBadge = comparison.reelDeltaPercent?.let {
            if (it <= 0) " (${abs(it)}% less reels)" else " (+$it% reels vs yesterday)"
        } ?: ""

        val goalNote = if (underGoal) {
            "🎯 Target kept (${today.totalReels}/${goals.dailyReelLimit} reels)."
        } else {
            "⚖️ Above target (${today.totalReels}/${goals.dailyReelLimit} reels · ${ComparisonCalculator.formatDuration(today.totalScreenTimeSeconds)})."
        }

        val body = buildString {
            append(comparison.headlineDescription)
            comparison.secondaryDescriptions.firstOrNull()?.let {
                append(" ")
                append(it)
            }
            append(" ")
            append(goalNote)
        }
        postAlertNotification(
            id = NOTIF_ID_DIGEST,
            title = "$emoji Daily Growth Report$pctBadge",
            body = body,
            channelId = CHANNEL_DIGEST,
            accentColor = accentColor
        )
    }

    fun sendLimitReminderPreview(goals: UserGoals, today: DailyTotalSummary) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val sampleReels = maxOf(today.totalReels, goals.dailyReelLimit * 2 + 4)
        val pct = if (goals.dailyReelLimit > 0) {
            ((sampleReels * 100f) / goals.dailyReelLimit).roundToInt()
        } else 200
        postAlertNotification(
            id = NOTIF_ID_REEL_LIMIT,
            title = "👀 Double Reel Limit Reached ($pct%)",
            body = "You've watched more than double your daily reel cap ($sampleReels/${goals.dailyReelLimit} reels). Take a mindful pause.",
            accentColor = COLOR_AMBER
        )
    }

    private fun postAlertNotification(
        id: Int,
        title: String,
        body: String,
        channelId: String = CHANNEL_ALERTS,
        accentColor: Int = COLOR_TEAL
    ) {
        val openAppIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setColor(accentColor)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        notificationManager.notify(id, notif)
    }

    fun maybeSendDailyGrowthReminder(
        today: DailyTotalSummary,
        yesterday: DailyTotalSummary,
        goals: UserGoals,
        currentHour24: Int = java.time.LocalTime.now().hour
    ) {
        if (!goals.notificationsEnabled || !goals.dailyDigestEnabled) return
        if (currentHour24 < 20 || today.totalScreenTimeSeconds <= 0L) return
        val lastDay = alertPrefs.getLong(KEY_LAST_DIGEST_EPOCH_DAY, -1L)
        if (lastDay == today.epochDay) return
        alertPrefs.edit().putLong(KEY_LAST_DIGEST_EPOCH_DAY, today.epochDay).apply()
        sendDailyComparisonDigest(today, yesterday, goals)
    }

    companion object {
        private const val PREFS_ALERTS = "reel_counter_alerts"
        private const val KEY_LAST_DIGEST_EPOCH_DAY = "last_digest_epoch_day"
        const val CHANNEL_ALERTS = "reel_alerts"
        const val CHANNEL_LIVE_PILL = "reel_live_island_fallback"
        const val CHANNEL_DIGEST = "daily_digest"
        private const val NOTIF_ID_LIVE_PILL = 4001
        private const val NOTIF_ID_BINGE = 4002
        private const val NOTIF_ID_REEL_LIMIT = 4003
        private const val NOTIF_ID_TIME_LIMIT = 4004
        private const val NOTIF_ID_DIGEST = 4005

        private const val LIVE_UPDATE_THROTTLE_MS = 30_000L
        private val COLOR_TEAL = Color.parseColor("#0D9488")
        private val COLOR_AMBER = Color.parseColor("#D97706")
        private val COLOR_CORAL = Color.parseColor("#E11D48")
    }
}
