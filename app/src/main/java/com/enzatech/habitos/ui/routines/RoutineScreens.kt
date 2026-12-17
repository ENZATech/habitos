package com.enzatech.habitos.ui.routines

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.enzatech.habitos.data.db.RoutineEntity
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.data.db.RoutineWithSteps
import kotlinx.coroutines.delay

@Composable
fun RoutinesScreen(
    routines: List<RoutineWithSteps>, onNew: () -> Unit, onTemplate: (RoutineWithSteps) -> Unit, onEdit: (RoutineWithSteps) -> Unit,
    onRun: (RoutineWithSteps) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Routines", style = MaterialTheme.typography.headlineMedium)
        if (routines.isEmpty()) {
            Text("Build a simple routine from small steps.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onNew() }) { Text("New routine") }
                OutlinedButton(onClick = { onTemplate(RoutineWithSteps(RoutineEntity(name = "Morning", daysMask = 0b00011111), listOf("Drink water", "Wash up", "Breakfast", "Plan the day").mapIndexed { i, title -> RoutineStepEntity(routineId = 0, title = title, durationMin = 5, sortOrder = i) })) }) { Text("Morning template") }
                OutlinedButton(onClick = { onTemplate(RoutineWithSteps(RoutineEntity(name = "Night", daysMask = 0b01111100), listOf("Pack bag", "Phone on charger", "Brush teeth").mapIndexed { i, title -> RoutineStepEntity(routineId = 0, title = title, durationMin = 5, sortOrder = i) })) }) { Text("Night template") }
            }
        } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(routines, key = { it.routine.id }) { item ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(item.routine.name, style = MaterialTheme.typography.titleLarge)
                        item.routine.areaId?.let { id -> Text(areaName(id), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text("${weekdays(item.routine.daysMask)} · ${item.steps.size} steps · ${item.steps.sumOf { it.durationMin }} min", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { onEdit(item) }) { Text("Edit") }
                            Button(onClick = { onRun(item) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Run") }
                        }
                    }
                }
            }
        }
        Button(onClick = onNew, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("New routine") }
    }
}

private fun weekdays(mask: Int): String = listOf("M", "T", "W", "T", "F", "S", "S").mapIndexedNotNull { i, day -> day.takeIf { mask and (1 shl i) != 0 } }.joinToString(" ")

