package com.reelcounter.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.reelcounter.app.data.db.ReelCounterDbHelper
import com.reelcounter.app.data.prefs.GoalsPreferences
import com.reelcounter.app.data.prefs.WatcherPreferences
import com.reelcounter.app.data.repository.StatsRepositoryImpl
import com.reelcounter.app.platform.notification.DoomscrollAlertManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    private val powerManager: PowerManager? by lazy {
        appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    private val _osBatterySaverFlow = MutableStateFlow(powerManager?.isPowerSaveMode == true)
    val osBatterySaverFlow: StateFlow<Boolean> = _osBatterySaverFlow.asStateFlow()

    fun refreshOsBatterySaver() {
        _osBatterySaverFlow.value = powerManager?.isPowerSaveMode == true
    }
}

class ReelCounterApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                container.refreshOsBatterySaver()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.alertManager.ensureChannels()
        ContextCompat.registerReceiver(
            this,
            powerSaveReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}
