package com.reelcounter.app.domain.port

import com.reelcounter.app.domain.model.DailyTotalSummary
import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.TrackedApp
import com.reelcounter.app.domain.model.UserGoals
import kotlinx.coroutines.flow.Flow

/**
 * Platform-agnostic repository contract for cross-platform (Android + future iOS) parity.
 */
interface StatsRepository {
    fun observeDaySummary(epochDay: Long): Flow<DailyTotalSummary>
    fun observeRangeSummaries(startEpochDay: Long, endEpochDay: Long): Flow<Map<Long, DailyTotalSummary>>
    fun observeGoals(): Flow<UserGoals>
    fun observeTrackedApps(): Flow<List<TrackedApp>>
    fun observeDynamicIslandState(): Flow<DynamicIslandState>

    suspend fun recordDelta(
        epochDay: Long,
        packageName: String,
        addedSeconds: Long,
        addedReels: Int,
        addedOpens: Int
    )

    suspend fun updateGoals(goals: UserGoals)
    suspend fun setAppEnabled(packageName: String, enabled: Boolean)
    suspend fun addCustomApp(app: TrackedApp)
    suspend fun seedSampleHistoryIfEmpty(todayEpochDay: Long)
    suspend fun clearAllData()
}
