package com.liftlog.app.data

import kotlinx.coroutines.flow.Flow

/**
 * 数据仓库：所有数据读写都走这里，全部发生在本机 SQLite 中。
 */
class Repository(private val db: AppDatabase) {

    val allExercises: Flow<List<Exercise>> = db.exerciseDao().observeAll()
    val allSets: Flow<List<SetWithInfo>> = db.setDao().observeAllWithInfo()
    val allSessions: Flow<List<Session>> = db.sessionDao().observeAll()
    val sessionSummaries: Flow<List<SessionSummary>> = db.sessionDao().observeSummaries()

    fun observeDay(dayEpoch: Long, studentId: Long? = null, lessonId: Long? = null): Flow<Session?> =
        db.sessionDao().observeByDate(dayEpoch, studentId, lessonId)

    fun observeDaySets(dayEpoch: Long, studentId: Long? = null, lessonId: Long? = null): Flow<List<SetWithInfo>> =
        db.setDao().observeForDate(dayEpoch, studentId, lessonId)

    fun observeStudentSummaries(studentId: Long): Flow<List<SessionSummary>> =
        db.sessionDao().observeStudentSummaries(studentId)

    /**
     * 内置动作库同步（版本化）：
     * - 全新安装：写入全部内置动作
     * - 老版本升级：按名称补齐新增的内置动作，不影响已有动作与记录
     */
    suspend fun syncPresets(prefs: Prefs) {
        val existing = db.exerciseDao().getAllOnce()
        if (existing.isEmpty()) {
            db.exerciseDao().insertAll(
                PRESET_EXERCISES.mapIndexed { i, (name, cat, bw) ->
                    Exercise(name = name, category = cat, isBodyweight = bw, sortOrder = i)
                }
            )
        } else if (prefs.presetVersion < PRESET_VERSION) {
            val names = existing.map { it.name }.toSet()
            val toAdd = PRESET_EXERCISES
                .filter { it.first !in names }
                .mapIndexed { i, (name, cat, bw) ->
                    Exercise(name = name, category = cat, isBodyweight = bw, sortOrder = 100 + i)
                }
            if (toAdd.isNotEmpty()) db.exerciseDao().insertAll(toAdd)
        }
        prefs.setPresetVersion(PRESET_VERSION)
    }

    suspend fun ensureSession(dayEpoch: Long, studentId: Long? = null, lessonId: Long? = null): Long {
        db.sessionDao().getByDate(dayEpoch, studentId, lessonId)?.let { return it.id }
        return db.sessionDao().insert(Session(dateEpochDay = dayEpoch, studentId = studentId, lessonId = lessonId))
    }

    suspend fun addSet(
        dayEpoch: Long,
        exerciseId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        studentId: Long? = null,
        lessonId: Long? = null
    ): Long {
        val sid = ensureSession(dayEpoch, studentId, lessonId)
        val pos = db.setDao().maxPosition(sid, exerciseId) + 1
        return db.setDao().insert(
            SetEntry(
                sessionId = sid,
                exerciseId = exerciseId,
                weightKg = weightKg,
                reps = reps,
                position = pos,
                isWarmup = isWarmup
            )
        )
    }

    suspend fun updateSet(set: SetEntry) = db.setDao().update(set)

    suspend fun deleteSet(set: SetEntry) {
        db.setDao().delete(set.id)
        cleanupEmptySession(set.sessionId)
    }

    suspend fun deleteExerciseOnDay(exerciseId: Long, dayEpoch: Long, studentId: Long? = null, lessonId: Long? = null) {
        val session = db.sessionDao().getByDate(dayEpoch, studentId, lessonId) ?: return
        db.setDao().deleteForExerciseOnDay(exerciseId, dayEpoch, studentId, lessonId)
        cleanupEmptySession(session.id)
    }

    private suspend fun cleanupEmptySession(sessionId: Long) {
        if (db.setDao().countForSession(sessionId) == 0) {
            val s = db.sessionDao().getById(sessionId)
            if (s != null && s.note.isBlank()) db.sessionDao().delete(sessionId)
        }
    }

    suspend fun deleteSession(sessionId: Long) = db.sessionDao().delete(sessionId)

    suspend fun updateNote(dayEpoch: Long, note: String, studentId: Long? = null, lessonId: Long? = null) {
        val s = db.sessionDao().getByDate(dayEpoch, studentId, lessonId)
        if (s != null) {
            db.sessionDao().update(s.copy(note = note))
        } else if (note.isNotBlank()) {
            db.sessionDao().insert(Session(dateEpochDay = dayEpoch, note = note, studentId = studentId, lessonId = lessonId))
        }
    }

