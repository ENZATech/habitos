package com.enzatech.habitos.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.data.prefs.AppSettings

@Composable
fun SettingsScreen(
    settings: AppSettings,
    notificationsAllowed: Boolean,
    exactAlarmsAllowed: Boolean,
    batteryOptimized: Boolean,
    onTheme: (String) -> Unit,
    onAccent: (String) -> Unit,
    onBuffer: (Float) -> Unit,
    onReminderLead: (Int) -> Unit,
    onNotifications: () -> Unit,
    onExactAlarm: () -> Unit,
    onBatterySettings: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize().padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            TextButton(onClick = onBack) { Text("Back to rewards") }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text("Make HabitOS feel comfortable for you.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Theme", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("SYSTEM", "LIGHT", "DARK").forEach { FilterChip(settings.themeMode == it, { onTheme(it) }, label = { Text(it.lowercase().replaceFirstChar(Char::uppercase)) }) } }
                    Text("Accent", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf("INDIGO", "TEAL", "ROSE", "AMBER", "SAGE", "SLATE").forEach { key -> FilterChip(settings.accentKey == key, { onAccent(key) }, label = { Text(key.lowercase().replaceFirstChar(Char::uppercase)) }) } }
                    Text("Time buffer · ${"%.2f".format(settings.bufferMultiplier)}×", style = MaterialTheme.typography.titleMedium)
                    Slider(value = settings.bufferMultiplier, onValueChange = onBuffer, valueRange = 1f..2f, steps = 3)
                    Text("Default reminder lead", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf(0, 5, 10, 15, 30).forEach { lead -> FilterChip(settings.reminderLeadMin == lead, { onReminderLead(lead) }, label = { Text("$lead min") }) } }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reliable reminders", style = MaterialTheme.typography.titleLarge)
                    StatusRow("Notifications", notificationsAllowed, onNotifications)
                    StatusRow("Exact alarms", exactAlarmsAllowed, onExactAlarm)
                    StatusRow("Battery optimization", !batteryOptimized, onBatterySettings)
                    Text("Xiaomi, Redmi, Oppo, Vivo and some other phones also need Autostart turned on and battery set to No restrictions for HabitOS. Find both in the system settings for this app.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = onExport) { Text("Export JSON") }; OutlinedButton(onClick = onImport) { Text("Import JSON") } }
                    Text("About HabitOS", style = MaterialTheme.typography.titleMedium)
                    Text("Version 1.0 · Your data never leaves your phone.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable private fun StatusRow(label: String, ready: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("$label · ${if (ready) "Allowed" else "Needs attention"}")
        TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (ready) "Settings" else "Allow") }
    }
}
