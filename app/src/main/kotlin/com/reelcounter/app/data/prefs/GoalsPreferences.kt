package com.reelcounter.app.data.prefs

import android.content.Context
import com.reelcounter.app.domain.model.UserGoals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GoalsPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _goalsFlow = MutableStateFlow(load())
    val goalsFlow: StateFlow<UserGoals> = _goalsFlow.asStateFlow()

    private fun load(): UserGoals = UserGoals(
        dailyReelLimit = prefs.getInt(KEY_DAILY_REEL_LIMIT, 50),
        dailyScreenTimeMinutes = prefs.getInt(KEY_DAILY_TIME_MINUTES, 60),
        sessionBingeReelThreshold = prefs.getInt(KEY_BINGE_REEL_THRESHOLD, 20),
        dynamicIslandEnabled = prefs.getBoolean(KEY_DYNAMIC_ISLAND_ENABLED, true),
        notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true),
        limitAlertsEnabled = prefs.getBoolean(KEY_LIMIT_ALERTS_ENABLED, true),
        dailyDigestEnabled = prefs.getBoolean(KEY_DAILY_DIGEST_ENABLED, true),
        liveStatusNotificationEnabled = prefs.getBoolean(KEY_LIVE_STATUS_NOTIF_ENABLED, false)
    )

    fun update(goals: UserGoals) {
        prefs.edit()
            .putInt(KEY_DAILY_REEL_LIMIT, goals.dailyReelLimit.coerceIn(5, 500))
            .putInt(KEY_DAILY_TIME_MINUTES, goals.dailyScreenTimeMinutes.coerceIn(10, 480))
            .putInt(KEY_BINGE_REEL_THRESHOLD, goals.sessionBingeReelThreshold.coerceIn(5, 100))
            .putBoolean(KEY_DYNAMIC_ISLAND_ENABLED, goals.dynamicIslandEnabled)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, goals.notificationsEnabled)
            .putBoolean(KEY_LIMIT_ALERTS_ENABLED, goals.limitAlertsEnabled)
            .putBoolean(KEY_DAILY_DIGEST_ENABLED, goals.dailyDigestEnabled)
            .putBoolean(KEY_LIVE_STATUS_NOTIF_ENABLED, goals.liveStatusNotificationEnabled)
            .apply()
        _goalsFlow.value = goals
    }

    companion object {
        private const val PREFS_NAME = "reel_counter_goals"
        private const val KEY_DAILY_REEL_LIMIT = "daily_reel_limit"
        private const val KEY_DAILY_TIME_MINUTES = "daily_time_minutes"
        private const val KEY_BINGE_REEL_THRESHOLD = "binge_reel_threshold"
        private const val KEY_DYNAMIC_ISLAND_ENABLED = "dynamic_island_enabled"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_LIMIT_ALERTS_ENABLED = "limit_alerts_enabled"
        private const val KEY_DAILY_DIGEST_ENABLED = "daily_digest_enabled"
        private const val KEY_LIVE_STATUS_NOTIF_ENABLED = "live_status_notif_enabled"
    }
}
