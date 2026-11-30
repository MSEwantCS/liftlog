package com.liftlog.app.ui.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.liftlog.app.data.BodyWeight
import com.liftlog.app.data.Lesson
import com.liftlog.app.data.Student
import com.liftlog.app.ui.components.LocalWeightUnit
import com.liftlog.app.util.dateLabel
import com.liftlog.app.util.displayToKg
import com.liftlog.app.util.fmtNum
import com.liftlog.app.util.fmtWeight
import com.liftlog.app.util.minutesToHHMM
import com.liftlog.app.util.short
import java.time.LocalDate

/** 新建 / 编辑学员 */
@Composable
fun StudentEditorDialog(
    existing: Student?,
    onSave: (name: String, phone: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var phone by rememberSaveable { mutableStateOf(existing?.phone ?: "") }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "添加学员" else "编辑学员") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("姓名 / 称呼") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text("联系方式（可选，仅存本机）") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("备注：目标、体态、伤病史…") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.trim(), phone.trim(), note.trim()); onDismiss() },
                enabled = name.isNotBlank()
            ) { Text("保存", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

/** 记录 / 编辑学员体重（输入按当前单位，入库 kg） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyWeightDialog(
    studentName: String,
    existing: BodyWeight?,
    defaultKg: Double?,
    onSave: (day: LocalDate, weightKg: Double, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val unit = LocalWeightUnit.current
    var day by rememberSaveable { mutableLongStateOf(existing?.dateEpochDay ?: LocalDate.now().toEpochDay()) }
    var weightText by rememberSaveable {
        mutableStateOf(
            (existing?.weightKg ?: defaultKg)?.let { fmtWeight(it, unit) } ?: ""
        )
    }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val weight = weightText.toDoubleOrNull()
    val valid = weight != null && weight > 0.0 && weight < 1000.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "记录体重 · $studentName" else "编辑体重 · $studentName") },
        text = {
            Column {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.DateRange, null)
                    Spacer(Modifier.width(6.dp))
                    Text(dateLabel(LocalDate.ofEpochDay(day)))
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { weightText = fmtNum(((weight ?: 0.0) - 0.5).coerceAtLeast(0.0)) }
                    ) { Text("−0.5") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = weightText, onValueChange = { weightText = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("体重") },
                        suffix = { Text(unit.short()) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { weightText = fmtNum((weight ?: 0.0) + 0.5) }) { Text("+0.5") }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("备注（可选）") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(LocalDate.ofEpochDay(day), weight!!.displayToKg(unit), note.trim()); onDismiss() },
                enabled = valid
            ) { Text("保存", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )

    if (showDatePicker) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = day * 86400000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { day = it / 86400000L }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) {
            DatePicker(state = dpState, title = null, headline = null, showModeToggle = false)
        }
    }
}

private val DURATIONS = listOf(30, 45, 60, 90, 120)
private val HOURS = (6..22).toList()
private val MINUTES = listOf(0, 15, 30, 45)

/** 新建 / 编辑课程 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LessonEditorDialog(
    existing: Lesson?,
    students: List<Student>,
    fixedStudentId: Long?,
    defaultDate: LocalDate,
    onSave: (studentId: Long, day: LocalDate, startMinutes: Int, durationMinutes: Int, title: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var studentId by rememberSaveable { mutableLongStateOf(existing?.studentId ?: fixedStudentId ?: -1L) }
    var day by rememberSaveable { mutableLongStateOf(existing?.dateEpochDay ?: defaultDate.toEpochDay()) }
    var hour by rememberSaveable { mutableIntStateOf((existing?.startMinutes ?: 600) / 60) }
    var minute by rememberSaveable { mutableIntStateOf((existing?.startMinutes ?: 600) % 60) }
    var duration by rememberSaveable { mutableIntStateOf(existing?.durationMinutes ?: 60) }
    var title by rememberSaveable { mutableStateOf(existing?.title ?: "") }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var studentMenu by rememberSaveable { mutableStateOf(false) }
    var hourMenu by rememberSaveable { mutableStateOf(false) }
    var minuteMenu by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val selectedStudent = students.find { it.id == studentId }
        ?: fixedStudentId?.let { fid -> students.find { it.id == fid } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "添加课程" else "编辑课程") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // 学员
                Text("学员", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                if (fixedStudentId != null) {
                    Text(
                        selectedStudent?.name ?: "学员 #$fixedStudentId",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    androidx.compose.foundation.layout.Box {
                        OutlinedButton(onClick = { studentMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedStudent?.name ?: "选择学员", modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowDropDown, null)
                        }
                        DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                            students.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.name) },
                                    onClick = { studentId = s.id; studentMenu = false }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // 日期
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.DateRange, null)
                    Spacer(Modifier.width(6.dp))
                    Text(dateLabel(LocalDate.ofEpochDay(day)))
                }
                Spacer(Modifier.height(12.dp))

                // 时间
                Text("开始时间", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box {
                        OutlinedButton(onClick = { hourMenu = true }) {
                            Text("%02d".format(hour)); Icon(Icons.Filled.ArrowDropDown, null)
                        }
                        DropdownMenu(expanded = hourMenu, onDismissRequest = { hourMenu = false }) {
                            HOURS.forEach { h ->
                                DropdownMenuItem(text = { Text("%02d 时".format(h)) }, onClick = { hour = h; hourMenu = false })
                            }
                        }
                    }
                    Text(":", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 6.dp))
                    androidx.compose.foundation.layout.Box {
                        OutlinedButton(onClick = { minuteMenu = true }) {
                            Text("%02d".format(minute)); Icon(Icons.Filled.ArrowDropDown, null)
                        }
                        DropdownMenu(expanded = minuteMenu, onDismissRequest = { minuteMenu = false }) {
                            MINUTES.forEach { m ->
                                DropdownMenuItem(text = { Text("%02d 分".format(m)) }, onClick = { minute = m; minuteMenu = false })
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "时长 $duration 分钟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DURATIONS.forEach { d ->
                        FilterChip(selected = duration == d, onClick = { duration = d }, label = { Text("$d") })
                    }
                }
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text("课程主题（可选），如：胸部力量") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("备注（可选）") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(studentId, LocalDate.ofEpochDay(day), hour * 60 + minute, duration, title.trim(), note.trim())
                    onDismiss()
                },
                enabled = studentId > 0
            ) { Text("保存", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )

    if (showDatePicker) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = day * 86400000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { day = it / 86400000L }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("取消") } }
        ) {
            DatePicker(state = dpState, title = null, headline = null, showModeToggle = false)
        }
    }
}
