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
 * 训练记录 ViewModel，三种范围：
 * - (studentId=null, lessonId=null)：个人模式
 * - (studentId≠null, lessonId≠null)：学员某节课的训练（v1.3.0，日期锁定为课程日期）
 * - (studentId≠null, lessonId=null)：v1.2 遗留的学员按天记录（仍可查看/编辑）
 * PR 与上次重量记忆按"个人 / 学员全部课程"比较，数据互相隔离。
 */
class LogViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LiftLogApp).repository

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val studentId = MutableStateFlow<Long?>(null)
    private val lessonId = MutableStateFlow<Long?>(null)
    private val pending = MutableStateFlow<List<Long>>(emptyList())

    /** 切换记录范围并重置日期 */
    fun setScope(student: Long?, lesson: Long?, date: LocalDate = LocalDate.now()) {
        studentId.value = student
        lessonId.value = lesson
        selectedDate.value = date
        pending.value = emptyList()
    }

    private val dayKey = combine(selectedDate, studentId, lessonId) { d, s, l -> Triple(d, s, l) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayFlow = dayKey.flatMapLatest { (d, s, l) -> repo.observeDay(d.toEpochDay(), s, l) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val daySetsFlow = dayKey.flatMapLatest { (d, s, l) -> repo.observeDaySets(d.toEpochDay(), s, l) }

    val ui: StateFlow<LogUiState> = combine(
        dayFlow, daySetsFlow, repo.allExercises, repo.allSets, pending
    ) { session, daySets, exercises, allSets, pendingIds ->
        val day = selectedDate.value
        val scope = studentId.value
        val currentSessionId = session?.id ?: -1L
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
            // PR 在同一范围（个人 / 同一学员的全部课程）内比较，排除当前这次训练自身
            val prevMax = allSets
                .filter {
                    it.set.exerciseId == eid && it.set.sessionId != currentSessionId &&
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

    suspend fun noteFor(date: LocalDate): String =
        repo.noteFor(date.toEpochDay(), studentId.value, lessonId.value)

    fun saveSet(existing: SetEntry?, exerciseId: Long, weightKg: Double, reps: Int, isWarmup: Boolean) {
        viewModelScope.launch {
            if (existing != null) {
                repo.updateSet(existing.copy(weightKg = weightKg, reps = reps, isWarmup = isWarmup))
            } else {
                repo.addSet(
                    selectedDate.value.toEpochDay(), exerciseId, weightKg, reps, isWarmup,
                    studentId.value, lessonId.value
                )
            }
            removePending(exerciseId)
        }
    }

    fun deleteSet(set: SetEntry) {
        viewModelScope.launch { repo.deleteSet(set) }
    }

    fun deleteBlock(exerciseId: Long) {
        viewModelScope.launch {
            repo.deleteExerciseOnDay(exerciseId, selectedDate.value.toEpochDay(), studentId.value, lessonId.value)
            removePending(exerciseId)
        }
    }

    fun updateNote(note: String) {
        viewModelScope.launch {
            repo.updateNote(selectedDate.value.toEpochDay(), note, studentId.value, lessonId.value)
        }
    }

    fun addCustomExercise(name: String, category: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repo.addCustomExercise(name, category)
            onCreated(id)
        }
    }
}
