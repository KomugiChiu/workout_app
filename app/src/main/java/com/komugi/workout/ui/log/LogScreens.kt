package com.komugi.workout.ui.log

import com.komugi.workout.data.*

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.komugi.workout.data.EntryEntity
import com.komugi.workout.data.EntrySetCount
import com.komugi.workout.data.EntryUi
import com.komugi.workout.data.SessionSummary
import com.komugi.workout.data.SetEntity
import com.komugi.workout.data.WorkoutRepository
import com.komugi.workout.ui.components.ExerciseTitle
import com.komugi.workout.ui.components.LedgerCard
import com.komugi.workout.ui.components.LedgerCardShape
import com.komugi.workout.ui.components.LedgerControlShape
import com.komugi.workout.ui.components.LedgerShadowSize
import com.komugi.workout.ui.components.LedgerStampShape
import com.komugi.workout.ui.components.primaryMajorMuscleGroup
import com.komugi.workout.ui.theme.LocalAccentColor
import com.komugi.workout.ui.theme.LedgerDisplayFont
import com.komugi.workout.ui.theme.onAccentColor
import com.komugi.workout.ui.theme.komugiTopAppBarColors
import com.komugi.workout.util.Holidays
import com.komugi.workout.util.TargetParser
import com.komugi.workout.util.formatEpochDay
import com.komugi.workout.util.formatWeight
import com.komugi.workout.util.openUrl
import java.time.LocalDate
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogListScreen(
    repository: WorkoutRepository,
    onOpenSession: (Long) -> Unit
) {
    val summaries by repository.observeSummaries().collectAsState(initial = emptyList())
    val trainingParts by repository.observeTrainingParts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var selectedEpochDay by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    val daySessions = summaries.filter { it.session.dateEpochDay == selectedEpochDay }
    val musclesByDay = remember(trainingParts) {
        trainingParts
            .filter { it.setCount > 0 }
            .groupBy { it.dateEpochDay }
            .mapValues { (_, rows) ->
                rows.mapNotNull { primaryMajorMuscleGroup(it.parts) }.distinct()
            }
    }
    val holidays = remember(context) { Holidays.load(context) }
    var pendingDelete by remember { mutableStateOf<SessionSummary?>(null) }
    var copySource by remember { mutableStateOf<SessionSummary?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("月曆") },
                colors = komugiTopAppBarColors(),
                actions = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                val id = repository.createEmptySession(selectedEpochDay)
                                onOpenSession(id)
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = LocalContentColor.current
                        )
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("新紀錄")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MonthCalendar(
                    selectedEpochDay = selectedEpochDay,
                    summaries = summaries,
                    musclesByDay = musclesByDay,
                    holidays = holidays,
                    onSelect = { selectedEpochDay = it }
                )
            }
            item {
                SelectedDayCard(
                    selectedEpochDay = selectedEpochDay,
                    sessions = daySessions,
                    holidays = holidays,
                    onOpenSession = onOpenSession,
                    onCopy = { copySource = it },
                    onDelete = { pendingDelete = it }
                )
            }
        }
    }

    pendingDelete?.let { summary ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("刪除這筆紀錄？") },
            text = {
                Text("「${summary.session.menuName ?: "自由訓練"}」的所有動作與組數都會刪除，無法復原。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { repository.deleteSession(summary.session) }
                        pendingDelete = null
                    }
                ) { Text("刪除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            }
        )
    }

    copySource?.let { source ->
        SessionCopyDatePicker(
            initialEpochDay = LocalDate.now().toEpochDay(),
            onDismiss = { copySource = null },
            onConfirm = { targetDay, includeResults ->
                scope.launch {
                    repository.copySessionToDate(source.session.id, targetDay, includeResults)
                    Toast.makeText(
                        context,
                        "已複製到 ${formatEpochDay(targetDay)}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                copySource = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogDetailScreen(
    repository: WorkoutRepository,
    sessionId: Long,
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
    onOpenSummary: () -> Unit,
    onOpenExerciseHistory: (Long) -> Unit,
    onOpenAddExercises: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val messages = remember { SnackbarHostState() }
    val ui by remember(sessionId) { repository.observeSessionUi(sessionId) }.collectAsState(initial = null)
    val session = ui?.session
    val histories = rememberHistories(repository, sessionId)
    var showTraining by rememberSaveable(sessionId) { mutableStateOf(true) }
    val active = session?.startedAt != null && session.finishedAt == null

    val lazyListState = rememberLazyListState()
    val entryList = remember { mutableStateListOf<EntryUi>() }
    LaunchedEffect(ui?.entries) {
        val newEntries = ui?.entries.orEmpty()
        val currentIds = entryList.map { it.entry.id }.toSet()
        val newIds = newEntries.map { it.entry.id }.toSet()
        if (currentIds != newIds) {
            entryList.clear()
            entryList.addAll(newEntries)
        } else {
            newEntries.forEach { updated ->
                val index = entryList.indexOfFirst { it.entry.id == updated.entry.id }
                if (index >= 0) entryList[index] = updated
            }
        }
    }
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // 清單最前方還有註解卡，依動作鍵值定位可避免錯移下一個動作。
        val source = entryList.indexOfFirst { it.entry.id == from.key }
        val destination = entryList.indexOfFirst { it.entry.id == to.key }
        if (source >= 0 && destination >= 0) {
            val moved = entryList.removeAt(source)
            entryList.add(destination, moved)
            scope.launch {
                repository.reorderEntries(sessionId, entryList.map { it.entry.id })
            }
        }
    }

    var showOverflow by remember { mutableStateOf(false) }
    var showSaveAsMenu by remember { mutableStateOf(false) }

    fun onSetAdded(entryId: Long, counts: List<EntrySetCount>) {
        val plan = restAfterSet(
            settings = RestTimer.settings.value,
            isToday = ui?.session?.dateEpochDay == LocalDate.now().toEpochDay() && ui?.session?.finishedAt == null,
            entryId = entryId,
            counts = counts
        ) ?: return
        RestTimer.start(plan.seconds, plan.label)
    }

    // 熱量估算用體重：取訓練日期當天或之前最近一次記錄
    val bodyMetrics by repository.observeBodyMetrics().collectAsState(initial = emptyList())
    val bodyWeightKg = remember(bodyMetrics, ui?.session?.dateEpochDay) {
        val day = ui?.session?.dateEpochDay ?: LocalDate.now().toEpochDay()
        Calories.weightForDate(bodyMetrics, day)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showCopyPicker by remember { mutableStateOf(false) }
    var showDeleteSession by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var sheetEntry by remember { mutableStateOf<EntryUi?>(null) }
    var dialogEntryUi by remember { mutableStateOf<EntryUi?>(null) }
    var dialogType by remember { mutableStateOf<RecordType?>(null) }
    var editingSet by remember { mutableStateOf<SetEntity?>(null) }
    var reduction by remember { mutableStateOf<Pair<EntryUi, Int>?>(null) }

    val ongoing = ui
    if (showTraining && active && ongoing != null) {
        TrainingScreen(
            data = ongoing,
            histories = histories,
            repository = repository,
            onBack = onBack,
            onDetails = { showTraining = false },
            onFinished = {
                scope.launch {
                    repository.finishSession(sessionId)
                    RestTimer.skip()
                    onOpenSummary()
                }
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(messages) },
        topBar = {
            TopAppBar(
                title = { Text(ui?.session?.menuName ?: "訓練紀錄") },
                colors = komugiTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(
                        onClick = onOpenSummary,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = LocalContentColor.current
                        )
                    ) {
                        Text("總結")
                    }
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Filled.DateRange, contentDescription = "修改日期")
                    }
                    IconButton(onClick = { showDeleteSession = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "刪除整筆紀錄")
                    }
                    Box {
                        IconButton(onClick = { showOverflow = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                        }
                        DropdownMenu(
                            expanded = showOverflow,
                            onDismissRequest = { showOverflow = false },
                            shadowElevation = LedgerShadowSize
                        ) {
                            DropdownMenuItem(
                                text = { Text("複製到別天") },
                                onClick = {
                                    showOverflow = false
                                    showCopyPicker = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("存為自訂菜單") },
                                onClick = {
                                    showOverflow = false
                                    showSaveAsMenu = true
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenAddExercises,
                shape = LedgerControlShape,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = LedgerShadowSize,
                    pressedElevation = LedgerShadowSize,
                    focusedElevation = LedgerShadowSize,
                    hoveredElevation = LedgerShadowSize
                ),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("新增動作") }
            )
        }
    ) { padding ->
        val data = ui
        if (data == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LogFixedHeader(
                    dateText = formatEpochDay(data.session.dateEpochDay),
                    action = when {
                        active -> "繼續訓練"
                        data.session.finishedAt == null && data.entries.isNotEmpty() &&
                            data.session.dateEpochDay == LocalDate.now().toEpochDay() -> "開始訓練"
                        else -> null
                    },
                    onTrain = {
                        showTraining = true
                        if (!active) scope.launch { repository.startSession(sessionId) }
                    },
                    kcalText = entryList
                        .takeIf { it.isNotEmpty() }
                        ?.let { "${Calories.displayKcal(Calories.sessionKcal(it, bodyWeightKg))} kcal" }
                )
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = lazyListState,
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item {
                    val noteText = data.session.note?.takeIf { it.isNotBlank() }
                    LedgerCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showNoteEditor = true }
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "註解",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (noteText == null) "新增" else "編輯",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                noteText ?: "記錄今天狀況…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (noteText == null) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
                if (entryList.isEmpty()) {
                    item {
                        Text(
                            "尚無動作",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                itemsIndexed(entryList, key = { _, entryUi -> entryUi.entry.id }) { _, entryUi ->
                    ReorderableItem(
                        state = reorderState,
                        key = entryUi.entry.id
                    ) { _ ->
                        EntryCard(
                            entryUi = entryUi,
                            history = histories?.get(entryUi.entry.id),
                            bodyWeightKg = bodyWeightKg,
                            dragHandleModifier = Modifier.draggableHandle(),
                            onAddRecord = { sheetEntry = entryUi },
                            onDuplicateSet = {
                                if (entryUi.recorded.isEmpty()) {
                                    dialogEntryUi = entryUi
                                    dialogType = RecordType.FULL_SET
                                } else scope.launch {
                                    val id = entryUi.entry.id
                                    onSetAdded(id, repository.duplicateLastSet(id))
                                }
                            },
                            onDeleteEntry = {
                                scope.launch {
                                    val deleted = repository.deleteEntry(entryUi.entry)
                                    if (messages.showSnackbar("已刪除「${deleted.entry.name}」", "復原") == SnackbarResult.ActionPerformed) {
                                        repository.restoreEntry(deleted)
                                    }
                                }
                            },
                            onDeleteSet = { set ->
                                scope.launch {
                                    repository.deleteSet(set)
                                    if (messages.showSnackbar("已刪除一組", "復原") == SnackbarResult.ActionPerformed) {
                                        if (!repository.restoreSet(set)) {
                                            Toast.makeText(context, "動作已刪除，無法復原此組", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            onEditSet = { set -> editingSet = set },
                            onOpenHistory = { onOpenExerciseHistory(entryUi.entry.id) },
                            onOpenGuide = {
                                entryUi.entry.guideAsset?.let { guideId -> onOpenGuide(guideId) }
                            },
                            onOpenVideo = {
                                entryUi.entry.videoUrl?.let { url -> openUrl(context, url) }
                            }
                        )
                    }
                }
            }
        }
    }
    }

    if (showSaveAsMenu && session != null) {
        SaveSessionAsMenuDialog(
            defaultName = session.menuName ?: "自訂課表",
            onDismiss = { showSaveAsMenu = false },
            onConfirm = { name ->
                showSaveAsMenu = false
                scope.launch {
                    val menuId = repository.createMenuFromSession(sessionId, name)
                    Toast.makeText(
                        context,
                        if (menuId != null) "已存為自訂菜單" else "沒有動作可儲存",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (showDatePicker && session != null) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = session.dateEpochDay * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            scope.launch {
                                repository.updateDate(session, millis / 86_400_000L)
                            }
                        }
                        showDatePicker = false
                    }
                ) { Text("確定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDeleteSession && session != null) {
        AlertDialog(
            onDismissRequest = { showDeleteSession = false },
            title = { Text("刪除整筆紀錄？") },
            text = { Text("「${formatEpochDay(session.dateEpochDay)}」的所有動作與組數都會刪除，無法復原。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteSession = false
                        scope.launch {
                            repository.deleteSession(session)
                            onBack()
                        }
                    }
                ) { Text("刪除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSession = false }) { Text("取消") }
            }
        )
    }

    if (showNoteEditor && session != null) {
        var draft by remember(session.id) {
            mutableStateOf(session.note.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { showNoteEditor = false },
            title = { Text("訓練註解") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("例如：睡眠、痠痛、器材限制") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNoteEditor = false
                        scope.launch { repository.updateNote(session, draft) }
                    }
                ) { Text("儲存") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteEditor = false }) { Text("取消") }
            }
        )
    }

    if (showCopyPicker && session != null) {        SessionCopyDatePicker(
            initialEpochDay = LocalDate.now().toEpochDay(),
            onDismiss = { showCopyPicker = false },
            onConfirm = { targetDay, includeResults ->
                showCopyPicker = false
                scope.launch {
                    repository.copySessionToDate(session.id, targetDay, includeResults)
                    Toast.makeText(
                        context,
                        "已複製到 ${formatEpochDay(targetDay)}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    sheetEntry?.let { entryUi ->
        AddRecordSheet(
            entryName = entryUi.entry.name,
            band = entryUi.entry.equipment.orEmpty().isBand,
            onDismiss = { sheetEntry = null },
            onPick = { type ->
                dialogEntryUi = entryUi
                dialogType = type
                sheetEntry = null
            }
        )
    }

    val activeEntryUi = dialogEntryUi
    val activeType = dialogType
    if (activeEntryUi != null && activeType == RecordType.FULL_SET) {
        MeasuredDialog(activeEntryUi, histories?.get(activeEntryUi.entry.id), null, {
            dialogEntryUi = null
            dialogType = null
        }) { set ->
            scope.launch { onSetAdded(set.entryId, repository.recordSet(set)) }
            dialogEntryUi = null
            dialogType = null
        }
    } else if (activeEntryUi != null && activeType != null) {
        RecordInputDialog(
            type = activeType,
            entryName = activeEntryUi.entry.name,
            prefill = buildPrefill(activeEntryUi, activeType, histories?.get(activeEntryUi.entry.id)),
            onDismiss = {
                dialogEntryUi = null
                dialogType = null
            },
            onConfirm = { value1, bodyweight ->
                val target = value1.toIntOrNull()
                if (activeType == RecordType.SETS && target != null && target < activeEntryUi.sets.size) {
                    reduction = activeEntryUi to target
                } else scope.launch {
                    val entry = activeEntryUi.entry
                    val counts = applyRecord(repository, entry, activeType, value1, bodyweight)
                    if (counts != null) onSetAdded(entry.id, counts)
                }
                dialogEntryUi = null
                dialogType = null
            }
        )
    }

    reduction?.let { (row, target) ->
        AlertDialog(
            onDismissRequest = { reduction = null },
            title = { Text("減少組數？") },
            text = { Text("「${row.entry.name}」將保留前 $target 組，刪除最後 ${row.sets.size - target} 組及其成績。") },
            confirmButton = {
                TextButton(onClick = {
                    reduction = null
                    scope.launch { repository.setTotalSets(row.entry.id, target) }
                }) { Text("確認刪除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { reduction = null }) { Text("取消") } }
        )
    }

    editingSet?.let { set ->
        entryList.firstOrNull { it.entry.id == set.entryId }?.let { row ->
            MeasuredDialog(row, histories?.get(set.entryId), set, { editingSet = null }) { changed ->
                scope.launch { repository.editSet(changed) }
                editingSet = null
            }
        }
    }
}

private data class RecordPrefill(
    val weight: String = "",
    val reps: String = "",
    val time: String = "",
    val sets: String = "",
    val equipment: String = "",
    val bodyweight: Boolean = false
)

private fun buildPrefill(entryUi: EntryUi, type: RecordType, history: ExerciseHistory?): RecordPrefill {
    val entry = entryUi.entry
    val sets = entryUi.sets
    val last = entryUi.recorded.lastOrNull() ?: history?.previous?.firstOrNull()

    val autoBodyweight = entry.equipment?.trim() == "自重"
    val parsedWeight = TargetParser.kgFromEquipment(entry.equipment)
    val parsedReps = measuredDefault(entryUi, history).reps
    val parsedTime = TargetParser.seconds(entry.targetReps)
    val parsedSets = TargetParser.firstNumberAtStart(entry.targetSets)?.toInt()

    val weight = last?.totalLoad?.let { formatWeight(it) }
        ?: parsedWeight?.let { formatWeight(if (pairedLoad(entry.name, entry.equipment)) it * 2 else it) }
        ?: ""
    val reps = last?.reps?.toString() ?: parsedReps?.toString() ?: ""
    val time = last?.durationSec?.toString() ?: parsedTime?.toString() ?: ""
    val bodyweight = last?.isBodyweight ?: autoBodyweight

    return when (type) {
        RecordType.FULL_SET -> error("Use MeasuredDialog for full sets")
        RecordType.WEIGHT -> RecordPrefill(weight = weight, bodyweight = bodyweight)
        RecordType.REPS -> RecordPrefill(reps = reps)
        RecordType.TIME -> RecordPrefill(time = time)
        RecordType.SETS -> RecordPrefill(
            sets = (sets.size.takeIf { it > 0 } ?: parsedSets)?.toString() ?: ""
        )
        RecordType.EQUIPMENT -> RecordPrefill(equipment = entry.equipment ?: "")
    }
}

private suspend fun applyRecord(
    repository: WorkoutRepository,
    entry: EntryEntity,
    type: RecordType,
    value1: String,
    bodyweight: Boolean
): List<EntrySetCount>? = when (type) {
    RecordType.WEIGHT -> if (bodyweight) {
        repository.addSet(entry.id, bodyweight = true)
    } else {
        value1.toDoubleOrNull()?.let { repository.addSet(entry.id, weight = it) }
    }
    RecordType.REPS -> value1.toIntOrNull()?.let { repository.addSet(entry.id, reps = it) }
    RecordType.TIME -> value1.toIntOrNull()?.let { repository.addSet(entry.id, duration = it) }
    RecordType.FULL_SET -> error("Use recordSet for full sets")
    RecordType.SETS -> {
        value1.toIntOrNull()?.takeIf { it >= 0 }?.let { repository.setTotalSets(entry.id, it) }
        null
    }
    RecordType.EQUIPMENT -> {
        if (value1.isNotBlank()) repository.updateEntry(entry.copy(equipment = value1.trim()))
        null
    }
}

@Composable
private fun EntryCard(
    entryUi: EntryUi,
    history: ExerciseHistory?,
    bodyWeightKg: Double,
    dragHandleModifier: Modifier = Modifier,
    onAddRecord: () -> Unit,
    onDuplicateSet: () -> Unit,
    onDeleteEntry: () -> Unit,
    onDeleteSet: (SetEntity) -> Unit,
    onEditSet: (SetEntity) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenVideo: () -> Unit
) {
    val sets = entryUi.sets
    val entry = entryUi.entry
    val totalReps = sets.sumOf { it.totalReps }
    val maxWeight = sets.mapNotNull { it.totalLoad }.maxOrNull()
    val totalTime = sets.sumOf { it.totalSeconds }

    var showInfo by remember(entry.id) { mutableStateOf(false) }
    if (showInfo) {
        EntryInfoDialog(entryUi, history, onDismiss = { showInfo = false })
    }

    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        if (entry.supersetKey != null) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.tertiary)
            )
            Spacer(Modifier.width(6.dp))
        }
        LedgerCard(Modifier.weight(1f)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ExerciseTitle(entry.name, entry.targetParts)
                    entry.supersetKey?.let {
                        Text(
                            "超級組 $it",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                IconButton(onClick = { showInfo = true }) {
                    Icon(Icons.Filled.Info, contentDescription = "查看${entry.name}的動作資訊")
                }
                IconButton(onClick = {}, modifier = dragHandleModifier) {
                    Icon(Icons.Filled.Menu, contentDescription = "拖曳排序")
                }
                IconButton(onClick = onDeleteEntry) {
                    Icon(Icons.Filled.Delete, contentDescription = "刪除動作")
                }
            }

            if (history != null) {
                val records = history.records(entryUi.recorded)
                if (records.isNotEmpty()) {
                    Text("新紀錄 · " + records.joinToString("、"), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary)
                }
            }
            if (entryUi.recorded.isNotEmpty()) {
                val bodyweightCount = sets.count { it.isBodyweight }
                val parts = buildList {
                    add("已完成 ${entryUi.recorded.size} 組")
                    if (totalReps > 0) add("$totalReps 下")
                    maxWeight?.let { add("最高 ${formatWeight(it)} kg") }
                    if (bodyweightCount > 0) add("自重 $bodyweightCount 組")
                    sets.sumOf { it.totalSteps }.takeIf { it > 0 }?.let { add("$it 步") }
                    sets.sumOf { it.meters ?: 0.0 }.takeIf { it > 0 }?.let { add("${formatWeight(it)} 公尺") }
                    if (totalTime > 0) add("$totalTime 秒")
                    val kcal = Calories.displayKcal(Calories.entryKcal(entryUi, bodyWeightKg))
                    if (kcal > 0) add("約 $kcal kcal")
                }
                Text(
                    parts.joinToString(" · "),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Text(
                    "尚未記錄",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            if (sets.isEmpty()) {
                Text(
                    "按「新增紀錄」新增一組",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SetsHeader()
                sets.forEachIndexed { index, set ->
                    SetRow(
                        index = index,
                        set = set,
                        onEdit = { onEditSet(set) },
                        onDelete = { onDeleteSet(set) }
                    )
                }
                Text(
                    "點列編輯",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onAddRecord) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("新增紀錄")
                }
                TextButton(onClick = onDuplicateSet) { Text("＋組") }
                TextButton(onClick = onOpenHistory) { Text("歷史") }
                if (entry.guideAsset != null) {
                    TextButton(onClick = onOpenGuide) { Text("說明") }
                }
                if (entry.videoUrl != null) {
                    IconButton(onClick = onOpenVideo) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "影片")
                    }
                }
            }
        }
        }
    }
}

internal fun EntryUi.infoLines(history: ExerciseHistory?): List<String> = buildList {
    val target = buildString {
        entry.targetSets?.takeIf { it.isNotBlank() }?.let { append(TargetParser.displaySets(it)) }
        entry.targetReps?.takeIf { it.isNotBlank() }?.let {
            if (isNotEmpty()) append(" × ")
            append(it)
        }
        entry.restSec?.takeIf { it.isNotBlank() }?.let {
            if (isNotEmpty()) append(" · ")
            append(TargetParser.displayRest(it))
        }
    }
    if (target.isNotEmpty()) add("建議：$target")
    entry.equipment?.takeIf { it.isNotBlank() }?.let { add("器材：$it") }
    entry.targetParts?.takeIf { it.isNotBlank() }?.let { add("部位：$it") }
    if (history != null) {
        add(history.reference(recorded.size))
        history.best().takeIf { it.isNotEmpty() }?.let { add("各項最佳：$it") }
    }
}

@Composable
private fun EntryInfoDialog(entryUi: EntryUi, history: ExerciseHistory?, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ExerciseTitle(entryUi.entry.name, entryUi.entry.targetParts, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val lines = entryUi.infoLines(history)
                if (lines.isEmpty()) Text("尚無動作資訊")
                lines.forEach { Text(it) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("關閉") } }
    )
}

@Composable
private fun SetsHeader() {
    Text("組別　　訓練紀錄", style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SetRow(
    index: Int,
    set: SetEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${index + 1}", Modifier.width(44.dp))
        Text(set.performance().ifEmpty { "待填寫" }, Modifier.weight(1f))
        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "刪除組",
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

enum class RecordType(val label: String, val hint: String) {
    FULL_SET("完整一組", "依動作記錄重量、左右側、時間或距離"),
    WEIGHT("總重量", "只填合計公斤數，雙啞鈴單支重量請用完整一組"),
    REPS("次數", "新增一列，只填次數"),
    SETS("組數", "調整總組數"),
    TIME("時間", "新增一列，填秒數"),
    EQUIPMENT("器材", "修改本動作的器材")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRecordSheet(
    entryName: String,
    band: Boolean,
    onDismiss: () -> Unit,
    onPick: (RecordType) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                "新增紀錄 · $entryName",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Text(
                "新成績會先填入空白組，點列可再編輯",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            RecordType.entries.filterNot { band && it == RecordType.WEIGHT }.forEach { type ->
                ListItem(
                    headlineContent = { Text(type.label) },
                    supportingContent = { Text(type.hint) },
                    modifier = Modifier.clickable { onPick(type) }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun RecordInputDialog(
    type: RecordType,
    entryName: String,
    prefill: RecordPrefill,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    var value1 by remember {
        mutableStateOf(
            when (type) {
                RecordType.FULL_SET, RecordType.WEIGHT -> prefill.weight
                RecordType.REPS -> prefill.reps
                RecordType.TIME -> prefill.time
                RecordType.SETS -> prefill.sets
                RecordType.EQUIPMENT -> prefill.equipment
            }
        )
    }
    var bodyweight by remember { mutableStateOf(prefill.bodyweight) }
    val validWeight = value1.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } == true
    val canSave = when (type) {
        RecordType.FULL_SET -> false
        RecordType.WEIGHT -> bodyweight || validWeight
        RecordType.REPS, RecordType.TIME -> (value1.toIntOrNull() ?: 0) > 0
        RecordType.SETS -> (value1.toIntOrNull() ?: -1) >= 0
        RecordType.EQUIPMENT -> value1.isNotBlank()
    }

    val title = when (type) {
        RecordType.FULL_SET -> "完整一組"
        RecordType.WEIGHT -> "總重量（kg）"
        RecordType.REPS -> "次數"
        RecordType.SETS -> "組數"
        RecordType.TIME -> "時間（秒）"
        RecordType.EQUIPMENT -> "器材"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$title · $entryName") },
        text = {
            when (type) {
                RecordType.EQUIPMENT -> {
                    Column {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("啞鈴", "壺鈴", "彈力帶", "TRX", "槓片", "自重").forEach { item ->
                                AssistChip(
                                    onClick = { value1 = item },
                                    label = { Text(item) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = value1,
                            onValueChange = { value1 = it },
                            label = { Text("器材名稱") },
                            singleLine = true
                        )
                    }
                }
                RecordType.WEIGHT -> {
                    Column {
                        BodyweightToggle(bodyweight) { bodyweight = it }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = if (bodyweight) "" else value1,
                            onValueChange = { value1 = it },
                            label = { Text("重量（kg）") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            enabled = !bodyweight
                        )
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = value1,
                        onValueChange = { value1 = it },
                        label = {
                            Text(if (type == RecordType.TIME) "秒數" else type.label)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value1, bodyweight) },
                enabled = canSave
            ) { Text("儲存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun BodyweightToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onChange(!checked) }
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text("自重（不計重量）", style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionCopyDatePicker(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Boolean) -> Unit
) {
    var includeResults by rememberSaveable { mutableStateOf(false) }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialEpochDay * 86_400_000L
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onConfirm(millis / 86_400_000L, includeResults)
                    } ?: onDismiss()
                }
            ) { Text("複製到這天") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    ) {
        DatePicker(
            state = state,
            title = {
                Row(
                    Modifier.padding(horizontal = 12.dp).clickable { includeResults = !includeResults },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = includeResults, onCheckedChange = { includeResults = it })
                    Text(if (includeResults) "完整複製（含成績）" else "只複製課表，勾選可包含成績")
                }
            }
        )
    }
}


@Composable
private fun LogFixedHeader(
    dateText: String,
    action: String?,
    onTrain: () -> Unit,
    kcalText: String?
) {
    Surface(tonalElevation = 2.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(dateText, style = MaterialTheme.typography.titleMedium)
                    kcalText?.let {
                        Text("約 $it", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (action != null) {
                    Button(onClick = onTrain, shape = LedgerControlShape) { Text(action) }
                }
            }
            Spacer(Modifier.height(8.dp))
            RestTimerCard()
        }
    }
}

@Composable
private fun SaveSessionAsMenuDialog(
    defaultName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(defaultName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("存為自訂菜單") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "會把目前紀錄中的所有動作、組次、休息與超級組存成一份菜單。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("菜單名稱") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) { Text("儲存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}


@Composable
private fun SelectedDayCard(
    selectedEpochDay: Long,
    sessions: List<SessionSummary>,
    holidays: Holidays,
    onOpenSession: (Long) -> Unit,
    onCopy: (SessionSummary) -> Unit,
    onDelete: (SessionSummary) -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ink = if (dark) Color(0xFFEEF1F0) else Color(0xFF161A1E)
    val textDim = if (dark) Color(0xFF95A3AB) else Color(0xFF5C666D)
    val card = if (dark) Color(0xFF242D34) else Color(0xFFF3F6F5)
    val lineSoft = if (dark) Color(0xFF2C363E) else Color(0xFFD3DAD9)
    val cardRow = MaterialTheme.colorScheme.surface
    val accent = LocalAccentColor.current
    val onAccent = onAccentColor(accent)

    val date = LocalDate.ofEpochDay(selectedEpochDay)
    val today = LocalDate.now()
    val holidayNames = holidays.names(date)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LedgerCardShape)
            .background(card)
            .border(1.dp, lineSoft, LedgerCardShape)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(LedgerStampShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = LedgerDisplayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        lineHeight = 24.sp
                    ),
                    color = onAccent
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${date.monthValue}/${date.dayOfMonth} 週${WEEKDAY_LABELS[date.dayOfWeek.value - 1]}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)
                    val relative = when {
                        days == 0L -> "今天"
                        days == 1L -> "明天"
                        days == -1L -> "昨天"
                        days > 1L -> "$days 天後"
                        else -> "${-days} 天前"
                    }
                    val isToday = days == 0L
                    Box(
                        modifier = Modifier
                            .clip(LedgerStampShape)
                            .background(if (isToday) accent else cardRow)
                            .then(
                                if (isToday) Modifier
                                else Modifier.border(1.dp, lineSoft, LedgerStampShape)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = relative,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) onAccent else textDim,
                            maxLines = 1
                        )
                    }
                }
                if (holidayNames.isNotEmpty()) {
                    Text(
                        text = "國定假日 · ${holidayNames.joinToString("、")}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = if (sessions.isEmpty()) "無紀錄" else "${sessions.size} 筆紀錄",
                style = MaterialTheme.typography.labelMedium,
                color = textDim
            )
        }

        if (sessions.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sessions.forEach { summary ->
                    val name = calendarSessionKey(summary.session.menuName)
                    val color = calendarColor(calendarColorIndex(name))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(LedgerControlShape)
                            .background(cardRow)
                            .border(1.2.dp, lineSoft, LedgerControlShape)
                            .clickable { onOpenSession(summary.session.id) }
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .width(5.dp)
                                .height(40.dp)
                                .clip(LedgerStampShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ink,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(LedgerStampShape)
                                        .background(color)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "訓練",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = calendarOnColor(color),
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${summary.entryCount} 個動作",
                                style = MaterialTheme.typography.labelSmall,
                                color = textDim,
                                maxLines = 1
                            )
                            val note = summary.session.note?.trim().orEmpty()
                            if (note.isNotEmpty()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ink,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(onClick = { onCopy(summary) }) {
                            Text("複製")
                        }
                        IconButton(onClick = { onDelete(summary) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "刪除這筆")
                        }
                    }
                }
            }
        }
    }
}

private val WEEKDAY_LABELS = listOf("一", "二", "三", "四", "五", "六", "日")
