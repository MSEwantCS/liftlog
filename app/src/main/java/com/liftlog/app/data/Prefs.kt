package com.liftlog.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** 重量单位：数据库统一存 kg，显示/输入按此单位换算 */
enum class WeightUnit { KG, LB }

/** 使用模式：个人训练 / 教练（学员+排课+体重） */
enum class AppMode { PERSONAL, COACH }

/** 轻量本地偏好（仅存本机 SharedPreferences） */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("liftlog_prefs", Context.MODE_PRIVATE)

    private inline fun <reified E : Enum<E>> enumFlow(key: String, default: E): MutableStateFlow<E> =
        MutableStateFlow(
            runCatching { enumValueOf<E>(sp.getString(key, default.name)!!) }.getOrDefault(default)
        )

    private val _themeMode = enumFlow("theme", ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode

    private val _weightUnit = enumFlow("weight_unit", WeightUnit.KG)
    val weightUnit: StateFlow<WeightUnit> = _weightUnit

    private val _appMode = enumFlow("app_mode", AppMode.PERSONAL)
    val appMode: StateFlow<AppMode> = _appMode

    /** 内置动作库版本（用于升级时自动补齐新动作） */
    val presetVersion: Int
        get() = sp.getInt("preset_version", 0)

    fun setPresetVersion(version: Int) {
        sp.edit().putInt("preset_version", version).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        sp.edit().putString("theme", mode.name).apply()
        _themeMode.value = mode
    }

    fun setWeightUnit(unit: WeightUnit) {
        sp.edit().putString("weight_unit", unit.name).apply()
        _weightUnit.value = unit
    }

    fun setAppMode(mode: AppMode) {
        sp.edit().putString("app_mode", mode.name).apply()
        _appMode.value = mode
    }
}
