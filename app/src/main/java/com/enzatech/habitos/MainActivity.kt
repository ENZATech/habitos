package com.enzatech.habitos

import android.os.Bundle
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.enableEdgeToEdge
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enzatech.habitos.data.db.TaskDao
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.FocusDao
import com.enzatech.habitos.data.db.FocusSessionEntity
import com.enzatech.habitos.data.db.FocusStatus
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.db.RoutineDao
import com.enzatech.habitos.data.db.RoutineEntity
import com.enzatech.habitos.data.db.RoutineLogEntity
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.data.db.RoutineWithSteps
import com.enzatech.habitos.ui.routines.RoutineEditor
import com.enzatech.habitos.ui.routines.RoutinesScreen
import com.enzatech.habitos.ui.routines.RoutineRunScreen
import com.enzatech.habitos.ui.rewards.RewardsScreen
import com.enzatech.habitos.ui.settings.SettingsScreen
import com.enzatech.habitos.data.db.AppDatabase
import androidx.room.withTransaction
import com.enzatech.habitos.data.backup.BackupSnapshot
import com.enzatech.habitos.data.prefs.AppSettings
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.data.prefs.StatsStore
import com.enzatech.habitos.domain.StreakCalculator
import com.enzatech.habitos.domain.StreakState
import com.enzatech.habitos.domain.XpCalculator
import com.enzatech.habitos.domain.selectBadDayTasks
import com.enzatech.habitos.notifications.ReminderScheduler
import com.enzatech.habitos.ui.theme.HabitOSTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.Context
import android.provider.Settings
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Ink = Color(0xFF232733)
private val Indigo = Color(0xFF4F5FC9)
private val Canvas = Color(0xFFF6F4EF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HabitOSApp
        val dao = app.container.database.taskDao()
        setContent {
            val vm: HabitsViewModel = viewModel(factory = HabitsViewModel.factory(dao, app.container.database.focusDao(), app.container.settingsStore, app.container.database.routineDao(), app.container.reminderScheduler, app.container.statsStore, app.container.database))
            val appearance by app.container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val darkTheme = when (appearance.themeMode) { "DARK" -> true; "LIGHT" -> false; else -> androidx.compose.foundation.isSystemInDarkTheme() }
            HabitOSTheme(darkTheme = darkTheme, accentKey = appearance.accentKey) { HabitRoot(vm, app) }
        }
    }
}

data class RoutineRunState(val routine: RoutineWithSteps, val completedIds: Set<Long>, val startedAtMillis: Long)

