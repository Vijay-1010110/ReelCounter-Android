package com.reelcounter.app.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelcounter.app.domain.compliance.LegalDocumentType
import com.reelcounter.app.domain.compliance.PlayStoreDocuments
import com.reelcounter.app.domain.compliance.ProminentDisclosureKind
import com.reelcounter.app.domain.detection.TrackedAppCatalog
import com.reelcounter.app.domain.model.AppThemeMode
import com.reelcounter.app.domain.model.TrackedApp
import com.reelcounter.app.domain.model.UserGoals
import com.reelcounter.app.domain.model.WatcherAppearancePrefs
import com.reelcounter.app.domain.model.WatcherExpression
import com.reelcounter.app.domain.model.WatcherSkinCategory
import com.reelcounter.app.domain.model.WatcherSkinId
import com.reelcounter.app.platform.tracking.PermissionHelper
import com.reelcounter.app.ui.ReelCounterUiState
import com.reelcounter.app.ui.components.CleanCard
import com.reelcounter.app.ui.components.LegalDocumentDialog
import com.reelcounter.app.ui.components.ProminentDisclosureDialog
import com.reelcounter.app.ui.components.SegmentedFilterRow
import com.reelcounter.app.ui.components.WatcherEmoji
import com.reelcounter.app.ui.components.launchSettingsForDisclosure
import com.reelcounter.app.ui.components.openExternalPolicyUrl
import com.reelcounter.app.ui.theme.EmeraldAccent
import com.reelcounter.app.widget.ReelCounterWidgetProvider
import kotlin.math.roundToInt

enum class SettingsSection(val label: String) {
    ALL("All"),
    APPS("Apps"),
    GOALS("Goals & Alerts"),
    SETUP("Permissions"),
    LEGAL("Privacy & Docs")
}

