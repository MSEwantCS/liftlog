package com.liftlog.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 动作（内置或自定义） */
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val isCustom: Boolean = false,
    val isBodyweight: Boolean = false,
    val archived: Boolean = false,
    val sortOrder: Int = 0
)

/**
 * 一次训练记录（自动创建）。
 * studentId=null 且 lessonId=null：个人训练（每天最多一条）
 * studentId≠null 且 lessonId≠null：学员某节课的训练（v4，每节课最多一条）
 * studentId≠null 且 lessonId=null：v1.2 遗留的学员按天记录（仍可查看/编辑）
 */
@Entity(
    tableName = "sessions",
    indices = [Index("dateEpochDay"), Index("studentId"), Index("lessonId")]
)
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val studentId: Long? = null,
    val lessonId: Long? = null
)

/** 一组记录：重量 × 次数 */
@Entity(
    tableName = "sets",
    foreignKeys = [
        ForeignKey(
            entity = Session::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("exerciseId")]
)
data class SetEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val exerciseId: Long,
    val weightKg: Double,
    val reps: Int,
    val position: Int,
    val isWarmup: Boolean = false
)

/** 联表查询结果：组 + 日期 + 动作信息 + 所属学员（null=个人） */
data class SetWithInfo(
    @Embedded val set: SetEntry,
    val dateEpochDay: Long,
    val exerciseName: String,
    val exerciseCategory: String,
    val isBodyweight: Boolean,
    val studentId: Long?
)

/** 历史列表用的训练日摘要 */
data class SessionSummary(
    @Embedded val session: Session,
    val setCount: Int,
    val exerciseCount: Int,
    val totalVolume: Double,
    val maxWeight: Double
)

// ===================== 教练模式（v2 新增） =====================

/** 学员 */
@Entity(tableName = "students")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val note: String = "",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/** 学员体重记录（kg） */
@Entity(
    tableName = "body_weights",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("studentId")]
)
data class BodyWeight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val studentId: Long,
    val dateEpochDay: Long,
    val weightKg: Double,
    val note: String = ""
)

/** 课程状态 */
object LessonStatus {
    const val SCHEDULED = 0   // 待上课
    const val DONE = 1        // 已完成
    const val CANCELLED = 2   // 已取消
}

/** 课程（一对一私教课） */
@Entity(
    tableName = "lessons",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("studentId"), Index("dateEpochDay")]
)
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val studentId: Long,
    val dateEpochDay: Long,
    val startMinutes: Int,        // 当日 0 点起的分钟数，如 600 = 10:00
    val durationMinutes: Int = 60,
    val title: String = "",       // 课程主题，如"胸部力量"
    val status: Int = LessonStatus.SCHEDULED,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
