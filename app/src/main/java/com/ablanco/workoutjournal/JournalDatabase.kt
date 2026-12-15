package com.ablanco.workoutjournal

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.json.Json

// Keep the prescription with the workout so edits to the catalog cannot change old sessions.
class SessionConverters {
    @TypeConverter fun routineJson(value: Routine) = Json.encodeToString(value)
    @TypeConverter fun readRoutine(value: String) = Json.decodeFromString<Routine>(value)
    @TypeConverter fun setsJson(value: List<LoggedSet>) = Json.encodeToString(value)
    @TypeConverter fun readSets(value: String) = Json.decodeFromString<List<LoggedSet>>(value)
    @TypeConverter fun timerJson(value: SetTimer) = Json.encodeToString(value)
    @TypeConverter fun readTimer(value: String) = Json.decodeFromString<SetTimer>(value)
    @TypeConverter fun intensityRatingText(value: IntensityRating): String = value.name
    @TypeConverter fun readIntensityRating(value: String): IntensityRating? = IntensityRating.fromStorageName(value)
}

@Dao
abstract class SessionDao {
    @Query("SELECT * FROM sessions ORDER BY id DESC")
    abstract suspend fun sessions(): List<WorkoutSession>

    @Query("SELECT * FROM sessions WHERE duration IS NULL LIMIT 1")
    protected abstract suspend fun active(): WorkoutSession?

    @Insert
    protected abstract suspend fun insert(session: WorkoutSession): Long

    @Update
    protected abstract suspend fun update(session: WorkoutSession)

    @Query("DELETE FROM sessions WHERE id = :id AND duration IS NOT NULL")
    abstract suspend fun deleteHistorySession(id: Long): Int

    @Query("UPDATE sessions SET intensityRating = :rating WHERE id = :id AND duration IS NOT NULL AND intensityRating IS NULL")
    abstract suspend fun recordIntensityRating(id: Long, rating: IntensityRating): Int

    // Serialize starts and reject stale taps. Weekly credit is derived from the finished row.
    @Transaction
    open suspend fun save(previous: WorkoutSession?, next: WorkoutSession): WorkoutSession? {
        if (active() != previous) return null
        if (previous == null) return next.copy(id = insert(next))
        update(next)
        return next
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sessions ADD COLUMN plannedDay TEXT")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sessions ADD COLUMN intensityRating TEXT")
    }
}

@Database(entities = [WorkoutSession::class], version = 3)
@TypeConverters(SessionConverters::class)
abstract class JournalDatabase : RoomDatabase() {
    abstract fun sessions(): SessionDao
}
