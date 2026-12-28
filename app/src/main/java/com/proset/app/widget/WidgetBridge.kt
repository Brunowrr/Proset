package com.proset.app.widget

import android.content.Context
import com.proset.app.ProSetApplication
import com.proset.app.domain.nutrition.WaterGoal
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WidgetSnapshot(
    val workoutTitle: String,
    val workoutStatus: String,
    val trainingDay: Boolean,
    val completed: Boolean,
    val durationLabel: String = "",
    val waterMl: Int,
    val waterGoalMl: Int,
    val eatenKcal: Int,
    val kcalGoal: Int,
    val waterGlassMl: Int = WaterGoal.GLASS_ML,
    val nutritionOn: Boolean = true
) {
    val waterPct: Float get() = if (waterGoalMl <= 0) 0f else (waterMl / waterGoalMl.toFloat()).coerceIn(0f, 1f)
    val kcalPct: Float get() = if (kcalGoal <= 0) 0f else (eatenKcal / kcalGoal.toFloat()).coerceIn(0f, 1.15f).coerceAtMost(1f)
}

object WidgetBridge {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refresh() {
        val app = ProSetApplication.instance ?: return
        scope.launch { runCatching { ProSetGlanceWidget().updateAll(app) } }
    }

    suspend fun load(context: Context): WidgetSnapshot {
        val app = context.applicationContext as? ProSetApplication
            ?: return emptySnapshot()
        val c = app.container
        val today = LocalDate.now()
        val config = c.preferences.currentConfig()
        val trainingDay = config != null && (
            today.dayOfWeek in config.trainingDays ||
                c.workoutRepository.sessionForDay(config, today.dayOfWeek) != null
        )
        val day = c.workoutRepository.dayOn(today)
        val plan = c.dietRepository.planOnce()
        val eaten = c.dietRepository.caloriesOn(today.toEpochDay())
        val water = c.preferences.waterMlToday()
        val weight = config?.weightKg ?: 75f
        val (title, status, completed) = when {
            config == null -> Triple("ProSet", "Configure o app", false)
            day == null && !trainingDay -> Triple("Folga", "Sem treino hoje", false)
            day == null -> Triple("Treino de hoje", "Pendente", false)
            day.completed -> Triple("Treino ${day.letter} · ${day.title}", "Concluído", true)
            else -> Triple("Treino ${day.letter} · ${day.title}", "Pendente", false)
        }
        val clock = if (day != null && !day.completed) c.workoutRepository.clockForToday() else null
        val statusText = when {
            completed -> status
            clock != null && clock.totalSeconds > 0 -> "$status · ${clock.totalLabel}"
            else -> status
        }
        return WidgetSnapshot(
            workoutTitle = title,
            workoutStatus = statusText,
            trainingDay = trainingDay,
            completed = completed,
            durationLabel = if (completed) "" else clock?.totalLabel.orEmpty(),
            waterMl = water,
            waterGoalMl = WaterGoal.milliliters(weight, trainingDay),
            eatenKcal = eaten,
            kcalGoal = if (config?.nutritionEnabled == false) 0 else plan?.calories ?: 0,
            waterGlassMl = c.preferences.currentWaterGlass(),
            nutritionOn = config?.nutritionEnabled != false
        )
    }

    private fun emptySnapshot() = WidgetSnapshot(
        workoutTitle = "ProSet",
        workoutStatus = "Pendente",
        trainingDay = false,
        completed = false,
        waterMl = 0,
        waterGoalMl = 2500,
            eatenKcal = 0,
            kcalGoal = 0,
            waterGlassMl = WaterGoal.GLASS_ML
        )
}
