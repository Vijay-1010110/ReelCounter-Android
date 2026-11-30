package com.reelcounter.app.data.repository

import com.reelcounter.app.data.db.ReelCounterDbHelper
import com.reelcounter.app.data.prefs.GoalsPreferences
import com.reelcounter.app.domain.detection.TrackedAppCatalog
import com.reelcounter.app.domain.model.DailyTotalSummary
import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.TrackedApp
import com.reelcounter.app.domain.model.UserGoals
import com.reelcounter.app.domain.port.StatsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

class StatsRepositoryImpl(
    private val db: ReelCounterDbHelper,
    private val goalsPrefs: GoalsPreferences
) : StatsRepository {

    private val invalidationSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    private val _dynamicIslandState = MutableStateFlow(DynamicIslandState())
    val dynamicIslandStateFlow: StateFlow<DynamicIslandState> = _dynamicIslandState.asStateFlow()

    @Volatile
    private var cachedEnabledPackages: Set<String> = emptySet()

    @Volatile
    private var cachedAppsByPackage: Map<String, TrackedApp> = emptyMap()

    init {
        refreshAppCacheSync()
    }

    fun refreshAppCacheSync() {
        val apps = db.getTrackedApps()
        cachedAppsByPackage = apps.associateBy { it.packageName }
        cachedEnabledPackages = apps.filter { it.isEnabled }.map { it.packageName }.toSet()
    }

    fun isEnabledSocialPackage(packageName: String?): Boolean {
        if (packageName == null) return false
        val canonical = TrackedAppCatalog.canonicalPackage(packageName)
        return packageName in cachedEnabledPackages || canonical in cachedEnabledPackages
    }

    fun getTrackedAppMeta(packageName: String): TrackedApp? {
        val canonical = TrackedAppCatalog.canonicalPackage(packageName)
        return cachedAppsByPackage[canonical]
            ?: cachedAppsByPackage[packageName]
            ?: TrackedAppCatalog.findDefault(canonical)
    }

    fun updateDynamicIslandState(state: DynamicIslandState) {
        _dynamicIslandState.value = state
    }

    fun getDaySummarySync(epochDay: Long): DailyTotalSummary {
        return db.getRangeSummaries(epochDay, epochDay)[epochDay] ?: DailyTotalSummary.empty(epochDay)
    }

    override fun observeDaySummary(epochDay: Long): Flow<DailyTotalSummary> =
        invalidationSignal
            .onStart { emit(Unit) }
            .map {
                db.getRangeSummaries(epochDay, epochDay)[epochDay] ?: DailyTotalSummary.empty(epochDay)
            }
            .flowOn(Dispatchers.IO)

    override fun observeRangeSummaries(
        startEpochDay: Long,
        endEpochDay: Long
    ): Flow<Map<Long, DailyTotalSummary>> =
        invalidationSignal
            .onStart { emit(Unit) }
            .map { db.getRangeSummaries(startEpochDay, endEpochDay) }
            .flowOn(Dispatchers.IO)

    override fun observeGoals(): Flow<UserGoals> = goalsPrefs.goalsFlow

    override fun observeTrackedApps(): Flow<List<TrackedApp>> =
        invalidationSignal
            .onStart { emit(Unit) }
            .map { db.getTrackedApps() }
            .flowOn(Dispatchers.IO)

    override fun observeDynamicIslandState(): Flow<DynamicIslandState> = dynamicIslandStateFlow

    override suspend fun recordDelta(
        epochDay: Long,
        packageName: String,
        addedSeconds: Long,
        addedReels: Int,
        addedOpens: Int
    ) {
        val canonical = TrackedAppCatalog.canonicalPackage(packageName)
        withContext(Dispatchers.IO) {
            db.incrementUsage(epochDay, canonical, addedSeconds, addedReels, addedOpens)
        }
        invalidationSignal.tryEmit(Unit)
    }

    suspend fun reconcileFromUsageStats(
        epochDay: Long,
        packageStats: Map<String, Pair<Long, Int>>
    ) {
        withContext(Dispatchers.IO) {
            for ((pkg, pair) in packageStats) {
                val canonical = TrackedAppCatalog.canonicalPackage(pkg)
                db.reconcileUsageFloor(
                    epochDay = epochDay,
                    packageName = canonical,
                    minScreenTimeSeconds = pair.first,
                    minOpenCount = pair.second
                )
            }
        }
        invalidationSignal.tryEmit(Unit)
    }

    override suspend fun updateGoals(goals: UserGoals) {
        goalsPrefs.update(goals)
        invalidationSignal.tryEmit(Unit)
    }

    override suspend fun setAppEnabled(packageName: String, enabled: Boolean) {
        withContext(Dispatchers.IO) {
            db.setAppEnabled(packageName, enabled)
            refreshAppCacheSync()
        }
        invalidationSignal.tryEmit(Unit)
    }

    override suspend fun addCustomApp(app: TrackedApp) {
        withContext(Dispatchers.IO) {
            db.upsertCustomApp(app)
            refreshAppCacheSync()
        }
        invalidationSignal.tryEmit(Unit)
    }

    override suspend fun seedSampleHistoryIfEmpty(todayEpochDay: Long) {
        withContext(Dispatchers.IO) {
            if (db.hasAnyUsageData()) return@withContext
            val ig = "com.instagram.android"
            val yt = "com.google.android.youtube"
            val tt = "com.zhiliaoapp.musically"
            val rd = "com.reddit.frontpage"

            // Deterministic 14-day downward trend so user can explore interactive growth curve & comparison
            val sampleOffsets = listOf(
                // daysAgo, igSec, igReels, igOpens, ytSec, ytReels, ytOpens, ttSec, ttReels, ttOpens, rdSec, rdOpens
                listOf(13, 2800, 62, 16, 1500, 24, 9, 1400, 38, 10, 600, 5),
                listOf(12, 2600, 58, 15, 1700, 29, 11, 1200, 32, 9, 450, 4),
                listOf(11, 2950, 66, 18, 1400, 22, 8, 1300, 35, 11, 520, 6),
                listOf(10, 2400, 51, 14, 1600, 25, 10, 1100, 28, 8, 400, 4),
                listOf(9, 2300, 48, 13, 1350, 21, 9, 980, 24, 7, 380, 3),
                listOf(8, 2500, 54, 15, 1480, 23, 8, 1050, 27, 8, 410, 4),
                listOf(7, 2100, 44, 12, 1200, 19, 7, 920, 22, 7, 350, 3),
                listOf(6, 1950, 40, 11, 1250, 20, 7, 840, 19, 6, 300, 3),
                listOf(5, 2200, 46, 13, 1150, 18, 6, 890, 21, 6, 320, 4),
                listOf(4, 1800, 37, 10, 1100, 16, 6, 760, 17, 5, 280, 3),
                listOf(3, 1650, 33, 9, 980, 14, 5, 700, 15, 5, 250, 2),
                listOf(2, 1720, 35, 10, 940, 15, 5, 680, 14, 4, 240, 2),
                listOf(1, 1560, 32, 9, 900, 14, 5, 600, 12, 4, 220, 3), // Yesterday: 58 reels, ~54m
                listOf(0, 1260, 26, 7, 780, 12, 4, 540, 11, 3, 180, 2)   // Today: 49 reels (~15% less!)
            )

            for (row in sampleOffsets) {
                val day = todayEpochDay - row[0].toLong()
                db.incrementUsage(day, ig, row[1].toLong(), row[2], row[3])
                db.incrementUsage(day, yt, row[4].toLong(), row[5], row[6])
                db.incrementUsage(day, tt, row[7].toLong(), row[8], row[9])
                db.incrementUsage(day, rd, row[10].toLong(), 0, row[11])
            }
        }
        invalidationSignal.tryEmit(Unit)
    }

    override suspend fun clearAllData() {
        withContext(Dispatchers.IO) {
            db.clearAllUsageData()
        }
        invalidationSignal.tryEmit(Unit)
    }
}