@Composable
fun GoalsAndAppsScreen(
    state: ReelCounterUiState,
    initialSection: SettingsSection = SettingsSection.ALL,
    onUpdateGoals: (UserGoals) -> Unit,
    onUpdateWatcherAppearance: (WatcherAppearancePrefs) -> Unit,
    onSetAppSpecificSkin: (String, WatcherSkinId?) -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onLoadInstalledApps: () -> Unit,
    onAddCustomApp: (TrackedApp) -> Unit,
    onRefreshPermissions: () -> Unit,
    onSendTestAlert: () -> Unit,
    onSendTestLimitAlert: () -> Unit,
    onClearData: () -> Unit = {},
    onOpenWatcher: () -> Unit
) {
    val context = LocalContext.current
    val goals = state.goals
    val perms = state.permissionStatus
    val appearance = state.watcherAppearance

    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var showAppPicker by remember { mutableStateOf(false) }
    var appPickerSearch by remember { mutableStateOf("") }
    var editingEmojiForApp by remember { mutableStateOf<TrackedApp?>(null) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    var pendingDisclosure by remember { mutableStateOf<ProminentDisclosureKind?>(null) }
    var showDeleteDataConfirm by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Manage tracked apps, daily goals, alerts & permissions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedFilterRow(
                    options = SettingsSection.entries.map {
                        if (it == SettingsSection.SETUP) "Setup (${perms.completedCount}/4)" else it.label
                    },
                    selectedIndex = SettingsSection.entries.indexOf(activeSection),
                    onSelect = { idx -> activeSection = SettingsSection.entries[idx] },
                    modifier = Modifier.fillMaxWidth(),
                    scrollable = true
                )
            }
        }

        // Theme Mode Card (always easy to find in All & Goals)
        if (activeSection == SettingsSection.ALL || activeSection == SettingsSection.GOALS) {
            item {
                CleanCard {
                    Text(
                        text = "App Theme",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Choose your preferred visual style",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedFilterRow(
                        options = AppThemeMode.entries.map { it.label },
                        selectedIndex = AppThemeMode.entries.indexOf(appearance.themeMode),
                        onSelect = { idx ->
                            onUpdateWatcherAppearance(appearance.copy(themeMode = AppThemeMode.entries[idx]))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        scrollable = true
                    )
                }
            }
        }

        // Section 1: Tracked Social & Short-Video Apps + Per-App Emojis
        if (activeSection == SettingsSection.ALL || activeSection == SettingsSection.APPS) {
            item {
                CleanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tracked Apps",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(
                            onClick = {
                                appPickerSearch = ""
                                onLoadInstalledApps()
                                showAppPicker = true
                            }
                        ) {
                            Text("+ Add app", color = EmeraldAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text(
                        text = "Tap checkmark to track/untrack, or Emoji to customize an app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    state.trackedApps.forEachIndexed { idx, app ->
                        val resolvedSkin = appearance.resolveInAppSkinForPackage(app.packageName)
                        val explicitOverride = appearance.appSpecificSkins[app.packageName]

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleApp(app.packageName, !app.isEnabled) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TickRadioButton(
                                    selected = app.isEnabled,
                                    onClick = { onToggleApp(app.packageName, !app.isEnabled) }
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(app.accentHex).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    WatcherEmoji(
                                        skinId = resolvedSkin,
                                        expression = WatcherExpression.CALM,
                                        avatarConfig = appearance.avatarConfig,
                                        optimized = true,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = app.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (explicitOverride != null) {
                                            "Emoji: ${explicitOverride.displayName}"
                                        } else if (WatcherSkinId.socialLogoForPackage(app.packageName) != null) {
                                            "App logo (${resolvedSkin.displayName})"
                                        } else {
                                            app.packageName
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.clickable { editingEmojiForApp = app },
                                shape = RoundedCornerShape(10.dp),
                                color = if (explicitOverride != null) {
                                    EmeraldAccent.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (explicitOverride != null) EmeraldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                )
                            ) {
                                Text(
                                    text = if (explicitOverride != null) "Emoji ★" else "Emoji",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (explicitOverride != null) EmeraldAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (idx != state.trackedApps.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }

        // Section 2: Goals, Dynamic Island Toggle & Alerts
        if (activeSection == SettingsSection.ALL || activeSection == SettingsSection.GOALS) {
            item {
                CleanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Goals & Thresholds",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = onOpenWatcher) {
                            Text("Customize Emoji ›", color = EmeraldAccent, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    GoalSliderRow(
                        label = "Daily Reels / Shorts Cap",
                        valueLabel = "${goals.dailyReelLimit} reels",
                        value = goals.dailyReelLimit.toFloat(),
                        range = 10f..200f,
                        onChange = { onUpdateGoals(goals.copy(dailyReelLimit = (it / 5f).roundToInt() * 5)) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GoalSliderRow(
                        label = "Daily Social Screen Time",
                        valueLabel = "${goals.dailyScreenTimeMinutes} min",
                        value = goals.dailyScreenTimeMinutes.toFloat(),
                        range = 15f..240f,
                        onChange = { onUpdateGoals(goals.copy(dailyScreenTimeMinutes = (it / 5f).roundToInt() * 5)) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GoalSliderRow(
                        label = "Single-Session Binge Alert",
                        valueLabel = "${goals.sessionBingeReelThreshold} reels",
                        value = goals.sessionBingeReelThreshold.toFloat(),
                        range = 5f..60f,
                        onChange = { onUpdateGoals(goals.copy(sessionBingeReelThreshold = (it / 5f).roundToInt() * 5)) }
                    )
                }
            }

            item {
                CleanCard {
                    Text(
                        text = "Overlay & Notifications",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    ToggleSettingRow(
                        title = "Dynamic Island Live Pill",
                        subtitle = "Show floating real-time timer & reel counter while inside social apps",
                        checked = goals.dynamicIslandEnabled,
                        onCheckedChange = { onUpdateGoals(goals.copy(dynamicIslandEnabled = it)) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    ToggleSettingRow(
                        title = "Colored Alerts & Reminders",
                        subtitle = "Master switch for all progress, milestone & digest notifications",
                        checked = goals.notificationsEnabled,
                        onCheckedChange = { onUpdateGoals(goals.copy(notificationsEnabled = it)) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    ToggleSettingRow(
                        title = "Live Colored Progress Status",
                        subtitle = "Quiet color & emoji status bar notification updating only at milestones",
                        checked = goals.liveStatusNotificationEnabled,
                        onCheckedChange = { onUpdateGoals(goals.copy(liveStatusNotificationEnabled = it)) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    ToggleSettingRow(
                        title = "Limit Exceeded Reminders (100% / 200% / 300%)",
                        subtitle = "Gentle reminder on target hit, double (2×), and triple (3×) limits",
                        checked = goals.limitAlertsEnabled,
                        onCheckedChange = { onUpdateGoals(goals.copy(limitAlertsEnabled = it)) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    ToggleSettingRow(
                        title = "Daily Target & Growth Report",
                        subtitle = "Compares today vs yesterday (% growth, targets & average session time)",
                        checked = goals.dailyDigestEnabled,
                        onCheckedChange = { onUpdateGoals(goals.copy(dailyDigestEnabled = it)) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onSendTestAlert) {
                            Text("Preview Growth Report")
                        }
                        OutlinedButton(onClick = onSendTestLimitAlert) {
                            Text("Preview 200% Alert")
                        }
                    }
                }
            }
        }

        // Section 3: Permissions & Widget Setup
        if (activeSection == SettingsSection.ALL || activeSection == SettingsSection.SETUP) {
            item {
                CleanCard {
                    Text(
                        text = "Permissions & Home Widget",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${perms.completedCount} of 4 enabled • Zero internet permission, <1% battery",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    PermissionCheckRow(
                        title = "Usage Access",
                        subtitle = "Tracks screen time & app opens accurately",
                        isReady = perms.usageStatsGranted,
                        actionText = if (perms.usageStatsGranted) "Enabled" else "Grant",
                        onClick = {
                            if (perms.usageStatsGranted) {
                                context.startActivity(PermissionHelper.usageAccessIntent())
                            } else {
                                pendingDisclosure = ProminentDisclosureKind.USAGE_STATS
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    PermissionCheckRow(
                        title = "Accessibility Counter",
                        subtitle = if (perms.accessibilityStoppedBySystem) {
                            "Toggle is ON, but system stopped service — toggle off/on once"
                        } else {
                            "Counts Reels, Shorts & X Video swipes (sleeps on screen off)"
                        },
                        isReady = perms.accessibilityRunning,
                        actionText = when {
                            perms.accessibilityRunning -> "Running"
                            perms.accessibilityStoppedBySystem -> "Restart"
                            else -> "Enable"
                        },
                        onClick = {
                            if (perms.accessibilityEnabled) {
                                context.startActivity(PermissionHelper.accessibilitySettingsIntent())
                            } else {
                                pendingDisclosure = ProminentDisclosureKind.ACCESSIBILITY
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    PermissionCheckRow(
                        title = "Display Over Other Apps",
                        subtitle = "Renders the floating Dynamic Island pill",
                        isReady = perms.overlayGranted,
                        actionText = if (perms.overlayGranted) "Enabled" else "Allow",
                        onClick = {
                            if (perms.overlayGranted) {
                                context.startActivity(PermissionHelper.overlayPermissionIntent(context))
                            } else {
                                pendingDisclosure = ProminentDisclosureKind.OVERLAY
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    PermissionCheckRow(
                        title = "Notifications",
                        subtitle = "Supports binge nudges & daily comparison alerts",
                        isReady = perms.notificationsGranted,
                        actionText = if (perms.notificationsGranted) "Enabled" else "Allow",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !perms.notificationsGranted) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                context.startActivity(PermissionHelper.appNotificationSettingsIntent(context))
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    PermissionCheckRow(
                        title = "Battery Unrestricted (Keep Active Overnight)",
                        subtitle = "Stops Android/Vivo from killing tracking after sleep or next day",
                        isReady = perms.batteryUnrestricted,
                        actionText = if (perms.batteryUnrestricted) "Unrestricted" else "Allow",
                        onClick = {
                            context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent(context))
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            context.startActivity(PermissionHelper.oemBackgroundSettingsIntent(context))
                        }
                    ) {
                        Text("Open OEM Auto-Start / Background Settings ›")
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val requested = ReelCounterWidgetProvider.requestPinWidget(context)
                            if (!requested) {
                                Toast.makeText(
                                    context,
                                    "Long-press Home Screen -> Widgets -> ReelCounter to add.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) {
                        Text("Pin Home Screen Widget")
                    }
                }
            }
        }

        if (activeSection == SettingsSection.ALL || activeSection == SettingsSection.LEGAL) {
            item {
                CleanCard {
                    Text(
                        text = "Privacy, Policies & Play Compliance",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Offline-only APK (no INTERNET permission) · Version ${PlayStoreDocuments.VERSION_LABEL}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    LegalDocActionRow(
                        title = "Privacy Policy",
                        subtitle = "Offline guarantees, local SQLite storage & zero tracking",
                        onReadInApp = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
                        onOpenLive = { openExternalPolicyUrl(context, PlayStoreDocuments.PRIVACY_POLICY_URL) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    LegalDocActionRow(
                        title = "Accessibility & Permission Disclosure",
                        subtitle = "Exact scope of AccessibilityService, UsageStats & Overlay",
                        onReadInApp = { activeLegalDoc = LegalDocumentType.ACCESSIBILITY_DISCLOSURE },
                        onOpenLive = { openExternalPolicyUrl(context, PlayStoreDocuments.ACCESSIBILITY_DISCLOSURE_URL) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    LegalDocActionRow(
                        title = "Google Play Data Safety Summary",
                        subtitle = "0 bytes collected, 0 bytes shared, 0 third-party SDKs",
                        onReadInApp = { activeLegalDoc = LegalDocumentType.DATA_SAFETY },
                        onOpenLive = { openExternalPolicyUrl(context, PlayStoreDocuments.DATA_SAFETY_URL) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    LegalDocActionRow(
                        title = "Terms of Use & Notices",
                        subtitle = "Wellbeing disclaimer, trademarks & open-source repository",
                        onReadInApp = { activeLegalDoc = LegalDocumentType.TERMS_OF_USE },
                        onOpenLive = { openExternalPolicyUrl(context, PlayStoreDocuments.TERMS_OF_USE_URL) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { openExternalPolicyUrl(context, PlayStoreDocuments.SUPPORT_URL) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Support & FAQ")
                        }
                        OutlinedButton(
                            onClick = { showDeleteDataConfirm = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Delete Local Data",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAppPicker) {
        val existingPkgs = state.trackedApps.map { TrackedAppCatalog.canonicalPackage(it.packageName) }.toSet()
        val query = appPickerSearch.trim().lowercase()
        val candidates = state.installedCandidateApps
            .filter { TrackedAppCatalog.canonicalPackage(it.packageName) !in existingPkgs }
            .filter {
                query.isEmpty() ||
                    it.displayName.lowercase().contains(query) ||
                    it.packageName.lowercase().contains(query)
            }
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            title = { Text("Add Specific App") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = appPickerSearch,
                        onValueChange = { appPickerSearch = it },
                        placeholder = { Text("Search installed apps...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (candidates.isEmpty()) {
                        Text(
                            text = if (state.installedCandidateApps.isEmpty()) {
                                "Loading launchable apps..."
                            } else {
                                "No matching additional apps found."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                            items(candidates, key = { it.packageName }) { candidate ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onAddCustomApp(candidate)
                                            showAppPicker = false
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(candidate.accentHex).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = candidate.shortCode,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(candidate.accentHex)
                                        )
                                    }
                                    Column {
                                        Text(candidate.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            candidate.packageName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPicker = false }) {
                    Text("Close")
                }
            }
        )
    }

    editingEmojiForApp?.let { targetApp ->
        PerAppEmojiPickerDialog(
            app = targetApp,
            currentOverride = appearance.appSpecificSkins[targetApp.packageName],
            appearance = appearance,
            onSelectSkin = { chosen ->
                onSetAppSpecificSkin(targetApp.packageName, chosen)
                editingEmojiForApp = null
            },
            onDismiss = { editingEmojiForApp = null }
        )
    }

    pendingDisclosure?.let { kind ->
        ProminentDisclosureDialog(
            kind = kind,
            onConfirmContinue = {
                pendingDisclosure = null
                launchSettingsForDisclosure(context, kind)
            },
            onReadFullPolicy = {
                pendingDisclosure = null
                activeLegalDoc = LegalDocumentType.ACCESSIBILITY_DISCLOSURE
            },
            onDismiss = { pendingDisclosure = null }
        )
    }

    activeLegalDoc?.let { docType ->
        LegalDocumentDialog(
            documentType = docType,
            onOpenUrl = { url -> openExternalPolicyUrl(context, url) },
            onDismiss = { activeLegalDoc = null }
        )
    }

    if (showDeleteDataConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteDataConfirm = false },
            title = { Text("Delete All Local Data?") },
            text = {
                Text(
                    "This permanently erases all locally stored reel counts, screen-time history, and daily comparison stats on this device."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearData()
                        showDeleteDataConfirm = false
                        Toast.makeText(context, "All local statistics deleted.", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDataConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LegalDocActionRow(
    title: String,
    subtitle: String,
    onReadInApp: () -> Unit,
    onOpenLive: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onReadInApp() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onReadInApp) {
                Text("Read", style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = onOpenLive) {
                Text("Live URL", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
            }
        }
    }
}

@Composable
private fun PermissionCheckRow(
    title: String,
    subtitle: String,
    isReady: Boolean,
    actionText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isReady) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isReady) {
            OutlinedButton(onClick = onClick) {
                Text(actionText, style = MaterialTheme.typography.labelMedium)
            }
        } else {
            Button(onClick = onClick) {
                Text(actionText, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TickRadioButton(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) EmeraldAccent else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (selected) EmeraldAccent else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Tracked",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun PerAppEmojiPickerDialog(
    app: TrackedApp,
    currentOverride: WatcherSkinId?,
    appearance: WatcherAppearancePrefs,
    onSelectSkin: (WatcherSkinId?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember(currentOverride) {
        mutableStateOf(
            currentOverride?.category
                ?: WatcherSkinId.socialLogoForPackage(app.packageName)?.category
                ?: appearance.skinId.category
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${app.displayName} Emoji") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                SegmentedFilterRow(
                    options = WatcherSkinCategory.entries.map { it.label },
                    selectedIndex = WatcherSkinCategory.entries.indexOf(selectedCategory),
                    onSelect = { idx -> selectedCategory = WatcherSkinCategory.entries[idx] },
                    modifier = Modifier.fillMaxWidth(),
                    scrollable = true
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WatcherSkinId.byCategory(selectedCategory).forEach { skin ->
                        val isSelected = currentOverride == skin
                        Surface(
                            modifier = Modifier.clickable { onSelectSkin(skin) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                EmeraldAccent.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) EmeraldAccent else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                WatcherEmoji(
                                    skinId = skin,
                                    expression = WatcherExpression.WATCHING,
                                    avatarConfig = appearance.avatarConfig,
                                    optimized = true,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = skin.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (currentOverride != null) {
                TextButton(onClick = { onSelectSkin(null) }) {
                    Text("Use Auto / Default")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun GoalSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = EmeraldAccent
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = EmeraldAccent,
                activeTrackColor = EmeraldAccent
            )
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
