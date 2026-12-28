package com.proset.app.ui.history

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proset.app.data.local.entity.WorkoutDayEntity
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.data.repository.DietRepository
import com.proset.app.data.repository.DietUi
import com.proset.app.data.repository.FoodLogUi
import com.proset.app.data.repository.WorkoutRepository
import com.proset.app.domain.learning.CoachReport
import com.proset.app.domain.learning.DeloadAdvice
import com.proset.app.domain.learning.DeloadEngine
import com.proset.app.domain.learning.LaudoEngine
import com.proset.app.domain.learning.LearningEngine
import com.proset.app.domain.learning.LiftEvolution
import com.proset.app.domain.learning.ReportKind
import com.proset.app.domain.learning.WorkoutClock
import com.proset.app.domain.model.BodyCircumferences
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.platform.CoachPdf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class HistoryItemUi(
    val id: Long,
    val title: String,
    val dateLabel: String,
    val weekdayLabel: String,
    val timeLabel: String,
    val completed: Boolean,
    val epochDay: Long
)

data class TodayPanelUi(
    val title: String,
    val dateLabel: String,
    val completed: Boolean,
    val lines: List<String>,
    val durationLabel: String = ""
)

data class HistoryDashboardUi(
    val today: TodayPanelUi? = null,
    val items: List<HistoryItemUi> = emptyList(),
    val evolutions: List<LiftEvolution> = emptyList(),
    val marks: List<Pair<String, Float>> = emptyList(),
    val insight: String = "Vou aprendendo com cada série que você fecha.",
    val deload: DeloadAdvice? = null,
    val food: List<FoodLogUi> = emptyList(),
    val foodGoal: FoodGoalUi? = null,
    val rangeDays: Int = 30,
    val recap: com.proset.app.domain.learning.WeekStaff.Recap? = null,
    val calendar: LaudoEngine.MonthBoard = LaudoEngine.MonthBoard(),
    val weight: LaudoEngine.WeightCurve = LaudoEngine.WeightCurve(),
    val measureSeries: List<LaudoEngine.TapeSeries> = emptyList(),
    val measureGrew: String = "",
    val measureDue: Boolean = false,
    val lastMeasureLabel: String = "",
    val measureDraft: MeasureDraft = MeasureDraft(),
    val records: List<LaudoEngine.PersonalRecord> = emptyList(),
    val oneRms: List<LaudoEngine.EstimatedOneRm> = emptyList(),
    val nutritionEnabled: Boolean = true
)

data class MeasureDraft(
    val biceps: String = "",
    val triceps: String = "",
    val chest: String = "",
    val waist: String = "",
    val legs: String = "",
    val glutes: String = ""
)

data class FoodGoalUi(
    val mealsDone: Int,
    val mealsGoal: Int,
    val kcalEaten: Int,
    val kcalGoal: Int,
    val proteinEaten: Int,
    val proteinGoal: Int,
    val pct: Float,
    val verdict: String
)

