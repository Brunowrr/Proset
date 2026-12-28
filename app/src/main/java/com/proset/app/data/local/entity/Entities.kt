package com.proset.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Workout — sessão do dia (ABC, corpo todo, etc.). */
@Entity(tableName = "workout_days")
data class WorkoutDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val letter: String,
    val title: String,
    val subtitle: String,
    val splitType: String,
    val completed: Boolean = false,
    val finishedAtMillis: Long? = null
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutDayId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutDayId")]
)
/** Exercise — movimento prescrito dentro do Workout. */
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutDayId: Long,
    val exerciseId: String,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val setsCount: Int,
    val reps: String,
    val restSeconds: Int,
    val technique: String?,
    val pairedExerciseId: String?,
    val notes: String,
    val gifUri: String,
    val executionTips: String,
    val sortOrder: Int,
    val completed: Boolean = false
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseRowId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("exerciseRowId")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseRowId: Long,
    val setIndex: Int,
    val targetReps: String,
    val loadKg: Float?,
    val completed: Boolean = false
)

@Entity(
    tableName = "load_history",
    indices = [Index("exerciseId")]
)
data class LoadHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: String,
    val epochDay: Long,
    val loadKg: Float,
    val reps: String
)
