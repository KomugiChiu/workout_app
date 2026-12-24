package com.komugi.workout.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.komugi.workout.ui.components.LedgerCard
import com.komugi.workout.ui.components.LedgerControlShape
import com.komugi.workout.ui.theme.LedgerDisplayFont
import com.komugi.workout.ui.theme.LocalAccentColor
import com.komugi.workout.ui.theme.onAccentColor

@Composable
internal fun RestTimerCard() {
    val timer by RestTimer.state.collectAsState()
    val options by RestTimer.settings.collectAsState()
    var configuring by rememberSaveable { mutableStateOf(false) }
    LedgerCard(Modifier.fillMaxWidth()) {
        val active = timer
        if (active == null) {
            RestStart(options) { configuring = true }
        } else {
            RestControls(active, options) { configuring = true }
        }
    }
    if (configuring) {
        RestOptionsDialog(options) { configuring = false }
    }
}

@Composable
private fun SettingsButton(open: () -> Unit) {
    IconButton(onClick = open) {
        Icon(Icons.Default.Settings, contentDescription = "休息計時設定")
    }
}

@Composable
private fun RestStart(options: RestSettings, open: () -> Unit) {
    Row(
        Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("組間休息", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = { RestTimer.start() },
            shape = LedgerControlShape,
            contentPadding = PaddingValues(horizontal = 14.dp)
        ) { Text("開始 ${options.seconds} 秒") }
        SettingsButton(open)
    }
    Row(
        Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val accent = LocalAccentColor.current
        val scheme = MaterialTheme.colorScheme
        listOf(30, 60, 90, 120).forEach { seconds ->
            val selected = options.seconds == seconds
            Box(
                Modifier.weight(1f)
                    .clip(LedgerControlShape)
                    .background(if (selected) accent else scheme.surfaceVariant)
                    .selectable(selected, role = Role.RadioButton) {
                        RestTimer.configure(options.copy(seconds = seconds))
                    }
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$seconds 秒",
                    color = if (selected) onAccentColor(accent) else scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun RestControls(state: RestState, options: RestSettings, open: () -> Unit) {
    val clock = state.clock
    val finished = state.remaining == 0
    val time = formatClockText(state.remaining)
    val status = when {
        finished -> "休息結束"
        clock.paused -> "已暫停"
        else -> "休息中"
    }
    val progress = state.remaining.toFloat() / clock.totalSec
    val config = LocalConfiguration.current
    val collapsed = options.collapsed || finished
    // 窄螢幕或放大字體時，保留兩列以免壓縮按鈕。
    val oneLine = collapsed && !finished && config.screenWidthDp - 40 >= 300 * config.fontScale
    val accent = LocalAccentColor.current
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (collapsed && !finished) {
            Text(
                time, Modifier.padding(end = 4.dp),
                fontFamily = LedgerDisplayFont, fontSize = 26.sp, fontWeight = FontWeight.Bold
            )
        }
        if (oneLine) {
            TimerActions(state, compact = true)
        } else {
            Text(
                if (collapsed) status else clock.label ?: "組間休息",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            SettingsButton(open)
        }
        if (!finished) {
            IconButton(onClick = { RestTimer.configure(options.copy(collapsed = !collapsed)) }) {
                Icon(
                    if (collapsed) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = if (collapsed) "展開計時器" else "收合計時器"
                )
            }
        }
    }
    if (!collapsed) {
        val size = (config.screenHeightDp / 6).coerceIn(88, 128).dp
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(size),
                color = accent,
                strokeWidth = 7.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(time, fontFamily = LedgerDisplayFont, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(status, style = MaterialTheme.typography.labelMedium)
            }
        }
    } else if (!finished) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
    if (!oneLine) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimerActions(state, compact = false)
        }
    }
}

@Composable
private fun RowScope.TimerActions(state: RestState, compact: Boolean) {
    val finished = state.remaining == 0
    val button = Modifier.weight(1f)
    val padding = PaddingValues(2.dp)
    if (!finished) {
        TextButton(
            onClick = { RestTimer.adjust(-15) }, modifier = button, contentPadding = padding
        ) { Text(if (compact) "−15" else "−15 秒") }
        Button(
            onClick = RestTimer::togglePause,
            modifier = button,
            shape = LedgerControlShape,
            contentPadding = padding
        ) { Text(if (state.clock.paused) "繼續" else "暫停") }
    }
    TextButton(
        onClick = { RestTimer.adjust(15) }, modifier = button, contentPadding = padding
    ) { Text(if (compact) "+15" else "+15 秒") }
    TextButton(
        onClick = RestTimer::skip, modifier = button, contentPadding = padding
    ) { Text(if (finished) "關閉" else "跳過") }
}

@Composable
private fun RestOptionsDialog(options: RestSettings, close: () -> Unit) {
    var seconds by rememberSaveable { mutableStateOf(options.seconds.toString()) }
    var automatic by rememberSaveable { mutableStateOf(options.automatic) }
    var sound by rememberSaveable { mutableStateOf(options.sound) }
    var vibration by rememberSaveable { mutableStateOf(options.vibration) }
    var lastThree by rememberSaveable { mutableStateOf(options.lastThree) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val duration = seconds.toIntOrNull()?.takeIf { it in 1..600 }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("休息計時設定") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = seconds,
                    onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) seconds = it },
                    label = { Text("自訂秒數（1–600）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = duration == null,
                    modifier = Modifier.fillMaxWidth()
                )
                OptionSwitch("新增一組後自動計時", automatic) { automatic = it }
                Text(
                    "只套用於今天的紀錄。優先使用菜單秒數，未指定時使用自訂秒數。超級組每輪結束才開始休息。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(
                    feedback ?: "提示音使用鬧鐘音量。可分開測試，不會更改開關或倒數。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { feedback = RestTimer.previewSound() },
                        modifier = Modifier.weight(1f),
                        shape = LedgerControlShape,
                        contentPadding = PaddingValues(4.dp)
                    ) { Text("測試音效") }
                    OutlinedButton(
                        onClick = { feedback = RestTimer.previewVibration() },
                        modifier = Modifier.weight(1f),
                        shape = LedgerControlShape,
                        contentPadding = PaddingValues(4.dp)
                    ) { Text("測試震動") }
                }
                OptionSwitch("到時音效", sound) { sound = it }
                OptionSwitch("到時震動", vibration) { vibration = it }
                if (vibration) {
                    OptionSwitch("最後 3 秒每秒短震", lastThree) { lastThree = it }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = duration != null,
                onClick = {
                    RestTimer.configure(options.copy(
                        seconds = duration ?: options.seconds,
                        automatic = automatic, sound = sound,
                        vibration = vibration, lastThree = lastThree
                    ))
                    close()
                }
            ) { Text("儲存") }
        },
        dismissButton = { TextButton(onClick = close) { Text("取消") } }
    )
}

@Composable
private fun OptionSwitch(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}
