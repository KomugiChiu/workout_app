package com.komugi.workout.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.komugi.workout.data.ExerciseEntity
import com.komugi.workout.data.WorkoutRepository
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
internal fun ExerciseEditor(
    repository: WorkoutRepository, exercise: ExerciseEntity,
    dismiss: () -> Unit, saved: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(exercise.name) }
    var parts by rememberSaveable { mutableStateOf(exercise.parts.orEmpty()) }
    var gear by rememberSaveable { mutableStateOf(exercise.equipment.orEmpty()) }
    var instructions by rememberSaveable { mutableStateOf(exercise.instructions.orEmpty()) }
    var warning by rememberSaveable { mutableStateOf(exercise.warning.orEmpty()) }
    var aliases by rememberSaveable { mutableStateOf(exercise.aliases.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(exercise.personalNote.orEmpty()) }
    var rest by rememberSaveable { mutableStateOf(exercise.defaultRestSec?.toString().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val validRest = rest.isBlank() || rest.toIntOrNull() in 0..600
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(when {
            exercise.id == 0L -> "新增自訂動作"
            exercise.isCustom -> "編輯自訂動作"
            else -> exercise.name
        }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (exercise.isCustom) {
                    OutlinedTextField(name, { name = it; error = null }, label = { Text("動作名稱") }, singleLine = true)
                    OutlinedTextField(parts, { parts = it }, label = { Text("主要部位、輔助部位") }, singleLine = true)
                    OutlinedTextField(gear, { gear = it }, label = { Text("器材（例如 8kg × 2）") }, singleLine = true)
                    OutlinedTextField(instructions, { instructions = it }, label = { Text("步驟（每行一步）") })
                    OutlinedTextField(warning, { warning = it }, label = { Text("注意事項") })
                }
                OutlinedTextField(aliases, { aliases = it }, label = { Text("別名、英文關鍵字") })
                OutlinedTextField(rest, { rest = it }, label = { Text("預設休息秒數") },
                    supportingText = { Text("新增動作時套用，0 至 600 秒。留白沿用原設定。") },
                    isError = !validRest, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(note, { note = it }, label = { Text("個人筆記（訓練時顯示）") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving && validRest && name.isNotBlank(), onClick = {
                saving = true
                scope.launch {
                    fun clean(text: String) = text.trim().ifBlank { null }
                    try {
                        saved(repository.saveExercise(exercise.copy(
                            name = name.trim(), parts = clean(parts), equipment = clean(gear),
                            instructions = clean(instructions), warning = clean(warning), aliases = clean(aliases),
                            personalNote = clean(note), defaultRestSec = rest.toIntOrNull()
                        )))
                    } catch (e: IllegalArgumentException) {
                        error = e.message
                    } finally { saving = false }
                }
            }) { Text("儲存") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("取消") } }
    )
}

@Composable
internal fun AddToTraining(
    repository: WorkoutRepository, exercise: ExerciseEntity,
    dismiss: () -> Unit, open: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    val today = LocalDate.now().toEpochDay()
    val sessions by remember(repository) { repository.observeSummaries() }.collectAsState(initial = emptyList())
    var saving by remember { mutableStateOf(false) }
    fun add(id: Long?) {
        if (saving) return
        saving = true
        scope.launch { open(repository.addLibraryExercise(exercise, id, today)) }
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("加入今日訓練") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                sessions.filter { it.session.dateEpochDay == today && it.session.finishedAt == null }.forEach {
                    TextButton(onClick = { add(it.session.id) }, enabled = !saving) {
                        Text("${it.session.menuName ?: "自由訓練"} · ${it.entryCount} 個動作 · #${it.session.id}")
                    }
                }
                TextButton(onClick = { add(null) }, enabled = !saving) { Text("＋ 建立新的自由訓練") }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("取消") } }
    )
}
