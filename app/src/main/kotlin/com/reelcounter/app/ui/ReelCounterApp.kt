package com.reelcounter.app.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reelcounter.app.domain.model.AppThemeMode
import com.reelcounter.app.ui.components.LocalScreenTouchPoint
import com.reelcounter.app.ui.screens.GoalsAndAppsScreen
import com.reelcounter.app.ui.screens.InsightsScreen
import com.reelcounter.app.ui.screens.SettingsSection
import com.reelcounter.app.ui.screens.TodayScreen
import com.reelcounter.app.ui.screens.WatcherScreen
import com.reelcounter.app.ui.theme.EmeraldAccent

enum class AppTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Home),
    INSIGHTS("Insights", Icons.Rounded.AutoGraph),
    WATCHER("Watcher", Icons.Rounded.Face),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun ReelCounterApp(
    viewModel: ReelCounterViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    var settingsSection by remember { mutableStateOf(SettingsSection.ALL) }
    var activeScreenTouch by remember { mutableStateOf<Offset?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshEnvironmentAndSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CompositionLocalProvider(LocalScreenTouchPoint provides activeScreenTouch) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.firstOrNull { it.pressed }
                            activeScreenTouch = pressed?.position
                            if (pressed == null) break
                        }
                    }
                }
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = {
                                        if (tab == AppTab.SETTINGS) {
                                            settingsSection = SettingsSection.ALL
                                        }
                                        activeTab = tab
                                    },
                                    icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EmeraldAccent,
                                        selectedTextColor = EmeraldAccent,
                                        indicatorColor = EmeraldAccent.copy(alpha = 0.14f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeTab) {
                        AppTab.TODAY -> TodayScreen(
                            state = state,
                            onSelectMetric = viewModel::selectMetric,
                            onSelectChartPoint = viewModel::selectPoint,
                            onUpdateGoals = viewModel::updateGoals,
                            onCycleTheme = {
                                val modes = AppThemeMode.entries
                                val next = modes[(modes.indexOf(state.watcherAppearance.themeMode) + 1) % modes.size]
                                viewModel.updateWatcherAppearance(state.watcherAppearance.copy(themeMode = next))
                            },
                            onOpenWatcher = { activeTab = AppTab.WATCHER },
                            onOpenSettings = {
                                settingsSection = SettingsSection.ALL
                                activeTab = AppTab.SETTINGS
                            },
                            onOpenSetup = {
                                settingsSection = SettingsSection.SETUP
                                activeTab = AppTab.SETTINGS
                            },
                            onLoadSampleData = viewModel::loadSamplePreviewData
                        )
                        AppTab.INSIGHTS -> InsightsScreen(
                            state = state,
                            onSelectMetric = viewModel::selectMetric,
                            onSelectDays = viewModel::selectDays,
                            onSelectPoint = viewModel::selectPoint,
                            onLoadSampleData = viewModel::loadSamplePreviewData,
                            onClearData = viewModel::clearAllData
                        )
                        AppTab.WATCHER -> WatcherScreen(
                            state = state,
                            onUpdateWatcherAppearance = viewModel::updateWatcherAppearance,
                            onOpenPerAppEmojis = {
                                settingsSection = SettingsSection.APPS
                                activeTab = AppTab.SETTINGS
                            }
                        )
                        AppTab.SETTINGS -> GoalsAndAppsScreen(
                            state = state,
                            initialSection = settingsSection,
                            onUpdateGoals = viewModel::updateGoals,
                            onUpdateWatcherAppearance = viewModel::updateWatcherAppearance,
                            onSetAppSpecificSkin = viewModel::setAppSpecificSkin,
                            onToggleApp = viewModel::setAppEnabled,
                            onLoadInstalledApps = viewModel::loadInstalledAppsForPicker,
                            onAddCustomApp = viewModel::addCustomApp,
                            onRefreshPermissions = viewModel::refreshEnvironmentAndSync,
                            onSendTestAlert = viewModel::sendComparisonNotificationPreview,
                            onSendTestLimitAlert = viewModel::sendLimitReminderPreview,
                            onClearData = viewModel::clearAllData,
                            onOpenWatcher = { activeTab = AppTab.WATCHER }
                        )
                    }
                }
            }
        }
    }
}
