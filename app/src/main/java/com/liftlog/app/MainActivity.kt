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
                                    CoachTabs(tab, settingsVm)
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
private fun CoachTabs(tab: Int, settingsVm: SettingsViewModel) {
    val coachVm: CoachViewModel = viewModel()
    val detailVm: StudentDetailViewModel = viewModel()
    // 学员训练专用 LogViewModel 实例（key 区分，与个人模式完全隔离）
    val trainingLogVm: LogViewModel = viewModel(key = "coach-training-log")
    var openStudentId by rememberSaveable { mutableLongStateOf(-1L) }
    var trainingStudentId by rememberSaveable { mutableLongStateOf(-1L) }
    var trainingDateEpoch by rememberSaveable { mutableLongStateOf(java.time.LocalDate.now().toEpochDay()) }

    when (tab) {
        0 -> {
            when {
                trainingStudentId >= 0 -> {
                    val students by coachVm.studentsUi.collectAsState()
                    val name = students.find { it.student.id == trainingStudentId }?.student?.name ?: "学员"
                    LaunchedEffect(trainingStudentId, trainingDateEpoch) {
                        trainingLogVm.setStudent(trainingStudentId)
                        trainingLogVm.selectDate(java.time.LocalDate.ofEpochDay(trainingDateEpoch))
                    }
                    LogScreen(
                        vm = trainingLogVm,
                        studentName = name,
                        onBack = { trainingStudentId = -1L }
                    )
                }
                openStudentId >= 0 -> {
                    LaunchedEffect(openStudentId) { detailVm.open(openStudentId) }
                    StudentDetailScreen(
                        detailVm,
                        onBack = { openStudentId = -1L },
                        onOpenTraining = { date ->
                            trainingStudentId = openStudentId
                            trainingDateEpoch = date.toEpochDay()
                        }
                    )
                }
                else -> CoachStudentsScreen(coachVm, onOpenStudent = { openStudentId = it })
            }
        }
        1 -> ScheduleScreen(coachVm)
        else -> SettingsScreen(settingsVm)
    }
}