class HabitsViewModel(private val dao: TaskDao, private val focusDao: FocusDao, private val settingsStore: SettingsStore, private val routineDao: RoutineDao, private val reminderScheduler: ReminderScheduler, private val statsStore: StatsStore, private val database: AppDatabase) : ViewModel() {
    val selectedDay = MutableStateFlow(LocalDate.now())
    private val today = LocalDate.now().toEpochDay()
    val inbox = dao.inbox().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = selectedDay.flatMapLatest { dao.forDate(it.toEpochDay()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allPlanned = dao.allPlanned().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activeFocus = focusDao.active().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val tab = MutableStateFlow("Today")
    val bufferMultiplier = settingsStore.settings.map { it.bufferMultiplier }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.5f)
    val reminderPermissionAsked = settingsStore.settings.map { it.reminderPermissionAsked }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    fun markReminderPermissionAsked() { viewModelScope.launch { settingsStore.setReminderPermissionAsked(true) } }
    val routines = routineDao.activeWithSteps().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bigThreeMessage = MutableStateFlow(false)
    val routineRun = MutableStateFlow<RoutineRunState?>(null)
    val badDayEpoch = statsStore.stats.map { it.badDayEpochDay }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val weeklyDoneCount = MutableStateFlow(0)
    val stats = statsStore.stats.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.enzatech.habitos.data.prefs.UserStats())
    val freshStartMessage = MutableStateFlow(false)
    val big3Celebration = MutableStateFlow(0)
    fun subtasks(parentId: Long): Flow<List<TaskEntity>> = dao.subtasks(parentId)
    fun add(title: String) { if (title.isNotBlank()) viewModelScope.launch { dao.insert(TaskEntity(title = title.trim())) } }
    fun plan(task: TaskEntity, date: LocalDate = selectedDay.value) { viewModelScope.launch { val updated = task.copy(status = TaskStatus.PLANNED, scheduledEpochDay = date.toEpochDay()); dao.update(updated); reminderScheduler.scheduleFor(updated, settingsStore.settings.first().reminderLeadMin) } }
    fun save(task: TaskEntity) { viewModelScope.launch { val id = if (task.id == 0L) dao.insert(task) else task.id.also { dao.update(task) }; reminderScheduler.scheduleFor(if (task.id == 0L) task.copy(id = id) else task, settingsStore.settings.first().reminderLeadMin) } }
    fun toggle(task: TaskEntity) { viewModelScope.launch { val done = task.status != TaskStatus.DONE; dao.update(task.copy(status = if (done) TaskStatus.DONE else TaskStatus.PLANNED, completedAtMillis = if (done) System.currentTimeMillis() else null)); if (done) { awardSuccess(XpCalculator.taskDone(task.isBig3)); if (task.isBig3) big3Celebration.value++ } } }
    fun moveDate(date: LocalDate) { selectedDay.value = date }
    fun moveTomorrow(task: TaskEntity) { viewModelScope.launch { dao.update(task.copy(scheduledEpochDay = selectedDay.value.plusDays(1).toEpochDay())) } }
    fun moveToNextFreeSlot(task: TaskEntity) {
        viewModelScope.launch {
            val date = selectedDay.value
            val startBoundary = if (date == LocalDate.now()) maxOf(360, java.time.LocalTime.now().hour * 60 + java.time.LocalTime.now().minute) else 360
            val occupied = allPlanned.value.filter { it.id != task.id && it.scheduledEpochDay == date.toEpochDay() && it.startMinute != null }
                .sortedBy { it.startMinute }
            var cursor = startBoundary
            for (block in occupied) {
                val blockStart = block.startMinute!!
                if (blockStart - cursor >= task.durationMin) break
                cursor = maxOf(cursor, blockStart + block.durationMin)
            }
            if (cursor + task.durationMin > 23 * 60) cursor = startBoundary
            dao.update(task.copy(status = TaskStatus.PLANNED, scheduledEpochDay = date.toEpochDay(), startMinute = cursor))
        }
    }
    fun startFocus(task: TaskEntity) { viewModelScope.launch { val now = System.currentTimeMillis(); focusDao.insert(FocusSessionEntity(taskId = task.id, taskTitle = task.title, plannedMin = task.durationMin, endAtMillis = now + task.durationMin * 60_000L)) } }
    fun startFocus(taskId: Long) { viewModelScope.launch { dao.getById(taskId)?.let { val now = System.currentTimeMillis(); focusDao.insert(FocusSessionEntity(taskId = it.id, taskTitle = it.title, plannedMin = it.durationMin, endAtMillis = now + it.durationMin * 60_000L)) } } }
    fun startBreak() { viewModelScope.launch { val now = System.currentTimeMillis(); focusDao.insert(FocusSessionEntity(taskId = null, taskTitle = "Take a short break", plannedMin = 5, endAtMillis = now + 300_000L)) } }
    fun takeBreak(session: FocusSessionEntity) { viewModelScope.launch {
        focusDao.update(session.copy(status = FocusStatus.ABANDONED))
        val now = System.currentTimeMillis()
        focusDao.insert(FocusSessionEntity(taskId = null, taskTitle = "Take a short break", plannedMin = 5, endAtMillis = now + 300_000L))
    } }
    fun pauseFocus(session: FocusSessionEntity) { viewModelScope.launch { focusDao.update(session.copy(status = FocusStatus.PAUSED, remainingMsWhenPaused = remaining(session))) } }
    fun resumeFocus(session: FocusSessionEntity) { viewModelScope.launch { focusDao.update(session.copy(status = FocusStatus.RUNNING, endAtMillis = System.currentTimeMillis() + (session.remainingMsWhenPaused ?: 0), remainingMsWhenPaused = null)) } }
    fun extendFocus(session: FocusSessionEntity) { viewModelScope.launch { focusDao.update(session.copy(status = FocusStatus.RUNNING, endAtMillis = System.currentTimeMillis() + remaining(session) + 300_000, remainingMsWhenPaused = null)) } }
    fun finishFocus(session: FocusSessionEntity, done: Boolean) { viewModelScope.launch { focusDao.update(session.copy(status = if (done) FocusStatus.DONE else FocusStatus.ABANDONED)); if (done && session.status != FocusStatus.DONE) {
        val task = session.taskId?.let { dao.getById(it) }
        if (task != null) dao.update(task.copy(status = TaskStatus.DONE, completedAtMillis = System.currentTimeMillis()))
        awardSuccess(XpCalculator.focusFinished() + if (task != null) XpCalculator.taskDone(task.isBig3) else 0, countsAsSuccess = task != null)
        if (task?.isBig3 == true) big3Celebration.value++
    }; if (done) reminderScheduler.notifyFocusFinished(session.id, session.taskTitle) } }
    fun expireFocus(session: FocusSessionEntity) { viewModelScope.launch { focusDao.update(session.copy(status = FocusStatus.DONE, remainingMsWhenPaused = 0)); if (session.status != FocusStatus.DONE) awardSuccess(XpCalculator.focusFinished(), countsAsSuccess = false); reminderScheduler.notifyFocusFinished(session.id, session.taskTitle) } }
    fun makeSmaller(session: FocusSessionEntity, title: String, minutes: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            focusDao.update(session.copy(status = FocusStatus.ABANDONED))
            val id = dao.insert(TaskEntity(title = title.trim(), status = TaskStatus.PLANNED, scheduledEpochDay = LocalDate.now().toEpochDay(), durationMin = minutes, parentTaskId = session.taskId))
            val now = System.currentTimeMillis()
            focusDao.insert(FocusSessionEntity(taskId = id, taskTitle = title.trim(), plannedMin = minutes, endAtMillis = now + minutes * 60_000L))
        }
    }
    fun nextTask(current: FocusSessionEntity): TaskEntity? = allPlanned.value.firstOrNull { it.id != current.taskId && it.status == TaskStatus.PLANNED }
    private fun remaining(session: FocusSessionEntity) = if (session.status == FocusStatus.PAUSED) session.remainingMsWhenPaused ?: 0L else (session.endAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    fun star(task: TaskEntity) { viewModelScope.launch {
        val starred = tasks.value.count { it.isBig3 }
        if (task.isBig3 || starred < 3) dao.update(task.copy(isBig3 = !task.isBig3))
        else bigThreeMessage.value = true
    } }
    fun clearBigThreeMessage() { bigThreeMessage.value = false }
    fun delete(task: TaskEntity) { viewModelScope.launch { dao.delete(task.id); reminderScheduler.cancelFor(task.id) } }
    fun undoDelete(task: TaskEntity) { viewModelScope.launch { dao.insert(task) } }
    fun addSubtask(parentId: Long, title: String) { if (title.isNotBlank()) viewModelScope.launch { dao.insert(TaskEntity(title = title.trim(), parentTaskId = parentId, status = TaskStatus.PLANNED)) } }
    fun deleteSubtask(task: TaskEntity) { viewModelScope.launch { dao.delete(task.id) } }
    fun saveRoutine(routine: RoutineEntity, steps: List<RoutineStepEntity>) { viewModelScope.launch {
        val id = if (routine.id == 0L) routineDao.insert(routine) else routine.id.also { routineDao.update(routine) }
        routineDao.deleteSteps(id)
        steps.forEachIndexed { index, step -> routineDao.insertStep(step.copy(id = 0, routineId = id, sortOrder = index)) }
        reminderScheduler.cancelRoutine(id)
        reminderScheduler.scheduleRoutine(routine.copy(id = id))
    } }
    fun startRoutine(item: RoutineWithSteps) { viewModelScope.launch {
        val day = LocalDate.now().toEpochDay()
        val log = routineDao.log(item.routine.id, day)
        val completed = log?.completedStepIds?.split(",")?.mapNotNull(String::toLongOrNull)?.toSet().orEmpty()
        if (log == null) routineDao.putLog(RoutineLogEntity(routineId = item.routine.id, epochDay = day))
        routineRun.value = RoutineRunState(item, completed, System.currentTimeMillis())
    } }
    fun updateRoutineProgress(skip: Boolean = false, back: Boolean = false) { viewModelScope.launch {
        val run = routineRun.value ?: return@launch
        val ordered = run.routine.steps.sortedBy { it.sortOrder }
        val current = ordered.firstOrNull { it.id !in run.completedIds } ?: return@launch
        val ids = if (back) run.completedIds - (ordered.takeWhile { it.id != current.id }.lastOrNull()?.id ?: current.id) else run.completedIds + current.id
        val done = ids.containsAll(ordered.map { it.id })
        val day = LocalDate.now().toEpochDay()
        val wasFinished = routineDao.log(run.routine.routine.id, day)?.finished == true
        routineDao.putLog(RoutineLogEntity(routineId = run.routine.routine.id, epochDay = day, completedStepIds = ids.joinToString(","), finished = done))
        if (done && !wasFinished) awardSuccess(XpCalculator.routineFinished(), routine = true)
        routineRun.value = run.copy(completedIds = ids, startedAtMillis = System.currentTimeMillis())
    } }
    fun finishRoutine() { routineRun.value = null }
    fun enableBadDay() { viewModelScope.launch {
        val today = LocalDate.now().toEpochDay()
        val all = dao.tasksForDay(today)
        val essentials = selectBadDayTasks(all).map { it.id }.toSet()
        all.filter { it.status == TaskStatus.PLANNED && it.id !in essentials }.forEach { task ->
            dao.update(task.copy(scheduledEpochDay = today + 1, startMinute = null))
            reminderScheduler.cancelFor(task.id)
        }
        statsStore.update { it.copy(badDayEpochDay = today) }
    } }
    fun setBadDayEpoch(epoch: Long?) { viewModelScope.launch { statsStore.update { it.copy(badDayEpochDay = epoch) } } }
    fun recover(task: TaskEntity, action: String) { viewModelScope.launch {
        when (action) {
            "smaller" -> dao.update(task.copy(durationMin = (task.durationMin / 2).coerceAtLeast(5), estimateMin = null, rolledOverCount = 0))
            "drop" -> { dao.update(task.copy(status = TaskStatus.SKIPPED)); reminderScheduler.cancelFor(task.id) }
        }
    } }
    fun loadWeeklySummary() { viewModelScope.launch {
        val monday = LocalDate.now().with(java.time.DayOfWeek.MONDAY).toEpochDay()
        weeklyDoneCount.value = dao.doneBetween(monday - 7, monday).size
    } }
    fun keepNextWeek(task: TaskEntity) { viewModelScope.launch { dao.update(task.copy(scheduledEpochDay = (task.scheduledEpochDay ?: LocalDate.now().toEpochDay()) + 7)) } }
    private suspend fun awardSuccess(xp: Int, routine: Boolean = false, countsAsSuccess: Boolean = true) {
        val day = LocalDate.now()
        val completed = dao.completedCount()
        val focusCount = focusDao.completedCount()
        val routineCount = routineDao.finishedCount()
        var fresh = false
        statsStore.update { current ->
            val streakUpdate = if (countsAsSuccess) StreakCalculator.recordSuccess(StreakState(current.streak, current.freezeTokens, current.lastSuccessEpochDay), day)
                else com.enzatech.habitos.domain.StreakUpdate(StreakState(current.streak, current.freezeTokens, current.lastSuccessEpochDay), false)
            fresh = streakUpdate.freshStart
            val achievements = current.achievements.toMutableSet()
            if (completed > 0) achievements += "first_task"
            if (focusCount >= 3) achievements += "three_focus_sessions"
            if (streakUpdate.state.streak >= 7) achievements += "seven_day_streak"
            if (routineCount > 0 || routine) achievements += "first_routine"
            if (completed >= 20) achievements += "twenty_tasks"
            current.copy(xp = current.xp + xp, streak = streakUpdate.state.streak, freezeTokens = streakUpdate.state.freezeTokens,
                lastSuccessEpochDay = streakUpdate.state.lastSuccessEpochDay, achievements = achievements,
                successfulEpochDays = if (countsAsSuccess) current.successfulEpochDays + day.toEpochDay() else current.successfulEpochDays)
        }
        if (fresh) freshStartMessage.value = true
    }
    fun clearFreshStartMessage() { freshStartMessage.value = false }
    fun setTheme(value: String) { viewModelScope.launch { settingsStore.setTheme(value) } }
    fun setAccent(value: String) { viewModelScope.launch { settingsStore.setAccent(value) } }
    fun setBuffer(value: Float) { viewModelScope.launch { settingsStore.setBuffer(value) } }
    fun setReminderLead(value: Int) { viewModelScope.launch { settingsStore.setReminderLead(value); val lead = settingsStore.settings.first().reminderLeadMin; dao.reminderTasks().forEach { reminderScheduler.scheduleFor(it, lead) } } }
    suspend fun exportBackup(): String {
        val snapshot = BackupSnapshot(lifeAreas = database.areaDao().exportAll(), tasks = dao.exportAll(), routines = routineDao.exportRoutines(), routineSteps = routineDao.exportSteps(), routineLogs = routineDao.exportLogs(), focusSessions = focusDao.exportAll(), settings = settingsStore.settings.first(), stats = statsStore.stats.first())
        return Json { prettyPrint = true }.encodeToString(BackupSnapshot.serializer(), snapshot)
    }
    suspend fun restoreBackup(json: String) {
        val snapshot = Json.decodeFromString(BackupSnapshot.serializer(), json)
        require(snapshot.formatVersion == 1)
        dao.reminderTasks().forEach { reminderScheduler.cancelFor(it.id) }
        routineDao.reminderRoutines().forEach { reminderScheduler.cancelRoutine(it.id) }
        database.withTransaction {
            dao.clearAll()
            focusDao.clearAll()
            routineDao.clearLogs()
            routineDao.clearSteps()
            routineDao.clearRoutines()
            database.areaDao().clearAll()
            database.areaDao().insertAllForRestore(snapshot.lifeAreas)
            dao.insertAll(snapshot.tasks)
            routineDao.insertRoutines(snapshot.routines)
            routineDao.insertSteps(snapshot.routineSteps)
            routineDao.insertLogs(snapshot.routineLogs)
            focusDao.insertAll(snapshot.focusSessions)
        }
        settingsStore.replace(snapshot.settings)
        statsStore.replace(snapshot.stats)
        val lead = settingsStore.settings.first().reminderLeadMin
        dao.reminderTasks().forEach { reminderScheduler.scheduleFor(it, lead) }
        routineDao.reminderRoutines().forEach { reminderScheduler.scheduleRoutine(it) }
    }
    fun select(value: String) { tab.value = value }
    companion object {
        fun factory(dao: TaskDao, focusDao: FocusDao, settingsStore: SettingsStore, routineDao: RoutineDao, reminderScheduler: ReminderScheduler, statsStore: StatsStore, database: AppDatabase) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = HabitsViewModel(dao, focusDao, settingsStore, routineDao, reminderScheduler, statsStore, database) as T
        }
    }
}

