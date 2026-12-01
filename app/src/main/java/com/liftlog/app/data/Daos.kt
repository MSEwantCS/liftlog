package com.liftlog.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises ORDER BY sortOrder, id")
    suspend fun getAllOnce(): List<Exercise>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(list: List<Exercise>)

    @Insert
    suspend fun insert(e: Exercise): Long

    @Update
    suspend fun update(e: Exercise)

    @Query("UPDATE exercises SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("UPDATE exercises SET archived = 0")
    suspend fun unarchiveAll()

    @Query("SELECT COUNT(*) FROM sets WHERE exerciseId = :id")
    suspend fun setCountFor(id: Long): Int

    @Query("DELETE FROM exercises WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: Long)

    @Query("DELETE FROM exercises WHERE isCustom = 1")
    suspend fun deleteAllCustom()

    @Query("DELETE FROM exercises")
    suspend fun deleteAll()
}

@Dao
interface SessionDao {
    @Query(
        """
        SELECT * FROM sessions WHERE dateEpochDay = :day
        AND ((:studentId IS NULL AND studentId IS NULL) OR studentId = :studentId)
        AND ((:lessonId IS NULL AND lessonId IS NULL) OR lessonId = :lessonId)
        """
    )
    suspend fun getByDate(day: Long, studentId: Long?, lessonId: Long?): Session?

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getById(id: Long): Session?

    @Query(
        """
        SELECT * FROM sessions WHERE dateEpochDay = :day
        AND ((:studentId IS NULL AND studentId IS NULL) OR studentId = :studentId)
        AND ((:lessonId IS NULL AND lessonId IS NULL) OR lessonId = :lessonId)
        """
    )
    fun observeByDate(day: Long, studentId: Long?, lessonId: Long?): Flow<Session?>

    @Query("SELECT * FROM sessions ORDER BY dateEpochDay")
    fun observeAll(): Flow<List<Session>>

    @Query("SELECT * FROM sessions ORDER BY dateEpochDay")
    suspend fun getAllOnce(): List<Session>

    @Insert
    suspend fun insert(s: Session): Long

    @Update
    suspend fun update(s: Session)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM sessions WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: Long)

    @Query("UPDATE sessions SET dateEpochDay = :day WHERE lessonId = :lessonId")
    suspend fun updateDateForLesson(lessonId: Long, day: Long)

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    @Query(
        """
        SELECT se.*,
            COUNT(s.id) AS setCount,
            COUNT(DISTINCT s.exerciseId) AS exerciseCount,
            COALESCE(SUM(CASE WHEN s.isWarmup = 0 THEN s.weightKg * s.reps ELSE 0 END), 0) AS totalVolume,
            COALESCE(MAX(CASE WHEN s.isWarmup = 0 THEN s.weightKg ELSE 0 END), 0) AS maxWeight
        FROM sessions se LEFT JOIN sets s ON s.sessionId = se.id
        WHERE se.studentId IS NULL
        GROUP BY se.id
        ORDER BY se.dateEpochDay DESC
        """
    )
    fun observeSummaries(): Flow<List<SessionSummary>>

    @Query(
        """
        SELECT se.*,
            COUNT(s.id) AS setCount,
            COUNT(DISTINCT s.exerciseId) AS exerciseCount,
            COALESCE(SUM(CASE WHEN s.isWarmup = 0 THEN s.weightKg * s.reps ELSE 0 END), 0) AS totalVolume,
            COALESCE(MAX(CASE WHEN s.isWarmup = 0 THEN s.weightKg ELSE 0 END), 0) AS maxWeight
        FROM sessions se LEFT JOIN sets s ON s.sessionId = se.id
        WHERE se.studentId = :studentId
        GROUP BY se.id
        ORDER BY se.dateEpochDay DESC
        """
    )
    fun observeStudentSummaries(studentId: Long): Flow<List<SessionSummary>>
}

@Dao
interface SetDao {
    @Query(
        """
        SELECT s.*, se.dateEpochDay AS dateEpochDay,
               e.name AS exerciseName, e.category AS exerciseCategory, e.isBodyweight AS isBodyweight,
               se.studentId AS studentId
        FROM sets s
        INNER JOIN sessions se ON s.sessionId = se.id
        INNER JOIN exercises e ON s.exerciseId = e.id
        WHERE se.dateEpochDay = :day
        AND ((:studentId IS NULL AND se.studentId IS NULL) OR se.studentId = :studentId)
        AND ((:lessonId IS NULL AND se.lessonId IS NULL) OR se.lessonId = :lessonId)
        ORDER BY s.id
        """
    )
    fun observeForDate(day: Long, studentId: Long?, lessonId: Long?): Flow<List<SetWithInfo>>