@Composable
fun RoutineEditor(initial: RoutineWithSteps?, onDismiss: () -> Unit, onSave: (RoutineEntity, List<RoutineStepEntity>) -> Unit) {
    var name by remember(initial?.routine?.id) { mutableStateOf(initial?.routine?.name.orEmpty()) }
    var daysMask by remember(initial?.routine?.id) { mutableIntStateOf(initial?.routine?.daysMask ?: 0b00011111) }
    var startText by remember(initial?.routine?.id) { mutableStateOf(initial?.routine?.startMinute?.let { "%02d:%02d".format(it / 60, it % 60) }.orEmpty()) }
    var essential by remember(initial?.routine?.id) { mutableStateOf(initial?.routine?.isEssential ?: false) }
    var areaId by remember(initial?.routine?.id) { mutableStateOf(initial?.routine?.areaId) }
    var steps by remember(initial?.routine?.id) { mutableStateOf(initial?.steps ?: emptyList()) }
    var stepTitle by remember { mutableStateOf("") }
    var stepMinutes by remember { mutableStateOf("5") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) "New routine" else "Edit routine") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
            LazyRow { items((0..6).toList()) { day -> FilterChip(daysMask and (1 shl day) != 0, { daysMask = daysMask xor (1 shl day) }, label = { Text(listOf("M","T","W","T","F","S","S")[day]) }) } }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items((1L..6L).toList()) { id -> FilterChip(areaId == id, { areaId = if (areaId == id) null else id }, label = { Text(areaName(id)) }) } }
            OutlinedTextField(startText, { startText = it }, label = { Text("Start time HH:mm (optional)") }, singleLine = true)
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(essential, { essential = it }); Text("Essential") }
            steps.forEachIndexed { index, step -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${step.title} · ${step.durationMin} min", Modifier.weight(1f))
                TextButton(onClick = { if (index > 0) steps = steps.toMutableList().also { val prev = it[index - 1]; it[index - 1] = it[index].copy(sortOrder = index - 1); it[index] = prev.copy(sortOrder = index) } }) { Text("↑") }
                TextButton(onClick = { if (index < steps.lastIndex) steps = steps.toMutableList().also { val next = it[index + 1]; it[index + 1] = it[index].copy(sortOrder = index + 1); it[index] = next.copy(sortOrder = index) } }) { Text("↓") }
                TextButton(onClick = { steps = steps.filterIndexed { i, _ -> i != index } }) { Text("Remove") }
            } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(stepTitle, { stepTitle = it }, Modifier.weight(1f), label = { Text("Step") }, singleLine = true)
                OutlinedTextField(stepMinutes, { stepMinutes = it.filter(Char::isDigit).take(2) }, Modifier.width(76.dp), label = { Text("Min") }, singleLine = true)
                TextButton(onClick = { if (stepTitle.isNotBlank()) { steps = steps + RoutineStepEntity(routineId = initial?.routine?.id ?: 0, title = stepTitle.trim(), durationMin = stepMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 5, sortOrder = steps.size); stepTitle = "" } }) { Text("Add") }
            }
        }
    }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
        val parts = startText.split(":")
        val start = if (parts.size == 2) parts[0].toIntOrNull()?.takeIf { it in 0..23 }?.let { it * 60 + (parts[1].toIntOrNull()?.takeIf { m -> m in 0..59 } ?: 0) } else null
        val routine = (initial?.routine ?: RoutineEntity(name = name.trim())).copy(name = name.trim(), areaId = areaId, daysMask = daysMask, startMinute = start, isEssential = essential)
        onSave(routine, steps.mapIndexed { index, step -> step.copy(sortOrder = index) })
    }) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private fun areaName(id: Long): String = listOf("Study", "Health", "Social", "Chores", "Rest", "Fun").getOrElse((id - 1).toInt()) { "Area" }

@Composable
fun RoutineRunScreen(item: RoutineWithSteps, completedIds: Set<Long>, currentStepStartedAt: Long, onDoneStep: () -> Unit, onSkip: () -> Unit, onBack: () -> Unit, onFinish: () -> Unit) {
    val steps = item.steps.sortedBy { it.sortOrder }
    val current = steps.firstOrNull { it.id !in completedIds }
    if (current == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Routine complete", style = MaterialTheme.typography.headlineMedium)
            Text("You finished ${item.routine.name}.")
            Button(onClick = onFinish) { Text("Done") }
        }
    } else {
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        val track = MaterialTheme.colorScheme.outline
        val primary = MaterialTheme.colorScheme.primary
        LaunchedEffect(current.id) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
        val total = current.durationMin * 60_000L
        val left = (total - (now - currentStepStartedAt)).coerceIn(0, total)
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(item.routine.name, color = MaterialTheme.colorScheme.primary)
            Text(current.title, style = MaterialTheme.typography.headlineMedium)
            Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    drawArc(track, -90f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(12.dp.toPx()))
                    drawArc(primary, -90f, 360f * (left.toFloat() / total.coerceAtLeast(1)), false, style = androidx.compose.ui.graphics.drawscope.Stroke(12.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                Text("%02d:%02d".format(left / 60_000, left / 1_000 % 60), style = MaterialTheme.typography.displayMedium)
            }
            Text("Step ${completedIds.size + 1} of ${steps.size}")
            Button(onClick = onDoneStep, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Done step") }
            Row { TextButton(onClick = onBack) { Text("Back") }; TextButton(onClick = onSkip) { Text("Skip") } }
        }
    }
}
