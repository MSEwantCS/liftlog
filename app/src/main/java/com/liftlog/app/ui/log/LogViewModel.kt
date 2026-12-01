package com.liftlog.app.ui.log

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.LiftLogApp
import com.liftlog.app.data.Exercise
import com.liftlog.app.data.SetEntry
import com.liftlog.app.data.SetWithInfo
import com.liftlog.app.util.estimate1RM
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ExerciseBlock(
    val exercise: Exercise,
    val sets: List<SetEntry>,
    val todayMax: Double,
    val todayBest1RM: Double,
    val prevMax: Double,
    val isNewPR: Boolean
)

data class LogUiState(
    val date: LocalDate = LocalDate.now(),
    val blocks: List<ExerciseBlock> = emptyList(),
    val volume: Double = 0.0,
    val workingSets: Int = 0,
    val pickerExercises: List<Exercise> = emptyList()
)

/**
 * 训练记录 ViewModel。
 * studentId = null：个人模式；非 null：教练为指定学员记录（逻辑完全一致，数据按学员隔离）。
 */
class LogViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LiftLogApp).repository

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val studentId = MutableStateFlow<Long?>(null)
    private val pending = MutableStateFlow<List<Long>>(emptyList())

    /** 切换记录对象（个人 / 学员），并重置到今天的日期 */
    fun setStudent(id: Long?) {
        studentId.value = id
        selectedDate.value = LocalDate.now()
        pending.value = emptyList()
    }

    private val dayKey = combine(selectedDate, studentId) { d, s -> d to s }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayFlow = dayKey.flatMapLatest { (d, s) -> repo.observeDay(d.toEpochDay(), s) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val daySetsFlow = dayKey.flatMapLatest { (d, s) -> repo.observeDaySets(d.toEpochDay(), s) }

    val ui: StateFlow<LogUiState> = combine(
        dayFlow, daySetsFlow, repo.allExercises, repo.allSets, pending
    ) { _, daySets, exercises, allSets, pendingIds ->
        val day = selectedDate.value
        val scope = studentId.value
        val dayEpoch = day.toEpochDay()
        val byId = exercises.associateBy { it.id }

        val grouped = LinkedHashMap<Long, MutableList<SetWithInfo>>()
        daySets.forEach { grouped.getOrPut(it.set.exerciseId) { mutableListOf() }.add(it) }

        val blocks = mutableListOf<ExerciseBlock>()
        grouped.forEach { (eid, list) ->
            val ex = byId[eid] ?: return@forEach
            val sets = list.map { it.set }
            val working = sets.filter { !it.isWarmup }
            val todayMax = working.maxOfOrNull { it.weightKg } ?: 0.0
            val best1rm = working.maxOfOrNull { estimate1RM(it.weightKg, it.reps) } ?: 0.0
            // PR 比较只在同一范围（个人 / 同一学员）内进行
            val prevMax = allSets
                .filter {
                    it.set.exerciseId == eid && it.dateEpochDay < dayEpoch &&
                        !it.set.isWarmup && it.studentId == scope
                }
                .maxOfOrNull { it.set.weightKg } ?: 0.0
            blocks += ExerciseBlock(
                exercise = ex, sets = sets,
                todayMax = todayMax, todayBest1RM = best1rm, prevMax = prevMax,
                isNewPR = prevMax > 0.0 && todayMax > prevMax
            )
        }
        pendingIds.forEach { eid ->
            if (grouped.containsKey(eid)) return@forEach
            val ex = byId[eid] ?: return@forEach
            blocks += ExerciseBlock(ex, emptyList(), 0.0, 0.0, 0.0, false)
        }

        LogUiState(
            date = day,
            blocks = blocks,
            volume = daySets.filter { !it.set.isWarmup }.sumOf { it.set.weightKg * it.set.reps },
            workingSets = daySets.count { !it.set.isWarmup },
            pickerExercises = exercises.filter { !it.archived }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LogUiState())

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        pending.value = emptyList()
    }

    fun addPendingExercise(exerciseId: Long) {
        if (!pending.value.contains(exerciseId)) pending.value = pending.value + exerciseId
    }

    private fun removePending(exerciseId: Long) {
        pending.value = pending.value - exerciseId
    }

    suspend fun lastWeightFor(exerciseId: Long): Double? = repo.lastWeightFor(exerciseId, studentId.value)

    suspend fun noteFor(date: LocalDate): String = repo.noteFor(date.toEpochDay(), studentId.value)

    fun saveSet(existing: SetEntry?, exerciseId: Long, weightKg: Double, reps: Int, isWarmup: Boolean) {
        viewModelScope.launch {
            if (existing != null) {
                repo.updateSet(existing.copy(weightKg = weightKg, reps = reps, isWarmup = isWarmup))
            } else {
                repo.addSet(selectedDate.value.toEpochDay(), exerciseId, weightKg, reps, isWarmup, studentId.value)
            }
            removePending(exerciseId)
        }
    }

    fun deleteSet(set: SetEntry) {
        viewModelScope.launch { repo.deleteSet(set) }
    }

    fun deleteBlock(exerciseId: Long) {
        viewModelScope.launch {
            repo.deleteExerciseOnDay(exerciseId, selectedDate.value.toEpochDay(), studentId.value)
            removePending(exerciseId)
        }
    }

    fun updateNote(note: String) {
        viewModelScope.launch { repo.updateNote(selectedDate.value.toEpochDay(), note, studentId.value) }
    }

    fun addCustomExercise(name: String, category: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repo.addCustomExercise(name, category)
            onCreated(id)
        }
    }
}