@Composable private fun HabitTheme(content: @Composable () -> Unit) = HabitOSTheme(content = content)

@Composable private fun HabitRoot(vm: HabitsViewModel, app: HabitOSApp) {
    val selected by vm.tab.collectAsStateWithLifecycle()
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val selectedDay by vm.selectedDay.collectAsStateWithLifecycle()
    val allPlanned by vm.allPlanned.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<TaskEntity?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) vm.add(spoken)
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val canSpeak = remember(context) { SpeechRecognizer.isRecognitionAvailable(context) }
    val buffer by vm.bufferMultiplier.collectAsStateWithLifecycle()
    val focus by vm.activeFocus.collectAsStateWithLifecycle()
    val routines by vm.routines.collectAsStateWithLifecycle()
    val routineRun by vm.routineRun.collectAsStateWithLifecycle()
    var editingRoutine by remember { mutableStateOf<RoutineWithSteps?>(null) }
    var showNewRoutine by remember { mutableStateOf(false) }
    val tooManyBig3 by vm.bigThreeMessage.collectAsStateWithLifecycle()
    var todayTimeline by remember { mutableStateOf(false) }
    var showLater by remember { mutableStateOf(false) }
    var showNotificationExplanation by remember { mutableStateOf(false) }
    var showBadDayConfirm by remember { mutableStateOf(false) }
    var showWeeklyReset by remember { mutableStateOf(false) }
    var recoveryTask by remember { mutableStateOf<TaskEntity?>(null) }
    val badDayEpoch by vm.badDayEpoch.collectAsStateWithLifecycle()
    val weeklyDoneCount by vm.weeklyDoneCount.collectAsStateWithLifecycle()
    val userStats by vm.stats.collectAsStateWithLifecycle()
    val freshStart by vm.freshStartMessage.collectAsStateWithLifecycle()
    val celebrationCount by vm.big3Celebration.collectAsStateWithLifecycle()
    var celebrateBig3 by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var importJson by remember { mutableStateOf<String?>(null) }
    val settings by app.container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { vm.exportBackup() }
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) } }
            }.onSuccess { snackbar.showSnackbar("Backup exported") }.onFailure { snackbar.showSnackbar("Could not export backup") }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching { withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Unable to open file") } }
                .onSuccess { importJson = it }.onFailure { snackbar.showSnackbar("Could not read backup") }
        }
    }
    val reminderPermissionRequested by vm.reminderPermissionAsked.collectAsStateWithLifecycle()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var childTasks by remember { mutableStateOf(emptyList<TaskEntity>()) }
    LaunchedEffect(editing?.id) {
        val id = editing?.id ?: return@LaunchedEffect
        if (id > 0) vm.subtasks(id).collect { childTasks = it }
    }
    LaunchedEffect(context) {
        val activity = context as? android.app.Activity
        if (activity?.intent?.getBooleanExtra("weeklyReset", false) == true) {
            vm.loadWeeklySummary()
            showWeeklyReset = true
            activity?.intent?.removeExtra("weeklyReset")
        }
        val taskId = activity?.intent?.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L) ?: -1L
        if (taskId > 0) {
            vm.startFocus(taskId)
            activity?.intent?.removeExtra(ReminderScheduler.EXTRA_TASK_ID)
        }
    }
    val tabBar: @Composable () -> Unit = {
        if (focus == null && routineRun == null) {
            NavigationBar(containerColor = Color.White) {
                listOf("Today", "Inbox", "Plan", "Routines", "Me").forEach { label ->
                    NavigationBarItem(selected == label, onClick = { vm.select(label) }, icon = { Text(when(label) { "Today" -> "◷"; "Inbox" -> "＋"; "Plan" -> "▦"; "Routines" -> "⌁"; else -> "☺" }, style = MaterialTheme.typography.titleLarge) }, label = { Text(label) })
                }
            }
        }
    }
    Scaffold(containerColor = Canvas, snackbarHost = { SnackbarHost(snackbar) }, bottomBar = tabBar) { padding ->
        if (showNotificationExplanation) AlertDialog(
            onDismissRequest = { showNotificationExplanation = false },
            title = { Text("Gentle task reminders") },
            text = { Text(androidx.compose.ui.res.stringResource(R.string.reminder_permission_explanation)) },
            confirmButton = { TextButton(onClick = {
                showNotificationExplanation = false
                if (android.os.Build.VERSION.SDK_INT >= 33) notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }) { Text("Continue") } },
            dismissButton = { TextButton(onClick = { showNotificationExplanation = false }) { Text("Later") } },
        )
        if (showBadDayConfirm) AlertDialog(onDismissRequest = { showBadDayConfirm = false }, title = { Text("Keep only the essentials today?") }, text = { Text("Other tasks will move to tomorrow. Nothing will be removed.") }, confirmButton = { TextButton(onClick = { vm.enableBadDay(); showBadDayConfirm = false }) { Text("Keep it gentle") } }, dismissButton = { TextButton(onClick = { showBadDayConfirm = false }) { Text("Not now") } })
        importJson?.let { json ->
            AlertDialog(
                onDismissRequest = { importJson = null },
                title = { Text("Replace this app’s data?") },
                text = {
                    Text("Importing this backup replaces tasks, routines, and settings on this device.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) { vm.restoreBackup(json) }
                                }.onSuccess {
                                    snackbar.showSnackbar("Backup imported")
                                }.onFailure {
                                    snackbar.showSnackbar("Backup could not be imported")
                                }
                                importJson = null
                            }
                        },
                    ) { Text("Replace data") }
                },
                dismissButton = {
                    TextButton(onClick = { importJson = null }) { Text("Cancel") }
                },
            )
        }
        recoveryTask?.let { task -> AlertDialog(onDismissRequest = { recoveryTask = null }, title = { Text("Keeps moving") }, text = { Text("Would one small change make this task easier to approach?") }, confirmButton = { TextButton(onClick = { vm.recover(task, "smaller"); recoveryTask = null }) { Text("Make it smaller") } }, dismissButton = { Row { TextButton(onClick = { editing = task; recoveryTask = null }) { Text("Pick a fixed time") }; TextButton(onClick = { vm.recover(task, "drop"); recoveryTask = null }) { Text("Drop it") } } }) }
        if (showWeeklyReset) {
            val monday = LocalDate.now().with(java.time.DayOfWeek.MONDAY).minusWeeks(1).toEpochDay()
            val openTasks = allPlanned.filter { (it.scheduledEpochDay ?: Long.MIN_VALUE) in monday until monday + 7 }
            AlertDialog(onDismissRequest = { showWeeklyReset = false }, title = { Text("This week: $weeklyDoneCount done") }, text = {
                Column {
                    Text("Choose what to carry forward.")
                    openTasks.forEach { task -> Row(verticalAlignment = Alignment.CenterVertically) { Text(task.title, Modifier.weight(1f)); TextButton(onClick = { vm.keepNextWeek(task) }) { Text("Keep") }; TextButton(onClick = { vm.recover(task, "drop") }) { Text("Drop") } } }
                }
            }, confirmButton = { TextButton(onClick = { vm.moveDate(LocalDate.now().with(java.time.DayOfWeek.MONDAY).plusWeeks(1)); vm.select("Plan"); showWeeklyReset = false }) { Text("Pick Big 3 for Monday") } }, dismissButton = { TextButton(onClick = { showWeeklyReset = false }) { Text("Done") } })
        }
        LaunchedEffect(tooManyBig3) { if (tooManyBig3) { snackbar.showSnackbar("Pick the 3 that matter most"); vm.clearBigThreeMessage() } }
        LaunchedEffect(freshStart) { if (freshStart) { snackbar.showSnackbar("Fresh start. Day 1 is today."); vm.clearFreshStartMessage() } }
        LaunchedEffect(celebrationCount) { if (celebrationCount > 0) { celebrateBig3 = true; delay(800); celebrateBig3 = false } }
        editing?.let { task -> TaskEditor(task, childTasks, buffer, onAddSubtask = { vm.addSubtask(task.id, it) }, onDeleteSubtask = vm::deleteSubtask, onDismiss = { editing = null }, onSave = { saved -> vm.save(saved); if (saved.reminderEnabled && saved.startMinute != null && saved.scheduledEpochDay != null && android.os.Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED && !reminderPermissionRequested) { vm.markReminderPermissionAsked(); showNotificationExplanation = true }; editing = null }) }
        if (showNewRoutine || editingRoutine != null) RoutineEditor(editingRoutine, onDismiss = { showNewRoutine = false; editingRoutine = null }, onSave = { routine, steps -> vm.saveRoutine(routine, steps); showNewRoutine = false; editingRoutine = null })
        if (routineRun != null) {
            val run = routineRun!!
            RoutineRunScreen(run.routine, run.completedIds, run.startedAtMillis, { vm.updateRoutineProgress() }, { vm.updateRoutineProgress(skip = true) }, { vm.updateRoutineProgress(back = true) }, vm::finishRoutine)
        } else if (focus != null) {
            FocusOverlay(focus!!, vm, onExit = { vm.finishFocus(focus!!, false) })
        } else Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp)) {
            when (selected) {
                "Inbox" -> {
                    Spacer(Modifier.height(24.dp)); Text("Inbox", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
                    Text("Get it out of your head. You can plan it later.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), placeholder = { Text("What's on your mind?") }, shape = RoundedCornerShape(16.dp), trailingIcon = { Row { if (canSpeak) TextButton(onClick = { speechLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)) }) { Text("Mic") }; TextButton(onClick = { vm.add(draft); draft = "" }) { Text("Add") } } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { vm.add(draft); draft = "" }))
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(inbox, key = { it.id }) { task -> SwipeTaskCard(task, onPlan = { vm.plan(task, LocalDate.now()) }, onDelete = { vm.delete(task); scope.launch { if (snackbar.showSnackbar("Task deleted", "Undo") == SnackbarResult.ActionPerformed) vm.undoDelete(task) } }, onEdit = { editing = task }) } }
                }
                "Today" -> {
                    Spacer(Modifier.height(28.dp)); Text(selectedDay.format(DateTimeFormatter.ofPattern("EEEE, MMM d")), color = Indigo, style = MaterialTheme.typography.titleMedium)
                    Text("Make today doable.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(20.dp))
                    val done = tasks.count { it.status == TaskStatus.DONE }
                    Text("$done of ${tasks.size} done", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(progress = { if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size }, Modifier.fillMaxWidth().padding(top = 8.dp), color = Color(0xFF4FAE87), trackColor = Color(0xFFE6E2D8))
                    Spacer(Modifier.height(22.dp))
                    val planned = tasks.filter { it.status == TaskStatus.PLANNED }
                    val big = planned.filter { it.isBig3 }.take(3)
                    if (big.isNotEmpty()) { Text("YOUR BIG 3", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(8.dp)); big.forEach { TaskCard(it, { vm.startFocus(it) }, "Start", { vm.toggle(it) }, { vm.star(it) }, { editing = it }) }; Spacer(Modifier.height(14.dp)) }
                    if (celebrateBig3) CelebrationBanner()
                    if (tasks.isNotEmpty() && tasks.all { it.status == TaskStatus.DONE }) Text("All done for today. Take a moment to enjoy it.", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (badDayEpoch == selectedDay.toEpochDay()) Text("Gentle day on. Finishing one thing counts.", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else TextButton(onClick = { showBadDayConfirm = true }) { Text("Rough day?") }
                    }
                    planned.filter { it.rolledOverCount >= 3 }.forEach { task -> TextButton(onClick = { recoveryTask = task }) { Text("Keeps moving · ${task.title}") } }
                    if (tasks.isEmpty()) EmptyToday { vm.select("Inbox") } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Your day", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            TextButton(onClick = { todayTimeline = !todayTimeline }) { Text(if (todayTimeline) "List" else "Timeline") }
                        }
                        if (todayTimeline) TodayTimeline(planned, onTask = { editing = it }) else {
                            val nowMinute = java.time.LocalTime.now().hour * 60 + java.time.LocalTime.now().minute
                            val timed = planned.filter { it.startMinute != null }.sortedBy { it.startMinute }
                            val current = timed.firstOrNull { it.startMinute!! <= nowMinute && nowMinute < it.startMinute + it.durationMin }
                                ?: planned.firstOrNull { it.isBig3 } ?: planned.firstOrNull()
                            val next = timed.firstOrNull { it.startMinute!! > nowMinute }
                            Text("NOW", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            current?.let { TaskCard(it, { vm.startFocus(it) }, "Start", { vm.toggle(it) }, { vm.star(it) }, { editing = it }) } ?: Text("A moment to choose what comes next.")
                            if (next != null && next.id != current?.id) { Text("NEXT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant); TaskCard(next, { vm.startFocus(next) }, "Start", { vm.toggle(next) }, { vm.star(next) }, { editing = next }) }
                            val later = planned.filter { it.id != current?.id && it.id != next?.id }
                            if (later.isNotEmpty()) {
                                TextButton(onClick = { showLater = !showLater }) { Text(if (showLater) "Hide later (${later.size})" else "Later (${later.size})") }
                                if (showLater) later.forEach { TaskCard(it, { vm.startFocus(it) }, "Start", { vm.toggle(it) }, { vm.star(it) }, { editing = it }) }
                            }
                        }
                    }
                    if (routines.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp)); Text("ROUTINES TODAY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        routines.filter { (it.routine.daysMask and (1 shl (selectedDay.dayOfWeek.value - 1))) != 0 && (badDayEpoch != selectedDay.toEpochDay() || it.routine.isEssential) }.forEach { routine ->
                            Card(Modifier.fillMaxWidth().padding(top = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(routine.routine.name, style = MaterialTheme.typography.titleMedium); Text("${routine.steps.size} steps", color = MaterialTheme.colorScheme.onSurfaceVariant) }; TextButton(onClick = { vm.startRoutine(routine) }) { Text("Run") } }
                            }
                        }
                    }
                    if (tasks.isNotEmpty() && tasks.count { it.isBig3 } < 3) TextButton(onClick = { vm.select("Inbox") }) { Text("+ Pick from Inbox") }
                }
                else -> {
                    if (selected == "Routines") {
                        RoutinesScreen(routines, onNew = { editingRoutine = null; showNewRoutine = true }, onTemplate = { editingRoutine = it }, onEdit = { editingRoutine = it }, onRun = vm::startRoutine)
                    } else {
                    Spacer(Modifier.height(32.dp)); Text(selected, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(12.dp)); Text(when(selected) { "Plan" -> "Your week, at a glance."; "Routines" -> "Small steps that make your day easier."; else -> "Your progress, at your pace." }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (selected == "Me" && !settingsOpen) RewardsScreen(userStats, onSettings = { settingsOpen = true })
                    else if (selected == "Me") SettingsScreen(
                        settings = settings,
                        notificationsAllowed = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled(),
                        exactAlarmsAllowed = android.os.Build.VERSION.SDK_INT < 31 || context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms(),
                        batteryOptimized = if (android.os.Build.VERSION.SDK_INT >= 23) !(context.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)) else false,
                        onTheme = vm::setTheme,
                        onAccent = vm::setAccent,
                        onBuffer = vm::setBuffer,
                        onReminderLead = vm::setReminderLead,
                        onNotifications = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) },
                        onExactAlarm = { if (android.os.Build.VERSION.SDK_INT >= 31) context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))) },
                        onBatterySettings = { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
                        onExport = { exportLauncher.launch("HabitOS-backup.json") },
                        onImport = { importLauncher.launch(arrayOf("application/json")) },
                        onBack = { settingsOpen = false },
                    ) else {
                    Spacer(Modifier.height(14.dp)); if (selected == "Plan") {
                        val monday = selectedDay.with(java.time.DayOfWeek.MONDAY)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.pointerInput(monday) {
                            var dragTotal = 0f
                            detectHorizontalDragGestures(onHorizontalDrag = { _, delta -> dragTotal += delta }, onDragEnd = {
                                if (kotlin.math.abs(dragTotal) > 60f) vm.moveDate(selectedDay.plusDays(if (dragTotal < 0) 7 else -7))
                                dragTotal = 0f
                            })
                        }) { items((0..6).toList()) { offset ->
                            val day = monday.plusDays(offset.toLong())
                            val hasTasks = allPlanned.any { it.scheduledEpochDay == day.toEpochDay() }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                FilterChip(selectedDay == day, { vm.moveDate(day) }, label = { Text(day.format(DateTimeFormatter.ofPattern("EEE d"))) })
                                if (hasTasks) Text("•", color = Indigo, style = MaterialTheme.typography.labelLarge)
                            }
                        } }
                        Spacer(Modifier.height(10.dp))
                        val dayTasks = allPlanned.filter { it.scheduledEpochDay == selectedDay.toEpochDay() }
                        val timedTasks = dayTasks.filter { it.startMinute != null }
                        if (timedTasks.isNotEmpty()) TodayTimeline(
                            timedTasks, onTask = { editing = it },
                            onMoveTomorrow = vm::moveTomorrow,
                            onMoveNextFree = vm::moveToNextFreeSlot,
                        )
                        val unscheduled = dayTasks.filter { it.startMinute == null }
                        if (unscheduled.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp)); Text("UNSCHEDULED", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            unscheduled.forEach { PlannerTaskCard(it, { editing = it }, { vm.moveTomorrow(it) }, { vm.moveToNextFreeSlot(it) }) }
                        }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            FloatingActionButton(onClick = { editing = TaskEntity(title = "", status = TaskStatus.PLANNED, scheduledEpochDay = selectedDay.toEpochDay()) }) { Text("Schedule") }
                        }
                    }
                    }
                    }
                }
            }
        }
    }
}

