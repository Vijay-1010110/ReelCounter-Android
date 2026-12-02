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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.reelcounter.app.domain.compliance.LegalDocumentType
import com.reelcounter.app.domain.compliance.PlayStoreDocuments
import com.reelcounter.app.domain.compliance.ProminentDisclosureKind
import com.reelcounter.app.platform.tracking.PermissionHelper
import com.reelcounter.app.ui.ReelCounterUiState
import com.reelcounter.app.ui.components.CleanCard
import com.reelcounter.app.ui.components.LegalDocumentDialog
import com.reelcounter.app.ui.components.ProminentDisclosureDialog
import com.reelcounter.app.ui.components.launchSettingsForDisclosure
import com.reelcounter.app.ui.components.openExternalPolicyUrl
import com.reelcounter.app.ui.theme.EmeraldAccent
import com.reelcounter.app.widget.ReelCounterWidgetProvider

@Composable
fun SetupScreen(
    state: ReelCounterUiState,
    onRefreshStatus: () -> Unit
) {
    val context = LocalContext.current
    val perms = state.permissionStatus
    var pendingDisclosure by remember { mutableStateOf<ProminentDisclosureKind?>(null) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }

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
                onAction = {
                    if (perms.usageStatsGranted) {
                        context.startActivity(PermissionHelper.usageAccessIntent())
                    } else {
                        pendingDisclosure = ProminentDisclosureKind.USAGE_STATS
                    }
                }
            )
        }

        item {
            SetupStepCard(
                stepLabel = "STEP 2 • REEL & SHORT VIDEO COUNTER",
                title = "Accessibility Counter",
                description = "Counts Reels, YouTube Shorts, and TikTok swipes in real time and powers the Dynamic Island trigger. Sleeps completely when screen turns off.",
                isReady = perms.accessibilityEnabled,
                buttonText = if (perms.accessibilityEnabled) "Enabled" else "Enable Accessibility",
                onAction = {
                    if (perms.accessibilityEnabled) {
                        context.startActivity(PermissionHelper.accessibilitySettingsIntent())
                    } else {
                        pendingDisclosure = ProminentDisclosureKind.ACCESSIBILITY
                    }
                }
            )
        }

        item {
            SetupStepCard(
                stepLabel = "STEP 3 • DYNAMIC ISLAND PILL",
                title = "Display Over Other Apps",
                description = "Shows the minimal floating pill near the camera cutout with live MM:SS timer and reel count while a social app is open.",
                isReady = perms.overlayGranted,
                buttonText = if (perms.overlayGranted) "Enabled" else "Allow Overlay",
                onAction = {
                    if (perms.overlayGranted) {
                        context.startActivity(PermissionHelper.overlayPermissionIntent(context))
                    } else {
                        pendingDisclosure = ProminentDisclosureKind.OVERLAY
                    }
                }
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
            SetupStepCard(
                stepLabel = "STEP 5 • KEEP ACTIVE OVERNIGHT",
                title = "Unrestricted Battery & Auto-Start",
                description = "Prevents Vivo/Xiaomi/Samsung battery managers from stopping the Accessibility counter after sleep or next day.",
                isReady = perms.batteryUnrestricted,
                buttonText = if (perms.batteryUnrestricted) "Unrestricted" else "Allow Unrestricted",
                onAction = {
                    context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent(context))
                }
            )
        }

        item {
            CleanCard {
                Text(
                    text = "STEP 6 • HOME SCREEN WIDGET",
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

        item {
            CleanCard {
                Text(
                    text = "PRIVACY & PERMISSION DISCLOSURES",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "100% On-Device Privacy",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ReelCounter declares no INTERNET permission. All Accessibility and Usage stats are processed strictly on-device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY }) {
                        Text("Privacy Policy")
                    }
                    TextButton(onClick = { activeLegalDoc = LegalDocumentType.ACCESSIBILITY_DISCLOSURE }) {
                        Text("API Disclosure")
                    }
                    TextButton(onClick = { openExternalPolicyUrl(context, PlayStoreDocuments.PRIVACY_POLICY_URL) }) {
                        Text("Live Link")
                    }
                }
            }
        }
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
