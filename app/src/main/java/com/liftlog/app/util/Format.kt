package com.liftlog.app.util

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToLong

/** 60.0 -> "60"，62.5 -> "62.5" */
fun fmtNum(w: Double): String {
    val r = (w * 100).roundToLong() / 100.0
    return if (r % 1.0 == 0.0) r.toLong().toString()
    else r.toString().trimEnd('0').trimEnd('.')
}

/** 容量显示：>= 10 吨用吨，否则 kg（返回 数值/单位 对） */
fun volumeParts(v: Double): Pair<String, String> =
    if (v >= 10000) Pair(fmtNum((v / 100).roundToLong() / 10.0), "吨")
    else Pair(fmtNum(v), "kg")

fun fmtVolume(v: Double): String {
    val (n, u) = volumeParts(v)
    return "$n $u"
}

fun weekdayShort(d: LocalDate): String = when (d.dayOfWeek) {
    DayOfWeek.MONDAY -> "周一"
    DayOfWeek.TUESDAY -> "周二"
    DayOfWeek.WEDNESDAY -> "周三"
    DayOfWeek.THURSDAY -> "周四"
    DayOfWeek.FRIDAY -> "周五"
    DayOfWeek.SATURDAY -> "周六"
    DayOfWeek.SUNDAY -> "周日"
}

/** "11月19日 · 周三" */
fun dateLabel(d: LocalDate): String = "${d.monthValue}月${d.dayOfMonth}日 · ${weekdayShort(d)}"

/** 今天 / 昨天 / 前天 / 日期 */
fun relativeDayLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        today.minusDays(2) -> "前天"
        else -> dateLabel(d)
    }
}

/** 图表坐标轴用 "11/19" */
fun monthDay(d: LocalDate): String = "${d.monthValue}/${d.dayOfMonth}"

/** Epley 公式估算 1RM */
fun estimate1RM(weightKg: Double, reps: Int): Double =
    if (weightKg <= 0.0 || reps <= 0) 0.0
    else if (reps == 1) weightKg
    else weightKg * (1.0 + reps / 30.0)
