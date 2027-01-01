package com.aevon.vflow.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

class Converters {
    @TypeConverter
    fun toMillis(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun toEpochDay(value: LocalDate?): Long? = value?.toEpochDay()

    @TypeConverter
    fun fromEpochDay(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)
}

@Dao
interface VFlowDao {
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL")
    fun observe(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun findTask(id: String): TaskEntity?

    @Upsert
    suspend fun upsertTask(task: TaskEntity)

    @Query("SELECT * FROM categories WHERE deletedAt IS NULL ORDER BY createdAt, id")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun findCategory(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Upsert
    suspend fun upsertCategory(category: CategoryEntity)

    @Query("SELECT COUNT(*) FROM tasks WHERE deletedAt IS NULL AND categoryId = :categoryId")
    suspend fun countTasksInCategory(categoryId: String): Int

    @Query("SELECT COUNT(*) FROM schedules WHERE deletedAt IS NULL AND categoryId = :categoryId")
    suspend fun countSchedulesInCategory(categoryId: String): Int

    @Query("SELECT COUNT(*) FROM notes WHERE deletedAt IS NULL AND categoryId = :categoryId")
    suspend fun countNotesInCategory(categoryId: String): Int

    @Query("SELECT * FROM schedules WHERE deletedAt IS NULL ORDER BY startAt")
    fun observeSchedules(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun findSchedule(id: String): ScheduleEntity?

    @Upsert
    suspend fun upsertSchedule(schedule: ScheduleEntity)

    @Upsert
    suspend fun upsertSchedules(schedules: List<ScheduleEntity>)

    @Query("SELECT * FROM schedules WHERE deletedAt IS NULL AND seriesId = :seriesId ORDER BY startAt")
    suspend fun findSeries(seriesId: String): List<ScheduleEntity>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun allNotes(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun findNote(id: String): NoteEntity?

    @Upsert
    suspend fun upsertNote(note: NoteEntity)
}

@Database(
    entities = [TaskEntity::class, CategoryEntity::class, ScheduleEntity::class, NoteEntity::class],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): VFlowDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `schedules` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `seriesId` TEXT, " +
                        "`categoryId` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, `location` TEXT NOT NULL, " +
                        "`startAt` INTEGER NOT NULL, `endAt` INTEGER NOT NULL, `color` INTEGER, " +
                        "`recurrenceRule` TEXT NOT NULL, `recurrenceUntil` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`deletedAt` INTEGER, `version` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_schedules_userId_startAt` " +
                        "ON `schedules` (`userId`, `startAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_schedules_userId_updatedAt` " +
                        "ON `schedules` (`userId`, `updatedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_schedules_seriesId` ON `schedules` (`seriesId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notes` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `categoryId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `content` TEXT NOT NULL, " +
                        "`isPinned` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                        "`version` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notes_userId_updatedAt` " +
                        "ON `notes` (`userId`, `updatedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_notes_userId_categoryId` " +
                        "ON `notes` (`userId`, `categoryId`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE categories SET priorityWeight = CASE " +
                        "WHEN isDefault = 1 AND name = 'Academic' THEN 4 " +
                        "WHEN isDefault = 1 AND name = 'Professional' THEN 4 " +
                        "WHEN isDefault = 1 AND name = 'Organization' THEN 3 " +
                        "WHEN isDefault = 1 AND name = 'Personal' THEN 1 " +
                        "ELSE MIN(5, MAX(1, CAST(ROUND(priorityWeight / 7.5) + 1 AS INTEGER))) " +
                        "END"
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "vflow.db")
                .addMigrations(MIGRATION_1_2)
                .addMigrations(MIGRATION_2_3)
                .build()
    }
}
