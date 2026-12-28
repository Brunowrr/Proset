package com.proset.app.domain.load

import kotlin.math.roundToInt

data class PlateCount(
    val kg: Float,
    val eachSide: Int
)

data class PlatePlan(
    val totalKg: Float,
    val barKg: Float,
    val plates: List<PlateCount>,
    val leftoverKg: Float,
    val message: String
) {
    val perSideKg: Float get() = plates.sumOf { (it.kg * it.eachSide).toDouble() }.toFloat()
    val exact: Boolean get() = leftoverKg < 0.05f && plates.isNotEmpty()
    val canLoad: Boolean get() = totalKg >= barKg && totalKg > 0f

    fun line(): String {
        if (totalKg <= 0f) return message
        if (totalKg < barKg) return message
        val parts = plates.map { p ->
            val n = p.eachSide
            val label = fmt(p.kg)
            if (n == 1) "1 de ${label}kg" else "$n de ${label}kg"
        }
        val core = if (parts.isEmpty()) "só a barra"
        else parts.joinToString(", ").replaceLastComma()
        val base = "Barra de ${fmt(barKg)} kg + $core de cada lado"
        return if (leftoverKg >= 0.05f) "$base. Sobra ${fmt(leftoverKg)} kg — microplaca ou arredonde."
        else base
    }

    companion object {
        fun empty(barKg: Float, message: String, totalKg: Float = 0f) =
            PlatePlan(totalKg, barKg, emptyList(), 0f, message)
    }
}

object PlateMath {

    val olympicKg: List<Float> = listOf(25f, 20f, 15f, 10f, 5f, 2.5f, 1.25f, 1f, 0.5f)

    fun solve(totalKg: Float, barKg: Float = 20f, inventory: List<Float> = olympicKg): PlatePlan {
        val bar = if (barKg >= 10f) barKg else 20f
        val total = (totalKg * 20f).roundToInt() / 20f
        if (total <= 0f) return PlatePlan.empty(bar, "Digite a carga da barra montada.")
        if (total < bar) return PlatePlan.empty(bar, "Essa carga é menor que a barra de ${fmt(bar)} kg.", total)

        val barG = grams(bar)
        val totalG = grams(total)
        var remainEach = (totalG - barG) / 2
        val odd = (totalG - barG) % 2 != 0
        val counts = LinkedHashMap<Float, Int>()
        for (plate in inventory) {
            val g = grams(plate)
            if (g <= 0 || remainEach < g) continue
            val n = remainEach / g
            if (n > 0) {
                counts[plate] = n
                remainEach -= n * g
            }
        }
        val leftoverEachKg = remainEach / 1000f + if (odd) 0.0005f else 0f
        val leftoverTotal = leftoverEachKg * 2f
        val plates = counts.map { PlateCount(it.key, it.value) }
        return PlatePlan(
            totalKg = total,
            barKg = bar,
            plates = plates,
            leftoverKg = leftoverTotal,
            message = ""
        )
    }

    private fun grams(kg: Float): Int = (kg * 1000f).roundToInt()
}

internal fun fmt(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString()
    else "%.2f".format(java.util.Locale.US, value).trimEnd('0').trimEnd('.')

private fun String.replaceLastComma(): String {
    val i = lastIndexOf(", ")
    return if (i < 0) this else take(i) + " e " + drop(i + 2)
}
