package com.proset.app.domain.screening

import com.proset.app.domain.catalog.GoalPlaybook
import com.proset.app.domain.model.BodyProfile
import com.proset.app.domain.model.DietStyle
import com.proset.app.domain.model.ExperienceLevel
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.ScreeningResult
import com.proset.app.domain.model.SleepBand
import com.proset.app.domain.model.TrainingFocus
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Triagem metabólica e de volume.
 * TMB: Mifflin-St Jeor. TDEE pelo número de treinos/semana.
 * Volume semanal seguro cai após os 50 anos e é conservador abaixo de 18.
 */
object ScreeningEngine {

    fun evaluate(config: RoutineConfig): ScreeningResult {
        val heightM = config.heightCm / 100f
        val bmi = if (heightM <= 0f) 0f else config.weightKg / heightM.pow(2)
        val bmr = mifflin(config.weightKg, config.heightCm, config.age, config.bodyProfile)
        val tdee = (bmr * activityFactor(config.dayCount, config.dayActivity.tdeeBump)).roundToInt()
        val protein = proteinGrams(config.weightKg, config.effectiveGoals, config.age, config.dietStyle)
        val fatFloor = fatGrams(config.weightKg, config.effectiveGoals)
        val (kcal, carbs, fat) = allocateCarbs(
            calorieTarget(tdee, config), protein, fatFloor, config.weightKg, config.effectiveGoals
        )
        return ScreeningResult(
            bmi = (bmi * 10).roundToInt() / 10f,
            bmiClass = bmiLabel(bmi),
            bmr = bmr,
            tdee = tdee,
            calories = kcal,
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            weeklySetsPerMuscle = GoalPlaybook.weekly(config).setsPerMuscle,
            intensityNote = coachingNote(config)
        )
    }

    fun restSeconds(config: RoutineConfig, compound: Boolean): Int {
        val base = when {
            config.experience == ExperienceLevel.BEGINNER -> if (compound) 120 else 90
            TrainingFocus.STRENGTH in config.effectiveGoals -> if (compound) 180 else 90
            TrainingFocus.FAT_LOSS in config.effectiveGoals && TrainingFocus.HYPERTROPHY !in config.effectiveGoals ->
                if (compound) 75 else 45
            else -> if (compound) 90 else 60
        }
        return ageRestBump(config.age, base) + if (config.sleepBand == SleepBand.LOW) 15 else 0
    }

    fun ageRestBump(age: Int, base: Int): Int = when {
        age >= 60 -> base + 45
        age >= 50 -> base + 30
        age < 18 -> base + 15
        else -> base
    }

    fun allowAdvancedTechniques(config: RoutineConfig): Boolean {
        if (config.age < 18 || config.age >= 60) return false
        if (config.experience == ExperienceLevel.BEGINNER) return false
        return true
    }

    private fun mifflin(kg: Float, cm: Float, age: Int, sex: BodyProfile): Int {
        val base = 10f * kg + 6.25f * cm - 5f * age
        return (if (sex == BodyProfile.MALE) base + 5f else base - 161f).roundToInt().coerceAtLeast(900)
    }

    private fun activityFactor(days: Int, jobBump: Float): Float {
        val base = when (days) {
            in 1..2 -> 1.2f
            3 -> 1.375f
            in 4..5 -> 1.55f
            else -> 1.725f
        }
        return (base + jobBump).coerceAtMost(1.9f)
    }

    private fun calorieTarget(tdee: Int, config: RoutineConfig): Int {
        val floor = if (config.bodyProfile == BodyProfile.FEMALE) 1400 else 1600
        val youthCap = if (config.age < 18) 150 else 250
        val goals = config.effectiveGoals
        val fat = TrainingFocus.FAT_LOSS in goals
        val hyp = TrainingFocus.HYPERTROPHY in goals
        val str = TrainingFocus.STRENGTH in goals
        val byGoal = when {
            fat && (hyp || str) -> tdee
            fat -> (tdee - if (config.age >= 50) 350 else 450).coerceAtLeast(floor)
            str && hyp -> tdee + youthCap
            str -> tdee + 150
            else -> tdee + youthCap
        }
        val gap = config.goalWeightKg - config.weightKg
        val towardWeight = when {
            gap < -2f -> (tdee - if (config.age >= 50) 300 else 400).coerceAtLeast(floor)
            gap > 2f -> tdee + youthCap
            else -> byGoal
        }
        val base = if (kotlin.math.abs(gap) > 2f) towardWeight else byGoal
        return (base + config.dietDeltaKcal).coerceIn(floor, tdee + 450)
    }

