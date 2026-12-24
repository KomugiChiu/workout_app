package com.komugi.workout.ui.log

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.komugi.workout.data.EntryUi
import com.komugi.workout.data.SessionEntity
import com.komugi.workout.data.SessionUi
import com.komugi.workout.data.SetEntity
import com.komugi.workout.data.WorkoutRepository
import com.komugi.workout.ui.components.ExerciseTitle
import com.komugi.workout.ui.components.LedgerCard
import com.komugi.workout.ui.components.LedgerControlShape
import com.komugi.workout.ui.theme.LedgerDisplayFont
import com.komugi.workout.ui.theme.komugiTopAppBarColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
internal fun rememberHistories(repository: WorkoutRepository, sessionId: Long): Map<Long, ExerciseHistory>? {
    val histories by remember(repository, sessionId) {
        repository.observePreviousSets(sessionId).distinctUntilChanged()
            .map(::exerciseHistories).flowOn(Dispatchers.Default)
    }.collectAsState(initial = null)
    return histories
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrainingScreen(
    data: SessionUi,
    histories: Map<Long, ExerciseHistory>?,
    repository: WorkoutRepository,
    onBack: () -> Unit,
    onDetails: () -> Unit,
    onFinished: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val session = data.session
    val entries = data.entries
    val library by remember(repository) { repository.observeExercises() }.collectAsState(initial = emptyList())
    val goal = entries.sumOf { it.goal }
    val done = entries.sumOf { it.recorded.size.coerceAtMost(it.goal) }
    var choice by rememberSaveable(session.id) { mutableStateOf<Long?>(null) }
    val current = entries.find { it.entry.id == choice } ?: nextExercise(entries)
    var selecting by remember { mutableStateOf(false) }
    var ending by remember { mutableStateOf(false) }
    var saving by remember(entries) { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(current?.entry?.id, current?.recorded?.size) { scroll.scrollTo(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(session.menuName ?: "自由訓練", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = komugiTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回，保留訓練進度")
                    }
                },
                actions = {
                    val colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)
                    TextButton(onClick = onDetails, enabled = !saving, colors = colors) { Text("明細") }
                    TextButton(onClick = { ending = true }, enabled = !saving, colors = colors) { Text("結束") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(scroll).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("已完成 $done / $goal 組", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                WorkoutClock(session)
            }
            LinearProgressIndicator(
                progress = { if (goal == 0) 0f else done.toFloat() / goal },
                modifier = Modifier.fillMaxWidth()
            )
            val timer by RestTimer.state.collectAsState()
            if (timer != null) RestTimerCard()
            if (histories == null) {
                CircularProgressIndicator()
            } else if (current != null) {
                val history = histories[current.entry.id]
                val next = nextExercise(entries, current.entry.id)
                library.firstOrNull { it.id == current.entry.exerciseId }?.personalNote?.let {
                    Text("我的筆記　$it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                key(current.entry.id, current.recorded.size) {
                    SetInput(current, history, saving) { set ->
                        if (saving) return@SetInput
                        focus.clearFocus()
                        saving = true
                        scope.launch {
                            try {
                                val counts = repository.recordSet(set)
                                val plan = restAfterSet(RestTimer.settings.value, true, set.entryId, counts)
                                if (next != null && plan != null) RestTimer.start(plan.seconds, plan.label)
                                else RestTimer.skip()
                                choice = null
                                if (history != null) {
                                    val before = history.records(current.recorded)
                                    val improvements = history.records(current.recorded + set) - before
                                    if (improvements.isNotEmpty()) {
                                        Toast.makeText(context, "新紀錄 · " + improvements.joinToString("、"), Toast.LENGTH_LONG).show()
                                    }
                                }
                            } catch (error: android.database.SQLException) {
                                saving = false
                                Toast.makeText(context, "這一組未儲存，請重試", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                Text(
                    if (next == null) "這是最後一組" else "接下來　${next.entry.name}",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(if (goal == 0) "請先從明細新增動作" else "今天的目標都完成了！",
                    style = MaterialTheme.typography.titleLarge)
                Button(onClick = { ending = true }, modifier = Modifier.fillMaxWidth(), shape = LedgerControlShape) {
                    Text("結束訓練並查看總結")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box {
                    TextButton(onClick = { selecting = true }, enabled = entries.isNotEmpty() && !saving) {
                        Text(if (current == null) "再做一組" else "選擇動作")
                    }
                    DropdownMenu(expanded = selecting, onDismissRequest = { selecting = false }) {
                        entries.forEach { row ->
                            DropdownMenuItem(
                                text = { Text("${row.entry.name}　${row.recorded.size} / ${row.goal}") },
                                onClick = { choice = row.entry.id; selecting = false }
                            )
                        }
                    }
                }
                if (current != null) {
                    TextButton(onClick = { ending = true }, enabled = !saving) { Text("結束訓練") }
                }
            }
            if (timer == null) RestTimerCard()
        }
    }
    if (ending) {
        AlertDialog(
            onDismissRequest = { ending = false },
            title = { Text("結束訓練？") },
            text = { Text("已完成 $done / $goal 組。結束後會停止計時，仍可從明細修改紀錄。") },
            confirmButton = {
                TextButton(onClick = {
                    ending = false
                    onFinished()
                }) { Text("結束並查看總結") }
            },
            dismissButton = { TextButton(onClick = { ending = false }) { Text("繼續訓練") } }
        )
    }
}

@Composable
private fun WorkoutClock(session: SessionEntity) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session.id) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    Text(formatClockText(session.elapsedSeconds(now)), fontFamily = LedgerDisplayFont,
        style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun SetInput(
    row: EntryUi,
    history: ExerciseHistory?,
    saving: Boolean,
    onComplete: (SetEntity) -> Unit
) {
    val entry = row.entry
    val initial = remember { measuredDefault(row, history) }
    LedgerCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExerciseTitle(entry.name, entry.targetParts, style = MaterialTheme.typography.titleLarge)
            val number = row.recorded.size + 1
            val group = entry.supersetKey?.let { "超級組 $it · " }.orEmpty()
            Text("${group}第 $number 組" + (entry.targetReps?.let { "　目標 $it" } ?: ""))
            history?.let {
                Text(it.reference(number - 1), style = MaterialTheme.typography.bodyMedium)
                val best = it.best()
                if (best.isNotEmpty()) Text("各項最佳　$best", style = MaterialTheme.typography.bodySmall)
            }
            MeasuredFields(initial, entry, "完成這一組", saving, onSave = onComplete)
        }
    }
}

@Composable
internal fun StepField(
    label: String,
    value: String,
    decimal: Boolean,
    onEdit: (String) -> Unit,
    step: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { step(-1) }, modifier = Modifier.width(48.dp), contentPadding = PaddingValues(0.dp)) {
            Text("−", style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(
            value = value,
            onValueChange = onEdit,
            label = { Text(label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { step(1) }, modifier = Modifier.width(48.dp), contentPadding = PaddingValues(0.dp)) {
            Text("＋", style = MaterialTheme.typography.headlineSmall)
        }
    }
}
