# 力记 LiftLog

一款**完全离线**的安卓健身记录应用：记录每天训练的动作、组数、次数与重量，自动追踪最大重量与个人纪录（PR），并在本机完成简洁的数据分析。v1.1.0 新增 **kg/lb 单位切换** 与 **教练模式**；v1.2.0 扩充动作库至 **81 个**，并支持**教练为学员记录训练**（与个人模式完全相同的记录逻辑）。

**无网络权限 · 无账号登录 · 无第三方 SDK · 不收集任何数据。**

---

## 功能

### 📝 记录
- 按天记录训练：动作 → 组（重量 × 次数），支持热身组标记
- 内置 **81 个**常见健身动作（胸/背/腿/肩/手臂/核心/其他），支持自定义动作
  - v1.2.0 新增 34 个：单臂哑铃划船、T杠划船、反手杠铃划船、宽距/对握高位下拉、器械划船、相扑硬拉、直腿硬拉、哈克深蹲、保加利亚分腿蹲、高脚杯深蹲、坐姿提踵、史密斯卧推、器械推胸、蝴蝶机夹胸、上斜哑铃飞鸟、上斜绳索夹胸、器械侧平举、反向蝴蝶机、哑铃耸肩、杠铃直立划船、绳索弯举、集中弯举、仰卧臂屈伸、窄距卧推、悬垂提膝、绳索卷腹、侧平板支撑、龙旗、壶铃抓举、壶铃高翻、雪橇推行、药球砸地等
  - **老用户升级后自动补齐新动作**（按名称去重，不影响已有动作与记录）
- 自动记住每个动作上次使用的重量，一键 ±2.5kg（lb 模式 ±5lb）/ ±1 次快速调整
- 自重动作支持（0 即纯自重，也可记录负重）
- 自动计算当日最大重量与估算 1RM（Epley 公式）
- 打破历史纪录时显示「新纪录」徽章
- 每日备注、补记往日训练（日期切换 / 日历选择）

### ⚖️ 重量单位（v1.1.0）
- 设置中一键切换 **kg 公斤 / lb 磅**（1 lb = 0.45359237 kg）
- 数据统一以 kg 存储，切换单位只改变显示与输入，历史数据无损
- 覆盖全部界面：记录、历史、统计图表、PR、容量、学员体重

### 🧑‍🏫 教练模式（v1.1.0，v1.2.0 增强）
在「设置 → 使用模式」切换到教练模式，底部导航变为 **学员 / 排课 / 设置**：
- **学员管理**：添加/编辑/删除学员（姓名、联系方式、目标/伤病史备注），全部仅存本机
- **学员训练记录（v1.2.0）**：教练可为每位学员记录训练，逻辑与个人模式完全一致——动作×组（重量×次数）、热身组、自重、上次重量记忆、当日最大/估算1RM、学员自己的 PR 徽章、每日备注、补记往日；学员详情页展示训练日列表，点击任意一天查看/修改
- **数据隔离**：学员训练数据不计入个人历史/统计；PR 与上次重量记忆按"个人/每位学员"各自独立
- **学员体重**：为每位学员按日期记录体重，自动绘制趋势曲线、显示较首次变化（↑/↓），支持编辑/删除
- **课程排课**：周视图日历（每天课程数一目了然）+ 当日课程列表；课程含学员、日期、开始时间、时长（30/45/60/90/120 分钟）、主题与备注；状态流转：待上课 → 已完成 / 已取消
- 学员详情页汇总训练记录、体重趋势与全部课程，可直接排课
- 个人模式数据与教练模式数据互不影响，随时切换

### 📅 历史
- 按天倒序浏览全部训练日：动作、组数、容量、当日最大重量
- 点击任意一天回到记录页查看 / 修改 / 删除

### 📊 统计（全部本机计算）
- 总览：训练天数、总容量、正式组数、本周训练天数
- 训练频率热力图（近 12 周）
- 每周容量柱状图（近 8 周）
- 单动作分析：每日最大重量趋势曲线、历史最大、估算 1RM、纪录时刻（PR 列表）

### ⚙️ 设置
- 浅色 / 深色 / 跟随系统主题
- 重量单位（kg/lb）、使用模式（个人/教练）
- 动作库管理：自定义、隐藏、恢复、删除
- 本地 JSON 备份导出 / 导入（含教练数据，兼容 v1.0 备份）
- 清空数据（双重确认）

## 隐私设计

- `AndroidManifest.xml` **不声明任何权限**（包括 `INTERNET`）——系统在沙箱层面禁止本应用访问网络
- 数据仅存储在应用私有目录的 SQLite 数据库中（`liftlog.db`）
- `allowBackup=false`，不参与系统云备份
- 无任何统计 / 广告 / 推送 SDK
- 卸载应用会删除全部数据，卸载前请先在「设置 → 数据备份」导出

## 安装

