package com.proset.app.domain.catalog

import com.proset.app.domain.model.CardioPreference
import com.proset.app.domain.model.ExperienceLevel
import com.proset.app.domain.model.GoalDose
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.TrainingFocus
import com.proset.app.domain.screening.ProgramIntelligence
import kotlin.math.roundToInt

/**
 * Quantidade por objetivo — o que o staff aplica na ficha.
 *
 * Hipertrofia (Schoenfeld): 10–20 séries duras/semana por músculo, 6–12 reps no composto.
 * Força: menos séries, 4–6 reps, descanso longo. Cariani: sessão curta, 1–2 na reserva.
 * Perda: guarda o volume de músculo e soma aeróbico (LISS 20–40 min, 2–4x).
 * Não vira cardio no meio do composto pesado.
 */
object GoalPlaybook {

    data class WeeklyQuota(
        val setsPerMuscle: Int,
        val cardioSessions: Int,
        val cardioMinutes: IntRange,
        val line: String
    )

    fun weekly(config: RoutineConfig): WeeklyQuota {
        val focus = ProgramIntelligence.primaryFocus(config.effectiveGoals)
        val base = when (config.experience) {
            ExperienceLevel.BEGINNER -> 10
            ExperienceLevel.INTERMEDIATE -> 14
            ExperienceLevel.ADVANCED -> 18
        }
        val ageMul = when {
            config.age < 18 -> 0.75f
            config.age >= 60 -> 0.65f
            config.age >= 50 -> 0.80f
            else -> 1f
        }
        val sleepMul = when (config.sleepBand) {
            com.proset.app.domain.model.SleepBand.LOW -> 0.85f
            com.proset.app.domain.model.SleepBand.FAIR -> 0.95f
            com.proset.app.domain.model.SleepBand.GOOD -> 1f
            com.proset.app.domain.model.SleepBand.GREAT -> 1.05f
        }
        val sessionMul = when (config.sessionLength) {
            com.proset.app.domain.model.SessionLength.SHORT -> 0.9f
            com.proset.app.domain.model.SessionLength.LONG -> 1.05f
            else -> 1f
        }
        val sets = (base * ageMul * sleepMul * sessionMul).roundToInt().coerceIn(6, 22)
        return when (focus) {
            TrainingFocus.STRENGTH -> WeeklyQuota(
                setsPerMuscle = (sets * 0.85f).roundToInt().coerceIn(8, 16),
                cardioSessions = 0,
                cardioMinutes = 0..0,
                line = "Força: $sets séries/semana no músculo, 4–6 reps no principal. Aeróbico só se sobrar energia — não no mesmo dia do terra."
            )
            TrainingFocus.FAT_LOSS -> WeeklyQuota(
                setsPerMuscle = sets.coerceIn(10, 16),
                cardioSessions = if (config.dayCount >= 5) 4 else 3,
                cardioMinutes = 20..30,
                line = "Perda: $sets séries para guardar músculo + 20–30 min de aeróbico fácil depois do treino (inclinada ou bike). HIIT curto se já treina."
            )
            TrainingFocus.SPECIFIC_GROUPS -> WeeklyQuota(
                setsPerMuscle = (sets + 4).coerceIn(12, 22),
                cardioSessions = 0,
                cardioMinutes = 0..0,
                line = "Ênfase: ${(sets + 4).coerceIn(12, 22)} séries no grupo escolhido, manutenção no resto. Ponto fraco primeiro."
            )
            TrainingFocus.HYPERTROPHY -> WeeklyQuota(
                setsPerMuscle = sets,
                cardioSessions = 3,
                cardioMinutes = 8..12,
                line = "Massa: ~$sets séries duras/semana por grupo, 6–12 no composto, isolador 10–15. Caminhada inclinada 8–12 min no fim."
            )
        }
    }

