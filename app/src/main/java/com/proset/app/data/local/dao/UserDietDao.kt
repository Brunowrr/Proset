package com.proset.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.proset.app.data.local.entity.DietMealEntity
import com.proset.app.data.local.entity.DietPlanEntity
import com.proset.app.data.local.entity.FoodLogEntity
import com.proset.app.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDietDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE id = 1 LIMIT 1")
    fun observeUser(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = 1 LIMIT 1")
    suspend fun getUser(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: DietPlanEntity)

    @Query("DELETE FROM diet_meals WHERE planId = :planId")
    suspend fun clearMeals(planId: Long)

    @Insert
    suspend fun insertMeals(meals: List<DietMealEntity>)

    @Query("SELECT * FROM diet_plans WHERE id = 1 LIMIT 1")
    fun observePlan(): Flow<DietPlanEntity?>

    @Query("SELECT * FROM diet_plans WHERE id = 1 LIMIT 1")
    suspend fun getPlan(): DietPlanEntity?

    @Query("SELECT COALESCE(SUM(calories), 0) FROM food_logs WHERE epochDay = :epochDay")
    suspend fun caloriesOn(epochDay: Long): Int

    @Query("SELECT * FROM diet_meals WHERE planId = 1 ORDER BY mealIndex ASC")
    fun observeMeals(): Flow<List<DietMealEntity>>

    @Transaction
    suspend fun replaceDiet(plan: DietPlanEntity, meals: List<DietMealEntity>) {
        upsertPlan(plan)
        clearMeals(plan.id)
        insertMeals(meals)
    }

    @Insert
    suspend fun insertFoodLog(log: FoodLogEntity)

    @Query("SELECT * FROM food_logs ORDER BY epochDay DESC, id DESC")
    fun observeFoodLogs(): Flow<List<FoodLogEntity>>

    @Query("SELECT * FROM diet_meals ORDER BY id ASC")
    suspend fun dumpMeals(): List<DietMealEntity>

    @Query("SELECT * FROM food_logs ORDER BY id ASC")
    suspend fun dumpFood(): List<FoodLogEntity>

    @Query("DELETE FROM diet_plans")
    suspend fun clearPlans()

    @Query("DELETE FROM users")
    suspend fun clearUsers()

    @Insert
    suspend fun insertFoodLogs(items: List<FoodLogEntity>)

    @Query("SELECT * FROM food_logs WHERE epochDay = :epochDay ORDER BY id DESC")
    fun observeFoodLogsOn(epochDay: Long): Flow<List<FoodLogEntity>>

    @Query("SELECT COUNT(*) FROM food_logs WHERE epochDay = :epochDay AND title = :title")
    suspend fun eatenCount(epochDay: Long, title: String): Int

    @Query("DELETE FROM food_logs")
    suspend fun clearFoodLogs()
}
