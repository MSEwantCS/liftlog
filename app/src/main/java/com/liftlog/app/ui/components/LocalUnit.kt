package com.liftlog.app.ui.components

import androidx.compose.runtime.compositionLocalOf
import com.liftlog.app.data.WeightUnit

/**
 * 全局重量单位（由 MainActivity 提供）。
 * 数据库与 ViewModel 一律使用 kg；只有 UI 显示/输入层做换算。
 */
val LocalWeightUnit = compositionLocalOf { WeightUnit.KG }