    fun template(
        kind: MovementKind,
        compound: Boolean,
        axial: Boolean,
        smallIsolation: Boolean
    ): Triple<GoalDose, GoalDose, GoalDose> {
        if (kind == MovementKind.CARDIO) {
            return Triple(
                GoalDose(1, "10-15 min", 0),
                GoalDose(1, "—", 0),
                GoalDose(1, "20-30 min", 0)
            )
        }
        if (kind == MovementKind.CONDITIONING) {
            return Triple(
                GoalDose(3, "30-40 s", 45),
                GoalDose(2, "20-30 s", 60),
                GoalDose(4, "30-40 s", 30)
            )
        }
        val hyp = when {
            axial -> GoalDose(4, "6-10", 150)
            compound -> GoalDose(3, "8-12", 90)
            smallIsolation -> GoalDose(3, "12-15", 50)
            else -> GoalDose(3, "10-12", 60)
        }
        val str = when {
            axial -> GoalDose(5, "4-6", 180)
            compound -> GoalDose(4, "5-8", 150)
            else -> GoalDose(3, "8-10", 90)
        }
        val cut = when {
            compound -> GoalDose(3, "10-12", 75)
            else -> GoalDose(2, "12-15", 45)
        }
        return Triple(hyp, str, cut)
    }

    fun fatLossFinisherId(hasMachine: Boolean = true): String =
        if (hasMachine) "esteira_inclinada" else "caminhada"

    fun coreExerciseId(config: RoutineConfig, block: Int = 0): String =
        coreExerciseIds(config, block, MuscleGroup.CORE in config.specificGroups).firstOrNull()
            ?: "prancha"

    fun coreExerciseIds(config: RoutineConfig, block: Int, emphasize: Boolean): List<String> {
        if (MuscleGroup.CORE in config.avoidedGroups) return emptyList()
        val lumbarCare = MuscleGroup.BACK in config.adaptedGroups ||
            MuscleGroup.BACK in config.avoidedGroups ||
            MuscleGroup.CORE in config.adaptedGroups
        if (lumbarCare) return if (emphasize) listOf("dead_bug", "prancha") else listOf("dead_bug")
        val primary = when (config.experience) {
            ExperienceLevel.BEGINNER -> if (block == 0) "prancha" else "prancha_lateral"
            ExperienceLevel.INTERMEDIATE -> if (block == 0) "elevacao_pernas" else "abdominal_cabo"
            ExperienceLevel.ADVANCED -> if (block == 0) "abdominal_cabo" else "ab_wheel"
        }
        if (!emphasize) return listOf(primary)
        val second = when (primary) {
            "prancha" -> "prancha_lateral"
            "prancha_lateral" -> "prancha"
            "elevacao_pernas" -> "abdominal_cabo"
            "abdominal_cabo" -> "elevacao_pernas"
            else -> "prancha"
        }
        return listOf(primary, second)
    }

    data class CardioSpec(val exerciseId: String, val reps: String, val note: String)

    fun isHeavyAxial(exerciseId: String): Boolean = exerciseId in setOf(
        "agachamento", "agachamento_frontal", "agachamento_hack", "agachamento_smith",
        "levantamento_terra", "stiff", "terra_romeno", "leg_press"
    )

    fun cardioForSession(config: RoutineConfig, heavyAxialDay: Boolean): CardioSpec? {
        val pref = config.cardioPreference
        if (pref == CardioPreference.OFF) return null
        val legsCare = MuscleGroup.LEGS in config.adaptedGroups
        val id = when {
            legsCare -> "bike_ergometrica"
            pref == CardioPreference.BIKE -> "bike_ergometrica"
            pref == CardioPreference.OUTDOOR -> "caminhada"
            else -> "esteira_inclinada"
        }
        val goals = config.effectiveGoals
        val fat = TrainingFocus.FAT_LOSS in goals
        val strength = TrainingFocus.STRENGTH in goals
        val hypertrophy = TrainingFocus.HYPERTROPHY in goals
        return when {
            fat -> CardioSpec(id, "20-30 min", "Aeróbico fácil depois da musculação. Dá para conversar.")
            strength && heavyAxialDay -> null
            strength && config.dayCount >= 4 -> CardioSpec(
                id,
                "10 min",
                "Dia mais leve: 10 min só para fechar. Não compete com o composto pesado."
            )
            strength -> null
            hypertrophy -> CardioSpec(id, "8-12 min", "Caminhada inclinada curta no fim. Saúde e recuperação, não HIIT.")
            else -> CardioSpec(id, "8-12 min", "Caminhada leve no fim da sessão.")
        }
    }
}
