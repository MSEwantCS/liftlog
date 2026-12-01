package com.liftlog.app.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.LiftLogApp
import com.liftlog.app.data.SessionSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HistoryDayUi(
    val summary: SessionSummary,
    val date: LocalDate,
    val exerciseNames: List<String>
)

class HistoryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LiftLogApp).repository

    val days: StateFlow<List<HistoryDayUi>> = combine(
        repo.sessionSummaries, repo.allSets
    ) { summaries, allSets ->
        // 个人历史只取个人训练的动作名（学员数据不混入）
        val namesByDay = allSets.filter { it.studentId == null }
            .groupBy { it.dateEpochDay }.mapValues { (_, list) ->
                list.groupBy { it.exerciseName }.entries
                    .sortedByDescending { (_, sets) -> sets.sumOf { it.set.weightKg * it.set.reps } }
                    .map { it.key }
            }
        summaries.map { s ->
            HistoryDayUi(
                summary = s,
                date = LocalDate.ofEpochDay(s.session.dateEpochDay),
                exerciseNames = namesByDay[s.session.dateEpochDay] ?: emptyList()
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch { repo.deleteSession(sessionId) }
    }
}
