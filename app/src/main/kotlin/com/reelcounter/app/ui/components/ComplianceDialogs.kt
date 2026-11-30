package com.reelcounter.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelcounter.app.domain.compliance.LegalDocument
import com.reelcounter.app.domain.compliance.LegalDocumentType
import com.reelcounter.app.domain.compliance.PlayStoreDocuments
import com.reelcounter.app.domain.compliance.ProminentDisclosureKind
import com.reelcounter.app.platform.tracking.PermissionHelper
import com.reelcounter.app.ui.theme.EmeraldAccent

fun launchSettingsForDisclosure(context: Context, kind: ProminentDisclosureKind) {
    val intent = when (kind) {
        ProminentDisclosureKind.ACCESSIBILITY -> PermissionHelper.accessibilitySettingsIntent()
        ProminentDisclosureKind.USAGE_STATS -> PermissionHelper.usageAccessIntent()
        ProminentDisclosureKind.OVERLAY -> PermissionHelper.overlayPermissionIntent(context)
    }
    context.startActivity(intent)
}

fun openExternalPolicyUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Throwable) {
        Toast.makeText(
            context,
            "No browser app found to open link. You can read the full policy inside the app.",
            Toast.LENGTH_LONG
        ).show()
    }
}

/**
 * Mandatory Google Play Prominent Disclosure dialog shown BEFORE routing users to
 * Android Accessibility Settings, Usage Access Settings, or Overlay Settings.
 */
@Composable
fun ProminentDisclosureDialog(
    kind: ProminentDisclosureKind,
    onConfirmContinue: () -> Unit,
    onReadFullPolicy: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = kind.badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldAccent
                )
                Text(
                    text = kind.title,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = kind.summary,
                    style = MaterialTheme.typography.bodyMedium
                )
                kind.bulletPoints.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldAccent.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = kind.neverCollected,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                TextButton(onClick = onReadFullPolicy) {
                    Text("Read Full Disclosure & Privacy Policy")
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirmContinue) {
                Text(kind.confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now")
            }
        }
    )
}

@Composable
fun LegalDocumentDialog(
    documentType: LegalDocumentType,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val doc: LegalDocument = PlayStoreDocuments.getDocument(documentType)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Effective ${doc.effectiveDate} · v${PlayStoreDocuments.VERSION_LABEL}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                doc.sections.forEachIndexed { idx, section ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onOpenUrl(doc.liveUrl) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Live Web Link")
                    }
                    OutlinedButton(
                        onClick = { onOpenUrl(doc.gitHubMirrorUrl) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("GitHub Doc")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
