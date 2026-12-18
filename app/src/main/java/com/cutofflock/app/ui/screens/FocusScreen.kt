package com.cutofflock.app.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cutofflock.app.data.CutoffUserState
import com.cutofflock.app.model.daysUntil
import com.cutofflock.app.service.FocusTimerService
import com.cutofflock.app.service.LiveTimerState
import com.cutofflock.app.ui.components.CircularCountdownRing
import com.cutofflock.app.ui.components.ToggleSettingCard

@Composable
fun FocusScreen(
    state: CutoffUserState,
    timer: LiveTimerState,
    onSelectSubject: (String) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onOpenPassSheet: () -> Unit
) {
    val context = LocalContext.current
    var pickedMinutes by remember { mutableIntStateOf(50) }
    val presets = listOf(25, 50, 90, 120)
    val leftDays = daysUntil(state.examDateIso)
    val goalProgress = (state.todayFocusMinutes.toFloat() / state.dailyTargetMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Exam Countdown Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = state.examType.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Exam date: ${state.examDateIso}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                    Text(
                        text = "$leftDays days",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { goalProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Aaj ka focus: ${state.todayFocusMinutes} / ${state.dailyTargetMinutes} min  •  Streak: ${state.streakDays}d",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Main Countdown Ring
        val displaySecs = if (timer.isRunning) timer.remainingSeconds else pickedMinutes * 60
        val ringProgress = if (timer.isRunning) {
            timer.remainingSeconds.toFloat() / timer.totalSeconds.coerceAtLeast(1)
        } else 1f
        val ringSubtitle = when {
            timer.isRunning && timer.isStrictLocked -> "STRICT LOCK • ${timer.label}"
            timer.isRunning && timer.isPaused -> "PAUSED • ${timer.label}"
            timer.isRunning -> timer.label
            else -> state.selectedSubject
        }

        CircularCountdownRing(
            progress = ringProgress,
            timeText = FocusTimerService.formatSeconds(displaySecs),
            subtitle = ringSubtitle
        )

        Spacer(Modifier.height(20.dp))

        // Duration presets (disabled while timer running)
        if (!timer.isRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                presets.forEach { min ->
                    FilterChip(
                        selected = pickedMinutes == min,
                        onClick = { pickedMinutes = min },
                        label = { Text("${min}m") }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Subject tags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.examType.subjects.forEach { subject ->
                    FilterChip(
                        selected = state.selectedSubject == subject,
                        onClick = { onSelectSubject(subject) },
                        label = { Text(subject) }
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Primary Actions
        if (!timer.isRunning) {
            Button(
                onClick = {
                    FocusTimerService.start(
                        context = context,
                        label = state.selectedSubject,
                        strictLocked = state.strictModeEnabled,
                        sectionMinutes = listOf(pickedMinutes),
                        sectionTitles = listOf(state.selectedSubject)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(if (state.strictModeEnabled) Icons.Rounded.Lock else Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.strictModeEnabled) "Start Strict Focus (${pickedMinutes}m)"
                    else "Start Focus (${pickedMinutes}m)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else if (timer.isStrictLocked) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Strict Lock active hai — timer khatam hone se pehle stop ya pause nahi hoga.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { FocusTimerService.pauseOrResume(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (timer.isPaused) "Resume" else "Pause")
                }
                OutlinedButton(
                    onClick = { FocusTimerService.stop(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Stop, null)
                    Spacer(Modifier.width(6.dp))
                    Text("End & Save")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        ToggleSettingCard(
            title = "Strict Lock Mode",
            subtitle = "On rakhne par session beech mein cancel nahi hoga",
            checked = state.strictModeEnabled,
            onCheckedChange = onToggleStrictMode
        )

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onOpenPassSheet,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Zero Ads • See CutoffLock Pass (₹15 / ₹29 / ₹199)")
        }
    }
}
