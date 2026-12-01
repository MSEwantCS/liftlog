package com.liftlog.app.data

/** 动作分类（固定顺序） */
val CATEGORIES = listOf("胸部", "背部", "腿部", "肩部", "手臂", "核心", "其他")

/** 内置动作库版本：新增动作时 +1，老用户启动时按名称自动补齐 */
const val PRESET_VERSION = 2

/** 内置动作库：name / category / 是否自重动作 */
val PRESET_EXERCISES: List<Triple<String, String, Boolean>> = listOf(
    // 胸部
    Triple("杠铃卧推", "胸部", false),
    Triple("上斜杠铃卧推", "胸部", false),
    Triple("哑铃卧推", "胸部", false),
    Triple("上斜哑铃卧推", "胸部", false),
    Triple("哑铃飞鸟", "胸部", false),
    Triple("绳索夹胸", "胸部", false),
    Triple("双杠臂屈伸", "胸部", true),
    Triple("俯卧撑", "胸部", true),
    // 背部
    Triple("硬拉", "背部", false),
    Triple("引体向上", "背部", true),
    Triple("高位下拉", "背部", false),
    Triple("杠铃划船", "背部", false),
    Triple("哑铃划船", "背部", false),
    Triple("坐姿划船", "背部", false),
    Triple("直臂下压", "背部", false),
    Triple("山羊挺身", "背部", true),
    // 腿部
    Triple("杠铃深蹲", "腿部", false),
    Triple("前蹲", "腿部", false),
    Triple("腿举", "腿部", false),
    Triple("罗马尼亚硬拉", "腿部", false),
    Triple("臀推", "腿部", false),
    Triple("腿屈伸", "腿部", false),
    Triple("腿弯举", "腿部", false),
    Triple("箭步蹲", "腿部", false),
    Triple("站姿提踵", "腿部", false),
    // 肩部
    Triple("杠铃推举", "肩部", false),
    Triple("哑铃推举", "肩部", false),
    Triple("阿诺德推举", "肩部", false),
    Triple("侧平举", "肩部", false),
    Triple("前平举", "肩部", false),
    Triple("俯身飞鸟", "肩部", false),
    Triple("面拉", "肩部", false),
    Triple("耸肩", "肩部", false),
    // 手臂
    Triple("杠铃弯举", "手臂", false),
    Triple("哑铃弯举", "手臂", false),
    Triple("锤式弯举", "手臂", false),
    Triple("牧师凳弯举", "手臂", false),
    Triple("绳索下压", "手臂", false),
    Triple("颈后臂屈伸", "手臂", false),
    // 核心
    Triple("卷腹", "核心", true),
    Triple("悬垂举腿", "核心", true),
    Triple("俄罗斯转体", "核心", false),
    Triple("健腹轮", "核心", true),
    Triple("平板支撑", "核心", true),
    // 其他
    Triple("壶铃摇摆", "其他", false),
    Triple("农夫行走", "其他", false),
    Triple("战绳", "其他", false),

    // ===== v1.2.0 新增（PRESET_VERSION 2）=====
    // 胸部
    Triple("史密斯卧推", "胸部", false),
    Triple("器械推胸", "胸部", false),
    Triple("蝴蝶机夹胸", "胸部", false),
    Triple("上斜哑铃飞鸟", "胸部", false),
    Triple("上斜绳索夹胸", "胸部", false),
    // 背部
    Triple("单臂哑铃划船", "背部", false),
    Triple("反手杠铃划船", "背部", false),
    Triple("T杠划船", "背部", false),
    Triple("宽距高位下拉", "背部", false),
    Triple("对握高位下拉", "背部", false),
    Triple("器械划船", "背部", false),
    // 腿部
    Triple("相扑硬拉", "腿部", false),
    Triple("直腿硬拉", "腿部", false),
    Triple("哈克深蹲", "腿部", false),
    Triple("保加利亚分腿蹲", "腿部", false),
    Triple("高脚杯深蹲", "腿部", false),
    Triple("坐姿提踵", "腿部", false),
    // 肩部
    Triple("器械侧平举", "肩部", false),
    Triple("反向蝴蝶机", "肩部", false),
    Triple("哑铃耸肩", "肩部", false),
    Triple("杠铃直立划船", "肩部", false),
    // 手臂
    Triple("绳索弯举", "手臂", false),
    Triple("集中弯举", "手臂", false),
    Triple("仰卧臂屈伸", "手臂", false),
    Triple("窄距卧推", "手臂", false),
    // 核心
    Triple("悬垂提膝", "核心", true),
    Triple("绳索卷腹", "核心", false),
    Triple("侧平板支撑", "核心", true),
    Triple("龙旗", "核心", true),
    // 其他
    Triple("壶铃抓举", "其他", false),
    Triple("壶铃高翻", "其他", false),
    Triple("雪橇推行", "其他", false),
    Triple("药球砸地", "其他", false)
)
