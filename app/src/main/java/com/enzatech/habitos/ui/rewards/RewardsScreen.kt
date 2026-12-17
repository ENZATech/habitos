package com.enzatech.habitos.ui.rewards

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.data.prefs.UserStats
import com.enzatech.habitos.domain.XpCalculator

@Composable
fun RewardsScreen(stats: UserStats, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    val level = XpCalculator.level(stats.xp)
    val withinLevel = stats.xp % 200
    val achievements = listOf(
        "first_task" to "First task",
        "three_focus_sessions" to "3 focus sessions",
        "seven_day_streak" to "7-day streak",
        "first_routine" to "First routine finished",
        "twenty_tasks" to "20 tasks done",
    )
    LazyColumn(modifier.fillMaxSize().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Your progress", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("Level $level", style = MaterialTheme.typography.titleLarge)
                    Text("${stats.xp} XP", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { withinLevel / 200f }, Modifier.fillMaxWidth().height(6.dp), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    Text("${stats.streak} day streak · ${stats.freezeTokens} freeze tokens", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Last 7 days", style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                val today = java.time.LocalDate.now().toEpochDay()
                (6 downTo 0).forEach { ago ->
                    val success = today - ago in stats.successfulEpochDays
                    Column {
                        Text(listOf("M", "T", "W", "T", "F", "S", "S")[java.time.LocalDate.now().minusDays(ago.toLong()).dayOfWeek.value - 1], color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (success) "●" else "○", color = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                    }
                }
            }
            Text("Achievements", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onSettings) { Text("Settings") }
        }
        items(achievements.size) { index ->
            val (key, label) = achievements[index]
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label)
                    Text(if (key in stats.achievements) "Earned" else "In progress", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
