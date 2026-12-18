package com.cutofflock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cutofflock.app.data.CutoffPrefsKeys
import com.cutofflock.app.data.CutoffUserState
import com.cutofflock.app.model.distractingAppOptions
import com.cutofflock.app.ui.components.ToggleSettingCard
import com.cutofflock.app.ui.theme.EmeraldSuccess
import com.cutofflock.app.util.PermissionHelper

@Composable
fun BlockScreen(
    state: CutoffUserState,
    onAcceptDisclosure: () -> Unit,
    onToggleShortFeed: (androidx.datastore.preferences.core.Preferences.Key<Boolean>, Boolean) -> Unit,
    onToggleFullApp: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var serviceEnabled by remember { mutableStateOf(PermissionHelper.isAccessibilityEnabled(context)) }
    var showDisclosureDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                serviceEnabled = PermissionHelper.isAccessibilityEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Distraction Shield", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Sirf Shorts / Reels / Spotlight block karo — lectures aur DMs chalte rahenge.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Accessibility Service Status Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (serviceEnabled) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (serviceEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (serviceEnabled) EmeraldSuccess else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (serviceEnabled) "Blocker Active" else "Accessibility Permission Needed",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (serviceEnabled)
                        "CutoffLock ab Shorts, Reels aur chosen blocked apps ko automatically back karega."
                    else
                        "Reels/Shorts detect karne ke liye ek baar Accessibility disclosure accept karke switch ON karein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!serviceEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showDisclosureDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Enable Blocker")
                    }
                }
            }
        }

        Text("Short-Form Feed Blockers", style = MaterialTheme.typography.titleLarge)

        ToggleSettingCard(
            title = "YouTube Shorts",
            subtitle = "Lectures & Search on, Shorts feed blocked",
            checked = state.blockYtShorts,
            onCheckedChange = { onToggleShortFeed(CutoffPrefsKeys.BLOCK_YT_SHORTS, it) }
        )
        ToggleSettingCard(
            title = "Instagram Reels",
            subtitle = "DMs on, Reels tab blocked",
            checked = state.blockIgReels,
            onCheckedChange = { onToggleShortFeed(CutoffPrefsKeys.BLOCK_IG_REELS, it) }
        )
        ToggleSettingCard(
            title = "Snapchat Spotlight",
            subtitle = "Chats on, Spotlight feed blocked",
            checked = state.blockSnapSpotlight,
            onCheckedChange = { onToggleShortFeed(CutoffPrefsKeys.BLOCK_SNAP_SPOTLIGHT, it) }
        )
        ToggleSettingCard(
            title = "Facebook Reels",
            subtitle = "Reels container auto-closed",
            checked = state.blockFbReels,
            onCheckedChange = { onToggleShortFeed(CutoffPrefsKeys.BLOCK_FB_REELS, it) }
        )

        Spacer(Modifier.height(4.dp))
        Text("Full App Block", style = MaterialTheme.typography.titleLarge)

        distractingAppOptions.forEach { app ->
            ToggleSettingCard(
                title = app.label,
                subtitle = app.category,
                checked = app.packageName in state.blockedFullApps,
                onCheckedChange = { onToggleFullApp(app.packageName, it) }
            )
        }
    }

    // Play-compliant Prominent Disclosure Modal (MUST appear before opening Android Accessibility Settings)
    if (showDisclosureDialog) {
        AlertDialog(
            onDismissRequest = { showDisclosureDialog = false },
            icon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
            title = { Text("Accessibility Service Disclosure") },
            text = {
                Text(
                    "CutoffLock uses Android's AccessibilityService API to detect when you open " +
                        "YouTube Shorts, Instagram Reels, Snapchat Spotlight, Facebook Reels, or apps you " +
                        "explicitly choose to block, and performs the Back action automatically.\n\n" +
                        "• We do NOT read messages, passwords, or keystrokes.\n" +
                        "• No screen content leaves your device or is stored on any server.\n" +
                        "• You can disable this permission anytime in Android Settings."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showDisclosureDialog = false
                    onAcceptDisclosure()
                    PermissionHelper.openAccessibilitySettings(context)
                }) {
                    Text("Accept & Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisclosureDialog = false }) {
                    Text("Decline")
                }
            }
        )
    }
}