class HistoryViewModel(
    private val repository: WorkoutRepository,
    private val dietRepository: DietRepository,
    private val preferences: UserPreferencesRepository
) : ViewModel() {
    private val rangeDays = MutableStateFlow(30)

    fun setRange(days: Int) {
        rangeDays.value = days
    }

    val ui: StateFlow<HistoryDashboardUi> = combine(
        repository.observeHistory(),
        repository.observeLoads(),
        repository.observeToday(),
        dietRepository.foodLogs,
        dietRepository.diet
    ) { days, loads, today, food, diet ->
        Triple(days to loads, today, food to diet)
    }.combine(
        combine(
            preferences.deloadAppliedWeek,
            preferences.deloadSnoozedWeek,
            rangeDays,
            preferences.weighIns,
            preferences.config
        ) { a, s, r, marks, config ->
            Triple(a to s, r, marks to config)
        }.combine(preferences.measureLog) { extra, measures -> extra to measures }
    ) { pack, extraMeasures ->
        val (daysLoads, today, foodDiet) = pack
        val (days, loads) = daysLoads
        val (food, diet) = foodDiet
        val (extra, measureMarks) = extraMeasures
        val (appliedSnoozed, range, marksConfig) = extra
        val (applied, snoozed) = appliedSnoozed
        val (marks, config) = marksConfig
        val fromEpoch = if (range <= 0) Long.MIN_VALUE / 4
        else LocalDate.now().minusDays(range.toLong()).toEpochDay()
        val windowDays = days.filter { it.epochDay >= fromEpoch }
        val windowLoads = loads.filter { it.epochDay >= fromEpoch }
        val windowFood = food.filter { it.epochDay >= fromEpoch }
        val evolutions = LearningEngine.evolutions(windowLoads)
        val todayDate = LocalDate.now()
        val todayStamp = "${todayDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))} · ${
            todayDate.format(DateTimeFormatter.ofPattern("EEEE", Locale("pt", "BR")))
                .replaceFirstChar { it.titlecase(Locale("pt", "BR")) }
        }"
        val todayKey = todayDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        val eaten = food.filter { it.dateLabel == todayKey }
        val snaps = LaudoEngine.snapshots(
            measureMarks,
            config?.circumferences ?: BodyCircumferences(),
            config?.programStartEpochDay ?: 0L,
            todayDate
        )
        val tapes = LaudoEngine.tapeSeries(snaps, marks, fromEpoch)
        val lastCirc = snaps.maxByOrNull { it.epochDay }?.circ ?: config?.circumferences ?: BodyCircumferences()
        val lastWaist = marks.maxByOrNull { it.epochDay }?.waistCm
        HistoryDashboardUi(
            today = today?.let { workout ->
                val slots = workout.exercises.flatMap { ex ->
                    val muscle = runCatching { MuscleGroup.valueOf(ex.muscleGroup) }.getOrDefault(MuscleGroup.CHEST)
                    val sets = workout.setsByExercise[ex.id].orEmpty()
                    if (sets.isEmpty()) {
                        List(ex.setsCount.coerceAtLeast(1)) {
                            WorkoutClock.slotFromCatalog(ex.exerciseId, muscle, ex.reps, ex.restSeconds, ex.completed)
                        }
                    } else {
                        sets.map { set ->
                            WorkoutClock.slotFromCatalog(ex.exerciseId, muscle, set.targetReps.ifBlank { ex.reps }, ex.restSeconds, set.completed)
                        }
                    }
                }
                val clock = WorkoutClock.estimate(slots)
                TodayPanelUi(
                    title = "Treino ${workout.day.letter} · ${workout.day.title}",
                    dateLabel = todayStamp,
                    completed = workout.day.completed,
                    lines = workout.exercises.map { ex ->
                        val sets = workout.setsByExercise[ex.id].orEmpty()
                        val done = sets.count { it.completed }
                        val mark = if (ex.completed || (sets.isNotEmpty() && sets.all { it.completed })) "✓" else "○"
                        "$mark ${ex.name} · $done/${sets.size.coerceAtLeast(ex.setsCount)}"
                    },
                    durationLabel = if (workout.day.completed || clock.totalSeconds <= 0) "" else clock.totalLabel
                )
            },
            items = windowDays
                .filterNot { it.epochDay == LocalDate.now().toEpochDay() && !it.completed }
                .sortedByDescending { it.epochDay }
                .map { it.toUi() },
            evolutions = evolutions,
            marks = LearningEngine.latestMarks(windowLoads),
            insight = LearningEngine.insight(evolutions),
            deload = DeloadEngine.advise(days, loads, appliedWeekStart = applied, snoozedWeekStart = snoozed),
            food = windowFood,
            foodGoal = diet?.let { foodGoal(it, eaten) },
            rangeDays = range,
            recap = if (config == null) null else com.proset.app.domain.learning.WeekStaff.recap(
                trainingDays = config.trainingDays,
                trainedEpochDays = days.filter { it.completed }.map { it.epochDay },
                foodEpochDays = food.map { it.epochDay },
                marks = marks,
                weekendOnly = false,
                nutritionEnabled = config.nutritionEnabled
            ),
            calendar = LaudoEngine.monthBoard(
                trainedEpochDays = days.filter { it.completed }.map { it.epochDay },
                trainingDays = config?.trainingDays.orEmpty(),
                today = todayDate
            ),
            weight = LaudoEngine.weightCurve(marks, fromEpoch),
            measureSeries = tapes,
            measureGrew = LaudoEngine.whatGrew(tapes),
            measureDue = LaudoEngine.due(snaps, todayDate),
            lastMeasureLabel = LaudoEngine.lastMeasureLabel(snaps),
            measureDraft = MeasureDraft(
                biceps = fmtDraft(lastCirc.bicepsCm),
                triceps = fmtDraft(lastCirc.tricepsCm),
                chest = fmtDraft(lastCirc.chestCm),
                waist = fmtDraft(lastWaist),
                legs = fmtDraft(lastCirc.legsCm),
                glutes = fmtDraft(lastCirc.glutesCm)
            ),
            records = LaudoEngine.personalRecords(windowLoads),
            oneRms = LaudoEngine.estimatedOneRms(windowLoads),
            nutritionEnabled = config?.nutritionEnabled != false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryDashboardUi())

    private val _exporting = MutableStateFlow(false)
    val exporting: StateFlow<Boolean> = _exporting

    fun exportPdf(context: Context, kind: ReportKind) {
        if (_exporting.value) return
        viewModelScope.launch {
            _exporting.value = true
            runCatching {
                val report = buildReport(kind)
                val file = CoachPdf.write(context.applicationContext, report)
                CoachPdf.share(context, file, kind, report.windowLabel)
            }.onFailure {
                Toast.makeText(context, "Não consegui gerar o PDF. Tenta de novo.", Toast.LENGTH_SHORT).show()
            }
            _exporting.value = false
        }
    }

    private suspend fun buildReport(kind: ReportKind): CoachReport {
        val days = repository.observeHistory().first()
        val loads = repository.observeLoads().first()
        val food = dietRepository.foodLogs.first()
        val diet = dietRepository.diet.first()
        val config = preferences.currentConfig()
        val meals = food.groupBy { it.epochDay }.map { (day, logs) ->
            CoachReport.MealDay(
                epochDay = day,
                kcal = logs.sumOf { it.calories },
                protein = logs.sumOf { it.proteinG },
                meals = logs.size
            )
        }
        return CoachReport.build(
            config = config,
            days = days,
            loads = loads,
            meals = meals,
            waterByDay = preferences.waterLog(),
            kcalGoal = diet?.calories ?: 0,
            proteinGoal = diet?.proteinG ?: 0,
            mealsGoal = diet?.meals?.size ?: (config?.mealCount ?: 4),
            kind = kind,
            windowDays = rangeDays.value,
            weighIns = preferences.currentWeighIns(),
            measureMarks = preferences.currentMeasures()
        )
    }

    fun logMeasures(
        biceps: String,
        triceps: String,
        chest: String,
        waist: String,
        legs: String,
        glutes: String
    ) {
        viewModelScope.launch {
            val config = preferences.currentConfig() ?: return@launch
            val snaps = LaudoEngine.snapshots(
                preferences.currentMeasures(),
                config.circumferences,
                config.programStartEpochDay
            )
            val previous = snaps.maxByOrNull { it.epochDay }?.circ ?: config.circumferences
            val typed = BodyCircumferences(
                bicepsCm = parseCm(biceps),
                tricepsCm = parseCm(triceps),
                chestCm = parseCm(chest),
                legsCm = parseCm(legs),
                glutesCm = parseCm(glutes)
            )
            val next = LaudoEngine.fillCirc(previous, typed)
            val today = LocalDate.now().toEpochDay()
            if (snaps.isEmpty() && previous.hasAny && config.programStartEpochDay > 0L && config.programStartEpochDay != today) {
                preferences.logMeasures(previous, config.programStartEpochDay)
            }
            if (next.hasAny) {
                preferences.logMeasures(next, today)
                val updated = config.copy(circumferences = next)
                preferences.save(updated)
                dietRepository.persistFrom(updated)
            }
            val waistCm = parseCm(waist)?.takeIf { it in 50f..150f }
            if (waistCm != null) {
                preferences.logWeighIn(config.weightKg, today, waistCm)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            dietRepository.clearFoodLogs()
        }
    }
}

private fun WorkoutDayEntity.toUi(): HistoryItemUi {
    val date = LocalDate.ofEpochDay(epochDay)
    val loc = Locale("pt", "BR")
    val time = finishedAtMillis?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    return HistoryItemUi(
        id = id,
        title = "Treino $letter · $title",
        dateLabel = date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
        weekdayLabel = date.format(DateTimeFormatter.ofPattern("EEEE", loc))
            .replaceFirstChar { it.titlecase(loc) },
        timeLabel = if (completed) "Concluído${time?.let { " às $it" } ?: ""}" else "Em aberto",
        completed = completed,
        epochDay = epochDay
    )
}

private fun foodGoal(diet: DietUi, eaten: List<FoodLogUi>): FoodGoalUi {
    val mealsDone = eaten.size
    val mealsGoal = diet.meals.size.coerceAtLeast(1)
    val kcalEaten = eaten.sumOf { it.calories }
    val proteinEaten = eaten.sumOf { it.proteinG }
    val pct = if (diet.calories <= 0) 0f else kcalEaten / diet.calories.toFloat()
    val surplus = (kcalEaten - diet.calories).coerceAtLeast(0)
    val verdict = when {
        mealsDone == 0 -> "Ainda não marcou refeição hoje."
        surplus > 0 -> "Comeu ${surplus} kcal acima da meta · superávit."
        pct >= 0.92f -> "Bateu a meta do dia."
        pct >= 0.75f -> "Faltou um pouco para a meta."
        else -> "Ficou curto da meta."
    }
    return FoodGoalUi(
        mealsDone = mealsDone,
        mealsGoal = mealsGoal,
        kcalEaten = kcalEaten,
        kcalGoal = diet.calories,
        proteinEaten = proteinEaten,
        proteinGoal = diet.proteinG,
        pct = pct,
        verdict = verdict
    )
}

private fun parseCm(raw: String): Float? =
    raw.replace(",", ".").trim().toFloatOrNull()?.takeIf { it > 0f && it < 200f }

private fun fmtDraft(value: Float?): String = when {
    value == null || value <= 0f -> ""
    value % 1f == 0f -> value.toInt().toString()
    else -> "%.1f".format(value)
}
