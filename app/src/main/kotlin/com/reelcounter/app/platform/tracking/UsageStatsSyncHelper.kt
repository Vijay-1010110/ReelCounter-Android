package com.reelcounter.app.platform.tracking

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.reelcounter.app.data.repository.StatsRepositoryImpl
import com.reelcounter.app.domain.detection.TrackedAppCatalog
import com.reelcounter.app.domain.model.TrackedApp
import java.time.LocalDate
import java.time.ZoneId

/**
 * On-demand reconciler using Android's UsageStatsManager.
 * Called opportunistically (when UI opens or widget updates) rather than on a battery-draining polling loop.
 */
object UsageStatsSyncHelper {

    suspend fun syncTodayAndYesterday(context: Context, repository: StatsRepositoryImpl) {
        if (!PermissionHelper.hasUsageStatsPermission(context)) return

        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        syncSingleDay(context, repository, yesterday)
        syncSingleDay(context, repository, today)
    }

    private suspend fun syncSingleDay(
        context: Context,
        repository: StatsRepositoryImpl,
        date: LocalDate
    ) {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return
        val zone = ZoneId.systemDefault()
        val startMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        val endOfDayMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = minOf(nowMs, endOfDayMs)
        if (endMs <= startMs) return

        val events = usm.queryEvents(startMs, endMs) ?: return
        val event = UsageEvents.Event()

        val activeStartByPkg = mutableMapOf<String, Long>()
        val durationMsByPkg = mutableMapOf<String, Long>()
        val opensByPkg = mutableMapOf<String, Int>()
        var currentForegroundPkg: String? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val rawPkg = event.packageName ?: continue
            val pkg = TrackedAppCatalog.canonicalPackage(rawPkg)
            if (!repository.isEnabledSocialPackage(pkg)) {
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED && currentForegroundPkg != null && currentForegroundPkg != pkg) {
                    val started = activeStartByPkg.remove(currentForegroundPkg)
                    if (started != null && event.timeStamp > started) {
                        durationMsByPkg[currentForegroundPkg] =
                            (durationMsByPkg[currentForegroundPkg] ?: 0L) + (event.timeStamp - started)
                    }
                    currentForegroundPkg = null
                }
                continue
            }

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (currentForegroundPkg != pkg) {
                        opensByPkg[pkg] = (opensByPkg[pkg] ?: 0) + 1
                    }
                    currentForegroundPkg = pkg
                    activeStartByPkg[pkg] = event.timeStamp
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val started = activeStartByPkg.remove(pkg)
                    if (started != null && event.timeStamp > started) {
                        durationMsByPkg[pkg] = (durationMsByPkg[pkg] ?: 0L) + (event.timeStamp - started)
                    }
                    if (currentForegroundPkg == pkg) {
                        currentForegroundPkg = null
                    }
                }
            }
        }

        // Close any open session up to endMs
        for ((pkg, started) in activeStartByPkg) {
            if (endMs > started) {
                durationMsByPkg[pkg] = (durationMsByPkg[pkg] ?: 0L) + (endMs - started)
            }
        }

        val aggregated = mutableMapOf<String, Pair<Long, Int>>()
        val allPkgs = durationMsByPkg.keys + opensByPkg.keys
        for (pkg in allPkgs) {
            val sec = (durationMsByPkg[pkg] ?: 0L) / 1000L
            val opens = opensByPkg[pkg] ?: 0
            if (sec > 0L || opens > 0) {
                aggregated[pkg] = sec to opens
            }
        }

        if (aggregated.isNotEmpty()) {
            repository.reconcileFromUsageStats(date.toEpochDay(), aggregated)
        }
    }

    fun queryInstalledLaunchableApps(context: Context): List<TrackedApp> {
        val pm = context.packageManager
        val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val palette = listOf(0xFF10B981, 0xFF3B82F6, 0xFFF59E0B, 0xFF8B5CF6, 0xFFEC4899, 0xFF06B6D4)

        return installed
            .asSequence()
            .filter { appInfo ->
                val isUserApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                isUserApp &&
                    appInfo.packageName != context.packageName &&
                    pm.getLaunchIntentForPackage(appInfo.packageName) != null
            }
            .map { appInfo ->
                val label = pm.getApplicationLabel(appInfo).toString().trim()
                val shortCode = label.split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { label.take(2).uppercase() }
                val color = palette[(appInfo.packageName.hashCode() and 0x7FFFFFFF) % palette.size]
                TrackedApp(
                    packageName = appInfo.packageName,
                    displayName = label,
                    shortCode = shortCode,
                    accentHex = color,
                    supportsReels = true,
                    isEnabled = true,
                    isCustom = true
                )
            }
            .sortedBy { it.displayName.lowercase() }
            .toList()
    }
}
