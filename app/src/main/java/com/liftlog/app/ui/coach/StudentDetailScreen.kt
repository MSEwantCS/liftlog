package com.liftlog.app.ui.coach

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liftlog.app.data.BodyWeight
import com.liftlog.app.data.Lesson
import com.liftlog.app.data.LessonStatus
import com.liftlog.app.data.SessionSummary
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.IconTrendingUp
import com.liftlog.app.ui.components.LineChart
import com.liftlog.app.ui.components.LinePoint
import com.liftlog.app.ui.components.LocalWeightUnit
import com.liftlog.app.ui.components.SectionCard
import com.liftlog.app.util.dateLabel
import com.liftlog.app.util.fmtNum
import com.liftlog.app.util.fmtVolume
import com.liftlog.app.util.fmtWeight
import com.liftlog.app.util.fmtWeightWithUnit
import com.liftlog.app.util.kgToDisplay
import com.liftlog.app.util.minutesToHHMM
import com.liftlog.app.util.monthDay
import com.liftlog.app.util.short
import com.liftlog.app.util.weekdayShort
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToLong

/** 教练模式 · 学员详情：资料 + 训练记录 + 体重趋势 + 课程 */
@Composable
fun StudentDetailScreen(
    vm: StudentDetailViewModel,
    onBack: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLessonTraining: (Lesson) -> Unit,
    onOpenSession: (SessionSummary) -> Unit
) {
    val state by vm.ui.collectAsState()
    val unit = LocalWeightUnit.current

    var showEditStudent by remember { mutableStateOf(false) }
    var confirmDeleteStudent by remember { mutableStateOf(false) }
    var showAddWeight by remember { mutableStateOf(false) }
    var editWeight by remember { mutableStateOf<BodyWeight?>(null) }
    var deleteWeight by remember { mutableStateOf<BodyWeight?>(null) }
    var showAddLesson by remember { mutableStateOf(false) }
    var editLesson by remember { mutableStateOf<Lesson?>(null) }
    var deleteLesson by remember { mutableStateOf<Lesson?>(null) }

    val s = state ?: return

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
                Text(
                    s.student.name,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showEditStudent = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑学员", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { confirmDeleteStudent = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "删除学员", tint = MaterialTheme.colorScheme.outline)
                }
            }
        }

        if (s.student.phone.isNotBlank() || s.student.note.isNotBlank()) {
            item {
                SectionCard("档案") {
                    if (s.student.phone.isNotBlank()) {
                        Text("联系方式：${s.student.phone}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (s.student.note.isNotBlank()) {
                        Text(
                            s.student.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            SectionCard("训练记录", "按课程记录 · 共 ${s.sessions.size} 次训练") {
                OutlinedButton(onClick = onOpenStats, modifier = Modifier.fillMaxWidth()) {
                    Icon(IconTrendingUp, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("查看学员统计（动作趋势 / PR）")
                }
                if (s.sessions.isEmpty()) {
                    Text(
                        "还没有训练记录。在「排课」或下方课程列表中打开一节课，即可记录动作、重量与次数",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    s.sessions.take(8).forEach { sum ->
                        val day = LocalDate.ofEpochDay(sum.session.dateEpochDay)
                        val lesson = sum.session.lessonId?.let { lid -> s.lessons.find { it.id == lid } }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSession(sum) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (lesson != null)
                                        "${monthDay(day)} ${minutesToHHMM(lesson.startMinutes)} · ${lesson.title.ifBlank { "训练课" }}"
                                    else dateLabel(day),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    "${sum.exerciseCount} 个动作 · ${sum.setCount} 组 · ${fmtVolume(sum.totalVolume, unit)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (sum.maxWeight > 0) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(fmtWeight(sum.maxWeight, unit), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "最大 ${unit.short()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (s.sessions.size > 8) {
                        Text(
                            "仅显示最近 8 次训练，点击可查看/修改记录",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        item {
            SectionCard("体重记录", "单位：${unit.short()} · 趋势为本机绘制") {
                if (s.latestKg != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            fmtWeight(s.latestKg, unit),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            unit.short(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        if (s.changeKg != null && abs(s.changeKg) > 0.05) {
                            val down = s.changeKg < 0
                            Text(
                                "${if (down) "↓" else "↑"} ${fmtWeight(abs(s.changeKg), unit)} ${unit.short()}（较首次）",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (down) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                LineChart(
                    points = s.chartPoints.map { LinePoint(it.date, it.value.kgToDisplay(unit)) },
                    valueLabel = { v -> fmtNum((v * 10).roundToLong() / 10.0) }
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { showAddWeight = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("记录体重")
                }
                if (s.weights.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    s.weights.take(10).forEach { w ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                dateLabel(LocalDate.ofEpochDay(w.dateEpochDay)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (w.note.isNotBlank()) {
                                Text(
                                    w.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(fmtWeightWithUnit(w.weightKg, unit), style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { editWeight = w }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Filled.Edit, "编辑", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                            }
                            IconButton(onClick = { deleteWeight = w }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Filled.Close, "删除", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }
        }

        item {
            val done = s.lessons.count { it.status == LessonStatus.DONE }
            val scheduled = s.lessons.count { it.status == LessonStatus.SCHEDULED }
            SectionCard("课程", "已完成 $done 节 · 待上课 $scheduled 节") {
                OutlinedButton(onClick = { showAddLesson = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("添加课程")
                }
                if (s.lessons.isEmpty()) {
                    Text(
                        "还没有课程，点击上方按钮排课",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    s.lessons.take(10).forEach { l ->
                        LessonCard(
                            lesson = l,
                            studentName = "${monthDay(LocalDate.ofEpochDay(l.dateEpochDay))} ${weekdayShort(LocalDate.ofEpochDay(l.dateEpochDay))}",
                            onSetStatus = { lesson, status -> vm.setLessonStatus(lesson, status) },
                            onEdit = { editLesson = it },
                            onDelete = { deleteLesson = it },
                            hasTraining = s.sessions.any { it.session.lessonId == l.id },
                            onOpenTraining = onOpenLessonTraining
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showEditStudent) {
        StudentEditorDialog(
            existing = s.student,
            onSave = { n, p, note -> vm.updateStudent(s.student.copy(name = n, phone = p, note = note)) },
            onDismiss = { showEditStudent = false }
        )
    }
    if (confirmDeleteStudent) {
        ConfirmDialog(
            title = "删除学员「${s.student.name}」",
            text = "该学员的训练记录、体重记录与全部课程将一并删除，且无法恢复。确定？",
            confirmLabel = "删除",
            danger = true,
            onConfirm = { vm.deleteStudent(s.student.id); onBack() },
            onDismiss = { confirmDeleteStudent = false }
        )
    }
    if (showAddWeight) {
        BodyWeightDialog(
            studentName = s.student.name,
            existing = null,
            defaultKg = s.latestKg,
            onSave = { day, kg, note -> vm.addWeight(day, kg, note) },
            onDismiss = { showAddWeight = false }
        )
    }
    editWeight?.let { w ->
        BodyWeightDialog(
            studentName = s.student.name,
            existing = w,
            defaultKg = null,
            onSave = { day, kg, note ->
                vm.updateWeight(w.copy(dateEpochDay = day.toEpochDay(), weightKg = kg, note = note))
            },
            onDismiss = { editWeight = null }
        )
    }
    deleteWeight?.let { w ->
        ConfirmDialog(
            title = "删除体重记录",
            text = "删除 ${dateLabel(LocalDate.ofEpochDay(w.dateEpochDay))} 的 ${fmtWeightWithUnit(w.weightKg, unit)} 记录？",
            confirmLabel = "删除",
            danger = true,
            onConfirm = { vm.deleteWeight(w.id) },
            onDismiss = { deleteWeight = null }
        )
    }
    if (showAddLesson) {
        LessonEditorDialog(
            existing = null,
            students = listOf(s.student),
            fixedStudentId = s.student.id,
            defaultDate = LocalDate.now(),
            onSave = { _, day, start, dur, title, note -> vm.addLesson(day, start, dur, title, note) },
            onDismiss = { showAddLesson = false }
        )
    }
    editLesson?.let { l ->
        LessonEditorDialog(
            existing = l,
            students = listOf(s.student),
            fixedStudentId = s.student.id,
            defaultDate = LocalDate.now(),
            onSave = { _, day, start, dur, title, note ->
                vm.updateLesson(l.copy(dateEpochDay = day.toEpochDay(), startMinutes = start, durationMinutes = dur, title = title, note = note))
            },
            onDismiss = { editLesson = null }
        )
    }
    deleteLesson?.let { l ->
        ConfirmDialog(
            title = "删除课程",
            text = "删除 ${dateLabel(LocalDate.ofEpochDay(l.dateEpochDay))} 的课程，确定？",
            confirmLabel = "删除",
            danger = true,
            onConfirm = { vm.deleteLesson(l.id) },
            onDismiss = { deleteLesson = null }
        )
    }
}
