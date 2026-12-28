package com.proset.app.domain.screening

import com.proset.app.domain.catalog.CardioPlanner
import com.proset.app.domain.catalog.GoalPlaybook
import com.proset.app.domain.catalog.MesoCycle
import com.proset.app.domain.model.BodyCircumferences
import com.proset.app.domain.model.BodyProfile
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.ScreeningResult
import com.proset.app.domain.model.TrainingFocus

/**
 * Decide o foco principal, grupos atrasados na avaliação e o texto do staff.
 */
object ProgramIntelligence {

    fun primaryFocus(goals: Set<TrainingFocus>): TrainingFocus {
        val g = goals.ifEmpty { setOf(TrainingFocus.HYPERTROPHY) }
        val strength = TrainingFocus.STRENGTH in g
        val hypertrophy = TrainingFocus.HYPERTROPHY in g
        val fatLoss = TrainingFocus.FAT_LOSS in g
        val specific = TrainingFocus.SPECIFIC_GROUPS in g
        return when {
            strength && hypertrophy -> TrainingFocus.STRENGTH
            strength && fatLoss -> TrainingFocus.STRENGTH
            fatLoss && !hypertrophy && !strength -> TrainingFocus.FAT_LOSS
            specific && !strength && !hypertrophy && !fatLoss -> TrainingFocus.SPECIFIC_GROUPS
            else -> TrainingFocus.HYPERTROPHY
        }
    }

    fun laggingGroups(circ: BodyCircumferences, heightCm: Float, sex: BodyProfile): Set<MuscleGroup> {
        if (!circ.hasAny || heightCm < 100f) return emptySet()
        val female = sex == BodyProfile.FEMALE
        val expected = mapOf(
            MuscleGroup.BICEPS to (circ.bicepsCm to if (female) 0.16f else 0.20f),
            MuscleGroup.TRICEPS to (circ.tricepsCm to if (female) 0.15f else 0.18f),
            MuscleGroup.CHEST to (circ.chestCm to if (female) 0.50f else 0.58f),
            MuscleGroup.LEGS to (circ.legsCm to if (female) 0.32f else 0.33f)
        )
        val gluteRatio = circ.glutesCm?.let { it / heightCm / if (female) 0.56f else 0.54f }
        val ratios = expected.mapNotNull { (group, pair) ->
            val (cm, spec) = pair
            cm?.takeIf { it > 0f }?.let { group to (it / heightCm / spec) }
        }.toMutableList()
        if (gluteRatio != null) ratios += MuscleGroup.LEGS to gluteRatio
        if (ratios.size < 2) return emptySet()
        val avg = ratios.map { it.second }.average().toFloat()
        return ratios.filter { it.second < avg * 0.92f }.map { it.first }.toSet()
    }

    fun explain(config: RoutineConfig, screening: ScreeningResult?): String {
        val weekly = screening?.weeklySetsPerMuscle ?: 14
        val brain = ProgramBrain.rationale(config, weekly)
        val level = when (config.experience) {
            com.proset.app.domain.model.ExperienceLevel.BEGINNER -> "Iniciante"
            com.proset.app.domain.model.ExperienceLevel.INTERMEDIATE -> "Intermediário"
            com.proset.app.domain.model.ExperienceLevel.ADVANCED -> "Avançado"
        }
        val core = GoalPlaybook.coreExerciseId(config, MesoCycle.blockIndex(config))
        val coreName = when (core) {
            "dead_bug" -> "inseto morto (lombar protegida, sem sit-up)"
            "prancha" -> "prancha"
            "prancha_lateral" -> "prancha lateral"
            "elevacao_pernas" -> "elevação de pernas"
            "ab_wheel" -> "roda abdominal"
            else -> "abdominal no cabo"
        }
        val tech = if (config.experience == com.proset.app.domain.model.ExperienceLevel.BEGINNER)
            " Sem Rest-Pause."
        else ""
        val cardioLine = CardioPlanner.blurb(config)
        val meso = MesoCycle.line(config)
        val restrict = buildList {
            if (config.adaptedGroups.isNotEmpty()) {
                add("adaptar ${config.adaptedGroups.joinToString(" e ") { it.label.lowercase() }}")
            }
            if (config.avoidedGroups.isNotEmpty()) {
                add("evitar ${config.avoidedGroups.joinToString(" e ") { it.label.lowercase() }}")
            }
        }.joinToString("; ").ifBlank { "sem restrição articular" }
        val lifestyle = buildString {
            append(
                when (config.sleepBand) {
                    com.proset.app.domain.model.SleepBand.LOW -> " Sono curto: menos volume e mais descanso."
                    com.proset.app.domain.model.SleepBand.GREAT -> " Sono bom: a sessão pode ser um pouco maior."
                    else -> ""
                }
            )
            if (config.nutritionEnabled) append(" Comida: ${config.dietStyle.label.lowercase()}.")
            if (config.targetWeightKg >= 40f) append(" Peso-alvo ${config.targetWeightKg.toInt()} kg.")
            if (config.nutritionEnabled) {
                if (config.supplements.isEmpty()) append(" Sem suplemento na ficha — comida fecha.")
                else append(" Suplemento na ficha: ${config.supplements.joinToString(", ") { it.label.lowercase() }}.")
            }
        }
        val meta = screening?.let {
            if (config.nutritionEnabled) " IMC ${it.bmi} (${it.bmiClass}). Meta ${it.calories} kcal."
            else " IMC ${it.bmi} (${it.bmiClass})."
        }.orEmpty()
        return "$level, ${config.dayCount} dias: ${config.splitType.label}. Core no fim de cada sessão ($coreName).$tech$cardioLine $brain $lifestyle $meso $restrict.$meta"
            .replace("  ", " ")
    }
}
