package com.proset.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.data.local.entity.WorkoutDayEntity
import com.proset.app.data.local.entity.WorkoutExerciseEntity
import com.proset.app.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM workout_days WHERE epochDay = :epochDay LIMIT 1")
    fun observeDay(epochDay: Long): Flow<WorkoutDayEntity?>

    @Query("SELECT * FROM workout_days WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getDay(epochDay: Long): WorkoutDayEntity?

    @Query("SELECT * FROM workout_days WHERE id = :id LIMIT 1")
    suspend fun getDayById(id: Long): WorkoutDayEntity?

    @Query("SELECT * FROM workout_days ORDER BY epochDay DESC LIMIT 80")
    fun observeHistory(): Flow<List<WorkoutDayEntity>>

    @Query("SELECT * FROM workout_days ORDER BY epochDay DESC LIMIT 80")
    suspend fun getHistory(): List<WorkoutDayEntity>

    @Insert
    suspend fun insertDay(day: WorkoutDayEntity): Long

    @Update
    suspend fun updateDay(day: WorkoutDayEntity)

    @Query("SELECT * FROM workout_exercises WHERE workoutDayId = :dayId ORDER BY sortOrder ASC")
    fun observeExercises(dayId: Long): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises WHERE workoutDayId = :dayId ORDER BY sortOrder ASC")
    suspend fun getExercises(dayId: Long): List<WorkoutExerciseEntity>

    @Query("DELETE FROM workout_days WHERE id = :id")
    suspend fun deleteDay(id: Long)

    @Insert
    suspend fun insertExercise(item: WorkoutExerciseEntity): Long

    @Update
    suspend fun updateExercise(item: WorkoutExerciseEntity)

    @Query("SELECT * FROM workout_sets WHERE exerciseRowId = :exerciseRowId ORDER BY setIndex ASC")
    fun observeSets(exerciseRowId: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE exerciseRowId IN (:exerciseRowIds) ORDER BY setIndex ASC")
    fun observeSetsForExercises(exerciseRowIds: List<Long>): Flow<List<WorkoutSetEntity>>

    @Insert
    suspend fun insertSets(items: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(item: WorkoutSetEntity)

    @Query("SELECT * FROM workout_sets WHERE id = :id LIMIT 1")
    suspend fun getSet(id: Long): WorkoutSetEntity?

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    suspend fun getExercise(id: Long): WorkoutExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoad(item: LoadHistoryEntity)

    @Query("SELECT loadKg FROM load_history WHERE exerciseId = :exerciseId ORDER BY epochDay DESC LIMIT 1")
    suspend fun lastLoad(exerciseId: String): Float?

    @Query("SELECT * FROM load_history ORDER BY epochDay ASC")
    fun observeLoads(): Flow<List<LoadHistoryEntity>>

    @Query("SELECT * FROM load_history ORDER BY epochDay ASC")
    suspend fun getLoads(): List<LoadHistoryEntity>

    @Query("SELECT * FROM workout_days ORDER BY epochDay ASC")
    suspend fun dumpDays(): List<WorkoutDayEntity>

    @Query("SELECT * FROM workout_exercises ORDER BY id ASC")
    suspend fun dumpExercises(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_sets ORDER BY id ASC")
    suspend fun dumpSets(): List<WorkoutSetEntity>

    @Query("DELETE FROM workout_days")
    suspend fun clearDays()

    @Query("DELETE FROM load_history")
    suspend fun clearLoads()

    @Transaction
    suspend fun completeExerciseSets(exerciseRowId: Long) {
        val sets = getSetsOnce(exerciseRowId)
        sets.forEach { updateSet(it.copy(completed = true)) }
    }

    @Query("SELECT * FROM workout_sets WHERE exerciseRowId = :exerciseRowId ORDER BY setIndex ASC")
    suspend fun getSetsOnce(exerciseRowId: Long): List<WorkoutSetEntity>
}
