package com.proset.app.domain.nutrition

import kotlin.math.roundToInt

object WaterGoal {
    const val GLASS_ML = 250
    val GLASS_OPTIONS = listOf(150, 200, 250, 300, 350, 400, 500)

    fun clampGlass(ml: Int): Int = ml.coerceIn(50, 1000)

    fun milliliters(weightKg: Float, trainingDay: Boolean): Int {
        val base = (weightKg.coerceIn(40f, 160f) * 35f).roundToInt()
        return (base + if (trainingDay) 300 else 0).coerceIn(1800, 4000)
    }

    fun fmt(ml: Int): String =
        if (ml >= 1000) "${"%.1f".format(ml / 1000f).trimEnd('0').trimEnd('.')} L" else "$ml ml"
}
