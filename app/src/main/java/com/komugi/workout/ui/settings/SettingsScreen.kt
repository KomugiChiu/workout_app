package com.komugi.workout.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.komugi.workout.data.BackupFile
import com.komugi.workout.data.WorkoutRepository
import com.komugi.workout.ui.log.RestTimer
import java.time.Instant
import java.time.ZoneId
import com.komugi.workout.ui.components.LedgerCard
import com.komugi.workout.ui.components.LedgerControlShape
import com.komugi.workout.ui.components.LedgerShadowSize
import com.komugi.workout.ui.components.LedgerStampShape
import com.komugi.workout.ui.theme.LedgerDefaultAccent
import com.komugi.workout.ui.theme.LedgerInk
import com.komugi.workout.ui.theme.ThemeManager
import com.komugi.workout.ui.theme.accentHex
import com.komugi.workout.ui.theme.onAccentColor
import com.komugi.workout.ui.theme.ThemeMode
import com.komugi.workout.ui.theme.komugiTopAppBarColors
import com.komugi.workout.util.openUrl
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: WorkoutRepository,
    themeManager: ThemeManager
) {
    val currentMode by themeManager.mode.collectAsState()
    val currentAccent by themeManager.accent.collectAsState()
    var showColorPicker by remember { mutableStateOf(false) }
    var backupPrompt by remember { mutableStateOf<BackupPrompt?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val text = repository.exportBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(text.toByteArray(Charsets.UTF_8))
                        } ?: error("無法寫入檔案")
                    }
                }.onSuccess {
                    Toast.makeText(context, "已匯出備份", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(
                        context,
                        "匯出失敗：${it.message ?: "未知錯誤"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val hasRestore by remember(repository) { repository.observeRestoreAvailable() }
        .collectAsState(initial = false)
    var preview by remember { mutableStateOf<BackupFile?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun backupTask(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
            } catch (error: Exception) {
                Toast.makeText(context, "備份操作失敗：${error.message}", Toast.LENGTH_LONG).show()
            } finally {
                busy = false
            }
        }
    }

    fun previewImport(uri: Uri?) = backupTask {
        preview = withContext(Dispatchers.IO) {
            if (uri == null) repository.previewRestore()
            else {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() } ?: error("無法讀取檔案")
                repository.previewBackup(text)
            }
        }
    }

    preview?.let { backup ->
        val date = if (backup.exportedAt > 0) {
            Instant.ofEpochMilli(backup.exportedAt).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        } else "未知"
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("確認還原備份？") },
            text = {
                Text(
                    "備份日期　$date\n訓練 ${backup.sessions.size} 筆 · 組數 ${backup.sets.size} 筆\n" +
                        "自訂菜單 ${backup.menus.count { it.isCustom }} 份 · 身體數據 ${backup.bodyMetrics.size} 筆\n\n" +
                        "會覆蓋目前資料，並保留覆蓋前的本機副本。只保留最近一次。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    preview = null
                    backupTask {
                        withContext(Dispatchers.IO) { repository.importBackup(backup) }
                        RestTimer.skip()
                        Toast.makeText(context, "已還原，可在選項復原", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("覆蓋並還原") }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("取消") } }
        )
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) previewImport(uri)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("選項") }, colors = komugiTopAppBarColors()) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("主要顏色", style = MaterialTheme.typography.titleMedium)
            }

            item {
                LedgerCard(
                    onClick = { showColorPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(LedgerStampShape)
                                .background(currentAccent)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("目前主要顏色", style = MaterialTheme.typography.titleMedium)
                            Text(
                                accentHex(currentAccent) +
                                    if (currentAccent.value == LedgerDefaultAccent.value) " · 預設" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "調色",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (currentAccent.value != LedgerDefaultAccent.value) {
                item {
                    TextButton(onClick = { themeManager.resetAccent() }) {
                        Text("恢復預設 #36E0CF")
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("外觀模式", style = MaterialTheme.typography.titleMedium)
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = currentMode == mode,
                            onClick = { themeManager.setMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("資料備份", style = MaterialTheme.typography.titleMedium)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        elevation = ButtonDefaults.buttonElevation(hoveredElevation = LedgerShadowSize),
                        onClick = { backupPrompt = BackupPrompt.EXPORT },
                        modifier = Modifier.weight(1f),
                        shape = LedgerControlShape,
                        border = BorderStroke(1.5.dp, LedgerInk)
                    ) {
                        Text("匯出備份")
                    }
                    OutlinedButton(
                        onClick = { backupPrompt = BackupPrompt.IMPORT },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = LedgerControlShape
                    ) {
                        Text("匯入備份")
                    }
                }
                if (busy) Text("處理中…")
                if (hasRestore) {
                    TextButton(onClick = { previewImport(null) }, enabled = !busy) {
                        Text("復原至上次匯入前")
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Text("關於", style = MaterialTheme.typography.titleMedium)
            }
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            openUrl(context, "https://github.com/KomugiChiu/workout_app")
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Komugi Workout", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "v1.0 · github.com/KomugiChiu/workout_app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    backupPrompt?.let { action ->
        AlertDialog(
            onDismissRequest = { backupPrompt = null },
            title = {
                Text(if (action == BackupPrompt.EXPORT) "匯出備份？" else "匯入備份？")
            },
            text = {
                Text(
                    if (action == BackupPrompt.EXPORT) {
                        "將目前所有訓練、菜單、動作與身體數據匯出成 JSON 檔。"
                    } else {
                        "選擇檔案後可先預覽，確認還原才會覆蓋資料。"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        backupPrompt = null
                        when (action) {
                            BackupPrompt.EXPORT -> exportLauncher.launch(
                                "komugi-backup-${LocalDate.now()}.json"
                            )
                            BackupPrompt.IMPORT -> importLauncher.launch(
                                arrayOf(
                                    "application/json",
                                    "text/plain",
                                    "application/octet-stream"
                                )
                            )
                        }
                    }
                ) {
                    Text(if (action == BackupPrompt.EXPORT) "匯出" else "選擇備份檔")
                }
            },
            dismissButton = {
                TextButton(onClick = { backupPrompt = null }) { Text("取消") }
            }
        )
    }

    if (showColorPicker) {
        AccentColorPickerDialog(
            initial = currentAccent,
            onDismiss = { showColorPicker = false },
            onConfirm = {
                themeManager.setAccent(it)
                showColorPicker = false
            }
        )
    }
}


private enum class BackupPrompt { EXPORT, IMPORT }

@Composable
private fun AccentColorPickerDialog(
    initial: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit
) {
    fun channel(v: Float): Int = (v * 255f + 0.5f).toInt().coerceIn(0, 255)
    var red by remember { mutableStateOf(channel(initial.red)) }
    var green by remember { mutableStateOf(channel(initial.green)) }
    var blue by remember { mutableStateOf(channel(initial.blue)) }
    val picked = Color(red / 255f, green / 255f, blue / 255f)
    val onPicked = onAccentColor(picked)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("主要顏色・RGB 調色盤") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(LedgerControlShape)
                        .background(picked),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = accentHex(picked),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = onPicked
                    )
                }

                RgbChannelRow(
                    label = "R",
                    value = red,
                    tint = Color(0xFFE53935),
                    onChange = { red = it }
                )
                RgbChannelRow(
                    label = "G",
                    value = green,
                    tint = Color(0xFF43A047),
                    onChange = { green = it }
                )
                RgbChannelRow(
                    label = "B",
                    value = blue,
                    tint = Color(0xFF1E88E5),
                    onChange = { blue = it }
                )

                Text(
                    "常用色",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        LedgerDefaultAccent,
                        Color(0xFFB8E62E),
                        Color(0xFFE86A2C),
                        Color(0xFF3E7CB1),
                        Color(0xFF9C5AA8),
                        Color(0xFFC24D5A)
                    ).forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(LedgerStampShape)
                                .background(preset)
                                .clickable {
                                    red = channel(preset.red)
                                    green = channel(preset.green)
                                    blue = channel(preset.blue)
                                }
                        )
                    }
                }

                TextButton(
                    onClick = {
                        red = channel(LedgerDefaultAccent.red)
                        green = channel(LedgerDefaultAccent.green)
                        blue = channel(LedgerDefaultAccent.blue)
                    }
                ) {
                    Text("恢復預設 #36E0CF")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picked) }) { Text("套用") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun RgbChannelRow(
    label: String,
    value: Int,
    tint: Color,
    onChange: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.width(20.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tint
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint
            )
        )
        Text(
            text = value.toString(),
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
