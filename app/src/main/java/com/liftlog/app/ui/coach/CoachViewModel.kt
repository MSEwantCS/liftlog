package com.liftlog.app.ui.coach

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.LiftLogApp
import com.liftlog.app.data.Lesson
import com.liftlog.app.data.LessonStatus
import com.liftlog.app.data.Student
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

data class StudentUi(
    val student: Student,
    val latestWeightKg: Double?,
    val latestWeightDay: LocalDate?,
    val doneLessons: Int,
    val nextLesson: Lesson?,
    val trainingCount: Int = 0
)

data class LessonUi(val lesson: Lesson, val studentName: String, val hasTraining: Boolean = false)

data class ScheduleUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekStart: LocalDate = LocalDate.now().with(DayOfWeek.MONDAY),
    val weekDays: List<LocalDate> = emptyList(),
    val dayCounts: Map<LocalDate, Int> = emptyMap(),
    val dayLessons: List<LessonUi> = emptyList(),
    val students: List<Student> = emptyList()
)

/** 教练模式：学员列表 + 排课 */
class CoachViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LiftLogApp).repository
    private val selectedDate = MutableStateFlow(LocalDate.now())

    val studentsUi: StateFlow<List<StudentUi>> = combine(
        repo.students, repo.bodyWeights, repo.lessons, repo.allSessions
    ) { students, weights, lessons, sessions ->
        val today = LocalDate.now().toEpochDay()
        val wBy = weights.groupBy { it.studentId }
        val lBy = lessons.groupBy { it.studentId }
        val sBy = sessions.filter { it.studentId != null }.groupBy { it.studentId!! }
        students.map { s ->
            val ws = wBy[s.id] ?: emptyList()
            val latest = ws.maxWithOrNull(compareBy({ it.dateEpochDay }, { it.id }))
            val ls = lBy[s.id] ?: emptyList()
            StudentUi(
                student = s,
                latestWeightKg = latest?.weightKg,
                latestWeightDay = latest?.let { LocalDate.ofEpochDay(it.dateEpochDay) },
                doneLessons = ls.count { it.status == LessonStatus.DONE },
                nextLesson = ls
                    .filter { it.status == LessonStatus.SCHEDULED && it.dateEpochDay >= today }
                    .minWithOrNull(compareBy({ it.dateEpochDay }, { it.startMinutes })),
                trainingCount = sBy[s.id]?.size ?: 0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduleUi: StateFlow<ScheduleUiState> = combine(
        selectedDate, repo.lessons, repo.students, repo.allSessions
    ) { date, lessons, students, sessions ->
        val weekStart = date.with(DayOfWeek.MONDAY)
        val weekEnd = weekStart.plusDays(6)
        val names = students.associate { it.id to it.name }
        val trainedLessonIds = sessions.mapNotNull { it.lessonId }.toSet()
        ScheduleUiState(
            selectedDate = date,
            weekStart = weekStart,
            weekDays = (0..6).map { weekStart.plusDays(it.toLong()) },
            dayCounts = lessons
                .filter { it.status != LessonStatus.CANCELLED && it.dateEpochDay in weekStart.toEpochDay()..weekEnd.toEpochDay() }
                .groupBy { LocalDate.ofEpochDay(it.dateEpochDay) }
                .mapValues { it.value.size },
            dayLessons = lessons
                .filter { it.dateEpochDay == date.toEpochDay() }
                .sortedWith(compareBy({ it.startMinutes }, { it.id }))
                .map { LessonUi(it, names[it.studentId] ?: "未知学员", it.id in trainedLessonIds) },
            students = students.filter { !it.archived }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScheduleUiState())

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun shiftWeek(weeks: Long) {
        selectedDate.value = selectedDate.value.plusWeeks(weeks)
    }

    fun backToToday() {
        selectedDate.value = LocalDate.now()
    }

    fun addStudent(name: String, phone: String, note: String) {
        viewModelScope.launch { repo.addStudent(name, phone, note) }
    }

    fun deleteStudent(id: Long) {
        viewModelScope.launch { repo.deleteStudent(id) }
    }

    fun addLesson(studentId: Long, day: LocalDate, startMinutes: Int, durationMinutes: Int, title: String, note: String) {
        viewModelScope.launch {
            repo.addLesson(studentId, day.toEpochDay(), startMinutes, durationMinutes, title, note)
        }
    }

    fun updateLesson(l: Lesson) {
        viewModelScope.launch { repo.updateLesson(l) }
    }

    fun setLessonStatus(l: Lesson, status: Int) = updateLesson(l.copy(status = status))

    fun deleteLesson(id: Long) {
        viewModelScope.launch { repo.deleteLesson(id) }
    }
}
