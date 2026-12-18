package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SyllabusTopicEntity::class,
        ScheduleTaskEntity::class,
        DailyStudyLogEntity::class,
        TestAttemptEntity::class,
        DoubtMessageEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class NeetDatabase : RoomDatabase() {
    abstract fun neetDao(): NeetDao

    companion object {
        @Volatile
        private var INSTANCE: NeetDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE syllabus_topics ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE test_attempts ADD COLUMN source TEXT NOT NULL DEFAULT 'AI_GENERATED'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE doubt_messages ADD COLUMN conversationId TEXT NOT NULL DEFAULT 'default'")
            }
        }

        fun getInstance(context: Context): NeetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NeetDatabase::class.java,
                    "neetpulse_local_cache.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
