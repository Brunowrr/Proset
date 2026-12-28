package com.proset.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Perfil único do atleta — fonte da triagem (IMC, TMB, volume). */
@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Long = 1,
    val age: Int,
    val sex: String,
    val weightKg: Float,
    val heightCm: Float,
    val experience: String,
    val trainingDays: String,
    val goal: String,
    val splitType: String,
    val avoided: String,
    val adapted: String = "",
    val goals: String = "",
    val circumferences: String = "",
    val autoRest: Boolean,
    val mealCount: Int
)

@Entity(tableName = "diet_plans")
/** DietPlan — calorias, macros e volume semanal da triagem. */
data class DietPlanEntity(
    @PrimaryKey val id: Long = 1,
    val userId: Long = 1,
    val bmi: Float,
    val bmiClass: String,
    val bmr: Int,
    val tdee: Int,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val weeklySets: Int,
    val intensityNote: String
)

@Entity(
    tableName = "diet_meals",
    foreignKeys = [
        ForeignKey(
            entity = DietPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId")]
)
data class DietMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val mealIndex: Int,
    val title: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val suggestions: String
)

@Entity(tableName = "food_logs")
data class FoodLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val food: String,
    val epochDay: Long,
    val timeLabel: String,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val calories: Int,
    val mealIndex: Int
)
