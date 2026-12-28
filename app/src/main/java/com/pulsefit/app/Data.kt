package com.pulsefit.app

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "habits")
data class Habit(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "date"])
data class HabitLog(val habitId: Long, val date: String)

@Entity(tableName = "water_logs")
data class WaterLog(@PrimaryKey(autoGenerate = true) val id: Long = 0, val date: String, val ml: Int)

@Entity(tableName = "workout_logs")
data class WorkoutLog(@PrimaryKey(autoGenerate = true) val id: Long = 0, val date: String, val category: String, val seconds: Int)

@Dao
interface AppDao {
    @Query("SELECT * FROM habits ORDER BY id") fun habits(): Flow<List<Habit>>
    @Query("SELECT * FROM habit_logs") fun habitLogs(): Flow<List<HabitLog>>
    @Query("SELECT * FROM water_logs") fun water(): Flow<List<WaterLog>>
    @Query("SELECT * FROM workout_logs ORDER BY id DESC") fun workouts(): Flow<List<WorkoutLog>>

    @Insert suspend fun addHabit(habit: Habit)
    @Query("DELETE FROM habits WHERE id = :id") suspend fun deleteHabit(id: Long)
    @Query("DELETE FROM habit_logs WHERE habitId = :id") suspend fun deleteHabitLogs(id: Long)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun check(log: HabitLog)
    @Delete suspend fun uncheck(log: HabitLog)
    @Insert suspend fun addWater(log: WaterLog)
    @Query("DELETE FROM water_logs WHERE id = (SELECT MAX(id) FROM water_logs WHERE date = :date)")
    suspend fun undoWater(date: String)
    @Insert suspend fun addWorkout(log: WorkoutLog)
}

@Database(entities = [Habit::class, HabitLog::class, WaterLog::class, WorkoutLog::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile private var instance: AppDb? = null
        fun get(context: Context): AppDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDb::class.java, "pulsefit.db")
                .build().also { instance = it }
        }
    }
}
