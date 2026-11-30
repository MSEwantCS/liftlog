package com.liftlog.app.ui.history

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.liftlog.app.data.WeightUnit
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.IconDumbbell
import com.liftlog.app.ui.components.LocalWeightUnit
import com.liftlog.app.ui.components.ScreenHeader
import com.liftlog.app.util.dateLabel
import com.liftlog.app.util.fmtVolume
import com.liftlog.app.util.fmtWeight
import com.liftlog.app.util.short
import com.liftlog.app.util.weekdayShort
import java.time.LocalDate

@Composable
fun HistoryScreen(vm: HistoryViewModel, onOpenDay: (LocalDate) -> Unit) {
    val days by vm.days.collectAsState()
    val unit = LocalWeightUnit.current
    var deleteTarget by remember { mutableStateOf<HistoryDayUi?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("历史", "点击任意一天可查看或修改记录") }

        if (days.isEmpty()) {
            item {
                EmptyState(
                    icon = IconDumbbell,
                    title = "还没有训练历史",
                    subtitle = "在「记录」页完成第一次训练后，这里会按天展示"
                )
            }
        }

        var lastMonth = ""
        days.forEach { day ->
            val monthKey = "${day.date.year}年${day.date.monthValue}月"
            if (monthKey != lastMonth) {
                lastMonth = monthKey
                item(key = "month_$monthKey") {
                    Text(
                        monthKey,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            item(key = day.summary.session.id) {
                HistoryDayCard(day, unit, onClick = { onOpenDay(day.date) }, onDelete = { deleteTarget = day })
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    deleteTarget?.let { day ->
        ConfirmDialog(
            title = "删除 ${dateLabel(day.date)} 的记录",
            text = "将删除这一天的全部训练组与备注，确定？",
            confirmLabel = "删除",
            danger = true,
            onConfirm = { vm.deleteSession(day.summary.session.id) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun HistoryDayCard(day: HistoryDayUi, unit: WeightUnit, onClick: () -> Unit, onDelete: () -> Unit) {
    val s = day.summary
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            Modifier.clickable(onClick = onClick).padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
                Text(
                    "${day.date.dayOfMonth}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    weekdayShort(day.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val title = when {
                    day.exerciseNames.isNotEmpty() ->
                        day.exerciseNames.take(3).joinToString(" · ") +
                            if (day.exerciseNames.size > 3) " 等${day.exerciseNames.size}个动作" else ""
                    s.session.note.isNotBlank() -> s.session.note
                    else -> "（无组记录）"
                }
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${s.setCount} 组 · ${fmtVolume(s.totalVolume, unit)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (s.maxWeight > 0) {
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 4.dp)) {
                    Text(fmtWeight(s.maxWeight, unit), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "最大 ${unit.short()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.Delete, contentDescription = "删除这一天",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