- 系统要求：Android 8.0（API 26）及以上
- 直接安装 `力记-LiftLog-v1.2.0-debug.apk`（需允许「安装未知来源应用」）
- 或使用 adb：`adb install 力记-LiftLog-v1.2.0-debug.apk`
- **v1.0 / v1.1 用户直接覆盖安装即可**：数据库自动迁移（v1→v2→v3），全部数据无损保留，新动作自动补齐

> debug 包与正式包（applicationId 后缀不同）可共存。正式发布请使用自己的签名构建 release 版。

## 从源码构建

环境要求：JDK 17、Android SDK（compileSdk 34）、Gradle 8.7（已含 wrapper）

```bash
# Android Studio（Ladybug 及以上）直接打开本目录即可
# 或命令行：
./gradlew :app:assembleDebug      # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease    # 产物：app/build/outputs/apk/release/app-release.apk
```

国内网络已在 `settings.gradle.kts` 配置阿里云 Maven 镜像、wrapper 使用腾讯镜像，可直连构建。

小内存机器构建可参考 `gradle.properties` 中的保守内存配置；正常开发机可适当调大 `org.gradle.jvmargs`。

## 技术栈

| 层 | 技术 |
|---|---|
| 语言 | Kotlin 2.0 |
| UI | Jetpack Compose + Material 3（自绘折线图/柱状图/热力图，无图表库依赖） |
| 存储 | Room（SQLite）+ SharedPreferences |
| 架构 | MVVM（AndroidViewModel + StateFlow） |
| 备份 | org.json（系统内置）+ Storage Access Framework |
| 最低版本 | Android 8.0（API 26），目标 API 34 |

## 项目结构

```
app/src/main/java/com/liftlog/app/
├── LiftLogApp.kt            # Application：数据库/仓库初始化、动作库版本化同步
├── MainActivity.kt          # 单 Activity + 模式感知底部导航（个人：记录/历史/统计/设置；教练：学员/排课/设置）
├── data/
│   ├── Entities.kt          # Exercise / Session(studentId) / SetEntry + Student / BodyWeight / Lesson
│   ├── Daos.kt              # Room DAO（Flow 响应式查询，个人/学员范围隔离）
│   ├── AppDatabase.kt       # 数据库定义（v3，含 1→2、2→3 自动迁移）
│   ├── PresetExercises.kt   # 内置动作库（81 个，PRESET_VERSION 版本化补齐）
│   ├── Repository.kt        # 业务仓库（PR/容量/1RM/学员/课程逻辑入口）
│   ├── Backup.kt            # JSON 导出/导入（schema v3，兼容 v1/v2）
│   └── Prefs.kt             # 主题/单位/模式/动作库版本偏好
├── ui/
│   ├── theme/               # Material 3 配色（暖白+活力橙 / 暖黑+柔橙）
│   ├── components/          # 通用组件 + 自绘图标 + Canvas 图表 + 单位 CompositionLocal
│   ├── log/                 # 记录页（个人与学员共用；日期切换、动作块、组编辑、动作选择器）
│   ├── history/             # 历史页（仅个人）
│   ├── stats/               # 统计页（仅个人）
│   ├── coach/               # 教练模块（学员列表/详情、训练记录入口、体重趋势、排课周视图、对话框）
│   └── settings/            # 设置页（主题/单位/模式/动作管理/备份/隐私/清空）
└── util/
    ├── Format.kt            # 数字/日期格式化、Epley 1RM 公式
    └── Units.kt             # kg/lb 换算与单位感知格式化
```

## 数据格式（备份 JSON）

```json
{
  "app": "liftlog",
  "schemaVersion": 3,
  "exportedAt": "2026-12-01T12:00:00",
  "exercises":   [{ "id": 1, "name": "杠铃卧推", "category": "胸部", "...": "..." }],
  "sessions":    [{ "id": 1, "dateEpochDay": 20777, "note": "", "studentId": null }],
  "sets":        [{ "id": 1, "sessionId": 1, "exerciseId": 1, "weightKg": 60.0, "reps": 8, "position": 1, "isWarmup": false }],
  "students":    [{ "id": 1, "name": "小张", "phone": "", "note": "增肌目标" }],
  "bodyWeights": [{ "id": 1, "studentId": 1, "dateEpochDay": 20777, "weightKg": 70.5, "note": "" }],
  "lessons":     [{ "id": 1, "studentId": 1, "dateEpochDay": 20780, "startMinutes": 600, "durationMinutes": 60, "title": "胸部力量", "status": 0 }]
}
```

- 重量一律以 **kg** 存储；`sessions.studentId` 为 null 表示个人训练，非 null 表示该学员的训练（v3）
- `startMinutes` 为当日 0 点起的分钟数（600 = 10:00）；`status`：0 待上课 / 1 已完成 / 2 已取消
- 导入为**整体覆盖**（事务内先清空再写回，保留原始 id 与外键关系）
- v1.2.0 可导入 v1.0 / v1.1 备份；旧版本无法导入 v3 备份

---

为认真训练的你而做。🏋️
