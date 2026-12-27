package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GlucoseReadingEntity::class,
        ReadingAuditEntity::class,
        MealEntity::class,
        MedicationEntity::class,
        MedicationLogEntity::class,
        ActivityLogEntity::class,
        SymptomLogEntity::class,
        SensorDeviceEntity::class,
        AlertRecordEntity::class,
        LabResultEntity::class,
        AppointmentEntity::class,
        EmergencyIncidentEntity::class,
        EmergencyProfileEntity::class,
        AssistantMessageEntity::class,
        NoteEntity::class,
        SleepLogEntity::class,
        ReminderEntity::class,
        SyncLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class SukkariDatabase : RoomDatabase() {
    abstract fun dao(): SukkariDao

    companion object {
        @Volatile
        private var INSTANCE: SukkariDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `user_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `text` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `linkedType` TEXT NOT NULL,
                        `linkedLabel` TEXT NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `sleep_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `bedTimeLabel` TEXT NOT NULL,
                        `wakeTimeLabel` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `qualityRating` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `hour` INTEGER NOT NULL,
                        `minute` INTEGER NOT NULL,
                        `repeatDaysLabel` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `vibrate` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `sync_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `importedCount` INTEGER NOT NULL,
                        `duplicateCount` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `details` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )"""
                )
            }
        }

        fun getInstance(context: Context): SukkariDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SukkariDatabase::class.java,
                    "sukkari_local.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

