package com.komugi.workout.ui.log

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.komugi.workout.data.*
import com.komugi.workout.ui.components.LedgerControlShape
import com.komugi.workout.util.TargetParser
import com.komugi.workout.util.formatWeight

private enum class Load(val label: String) {
    SINGLE("總重量"), PAIR("雙啞鈴"), BODY("自重"), BAND("彈力帶")
}

internal fun measuredDefault(row: EntryUi, history: ExerciseHistory?): SetEntity {
    val entry = row.entry
    val prior = history?.previous?.getOrNull(row.recorded.size) ?: row.recorded.lastOrNull()
        ?: history?.previous?.lastOrNull()
    val draft = suggestedSet(row, history)
    val gear = entry.equipment.orEmpty()
    val text = entry.targetReps.orEmpty()
    val measure = measureFor(entry.name, text)
    val paired = prior?.takeIf { it.weightKg != null }?.loadCount ?: if (pairedLoad(entry.name, gear)) 2 else 1
    val band = gear.isBand || (prior?.resistance != null && (gear.isBlank() || gear.contains("帶")))
    val body = draft.bodyweight && !band && measure != Measure.CARDIO
    val target = TargetParser.firstNumberAtStart(text)?.toInt()
    val amount = when (measure) {
        Measure.STEPS -> prior?.steps ?: target
        Measure.TIME -> prior?.durationSec ?: target
        Measure.DISTANCE, Measure.CARDIO -> null
        else -> draft.count
    }
    val sides = entry.name.isSingleSide || Regex("/[側邊腿]").containsMatchIn(text) || prior?.rightCount != null
    val seconds = measure == Measure.TIME || (draft.timed && measure == Measure.REPS)
    return SetEntity(
        entryId = entry.id, setIndex = row.recorded.size + 1,
        weightKg = if (band || body) null else draft.weight,
        loadCount = if (band || body) 1 else paired,
        isBodyweight = body,
        reps = amount.takeIf { !seconds && measure in listOf(Measure.REPS, Measure.HOLD) },
        durationSec = when {
            seconds -> amount
            measure == Measure.CARDIO -> prior?.durationSec ?: TargetParser.seconds(text)
            else -> null
        },
        steps = amount.takeIf { measure == Measure.STEPS },
        meters = when (measure) {
            Measure.DISTANCE -> prior?.meters ?: target?.toDouble()
            Measure.CARDIO -> prior?.meters ?: target?.toDouble()?.takeIf { text.contains("公尺") }
            else -> null
        },
        rightCount = if (sides && amount != null) prior?.rightCount ?: amount else null,
        resistance = if (band) prior?.resistance ?: gear else null,
        holdSec = if (measure == Measure.HOLD) prior?.holdSec ?:
            Regex("""每點\s*(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 1 else null
    )
}

@Composable
private fun <T> Choice(label: String, choices: List<T>, title: (T) -> String, choose: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, shape = LedgerControlShape,
            contentPadding = PaddingValues(horizontal = 10.dp)) { Text("$label ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEach { value ->
                DropdownMenuItem(text = { Text(title(value)) }, onClick = { open = false; choose(value) })
            }
        }
    }
}

@Composable
internal fun MeasuredFields(
    initial: SetEntity, entry: EntryEntity, button: String, saving: Boolean,
    editing: Boolean = false, onSave: (SetEntity) -> Unit
) {
    val base = measureFor(entry.name, entry.targetReps)
    val gear = entry.equipment.orEmpty()
    if (gear.isNotBlank()) Text("器材　$gear", style = MaterialTheme.typography.bodySmall)
    var mode by rememberSaveable { mutableStateOf(when {
        initial.steps != null -> Measure.STEPS
        initial.meters != null && initial.durationSec != null -> Measure.CARDIO
        initial.meters != null -> Measure.DISTANCE
        initial.holdSec != null || base == Measure.HOLD -> Measure.HOLD
        initial.durationSec != null && initial.reps == null -> if (base == Measure.CARDIO) base else Measure.TIME
        initial.reps != null || (editing && initial.weightKg != null) -> Measure.REPS
        else -> base
    }) }
    var load by rememberSaveable { mutableStateOf(when {
        initial.isBodyweight -> Load.BODY
        initial.resistance != null -> Load.BAND
        initial.loadCount == 2 -> Load.PAIR
        else -> Load.SINGLE
    }) }
    var sides by rememberSaveable { mutableStateOf(initial.rightCount != null ||
        (!editing && (entry.name.isSingleSide || Regex("/[側邊腿]").containsMatchIn(entry.targetReps.orEmpty())))) }
    var weight by rememberSaveable { mutableStateOf(initial.weightKg?.let(::formatWeight).orEmpty()) }
    var band by rememberSaveable { mutableStateOf(initial.resistance.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf((initial.steps ?: initial.reps ?: initial.durationSec)?.toString().orEmpty()) }
    var right by rememberSaveable { mutableStateOf(initial.rightCount?.toString().orEmpty()) }
    var distance by rememberSaveable { mutableStateOf(initial.meters?.let(::formatWeight).orEmpty()) }
    var hold by rememberSaveable { mutableStateOf(initial.holdSec?.toString().orEmpty()) }
    var extraTime by rememberSaveable { mutableStateOf(if (initial.reps != null) initial.durationSec?.toString().orEmpty() else "") }
    val separate = sides && mode in listOf(Measure.TIME, Measure.REPS, Measure.STEPS, Measure.HOLD)
    val weighted = (load == Load.SINGLE || load == Load.PAIR) && mode != Measure.CARDIO
    val kg = weight.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
    val count = amount.toIntOrNull()?.takeIf { it > 0 }
    val other = right.toIntOrNull()?.takeIf { it > 0 }
    val meters = distance.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    val holdSeconds = hold.toIntOrNull()?.takeIf { it > 0 }
    val reps = mode == Measure.REPS || mode == Measure.HOLD
    val unit = when (mode) {
        Measure.STEPS -> "步數"
        Measure.TIME, Measure.CARDIO -> "秒數"
        else -> "次數"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (mode != Measure.CARDIO) Choice(load.label, Load.entries, { it.label }) { load = it }
        Choice(mode.label, Measure.entries, { it.label }) {
            if (mode != it) { mode = it; amount = ""; right = ""; extraTime = "" }
        }
    }
    if (weighted) {
        StepField(if (load == Load.PAIR) "單支 kg" else "重量 kg（選填）", weight, true, { weight = it }) {
            weight = formatWeight(((kg ?: 0.0) + it * 0.5).coerceAtLeast(0.0))
        }
        if (load == Load.PAIR && kg != null) Text("兩支合計 ${formatWeight(kg * 2)} kg", style = MaterialTheme.typography.bodySmall)
    } else if (load == Load.BAND) {
        OutlinedTextField(value = band, onValueChange = { band = it }, singleLine = true,
            label = { Text("阻力等級或色帶") }, modifier = Modifier.fillMaxWidth())
    }
    if (mode != Measure.DISTANCE) {
        if (mode != Measure.CARDIO) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(sides, { sides = it })
                Text("左右分開記錄", style = MaterialTheme.typography.bodyMedium)
            }
        }
        StepField(if (separate) "左側$unit" else unit, amount, false, { amount = it }) {
            amount = ((count ?: 0).toLong() + it).coerceIn(1, Int.MAX_VALUE.toLong()).toString()
        }
        if (separate) StepField("右側$unit", right, false, { right = it }) {
            right = ((other ?: count ?: 0).toLong() + it).coerceIn(1, Int.MAX_VALUE.toLong()).toString()
        }
    }
    if (mode == Measure.DISTANCE || mode == Measure.CARDIO) {
        StepField("距離（公尺）", distance, true, { distance = it }) {
            distance = formatWeight(((meters ?: 0.0) + it).coerceAtLeast(0.0))
        }
    }
    if (mode == Measure.HOLD) {
        StepField("每點停留秒數", hold, false, { hold = it }) {
            hold = ((holdSeconds ?: 0) + it).coerceAtLeast(1).toString()
        }
    }
    if (editing && reps) {
        StepField("額外秒數（選填）", extraTime, false, { extraTime = it }) {
            extraTime = ((extraTime.toIntOrNull() ?: 0) + it).coerceAtLeast(0).toString()
        }
    }
    val valid = (!weighted || weight.isBlank() || kg != null) && (mode == Measure.CARDIO || load != Load.BAND || band.isNotBlank()) &&
        (!separate || other != null) && (mode != Measure.HOLD || holdSeconds != null) &&
        (extraTime.isBlank() || (extraTime.toIntOrNull() ?: -1) >= 0) && when (mode) {
            Measure.DISTANCE -> meters != null
            Measure.CARDIO -> count != null && (distance.isBlank() || meters != null)
            else -> count != null || (editing && amount.isBlank() && mode == Measure.REPS && !separate &&
                ((weighted && kg != null) || load == Load.BODY))
        }
    Button(
        enabled = valid && !saving, shape = LedgerControlShape,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        onClick = {
            onSave(initial.copy(
                weightKg = kg.takeIf { weighted }, loadCount = if (weighted && load == Load.PAIR) 2 else 1,
                isBodyweight = mode != Measure.CARDIO && load == Load.BODY,
                resistance = band.trim().takeIf { mode != Measure.CARDIO && load == Load.BAND },
                reps = count.takeIf { reps }, steps = count.takeIf { mode == Measure.STEPS },
                durationSec = if (mode == Measure.TIME || mode == Measure.CARDIO) count else extraTime.toIntOrNull(),
                rightCount = other.takeIf { separate }, holdSec = holdSeconds.takeIf { mode == Measure.HOLD },
                meters = meters.takeIf { mode == Measure.DISTANCE || mode == Measure.CARDIO }
            ))
        }
    ) { Text(button) }
}

@Composable
internal fun MeasuredDialog(row: EntryUi, history: ExerciseHistory?, edit: SetEntity?,
                            dismiss: () -> Unit, confirm: (SetEntity) -> Unit) {
    val initial = remember { edit?.takeIf { it.isRecorded } ?: measuredDefault(row, history) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(row.entry.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MeasuredFields(initial, row.entry, "儲存", false, edit != null) {
                    confirm(if (edit != null) it.copy(id = edit.id, setIndex = edit.setIndex) else it)
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("取消") } }
    )
}
