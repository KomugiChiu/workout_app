package com.komugi.workout.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder
import com.komugi.workout.data.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.komugi.workout.ui.log.performance
import com.komugi.workout.ui.log.exerciseHistories
import com.komugi.workout.ui.components.muscleGroupsIn
import kotlinx.coroutines.launch
import com.komugi.workout.ui.components.ExerciseMeta
import com.komugi.workout.ui.components.LedgerCard
import com.komugi.workout.ui.components.MajorMuscleGroup
import com.komugi.workout.ui.components.MuscleGroup
import com.komugi.workout.ui.components.PrimaryMuscleDot
import com.komugi.workout.ui.components.majorMuscleGroupsIn
import com.komugi.workout.ui.components.muscleGroupLabel
import com.komugi.workout.ui.components.primaryMajorMuscleGroup
import com.komugi.workout.ui.theme.komugiTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseLibraryScreen(
    repository: WorkoutRepository,
    onBack: () -> Unit,
    onOpenExercise: (Long) -> Unit
) {
    val exercises by remember(repository) { repository.observeExercises() }.collectAsState(initial = emptyList())
    var search by rememberSaveable { mutableStateOf("") }
    var majorCategory by rememberSaveable { mutableStateOf<MajorMuscleGroup?>(null) }
    var category by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
    var excludeCategory by rememberSaveable { mutableStateOf(false) }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var location by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val recent by remember(repository) { repository.observeRecentExerciseIds() }.collectAsState(initial = emptyList())
    var group by rememberSaveable { mutableStateOf("全部") }
    var pattern by rememberSaveable { mutableStateOf<String?>(null) }
    var equipment by rememberSaveable { mutableStateOf(listOf<String>()) }
    var adding by rememberSaveable { mutableStateOf(false) }
    if (adding) ExerciseEditor(repository, ExerciseEntity(name = "", isCustom = true), { adding = false }) {
        adding = false
        onOpenExercise(it)
    }
    var showTags by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(
        exercises, search, majorCategory, category, excludeCategory,
        type, location, equipment, group, pattern, recent
    ) {
        val keyword = search.trim()
        exercises.filter { exercise ->
            (group != "收藏" || exercise.favorite) &&
                (group != "最近" || exercise.id in recent) &&
                (group != "自訂" || exercise.isCustom) &&
                (pattern == null || exercise.pattern == pattern) &&
                (equipment.isEmpty() || ExerciseMeta.equipmentCategoryList(exercise.equipment).any { it in equipment }) &&
                (majorCategory == null ||
                primaryMajorMuscleGroup(exercise.parts) == majorCategory) &&
                ExerciseMeta.matchesLibraryFilter(
                    exercise = exercise,
                    keyword = keyword,
                    category = category,
                    excludeCategory = excludeCategory,
                    type = type,
                    location = location,
                    equipment = null
                )
        }.let { results -> if (group == "最近") results.sortedBy { recent.indexOf(it.id) } else results }
    }
    val hasFilter = search.isNotBlank() || majorCategory != null || category != null ||
        type != null || location != null || equipment.isNotEmpty() || group != "全部" || pattern != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("動作庫") },
                actions = {
                    TextButton(onClick = { adding = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) {
                        Text("＋ 自訂")
                    }
                },
                colors = komugiTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("搜尋動作、英文或別名") },
                    singleLine = true
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("全部", "收藏", "最近", "自訂").forEach { tab ->
                        FilterChip(group == tab, { group = tab }, { Text(tab) })
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pattern ?: equipment.joinToString("、").ifEmpty { "部位、模式與器材" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showTags = !showTags }) {
                        Text(if (showTags) "收起篩選" else "進階篩選")
                    }
                }
            }
            if (showTags) {
                item {
                    LibraryFilterRow(
                        title = "主要部位",
                        options = listOf<MajorMuscleGroup?>(null) + MajorMuscleGroup.entries,
                        selected = majorCategory,
                        label = { it?.label ?: "全部" },
                        onSelect = { majorCategory = it }
                    )
                }
                item {
                    LibraryFilterRow(
                        title = "詳細肌群",
                        options = listOf<MuscleGroup?>(null) + MuscleGroup.entries,
                        selected = category,
                        label = { it?.let { group -> muscleGroupLabel(group) } ?: "全部" },
                        onSelect = { category = it },
                        titleSuffix = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = excludeCategory,
                                    onCheckedChange = { excludeCategory = it }
                                )
                                Text(
                                    "排除",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
                item {
                    LibraryFilterRow(
                        title = "動作模式",
                        options = listOf<String?>(null) + exercises.map { it.pattern }.distinct().sorted(),
                        selected = pattern, label = { it ?: "全部" }, onSelect = { pattern = it }
                    )
                }
                item {
                    LibraryFilterRow(
                        title = "型態",
                        options = listOf<String?>(null) + ExerciseMeta.movementTypes,
                        selected = type,
                        label = { it?.let { value -> ExerciseMeta.movementTypeLabel(value) } ?: "全部" },
                        onSelect = { type = it }
                    )
                }
                item {
                    LibraryFilterRow(
                        title = "地點",
                        options = listOf<String?>(null) + ExerciseMeta.locations,
                        selected = location,
                        label = { it?.let { value -> ExerciseMeta.locationLabel(value) } ?: "全部" },
                        onSelect = { location = it }
                    )
                }
                item {
                    Text("器材（符合任一項）", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExerciseMeta.equipmentCategories.forEach { gear ->
                            FilterChip(gear in equipment, {
                                equipment = if (gear in equipment) equipment - gear else equipment + gear
                            }, { Text(gear) })
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "共 ${filtered.size} 個動作",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasFilter) {
                        TextButton(
                            onClick = {
                                search = ""
                                majorCategory = null
                                category = null
                                excludeCategory = false
                                type = null
                                location = null
                                equipment = emptyList()
                                group = "全部"
                                pattern = null
                            }
                        ) { Text("清除") }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    LedgerCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("沒有符合的動作", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { exercise ->
                    ExerciseLibraryRow(
                        exercise = exercise,
                        toggle = { scope.launch { repository.toggleFavorite(exercise.id) } },
                        onClick = { onOpenExercise(exercise.id) }
                    )
                }
            }
        }
    }
}

/**
 * 用瀏覽器搜尋動作名稱；沒有可處理的瀏覽器時不做任何事。
 */
private fun openWebSearch(context: Context, name: String) {
    val query = URLEncoder.encode(name, Charsets.UTF_8.name())
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.google.com/search?q=$query")
    )
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> LibraryFilterRow(
    title: String,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T?) -> Unit,
    titleSuffix: (@Composable () -> Unit)? = null
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            titleSuffix?.invoke()
        }
        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(label(option)) }
                )
            }
        }
    }
}

