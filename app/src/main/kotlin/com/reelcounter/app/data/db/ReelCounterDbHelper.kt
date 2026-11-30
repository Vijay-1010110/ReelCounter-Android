package com.reelcounter.app.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.reelcounter.app.domain.detection.TrackedAppCatalog
import com.reelcounter.app.domain.model.DailyAppStats
import com.reelcounter.app.domain.model.DailyTotalSummary
import com.reelcounter.app.domain.model.TrackedApp

class ReelCounterDbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_DAILY_USAGE (
                epoch_day INTEGER NOT NULL,
                package_name TEXT NOT NULL,
                screen_time_seconds INTEGER NOT NULL DEFAULT 0,
                reel_count INTEGER NOT NULL DEFAULT 0,
                open_count INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (epoch_day, package_name)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_daily_usage_day ON $TABLE_DAILY_USAGE(epoch_day)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TRACKED_APPS (
                package_name TEXT PRIMARY KEY,
                display_name TEXT NOT NULL,
                short_code TEXT NOT NULL,
                accent_hex INTEGER NOT NULL,
                supports_reels INTEGER NOT NULL DEFAULT 1,
                is_enabled INTEGER NOT NULL DEFAULT 1,
                is_custom INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        seedDefaultApps(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 1) {
            onCreate(db)
        }
        if (oldVersion < 2) {
            deduplicateTikTokEntries(db)
        }
    }

    private fun deduplicateTikTokEntries(db: SQLiteDatabase) {
        val aliasPkg = "com.ss.android.ugc.trill"
        val canonicalPkg = "com.zhiliaoapp.musically"
        db.beginTransaction()
        try {
            db.rawQuery(
                "SELECT epoch_day, screen_time_seconds, reel_count, open_count FROM $TABLE_DAILY_USAGE WHERE package_name = ?",
                arrayOf(aliasPkg)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val day = cursor.getLong(0)
                    val sec = cursor.getLong(1)
                    val reels = cursor.getInt(2)
                    val opens = cursor.getInt(3)
                    db.execSQL(
                        """
                        INSERT INTO $TABLE_DAILY_USAGE (epoch_day, package_name, screen_time_seconds, reel_count, open_count)
                        VALUES (?, ?, ?, ?, ?)
                        ON CONFLICT(epoch_day, package_name) DO UPDATE SET
                            screen_time_seconds = screen_time_seconds + excluded.screen_time_seconds,
                            reel_count = reel_count + excluded.reel_count,
                            open_count = open_count + excluded.open_count
                        """.trimIndent(),
                        arrayOf<Any>(day, canonicalPkg, sec, reels, opens)
                    )
                }
            }
            db.delete(TABLE_DAILY_USAGE, "package_name = ?", arrayOf(aliasPkg))
            db.delete(TABLE_TRACKED_APPS, "package_name = ?", arrayOf(aliasPkg))
            seedDefaultApps(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun seedDefaultApps(db: SQLiteDatabase) {
        for (app in TrackedAppCatalog.defaultApps) {
            val cv = ContentValues().apply {
                put("package_name", app.packageName)
                put("display_name", app.displayName)
                put("short_code", app.shortCode)
                put("accent_hex", app.accentHex)
                put("supports_reels", if (app.supportsReels) 1 else 0)
                put("is_enabled", if (app.isEnabled) 1 else 0)
                put("is_custom", if (app.isCustom) 1 else 0)
            }
            db.insertWithOnConflict(TABLE_TRACKED_APPS, null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    fun getTrackedApps(): List<TrackedApp> {
        val db = readableDatabase
        val result = mutableListOf<TrackedApp>()
        db.rawQuery(
            "SELECT package_name, display_name, short_code, accent_hex, supports_reels, is_enabled, is_custom FROM $TABLE_TRACKED_APPS ORDER BY is_custom ASC, display_name ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += TrackedApp(
                    packageName = cursor.getString(0),
                    displayName = cursor.getString(1),
                    shortCode = cursor.getString(2),
                    accentHex = cursor.getLong(3),
                    supportsReels = cursor.getInt(4) == 1,
                    isEnabled = cursor.getInt(5) == 1,
                    isCustom = cursor.getInt(6) == 1
                )
            }
        }
        return result
    }

    fun setAppEnabled(packageName: String, enabled: Boolean) {
        val db = writableDatabase
        val cv = ContentValues().apply { put("is_enabled", if (enabled) 1 else 0) }
        db.update(TABLE_TRACKED_APPS, cv, "package_name = ?", arrayOf(packageName))
    }

    fun upsertCustomApp(app: TrackedApp) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("package_name", app.packageName)
            put("display_name", app.displayName)
            put("short_code", app.shortCode)
            put("accent_hex", app.accentHex)
            put("supports_reels", if (app.supportsReels) 1 else 0)
            put("is_enabled", if (app.isEnabled) 1 else 0)
            put("is_custom", 1)
        }
        db.insertWithOnConflict(TABLE_TRACKED_APPS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun incrementUsage(
        epochDay: Long,
        packageName: String,
        addedSeconds: Long,
        addedReels: Int,
        addedOpens: Int
    ) {
        if (addedSeconds <= 0L && addedReels <= 0 && addedOpens <= 0) return
        val canonicalPkg = TrackedAppCatalog.canonicalPackage(packageName)
        val db = writableDatabase
        db.beginTransaction()
        try {
            var existingSeconds = 0L
            var existingReels = 0
            var existingOpens = 0
            var exists = false

            db.rawQuery(
                "SELECT screen_time_seconds, reel_count, open_count FROM $TABLE_DAILY_USAGE WHERE epoch_day = ? AND package_name = ?",
                arrayOf(epochDay.toString(), canonicalPkg)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    exists = true
                    existingSeconds = cursor.getLong(0)
                    existingReels = cursor.getInt(1)
                    existingOpens = cursor.getInt(2)
                }
            }

            val cv = ContentValues().apply {
                put("epoch_day", epochDay)
                put("package_name", canonicalPkg)
                put("screen_time_seconds", existingSeconds + addedSeconds.coerceAtLeast(0L))
                put("reel_count", existingReels + addedReels.coerceAtLeast(0))
                put("open_count", existingOpens + addedOpens.coerceAtLeast(0))
            }

            if (exists) {
                db.update(
                    TABLE_DAILY_USAGE,
                    cv,
                    "epoch_day = ? AND package_name = ?",
                    arrayOf(epochDay.toString(), canonicalPkg)
                )
            } else {
                db.insert(TABLE_DAILY_USAGE, null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Reconciles screen time and opens from Android UsageStatsManager without reducing
     * real-time tracked values or overwriting reel counts.
     */
    fun reconcileUsageFloor(
        epochDay: Long,
        packageName: String,
        minScreenTimeSeconds: Long,
        minOpenCount: Int
    ) {
        if (minScreenTimeSeconds <= 0L && minOpenCount <= 0) return
        val canonicalPkg = TrackedAppCatalog.canonicalPackage(packageName)
        val db = writableDatabase
        db.beginTransaction()
        try {
            var existingSeconds = 0L
            var existingReels = 0
            var existingOpens = 0
            var exists = false

            db.rawQuery(
                "SELECT screen_time_seconds, reel_count, open_count FROM $TABLE_DAILY_USAGE WHERE epoch_day = ? AND package_name = ?",
                arrayOf(epochDay.toString(), canonicalPkg)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    exists = true
                    existingSeconds = cursor.getLong(0)
                    existingReels = cursor.getInt(1)
                    existingOpens = cursor.getInt(2)
                }
            }

            val finalSeconds = maxOf(existingSeconds, minScreenTimeSeconds)
            val finalOpens = maxOf(existingOpens, minOpenCount)
            if (!exists || finalSeconds > existingSeconds || finalOpens > existingOpens) {
                val cv = ContentValues().apply {
                    put("epoch_day", epochDay)
                    put("package_name", canonicalPkg)
                    put("screen_time_seconds", finalSeconds)
                    put("reel_count", existingReels)
                    put("open_count", finalOpens)
                }
                if (exists) {
                    db.update(
                        TABLE_DAILY_USAGE,
                        cv,
                        "epoch_day = ? AND package_name = ?",
                        arrayOf(epochDay.toString(), canonicalPkg)
                    )
                } else {
                    db.insert(TABLE_DAILY_USAGE, null, cv)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getRangeSummaries(startEpochDay: Long, endEpochDay: Long): Map<Long, DailyTotalSummary> {
        val appsByPkg = getTrackedApps().associateBy { it.packageName }
        val grouped = mutableMapOf<Long, MutableList<DailyAppStats>>()

        readableDatabase.rawQuery(
            """
            SELECT epoch_day, package_name, screen_time_seconds, reel_count, open_count
            FROM $TABLE_DAILY_USAGE
            WHERE epoch_day BETWEEN ? AND ?
            ORDER BY epoch_day ASC, screen_time_seconds DESC
            """.trimIndent(),
            arrayOf(startEpochDay.toString(), endEpochDay.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val day = cursor.getLong(0)
                val pkg = cursor.getString(1)
                val sec = cursor.getLong(2)
                val reels = cursor.getInt(3)
                val opens = cursor.getInt(4)
                val appMeta = appsByPkg[pkg] ?: TrackedAppCatalog.findDefault(pkg)
                val item = DailyAppStats(
                    epochDay = day,
                    packageName = pkg,
                    displayName = appMeta?.displayName ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                    shortCode = appMeta?.shortCode ?: pkg.takeLast(2).uppercase(),
                    accentHex = appMeta?.accentHex ?: 0xFF64748B,
                    screenTimeSeconds = sec,
                    reelCount = reels,
                    openCount = opens
                )
                grouped.getOrPut(day) { mutableListOf() }.add(item)
            }
        }

        return grouped.mapValues { (day, list) ->
            DailyTotalSummary(
                epochDay = day,
                totalScreenTimeSeconds = list.sumOf { it.screenTimeSeconds },
                totalReels = list.sumOf { it.reelCount },
                totalOpens = list.sumOf { it.openCount },
                appBreakdown = list.sortedByDescending { it.screenTimeSeconds }
            )
        }
    }

    fun hasAnyUsageData(): Boolean {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_DAILY_USAGE", null).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getInt(0) > 0
        }
        return false
    }

    fun clearAllUsageData() {
        writableDatabase.delete(TABLE_DAILY_USAGE, null, null)
    }

    companion object {
        private const val DATABASE_NAME = "reel_counter.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_DAILY_USAGE = "daily_app_usage"
        private const val TABLE_TRACKED_APPS = "tracked_apps"
    }
}
