package com.liftlog.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liftlog.app.data.AppMode
import com.liftlog.app.data.CATEGORIES
import com.liftlog.app.data.Exercise
import com.liftlog.app.data.ThemeMode
import com.liftlog.app.data.WeightUnit
import com.liftlog.app.ui.components.AddExerciseDialog
import com.liftlog.app.ui.components.CategoryTag
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.ScreenHeader
import com.liftlog.app.ui.components.SectionCard
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: SettingsViewModel) {
    val theme by vm.themeMode.collectAsState()
    val unit by vm.weightUnit.collectAsState()
    val mode by vm.appMode.collectAsState()
    val exercises by vm.exercises.collectAsState()
    val context = LocalContext.current

    var showManager by remember { mutableStateOf(false) }
    var showClear1 by remember { mutableStateOf(false) }
    var showClear2 by remember { mutableStateOf(false) }
    var importUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val toast: (String) -> Unit = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { vm.export(it, toast) } }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { importUri = it } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("设置", "力记 · 纯本地健身记录") }

        item {
            SectionCard("外观") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(theme == ThemeMode.SYSTEM, { vm.setTheme(ThemeMode.SYSTEM) }, { Text("跟随系统") })
                    FilterChip(theme == ThemeMode.LIGHT, { vm.setTheme(ThemeMode.LIGHT) }, { Text("浅色") })
                    FilterChip(theme == ThemeMode.DARK, { vm.setTheme(ThemeMode.DARK) }, { Text("深色") })
                }
            }
        }

        item {
            SectionCard("重量单位", "数据统一以 kg 存储，切换单位只改变显示与输入") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(unit == WeightUnit.KG, { vm.setWeightUnit(WeightUnit.KG) }, { Text("kg 公斤") })
                    FilterChip(unit == WeightUnit.LB, { vm.setWeightUnit(WeightUnit.LB) }, { Text("lb 磅") })
                }
            }
        }

        item {
            SectionCard("使用模式", "教练模式：学员档案、排课与学员体重记录") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(mode == AppMode.PERSONAL, { vm.setAppMode(AppMode.PERSONAL) }, { Text("个人模式") })
                    FilterChip(mode == AppMode.COACH, { vm.setAppMode(AppMode.COACH) }, { Text("教练模式") })
                }
            }
        }

        item {
            SectionCard(
                "动作管理",
                "内置 ${exercises.count { !it.isCustom && !it.archived }} 个 · 自定义 ${exercises.count { it.isCustom && !it.archived }} 个"
            ) {
                OutlinedButton(onClick = { showManager = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("管理动作库")
                }
            }
        }

        item {
            SectionCard("数据备份", "JSON 文件保存到你选择的位置，应用不会联网") {
                Button(
                    onClick = { exportLauncher.launch("力记备份-${LocalDate.now()}.json") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("导出备份") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("导入备份（覆盖当前数据）") }
            }
        }

        item {
            SectionCard("隐私承诺") {
                PrivacyRow("无网络权限：系统层面禁止本应用联网")
                PrivacyRow("无账号：打开即用，无需登录")
                PrivacyRow("无第三方 SDK：不收集、不上传任何数据")
                PrivacyRow("数据仅存本机：卸载前请先导出备份")
            }
        }

        item {
            SectionCard("危险操作") {
                TextButton(onClick = { showClear1 = true }) {
                    Icon(Icons.Filled.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(6.dp))
                    Text("清空所有数据", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "力记 LiftLog v1.2.0",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "为认真训练的你而做",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }

    if (showManager) {
        ExerciseManagerSheet(exercises, vm, onDismiss = { showManager = false })
    }
    if (showClear1) {
        ConfirmDialog(
            title = "清空所有数据？",
            text = "将删除全部训练记录、自定义动作，以及教练模式的全部学员、体重与课程数据，且无法恢复。建议先导出备份。",
            confirmLabel = "继续",
            danger = true,
            onConfirm = { showClear2 = true },
            onDismiss = { showClear1 = false }
        )
    }
    if (showClear2) {
        ConfirmDialog(
            title = "最后确认",
            text = "真的要清空所有数据吗？此操作不可撤销。",
            confirmLabel = "清空",
            danger = true,
            onConfirm = { vm.clearAll(); toast("已清空所有数据") },
            onDismiss = { showClear2 = false }
        )
    }
    importUri?.let { uri ->
        ConfirmDialog(
            title = "导入备份",
            text = "导入将覆盖当前全部数据，确定继续？",
            confirmLabel = "导入",
            onConfirm = { vm.import(uri, toast) },
            onDismiss = { importUri = null }
        )
    }
}

@Composable
private fun PrivacyRow(text: String) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Lock, null,
            Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseManagerSheet(
    exercises: List<Exercise>,
    vm: SettingsViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Exercise?>(null) }

    val active = exercises.filter { !it.archived }
    val archived = exercises.filter { it.archived }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxHeight(0.94f).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("动作库", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { showAdd = true }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("自定义")
                }
            }
            Text(
                "隐藏的动作不出现在选择列表，历史记录不受影响",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            LazyColumn(Modifier.weight(1f)) {
                CATEGORIES.forEach { cat ->
                    val list = active.filter { it.category == cat }
                    if (list.isNotEmpty()) {
                        item(key = "m_header_$cat") {
                            Text(
                                cat,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                            )
                        }
                        items(list, key = { it.id }) { e ->
                            ManagerRow(
                                e = e,
                                onArchive = { vm.setArchived(e.id, true) },
                                onDelete = if (e.isCustom) { { deleteTarget = e } } else null
                            )
                        }
                    }
                }
                if (archived.isNotEmpty()) {
                    item(key = "m_archived_header") {
                        Text(
                            "已隐藏",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
                        )
                    }
                    items(archived, key = { it.id }) { e ->
                        ManagerRow(e = e, onRestore = { vm.setArchived(e.id, false) })
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showAdd) {
        AddExerciseDialog(onConfirm = { n, c -> vm.addCustom(n, c) }, onDismiss = { showAdd = false })
    }
    deleteTarget?.let { e ->
        ConfirmDialog(
            title = "删除「${e.name}」",
            text = "仅可删除没有历史记录的自定义动作；有记录的动作请使用「隐藏」。",
            confirmLabel = "删除",
            danger = true,
            onConfirm = {
                vm.deleteCustom(e.id) { ok ->
                    if (!ok) Toast.makeText(context, "该动作已有历史记录，只能隐藏", Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ManagerRow(
    e: Exercise,
    onArchive: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(e.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        if (e.isBodyweight) {
            CategoryTag("自重")
            Spacer(Modifier.width(4.dp))
        }
        if (e.isCustom) {
            CategoryTag("自定义")
            Spacer(Modifier.width(4.dp))
        }
        if (onRestore != null) {
            TextButton(onClick = onRestore) { Text("恢复") }
        }
        if (onArchive != null) {
            TextButton(onClick = onArchive) { Text("隐藏") }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Filled.Delete, contentDescription = "删除",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
