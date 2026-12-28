package com.proset.app.domain.catalog

import com.proset.app.domain.model.ExperienceLevel
import com.proset.app.domain.model.RoutineConfig
import com.proset.app.domain.model.SessionLength
import com.proset.app.domain.model.SleepBand
import com.proset.app.domain.model.TrainingFocus
import com.proset.app.domain.screening.ProgramIntelligence
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil

/**
 * Ficha travada no prazo do perfil. Dá para desligar no cadastro ou em Configuração.
 *
 * Iniciante ~2 meses no mesmo composto (aprender o padrão). Intermediário 5 semanas.
 * Avançado 4. Sono ruim, idade e sessão curta alongam. O relógio só anda em semana
 * com treino fechado — se sumir, a ficha fica. Platô (carga parada) antecipa a troca
 * dos acessórios; o composto principal permanece.
 */
object MesoCycle {

    data class LoadMark(
        val exerciseId: String,
        val epochDay: Long,
        val kg: Float
    )

    data class Snapshot(
        val block: Int,
        val weekInBlock: Int,
        val blockLength: Int,
        val weeksUntilSwap: Int,
        val paused: Boolean,
        val justSwapped: Boolean,
        val cycleDue: Boolean,
        val line: String
    ) {
        val letter: String get() = if (block == 0) "A" else "B"
    }

    enum class CycleKind { NONE, SWAPPED, OFFER }

    data class CycleAdvice(
        val kind: CycleKind,
        val headline: String,
        val body: String
    ) {
        val show: Boolean get() = kind != CycleKind.NONE
        val canAccept: Boolean get() = kind == CycleKind.OFFER
    }

    fun blockLength(config: RoutineConfig): Int {
        var weeks = when (config.experience) {
            ExperienceLevel.BEGINNER -> 8
            ExperienceLevel.INTERMEDIATE -> 5
            ExperienceLevel.ADVANCED -> 4
        }
        if (ProgramIntelligence.primaryFocus(config.effectiveGoals) == TrainingFocus.STRENGTH) weeks += 1
        when {
            config.age >= 60 -> weeks += 2
            config.age >= 50 || config.age < 18 -> weeks += 1
        }
        if (config.sleepBand == SleepBand.LOW) weeks += 1
        if (config.sessionLength == SessionLength.SHORT) weeks += 1
        if (config.sessionLength == SessionLength.LONG && config.experience == ExperienceLevel.ADVANCED) {
            weeks -= 1
        }
        return weeks.coerceIn(4, 12)
    }

    fun weeksSinceStart(config: RoutineConfig, today: LocalDate = LocalDate.now()): Int {
        val startMonday = mondayOf(config.programStartEpochDay.takeIf { it > 0L } ?: today.toEpochDay())
        val todayMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return ChronoUnit.WEEKS.between(startMonday, todayMonday).toInt().coerceAtLeast(0)
    }

    fun trainedWeeks(
        config: RoutineConfig,
        completedEpochDays: List<Long>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val startMonday = mondayOf(config.programStartEpochDay.takeIf { it > 0L } ?: today.toEpochDay()).toEpochDay()
        val todayMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
        return completedEpochDays
            .map { mondayOf(it).toEpochDay() }
            .distinct()
            .count { it in startMonday until todayMonday }
    }

    fun stalled(
        config: RoutineConfig,
        marks: List<LoadMark>,
        trainedWeeks: Int,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        if (config.experience == ExperienceLevel.BEGINNER) return false
        val len = blockLength(config)
        val weeks = trainedWeeks.coerceAtLeast(0)
        val pos = weeks % len
        if (pos == 0) return false
        val blockStart = mondayOf(config.programStartEpochDay.takeIf { it > 0L } ?: today.toEpochDay())
            .plusWeeks(((weeks / len) * len).toLong())
            .toEpochDay()
        val inBlock = marks.filter { it.epochDay >= blockStart }
        val series = inBlock.groupBy { it.exerciseId }.filter { it.value.size >= 3 }
        if (series.size < 2) return false
        val stuck = series.count { (_, pts) ->
            val ordered = pts.sortedBy { it.epochDay }
            ordered.last().kg <= ordered.first().kg * 1.02f
        }
        return stuck >= 2
    }

    fun applyClock(config: RoutineConfig, trainedWeeks: Int, stalled: Boolean, hasSessions: Boolean): RoutineConfig =
        config.copy(
            trainedBlockWeeks = effectiveWeeks(config, trainedWeeks, stalled),
            fichaHasSessions = hasSessions
        )

    fun clockFromHistory(
        config: RoutineConfig,
        completedEpochDays: List<Long>,
        marks: List<LoadMark>,
        today: LocalDate = LocalDate.now()
    ): RoutineConfig {
        val trained = trainedWeeks(config, completedEpochDays, today)
        return applyClock(
            config,
            trained,
            stalled(config, marks, trained, today),
            hasSessions = completedEpochDays.isNotEmpty()
        )
    }

    fun clockWeeks(config: RoutineConfig, today: LocalDate = LocalDate.now()): Int =
        config.trainedBlockWeeks ?: weeksSinceStart(config, today)

    fun liveBlockIndex(config: RoutineConfig, today: LocalDate = LocalDate.now()): Int {
        val len = blockLength(config)
        return (clockWeeks(config, today) / len) % 2
    }

