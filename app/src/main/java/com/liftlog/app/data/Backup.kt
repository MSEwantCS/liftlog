package com.liftlog.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 本地 JSON 备份 / 恢复。
 * 文件由用户通过系统文件选择器自行保存，应用不访问网络。
 *
 * schemaVersion 2：新增 students / bodyWeights / lessons（教练模式）。
 * schemaVersion 3：sessions 携带 studentId（教练可为学员记录训练）。
 * schemaVersion 4：sessions 携带 lessonId（训练记录与课程关联）。
 * 兼容导入 v1/v2/v3 备份。重量一律以 kg 存储。
 */
object Backup {

    data class ImportResult(
        val exercises: Int,
        val days: Int,
        val sets: Int,
        val students: Int = 0
    )

    suspend fun export(db: AppDatabase, out: OutputStream) = withContext(Dispatchers.IO) {
        val exercises = db.exerciseDao().getAllOnce()
        val sessions = db.sessionDao().getAllOnce()
        val sets = db.setDao().getAllOnce()
        val students = db.studentDao().getAllOnce()
        val weights = db.bodyWeightDao().getAllOnce()
        val lessons = db.lessonDao().getAllOnce()

        val root = JSONObject()
        root.put("app", "liftlog")
        root.put("schemaVersion", 4)
        root.put("exportedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
        root.put("exercises", JSONArray().apply {
            exercises.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("name", e.name); put("category", e.category)
                    put("isCustom", e.isCustom); put("isBodyweight", e.isBodyweight)
                    put("archived", e.archived); put("sortOrder", e.sortOrder)
                })
            }
        })
        root.put("sessions", JSONArray().apply {
            sessions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("dateEpochDay", s.dateEpochDay)
                    put("note", s.note); put("createdAt", s.createdAt)
                    put("studentId", s.studentId ?: JSONObject.NULL)
                    put("lessonId", s.lessonId ?: JSONObject.NULL)
                })
            }
        })
        root.put("sets", JSONArray().apply {
            sets.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("sessionId", s.sessionId); put("exerciseId", s.exerciseId)
                    put("weightKg", s.weightKg); put("reps", s.reps)
                    put("position", s.position); put("isWarmup", s.isWarmup)
                })
            }
        })
        root.put("students", JSONArray().apply {
            students.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("phone", s.phone)
                    put("note", s.note); put("archived", s.archived); put("createdAt", s.createdAt)
                })
            }
        })
        root.put("bodyWeights", JSONArray().apply {
            weights.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id); put("studentId", w.studentId)
                    put("dateEpochDay", w.dateEpochDay); put("weightKg", w.weightKg); put("note", w.note)
                })
            }
        })
        root.put("lessons", JSONArray().apply {
            lessons.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("studentId", l.studentId); put("dateEpochDay", l.dateEpochDay)
                    put("startMinutes", l.startMinutes); put("durationMinutes", l.durationMinutes)
                    put("title", l.title); put("status", l.status); put("note", l.note)
                    put("createdAt", l.createdAt)
                })
            }
        })
        out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        out.flush()
    }

    suspend fun import(db: AppDatabase, input: InputStream): ImportResult = withContext(Dispatchers.IO) {
        val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("文件不是有效的 JSON 备份")
        }
        val version = root.optInt("schemaVersion")
        if (root.optString("app") != "liftlog" || version !in 1..4) {
            throw IllegalArgumentException("不是力记的备份文件（或版本不支持）")
        }

        val exercises = mutableListOf<Exercise>()
        val sessions = mutableListOf<Session>()
        val sets = mutableListOf<SetEntry>()
        val students = mutableListOf<Student>()
        val weights = mutableListOf<BodyWeight>()
        val lessons = mutableListOf<Lesson>()
        try {
            val ea = root.getJSONArray("exercises")
            for (i in 0 until ea.length()) {
                val o = ea.getJSONObject(i)
                exercises += Exercise(
                    id = o.getLong("id"), name = o.getString("name"), category = o.getString("category"),
                    isCustom = o.optBoolean("isCustom"), isBodyweight = o.optBoolean("isBodyweight"),
                    archived = o.optBoolean("archived"), sortOrder = o.optInt("sortOrder")
                )
            }
            val sa = root.getJSONArray("sessions")
            for (i in 0 until sa.length()) {
                val o = sa.getJSONObject(i)
                sessions += Session(
                    id = o.getLong("id"), dateEpochDay = o.getLong("dateEpochDay"),
                    note = o.optString("note"), createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    studentId = if (o.has("studentId") && !o.isNull("studentId")) o.getLong("studentId") else null,
                    lessonId = if (o.has("lessonId") && !o.isNull("lessonId")) o.getLong("lessonId") else null
                )
            }
            val ta = root.getJSONArray("sets")
            for (i in 0 until ta.length()) {
                val o = ta.getJSONObject(i)
                sets += SetEntry(
                    id = o.getLong("id"), sessionId = o.getLong("sessionId"), exerciseId = o.getLong("exerciseId"),
                    weightKg = o.getDouble("weightKg"), reps = o.getInt("reps"),
                    position = o.optInt("position", i + 1), isWarmup = o.optBoolean("isWarmup")
                )
            }
            // v2 教练数据（v1 备份中不存在，视为空）
            root.optJSONArray("students")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    students += Student(
                        id = o.getLong("id"), name = o.getString("name"),
                        phone = o.optString("phone"), note = o.optString("note"),
                        archived = o.optBoolean("archived"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
            }
            root.optJSONArray("bodyWeights")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    weights += BodyWeight(
                        id = o.getLong("id"), studentId = o.getLong("studentId"),
                        dateEpochDay = o.getLong("dateEpochDay"), weightKg = o.getDouble("weightKg"),
                        note = o.optString("note")
                    )
                }
            }
            root.optJSONArray("lessons")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    lessons += Lesson(
                        id = o.getLong("id"), studentId = o.getLong("studentId"),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        startMinutes = o.getInt("startMinutes"),
                        durationMinutes = o.optInt("durationMinutes", 60),
                        title = o.optString("title"), status = o.optInt("status", LessonStatus.SCHEDULED),
                        note = o.optString("note"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                }
            }
        } catch (e: Exception) {
            throw IllegalArgumentException("备份文件内容不完整或已损坏")
        }
        if (exercises.isEmpty()) throw IllegalArgumentException("备份文件中没有动作数据")

        db.withTransaction {
            // 先清空（子表 → 父表顺序满足外键约束），
            // 再按备份中的原始 id 写回，保持外键关系不变
            db.setDao().deleteAll()
            db.sessionDao().deleteAll()
            db.exerciseDao().deleteAll()
            db.bodyWeightDao().deleteAll()
            db.lessonDao().deleteAll()
            db.studentDao().deleteAll()
            db.exerciseDao().insertAll(exercises)
            sessions.forEach { db.sessionDao().insert(it) }
            sets.forEach { db.setDao().insert(it) }
            students.forEach { db.studentDao().insert(it) }
            weights.forEach { db.bodyWeightDao().insert(it) }
            lessons.forEach { db.lessonDao().insert(it) }
        }
        ImportResult(exercises.size, sessions.size, sets.size, students.size)
    }
}
