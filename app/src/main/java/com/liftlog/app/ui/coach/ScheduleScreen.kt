package com.liftlog.app.ui.coach

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liftlog.app.data.Lesson
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.ScreenHeader
import com.liftlog.app.util.dateLabel
import com.liftlog.app.util.weekdayShort
import java.time.DayOfWeek
import java.time.LocalDate

/** 教练模式 · 排课（周视图 + 当日课程；点击课程进入训练记录） */
@Composable
fun ScheduleScreen(vm: CoachViewModel, onOpenTraining: (Lesson) -> Unit) {
    val state by vm.scheduleUi.collectAsState()
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Lesson?>(null) }
    var deleteTarget by remember { mutableStateOf<Lesson?>(null) }

    val today = LocalDate.now()
    val thisWeekStart = today.with(DayOfWeek.MONDAY)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (state.students.isEmpty()) {
                        Toast.makeText(context, "请先在「学员」页添加学员", Toast.LENGTH_LONG).show()
                    } else showAdd = true
                },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("添加课程") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenHeader("排课", "点击课程卡片即可为学员记录训练") }

            item {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.shiftWeek(-1) }) {
                                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上一周")
                            }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                val end = state.weekStart.plusDays(6)
                                Text(
                                    "${state.weekStart.monthValue}月${state.weekStart.dayOfMonth}日 – ${end.monthValue}月${end.dayOfMonth}日",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (state.weekStart != thisWeekStart) {
                                    TextButton(onClick = { vm.backToToday() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                        Text("回到本周", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            IconButton(onClick = { vm.shiftWeek(1) }) {
                                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下一周")
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                            state.weekDays.forEach { d ->
                                val selected = d == state.selectedDate
                                val count = state.dayCounts[d] ?: 0
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                                            MaterialTheme.shapes.small
                                        )
                                        .clickable { vm.selectDate(d) }
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        weekdayShort(d).removePrefix("周"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "${d.dayOfMonth}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (d == today) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                            d == today -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        if (count > 0) "${count}节" else "·",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "${dateLabel(state.selectedDate)} 的课程",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.dayLessons.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.DateRange, null,
                            Modifier.height(36.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "这一天没有课程",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(state.dayLessons, key = { it.lesson.id }) { l ->
                LessonCard(
                    lesson = l.lesson,
                    studentName = l.studentName,
                    onSetStatus = { lesson, status -> vm.setLessonStatus(lesson, status) },
                    onEdit = { editTarget = it },
                    onDelete = { deleteTarget = it },
                    hasTraining = l.hasTraining,
                    onOpenTraining = onOpenTraining
                )
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) {
        LessonEditorDialog(
            existing = null,
            students = state.students,
            fixedStudentId = null,
            defaultDate = state.selectedDate,
            onSave = { sid, day, start, dur, title, note -> vm.addLesson(sid, day, start, dur, title, note) },
            onDismiss = { showAdd = false }
        )
    }
    editTarget?.let { l ->
        LessonEditorDialog(
            existing = l,
            students = state.students,
            fixedStudentId = null,
            defaultDate = state.selectedDate,
            onSave = { sid, day, start, dur, title, note ->
                vm.updateLesson(l.copy(studentId = sid, dateEpochDay = day.toEpochDay(), startMinutes = start, durationMinutes = dur, title = title, note = note))
            },
            onDismiss = { editTarget = null }
        )
    }
    deleteTarget?.let { l ->
        ConfirmDialog(
            title = "删除课程",
            text = "删除 ${dateLabel(LocalDate.ofEpochDay(l.dateEpochDay))} ${com.liftlog.app.util.minutesToHHMM(l.startMinutes)} 的课程，确定？已记录的训练内容会保留，可在学员详情中查看。",
            confirmLabel = "删除",
            danger = true,
            onConfirm = { vm.deleteLesson(l.id) },
            onDismiss = { deleteTarget = null }
        )
    }
}
