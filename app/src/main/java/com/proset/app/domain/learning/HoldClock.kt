package com.proset.app.domain.learning

import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.MuscleGroup

/**
 * Prancha e isometria: a ficha mede segundos, não repetições.
 * O alvo usa o teto da faixa ("30-45 s" → 45s) para o cronômetro.
 */
object HoldClock {

    private val HOLD_IDS = setOf(
        "prancha",
        "prancha_lateral",
        "dead_bug"
    )

    fun isHold(
        exerciseId: String,
        reps: String,
        muscle: MuscleGroup? = null,
        kind: MovementKind? = null
    ): Boolean {
        if (kind == MovementKind.CARDIO || muscle == MuscleGroup.CARDIO) return false
        if (exerciseId in HOLD_IDS) return true
        val t = reps.trim().lowercase()
        if (t.contains("×") || Regex("""\d\s*[x×]\s*\d""").containsMatchIn(t)) return false
        if (Regex("""\d+\s*min""").containsMatchIn(t)) return false
        val seconds = targetSeconds(reps) ?: return false
        return seconds in 8..180
    }

    fun targetSeconds(reps: String): Int? {
        val t = reps.trim().lowercase()
        if (t.isEmpty()) return null
        val sec = Regex("""(\d+)\s*(?:[-–—]\s*(\d+))?\s*(?:s\b|seg)""").find(t) ?: return null
        return sec.groupValues[2].toIntOrNull() ?: sec.groupValues[1].toIntOrNull()
    }
}
