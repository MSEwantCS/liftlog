package com.liftlog.app.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.LiftLogApp
import com.liftlog.app.ui.components.BarEntry
import com.liftlog.app.ui.components.LinePoint
import com.liftlog.app.util.estimate1RM
import com.liftlog.app.util.monthDay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate

data class PrRecord(val date: LocalDate, val weightKg: Double, val reps: Int)
data class ExerciseOption(val id: Long, val name: String)

data class StatsUiState(
    val hasData: Boolean = false,
    val totalDays: Int = 0,
    val totalVolume: Double = 0.0,
    val totalSets: Int = 0,
    val weekDays: Int = 0,
    val heatmap: Map<LocalDate, Double> = emptyMap(),
    val weekly: List<BarEntry> = emptyList(),
    val options: List<ExerciseOption> = emptyList(),
    val selectedId: Long? = null,
    val selectedName: String = "",
    val series: List<LinePoint> = emptyList(),
    val prs: List<PrRecord> = emptyList(),
    val allTimeMax: Double = 0.0,
    val best1RM: Double = 0.0,
    val exerciseDays: Int = 0
)

class StatsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LiftLogApp).repository
    private val selected = MutableStateFlow<Long?>(null)
    private val studentId = MutableStateFlow<Long?>(null)

    fun select(exerciseId: Long) {
        selected.value = exerciseId
    }

    /** null = 个人统计；非 null = 指定学员的专属统计（逻辑与个人一致） */
    fun setStudent(id: Long?) {
        studentId.value = id
        selected.value = null
    }

    val ui: StateFlow<StatsUiState> = combine(
        repo.allSets, repo.allExercises, selected, studentId
    ) { allSets, exercises, sel, scope ->
        // 按范围过滤：个人（studentId == null）或指定学员，互不混入
        val personalSets = allSets.filter { it.studentId == scope }
        val working = personalSets.filter { !it.set.isWarmup }
        val today = LocalDate.now()
        val weekStart = today.with(DayOfWeek.MONDAY)

        // 按天聚合：容量（正式组）与训练日（含自重/热身日）
        val volumeByDay = working.groupBy { it.dateEpochDay }
            .mapValues { (_, l) -> l.sumOf { it.set.weightKg * it.set.reps } }
        val trainedDays = personalSets.map { it.dateEpochDay }.toSet()

        val hmStart = weekStart.minusWeeks(11)
        val heatmap = trainedDays
            .filter { it >= hmStart.toEpochDay() }
            .associateWith { volumeByDay[it] ?: 0.0 }
            .mapKeys { LocalDate.ofEpochDay(it.key) }

        val weekly = (7 downTo 0).map { k ->
            val ws = weekStart.minusWeeks(k.toLong())
            val we = ws.plusDays(6)
            val v = volumeByDay.filterKeys { it in ws.toEpochDay()..we.toEpochDay() }.values.sum()
            BarEntry(monthDay(ws), v, highlight = k == 0)
        }

        val byId = exercises.associateBy { it.id }
        val counts = working.groupingBy { it.set.exerciseId }.eachCount()
        val options = counts.entries.sortedByDescending { it.value }
            .mapNotNull { (id, _) -> byId[id]?.let { ExerciseOption(id, it.name) } }
        val selectedId = sel ?: options.firstOrNull()?.id

        val exSets = working.filter { it.set.exerciseId == selectedId }
        val perDay = exSets.groupBy { it.dateEpochDay }.toSortedMap()
        val series = perDay.map { (day, list) ->
            LinePoint(LocalDate.ofEpochDay(day), list.maxOf { it.set.weightKg })
        }

        var runMax = 0.0
        val prs = mutableListOf<PrRecord>()
        perDay.forEach { (day, list) ->
            val best = list.maxByOrNull { it.set.weightKg }!!
            if (best.set.weightKg > runMax) {
                runMax = best.set.weightKg
                prs += PrRecord(LocalDate.ofEpochDay(day), best.set.weightKg, best.set.reps)
            }
        }

        StatsUiState(
            hasData = working.isNotEmpty(),
            totalDays = trainedDays.size,
            totalVolume = working.sumOf { it.set.weightKg * it.set.reps },
            totalSets = working.size,
            weekDays = trainedDays.count { it >= weekStart.toEpochDay() },
            heatmap = heatmap,
            weekly = weekly,
            options = options,
            selectedId = selectedId,
            selectedName = byId[selectedId]?.name ?: "",
            series = series,
            prs = prs.takeLast(5).reversed(),
            allTimeMax = series.maxOfOrNull { it.value } ?: 0.0,
            best1RM = exSets.maxOfOrNull { estimate1RM(it.set.weightKg, it.set.reps) } ?: 0.0,
            exerciseDays = perDay.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsUiState())
}
