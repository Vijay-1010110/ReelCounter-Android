package com.reelcounter.app

import android.app.Application
import android.content.Context
import com.reelcounter.app.data.db.ReelCounterDbHelper
import com.reelcounter.app.data.prefs.GoalsPreferences
import com.reelcounter.app.data.prefs.WatcherPreferences
import com.reelcounter.app.data.repository.StatsRepositoryImpl
import com.reelcounter.app.platform.notification.DoomscrollAlertManager

/**
 * Lightweight manual DI container (avoids Hilt/Dagger reflection & build overhead).
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val dbHelper: ReelCounterDbHelper by lazy { ReelCounterDbHelper(appContext) }
    val goalsPreferences: GoalsPreferences by lazy { GoalsPreferences(appContext) }
    val watcherPreferences: WatcherPreferences by lazy { WatcherPreferences(appContext) }
    val statsRepository: StatsRepositoryImpl by lazy { StatsRepositoryImpl(dbHelper, goalsPreferences) }
    val alertManager: DoomscrollAlertManager by lazy { DoomscrollAlertManager(appContext) }
}

class ReelCounterApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.alertManager.ensureChannels()
    }
}
