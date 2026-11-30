package com.reelcounter.app.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reelcounter.app.platform.tracking.PermissionHelper
import com.reelcounter.app.ui.ReelCounterUiState
import com.reelcounter.app.ui.components.CleanCard
import com.reelcounter.app.ui.theme.EmeraldAccent
import com.reelcounter.app.widget.ReelCounterWidgetProvider

@Composable
fun SetupScreen(
    state: ReelCounterUiState,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current
    val perms = state.permissionStatus

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshStatus()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Setup Counter",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${perms.completedCount} of 4 permissions enabled • Zero internet access, <1% battery",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SetupStepCard(
                stepLabel = "STEP 1 • SCREEN TIME & APP OPENS",
                title = "Usage Access",
                description = "Detects every social media app launch and reconciles daily screen time accurately without polling.",
                isReady = perms.usageStatsGranted,
                buttonText = if (perms.usageStatsGranted) "Enabled" else "Grant Usage Access",
                onAction = { context.startActivity(PermissionHelper.usageAccessIntent()) }
            )
        }

        item {
            SetupStepCard(
                stepLabel = "STEP 2 • REEL & SHORT VIDEO COUNTER",
                title = "Accessibility Counter",
                description = "Counts Reels, YouTube Shorts, and TikTok swipes in real time and powers the Dynamic Island trigger. Sleeps completely when screen turns off.",
                isReady = perms.accessibilityEnabled,
                buttonText = if (perms.accessibilityEnabled) "Enabled" else "Enable Accessibility",
                onAction = { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
            )
        }

        item {
            SetupStepCard(
                stepLabel = "STEP 3 • DYNAMIC ISLAND PILL",
                title = "Display Over Other Apps",
                description = "Shows the minimal floating pill near the camera cutout with live MM:SS timer and reel count while a social app is open.",
                isReady = perms.overlayGranted,
                buttonText = if (perms.overlayGranted) "Enabled" else "Allow Overlay",
                onAction = { context.startActivity(PermissionHelper.overlayPermissionIntent(context)) }
            )
        }

        item {
            SetupStepCard(
                stepLabel = "STEP 4 • DOOMSCROLL ALERTS",
                title = "Notifications",
                description = "Supports binge warnings, daily cap alerts, and daily comparison summaries (e.g. 15% less than yesterday).",
                isReady = perms.notificationsGranted,
                buttonText = if (perms.notificationsGranted) "Enabled" else "Allow Notifications",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !perms.notificationsGranted) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startActivity(PermissionHelper.appNotificationSettingsIntent(context))
                    }
                }
            )
        }

        item {
            CleanCard {
                Text(
                    text = "STEP 5 • HOME SCREEN WIDGET",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pin ReelCounter Widget",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "See today's total social screen time, reels watched, app opens, and top apps right on your home screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val requested = ReelCounterWidgetProvider.requestPinWidget(context)
                        if (!requested) {
                            Toast.makeText(
                                context,
                                "Long-press your Home Screen -> Widgets -> ReelCounter to add.",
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
}

@Composable
private fun SetupStepCard(
    stepLabel: String,
    title: String,
    description: String,
    isReady: Boolean,
    buttonText: String,
    onAction: () -> Unit
) {
    CleanCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isReady) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (isReady) {
            OutlinedButton(onClick = onAction) {
                Text(buttonText)
            }
        } else {
            Button(onClick = onAction) {
                Text(buttonText)
            }
        }
    }
}