    private fun proteinGrams(
        kg: Float,
        goals: Set<TrainingFocus>,
        age: Int,
        diet: DietStyle
    ): Int {
        val perKg = when {
            diet == DietStyle.VEGETARIAN -> 2.2f
            TrainingFocus.FAT_LOSS in goals -> 2.2f
            TrainingFocus.STRENGTH in goals && TrainingFocus.HYPERTROPHY !in goals -> 1.8f
            else -> 2.0f
        }
        val senior = if (age >= 50) 0.2f else 0f
        return (kg * (perKg + senior)).roundToInt()
    }

    private fun fatGrams(kg: Float, goals: Set<TrainingFocus>): Int {
        val perKg = when {
            TrainingFocus.FAT_LOSS in goals -> 0.7f
            else -> 1.0f
        }
        return (kg * perKg).roundToInt().coerceAtLeast(40)
    }

    private fun carbCapPerKg(goals: Set<TrainingFocus>): Float {
        val fat = TrainingFocus.FAT_LOSS in goals
        val hyp = TrainingFocus.HYPERTROPHY in goals
        val str = TrainingFocus.STRENGTH in goals
        return when {
            fat && !hyp && !str -> 3.5f
            fat -> 4f
            str && !hyp -> 4.5f
            else -> 4f
        }
    }

    private fun allocateCarbs(
        budget: Int,
        protein: Int,
        fatFloor: Int,
        kg: Float,
        goals: Set<TrainingFocus>
    ): Triple<Int, Int, Int> {
        val carbMax = (kg * carbCapPerKg(goals)).roundToInt().coerceAtLeast(80)
        val fatMax = (kg * 1.2f).roundToInt().coerceAtLeast(fatFloor)
        var fat = fatFloor
        var carbs = ((budget - protein * 4 - fat * 9) / 4).coerceAtLeast(0)
        if (carbs > carbMax) {
            carbs = carbMax
            val leftover = budget - protein * 4 - carbs * 4 - fat * 9
            if (leftover > 0) fat = (fat + leftover / 9).coerceAtMost(fatMax)
        }
        return Triple(protein * 4 + carbs * 4 + fat * 9, carbs, fat)
    }

    private fun bmiLabel(bmi: Float): String = when {
        bmi < 18.5f -> "Abaixo do peso"
        bmi < 25f -> "Peso adequado"
        bmi < 30f -> "Sobrepeso"
        else -> "Obesidade"
    }

    private fun coachingNote(config: RoutineConfig): String {
        val train = when {
            config.sleepBand == SleepBand.LOW -> "Sono curto: volume um pouco menor e descanso maior."
            config.age < 18 -> "Volume conservador: técnica, sem falha máxima."
            config.age >= 60 -> "Séries e descanso ajustados. Sem Rest-Pause pesado."
            config.age >= 50 -> "Volume um pouco menor e descanso maior."
            config.experience == ExperienceLevel.BEGINNER -> "Começando: poucos exercícios, execução limpa, full body."
            else -> "Séries duras, não lixo. O composto principal leva mais séries que o isolador."
        }
        val food = when {
            TrainingFocus.FAT_LOSS in config.effectiveGoals &&
                (TrainingFocus.HYPERTROPHY in config.effectiveGoals || TrainingFocus.STRENGTH in config.effectiveGoals) ->
                " Comida no gasto. Proteína alta em todas as refeições — o total do dia manda mais que o horário."
            TrainingFocus.FAT_LOSS in config.effectiveGoals ->
                " Déficit moderado. Proteína alta para guardar músculo. Carboidrato maior no almoço/treino."
            else ->
                " Superávit leve. Proteína 1,6–2,2 g/kg. Carbo no teto do treino — o resto não vira prato de arroz."
        }
        return train + food + com.proset.app.domain.nutrition.DietAdapt.foodLine(config)
    }
}
