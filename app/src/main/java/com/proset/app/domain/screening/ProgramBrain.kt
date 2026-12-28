package com.proset.app.domain.screening

import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.catalog.GoalPlaybook
import com.proset.app.domain.learning.WorkoutClock
import com.proset.app.domain.model.ExperienceLevel
import com.proset.app.domain.model.GoalDose
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.SplitType
import com.proset.app.domain.model.TrainingFocus

/**
 * Staff local: regras de musculação, não template ABC.
 *
 * Ciência (Schoenfeld): 10–20 séries duras/semana por músculo; melhor espalhar 2x
 * do que despejar 15 séries num dia. Teto útil ~8–10 séries do mesmo músculo por sessão.
 *
 * Cariani (natural): sessão curta e intensa, 40–70 min. Intensidade > volume lixo.
 * Compostos 6–10 reps, 1–2 na reserva (RIR). Técnica antes de carga. Progressão:
 * fechou o topo da faixa, sobe o peso na próxima.
 *
 * Balestrin: 4 dias é o melhor equilíbrio para quem não é atleta. ABCD sinergista
 * (peito+tríceps, costas+bíceps) quando precisa de ênfase; senão Superiores/Inferiores 2x.
 * O músculo cresce na recuperação (~48h) — por isso A e B se intercalam.
 *
 * Arnold: prioridade no ponto fraco, pirâmide no composto principal, isolador no fim
 * para pump. Frequência 2x — o volume olímpico dele não cabe em natural.
 */
object ProgramBrain {

    data class Dose(
        val sets: Int,
        val reps: String,
        val restSeconds: Int,
        val note: String
    )

    fun decideSplit(
        dayCount: Int,
        goals: Set<TrainingFocus>,
        experience: ExperienceLevel = ExperienceLevel.INTERMEDIATE
    ): SplitType {
        val days = dayCount.coerceIn(3, 6)
        val focus = ProgramIntelligence.primaryFocus(goals)
        val beginner = experience == ExperienceLevel.BEGINNER
        if (beginner && days <= 4) return SplitType.FULL_BODY

        return when (focus) {
            TrainingFocus.STRENGTH -> when (days) {
                3 -> SplitType.FULL_BODY
                4 -> if (TrainingFocus.HYPERTROPHY in goals) SplitType.PHUL else SplitType.FULL_BODY
                else -> SplitType.ABC
            }
            TrainingFocus.FAT_LOSS -> when (days) {
                3 -> SplitType.FULL_BODY
                4 -> SplitType.AB
                else -> SplitType.ABC
            }
            TrainingFocus.SPECIFIC_GROUPS -> when (days) {
                3 -> SplitType.FULL_BODY
                4 -> SplitType.ABCD
                else -> SplitType.ABC
            }
            TrainingFocus.HYPERTROPHY -> when (days) {
                3 -> SplitType.FULL_BODY
                4 -> if (TrainingFocus.SPECIFIC_GROUPS in goals) SplitType.ABCD else SplitType.AB
                else -> SplitType.ABC
            }
        }
    }

