package com.liftlog.app.util

import com.liftlog.app.data.WeightUnit
import kotlin.math.roundToLong

/** 1 磅 = 0.45359237 千克（国际磅） */
const val KG_PER_LB = 0.45359237

fun WeightUnit.short(): String = if (this == WeightUnit.KG) "kg" else "lb"

fun WeightUnit.label(): String = if (this == WeightUnit.KG) "kg 公斤" else "lb 磅"

/** kg → 显示单位 */
fun Double.kgToDisplay(unit: WeightUnit): Double =
    if (unit == WeightUnit.KG) this else this / KG_PER_LB

/** 显示单位 → kg（入库前调用） */
fun Double.displayToKg(unit: WeightUnit): Double =
    if (unit == WeightUnit.KG) this else this * KG_PER_LB

/** 格式化重量（lb 保留 1 位小数，kg 最多 2 位） */
fun fmtWeight(kg: Double, unit: WeightUnit): String {
    val v = kg.kgToDisplay(unit)
    return if (unit == WeightUnit.KG) fmtNum(v) else fmtNum((v * 10).roundToLong() / 10.0)
}

fun fmtWeightWithUnit(kg: Double, unit: WeightUnit): String = "${fmtWeight(kg, unit)} ${unit.short()}"

/** 容量显示（数值/单位对）：kg 模式 ≥10 吨用吨；lb 模式 ≥1 万用 k lb */
fun volumeParts(vKg: Double, unit: WeightUnit): Pair<String, String> {
    val v = vKg.kgToDisplay(unit)
    return if (unit == WeightUnit.KG) {
        if (v >= 10000) Pair(fmtNum((v / 100).roundToLong() / 10.0), "吨")
        else Pair(fmtNum(v), "kg")
    } else {
        if (v >= 10000) Pair(fmtNum((v / 100).roundToLong() / 10.0), "k lb")
        else Pair(fmtNum(v.roundToLong().toDouble()), "lb")
    }
}

fun fmtVolume(vKg: Double, unit: WeightUnit): String {
    val (n, u) = volumeParts(vKg, unit)
    return "$n $u"
}

/** 快捷步进：kg ±2.5，lb ±5 */
fun weightStep(unit: WeightUnit): Double = if (unit == WeightUnit.KG) 2.5 else 5.0

/** 分钟数 → "HH:MM" */
fun minutesToHHMM(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
