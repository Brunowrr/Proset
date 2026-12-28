package com.proset.app.domain.learning

/**
 * Flexão e isometria no chão: o peito chega perto do celular.
 * TYPE_PROXIMITY conta a repetição ou segura o cronômetro, sem toque.
 */
object ProximityCoach {

    enum class Mode { COUNT, HOLD }

    private val COUNT_IDS = setOf(
        "flexao",
        "flexao_inclinada",
        "abdominal_solo",
        "mountain_climber",
        "elevacao_quadril"
    )

    private val HOLD_IDS = setOf(
        "prancha",
        "prancha_lateral"
    )

    fun mode(exerciseId: String): Mode? = when (exerciseId) {
        in COUNT_IDS -> Mode.COUNT
        in HOLD_IDS -> Mode.HOLD
        else -> null
    }

    fun counts(exerciseId: String): Boolean = mode(exerciseId) == Mode.COUNT

    fun holds(exerciseId: String): Boolean = mode(exerciseId) == Mode.HOLD

    /** Teto da faixa: "10-12" → 12. */
    fun targetReps(reps: String): Int {
        val nums = Regex("\\d+").findAll(reps).mapNotNull { it.value.toIntOrNull() }.toList()
        return (nums.maxOrNull() ?: 10).coerceIn(3, 40)
    }
}
