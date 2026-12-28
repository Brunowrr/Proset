package com.proset.app.domain.learning

import com.proset.app.data.local.entity.LoadHistoryEntity
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Recado na série e ajuste da próxima carga (Leve / No ponto / Pesado).
 */
object SetReaction {

    enum class Feel { LIGHT, ON_POINT, HEAVY }

    data class Notice(
        val headline: String,
        val body: String
    )

    data class Ask(
        val exerciseId: String,
        val name: String,
        val kg: Float,
        val bar: Boolean
    )

    fun sessionPeaks(
        logs: List<LoadHistoryEntity>,
        exerciseId: String,
        todayEpochDay: Long
    ): List<Float> =
        logs.filter { it.exerciseId == exerciseId && it.epochDay < todayEpochDay && it.loadKg > 0f }
            .groupBy { it.epochDay }
            .toSortedMap()
            .values
            .map { day -> day.maxOf { it.loadKg } }

    fun notice(
        name: String,
        kg: Float?,
        peaks: List<Float>,
        lastSetOfExercise: Boolean
    ): Notice? {
        val short = shortName(name)
        if (lastSetOfExercise) {
            val load = kg?.let { loadLine(short, it, peaks) }
            return Notice(
                "Última série deste movimento",
                load?.body ?: "Como foi? Isso muda a próxima carga."
            )
        }
        if (kg == null || kg <= 0f) return null
        return loadLine(short, kg, peaks)
    }

    fun applyFeel(kg: Float, feel: Feel, bar: Boolean): Float {
        val step = step(kg, bar)
        return when (feel) {
            Feel.LIGHT -> roundLoad(kg + step)
            Feel.ON_POINT -> roundLoad(kg)
            Feel.HEAVY -> roundLoad((kg * 0.95f).coerceAtLeast(kg - step)).coerceAtLeast(0.5f)
        }
    }

    fun step(kg: Float, bar: Boolean): Float =
        if (bar || kg >= 40f) 2.5f else 1.25f

    fun roundLoad(kg: Float): Float =
        ((kg * 2f).roundToInt() / 2f).coerceAtLeast(0.5f)

    fun fmtKg(kg: Float): String {
        val tenths = (kg * 10f).roundToInt()
        return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10},${kotlin.math.abs(tenths % 10)}"
    }

    private fun loadLine(short: String, kg: Float, peaks: List<Float>): Notice {
        val prev = peaks.lastOrNull()
        val same = peaks.takeLast(3)
        return when {
            prev == null -> Notice(
                "Primeira marca",
                "$short · ${fmtKg(kg)} kg. Na próxima eu parto daqui."
            )
            kg > prev + 0.3f -> Notice(
                "Carga subiu",
                "$short: ${fmtKg(prev)} → ${fmtKg(kg)} kg."
            )
            same.size >= 3 && same.all { abs(it - kg) < 0.4f } -> Notice(
                "Mesma carga há 3 sessões",
                "$short em ${fmtKg(kg)} kg. Se estiver leve, sobe um pouco."
            )
            else -> Notice(
                "Carga na ficha",
                "$short · ${fmtKg(kg)} kg."
            )
        }
    }

    private fun shortName(name: String): String {
        val t = name.trim()
        if (t.length <= 28) return t
        return t.split(" ").take(3).joinToString(" ")
    }
}
