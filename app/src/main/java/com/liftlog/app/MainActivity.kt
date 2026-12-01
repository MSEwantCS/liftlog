package com.liftlog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liftlog.app.data.AppMode
import com.liftlog.app.ui.coach.CoachStudentsScreen
import com.liftlog.app.ui.coach.CoachViewModel
import com.liftlog.app.ui.coach.ScheduleScreen
import com.liftlog.app.ui.coach.StudentDetailScreen
import com.liftlog.app.ui.coach.StudentDetailViewModel
import com.liftlog.app.ui.components.IconDumbbell
import com.liftlog.app.ui.components.IconTrendingUp
import com.liftlog.app.ui.components.LocalWeightUnit
import com.liftlog.app.ui.history.HistoryScreen
import com.liftlog.app.ui.history.HistoryViewModel
import com.liftlog.app.ui.log.LogScreen
import com.liftlog.app.ui.log.LogViewModel
import com.liftlog.app.ui.settings.SettingsScreen
import com.liftlog.app.ui.settings.SettingsViewModel
import com.liftlog.app.ui.stats.StatsScreen
import com.liftlog.app.ui.stats.StatsViewModel
import com.liftlog.app.ui.theme.LiftLogTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsVm: SettingsViewModel = viewModel()
            val themeMode by settingsVm.themeMode.collectAsState()
            val weightUnit by settingsVm.weightUnit.collectAsState()
            val appMode by settingsVm.appMode.collectAsState()

            LiftLogTheme(themeMode) {
                CompositionLocalProvider(LocalWeightUnit provides weightUnit) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        var tab by rememberSaveable { mutableIntStateOf(0) }
                        // 切换模式时回到第一个标签
                        LaunchedEffect(appMode) { tab = 0 }

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            bottomBar = {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                    if (appMode == AppMode.PERSONAL) {
                                        NavigationBarItem(
                                            selected = tab == 0,
                                            onClick = { tab = 0 },
                                            icon = { Icon(IconDumbbell, contentDescription = null) },
                                            label = { Text("记录") }
                                        )
                                        NavigationBarItem(
                                            selected = tab == 1,
                                            onClick = { tab = 1 },
                                            icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                                            label = { Text("历史") }
                                        )
                                        NavigationBarItem(
                                            selected = tab == 2,
                                            onClick = { tab = 2 },
                                            icon = { Icon(IconTrendingUp, contentDescription = null) },
                                            label = { Text("统计") }
                                        )
                                        NavigationBarItem(
                                            selected = tab == 3,
                                            onClick = { tab = 3 },
                                            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                            label = { Text("设置") }
                                        )
                                    } else {
                                        NavigationBarItem(
                                            selected = tab == 0,
                                            onClick = { tab = 0 },
                                            icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                            label = { Text("学员") }
                                        )
                                        NavigationBarItem(
                                            selected = tab == 1,
                                            onClick = { tab = 1 },
                                            icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                                            label = { Text("排课") }
                                        )
                                        NavigationBarItem(
                                            selected = tab == 2,
                                            onClick = { tab = 2 },
                                            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                            label = { Text("设置") }
                                        )
                                    }
                                }
                            }
                        ) { padding ->
                            Box(Modifier.fillMaxSize().padding(padding)) {
                                if (appMode == AppMode.PERSONAL) {
                                    PersonalTabs(tab, settingsVm, onTabChange = { tab = it })
                                } else {
                                    CoachTabs(tab, settingsVm, onTabChange = { tab = it })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalTabs(tab: Int, settingsVm: SettingsViewModel, onTabChange: (Int) -> Unit) {
    val logVm: LogViewModel = viewModel()
    when (tab) {
        0 -> LogScreen(logVm)
        1 -> HistoryScreen(
            vm = viewModel<HistoryViewModel>(),
            onOpenDay = { date -> logVm.selectDate(date); onTabChange(0) }
        )
        2 -> StatsScreen(viewModel<StatsViewModel>())
        else -> SettingsScreen(settingsVm)
    }
}

@Composable
private fun CoachTabs(tab: Int, settingsVm: SettingsViewModel, onTabChange: (Int) -> Unit) {
    val coachVm: CoachViewModel = viewModel()
    val detailVm: StudentDetailViewModel = viewModel()
    // 学员训练 / 学员统计专用实例（key 区分，与个人模式完全隔离）
    val trainingLogVm: LogViewModel = viewModel(key = "coach-training-log")
    val studentStatsVm: StatsViewModel = viewModel(key = "coach-student-stats")

    var openStudentId by rememberSaveable { mutableLongStateOf(-1L) }
    var statsStudentId by rememberSaveable { mutableLongStateOf(-1L) }
    var trainingStudentId by rememberSaveable { mutableLongStateOf(-1L) }
    var trainingDateEpoch by rememberSaveable { mutableLongStateOf(java.time.LocalDate.now().toEpochDay()) }
    var trainingLessonId by rememberSaveable { mutableLongStateOf(-1L) }
    var trainingLessonLabel by rememberSaveable { mutableStateOf("") }

    fun openLessonTraining(l: com.liftlog.app.data.Lesson) {
        trainingStudentId = l.studentId
        trainingDateEpoch = l.dateEpochDay
        trainingLessonId = l.id
        trainingLessonLabel =
            "${com.liftlog.app.util.monthDay(java.time.LocalDate.ofEpochDay(l.dateEpochDay))} " +
            "${com.liftlog.app.util.minutesToHHMM(l.startMinutes)} · ${l.title.ifBlank { "训练课" }}"
        onTabChange(0)
    }

    when (tab) {
        0 -> {
            when {
                trainingStudentId >= 0 -> {
                    val students by coachVm.studentsUi.collectAsState()
                    val name = students.find { it.student.id == trainingStudentId }?.student?.name ?: "学员"
                    LaunchedEffect(trainingStudentId, trainingDateEpoch, trainingLessonId) {
                        trainingLogVm.setScope(
                            student = trainingStudentId,
                            lesson = if (trainingLessonId >= 0) trainingLessonId else null,
                            date = java.time.LocalDate.ofEpochDay(trainingDateEpoch)
                        )
                    }
                    LogScreen(
                        vm = trainingLogVm,
                        studentName = name,
                        lessonInfo = trainingLessonLabel.ifEmpty { null },
                        onBack = { trainingStudentId = -1L; trainingLessonLabel = "" }
                    )
                }
                statsStudentId >= 0 -> {
                    val students by coachVm.studentsUi.collectAsState()
                    val name = students.find { it.student.id == statsStudentId }?.student?.name ?: "学员"
                    LaunchedEffect(statsStudentId) { studentStatsVm.setStudent(statsStudentId) }
                    StatsScreen(
                        vm = studentStatsVm,
                        studentName = name,
                        onBack = { statsStudentId = -1L }
                    )
                }
                openStudentId >= 0 -> {
                    LaunchedEffect(openStudentId) { detailVm.open(openStudentId) }
                    StudentDetailScreen(
                        detailVm,
                        onBack = { openStudentId = -1L },
                        onOpenStats = { statsStudentId = openStudentId },
                        onOpenLessonTraining = { openLessonTraining(it) },
                        onOpenSession = { sum ->
                            trainingStudentId = sum.session.studentId ?: openStudentId
                            trainingDateEpoch = sum.session.dateEpochDay
                            val lid = sum.session.lessonId
                            trainingLessonId = lid ?: -1L
                            trainingLessonLabel = if (lid != null) {
                                val lesson = detailVm.ui.value?.lessons?.find { it.id == lid }
                                if (lesson != null)
                                    "${com.liftlog.app.util.monthDay(java.time.LocalDate.ofEpochDay(lesson.dateEpochDay))} " +
                                    "${com.liftlog.app.util.minutesToHHMM(lesson.startMinutes)} · ${lesson.title.ifBlank { "训练课" }}"
                                else "${com.liftlog.app.util.monthDay(java.time.LocalDate.ofEpochDay(sum.session.dateEpochDay))} 课程记录"
                            } else ""
                        }
                    )
                }
                else -> CoachStudentsScreen(
                    coachVm,
                    onOpenStudent = { openStudentId = it },
                    onOpenStats = { statsStudentId = it }
                )
            }
        }
        1 -> ScheduleScreen(coachVm, onOpenTraining = { openLessonTraining(it) })
        else -> SettingsScreen(settingsVm)
    }
}