@Composable
private fun FavoriteButton(favorite: Boolean, toggle: () -> Unit) {
    IconButton(onClick = toggle, modifier = Modifier.semantics {
        contentDescription = if (favorite) "取消收藏" else "加入收藏"
    }) {
        Text(if (favorite) "★" else "☆", style = MaterialTheme.typography.headlineSmall,
            color = LocalContentColor.current)
    }
}

@Composable
private fun ExerciseLibraryRow(exercise: ExerciseEntity, toggle: () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PrimaryMuscleDot(exercise.parts)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                if (exercise.isCustom) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "自訂",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            val majors = majorMuscleGroupsIn(exercise.parts)
            if (majors.isNotEmpty()) {
                Text(
                    majors.joinToString(" · ") { it.label },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "${ExerciseMeta.categoryLabel(exercise)} · " +
                    "${ExerciseMeta.movementTypeLabel(ExerciseMeta.movementTypeOf(exercise))} · " +
                    ExerciseMeta.locationLabel(ExerciseMeta.locationOf(exercise)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "器材：${exercise.equipment ?: "未標記"} · " +
                    "難度：${ExerciseMeta.difficultyLabel(ExerciseMeta.difficultyOf(exercise))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        FavoriteButton(exercise.favorite, toggle)
        Text(
            "›",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    HorizontalDivider()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryDetailScreen(
    repository: WorkoutRepository,
    exerciseId: Long,
    onBack: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onHistory: (Long) -> Unit,
    onSession: (Long) -> Unit,
    onOpenGuide: (String) -> Unit
) {
    val exercises by remember(repository) { repository.observeExercises() }.collectAsState(initial = emptyList())
    val exercise = exercises.firstOrNull { it.id == exerciseId }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    if (exercise != null) {
        if (editing) ExerciseEditor(repository, exercise, { editing = false }) { editing = false }
        if (adding) AddToTraining(repository, exercise, { adding = false }) { adding = false; onSession(it) }
        if (deleting && exercise.isCustom) AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("刪除「${exercise.name}」？") },
            text = { Text("將從動作庫和引用此動作的菜單中移除。已建立的訓練紀錄會保留。") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = false
                    scope.launch { repository.removeCustomExercise(exercise.id); onBack() }
                }) { Text("刪除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("取消") } }
        )
    }
    val alternatives = remember(exercise, exercises) {
        exercise?.let { ExerciseMeta.alternativesFor(it, exercises) } ?: emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("動作詳細") },
                actions = {
                    if (exercise != null) FavoriteButton(exercise.favorite) {
                        scope.launch { repository.toggleFavorite(exercise.id) }
                    }
                },
                colors = komugiTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        if (exercise == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val rows by remember(exercise.id, exercise.name) {
            repository.observeExerciseSets(exercise.id, exercise.name)
        }.collectAsState(initial = emptyList())
        val history = remember(rows) {
            exerciseHistories(rows.asReversed().map {
                PreviousSetRow(exercise.id, it.sessionId, it.dateEpochDay, it.set)
            })[exercise.id]
        }
        val steps = exercise.instructions
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LedgerCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                exercise.name,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (exercise.isCustom) {
                                Text(
                                    "自訂",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${exercise.pattern} · 主訓 ${ExerciseMeta.categoryLabel(exercise)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            listOf(
                                ExerciseMeta.movementTypeLabel(ExerciseMeta.movementTypeOf(exercise)),
                                ExerciseMeta.locationLabel(ExerciseMeta.locationOf(exercise)),
                                "難度 ${ExerciseMeta.difficultyLabel(ExerciseMeta.difficultyOf(exercise))}"
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        movements[exercise.name]?.let { Text(it.terms, style = MaterialTheme.typography.bodySmall) }
                        exercise.aliases?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        val secondary = muscleGroupsIn(exercise.parts, 8).filter { it != ExerciseMeta.categoryOf(exercise) }
                        if (secondary.isNotEmpty()) Text("輔助　" + secondary.joinToString("、") { muscleGroupLabel(it) },
                            style = MaterialTheme.typography.labelMedium)
                        exercise.parts?.let {
                            Text(
                                "部位：$it",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            "器材：${exercise.equipment ?: "未標記"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text("記錄　${exercise.measureLabel()}", style = MaterialTheme.typography.titleSmall)
                        exercise.defaultRestSec?.let { Text("預設休息　$it 秒") }
                        exercise.personalNote?.let { Text("我的筆記　$it") }
                        Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("加入今日訓練") }
                        Row {
                            TextButton(onClick = { editing = true }) { Text(if (exercise.isCustom) "編輯自訂動作" else "筆記與偏好") }
                            if (exercise.isCustom) TextButton(onClick = { deleting = true }) {
                                Text("刪除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
            item {
                LedgerCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("訓練表現", style = MaterialTheme.typography.titleMedium)
                        val last = rows.lastOrNull()
                        if (last != null && history != null) {
                            Text("最近一組　${java.time.LocalDate.ofEpochDay(last.dateEpochDay)}")
                            Text(last.set.performance())
                            if (history.best().isNotBlank()) Text("各項最佳　${history.best()}")
                            TextButton(onClick = { onHistory(last.set.entryId) }) { Text("查看歷史與趨勢") }
                        } else Text("尚無訓練紀錄")
                    }
                }
            }
            item { MovementPreview(exercise, steps) }
            item {
                LedgerCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("步驟", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        if (steps.isNotEmpty()) {
                            steps.forEachIndexed { index, step ->
                                Row(Modifier.padding(vertical = 3.dp)) {
                                    Text(
                                        "${index + 1}.",
                                        modifier = Modifier.width(24.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(step, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        } else {
                            Text(
                                if (exercise.isCustom) {
                                    "自訂動作尚無內建步驟，可在紀錄中補上要點。"
                                } else {
                                    "尚無詳細步驟資料。"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val breathing = steps.firstOrNull { it.contains("呼吸") || it.contains("吐氣") || it.contains("吸氣") }
                        if (steps.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("呼吸", style = MaterialTheme.typography.titleSmall)
                            Text(breathing ?: "保持自然呼吸，避免憋氣。", style = MaterialTheme.typography.bodyMedium)
                        }
                        exercise.guideId?.let { guideId ->
                            TextButton(onClick = { onOpenGuide(guideId) }) {
                                Text("查看動作說明")
                            }
                        }
                        TextButton(onClick = { openWebSearch(context, exercise.name) }) {
                            Text("瀏覽器搜尋")
                        }
                    }
                }
            }
            exercise.warning?.takeIf { it.isNotBlank() }?.let { warning ->
                item {
                    LedgerCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "常見錯誤與注意事項",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(warning, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                Text(
                    "替代動作",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (alternatives.isEmpty()) {
                item {
                    Text(
                        "目前沒有相同動作模式的替代動作。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(alternatives, key = { it.id }) { alternative ->
                    LedgerCard(
                        onClick = { onOpenExercise(alternative.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                alternative.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "${ExerciseMeta.categoryLabel(alternative)} · " +
                                    "${ExerciseMeta.movementTypeLabel(ExerciseMeta.movementTypeOf(alternative))} · " +
                                    ExerciseMeta.locationLabel(ExerciseMeta.locationOf(alternative)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "器材：${alternative.equipment ?: "未標記"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
