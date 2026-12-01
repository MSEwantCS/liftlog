package com.liftlog.app.ui.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.liftlog.app.data.Lesson
import com.liftlog.app.data.LessonStatus
import com.liftlog.app.ui.components.IconDumbbell
import com.liftlog.app.util.minutesToHHMM

/** 课程状态小标签 */
@Composable
fun LessonStatusChip(status: Int, modifier: Modifier = Modifier) {
    val (text, bg, fg) = when (status) {
        LessonStatus.DONE -> Triple("已完成", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        LessonStatus.CANCELLED -> Triple("已取消", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        else -> Triple("待上课", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
    }
    Box(modifier.background(bg, MaterialTheme.shapes.extraSmall)) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/** 课程卡片（排课页与学员详情共用） */
@Composable
fun LessonCard(
    lesson: Lesson,
    studentName: String,
    onSetStatus: (Lesson, Int) -> Unit,
    onEdit: (Lesson) -> Unit,
    onDelete: (Lesson) -> Unit,
    modifier: Modifier = Modifier,
    hasTraining: Boolean = false,
    onOpenTraining: ((Lesson) -> Unit)? = null
) {
    var menuOpen by remember { mutableStateOf(false) }
    val cancelled = lesson.status == LessonStatus.CANCELLED
    val clickable = onOpenTraining != null && !cancelled

    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier
                .then(
                    if (clickable) Modifier.clickable { onOpenTraining?.invoke(lesson) } else Modifier
                )
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.width(64.dp)) {
                Text(
                    minutesToHHMM(lesson.startMinutes),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (cancelled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
                )
                Text(
                    "–${minutesToHHMM(lesson.startMinutes + lesson.durationMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    studentName,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (cancelled) TextDecoration.LineThrough else null
                )
                Text(
                    lesson.title.ifBlank { "训练课" } + " · ${lesson.durationMinutes}分钟",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lesson.note.isNotBlank()) {
                    Text(
                        lesson.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                LessonStatusChip(lesson.status)
                if (hasTraining) {
                    Text(
                        "已记录",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 2.dp, end = 6.dp)
                    )
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.MoreVert, contentDescription = "课程操作",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (onOpenTraining != null && !cancelled) {
                        DropdownMenuItem(
                            text = { Text(if (hasTraining) "查看训练记录" else "记录训练") },
                            leadingIcon = { Icon(IconDumbbell, null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = { menuOpen = false; onOpenTraining.invoke(lesson) }
                        )
                    }
                    if (lesson.status != LessonStatus.DONE) {
                        DropdownMenuItem(
                            text = { Text("标记完成") },
                            leadingIcon = { Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.secondary) },
                            onClick = { menuOpen = false; onSetStatus(lesson, LessonStatus.DONE) }
                        )
                    }
                    if (lesson.status != LessonStatus.CANCELLED) {
                        DropdownMenuItem(
                            text = { Text("取消课程") },
                            leadingIcon = { Icon(Icons.Filled.Close, null) },
                            onClick = { menuOpen = false; onSetStatus(lesson, LessonStatus.CANCELLED) }
                        )
                    }
                    if (lesson.status != LessonStatus.SCHEDULED) {
                        DropdownMenuItem(
                            text = { Text("恢复为待上课") },
                            leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                            onClick = { menuOpen = false; onSetStatus(lesson, LessonStatus.SCHEDULED) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("编辑") },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menuOpen = false; onEdit(lesson) }
                    )
                    DropdownMenuItem(
                        text = { Text("删除") },
                        leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuOpen = false; onDelete(lesson) }
                    )
                }
            }
        }
    }
}
