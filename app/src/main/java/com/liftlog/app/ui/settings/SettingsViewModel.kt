package com.liftlog.app.ui.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.LiftLogApp
import com.liftlog.app.data.AppMode
import com.liftlog.app.data.Exercise
import com.liftlog.app.data.ThemeMode
import com.liftlog.app.data.WeightUnit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LiftLogApp).repository
    private val prefs = (app as LiftLogApp).prefs

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
    val weightUnit: StateFlow<WeightUnit> = prefs.weightUnit
    val appMode: StateFlow<AppMode> = prefs.appMode

    val exercises: StateFlow<List<Exercise>> =
        repo.allExercises.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setTheme(mode: ThemeMode) = prefs.setThemeMode(mode)

    fun setWeightUnit(unit: WeightUnit) = prefs.setWeightUnit(unit)

    fun setAppMode(mode: AppMode) = prefs.setAppMode(mode)

    fun addCustom(name: String, category: String) {
        viewModelScope.launch { repo.addCustomExercise(name, category) }
    }

    fun setArchived(exerciseId: Long, archived: Boolean) {
        viewModelScope.launch { repo.setArchived(exerciseId, archived) }
    }

    fun deleteCustom(exerciseId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(repo.deleteCustomExercise(exerciseId)) }
    }

    fun clearAll() {
        viewModelScope.launch { repo.clearAll() }
    }

    fun export(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val out = getApplication<Application>().contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("无法写入所选文件")
                out.use { repo.exportTo(it) }
                onResult("备份已导出")
            } catch (e: Exception) {
                onResult("导出失败：${e.message}")
            }
        }
    }

    fun import(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val input = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("无法读取所选文件")
                val r = input.use { repo.importFrom(it) }
                onResult(
                    "导入成功：${r.exercises} 个动作 · ${r.days} 天 · ${r.sets} 组" +
                        if (r.students > 0) " · ${r.students} 位学员" else ""
                )
            } catch (e: Exception) {
                onResult(e.message ?: "导入失败")
            }
        }
    }
}
