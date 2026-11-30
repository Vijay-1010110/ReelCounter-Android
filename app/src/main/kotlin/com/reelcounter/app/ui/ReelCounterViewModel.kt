package com.reelcounter.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reelcounter.app.ReelCounterApplication
import com.reelcounter.app.domain.analytics.ComparisonCalculator
import com.reelcounter.app.domain.analytics.DayOverDayComparison
import com.reelcounter.app.domain.analytics.GrowthCurveAnalyzer
import com.reelcounter.app.domain.analytics.GrowthMetric
import com.reelcounter.app.domain.analytics.GrowthSeries
import com.reelcounter.app.domain.detection.DeviceCapabilityInfo
import com.reelcounter.app.domain.detection.DeviceTier
import com.reelcounter.app.domain.model.DailyTotalSummary
import com.reelcounter.app.domain.model.DynamicIslandState
import com.reelcounter.app.domain.model.PermissionStatus
import com.reelcounter.app.domain.model.TrackedApp
import com.reelcounter.app.domain.model.UserGoals
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.domain.model.WatcherSkinId
import com.reelcounter.app.platform.tracking.PermissionHelper
import com.reelcounter.app.platform.tracking.UsageStatsSyncHelper
import com.reelcounter.app.widget.ReelCounterWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ReelCounterUiState(
    val todaySummary: DailyTotalSummary = DailyTotalSummary.empty(0L),
    val yesterdaySummary: DailyTotalSummary = DailyTotalSummary.empty(0L),
    val comparison: DayOverDayComparison = ComparisonCalculator.compare(
        DailyTotalSummary.empty(0L),
        DailyTotalSummary.empty(0L)
    ),
    val growthSeries: GrowthSeries = GrowthCurveAnalyzer.buildSeries(
        summariesByDay = emptyMap(),
        todayEpochDay = LocalDate.now().toEpochDay(),
        days = 7,
        metric = GrowthMetric.REELS,
        dailyReelGoal = 50,
        dailyMinutesGoal = 60
    ),
    val goals: UserGoals = UserGoals(),
    val watcherAppearance: WatcherAppearancePrefs = WatcherAppearancePrefs(),
    val trackedApps: List<TrackedApp> = emptyList(),
    val dynamicIslandState: DynamicIslandState = DynamicIslandState(),
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val selectedMetric: GrowthMetric = GrowthMetric.REELS,
    val selectedDays: Int = 7,
    val selectedPointIndex: Int? = null,
    val installedCandidateApps: List<TrackedApp> = emptyList(),
    val deviceCapability: DeviceCapabilityInfo = DeviceCapabilityInfo("Android Device", 0, DeviceTier.ENTRY),
    val osBatterySaverActive: Boolean = false
)

class ReelCounterViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as ReelCounterApplication).container
    private val repository = container.statsRepository
    private val watcherPrefs = container.watcherPreferences
    private val alertManager = container.alertManager

    private val todayEpochDay: Long
        get() = LocalDate.now().toEpochDay()

    private val selectedMetricFlow = MutableStateFlow(GrowthMetric.REELS)
    private val selectedDaysFlow = MutableStateFlow(7)
    private val selectedPointIndexFlow = MutableStateFlow<Int?>(null)
    private val permissionStatusFlow = MutableStateFlow(PermissionHelper.checkStatus(application))
    private val installedAppsFlow = MutableStateFlow<List<TrackedApp>>(emptyList())

    private val rangeSummariesFlow = repository.observeRangeSummaries(
        startEpochDay = todayEpochDay - 29L,
        endEpochDay = todayEpochDay
    )

    private val coreDataFlow = combine(
        rangeSummariesFlow,
        repository.observeGoals(),
        repository.observeTrackedApps(),
        repository.observeDynamicIslandState(),
        watcherPrefs.appearanceFlow
    ) { summaries, goals, apps, island, appearance ->
        CoreBundle(summaries, goals, apps, island, appearance)
    }

    private val controlsFlow = combine(
        selectedMetricFlow,
        selectedDaysFlow,
        selectedPointIndexFlow,
        permissionStatusFlow,
        installedAppsFlow
    ) { metric, days, pointIdx, perms, installed ->
        UiControls(metric, days, pointIdx, perms, installed)
    }

    val uiState: StateFlow<ReelCounterUiState> = combine(
        coreDataFlow,
        controlsFlow,
        container.osBatterySaverFlow
    ) { core, controls, osBatterySaver ->
        val today = todayEpochDay
        val todaySummary = core.summaries[today] ?: DailyTotalSummary.empty(today)
        val yesterdaySummary = core.summaries[today - 1L] ?: DailyTotalSummary.empty(today - 1L)
        val comparison = ComparisonCalculator.compare(todaySummary, yesterdaySummary)
        val series = GrowthCurveAnalyzer.buildSeries(
            summariesByDay = core.summaries,
            todayEpochDay = today,
            days = controls.days,
            metric = controls.metric,
            dailyReelGoal = core.goals.dailyReelLimit,
            dailyMinutesGoal = core.goals.dailyScreenTimeMinutes
        )

        ReelCounterUiState(
            todaySummary = todaySummary,
            yesterdaySummary = yesterdaySummary,
            comparison = comparison,
            growthSeries = series,
            goals = core.goals,
            watcherAppearance = core.appearance,
            trackedApps = core.apps,
            dynamicIslandState = core.island,
            permissionStatus = controls.perms,
            selectedMetric = controls.metric,
            selectedDays = controls.days,
            selectedPointIndex = controls.pointIdx,
            installedCandidateApps = controls.installed,
            deviceCapability = watcherPrefs.deviceCapability,
            osBatterySaverActive = osBatterySaver
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReelCounterUiState(
            deviceCapability = watcherPrefs.deviceCapability,
            osBatterySaverActive = container.osBatterySaverFlow.value
        )
    )

    init {
        refreshEnvironmentAndSync()
    }

    fun refreshEnvironmentAndSync() {
        val ctx = getApplication<Application>()
        permissionStatusFlow.value = PermissionHelper.checkStatus(ctx)
        container.refreshOsBatterySaver()
        viewModelScope.launch(Dispatchers.IO) {
            UsageStatsSyncHelper.syncTodayAndYesterday(ctx, repository)
            ReelCounterWidgetProvider.requestUpdate(ctx)
            val todayEpoch = todayEpochDay
            val todaySum = repository.getDaySummarySync(todayEpoch)
            val yesterdaySum = repository.getDaySummarySync(todayEpoch - 1L)
            alertManager.maybeSendDailyGrowthReminder(todaySum, yesterdaySum, container.goalsPreferences.goalsFlow.value)
        }
    }

    fun loadInstalledAppsForPicker() {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            installedAppsFlow.value = UsageStatsSyncHelper.queryInstalledLaunchableApps(ctx)
        }
    }

    fun selectMetric(metric: GrowthMetric) {
        selectedMetricFlow.value = metric
        selectedPointIndexFlow.value = null
    }

    fun selectDays(days: Int) {
        selectedDaysFlow.value = days
        selectedPointIndexFlow.value = null
    }

    fun selectPoint(index: Int?) {
        selectedPointIndexFlow.value = index
    }

    fun updateGoals(goals: UserGoals) {
        viewModelScope.launch {
            repository.updateGoals(goals)
        }
    }

    fun updateWatcherAppearance(appearance: WatcherAppearancePrefs) {
        watcherPrefs.update(appearance)
    }

    fun setAppSpecificSkin(packageName: String, skinId: WatcherSkinId?) {
        val current = watcherPrefs.appearanceFlow.value
        val updatedMap = if (skinId == null) {
            current.appSpecificSkins - packageName
        } else {
            current.appSpecificSkins + (packageName to skinId)
        }
        watcherPrefs.update(current.copy(appSpecificSkins = updatedMap))
    }

    fun setAppEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAppEnabled(packageName, enabled)
            ReelCounterWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun addCustomApp(app: TrackedApp) {
        viewModelScope.launch {
            repository.addCustomApp(app)
        }
    }

    fun loadSamplePreviewData() {
        viewModelScope.launch {
            repository.seedSampleHistoryIfEmpty(todayEpochDay)
            ReelCounterWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            ReelCounterWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun sendComparisonNotificationPreview() {
        val state = uiState.value
        alertManager.sendDailyComparisonDigest(state.todaySummary, state.yesterdaySummary, state.goals)
    }

    fun sendLimitReminderPreview() {
        val state = uiState.value
        alertManager.sendLimitReminderPreview(state.goals, state.todaySummary)
    }

    private data class CoreBundle(
        val summaries: Map<Long, DailyTotalSummary>,
        val goals: UserGoals,
        val apps: List<TrackedApp>,
        val island: DynamicIslandState,
        val appearance: WatcherAppearancePrefs
    )

    private data class UiControls(
        val metric: GrowthMetric,
        val days: Int,
        val pointIdx: Int?,
        val perms: PermissionStatus,
        val installed: List<TrackedApp>
    )
}