    fun dose(
        index: Int,
        count: Int,
        compound: Boolean,
        muscle: MuscleGroup,
        config: RoutineConfig,
        lagging: Set<MuscleGroup>,
        adapted: Boolean,
        exerciseId: String = ""
    ): Dose {
        val def = ExerciseCatalog.get(exerciseId)
        val cardio = def?.kind == MovementKind.CARDIO
        val conditioning = def?.kind == MovementKind.CONDITIONING
        val beginner = config.experience == ExperienceLevel.BEGINNER
        val strength = TrainingFocus.STRENGTH in config.effectiveGoals
        val cutOnly = TrainingFocus.FAT_LOSS in config.effectiveGoals &&
            TrainingFocus.HYPERTROPHY !in config.effectiveGoals &&
            TrainingFocus.STRENGTH !in config.effectiveGoals
        val last = index == count - 1
        val primary = index == 0 && compound && !cardio
        val secondCompound = compound && index in 1..2 && !cardio
        val focus = ProgramIntelligence.primaryFocus(config.effectiveGoals)

        if (cardio || conditioning) {
            val preset = def?.doseFor(focus) ?: GoalDose(1, "20 min", 0)
            val note = def?.staffNote?.ifBlank {
                if (cutOnly) "Aeróbico fácil depois da musculação. Dá para conversar."
                else "Tempo contínuo. Não é série de hipertrofia."
            }.orEmpty()
            return Dose(preset.sets.coerceIn(1, 4), preset.reps, preset.restSeconds, note)
        }

        val preset = def?.doseFor(focus)

        var sets = when {
            beginner && primary -> 3
            beginner && compound -> 3
            beginner -> 2
            preset != null -> preset.sets
            strength && primary -> 5
            strength && compound -> 4
            strength -> 3
            cutOnly && compound -> 3
            cutOnly -> 2
            primary -> 4
            secondCompound -> 3
            last && !compound -> 2
            else -> 3
        }
        if (muscle in lagging) sets += 1
        if (muscle in config.specificGroups) sets += 1
        if (adapted) sets -= 1
        sets += ageSetDelta(config.age, primary)
        sets = sets.coerceIn(2, 5)

        val reps = when {
            beginner && compound -> "8-10"
            beginner -> "10-12"
            preset != null -> preset.reps
            strength && primary -> "4-6"
            strength && compound -> "5-8"
            strength -> "8-10"
            cutOnly && compound -> "10-12"
            cutOnly -> "12-15"
            primary -> "6-10"
            secondCompound -> "8-12"
            last && !compound -> "12-15"
            else -> "10-12"
        }

        val rest = restSeconds(
            exerciseId = exerciseId,
            compound = compound,
            muscle = muscle,
            primary = primary,
            lastIsolation = last && !compound,
            strength = strength,
            cutOnly = cutOnly,
            age = config.age
        )

        val wave = blockWave(config)
        var wavedSets = sets
        var wavedReps = reps
        val waveNote = when (wave) {
            BlockWave.BUILD -> {
                if (!beginner && last && !compound) wavedSets = (wavedSets + 1).coerceAtMost(5)
                "Semana de volume: +série no isolador. Compostos iguais."
            }
            BlockWave.PEAK -> {
                if (primary) wavedReps = tightenReps(wavedReps)
                "Semana de intensidade: mesma ficha, faixa mais pesada."
            }
            BlockWave.TAPER -> {
                if (last && !compound) wavedSets = (wavedSets - 1).coerceAtLeast(2)
                "Fecha o bloco. Sem PR. Próximo ciclo varia acessórios."
            }
            BlockWave.BASE -> ""
        }

        val note = when {
            adapted -> "Adaptado: carga menor, pegada ou amplitude mais segura. Não force a dor."
            primary && strength -> "Levantamento principal. Pirâmide de carga. 1–2 reps na reserva."
            primary -> "Principal do dia. 6–10 reps pesadas, 1–2 na reserva. Sem série de enrolação. Quando fechar o topo da faixa, sobe a carga."
            muscle in lagging -> "Volume extra: esse grupo estava atrás. Prioridade no ponto fraco."
            muscle in config.specificGroups -> "Ênfase no grupo que você marcou. Um pouco mais de volume aqui."
            last && !compound -> "Finalizador. Amplitude longa, sinta o músculo. Pode chegar mais perto da falha."
            secondCompound -> "Segundo composto. Mantém o padrão, carga um pouco abaixo do principal."
            else -> ""
        }
        val fullNote = listOf(note, waveNote).filter { it.isNotBlank() }.joinToString(" ")
        return Dose(wavedSets, wavedReps, rest, fullNote)
    }

    enum class BlockWave { BASE, BUILD, PEAK, TAPER }

    fun blockWave(config: RoutineConfig): BlockWave {
        val snap = com.proset.app.domain.catalog.MesoCycle.snapshot(config)
        val len = snap.blockLength
        val w = snap.weekInBlock
        return when {
            w >= len || (len >= 5 && w >= len - 1) -> BlockWave.TAPER
            w <= 1 -> BlockWave.BASE
            w <= (len * 0.45f).toInt().coerceAtLeast(2) -> BlockWave.BUILD
            else -> BlockWave.PEAK
        }
    }

    private fun tightenReps(reps: String): String = when (reps) {
        "6-10" -> "6-8"
        "8-12" -> "8-10"
        "10-12" -> "8-10"
        "12-15" -> "10-12"
        "8-10" -> "6-8"
        else -> reps
    }