    @Query(
        """
        SELECT s.*, se.dateEpochDay AS dateEpochDay,
               e.name AS exerciseName, e.category AS exerciseCategory, e.isBodyweight AS isBodyweight,
               se.studentId AS studentId
        FROM sets s
        INNER JOIN sessions se ON s.sessionId = se.id
        INNER JOIN exercises e ON s.exerciseId = e.id
        ORDER BY se.dateEpochDay, s.id
        """
    )
    fun observeAllWithInfo(): Flow<List<SetWithInfo>>

    @Query("SELECT * FROM sets ORDER BY id")
    suspend fun getAllOnce(): List<SetEntry>

    @Insert
    suspend fun insert(s: SetEntry): Long

    @Update
    suspend fun update(s: SetEntry)

    @Query("DELETE FROM sets WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM sets")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM sets WHERE sessionId = :sessionId")
    suspend fun countForSession(sessionId: Long): Int

    @Query("SELECT COALESCE(MAX(position), 0) FROM sets WHERE sessionId = :sessionId AND exerciseId = :exerciseId")
    suspend fun maxPosition(sessionId: Long, exerciseId: Long): Int

    @Query(
        """
        SELECT s.* FROM sets s INNER JOIN sessions se ON s.sessionId = se.id
        WHERE s.exerciseId = :exerciseId
        AND ((:studentId IS NULL AND se.studentId IS NULL) OR se.studentId = :studentId)
        ORDER BY s.id DESC LIMIT 1
        """
    )
    suspend fun lastSetForExercise(exerciseId: Long, studentId: Long?): SetEntry?

    @Query(
        """
        DELETE FROM sets WHERE exerciseId = :exerciseId
        AND sessionId IN (
            SELECT id FROM sessions WHERE dateEpochDay = :day
            AND ((:studentId IS NULL AND studentId IS NULL) OR studentId = :studentId)
            AND ((:lessonId IS NULL AND lessonId IS NULL) OR lessonId = :lessonId)
        )
        """
    )
    suspend fun deleteForExerciseOnDay(exerciseId: Long, day: Long, studentId: Long?, lessonId: Long?)
}

// ===================== 教练模式（v2 新增） =====================

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY archived, id DESC")
    fun observeAll(): Flow<List<Student>>

    @Query("SELECT * FROM students ORDER BY id")
    suspend fun getAllOnce(): List<Student>

    @Query("SELECT * FROM students WHERE id = :id")
    fun observeById(id: Long): Flow<Student?>

    @Insert
    suspend fun insert(s: Student): Long

    @Update
    suspend fun update(s: Student)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM students")
    suspend fun deleteAll()
}

@Dao
interface BodyWeightDao {
    @Query("SELECT * FROM body_weights WHERE studentId = :studentId ORDER BY dateEpochDay DESC, id DESC")
    fun observeForStudent(studentId: Long): Flow<List<BodyWeight>>

    @Query("SELECT * FROM body_weights ORDER BY dateEpochDay, id")
    fun observeAll(): Flow<List<BodyWeight>>

    @Query("SELECT * FROM body_weights ORDER BY id")
    suspend fun getAllOnce(): List<BodyWeight>

    @Insert
    suspend fun insert(w: BodyWeight): Long

    @Update
    suspend fun update(w: BodyWeight)

    @Query("DELETE FROM body_weights WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM body_weights")
    suspend fun deleteAll()
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons WHERE dateEpochDay = :day ORDER BY startMinutes, id")
    fun observeForDay(day: Long): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons WHERE studentId = :studentId ORDER BY dateEpochDay DESC, startMinutes DESC")
    fun observeForStudent(studentId: Long): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons ORDER BY dateEpochDay, startMinutes, id")
    fun observeAll(): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons ORDER BY id")
    suspend fun getAllOnce(): List<Lesson>

    @Insert
    suspend fun insert(l: Lesson): Long

    @Update
    suspend fun update(l: Lesson)

    @Query("DELETE FROM lessons WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM lessons")
    suspend fun deleteAll()
}
