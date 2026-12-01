package com.liftlog.app.ui.coach

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.LiftLogApp
import com.liftlog.app.data.BodyWeight
import com.liftlog.app.data.Lesson
import com.liftlog.app.data.SessionSummary
import com.liftlog.app.data.Student
import com.liftlog.app.ui.components.LinePoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class StudentDetailUi(
    val student: Student,
    val weights: List<BodyWeight>,      // 日期倒序
    val lessons: List<Lesson>,          // 日期倒序
    val sessions: List<SessionSummary>, // 训练日摘要，日期倒序
    val chartPoints: List<LinePoint>,   // 日期正序，kg
    val latestKg: Double?,
    val firstKg: Double?,
    val changeKg: Double?
)

/** 学员详情：资料 + 体重记录 + 课程 + 训练记录 */
class StudentDetailViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LiftLogApp).repository
    private val studentId = MutableStateFlow<Long?>(null)

    fun open(id: Long) {
        studentId.value = id
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val ui: StateFlow<StudentDetailUi?> = studentId.flatMapLatest { id ->
        if (id == null) {
            flowOf(null)
        } else {
            combine(
                repo.observeStudent(id),
                repo.observeStudentWeights(id),
                repo.observeStudentLessons(id),
                repo.observeStudentSummaries(id)
            ) { s, ws, ls, sessions ->
                if (s == null) null else {
                    val asc = ws.sortedWith(compareBy({ it.dateEpochDay }, { it.id }))
                    StudentDetailUi(
                        student = s,
                        weights = ws,
                        lessons = ls,
                        sessions = sessions,
                        chartPoints = asc.map { LinePoint(LocalDate.ofEpochDay(it.dateEpochDay), it.weightKg) },
                        latestKg = asc.lastOrNull()?.weightKg,
                        firstKg = asc.firstOrNull()?.weightKg,
                        changeKg = if (asc.size >= 2) asc.last().weightKg - asc.first().weightKg else null
                    )
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun updateStudent(s: Student) {
        viewModelScope.launch { repo.updateStudent(s) }
    }

    fun deleteStudent(id: Long) {
        viewModelScope.launch { repo.deleteStudent(id) }
    }

    fun addWeight(day: LocalDate, weightKg: Double, note: String) {
        val id = studentId.value ?: return
        viewModelScope.launch { repo.addBodyWeight(id, day.toEpochDay(), weightKg, note) }
    }

    fun deleteWeight(id: Long) {
        viewModelScope.launch { repo.deleteBodyWeight(id) }
    }

    fun updateWeight(w: BodyWeight) {
        viewModelScope.launch { repo.updateBodyWeight(w) }
    }

    fun addLesson(day: LocalDate, startMinutes: Int, durationMinutes: Int, title: String, note: String) {
        val id = studentId.value ?: return
        viewModelScope.launch { repo.addLesson(id, day.toEpochDay(), startMinutes, durationMinutes, title, note) }
    }

    fun updateLesson(l: Lesson) {
        viewModelScope.launch { repo.updateLesson(l) }
    }

    fun setLessonStatus(l: Lesson, status: Int) = updateLesson(l.copy(status = status))

    fun deleteLesson(id: Long) {
        viewModelScope.launch { repo.deleteLesson(id) }
    }
}
