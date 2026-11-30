package com.liftlog.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liftlog.app.util.fmtNum
import com.liftlog.app.util.monthDay
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToLong

data class LinePoint(val date: LocalDate, val value: Double)
data class BarEntry(val label: String, val value: Double, val highlight: Boolean = false)

/** 最大重量趋势折线图（含渐变填充与数值标注）。points 的 value 应为显示单位。 */
@Composable
fun LineChart(
    points: List<LinePoint>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    valueLabel: (Double) -> String = { fmtNum(it) }
) {
    if (points.isEmpty()) {
        Box(modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
            Text("暂无数据", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)

    Canvas(modifier.fillMaxWidth().height(200.dp)) {
        val leftPad = 42.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 20.dp.toPx()
        val bottomPad = 22.dp.toPx()
        val w = size.width - leftPad - rightPad
        val h = size.height - topPad - bottomPad

        var minV = points.minOf { it.value }
        var maxV = points.maxOf { it.value }
        if (maxV - minV < 1e-6) { minV -= 5.0; maxV += 5.0 }
        val pad = (maxV - minV) * 0.12
        minV -= pad; maxV += pad

        val minD = points.first().date.toEpochDay()
        val maxD = points.last().date.toEpochDay()
        fun x(day: Long): Float =
            if (maxD == minD) leftPad + w / 2f
            else leftPad + (day - minD).toFloat() / (maxD - minD).toFloat() * w
        fun y(v: Double): Float = topPad + h - ((v - minV) / (maxV - minV)).toFloat() * h

        // 网格与纵轴标签
        for (i in 0..3) {
            val v = minV + (maxV - minV) * i / 3.0
            val yy = y(v)
            drawLine(gridColor, Offset(leftPad, yy), Offset(size.width - rightPad, yy), strokeWidth = 1f)
            val tl = measurer.measure(AnnotatedString(valueLabel(v)), labelStyle)
            drawText(tl, topLeft = Offset(leftPad - tl.size.width - 6f, yy - tl.size.height / 2f))
        }

        // 折线与渐变填充
        val path = Path()
        points.forEachIndexed { i, p ->
            val px = x(p.date.toEpochDay()); val py = y(p.value)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        if (points.size > 1) {
            val fill = Path().apply {
                addPath(path)
                lineTo(x(points.last().date.toEpochDay()), topPad + h)
                lineTo(x(points.first().date.toEpochDay()), topPad + h)
                close()
            }
            drawPath(
                fill,
                brush = Brush.verticalGradient(
                    listOf(color.copy(alpha = 0.22f), Color.Transparent),
                    startY = topPad, endY = topPad + h
                )
            )
        }
        drawPath(
            path, color = color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        points.forEach { p ->
            drawCircle(color, radius = 3.dp.toPx(), center = Offset(x(p.date.toEpochDay()), y(p.value)))
        }

        // 最新数值标注
        val last = points.last()
        val valueStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
        val tl = measurer.measure(AnnotatedString(valueLabel(last.value)), valueStyle)
        val lx = (x(last.date.toEpochDay()) - tl.size.width / 2f)
            .coerceIn(leftPad, size.width - rightPad - tl.size.width)
        drawText(tl, topLeft = Offset(lx, (y(last.value) - tl.size.height - 6f).coerceAtLeast(0f)))

        // 横轴首尾日期
        val firstLabel = measurer.measure(AnnotatedString(monthDay(points.first().date)), labelStyle)
        drawText(firstLabel, topLeft = Offset(leftPad, size.height - bottomPad + 6f))
        if (points.size > 1) {
            val lastLabel = measurer.measure(AnnotatedString(monthDay(last.date)), labelStyle)
            drawText(lastLabel, topLeft = Offset(size.width - rightPad - lastLabel.size.width, size.height - bottomPad + 6f))
        }
    }
}

/** 每周容量柱状图。entries 的 value 应为显示单位。 */
@Composable
fun BarChart(
    entries: List<BarEntry>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    valueLabel: (Double) -> String = { v ->
        if (v >= 10000) "${fmtNum((v / 100).roundToLong() / 10.0)}t" else fmtNum(v)
    }
) {
    if (entries.isEmpty()) {
        Box(modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            Text("暂无数据", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = TextStyle(fontSize = 9.sp, color = labelColor)
    val valueStyle = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = labelColor)

    Canvas(modifier.fillMaxWidth().height(180.dp)) {
        val topPad = 16.dp.toPx()
        val bottomPad = 20.dp.toPx()
        val h = size.height - topPad - bottomPad
        val maxV = (entries.maxOf { it.value }).coerceAtLeast(1.0)
        val n = entries.size
        val slot = size.width / n
        val barW = min(slot * 0.55f, 34.dp.toPx())

        entries.forEachIndexed { i, e ->
            val cx = slot * i + slot / 2f
            val barH = (e.value / maxV).toFloat() * h
            if (e.value > 0) {
                drawRoundRect(
                    color = if (e.highlight) color else color.copy(alpha = 0.4f),
                    topLeft = Offset(cx - barW / 2f, topPad + h - barH),
                    size = Size(barW, barH.coerceAtLeast(2.dp.toPx())),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                val vText = valueLabel(e.value)
                val tl = measurer.measure(AnnotatedString(vText), valueStyle)
                drawText(tl, topLeft = Offset(cx - tl.size.width / 2f, topPad + h - barH - tl.size.height - 3f))
            }
            val tl = measurer.measure(AnnotatedString(e.label), labelStyle)
            drawText(tl, topLeft = Offset(cx - tl.size.width / 2f, size.height - bottomPad + 6f))
        }
    }
}

/** 训练频率热力图（GitHub 风格，近 N 周） */
@Composable
fun Heatmap(
    volumes: Map<LocalDate, Double>,
    weeks: Int = 12,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val labelStyle = TextStyle(fontSize = 9.sp, color = labelColor)

    val today = LocalDate.now()
    val start = today.with(DayOfWeek.MONDAY).minusWeeks((weeks - 1).toLong())
    val maxV = volumes.values.maxOrNull() ?: 0.0
    val levels = listOf(
        emptyColor,
        color.copy(alpha = 0.25f),
        color.copy(alpha = 0.45f),
        color.copy(alpha = 0.7f),
        color
    )

    Canvas(modifier.fillMaxWidth().height(170.dp)) {
        val labelW = 16.dp.toPx()
        val gap = 3.dp.toPx()
        val cellW = (size.width - labelW - gap * (weeks - 1)) / weeks
        val cellH = (size.height - gap * 6) / 7
        val cell = min(cellW, cellH)

        for (c in 0 until weeks) {
            for (r in 0..6) {
                val date = start.plusDays((c * 7 + r).toLong())
                if (date > today) continue
                val v = volumes[date]
                val level = when {
                    v == null -> 0                       // 未训练
                    maxV <= 0.0 || v <= 0.0 -> 1         // 训练了但容量为 0（如自重/热身）
                    else -> ceil(v / maxV * 4).toInt().coerceIn(1, 4)
                }
                drawRoundRect(
                    color = levels[level],
                    topLeft = Offset(labelW + c * (cell + gap), r * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
        listOf(0 to "一", 2 to "三", 4 to "五").forEach { (r, t) ->
            val tl = measurer.measure(AnnotatedString(t), labelStyle)
            drawText(tl, topLeft = Offset(0f, r * (cell + gap) + cell / 2f - tl.size.height / 2f))
        }
    }

    Row(
        modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("少", style = MaterialTheme.typography.labelSmall, color = labelColor)
        Spacer(Modifier.width(4.dp))
        levels.forEach { c ->
            Box(Modifier.size(10.dp).padding(0.5.dp).then(
                Modifier.backgroundCompat(c)
            ))
            Spacer(Modifier.width(3.dp))
        }
        Text("多", style = MaterialTheme.typography.labelSmall, color = labelColor)
        Spacer(Modifier.weight(1f))
        Text("近 $weeks 周 · 颜色越深容量越大", style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
}

@Composable
private fun Modifier.backgroundCompat(color: Color): Modifier =
    this.background(color = color, shape = RoundedCornerShape(2.dp))
