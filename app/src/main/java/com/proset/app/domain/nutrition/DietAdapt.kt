package com.proset.app.domain.nutrition

import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.TrainingFocus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Comida acompanha a balança. Peso novo recalcula TMB, proteína e pratos.
 * Se o objetivo não aparece em ~2 semanas de treino, o superávit ou déficit
 * anda 150 kcal — no máximo ±400.
 */
object DietAdapt {

    data class WeighIn(val epochDay: Long, val kg: Float, val waistCm: Float? = null)

    enum class Intent { CUT, BULK, HOLD }

    enum class Kind { NONE, ASK, SWAPPED }

    data class Advice(
        val kind: Kind,
        val headline: String,
        val body: String
    ) {
        val show: Boolean get() = kind != Kind.NONE
        val needsWeight: Boolean get() = kind == Kind.ASK
    }

    data class Adjustment(
        val delta: Int,
        val changed: Boolean,
        val working: Boolean,
        val headline: String,
        val body: String
    )

    fun intent(config: RoutineConfig): Intent {
        val gap = config.goalWeightKg - config.weightKg
        val goals = config.effectiveGoals
        val fat = TrainingFocus.FAT_LOSS in goals
        val grow = TrainingFocus.HYPERTROPHY in goals || TrainingFocus.STRENGTH in goals
        return when {
            gap < -2f -> Intent.CUT
            gap > 2f -> Intent.BULK
            fat && !grow -> Intent.CUT
            fat && grow -> Intent.HOLD
            grow -> Intent.BULK
            else -> Intent.HOLD
        }
    }

    fun advise(
        marks: List<WeighIn>,
        noticeHeadline: String?,
        noticeBody: String?,
        snoozedWeekStart: Long?,
        today: LocalDate = LocalDate.now()
    ): Advice {
        if (!noticeHeadline.isNullOrBlank()) {
            return Advice(
                Kind.SWAPPED,
                noticeHeadline,
                noticeBody.orEmpty()
            )
        }
        val thisWeek = mondayOf(today.toEpochDay()).toEpochDay()
        if (snoozedWeekStart == thisWeek) return Advice(Kind.NONE, "", "")
        val last = marks.maxByOrNull { it.epochDay } ?: return Advice(Kind.NONE, "", "")
        val days = (today.toEpochDay() - last.epochDay).toInt()
        if (days < 7) return Advice(Kind.NONE, "", "")
        return Advice(
            Kind.ASK,
            "Atualiza o peso e a cintura",
            "Faz uma semana. Balança e fita na cintura. Comida acompanha o peso; a cintura diz se está barriga ou músculo."
        )
    }