    fun blockIndex(config: RoutineConfig, today: LocalDate = LocalDate.now()): Int {
        if (!config.autoFichaSwap) return config.fichaLockedBlock.coerceIn(0, 1)
        return liveBlockIndex(config, today)
    }

    fun snapshot(config: RoutineConfig, today: LocalDate = LocalDate.now()): Snapshot {
        val len = blockLength(config)
        val calendar = weeksSinceStart(config, today)
        val weeks = clockWeeks(config, today)
        val block = blockIndex(config, today)
        val weekIn = (weeks % len) + 1
        val until = len - (weeks % len)
        val letter = if (block == 0) "A" else "B"
        val paused = config.autoFichaSwap && config.fichaHasSessions == false && calendar > 0
        val live = liveBlockIndex(config, today)
        val justSwapped = config.autoFichaSwap && weekIn == 1 && weeks >= len
        val cycleDue = !config.autoFichaSwap && weeks >= len && live != config.fichaLockedBlock.coerceIn(0, 1)
        val line = when {
            cycleDue ->
                "Ficha $letter no prazo. Pode mudar o ciclo agora: compostos ficam, acessórios e séries mudam com a sua evolução."
            !config.autoFichaSwap ->
                "Ficha $letter fixa. Séries e modo ainda acompanham o bloco. No prazo eu te peço para mudar o ciclo."
            paused ->
                "Ficha $letter travada · $len semanas de treino neste bloco. O prazo não corre no calendário: só conta semana que você fechou."
            weeks == 0 ->
                "Ficha $letter · $len semanas neste bloco, no prazo do seu perfil. Compostos ficam. Séries e modo mudam semana a semana."
            justSwapped || until <= 1 && weekIn == 1 ->
                "Ficha $letter nova · treino trocado de acordo com a sua evolução. Compostos iguais, acessórios e séries novos."
            until <= 1 ->
                "Ficha $letter · troca na semana que vem: novos acessórios, mesmo composto principal."
            else ->
                "Ficha $letter · semana $weekIn de $len. Mesma ficha, volume e modo diferentes. Troca de ciclo em $until semanas de treino."
        }
        return Snapshot(
            block = block,
            weekInBlock = weekIn,
            blockLength = len,
            weeksUntilSwap = until,
            paused = paused,
            justSwapped = justSwapped,
            cycleDue = cycleDue,
            line = line
        )
    }

    fun line(config: RoutineConfig, today: LocalDate = LocalDate.now()): String =
        snapshot(config, today).line

    fun chip(config: RoutineConfig, today: LocalDate = LocalDate.now()): String {
        val snap = snapshot(config, today)
        return when {
            !config.autoFichaSwap && snap.cycleDue -> "Ficha ${snap.letter} · mudar ciclo"
            !config.autoFichaSwap -> "Ficha ${snap.letter} · fixa"
            snap.paused -> "Ficha ${snap.letter} · no prazo"
            snap.justSwapped -> "Ficha ${snap.letter} · nova variação"
            snap.weeksUntilSwap <= 1 && snap.weekInBlock > 1 -> "Ficha ${snap.letter} · troca na próxima"
            snap.weekInBlock == 1 && snap.weeksUntilSwap == snap.blockLength ->
                "Ficha ${snap.letter} · ${snap.blockLength} sem"
            else -> "Ficha ${snap.letter} · sem ${snap.weekInBlock}/${snap.blockLength}"
        }
    }

    fun advise(
        config: RoutineConfig,
        today: LocalDate = LocalDate.now(),
        snoozedWeekStart: Long? = null,
        seenSwapBlock: Int? = null
    ): CycleAdvice {
        val snap = snapshot(config, today)
        val thisWeek = mondayOf(today.toEpochDay()).toEpochDay()
        if (config.autoFichaSwap && snap.justSwapped && seenSwapBlock != snap.block) {
            return CycleAdvice(
                kind = CycleKind.SWAPPED,
                headline = "Treino trocado de acordo com a sua evolução",
                body = "Compostos principais iguais. Acessórios, séries e modo novos neste ciclo."
            )
        }
        if (snap.cycleDue && snoozedWeekStart != thisWeek) {
            val next = if (snap.letter == "A") "B" else "A"
            return CycleAdvice(
                kind = CycleKind.OFFER,
                headline = "Mudar ciclo agora?",
                body = "O prazo da ficha ${snap.letter} fechou. Manual: você confirma. Automático (em Configuração) troca sozinho. Compostos ficam; ciclo $next muda acessórios e séries."
            )
        }
        return CycleAdvice(CycleKind.NONE, "", "")
    }

    fun swapNote(config: RoutineConfig, today: LocalDate = LocalDate.now()): String? =
        advise(config, today).takeIf { it.show }?.let { "${it.headline}. ${it.body}" }

    private fun effectiveWeeks(config: RoutineConfig, trained: Int, stalled: Boolean): Int {
        var weeks = trained.coerceAtLeast(0)
        val len = blockLength(config)
        val pos = weeks % len
        val early = ceil(len * 0.75).toInt()
        if (stalled && config.experience != ExperienceLevel.BEGINNER && pos in 1 until len && pos >= early) {
            weeks += len - pos
        }
        return weeks
    }

    private fun mondayOf(epochDay: Long): LocalDate =
        LocalDate.ofEpochDay(epochDay).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
