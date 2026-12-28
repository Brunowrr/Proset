package com.proset.app.domain.generator

import com.proset.app.domain.catalog.CardioPlanner
import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.catalog.GoalPlaybook
import com.proset.app.domain.catalog.MesoCycle
import com.proset.app.domain.model.AdvancedTechnique
import com.proset.app.domain.model.BodyProfile
import com.proset.app.domain.model.GeneratedSession
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.PlannedExercise
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.SessionBlueprint
import com.proset.app.domain.model.SplitType
import com.proset.app.domain.model.TrainPlace
import com.proset.app.domain.model.TrainingFocus
import com.proset.app.domain.model.Venue
import com.proset.app.domain.model.WeeklyPlan
import com.proset.app.domain.screening.ProgramBrain
import com.proset.app.domain.screening.ProgramIntelligence
import com.proset.app.domain.screening.ScreeningEngine
import java.time.DayOfWeek

/**
 * Monta o programa a partir do perfil: frequência, volume por exercício e prioridade.
 * Não carimba ABC 3x3 em todo mundo.
 */
class RoutineGenerator(
    private val catalog: ExerciseCatalog = ExerciseCatalog
) {

    fun suggestSplit(dayCount: Int, focus: TrainingFocus): SplitType =
        suggestSplit(dayCount, setOf(focus))

    fun suggestSplit(
        dayCount: Int,
        goals: Set<TrainingFocus>,
        experience: com.proset.app.domain.model.ExperienceLevel = com.proset.app.domain.model.ExperienceLevel.INTERMEDIATE
    ): SplitType = ProgramBrain.decideSplit(dayCount, goals, experience)

    fun compatibleSplits(dayCount: Int): List<SplitType> = when (dayCount) {
        3 -> listOf(SplitType.FULL_BODY, SplitType.ABC)
        4 -> listOf(SplitType.AB, SplitType.PHUL, SplitType.ABCD, SplitType.ABC)
        5 -> listOf(SplitType.ABCDE, SplitType.ABC)
        6 -> listOf(SplitType.ABC, SplitType.AB)
        else -> listOf(SplitType.FULL_BODY)
    }

    fun generateWeeklyPlan(config: RoutineConfig): WeeklyPlan {
        val blueprints = blueprintsFor(config.splitType)
        val orderedDays = config.trainingDays.distinct().sortedBy { it.value }
        val lifts = orderedDays.mapIndexed { index, day ->
            val blueprint = blueprints[index % blueprints.size]
            day to hydrate(blueprint, config)
        }
        val hints = lifts.map { (day, session) ->
            CardioPlanner.SessionHint(
                day = day,
                firstLiftId = session.exercises.firstOrNull {
                    it.definition.kind != com.proset.app.domain.model.MovementKind.CARDIO &&
                        it.definition.muscleGroup != MuscleGroup.CORE
                }?.definition?.id,
                muscles = session.exercises.map { it.definition.muscleGroup }
            )
        }
        val cardio = CardioPlanner.plan(config, hints)
        val sessions = lifts.associate { (day, session) ->
            val finisher = cardio.find { it.day == day && it.slot == CardioPlanner.Slot.FINISHER }
            day to if (finisher != null) appendCardio(session, finisher) else session
        }.toMutableMap()
        cardio.filter { it.slot == CardioPlanner.Slot.WEEKEND }.forEach { slot ->
            sessions[slot.day] = weekendCardioSession(slot)
        }
        return WeeklyPlan(splitType = config.splitType, sessionsByDay = sessions)
    }

    fun sessionForDay(config: RoutineConfig, day: DayOfWeek): GeneratedSession? {
        return generateWeeklyPlan(config).sessionsByDay[day]
    }

    fun sessionFromLetter(config: RoutineConfig, letter: Char): GeneratedSession? {
        val blueprint = blueprintsFor(config.splitType).find {
            it.letter.uppercaseChar() == letter.uppercaseChar()
        } ?: return null
        return hydrate(blueprint, config)
    }

    private fun hydrate(
        blueprint: SessionBlueprint,
        config: RoutineConfig
    ): GeneratedSession {
        val ids = blueprint.exerciseIds.toMutableList()
        applyBodyProfile(ids, blueprint, config.bodyProfile)
        val lagging = ProgramIntelligence.laggingGroups(config.circumferences, config.heightCm, config.bodyProfile)
        val boost = config.specificGroups + lagging
        if (boost.isNotEmpty()) {
            boostSpecificGroups(ids, blueprint, boost)
        }
        val safeIds = replaceAvoided(ids, blueprint, config.avoidedGroups)
        val placed = fitTrainPlace(safeIds, config)
        val rotated = applyBlockRotation(placed, config, MesoCycle.blockIndex(config))
        val cap = ProgramBrain.exerciseCap(config)
        val liftIds = rotated.distinct().filter { id ->
            val def = catalog.get(id) ?: return@filter false
            def.kind != com.proset.app.domain.model.MovementKind.CARDIO &&
                def.muscleGroup != MuscleGroup.CORE
        }
        val chosen = liftIds.take(cap)
        val planned = chosen.mapIndexedNotNull { index, id ->
            runCatching {
                val def = catalog.require(id)
                if (def.muscleGroup in config.avoidedGroups) return@mapIndexedNotNull null
                val adapted = def.muscleGroup in config.adaptedGroups
                val dose = ProgramBrain.dose(
                    index = index,
                    count = chosen.size,
                    compound = def.isCompound,
                    muscle = def.muscleGroup,
                    config = config,
                    lagging = lagging,
                    adapted = adapted,
                    exerciseId = id
                )
                PlannedExercise(
                    definition = def,
                    sets = dose.sets,
                    reps = dose.reps,
                    restSeconds = dose.restSeconds,
                    notes = dose.note
                )
            }.getOrNull()
        }
        val useTechniques = ScreeningEngine.allowAdvancedTechniques(config) &&
            ProgramBrain.blockWave(config) != ProgramBrain.BlockWave.TAPER
        val withTechniques = if (useTechniques) applyTechniques(planned, config) else planned
        val withCore = appendCore(withTechniques, config)
        return GeneratedSession(
            letter = blueprint.letter,
            title = blueprint.title,
            subtitle = blueprint.subtitle,
            exercises = withCore
        )
    }

    private fun applyBodyProfile(
        ids: MutableList<String>,
        blueprint: SessionBlueprint,
        profile: BodyProfile
    ) {
        val extras = when (profile) {
            BodyProfile.FEMALE -> listOf("hip_thrust", "afundo", "stiff", "elevacao_lateral")
            BodyProfile.MALE -> listOf("supino_reto", "remada_curvada", "barra_fixa")
        }
        val relevant = extras.filter { id ->
            val group = runCatching { catalog.require(id).muscleGroup }.getOrNull()
            group != null && group in blueprint.focusMuscles && id !in ids
        }
        relevant.take(2).forEach { extra ->
            if (ids.size < MAX_EXERCISES) {
                val insertAt = if (profile == BodyProfile.FEMALE && extra == "hip_thrust") 1 else ids.size
                ids.add(insertAt.coerceAtMost(ids.size), extra)
            }
        }
    }

    private fun replaceAvoided(
        ids: List<String>,
        blueprint: SessionBlueprint,
        avoided: Set<MuscleGroup>
    ): List<String> {
        if (avoided.isEmpty()) return ids
        val kept = ids.filter { id ->
            val def = runCatching { catalog.require(id) }.getOrNull() ?: return@filter false
            def.muscleGroup !in avoided
        }.toMutableList()
        val replacements = blueprint.focusMuscles
            .filterNot { it in avoided }
            .flatMap { catalog.extrasFor(it, kept.toSet(), limit = 3) }
        replacements.forEach { extra ->
            if (kept.size < MAX_EXERCISES - 1 && extra !in kept) kept += extra
        }
        return kept
    }

    private fun fitTrainPlace(ids: List<String>, config: RoutineConfig): List<String> {
        if (config.trainPlace != TrainPlace.HOME) return ids
        return ids.map { id ->
            val def = catalog.get(id) ?: return@map id
            if (Venue.HOME in def.venues) id
            else catalog.alternatives(id).firstOrNull { Venue.HOME in it.venues }?.id
                ?: catalog.byGroup(def.muscleGroup).firstOrNull {
                    Venue.HOME in it.venues && it.kind == def.kind && it.id != id
                }?.id
                ?: id
        }
    }

    private fun boostSpecificGroups(
        ids: MutableList<String>,
        blueprint: SessionBlueprint,
        groups: Set<MuscleGroup>
    ) {
        val overlapping = groups.intersect(blueprint.focusMuscles.toSet()) - setOf(MuscleGroup.CORE)
        overlapping.forEach { group ->
            catalog.extrasFor(group, ids.toSet(), limit = 2).forEach { extra ->
                if (ids.size < MAX_EXERCISES) ids += extra
            }
        }
    }

    private fun applyTechniques(
        exercises: List<PlannedExercise>,
        config: RoutineConfig
    ): List<PlannedExercise> {
        if (exercises.isEmpty()) return exercises
        val focus = ProgramIntelligence.primaryFocus(config.effectiveGoals)
        val advanced = config.experience == com.proset.app.domain.model.ExperienceLevel.ADVANCED
        val wave = ProgramBrain.blockWave(config)
        val result = exercises.toMutableList()

        if (advanced && wave == ProgramBrain.BlockWave.PEAK) {
            val compoundIndex = result.indexOfFirst {
                it.definition.isCompound && it.definition.kind == com.proset.app.domain.model.MovementKind.STRENGTH
            }
            if (compoundIndex >= 0) {
                result[compoundIndex] = result[compoundIndex].copy(
                    technique = AdvancedTechnique.REST_PAUSE,
                    notes = listOf(result[compoundIndex].notes, AdvancedTechnique.REST_PAUSE.instruction)
                        .filter { it.isNotBlank() }.joinToString(" ")
                )
            }
        }

        val isolationIndices = result.indices.filter {
            !result[it].definition.isCompound &&
                result[it].definition.kind == com.proset.app.domain.model.MovementKind.STRENGTH
        }
        isolationIndices.lastOrNull()?.let { lastIso ->
            val technique = when {
                wave == ProgramBrain.BlockWave.BUILD -> AdvancedTechnique.DROP_SET
                focus == TrainingFocus.STRENGTH -> AdvancedTechnique.PEAK_CONTRACTION
                else -> AdvancedTechnique.DROP_SET
            }
            result[lastIso] = result[lastIso].copy(
                technique = technique,
                notes = listOf(result[lastIso].notes, technique.instruction)
                    .filter { it.isNotBlank() }.joinToString(" ")
            )
        }

        if (advanced && isolationIndices.size >= 2) {
            val a = isolationIndices[isolationIndices.size - 2]
            val b = isolationIndices.last()
            val sameGroup = result[a].definition.muscleGroup == result[b].definition.muscleGroup
            if (sameGroup) {
                result[a] = result[a].copy(
                    technique = AdvancedTechnique.BI_SET,
                    pairedExerciseId = result[b].definition.id,
                    notes = "Bi-set com ${result[b].definition.name}. ${AdvancedTechnique.BI_SET.instruction}"
                )
                result[b] = result[b].copy(
                    technique = AdvancedTechnique.BI_SET,
                    pairedExerciseId = result[a].definition.id,
                    notes = "Bi-set com ${result[a].definition.name}."
                )
            } else if (isolationIndices.size >= 2) {
                val firstIso = isolationIndices.first()
                if (result[firstIso].technique == null) {
                    result[firstIso] = result[firstIso].copy(
                        technique = AdvancedTechnique.PEAK_CONTRACTION,
                        notes = AdvancedTechnique.PEAK_CONTRACTION.instruction
                    )
                }
            }
        }

        return result
    }

    private fun applyBlockRotation(
        ids: List<String>,
        config: RoutineConfig,
        block: Int
    ): List<String> {
        if (!config.autoFichaSwap && block == 0) return ids
        val advanced = config.experience == com.proset.app.domain.model.ExperienceLevel.ADVANCED
        val beginner = config.experience == com.proset.app.domain.model.ExperienceLevel.BEGINNER
        if (block == 0 && !advanced) return ids
        val used = ids.toMutableSet()
        var keptFirstCompound = false
        return ids.map { id ->
            val def = catalog.get(id) ?: return@map id
            if (def.kind != com.proset.app.domain.model.MovementKind.STRENGTH ||
                def.muscleGroup == MuscleGroup.CORE
            ) return@map id
            val isFirstCompound = def.isCompound && !keptFirstCompound
            if (isFirstCompound) {
                keptFirstCompound = true
                return@map id
            }
            if (block == 0 && def.isCompound) return@map id
            if (beginner && def.isCompound) return@map id
            val alt = catalog.alternatives(id, used).firstOrNull {
                it.kind == com.proset.app.domain.model.MovementKind.STRENGTH &&
                    it.muscleGroup !in config.avoidedGroups
            } ?: return@map id
            used.remove(id)
            used.add(alt.id)
            alt.id
        }
    }

    private fun appendCore(
        exercises: List<PlannedExercise>,
        config: RoutineConfig
    ): List<PlannedExercise> {
        if (exercises.any { it.definition.muscleGroup == MuscleGroup.CORE }) return exercises
        val emphasize = MuscleGroup.CORE in config.specificGroups
        val ids = GoalPlaybook.coreExerciseIds(config, MesoCycle.blockIndex(config), emphasize)
        if (ids.isEmpty()) return exercises
        val extra = ids.mapNotNull { id ->
            val def = catalog.get(id) ?: return@mapNotNull null
            val timed = id == "prancha" || id == "prancha_lateral" || id == "dead_bug"
            val sets = when {
                emphasize && config.experience == com.proset.app.domain.model.ExperienceLevel.BEGINNER -> 3
                emphasize -> 4
                config.experience == com.proset.app.domain.model.ExperienceLevel.BEGINNER -> 2
                else -> 3
            }
            PlannedExercise(
                definition = def,
                sets = sets,
                reps = if (timed) "30-45 s" else "12-15",
                restSeconds = 40,
                notes = when {
                    id == "dead_bug" -> "Lombar protegida. Core curto no fim, sem sit-up."
                    emphasize -> "Você marcou abdominal. Volume extra no fim — não queima gordura da barriga sozinho."
                    else -> "Core no fim da musculação. 2–3 séries curtas, não um treino de ab separado."
                }
            )
        }
        return exercises + extra
    }

    private fun appendCardio(
        session: GeneratedSession,
        slot: CardioPlanner.Assignment
    ): GeneratedSession {
        if (session.exercises.any { it.definition.kind == com.proset.app.domain.model.MovementKind.CARDIO }) return session
        return session.copy(exercises = session.exercises + cardioExercise(slot))
    }

    private fun weekendCardioSession(slot: CardioPlanner.Assignment): GeneratedSession {
        val loc = java.util.Locale("pt", "BR")
        val dayName = slot.day.getDisplayName(java.time.format.TextStyle.FULL, loc)
            .replaceFirstChar { it.titlecase(loc) }
        return GeneratedSession(
            letter = 'F',
            title = "Aeróbico",
            subtitle = "$dayName · ${slot.style.label}",
            exercises = listOf(cardioExercise(slot))
        )
    }

    private fun cardioExercise(slot: CardioPlanner.Assignment): PlannedExercise {
        val def = catalog.require(slot.style.exerciseId)
        return PlannedExercise(
            definition = def,
            sets = 1,
            reps = slot.reps,
            restSeconds = 0,
            notes = slot.note
        )
    }

    private fun blueprintsFor(split: SplitType): List<SessionBlueprint> = when (split) {
        SplitType.FULL_BODY -> listOf(fullBodyA, fullBodyB, fullBodyC)
        SplitType.AB -> listOf(upper, lower)
        SplitType.ABC -> listOf(push, pull, legs)
        SplitType.ABCD -> listOf(chestTri, backBi, legs, shouldersArms)
        SplitType.ABCDE -> listOf(chest, back, legs, shoulders, arms)
        SplitType.PHUL -> listOf(powerUpper, powerLower, hypertrophyUpper, hypertrophyLower)
    }

    private companion object {
        const val MAX_EXERCISES = 8

        val fullBodyA = SessionBlueprint(
            letter = 'A',
            title = "Corpo todo A",
            subtitle = "Agachamento · Peito · Costas",
            focusMuscles = listOf(MuscleGroup.LEGS, MuscleGroup.CHEST, MuscleGroup.BACK),
            exerciseIds = listOf(
                "agachamento", "supino_reto", "remada_curvada",
                "desenvolvimento_militar", "rosca_direta", "triceps_pulley", "prancha"
            )
        )
        val fullBodyB = SessionBlueprint(
            letter = 'B',
            title = "Corpo todo B",
            subtitle = "Terra · Inclinado · Puxada",
            focusMuscles = listOf(MuscleGroup.BACK, MuscleGroup.CHEST, MuscleGroup.LEGS),
            exerciseIds = listOf(
                "levantamento_terra", "supino_inclinado", "barra_fixa",
                "elevacao_lateral", "afundo", "triceps_testa", "elevacao_pernas"
            )
        )
        val fullBodyC = SessionBlueprint(
            letter = 'C',
            title = "Corpo todo C",
            subtitle = "Leg press · Ombros · Remada",
            focusMuscles = listOf(MuscleGroup.LEGS, MuscleGroup.SHOULDERS, MuscleGroup.BACK),
            exerciseIds = listOf(
                "leg_press", "desenvolvimento_halteres", "remada_baixa",
                "hip_thrust", "rosca_martelo", "paralelas_peito", "panturrilha_em_pe"
            )
        )
        val upper = SessionBlueprint(
            letter = 'A',
            title = "Superiores",
            subtitle = "Peito · Costas · Ombros · Braços",
            focusMuscles = listOf(
                MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS,
                MuscleGroup.BICEPS, MuscleGroup.TRICEPS
            ),
            exerciseIds = listOf(
                "supino_reto", "supino_inclinado", "remada_curvada", "puxada_frente",
                "desenvolvimento_militar", "elevacao_lateral", "rosca_direta", "triceps_pulley"
            )
        )
        val lower = SessionBlueprint(
            letter = 'B',
            title = "Inferiores",
            subtitle = "Quadríceps · Posterior · Glúteo · Core",
            focusMuscles = listOf(MuscleGroup.LEGS, MuscleGroup.CALVES, MuscleGroup.CORE),
            exerciseIds = listOf(
                "agachamento", "stiff", "leg_press", "afundo",
                "mesa_flexora", "panturrilha_em_pe", "elevacao_pernas"
            )
        )
        val push = SessionBlueprint(
            letter = 'A',
            title = "Push",
            subtitle = "Peito · Ombros · Tríceps",
            focusMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
            exerciseIds = listOf(
                "supino_reto", "supino_inclinado", "crucifixo", "desenvolvimento_militar",
                "triceps_pulley", "triceps_testa"
            )
        )
        val pull = SessionBlueprint(
            letter = 'B',
            title = "Pull",
            subtitle = "Costas · Bíceps · Posterior de ombro",
            focusMuscles = listOf(MuscleGroup.BACK, MuscleGroup.BICEPS, MuscleGroup.SHOULDERS),
            exerciseIds = listOf(
                "levantamento_terra", "barra_fixa", "remada_curvada",
                "remada_baixa", "face_pull", "rosca_direta", "rosca_martelo"
            )
        )
        val legs = SessionBlueprint(
            letter = 'C',
            title = "Pernas",
            subtitle = "Quadríceps · Posterior · Glúteo · Panturrilha",
            focusMuscles = listOf(MuscleGroup.LEGS, MuscleGroup.CALVES, MuscleGroup.CORE),
            exerciseIds = listOf(
                "agachamento", "leg_press", "stiff", "afundo",
                "cadeira_extensora", "mesa_flexora", "panturrilha_em_pe"
            )
        )
        val chestTri = SessionBlueprint(
            letter = 'A',
            title = "Peito e tríceps",
            subtitle = "Press + isoladores de tríceps",
            focusMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            exerciseIds = listOf(
                "supino_reto", "supino_inclinado", "crucifixo", "crossover",
                "triceps_pulley", "triceps_testa"
            )
        )
        val backBi = SessionBlueprint(
            letter = 'B',
            title = "Costas e bíceps",
            subtitle = "Verticais, horizontais e roscas",
            focusMuscles = listOf(MuscleGroup.BACK, MuscleGroup.BICEPS),
            exerciseIds = listOf(
                "puxada_frente", "remada_curvada", "remada_baixa",
                "face_pull", "rosca_direta", "rosca_martelo"
            )
        )
        val shouldersArms = SessionBlueprint(
            letter = 'D',
            title = "Ombros e braços",
            subtitle = "Deltoides + bíceps + tríceps",
            focusMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BICEPS, MuscleGroup.TRICEPS),
            exerciseIds = listOf(
                "desenvolvimento_halteres", "elevacao_lateral", "crucifixo_inverso",
                "rosca_scott", "triceps_frances"
            )
        )
        val chest = SessionBlueprint(
            letter = 'A',
            title = "Peito",
            subtitle = "Press + abertura",
            focusMuscles = listOf(MuscleGroup.CHEST),
            exerciseIds = listOf(
                "supino_reto", "supino_inclinado", "crucifixo", "crossover", "flexao"
            )
        )
        val back = SessionBlueprint(
            letter = 'B',
            title = "Costas",
            subtitle = "Largura + espessura",
            focusMuscles = listOf(MuscleGroup.BACK),
            exerciseIds = listOf(
                "barra_fixa", "puxada_frente", "remada_curvada", "remada_baixa", "face_pull"
            )
        )
        val shoulders = SessionBlueprint(
            letter = 'D',
            title = "Ombros",
            subtitle = "Anterior, lateral e posterior",
            focusMuscles = listOf(MuscleGroup.SHOULDERS),
            exerciseIds = listOf(
                "desenvolvimento_militar", "elevacao_lateral", "elevacao_frontal",
                "crucifixo_inverso", "face_pull"
            )
        )
        val arms = SessionBlueprint(
            letter = 'E',
            title = "Braços",
            subtitle = "Bíceps e tríceps",
            focusMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.TRICEPS),
            exerciseIds = listOf(
                "rosca_direta", "rosca_martelo", "rosca_scott",
                "triceps_pulley", "triceps_testa", "supino_fechado"
            )
        )
        val powerUpper = SessionBlueprint(
            letter = 'A',
            title = "Força · superiores",
            subtitle = "Força de empurrar e puxar",
            focusMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS),
            exerciseIds = listOf(
                "supino_reto", "remada_curvada", "desenvolvimento_militar",
                "barra_fixa", "triceps_testa"
            )
        )
        val powerLower = SessionBlueprint(
            letter = 'B',
            title = "Força · inferiores",
            subtitle = "Força de agachar e puxar",
            focusMuscles = listOf(MuscleGroup.LEGS, MuscleGroup.BACK),
            exerciseIds = listOf(
                "agachamento", "stiff", "leg_press", "mesa_flexora", "panturrilha_em_pe"
            )
        )
        val hypertrophyUpper = SessionBlueprint(
            letter = 'C',
            title = "Hipertrofia · superiores",
            subtitle = "Volume de peito, costas e braços",
            focusMuscles = listOf(
                MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS,
                MuscleGroup.BICEPS, MuscleGroup.TRICEPS
            ),
            exerciseIds = listOf(
                "supino_inclinado", "crucifixo", "puxada_frente", "remada_baixa",
                "elevacao_lateral", "rosca_direta", "triceps_pulley"
            )
        )
        val hypertrophyLower = SessionBlueprint(
            letter = 'D',
            title = "Hipertrofia · inferiores",
            subtitle = "Volume de pernas e glúteo",
            focusMuscles = listOf(MuscleGroup.LEGS, MuscleGroup.CALVES),
            exerciseIds = listOf(
                "leg_press", "afundo", "cadeira_extensora", "mesa_flexora",
                "hip_thrust", "panturrilha_em_pe"
            )
        )
    }
}
