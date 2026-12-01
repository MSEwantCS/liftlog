package com.liftlog.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.liftlog.app.data.WeightUnit
import com.liftlog.app.ui.components.BarChart
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.Heatmap
import com.liftlog.app.ui.components.IconTrendingUp
import com.liftlog.app.ui.components.LineChart
import com.liftlog.app.ui.components.LinePoint
import com.liftlog.app.ui.components.LocalWeightUnit
import com.liftlog.app.ui.components.MetricTile
import com.liftlog.app.ui.components.ScreenHeader
import com.liftlog.app.ui.components.SectionCard
import com.liftlog.app.util.dateLabel
import com.liftlog.app.util.fmtNum
import com.liftlog.app.util.fmtWeight
import com.liftlog.app.util.kgToDisplay
import com.liftlog.app.util.short
import com.liftlog.app.util.volumeParts
import kotlin.math.roundToLong

@Composable
fun StatsScreen(
    vm: StatsViewModel,
    studentName: String? = null,
    onBack: (() -> Unit)? = null
) {
    val state by vm.ui.collectAsState()
    val unit = LocalWeightUnit.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (studentName != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    }
                    Column {
                        Text(
                            "学员统计 · 本机分析",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(studentName, style = MaterialTheme.typography.headlineMedium)
                    }
                }
            } else {
                ScreenHeader("统计", "所有分析均在本机完成，不联网")
            }
        }

        if (!state.hasData) {
            item {
                EmptyState(
                    icon = IconTrendingUp,
                    title = "还没有可分析的数据",
                    subtitle = if (studentName != null) "先在「排课」的课程中为该学员记录训练" else "先去「记录」页完成几次训练吧"
                )
            }
        } else {
            item {
                val (vNum, vUnit) = volumeParts(state.totalVolume, unit)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile("训练天数", "${state.totalDays}", "天", Modifier.weight(1f))
                    MetricTile("总容量", vNum, vUnit, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile("正式组", "${state.totalSets}", "组", Modifier.weight(1f))
                    MetricTile("本周训练", "${state.weekDays}", "天", Modifier.weight(1f))
                }
            }
            item {
                SectionCard("训练频率") { Heatmap(state.heatmap) }
            }
            item {
                SectionCard("每周容量", "近 8 周（${unit.short()}）") {
                    BarChart(
                        entries = state.weekly.map { it.copy(value = it.value.kgToDisplay(unit)) },
                        valueLabel = { v ->
                            if (v >= 10000) "${fmtNum((v / 100).roundToLong() / 10.0)}${if (unit == WeightUnit.KG) "t" else "k"}"
                            else fmtNum(if (unit == WeightUnit.KG) v else v.roundToLong().toDouble())
                        }
                    )
                }
            }
            item {
                SectionCard("动作分析", "每日最大重量走势与个人纪录") {
                    ExerciseSelector(state, vm)
                    Spacer(Modifier.height(10.dp))
                    LineChart(
                        points = state.series.map { LinePoint(it.date, it.value.kgToDisplay(unit)) },
                        valueLabel = { v -> fmtNum((v * 10).roundToLong() / 10.0) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        MiniStat("${fmtWeight(state.allTimeMax, unit)} ${unit.short()}", "历史最大")
                        MiniStat("${fmtWeight(state.best1RM, unit)} ${unit.short()}", "估算1RM")
                        MiniStat("${state.exerciseDays} 天", "训练次数")
                    }
                    if (state.prs.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text("纪录时刻", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        state.prs.forEach { pr ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Star, null,
                                    Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    dateLabel(pr.date),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${fmtWeight(pr.weightKg, unit)} ${unit.short()} × ${pr.reps}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ExerciseSelector(state: StatsUiState, vm: StatsViewModel) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { menuOpen = true }) {
            Text(state.selectedName.ifEmpty { "选择动作" })
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            state.options.forEach { o ->
                DropdownMenuItem(
                    text = { Text(o.name) },
                    onClick = { vm.select(o.id); menuOpen = false }
                )
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
