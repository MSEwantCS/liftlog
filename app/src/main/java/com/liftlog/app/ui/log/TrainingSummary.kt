package com.liftlog.app.ui.log

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liftlog.app.data.SetEntry
import com.liftlog.app.data.WeightUnit
import com.liftlog.app.util.fmtVolume
import com.liftlog.app.util.fmtWeight
import com.liftlog.app.util.short
import com.liftlog.app.util.weekdayShort

/**
 * 生成 AI 友好的训练总结文字（v1.4.0）。
 * 个人 / 学员课程范围通用；重量按当前显示单位输出。
 */
fun buildTrainingSummary(
    state: LogUiState,
    unit: WeightUnit,
    studentName: String?,
    lessonInfo: String?
): String {
    val sb = StringBuilder()
    sb.appendLine("【力记 · 训练总结】")
    sb.appendLine("日期：${state.date.year}年${state.date.monthValue}月${state.date.dayOfMonth}日 ${weekdayShort(state.date)}")
    when {
        studentName != null && lessonInfo != null -> sb.appendLine("对象：学员 $studentName（课程：$lessonInfo）")
        studentName != null -> sb.appendLine("对象：学员 $studentName")
        else -> sb.appendLine("对象：个人训练")
    }
    sb.appendLine("重量单位：${unit.short()}")
    sb.appendLine(
        "总容量：${fmtVolume(state.volume, unit)} · 正式组：${state.workingSets} 组 · 动作：${state.blocks.count { it.sets.isNotEmpty() }} 个"
    )
    sb.appendLine()

    fun setStr(s: SetEntry): String =
        if (s.weightKg > 0) "${fmtWeight(s.weightKg, unit)}${unit.short()}×${s.reps}" else "自重×${s.reps}"

    var i = 0
    state.blocks.filter { it.sets.isNotEmpty() }.forEach { b ->
        i++
        sb.appendLine("$i. ${b.exercise.name}（${b.exercise.category}）")
        val warm = b.sets.filter { it.isWarmup }
        val work = b.sets.filter { !it.isWarmup }
        if (warm.isNotEmpty()) sb.appendLine("   热身：" + warm.joinToString("、") { setStr(it) })
        if (work.isNotEmpty()) sb.appendLine("   正式：" + work.joinToString("、") { setStr(it) })
        val line = StringBuilder()
        line.append("   本次最大：")
        line.append(if (b.todayMax > 0) "${fmtWeight(b.todayMax, unit)}${unit.short()}" else "自重")
        if (b.todayBest1RM > 0) line.append("｜估算1RM：${fmtWeight(b.todayBest1RM, unit)}${unit.short()}")
        if (b.prevMax > 0) line.append("｜此前最大：${fmtWeight(b.prevMax, unit)}${unit.short()}")
        if (b.isNewPR) line.append("｜★新纪录")
        sb.appendLine(line)
    }
    sb.appendLine()
    sb.append("请作为专业健身教练，分析本次训练的容量、强度与动作安排，指出亮点与不足，并给出恢复和下次训练的建议。")
    return sb.toString()
}

/** 总结预览对话框：可复制 / 系统分享（纯本地，不联网） */
@Composable
fun TrainingSummaryDialog(summary: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("训练总结") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                SelectionContainer {
                    Text(summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                clipboard.setText(AnnotatedString(summary))
                Toast.makeText(context, "已复制，粘贴给 AI 即可", Toast.LENGTH_LONG).show()
                onDismiss()
            }) { Text("复制文本", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, summary)
                    }
                    context.startActivity(Intent.createChooser(intent, "分享训练总结"))
                }) { Text("分享") }
                TextButton(onClick = onDismiss) { Text("关闭") }
            }
        }
    )
}