    suspend fun noteFor(dayEpoch: Long, studentId: Long? = null, lessonId: Long? = null): String =
        db.sessionDao().getByDate(dayEpoch, studentId, lessonId)?.note ?: ""

    /** 某动作最近一次使用的重量（按个人/学员范围隔离，用于快速填充） */
    suspend fun lastWeightFor(exerciseId: Long, studentId: Long? = null): Double? =
        db.setDao().lastSetForExercise(exerciseId, studentId)?.weightKg

    suspend fun addCustomExercise(name: String, category: String): Long =
        db.exerciseDao().insert(
            Exercise(name = name.trim(), category = category, isCustom = true, sortOrder = 1000)
        )

    suspend fun setArchived(exerciseId: Long, archived: Boolean) =
        db.exerciseDao().setArchived(exerciseId, archived)

    /** 删除自定义动作；若已有历史记录则不允许删除（返回 false），只能隐藏 */
    suspend fun deleteCustomExercise(exerciseId: Long): Boolean {
        if (db.exerciseDao().setCountFor(exerciseId) > 0) return false
        db.exerciseDao().deleteCustom(exerciseId)
        return true
    }

    /** 清空训练数据与自定义动作，恢复内置动作库（教练数据一并清空） */
    suspend fun clearAll() {
        db.setDao().deleteAll()
        db.sessionDao().deleteAll()
        db.exerciseDao().deleteAllCustom()
        db.exerciseDao().unarchiveAll()
        db.bodyWeightDao().deleteAll()
        db.lessonDao().deleteAll()
        db.studentDao().deleteAll()
    }

    // ===================== 教练模式（v2 新增） =====================

    val students: Flow<List<Student>> = db.studentDao().observeAll()
    val bodyWeights: Flow<List<BodyWeight>> = db.bodyWeightDao().observeAll()
    val lessons: Flow<List<Lesson>> = db.lessonDao().observeAll()

    fun observeStudent(id: Long): Flow<Student?> = db.studentDao().observeById(id)
    fun observeStudentWeights(id: Long): Flow<List<BodyWeight>> = db.bodyWeightDao().observeForStudent(id)
    fun observeStudentLessons(id: Long): Flow<List<Lesson>> = db.lessonDao().observeForStudent(id)

    suspend fun addStudent(name: String, phone: String, note: String): Long =
        db.studentDao().insert(Student(name = name.trim(), phone = phone.trim(), note = note.trim()))

    suspend fun updateStudent(s: Student) = db.studentDao().update(s)

    /** 删除学员（训练记录、体重与课程一并删除） */
    suspend fun deleteStudent(id: Long) {
        db.sessionDao().deleteByStudent(id)   // sets 经外键级联删除
        db.studentDao().delete(id)            // body_weights / lessons 经外键级联删除
    }

    suspend fun addBodyWeight(studentId: Long, dayEpoch: Long, weightKg: Double, note: String): Long =
        db.bodyWeightDao().insert(
            BodyWeight(studentId = studentId, dateEpochDay = dayEpoch, weightKg = weightKg, note = note.trim())
        )

    suspend fun deleteBodyWeight(id: Long) = db.bodyWeightDao().delete(id)

    suspend fun updateBodyWeight(w: BodyWeight) = db.bodyWeightDao().update(w)

    suspend fun addLesson(
        studentId: Long,
        dayEpoch: Long,
        startMinutes: Int,
        durationMinutes: Int,
        title: String,
        note: String
    ): Long = db.lessonDao().insert(
        Lesson(
            studentId = studentId, dateEpochDay = dayEpoch,
            startMinutes = startMinutes, durationMinutes = durationMinutes,
            title = title.trim(), note = note.trim()
        )
    )

    suspend fun updateLesson(l: Lesson) {
        db.lessonDao().update(l)
        // 课程改期时，同步其训练记录的日期，保持关联一致
        db.sessionDao().updateDateForLesson(l.id, l.dateEpochDay)
    }

    suspend fun deleteLesson(id: Long) = db.lessonDao().delete(id)

    suspend fun exportTo(out: java.io.OutputStream) = Backup.export(db, out)

    /** 导入备份（整体覆盖），失败时抛出 IllegalArgumentException */
    suspend fun importFrom(input: java.io.InputStream): Backup.ImportResult =
        Backup.import(db, input)
}
