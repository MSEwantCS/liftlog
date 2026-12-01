package com.liftlog.app.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Exercise::class, Session::class, SetEntry::class,
        Student::class, BodyWeight::class, Lesson::class
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4)
    ]
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun sessionDao(): SessionDao
    abstract fun setDao(): SetDao
    abstract fun studentDao(): StudentDao
    abstract fun bodyWeightDao(): BodyWeightDao
    abstract fun lessonDao(): LessonDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "liftlog.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
