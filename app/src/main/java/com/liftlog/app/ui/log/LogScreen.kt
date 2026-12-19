package com.liftlog.app.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liftlog.app.data.CATEGORIES
import com.liftlog.app.data.Exercise
import com.liftlog.app.data.SetEntry
import com.liftlog.app.data.WeightUnit
import com.liftlog.app.ui.components.AddExerciseDialog
import com.liftlog.app.ui.components.CategoryTag
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.IconDumbbell
import com.liftlog.app.ui.components.LocalWeightUnit
import com.liftlog.app.util.displayToKg
import com.liftlog.app.util.fmtNum
import com.liftlog.app.util.fmtVolume
import com.liftlog.app.util.fmtWeight
import com.liftlog.app.util.relativeDayLabel
import com.liftlog.app.util.short
import com.liftlog.app.util.weekdayShort
import com.liftlog.app.util.weightStep
import java.time.LocalDate

/** 组编辑目标：动作 + 可选的已有组 */
data class EditorTarget(
    val exerciseId: Long,
    val exerciseName: String,
    val isBodyweight: Boolean,
    val existing: SetEntry?,
    val nextIndex: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(
    vm: LogViewModel,
    studentName: String? = null,
    lessonInfo: String? = null,
    onBack: (() -> Unit)? = null
) {
    val state by vm.ui.collectAsState()
    val unit = LocalWeightUnit.current
    var showPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<EditorTarget?>(null) }
    var showSummary by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showPicker = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("添加动作") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (studentName != null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "返回学员详情"
                                )
                            }
                        }
                        Column {
                            Text(
                                if (lessonInfo != null) "课程训练记录" else "学员训练记录",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(studentName, style = MaterialTheme.typography.titleLarge)
                            if (lessonInfo != null) {
                                Text(
                                    lessonInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            // 课程范围内日期锁定为课程日期，不提供日期切换
            if (lessonInfo == null) {
                item {
                    DateHeader(
                        date = state.date,
                        onPrev = { vm.selectDate(state.date.minusDays(1)) },
                        onNext = { vm.selectDate(state.date.plusDays(1)) },
                        onPick = { showDatePicker = true },
                        onToday = { vm.selectDate(LocalDate.now()) }
                    )
                }
            }
            if (state.blocks.isEmpty()) {
                item {
                    EmptyState(
                        icon = IconDumbbell,
                        title = if (lessonInfo != null) "本节课还没有记录" else "这一天还没有记录",
                        subtitle = "点击下方「添加动作」开始记录训练"
                    )
                }
            } else {
                item { DaySummaryCard(state, unit) }
                item {
                    OutlinedButton(
                        onClick = { showSummary = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("导出训练总结（发给 AI 分析）")
                    }
                }
            }
            items(state.blocks, key = { it.exercise.id }) { block ->
                ExerciseBlockCard(
                    block = block,
                    unit = unit,
                    onAddSet = {
                        editor = EditorTarget(
                            block.exercise.id, block.exercise.name,
                            block.exercise.isBodyweight, null, block.sets.size + 1
                        )
                    },
                    onEditSet = { s ->
                        editor = EditorTarget(
                            block.exercise.id, block.exercise.name,
                            block.exercise.isBodyweight, s, s.position
                        )
                    },
                    onDeleteSet = vm::deleteSet,
                    onDeleteBlock = { vm.deleteBlock(block.exercise.id) }
                )
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showSummary) {
        TrainingSummaryDialog(
            summary = buildTrainingSummary(state, unit, studentName, lessonInfo),
            onDismiss = { showSummary = false }
        )
    }

    if (showPicker) {
        ExercisePickerSheet(
            exercises = state.pickerExercises,
            onPick = { e ->
                showPicker = false
                val existingBlock = state.blocks.find { it.exercise.id == e.id }
                vm.addPendingExercise(e.id)
                editor = EditorTarget(e.id, e.name, e.isBodyweight, null, (existingBlock?.sets?.size ?: 0) + 1)
            },
            onAddCustom = { name, cat ->
                vm.addCustomExercise(name, cat) { id ->
                    showPicker = false
                    vm.addPendingExercise(id)
                    editor = EditorTarget(id, name, false, null, 1)
                }
            },
            onDismiss = { showPicker = false }
        )
    }

    editor?.let { target ->
        SetEditorSheet(target = target, vm = vm, onDismiss = { editor = null })
    }

    if (showDatePicker) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.toEpochDay() * 86400000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let {
                        val picked = LocalDate.ofEpochDay(it / 86400000L)
                        vm.selectDate(if (picked > LocalDate.now()) LocalDate.now() else picked)
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) {
            DatePicker(state = dpState, title = null, headline = null, showModeToggle = false)
        }
    }
}

@Composable
private fun DateHeader(
    date: LocalDate,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPick: () -> Unit,
    onToday: () -> Unit
) {
    val today = LocalDate.now()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(relativeDayLabel(date), style = MaterialTheme.typography.headlineMedium)
            Text(
                "${date.year}年 · ${weekdayShort(date)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (date != today) {
            TextButton(onClick = onToday) { Text("回到今天") }
        }
        IconButton(onClick = onPrev) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "前一天") }
        IconButton(onClick = onNext, enabled = date < today) {
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "后一天")
        }
        IconButton(onClick = onPick) { Icon(Icons.Filled.DateRange, contentDescription = "选择日期") }
    }
}

