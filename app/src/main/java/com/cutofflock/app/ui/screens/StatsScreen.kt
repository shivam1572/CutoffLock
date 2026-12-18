package com.cutofflock.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cutofflock.app.data.CutoffUserState
import com.cutofflock.app.model.ExamType
import com.cutofflock.app.ui.components.ToggleSettingCard
import java.time.LocalDate

@Composable
fun StatsScreen(
    state: CutoffUserState,
    onToggleAmoled: (Boolean) -> Unit,
    onUpdateExam: (ExamType, String, Int) -> Unit,
    onOpenPassSheet: () -> Unit
) {
    val weekData = state.last7DaysMinutes()
    val maxMins = (weekData.maxOfOrNull { it.second } ?: 60).coerceAtLeast(60)
    var showExamDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Stats & Settings", style = MaterialTheme.typography.headlineMedium)

        // Summary KPI Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatKpiCard("Today", "${state.todayFocusMinutes}m", Modifier.weight(1f))
            StatKpiCard("Streak", "${state.streakDays}d", Modifier.weight(1f))
            StatKpiCard("Sessions", "${state.totalSessionsCompleted}", Modifier.weight(1f))
        }

        // 7-Day Bar Chart (Compose Canvas)
        val primaryBar = MaterialTheme.colorScheme.primary
        val emptyBar = MaterialTheme.colorScheme.surfaceVariant
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Last 7 Days Focus (Minutes)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(14.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val slotWidth = size.width / weekData.size
                    val barWidth = slotWidth * 0.56f
                    weekData.forEachIndexed { i, (_, mins) ->
                        val left = i * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = emptyBar,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        val h = (mins.toFloat() / maxMins) * size.height
                        if (h > 2f) {
                            drawRoundRect(
                                color = primaryBar,
                                topLeft = Offset(left, size.height - h),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    weekData.forEach { (label, mins) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${mins}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Settings Cards
        ToggleSettingCard(
            title = "AMOLED Black Mode",
            subtitle = "Battery bachane aur eyes ke liye pure black UI",
            checked = state.amoledDarkMode,
            onCheckedChange = onToggleAmoled
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Target Exam: ${state.examType.displayName}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Date: ${state.examDateIso} • Goal: ${state.dailyTargetMinutes} min/day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { showExamDialog = true }) {
                    Text("Edit")
                }
            }
        }

        OutlinedButton(
            onClick = onOpenPassSheet,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Preview CutoffLock Pass Plans (₹15 / ₹29 / ₹199)")
        }
    }

    if (showExamDialog) {
        var pickedExam by remember { mutableStateOf(state.examType) }
        var dateInput by remember { mutableStateOf(state.examDateIso) }
        var targetInput by remember { mutableStateOf(state.dailyTargetMinutes.toString()) }

        AlertDialog(
            onDismissRequest = { showExamDialog = false },
            title = { Text("Exam & Daily Target") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(ExamType.NEET_UG, ExamType.JEE_MAIN, ExamType.SSC_CGL).forEach { e ->
                            FilterChip(
                                selected = pickedExam == e,
                                onClick = {
                                    pickedExam = e
                                    dateInput = e.defaultExamDate.toString()
                                },
                                label = { Text(e.shortCode) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(ExamType.SBI_PO, ExamType.OTHER).forEach { e ->
                            FilterChip(
                                selected = pickedExam == e,
                                onClick = {
                                    pickedExam = e
                                    dateInput = e.defaultExamDate.toString()
                                },
                                label = { Text(e.shortCode) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        label = { Text("Exam Date (YYYY-MM-DD)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it.filter(Char::isDigit) },
                        label = { Text("Daily Target (Minutes)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val safeDate = runCatching { LocalDate.parse(dateInput).toString() }.getOrElse { state.examDateIso }
                    val safeTarget = targetInput.toIntOrNull() ?: pickedExam.defaultTargetMinutes
                    onUpdateExam(pickedExam, safeDate, safeTarget)
                    showExamDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showExamDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatKpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