@Composable private fun TaskCard(task: TaskEntity, onAction: () -> Unit, action: String, onDone: () -> Unit, onStar: () -> Unit, onEdit: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val checkScale by animateFloatAsState(if (task.status == TaskStatus.DONE) 1.15f else 1f, animationSpec = spring(dampingRatio = .45f), label = "task-check")
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9D5CA))) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = task.status == TaskStatus.DONE, onCheckedChange = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onDone() }, modifier = Modifier.graphicsLayer { scaleX = checkScale; scaleY = checkScale })
            Column(Modifier.weight(1f)) { TextButton(onClick = onEdit, contentPadding = PaddingValues(0.dp)) { Text(task.title, style = MaterialTheme.typography.titleMedium, color = Ink) }; Text("${task.durationMin} min${task.startMinute?.let { " · %02d:%02d".format(it / 60, it % 60) } ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            TextButton(onClick = onStar) { Text(if (task.isBig3) "★" else "☆") }
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable private fun TodayTimeline(
    tasks: List<TaskEntity>,
    onTask: (TaskEntity) -> Unit,
    onMoveTomorrow: ((TaskEntity) -> Unit)? = null,
    onMoveNextFree: ((TaskEntity) -> Unit)? = null,
) {
    val scroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val outline = MaterialTheme.colorScheme.outline
    var menuTask by remember { mutableStateOf<TaskEntity?>(null) }
    var minuteNow by remember { mutableIntStateOf(java.time.LocalTime.now().hour * 60 + java.time.LocalTime.now().minute) }
    LaunchedEffect(Unit) {
        val start = java.time.LocalTime.now().hour * 60 + java.time.LocalTime.now().minute
        scroll.scrollTo(with(density) { ((start - 360).coerceAtLeast(0) * 64f / 60f).dp.roundToPx() })
        while (true) { minuteNow = java.time.LocalTime.now().hour * 60 + java.time.LocalTime.now().minute; delay(60_000) }
    }
    Column(Modifier.fillMaxWidth().height(440.dp).verticalScroll(scroll)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(1088.dp)) {
            for (hour in 6..23) {
                val y = (hour - 6) * 64
                Row(Modifier.offset(y = y.dp).height(64.dp), verticalAlignment = Alignment.Top) {
                    Text("%02d:00".format(hour), Modifier.width(54.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) { androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(1.dp)) { drawLine(outline, androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset(size.width, 0f), 1.dp.toPx()) } }
                }
            }
            val blocks = tasks.filter { it.startMinute != null && it.status == TaskStatus.PLANNED }.sortedBy { it.startMinute }
            val laneEnds = mutableListOf<Int>()
            val laneById = mutableMapOf<Long, Int>()
            blocks.forEach { block ->
                val start = block.startMinute!!
                val lane = laneEnds.indexOfFirst { it <= start }.let { if (it < 0) laneEnds.size else it }
                if (lane == laneEnds.size) laneEnds.add(start + block.durationMin) else laneEnds[lane] = start + block.durationMin
                laneById[block.id] = lane
            }
            val lanes = laneEnds.size.coerceAtLeast(1)
            blocks.forEach { task ->
                val minute = task.startMinute!!.coerceIn(360, 1380)
                val y = ((minute - 360) * 64f / 60f).dp
                val height = (task.durationMin * 64f / 60f).coerceAtLeast(34f).dp
                val lane = laneById[task.id] ?: 0
                val blockWidth = (maxWidth - 58.dp - 8.dp) / lanes
                val accent = when (task.area) { "Study" -> Color(0xFF7C9BE8); "Health" -> Color(0xFF4FAE87); "Social" -> Color(0xFFE58AA8); "Rest" -> Color(0xFF5DB5B0); "Chores" -> Color(0xFF9A93D6); "Fun" -> Color(0xFFE9A93B); else -> Indigo }
                Box(Modifier.offset(x = 58.dp + blockWidth * lane, y = y)) {
                    Card(Modifier.width(blockWidth).height(height).combinedClickable(onClick = { onTask(task) }, onLongClick = { if (onMoveTomorrow != null) menuTask = task }), colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = .2f)), border = androidx.compose.foundation.BorderStroke(1.dp, accent)) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) { Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1); Text("%02d:%02d · %d min".format(minute / 60, minute % 60, task.durationMin), style = MaterialTheme.typography.labelMedium) }
                    }
                    DropdownMenu(expanded = menuTask?.id == task.id, onDismissRequest = { menuTask = null }) {
                        DropdownMenuItem(text = { Text("Move to tomorrow") }, onClick = { menuTask = null; onMoveTomorrow?.invoke(task) })
                        DropdownMenuItem(text = { Text("Move to next free slot") }, onClick = { menuTask = null; onMoveNextFree?.invoke(task) })
                    }
                }
            }
            if (minuteNow in 360..1380) {
                val nowY = ((minuteNow - 360) * 64f / 60f).dp
                androidx.compose.foundation.Canvas(Modifier.offset(y = nowY).fillMaxWidth().height(2.dp)) { drawLine(Color(0xFFE8694F), androidx.compose.ui.geometry.Offset(54.dp.toPx(), 0f), androidx.compose.ui.geometry.Offset(size.width, 0f), 2.dp.toPx()) }
            }
        }
    }
}

