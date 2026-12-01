package com.liftlog.app.ui.coach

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.IconTrendingUp
import com.liftlog.app.ui.components.LocalWeightUnit
import com.liftlog.app.ui.components.ScreenHeader
import com.liftlog.app.util.fmtWeightWithUnit
import com.liftlog.app.util.minutesToHHMM
import com.liftlog.app.util.monthDay

/** 教练模式 · 学员列表 */
@Composable
fun CoachStudentsScreen(
    vm: CoachViewModel,
    onOpenStudent: (Long) -> Unit,
    onOpenStats: (Long) -> Unit
) {
    val students by vm.studentsUi.collectAsState()
    val unit = LocalWeightUnit.current
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<StudentUi?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("添加学员") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { ScreenHeader("学员", "共 ${students.size} 位学员 · 数据仅存本机") }
            if (students.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Person,
                        title = "还没有学员",
                        subtitle = "点击下方「添加学员」建立第一位学员档案"
                    )
                }
            }
            items(students, key = { it.student.id }) { s ->
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        Modifier
                            .clickable { onOpenStudent(s.student.id) }
                            .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                s.student.name.take(1),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.student.name, style = MaterialTheme.typography.titleMedium)
                            if (s.student.phone.isNotBlank() || s.student.note.isNotBlank()) {
                                Text(
                                    listOf(s.student.phone, s.student.note).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                if (s.latestWeightKg != null && s.latestWeightDay != null)
                                    "最近体重 ${fmtWeightWithUnit(s.latestWeightKg, unit)}（${monthDay(s.latestWeightDay)}）"
                                else "暂无体重记录",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (s.nextLesson != null)
                                    "下次课程 ${monthDay(java.time.LocalDate.ofEpochDay(s.nextLesson.dateEpochDay))} ${minutesToHHMM(s.nextLesson.startMinutes)} · 已练${s.trainingCount}次"
                                else "已完成 ${s.doneLessons} 节课 · 已练${s.trainingCount}次",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        IconButton(onClick = { onOpenStats(s.student.id) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                IconTrendingUp, contentDescription = "学员统计",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { deleteTarget = s }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.Delete, contentDescription = "删除学员",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) {
        StudentEditorDialog(
            existing = null,
            onSave = { n, p, note -> vm.addStudent(n, p, note) },
            onDismiss = { showAdd = false }
        )
    }
    deleteTarget?.let { s ->
        ConfirmDialog(
            title = "删除学员「${s.student.name}」",
            text = "该学员的体重记录与全部课程将一并删除，且无法恢复。确定？",
            confirmLabel = "删除",
            danger = true,
            onConfirm = { vm.deleteStudent(s.student.id) },
            onDismiss = { deleteTarget = null }
        )
    }
}
