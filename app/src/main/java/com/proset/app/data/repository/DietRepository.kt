package com.proset.app.data.repository

import com.proset.app.data.local.dao.UserDietDao
import com.proset.app.data.local.entity.DietMealEntity
import com.proset.app.data.local.entity.DietPlanEntity
import com.proset.app.data.local.entity.FoodLogEntity
import com.proset.app.data.local.entity.UserEntity
import com.proset.app.domain.model.MealPlan
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.nutrition.DietPlanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class DietUi(
    val bmi: Float,
    val bmiClass: String,
    val bmr: Int,
    val tdee: Int,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val weeklySets: Int,
    val intensityNote: String,
    val meals: List<MealPlan>
)

data class FoodLogUi(
    val id: Long,
    val title: String,
    val food: String,
    val dateLabel: String,
    val timeLabel: String,
    val calories: Int,
    val proteinG: Int,
    val epochDay: Long
)

class DietRepository(private val dao: UserDietDao) {

    val diet: Flow<DietUi?> = combine(dao.observePlan(), dao.observeMeals()) { plan, meals ->
        if (plan == null) null else DietUi(
            bmi = plan.bmi,
            bmiClass = plan.bmiClass,
            bmr = plan.bmr,
            tdee = plan.tdee,
            calories = plan.calories,
            proteinG = plan.proteinG,
            carbsG = plan.carbsG,
            fatG = plan.fatG,
            weeklySets = plan.weeklySets,
            intensityNote = plan.intensityNote,
            meals = meals.map {
                MealPlan(
                    index = it.mealIndex,
                    title = it.title,
                    calories = it.calories,
                    proteinG = it.proteinG,
                    carbsG = it.carbsG,
                    fatG = it.fatG,
                    suggestions = it.suggestions.split("||").filter { s -> s.isNotBlank() }
                )
            }
        )
    }

    val foodLogs: Flow<List<FoodLogUi>> = dao.observeFoodLogs().map { logs -> logs.map { it.toUi() } }

    fun foodToday(): Flow<List<FoodLogEntity>> =
        dao.observeFoodLogsOn(LocalDate.now().toEpochDay())

    suspend fun logMeal(meal: MealPlan, food: String) {
        val day = LocalDate.now().toEpochDay()
        if (dao.eatenCount(day, meal.title) > 0) return
        val logged = if (food in meal.suggestions) meal else plateMacros(food, meal)
        dao.insertFoodLog(
            FoodLogEntity(
                title = meal.title,
                food = food,
                epochDay = day,
                timeLabel = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                proteinG = logged.proteinG,
                carbsG = logged.carbsG,
                fatG = logged.fatG,
                calories = logged.calories,
                mealIndex = meal.index
            )
        )
    }

    private fun plateMacros(food: String, meal: MealPlan): MealPlan {
        val hits = com.proset.app.domain.nutrition.FoodSwap.detect(food)
        if (hits.size < 2) return meal
        val protein = hits.sumOf { it.food.macros(it.grams).proteinG }
        val carbs = hits.sumOf { it.food.macros(it.grams).carbsG }
        val fat = hits.sumOf { it.food.macros(it.grams).fatG }
        return meal.copy(
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            calories = protein * 4 + carbs * 4 + fat * 9
        )
    }

    suspend fun clearFoodLogs() {
        dao.clearFoodLogs()
    }

    suspend fun clearAll() {
        dao.clearFoodLogs()
        dao.clearPlans()
        dao.clearUsers()
    }

    suspend fun planOnce() = dao.getPlan()

    suspend fun caloriesOn(epochDay: Long): Int = dao.caloriesOn(epochDay)

    suspend fun persistFrom(config: RoutineConfig) {
        val plan = DietPlanner.plan(config)
        dao.upsertUser(
            UserEntity(
                age = config.age,
                sex = config.bodyProfile.name,
                weightKg = config.weightKg,
                heightCm = config.heightCm,
                experience = config.experience.name,
                trainingDays = config.trainingDays.joinToString(",") { it.name },
                goal = config.focus.name,
                splitType = config.splitType.name,
                avoided = config.avoidedGroups.joinToString(",") { it.name },
                adapted = config.adaptedGroups.joinToString(",") { it.name },
                goals = config.effectiveGoals.joinToString(",") { it.name },
                circumferences = config.circumferences.encoded(),
                autoRest = config.autoRestEnabled,
                mealCount = config.mealCount
            )
        )
        dao.replaceDiet(
            DietPlanEntity(
                bmi = plan.screening.bmi,
                bmiClass = plan.screening.bmiClass,
                bmr = plan.screening.bmr,
                tdee = plan.screening.tdee,
                calories = plan.screening.calories,
                proteinG = plan.screening.proteinG,
                carbsG = plan.screening.carbsG,
                fatG = plan.screening.fatG,
                weeklySets = plan.screening.weeklySetsPerMuscle,
                intensityNote = plan.screening.intensityNote
            ),
            plan.meals.map {
                DietMealEntity(
                    planId = 1,
                    mealIndex = it.index,
                    title = it.title,
                    calories = it.calories,
                    proteinG = it.proteinG,
                    carbsG = it.carbsG,
                    fatG = it.fatG,
                    suggestions = it.suggestions.joinToString("||")
                )
            }
        )
    }
}

private val foodDateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private fun FoodLogEntity.toUi() = FoodLogUi(
    id = id,
    title = title,
    food = food,
    dateLabel = LocalDate.ofEpochDay(epochDay).format(foodDateFmt),
    timeLabel = timeLabel,
    calories = calories,
    proteinG = proteinG,
    epochDay = epochDay
)
