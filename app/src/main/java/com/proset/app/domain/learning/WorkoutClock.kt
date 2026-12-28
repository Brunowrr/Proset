package com.proset.app.domain.learning

import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.model.GeneratedSession
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.PlannedExercise
import java.time.LocalTime

/**
 * Duração do treino: (tempo de execução × séries) + descanso entre séries.
 * Descanso depois da última série do dia não entra. Cardio usa o tempo da ficha.
 */
object WorkoutClock {

    data class Slot(
        val muscle: MuscleGroup,
        val compound: Boolean,
        val kind: MovementKind? = null,
        val reps: String,
        val restSeconds: Int,
        val done: Boolean
    )

    data class Estimate(
        val totalSeconds: Int,
        val remainingSeconds: Int,
        val workSeconds: Int,
        val restTotalSeconds: Int
    ) {
        val totalLabel: String get() = "≈ ${format(totalSeconds)}"
        val remainingLabel: String get() = "Faltam ≈ ${format(remainingSeconds)}"

        fun line(started: Boolean, now: LocalTime = LocalTime.now()): String {
            return if (!started) {
                "Previsão $totalLabel"
            } else {
                "Agora %02d:%02d · ${endLabel(now)} · ${format(remainingSeconds)}".format(now.hour, now.minute)
            }
        }

        fun endLabel(now: LocalTime = LocalTime.now()): String {
            val end = now.plusSeconds(remainingSeconds.coerceAtLeast(0).toLong())
            return "término ~%02d:%02d".format(end.hour, end.minute)
        }
    }

    fun ofSession(session: GeneratedSession): Estimate =
        estimate(session.exercises.flatMap { planned ->
            List(planned.sets.coerceAtLeast(1)) {
                slotFromPlanned(planned, done = false)
            }
        })

    fun ofPlanned(exercises: List<PlannedExercise>): Estimate = ofSession(
        GeneratedSession(letter = 'A', title = "", subtitle = "", exercises = exercises)
    )

    fun estimate(slots: List<Slot>, restLeft: Int = 0): Estimate {
        if (slots.isEmpty()) return Estimate(0, 0, 0, 0)
        var work = 0
        var rest = 0
        var remaining = 0
        slots.forEachIndexed { index, slot ->
            val workSec = workSeconds(slot)
            val restSec = if (index < slots.lastIndex) countableRest(slot.restSeconds) else 0
            work += workSec
            rest += restSec
            if (!slot.done) remaining += workSec + restSec
        }
        val left = remaining + restLeft.coerceAtLeast(0)
        return Estimate(
            totalSeconds = work + rest,
            remainingSeconds = left.coerceAtMost(work + rest + restLeft.coerceAtLeast(0)),
            workSeconds = work,
            restTotalSeconds = rest
        )
    }

    fun format(seconds: Int): String {
        if (seconds <= 0) return "0 min"
        val minutes = ((seconds + 30) / 60).coerceAtLeast(1)
        if (minutes < 60) return "$minutes min"
        val hours = minutes / 60
        val rem = minutes % 60
        return if (rem == 0) "$hours h" else "$hours h $rem min"
    }

    /** Mesmo texto no exercício, na ficha e no timer: 90 → 1 min 30s. */
    fun formatRest(seconds: Int): String {
        if (seconds <= 0) return "sem pausa"
        if (seconds < 60) return "${seconds}s"
        val min = seconds / 60
        val sec = seconds % 60
        return if (sec == 0) "$min min" else "$min min ${sec}s"
    }

    fun workSeconds(slot: Slot): Int {
        val timed = slot.kind == MovementKind.CARDIO ||
            slot.muscle == MuscleGroup.CARDIO ||
            slot.restSeconds == 0
        val parsed = parseDurationSeconds(slot.reps)
        if (timed) return parsed ?: 10 * 60
        if (parsed != null && parsed >= 15) return parsed
        return if (slot.compound || slot.muscle == MuscleGroup.LEGS) 45 else 30
    }

    fun parseDurationSeconds(raw: String): Int? {
        val t = raw.trim().lowercase()
        if (t.isEmpty()) return null
        val min = Regex("(\\d+)\\s*(?:[-–—]\\s*(\\d+))?\\s*min").find(t)
        if (min != null) {
            val a = min.groupValues[1].toInt()
            val b = min.groupValues[2].toIntOrNull() ?: a
            return ((a + b) / 2) * 60
        }
        val sec = Regex("(\\d+)\\s*(?:[-–—]\\s*(\\d+))?\\s*(?:s\\b|seg)").find(t)
        if (sec != null) {
            val a = sec.groupValues[1].toInt()
            val b = sec.groupValues[2].toIntOrNull() ?: a
            return (a + b) / 2
        }
        return null
    }

    fun slotFromPlanned(planned: PlannedExercise, done: Boolean): Slot {
        val def = planned.definition
        return Slot(
            muscle = def.muscleGroup,
            compound = def.isCompound,
            kind = def.kind,
            reps = planned.reps,
            restSeconds = planned.restSeconds,
            done = done
        )
    }

    fun slotFromCatalog(
        exerciseId: String,
        muscle: MuscleGroup,
        reps: String,
        restSeconds: Int,
        done: Boolean
    ): Slot {
        val def = ExerciseCatalog.get(exerciseId)
        return Slot(
            muscle = muscle,
            compound = def?.isCompound == true,
            kind = def?.kind,
            reps = reps,
            restSeconds = restSeconds,
            done = done
        )
    }

    private fun countableRest(restSeconds: Int): Int =
        if (restSeconds >= 20) restSeconds else 0
}
