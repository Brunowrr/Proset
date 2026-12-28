package com.proset.app.domain.learning

import com.proset.app.domain.nutrition.DietAdapt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

/** Recado da semana: treino, comida, peso e cintura — uma frase. */
object WeekStaff {

    data class Recap(
        val show: Boolean,
        val kicker: String,
        val line: String,
        val sub: String
    )

    fun recap(
        today: LocalDate = LocalDate.now(),
        trainingDays: Collection<DayOfWeek>,
        trainedEpochDays: Collection<Long>,
        foodEpochDays: Collection<Long>,
        marks: List<DietAdapt.WeighIn>,
        weekendOnly: Boolean = false,
        nutritionEnabled: Boolean = true
    ): Recap {
        val dow = today.dayOfWeek
        val weekend = dow == DayOfWeek.SUNDAY || dow == DayOfWeek.MONDAY
        if (weekendOnly && !weekend) return Recap(false, "", "", "")
        val weekStart = if (dow == DayOfWeek.MONDAY) {
            today.minusWeeks(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        } else {
            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        }
        val startDay = weekStart.toEpochDay()
        val endDay = weekStart.plusDays(6).toEpochDay()
        val planned = trainingDays.size
        val trained = trainedEpochDays.filter { it in startDay..endDay }.toSet().size
        val foodN = foodEpochDays.filter { it in startDay..endDay }.toSet().size
        val trainLab = if (planned <= 0) "sem grade" else "$trained de $planned treinos"
        val foodLab = when {
            foodN >= 5 -> "comida ok"
            foodN > 0 -> "$foodN dias de comida"
            else -> "comida curta"
        }
        val kicker = if (weekend) "SEMANA" else "ESTA SEMANA"
        return Recap(
            show = true,
            kicker = kicker,
            line = if (nutritionEnabled) "$trainLab · $foodLab · ${weightLine(marks)}"
            else "$trainLab · ${weightLine(marks)}",
            sub = waistLine(marks)
        )
    }

    private fun weightLine(marks: List<DietAdapt.WeighIn>): String {
        val ordered = marks.sortedBy { it.epochDay }
        if (ordered.size < 2) return if (ordered.isEmpty()) "peso sem registro" else "peso ${fmt(ordered.last().kg)} kg"
        val a = ordered[ordered.size - 2].kg
        val b = ordered.last().kg
        val d = b - a
        return when {
            abs(d) < 0.3f -> "peso estável"
            d > 0f -> "peso +${fmt(d)} kg"
            else -> "peso ${fmt(d)} kg"
        }
    }

    private fun waistLine(marks: List<DietAdapt.WeighIn>): String {
        val tape = marks.sortedBy { it.epochDay }.mapNotNull { m ->
            m.waistCm?.takeIf { it in 50f..150f }?.let { m to it }
        }
        if (tape.size < 2) {
            val last = tape.lastOrNull()?.second ?: return ""
            return "Cintura ${fmt(last)} cm. Confirma de novo na próxima semana."
        }
        val a = tape[tape.size - 2].second
        val b = tape.last().second
        val d = b - a
        val trend = when {
            d > 0.8f -> "Barriga subiu."
            d < -0.8f -> "Cintura fechou."
            else -> "Cintura estável."
        }
        return "Cintura ${fmt(a)} → ${fmt(b)} cm. $trend"
    }

    private fun fmt(n: Float): String {
        val tenths = (n * 10f).roundToInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10},${kotlin.math.abs(tenths % 10)}"
    }
}