@Composable private fun PlannerTaskCard(task: TaskEntity, onEdit: () -> Unit, onTomorrow: () -> Unit, onNextFree: () -> Unit) {
    var menuOpen by remember(task.id) { mutableStateOf(false) }
    Box {
        Card(Modifier.fillMaxWidth().padding(top = 8.dp).combinedClickable(onClick = onEdit, onLongClick = { menuOpen = true }), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Text(task.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium); Text("${task.durationMin} min", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Move to tomorrow") }, onClick = { menuOpen = false; onTomorrow() })
            DropdownMenuItem(text = { Text("Move to next free slot") }, onClick = { menuOpen = false; onNextFree() })
        }
    }
}

@Composable private fun SwipeTaskCard(task: TaskEntity, onPlan: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit) {
    var drag by remember(task.id) { mutableFloatStateOf(0f) }
    var label by remember(task.id) { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().pointerInput(task.id) {
        detectHorizontalDragGestures(onHorizontalDrag = { _, delta -> drag += delta }, onDragEnd = {
            when {
                drag > 80f -> { onPlan(); label = "Planned for today" }
                drag < -80f -> onDelete()
            }
            drag = 0f
        })
    }, verticalAlignment = Alignment.CenterVertically) {
        if (drag > 24f) Text("Do today", color = Indigo, modifier = Modifier.padding(end = 8.dp))
        Column(Modifier.weight(1f)) { TaskCard(task, onPlan, "Do today", {}, {}, onEdit) }
        if (drag < -24f) Text("Delete", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable private fun EmptyToday(onInbox: () -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Nothing planned yet", style = MaterialTheme.typography.titleLarge)
            Text("Choose a few things that matter today.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp)); Button(onClick = onInbox) { Text("Pick your Big 3") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun CelebrationBanner() {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < 800) {
            progress = ((System.currentTimeMillis() - start) / 800f).coerceIn(0f, 1f)
            delay(16)
        }
    }
    Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
        ComposeCanvas(Modifier.fillMaxSize()) {
            val colors = listOf(Color(0xFF4F5FC9), Color(0xFF4FAE87), Color(0xFFE9A93B), Color(0xFF5DB5B0))
            repeat(24) { index ->
                val x = size.width * ((index * 37 % 97) / 100f)
                val drift = (index % 2 * 2 - 1) * size.width * .08f * progress
                val y = size.height * progress * ((index * 13 % 80) / 100f + .2f)
                drawCircle(colors[index % colors.size].copy(alpha = 1f - progress), 3.dp.toPx(), androidx.compose.ui.geometry.Offset(x + drift, y))
            }
        }
        Text("Nice work!", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun FocusOverlay(session: FocusSessionEntity, vm: HabitsViewModel, onExit: () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(session.id) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showSmaller by remember { mutableStateOf(false) }
    var customStep by remember { mutableStateOf("") }
    LaunchedEffect(session.id, session.status, session.endAtMillis, session.remainingMsWhenPaused) {
        while (true) { now = System.currentTimeMillis(); if (session.status == FocusStatus.RUNNING && now >= session.endAtMillis) { vm.expireFocus(session); break }; delay(500) }
    }
    val left = if (session.status == FocusStatus.PAUSED) session.remainingMsWhenPaused ?: 0 else (session.endAtMillis - now).coerceAtLeast(0)
    val total = session.plannedMin.coerceAtLeast(1) * 60_000L
    val fraction = (left.toFloat() / total).coerceIn(0f, 1f)
    Surface(Modifier.fillMaxSize(), color = Canvas) {
        if (session.status == FocusStatus.DONE) {
            Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Nice. ${session.plannedMin} minutes done.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { vm.takeBreak(session) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Take a 5-minute break") }
                val next = vm.nextTask(session)
                if (next != null) TextButton(onClick = { vm.startFocus(next) }) { Text("Next task: ${next.title}") }
                TextButton(onClick = onExit) { Text("Back to today") }
            }
        } else Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("FOCUS", color = Indigo, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(18.dp)); Text(session.taskTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(30.dp))
            Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                ComposeCanvas(Modifier.fillMaxSize()) { drawArc(Color(0xFFE6E2D8), -90f, 360f, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round)); drawArc(Indigo, -90f, 360f * fraction, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round)) }
                Text("%02d:%02d".format(left / 60_000, (left / 1000 % 60)), style = MaterialTheme.typography.displayMedium)
            }
            Text("of ${session.plannedMin} min", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))
            Button(onClick = { if (session.status == FocusStatus.PAUSED) vm.resumeFocus(session) else vm.pauseFocus(session) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(if (session.status == FocusStatus.PAUSED) "Resume" else "Pause") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { vm.extendFocus(session) }) { Text("+5 min") }
                TextButton(onClick = { vm.finishFocus(session, true) }) { Text("Done") }
            }
            TextButton(onClick = { showSmaller = true }) { Text("Stuck? Make it smaller") }
            TextButton(onClick = onExit) { Text("Leave focus") }
        }
    }
    if (showSmaller) ModalBottomSheet(onDismissRequest = { showSmaller = false }) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Make the next step smaller", style = MaterialTheme.typography.titleLarge)
            listOf("Open it and read the first line" to 2, "Do just 2 minutes" to 2, "Write the next 3 steps" to 5).forEach { (suggestion, mins) ->
                OutlinedButton(onClick = { if (session.taskId != null) vm.makeSmaller(session, suggestion, mins); showSmaller = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(suggestion) }
            }
            OutlinedTextField(customStep, { customStep = it }, Modifier.fillMaxWidth(), label = { Text("Or write your own small step") }, singleLine = true)
            Button(onClick = { if (session.taskId != null) vm.makeSmaller(session, customStep, 5); showSmaller = false }, enabled = customStep.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Start a 5-minute focus") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun TaskEditor(task: TaskEntity, subtasks: List<TaskEntity>, bufferMultiplier: Float, onAddSubtask: (String) -> Unit, onDeleteSubtask: (TaskEntity) -> Unit, onDismiss: () -> Unit, onSave: (TaskEntity) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var area by remember(task.id) { mutableStateOf(task.area) }
    var duration by remember(task.id) { mutableIntStateOf(task.durationMin) }
    var estimate by remember(task.id) { mutableStateOf(task.estimateMin?.toString() ?: "") }
    var date by remember(task.id) { mutableStateOf(task.scheduledEpochDay?.let(LocalDate::ofEpochDay) ?: LocalDate.now()) }
    var start by remember(task.id) { mutableStateOf(task.startMinute?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "") }
    var big by remember(task.id) { mutableStateOf(task.isBig3) }
    var remind by remember(task.id) { mutableStateOf(task.reminderEnabled) }
    var newSubtask by remember(task.id) { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (task.id == 0L) "Plan a task" else "Edit task", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Task") }, singleLine = true)
            OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") }, minLines = 2)
            Text("Area", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(listOf("Study", "Health", "Social", "Chores", "Rest", "Fun")) { name -> FilterChip(area == name, { area = if (area == name) "" else name }, label = { Text(name) }) } }
            TextButton(onClick = {
                DatePickerDialog(context, { _, year, month, day -> date = LocalDate.of(year, month + 1, day) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
            }) { Text("Date · ${date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))}") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { date = date.minusDays(1) }, modifier = Modifier.weight(1f)) { Text("Previous day") }
                OutlinedButton(onClick = { date = date.plusDays(1) }, modifier = Modifier.weight(1f)) { Text("Next day") }
            }
            OutlinedButton(onClick = {
                val pieces = start.split(":")
                val hour = pieces.getOrNull(0)?.toIntOrNull() ?: 9
                val minute = pieces.getOrNull(1)?.toIntOrNull() ?: 0
                TimePickerDialog(context, { _, h, m -> start = "%02d:%02d".format(h, m) }, hour, minute, false).show()
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (start.isBlank()) "Choose start time (optional)" else "Start time · $start") }
            Text("Duration")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(listOf(5, 15, 25, 45, 60, 90)) { mins -> FilterChip(duration == mins, { duration = mins }, label = { Text("$mins min") }) } }
            OutlinedTextField(estimate, { estimate = it.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth(), label = { Text("Estimate in minutes (optional)") }, singleLine = true)
            estimate.toIntOrNull()?.let { estimateValue ->
                val buffered = (kotlin.math.ceil(estimateValue * bufferMultiplier / 5f) * 5).toInt()
                TextButton(onClick = { duration = buffered }) { Text("Plan for $buffered min · tap to use", color = Indigo) }
            }
            if (task.id > 0) {
                Text("Subtasks", style = MaterialTheme.typography.titleMedium)
                subtasks.forEach { child -> Row(verticalAlignment = Alignment.CenterVertically) { Text(child.title, Modifier.weight(1f)); TextButton(onClick = { onDeleteSubtask(child) }) { Text("Remove") } } }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newSubtask, { newSubtask = it }, Modifier.weight(1f), label = { Text("Add a small step") }, singleLine = true)
                    TextButton(onClick = { onAddSubtask(newSubtask); newSubtask = "" }, enabled = newSubtask.isNotBlank()) { Text("Add") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(big, { big = it }); Text("Add to my Big 3") }
            Row(verticalAlignment = Alignment.CenterVertically) { Switch(remind, { remind = it }); Spacer(Modifier.width(8.dp)); Text("Reminder") }
            Button(onClick = { val pieces = start.split(":"); val minute = if (pieces.size == 2) pieces[0].toIntOrNull()?.takeIf { it in 0..23 }?.let { it * 60 + (pieces[1].toIntOrNull()?.takeIf { m -> m in 0..59 } ?: 0) } else null; onSave(task.copy(title = title.trim(), notes = notes, area = area, durationMin = duration, estimateMin = estimate.toIntOrNull(), scheduledEpochDay = if (task.status == TaskStatus.INBOX) null else date.toEpochDay(), startMinute = minute, isBig3 = big, reminderEnabled = remind, status = if (task.status == TaskStatus.INBOX) TaskStatus.INBOX else TaskStatus.PLANNED)) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = title.isNotBlank()) { Text("Save task") }
            if (task.id != 0L) TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancel") }
        }
    }
}

