package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    SubjectEntity::class,
    WeakTopicEntity::class,
    SubjectPhotoEntity::class,
    DeadlineEntity::class,
    NewsEntity::class,
    UniMailEntity::class,
    StudyAiEntity::class,
    UniMailDebugLogEntity::class,
  ],
  version = 6,
  exportSchema = false,
)
abstract class UniPlannerDatabase : RoomDatabase() {
  abstract fun subjectDao(): SubjectDao
  abstract fun deadlineDao(): DeadlineDao
  abstract fun newsDao(): NewsDao
  abstract fun uniMailDao(): UniMailDao
  abstract fun studyAiDao(): StudyAiDao
  abstract fun uniMailDebugLogDao(): UniMailDebugLogDao

  companion object {
    val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE study_ai_results ADD COLUMN likelyExamPointsJson TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE study_ai_results ADD COLUMN pageReferencesJson TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE study_ai_results ADD COLUMN flashcardsJson TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE study_ai_results ADD COLUMN quizScoreHistoryJson TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE study_ai_results ADD COLUMN flashcardStatusJson TEXT NOT NULL DEFAULT '{}'")
      }
    }

    @Volatile
    private var INSTANCE: UniPlannerDatabase? = null

    fun getInstance(context: Context): UniPlannerDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          UniPlannerDatabase::class.java,
          "uni_planner.db",
        )
          .addMigrations(MIGRATION_5_6)
          .fallbackToDestructiveMigration()
          .build().also { INSTANCE = it }
      }
    }

    fun createInMemory(context: Context): UniPlannerDatabase {
      return Room.inMemoryDatabaseBuilder(
        context.applicationContext,
        UniPlannerDatabase::class.java,
      )
        .addMigrations(MIGRATION_5_6)
        .allowMainThreadQueries()
        .fallbackToDestructiveMigration()
        .build()
    }
  }
}
