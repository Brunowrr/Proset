package com.proset.app.domain.learning

import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.data.local.entity.WorkoutDayEntity
import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.model.BodyCircumferences
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.nutrition.DietAdapt
import com.proset.app.domain.nutrition.WaterGoal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Resumo do período do Painel para mandar ao personal ou nutricionista.
 * Tudo local: treinos fechados, cargas, refeições marcadas e água registrada.
 */
enum class ReportKind {
    TRAIN, FOOD, BOTH;

    val includeTrain: Boolean get() = this != FOOD
    val includeFood: Boolean get() = this != TRAIN
}

data class CoachReport(
    val generatedAt: LocalDate,
    val from: LocalDate,
    val to: LocalDate,
    val profileLine: String,
    val goalLine: String,
    val workoutsDone: Int,
    val workoutsExpected: Int,
    val workoutAdherencePct: Int,
    val sessions: List<SessionLine>,
    val loads: List<LoadLine>,
    val dietDaysLogged: Int,
    val dietOkDays: Int,
    val dietAdherencePct: Int,
    val avgKcal: Int,
    val kcalGoal: Int,
    val avgProtein: Int,
    val proteinGoal: Int,
    val mealsGoal: Int,
    val waterDaysLogged: Int,
    val avgWaterMl: Int,
    val waterGoalMl: Int,
    val waterPct: Int,
    val insight: String,
    val kind: ReportKind = ReportKind.BOTH,
    val windowDays: Int = WINDOW_DAYS,
    val calendar: LaudoEngine.MonthBoard = LaudoEngine.MonthBoard(),
    val weight: LaudoEngine.WeightCurve = LaudoEngine.WeightCurve(),
    val measures: List<LaudoEngine.TapeSeries> = emptyList(),
    val measureGrew: String = "",
    val records: List<LaudoEngine.PersonalRecord> = emptyList(),
    val oneRms: List<LaudoEngine.EstimatedOneRm> = emptyList()
) {
    val periodLabel: String
        get() = "${from.format(dayFmt)} – ${to.format(dayFmt)}"

    val windowLabel: String
        get() = when {
            windowDays <= 0 -> "Todo o histórico"
            windowDays == 7 -> "Últimos 7 dias"
            windowDays == 90 -> "Últimos 90 dias"
            windowDays == 30 -> "Últimos 30 dias"
            else -> "Últimos $windowDays dias"
        }

    val fileStamp: String
        get() = to.format(DateTimeFormatter.ISO_LOCAL_DATE)

    data class SessionLine(
        val dateLabel: String,
        val title: String,
        val timeLabel: String
    )

    data class LoadLine(
        val name: String,
        val fromKg: Float,
        val toKg: Float,
        val deltaKg: Float
    )

    data class MealDay(
        val epochDay: Long,
        val kcal: Int,
        val protein: Int,
        val meals: Int
    )

    companion object {
        const val WINDOW_DAYS = 30
        private val dayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        private val sessionFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

        fun window(today: LocalDate = LocalDate.now(), days: Int = WINDOW_DAYS): Pair<LocalDate, LocalDate> {
            if (days <= 0) return LocalDate.ofEpochDay(1) to today
            val from = today.minusDays((days.coerceAtLeast(1) - 1).toLong())
            return from to today
        }

        fun build(
            config: RoutineConfig?,
            days: List<WorkoutDayEntity>,
            loads: List<LoadHistoryEntity>,
            meals: List<MealDay>,
            waterByDay: Map<Long, Int>,
            kcalGoal: Int,
            proteinGoal: Int,
            mealsGoal: Int,
            kind: ReportKind = ReportKind.BOTH,
            windowDays: Int = WINDOW_DAYS,
            today: LocalDate = LocalDate.now(),
            weighIns: List<DietAdapt.WeighIn> = emptyList(),
            measureMarks: List<LaudoEngine.MeasureMark> = emptyList()
        ): CoachReport {
            val (from, to) = window(today, windowDays)
            val fromEpoch = from.toEpochDay()
            val toEpoch = to.toEpochDay()
            val inWindow = days.filter { it.completed && it.epochDay in fromEpoch..toEpoch }
                .sortedByDescending { it.epochDay }
            val expected = expectedSessions(config, from, to).coerceAtLeast(1)
            val done = inWindow.size
            val workoutPct = ((done / expected.toFloat()) * 100f).roundToInt().coerceAtMost(100)

            val mealDays = meals.filter { it.epochDay in fromEpoch..toEpoch }
            val dietLogged = mealDays.size
            val okThreshold = (kcalGoal * 0.75f).roundToInt()
            val dietOk = mealDays.count { day ->
                (kcalGoal > 0 && day.kcal >= okThreshold) || (mealsGoal > 0 && day.meals >= mealsGoal)
            }
            val dietPct = if (dietLogged == 0) 0 else ((dietOk / dietLogged.toFloat()) * 100f).roundToInt()
            val avgKcal = if (dietLogged == 0) 0 else mealDays.sumOf { it.kcal } / dietLogged
            val avgProtein = if (dietLogged == 0) 0 else mealDays.sumOf { it.protein } / dietLogged

            val waterDays = waterByDay.filterKeys { it in fromEpoch..toEpoch }
            val waterLogged = waterDays.size
            val avgWater = if (waterLogged == 0) 0 else waterDays.values.sum() / waterLogged
            val waterGoal = WaterGoal.milliliters(config?.weightKg ?: 75f, trainingDay = true)
            val waterPct = if (waterGoal <= 0 || avgWater <= 0) 0
            else ((avgWater / waterGoal.toFloat()) * 100f).roundToInt().coerceAtMost(200)

            val evolutions = loadProgress(loads, fromEpoch, toEpoch)
            val insight = LearningEngine.insight(LearningEngine.evolutions(loads.filter { it.epochDay in fromEpoch..toEpoch }))
            val tape = LaudoEngine.snapshots(
                measureMarks,
                config?.circumferences ?: BodyCircumferences(),
                config?.programStartEpochDay ?: 0L,
                today
            )
            val series = LaudoEngine.tapeSeries(tape, weighIns, fromEpoch)
            val calendar = LaudoEngine.monthBoard(
                trainedEpochDays = days.filter { it.completed }.map { it.epochDay },
                trainingDays = config?.trainingDays.orEmpty(),
                today = today
            )
            val curve = LaudoEngine.weightCurve(weighIns, fromEpoch)
            val records = LaudoEngine.personalRecords(loads)
            val oneRms = LaudoEngine.estimatedOneRms(loads)

            val who = config?.bodyProfile?.label ?: "Aluno"
            val age = config?.age?.let { "$it anos" }
            val weightLabel = config?.weightKg?.let { "${fmtNum(it)} kg" }
            val profile = listOfNotNull(who, age, weightLabel).joinToString(" · ")
            val goal = listOfNotNull(
                config?.effectiveGoals?.joinToString(" + ") { it.label },
                config?.splitType?.label,
                config?.experience?.label
            ).joinToString(" · ")

            return CoachReport(
                generatedAt = today,
                from = from,
                to = to,
                profileLine = profile,
                goalLine = goal,
                workoutsDone = done,
                workoutsExpected = expected,
                workoutAdherencePct = workoutPct,
                sessions = inWindow.map { day ->
                    val date = LocalDate.ofEpochDay(day.epochDay)
                    SessionLine(
                        dateLabel = date.format(sessionFmt).replaceFirstChar { it.titlecase(Locale("pt", "BR")) },
                        title = "Treino ${day.letter} · ${day.title}",
                        timeLabel = if (day.completed) "Fechado" else "Aberto"
                    )
                },
                loads = evolutions,
                dietDaysLogged = dietLogged,
                dietOkDays = dietOk,
                dietAdherencePct = dietPct,
                avgKcal = avgKcal,
                kcalGoal = kcalGoal,
                avgProtein = avgProtein,
                proteinGoal = proteinGoal,
                mealsGoal = mealsGoal.coerceAtLeast(1),
                waterDaysLogged = waterLogged,
                avgWaterMl = avgWater,
                waterGoalMl = waterGoal,
                waterPct = waterPct,
                insight = insight,
                kind = kind,
                windowDays = windowDays,
                calendar = calendar,
                weight = curve,
                measures = series,
                measureGrew = LaudoEngine.whatGrew(series),
                records = records,
                oneRms = oneRms
            )
        }

        fun expectedSessions(config: RoutineConfig?, from: LocalDate, to: LocalDate): Int {
            val weekDays = config?.trainingDays.orEmpty().toSet()
            if (weekDays.isEmpty()) return 0
            var count = 0
            var cursor = from
            while (!cursor.isAfter(to)) {
                if (cursor.dayOfWeek in weekDays) count++
                cursor = cursor.plusDays(1)
            }
            return count
        }

        fun loadProgress(
            logs: List<LoadHistoryEntity>,
            fromEpoch: Long,
            toEpoch: Long
        ): List<LoadLine> {
            return logs.groupBy { it.exerciseId }.mapNotNull { (id, items) ->
                val ordered = items.sortedWith(compareBy({ it.epochDay }, { it.id }))
                val before = ordered.filter { it.epochDay < fromEpoch }.maxByOrNull { it.epochDay }?.loadKg
                val inWindow = ordered.filter { it.epochDay in fromEpoch..toEpoch }
                if (inWindow.isEmpty()) return@mapNotNull null
                val fromKg = before ?: inWindow.first().loadKg
                val toKg = inWindow.maxByOrNull { it.epochDay }?.loadKg ?: return@mapNotNull null
                val delta = ((toKg - fromKg) * 10).toInt() / 10f
                if (delta == 0f && inWindow.size < 2) return@mapNotNull null
                LoadLine(
                    name = runCatching { ExerciseCatalog.require(id).name }.getOrDefault(id),
                    fromKg = fromKg,
                    toKg = toKg,
                    deltaKg = delta
                )
            }.sortedByDescending { kotlin.math.abs(it.deltaKg) }
        }

        fun fmtKg(value: Float): String =
            if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(Locale.US, value)

        fun fmtNum(value: Float): String =
            if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(Locale.US, value)
    }
}
