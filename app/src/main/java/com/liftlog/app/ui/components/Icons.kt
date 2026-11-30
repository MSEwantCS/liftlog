package com.liftlog.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * 自绘图标（避免引入体积庞大的 material-icons-extended）。
 * 颜色固定为 Black，实际显示颜色由 Icon 的 tint 决定。
 */

private fun nodes(path: String) = PathParser().parsePathString(path).toNodes()

val IconDumbbell: ImageVector by lazy {
    ImageVector.Builder(
        name = "Dumbbell",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = nodes(
                "M1.5,9.5 h2 v5 h-2 z " +
                "M4.5,6.5 h3.2 v11 h-3.2 z " +
                "M7.7,10.6 h8.6 v2.8 h-8.6 z " +
                "M16.3,6.5 h3.2 v11 h-3.2 z " +
                "M20.5,9.5 h2 v5 h-2 z"
            ),
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.NonZero
        )
    }.build()
}

val IconTrendingUp: ImageVector by lazy {
    ImageVector.Builder(
        name = "TrendingUp",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = nodes("M3,17 L9,11 L13,15 L21,7"),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
        addPath(
            pathData = nodes("M15,7 h6 v6"),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()
}