@Composable
private fun DaySummaryCard(state: LogUiState, unit: WeightUnit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            SummaryItem(fmtVolume(state.volume, unit), "今日容量")
            SummaryItem("${state.workingSets}", "正式组")
            SummaryItem("${state.blocks.count { it.sets.isNotEmpty() }}", "动作")
        }
    }
}

@Composable
private fun SummaryItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun ExerciseBlockCard(
    block: ExerciseBlock,
    unit: WeightUnit,
    onAddSet: () -> Unit,
    onEditSet: (SetEntry) -> Unit,
    onDeleteSet: (SetEntry) -> Unit,
    onDeleteBlock: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(block.exercise.name, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(6.dp))
                        CategoryTag(block.exercise.category)
                    }
                    if (block.sets.isNotEmpty()) {
                        Text(
                            "最大 ${fmtWeight(block.todayMax, unit)} ${unit.short()}" +
                                if (block.todayBest1RM > 0) " · 估算1RM ${fmtWeight(block.todayBest1RM, unit)} ${unit.short()}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (block.isNewPR) {
                    Row(
                        Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Star, null,
                            Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "新纪录",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("删除今日该动作记录") },
                            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; confirmDelete = true }
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            block.sets.forEachIndexed { i, s ->
                SetRow(
                    index = i + 1,
                    set = s,
                    unit = unit,
                    onClick = { onEditSet(s) },
                    onDelete = { onDeleteSet(s) }
                )
            }
            if (block.sets.isEmpty()) {
                Text(
                    "还没有记录组",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            TextButton(onClick = onAddSet) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加组")
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "删除动作记录",
            text = "将删除「${block.exercise.name}」在这一天的全部组，确定？",
            confirmLabel = "删除",
            danger = true,
            onConfirm = onDeleteBlock,
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun SetRow(index: Int, set: SetEntry, unit: WeightUnit, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(26.dp)
                .background(
                    if (set.isWarmup) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (set.isWarmup) "热" else "$index",
                style = MaterialTheme.typography.labelSmall,
                color = if (set.isWarmup) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            if (set.weightKg > 0) "${fmtWeight(set.weightKg, unit)} ${unit.short()} × ${set.reps}" else "自重 × ${set.reps}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(
                Icons.Filled.Close, contentDescription = "删除组",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetEditorSheet(target: EditorTarget, vm: LogViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unit = LocalWeightUnit.current
    // 输入单位可临时切换（器械显示 lb 时直接输入磅），保存时统一换算回 kg
    var inputUnit by rememberSaveable { mutableStateOf(unit) }
    val step = weightStep(inputUnit)
    var weightText by rememberSaveable { mutableStateOf(target.existing?.weightKg?.let { fmtWeight(it, unit) } ?: "") }
    var repsText by rememberSaveable { mutableStateOf(target.existing?.reps?.toString() ?: "8") }
    var warmup by rememberSaveable { mutableStateOf(target.existing?.isWarmup ?: false) }
    var loaded by remember { mutableStateOf(target.existing != null) }

    fun switchInputUnit(targetUnit: WeightUnit) {
        if (targetUnit == inputUnit) return
        val v = weightText.toDoubleOrNull()
        if (v != null) weightText = fmtWeight(v.displayToKg(inputUnit), targetUnit)
        inputUnit = targetUnit
    }

    LaunchedEffect(target.exerciseId, target.existing?.id) {
        if (target.existing == null) {
            val last = vm.lastWeightFor(target.exerciseId)
            weightText = fmtWeight(last ?: if (target.isBodyweight) 0.0 else 20.0, inputUnit)
            loaded = true
        }
    }

    val weight = weightText.toDoubleOrNull()
    val reps = repsText.toIntOrNull()
    val valid = loaded && weight != null && weight >= 0.0 && reps != null && reps in 1..999

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text(target.exerciseName, style = MaterialTheme.typography.titleLarge)
            Text(
                if (target.existing != null) "编辑第 ${target.existing.position} 组" else "第 ${target.nextIndex} 组",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "重量",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = inputUnit == WeightUnit.KG,
                    onClick = { switchInputUnit(WeightUnit.KG) },
                    label = { Text("kg") }
                )
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = inputUnit == WeightUnit.LB,
                    onClick = { switchInputUnit(WeightUnit.LB) },
                    label = { Text("lb") }
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { weightText = fmtNum(((weight ?: 0.0) - step).coerceAtLeast(0.0)) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) { Text("−${fmtNum(step)}") }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text(inputUnit.short()) }
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { weightText = fmtNum((weight ?: 0.0) + step) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) { Text("+${fmtNum(step)}") }
            }
            Text(
                if (inputUnit != unit) "已按 ${inputUnit.short()} 输入，保存时自动换算为 ${unit.short()} 显示"
                else "器械显示磅？切到 lb 直接输入，无需自己换算",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (target.isBodyweight) {
                Text(
                    "自重动作：0 表示纯自重，也可记录负重",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(14.dp))

            Text("次数", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { repsText = "${((reps ?: 8) - 1).coerceAtLeast(1)}" },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("−1") }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { repsText = "${((reps ?: 8) + 1).coerceAtMost(999)}" },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("+1") }
            }
            Spacer(Modifier.height(14.dp))

            FilterChip(
                selected = warmup,
                onClick = { warmup = !warmup },
                label = { Text("热身组（不计入统计与纪录）") }
            )
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    vm.saveSet(target.existing, target.exerciseId, weight!!.displayToKg(inputUnit), reps!!, warmup)
                    onDismiss()
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (target.existing != null) "保存修改" else "记录这一组", style = MaterialTheme.typography.titleMedium)
            }
            if (target.existing != null) {
                TextButton(
                    onClick = { vm.deleteSet(target.existing); onDismiss() },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) { Text("删除这一组", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePickerSheet(
    exercises: List<Exercise>,
    onPick: (Exercise) -> Unit,
    onAddCustom: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = exercises.filter {
        (category == null || it.category == category) &&
            (query.isBlank() || it.name.contains(query.trim(), ignoreCase = true))
    }
    val grouped = filtered.groupBy { it.category }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxHeight(0.94f).padding(horizontal = 20.dp)) {
            Text("添加动作", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索动作…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(selected = category == null, onClick = { category = null }, label = { Text("全部") })
                }
                items(CATEGORIES) { c ->
                    FilterChip(selected = category == c, onClick = { category = if (category == c) null else c }, label = { Text(c) })
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(Modifier.weight(1f)) {
                CATEGORIES.forEach { cat ->
                    val list = grouped[cat] ?: return@forEach
                    item(key = "header_$cat") {
                        Text(
                            cat,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                        )
                    }
                    items(list, key = { it.id }) { e ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPick(e) }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(e.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (e.isBodyweight) {
                                CategoryTag("自重")
                                Spacer(Modifier.width(4.dp))
                            }
                            if (e.isCustom) {
                                CategoryTag("自定义")
                                Spacer(Modifier.width(4.dp))
                            }
                            Icon(
                                Icons.Filled.Add, null,
                                Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                item {
                    TextButton(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("自定义新动作")
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddExerciseDialog(onConfirm = onAddCustom, onDismiss = { showAddDialog = false })
    }
}