    fun review(
        config: RoutineConfig,
        marks: List<WeighIn>,
        trainedWeeks: Int,
        lastAdjustWeek: Long?,
        today: LocalDate = LocalDate.now()
    ): Adjustment {
        val ordered = marks.sortedBy { it.epochDay }
        val last = ordered.lastOrNull() ?: return quiet(config)
        val windowStart = today.toEpochDay() - 21
        val window = ordered.filter { it.epochDay >= windowStart }.ifEmpty { ordered.takeLast(2) }
        val first = window.first()
        val spanDays = (last.epochDay - first.epochDay).toInt().coerceAtLeast(0)
        val deltaKg = last.kg - first.kg
        val thisWeek = mondayOf(today.toEpochDay()).toEpochDay()
        val canJudge = window.size >= 2 && spanDays >= 10 && trainedWeeks >= 2
        val canBump = canJudge && lastAdjustWeek != thisWeek
        val weeks = (spanDays / 7f).coerceAtLeast(1f)
        val rate = if (canJudge) deltaKg / weeks else 0f
        val want = intent(config)
        val from = fmt(first.kg)
        val to = fmt(last.kg)
        var delta = config.dietDeltaKcal
        var bumped = false
        val working: Boolean
        val why: String
        when (want) {
            Intent.CUT -> {
                working = canJudge && rate <= -0.2f
                when {
                    !canBump -> {
                        why = if (spanDays == 0)
                            "Peso $to kg. Recalculei o plano no peso de hoje."
                        else
                            "Peso $from → $to kg. Recalculei calorias e proteína no peso novo."
                    }
                    rate > -0.12f -> {
                        delta = (delta - 150).coerceIn(-400, 400)
                        bumped = delta != config.dietDeltaKcal
                        why = "Peso quase igual em ${spanDays} dias de treino. O déficit não aparecia: ${signed(delta - config.dietDeltaKcal)} kcal no plano."
                    }
                    rate < -0.9f -> {
                        delta = (delta + 150).coerceIn(-400, 400)
                        bumped = delta != config.dietDeltaKcal
                        why = "Peso $from → $to kg. Caindo rápido demais: ${signed(delta - config.dietDeltaKcal)} kcal para guardar músculo."
                    }
                    else -> {
                        why = "Peso $from → $to kg. O déficit está funcionando. Comida no peso novo."
                    }
                }
            }
            Intent.BULK -> {
                working = canJudge && rate >= 0.12f
                when {
                    !canBump -> {
                        why = if (spanDays == 0)
                            "Peso $to kg. Recalculei o plano no peso de hoje."
                        else
                            "Peso $from → $to kg. Recalculei calorias e proteína no peso novo."
                    }
                    rate < 0.08f -> {
                        delta = (delta + 150).coerceIn(-400, 400)
                        bumped = delta != config.dietDeltaKcal
                        why = "Peso quase igual em ${spanDays} dias. A massa não aparecia na balança: ${signed(delta - config.dietDeltaKcal)} kcal."
                    }
                    rate > 0.65f -> {
                        delta = (delta - 150).coerceIn(-400, 400)
                        bumped = delta != config.dietDeltaKcal
                        why = "Peso $from → $to kg. Subindo rápido demais: ${signed(delta - config.dietDeltaKcal)} kcal para não inflar."
                    }
                    else -> {
                        why = "Peso $from → $to kg. O superávit está funcionando. Comida no peso novo."
                    }
                }
            }
            Intent.HOLD -> {
                working = !canJudge || abs(rate) <= 0.25f
                when {
                    !canBump -> {
                        why = "Peso $to kg. Recalculei o plano no peso de hoje."
                    }
                    rate > 0.3f -> {
                        delta = (delta - 150).coerceIn(-400, 400)
                        bumped = delta != config.dietDeltaKcal
                        why = "Peso $from → $to kg. Estava subindo fora do objetivo: ${signed(delta - config.dietDeltaKcal)} kcal."
                    }
                    rate < -0.3f -> {
                        delta = (delta + 150).coerceIn(-400, 400)
                        bumped = delta != config.dietDeltaKcal
                        why = "Peso $from → $to kg. Estava caindo fora do objetivo: ${signed(delta - config.dietDeltaKcal)} kcal."
                    }
                    else -> {
                        why = "Peso $from → $to kg. Estável no objetivo. Comida no peso novo."
                    }
                }
            }
        }
        val headline = when {
            bumped && delta > config.dietDeltaKcal -> "Alimentação aumentada de acordo com a sua evolução"
            bumped && delta < config.dietDeltaKcal -> "Alimentação reduzida de acordo com a sua evolução"
            abs(deltaKg) >= 0.3f -> "Alimentação ajustada de acordo com a sua evolução"
            else -> "Plano no peso de hoje"
        }
        return Adjustment(
            delta = delta,
            changed = bumped || abs(last.kg - config.weightKg) >= 0.15f,
            working = working,
            headline = headline,
            body = why
        )
    }

    fun foodLine(config: RoutineConfig): String {
        val d = config.dietDeltaKcal
        return when {
            d <= -150 -> " Calorias um pouco mais baixas: o peso não respondia ao objetivo."
            d >= 150 -> " Calorias um pouco mais altas: o peso não andava no ritmo do objetivo."
            else -> ""
        }
    }

    fun encode(marks: List<WeighIn>): String =
        marks.sortedBy { it.epochDay }.takeLast(40).joinToString(",") { mark ->
            val waist = mark.waistCm
            if (waist != null && waist in 50f..150f) "${mark.epochDay}:${mark.kg}:$waist"
            else "${mark.epochDay}:${mark.kg}"
        }

    fun decode(raw: String?): List<WeighIn> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").mapNotNull { part ->
            val bits = part.split(":")
            if (bits.size < 2) return@mapNotNull null
            val day = bits[0].toLongOrNull() ?: return@mapNotNull null
            val kg = bits[1].toFloatOrNull() ?: return@mapNotNull null
            if (kg < 40f || kg > 220f) return@mapNotNull null
            val waist = bits.getOrNull(2)?.toFloatOrNull()?.takeIf { it in 50f..150f }
            WeighIn(day, kg, waist)
        }
    }

    fun upsert(marks: List<WeighIn>, kg: Float, epochDay: Long, waistCm: Float? = null): List<WeighIn> {
        val prevSame = marks.find { it.epochDay == epochDay }
        val lastWaist = marks.maxByOrNull { it.epochDay }?.waistCm
        val waist = waistCm ?: prevSame?.waistCm ?: lastWaist
        val clean = marks.filterNot { it.epochDay == epochDay }
        return clean + WeighIn(epochDay, kg, waist)
    }

    private fun quiet(config: RoutineConfig) = Adjustment(
        delta = config.dietDeltaKcal,
        changed = false,
        working = true,
        headline = "",
        body = ""
    )

    private fun fmt(kg: Float): String {
        val tenths = (kg * 10f).roundToInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10},${tenths % 10}"
    }

    private fun signed(n: Int): String = if (n > 0) "+$n" else "$n"

    private fun mondayOf(epochDay: Long): LocalDate =
        LocalDate.ofEpochDay(epochDay).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
