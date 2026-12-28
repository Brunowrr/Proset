package com.proset.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.proset.app.data.local.dao.UserDietDao
import com.proset.app.data.local.dao.WorkoutDao
import com.proset.app.data.local.entity.DietMealEntity
import com.proset.app.data.local.entity.DietPlanEntity
import com.proset.app.data.local.entity.FoodLogEntity
import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.data.local.entity.UserEntity
import com.proset.app.data.local.entity.WorkoutDayEntity
import com.proset.app.data.local.entity.WorkoutExerciseEntity
import com.proset.app.data.local.entity.WorkoutSetEntity

@Database(
    entities = [
        UserEntity::class,
        DietPlanEntity::class,
        DietMealEntity::class,
        FoodLogEntity::class,
        WorkoutDayEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        LoadHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ProSetDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun userDietDao(): UserDietDao

    companion object {
        fun create(context: Context): ProSetDatabase =
            Room.databaseBuilder(context, ProSetDatabase::class.java, "proset.db")
                .addMigrations(SchemaPatch.MIGRATION_1_4, SchemaPatch.MIGRATION_2_4, SchemaPatch.MIGRATION_3_4)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
    }
}