    fun rationale(config: RoutineConfig, weeklySets: Int): String {
        val days = config.dayCount
        val who = config.bodyProfile.label.lowercase()
        val split = config.splitType.label
        val quota = GoalPlaybook.weekly(config)
        val target = weeklySets.coerceAtLeast(quota.setsPerMuscle)
        val lag = ProgramIntelligence.laggingGroups(config.circumferences, config.heightCm, config.bodyProfile)
        val lagText = if (lag.isEmpty()) {
            if (config.circumferences.hasAny) " Medidas equilibradas."
            else " Sem circunferências: montei no padrão do biotipo."
        } else {
            " Ponto fraco: ${lag.joinToString(" e ") { it.label.lowercase() }} — mais séries aí (prioridade)."
        }
        val school = when (config.splitType) {
            SplitType.FULL_BODY ->
                "Corpo todo rotativo: cada músculo 2–3x na semana. Melhor que ABC uma vez só. Volume curto, 1–2 reps na reserva, execução limpa."
            SplitType.AB ->
                "Superiores / inferiores 2x. Você vê A e B porque o músculo cresce na recuperação (~48h). Superiores num dia, pernas no outro — frequência da ciência, sessão no tamanho que o natural recupera."
            SplitType.ABCD ->
                "ABCD sinergista (peito+tríceps / costas+bíceps): ênfase de academia, 4 dias para quem não é atleta. Um grupo não se repete no dia seguinte."
            SplitType.PHUL ->
                "PHUL: força nos compostos pesados (4–6 reps), hipertrofia nos outros dois dias (8–12). Progressão: sobe carga quando fecha o topo da faixa."
            SplitType.ABC ->
                "Push/Pull/Legs em ciclo. Nos 5–6 dias o músculo volta ~2x. Compostos 4 séries, isolador 2–3 — não é 3x3 em tudo. O estímulo conta; série mole não."
            SplitType.ABCDE ->
                "Um grupo por dia. Só faz sentido com volume alto na sessão; o músculo espera uma semana. Prefiro frequência 2x quando o calendário deixa."
        }
        val food = when {
            TrainingFocus.FAT_LOSS in config.effectiveGoals &&
                (TrainingFocus.HYPERTROPHY in config.effectiveGoals || TrainingFocus.STRENGTH in config.effectiveGoals) ->
                " Comida no gasto (recomposição). Proteína ~2,2 g/kg, espalhada. Aeróbico ${quota.cardioMinutes.first}–${quota.cardioMinutes.last} min depois da musculação — o músculo fica, o LISS entra no fim."
            TrainingFocus.FAT_LOSS in config.effectiveGoals ->
                " Déficit moderado. Proteína alta para não perder músculo. Carboidrato no entorno do treino. Aeróbico ${quota.cardioMinutes.first}–${quota.cardioMinutes.last} min, ${quota.cardioSessions}x na semana — depois da musculação."
            else ->
                " Superávit leve (~10%). Proteína 1,6–2,2 g/kg. Carboidrato alimenta o treino; o total do dia vale mais que o shake na hora."
        }
        return "Para $who, $days dias: $split. $school Meta ~$target séries/semana por grupo.$lagText$food"
    }

    fun exerciseCap(experience: ExperienceLevel): Int = when (experience) {
        ExperienceLevel.BEGINNER -> 5
        ExperienceLevel.INTERMEDIATE -> 6
        ExperienceLevel.ADVANCED -> 7
    }

    fun exerciseCap(config: RoutineConfig): Int {
        val base = exerciseCap(config.experience)
        return when (config.sessionLength) {
            com.proset.app.domain.model.SessionLength.SHORT -> (base - 1).coerceAtLeast(4)
            com.proset.app.domain.model.SessionLength.LONG -> (base + 1).coerceAtMost(8)
            else -> base
        }
    }

    /**
     * Descanso por exercício, não um timer único.
     * NSCA: força 2–5 min nos compostos pesados.
     * Schoenfeld 2016: hipertrofia nos compostos rende melhor com ≥2 min.
     * Isolador de braço/ombro: fadiga local, 45–60s basta.
     * Agachamento/terra: mais demanda neural, sempre o bloco mais longo.
     */
    fun restSeconds(
        exerciseId: String,
        compound: Boolean,
        muscle: MuscleGroup,
        primary: Boolean,
        lastIsolation: Boolean,
        strength: Boolean,
        cutOnly: Boolean,
        age: Int
    ): Int {
        val def = ExerciseCatalog.get(exerciseId)
        if (def?.kind == MovementKind.CARDIO) return 0
        val axial = def?.isAxial == true || exerciseId in AXIAL
        val heavy = def?.isHeavy == true || exerciseId in HEAVY
        val small = !compound && muscle in SMALL
        val base = when {
            strength && (axial || primary) -> 180
            strength && compound -> 150
            axial -> 150
            primary -> 120
            heavy || (compound && muscle == MuscleGroup.LEGS) -> 105
            compound -> 90
            lastIsolation -> 45
            small -> 50
            cutOnly && !compound -> 45
            else -> 60
        }
        return ScreeningEngine.ageRestBump(age, base)
    }

    fun restCaption(exerciseId: String, restSeconds: Int, muscle: MuscleGroup, compound: Boolean): String {
        val time = WorkoutClock.formatRest(restSeconds)
        val why = when {
            exerciseId in AXIAL ->
                "Agachamento, terra e stiff pedem mais: sistema nervoso e fosfato de creatina voltam em ~2–3 min (NSCA)."
            compound && restSeconds >= 120 ->
                "Composto principal. Hipertrofia rende melhor com ≥2 min no pesado (Schoenfeld), não 30s de academia lotada."
            compound ->
                "Composto. 90s–2 min para a série seguinte sair redonda, sem virar cardio."
            muscle in SMALL ->
                "Isolador de grupo pequeno. 45–60s basta — a fadiga é local, não do corpo inteiro."
            else ->
                "Isolador / finalizador. Pausa curta de propósito, para o músculo ainda estar quente."
        }
        return "$time · $why"
    }

    private fun ageSetDelta(age: Int, primary: Boolean): Int = when {
        age >= 60 -> -1
        (age >= 50 || age < 18) && primary -> -1
        else -> 0
    }

    private val AXIAL = setOf("agachamento", "levantamento_terra", "stiff")
    private val HEAVY = setOf("supino_reto", "remada_curvada", "barra_fixa", "desenvolvimento_militar", "leg_press")
    private val SMALL = setOf(MuscleGroup.SHOULDERS, MuscleGroup.BICEPS, MuscleGroup.TRICEPS)
}
