package com.proset.app.domain.learning

import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.domain.catalog.ExerciseCatalog
import com.proset.app.domain.model.BodyCircumferences
import com.proset.app.domain.model.MovementKind
import com.proset.app.domain.nutrition.DietAdapt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Laudo do Painel: fita no tempo, peso, recorde, calendário do mês e 1RM nos compostos.
 * O que o aluno manda no WhatsApp para o personal — sem virar CRM de academia.
 */
object LaudoEngine {

    const val REMEASURE_DAYS = 28

    val COMPOUND_IDS = listOf(
        "supino_reto", "levantamento_terra", "agachamento", "remada_curvada",
        "desenvolvimento_militar", "leg_press", "stiff", "barra_fixa",
        "supino_inclinado", "hip_thrust", "puxada_frente"
    )

    private val loc = Locale("pt", "BR")
    private val dayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", loc)

    data class MeasureMark(
        val epochDay: Long,
        val circ: BodyCircumferences
    )

    data class TapeSeries(
        val key: String,
        val name: String,
        val fromCm: Float,
        val toCm: Float,
        val deltaCm: Float,
        val points: List<Pair<Long, Float>>
    )

    data class PersonalRecord(
        val exerciseId: String,
        val name: String,
        val loadKg: Float,
        val reps: Int?,
        val epochDay: Long,
        val dateLabel: String,
        val epleyKg: Float?
    ) {
        val line: String
            get() = buildString {
                append(fmtKg(loadKg))
                append(" kg")
                if (reps != null) append(" × $reps")
            }
    }

    data class EstimatedOneRm(
        val exerciseId: String,
        val name: String,
        val epleyKg: Float,
        val fromLabel: String,
        val dateLabel: String
    )

    enum class DayKind { EMPTY, TRAINED, REST, MISSED, OPEN, FUTURE }

    data class CalCell(
        val dayOfMonth: Int = 0,
        val epochDay: Long = 0L,
        val kind: DayKind = DayKind.EMPTY,
        val isToday: Boolean = false,
        val mark: String = ""
    )

    data class MonthBoard(
        val monthLabel: String = "",
        val headers: List<String> = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"),
        val cells: List<CalCell> = emptyList(),
        val trained: Int = 0,
        val missed: Int = 0,
        val rest: Int = 0,
        val streak: Int = 0,
        val weekVolume: Int = 0
    ) {
        val summary: String
            get() = buildString {
                append("$trained treinos no mês")
                if (missed > 0) append(" · $missed falta${if (missed == 1) "" else "s"}")
                if (streak > 0) append(" · sequência $streak")
                append(" · $weekVolume nesta semana")
            }
    }

    data class WeightCurve(
        val points: List<Pair<Long, Float>> = emptyList(),
        val fromKg: Float? = null,
        val toKg: Float? = null,
        val deltaKg: Float = 0f
    ) {
        val line: String
            get() {
                val from = fromKg ?: return if (toKg == null) "Sem registro na balança." else "Peso ${fmtKg(toKg)} kg."
                val to = toKg ?: return "Peso ${fmtKg(from)} kg."
                val d = to - from
                return when {
                    points.size < 2 || abs(d) < 0.15f -> "Peso ${fmtKg(to)} kg."
                    d > 0f -> "${fmtKg(from)} → ${fmtKg(to)} kg · +${fmtKg(d)} kg"
                    else -> "${fmtKg(from)} → ${fmtKg(to)} kg · ${fmtKg(d)} kg"
                }
            }
    }

    fun snapshots(
        log: List<MeasureMark>,
        current: BodyCircumferences,
        programStartEpochDay: Long,
        today: LocalDate = LocalDate.now()
    ): List<MeasureMark> {
        if (log.isNotEmpty()) return log.sortedBy { it.epochDay }
        if (!current.hasAny) return emptyList()
        val day = programStartEpochDay.takeIf { it > 0L } ?: today.toEpochDay()
        return listOf(MeasureMark(day, current))
    }

    fun due(
        marks: List<MeasureMark>,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        val last = marks.maxByOrNull { it.epochDay } ?: return true
        return today.toEpochDay() - last.epochDay >= REMEASURE_DAYS
    }

    fun lastMeasureLabel(marks: List<MeasureMark>): String {
        val last = marks.maxByOrNull { it.epochDay } ?: return ""
        return LocalDate.ofEpochDay(last.epochDay).format(dayFmt)
    }

    fun tapeSeries(
        marks: List<MeasureMark>,
        weighIns: List<DietAdapt.WeighIn>,
        fromEpoch: Long = Long.MIN_VALUE / 4
    ): List<TapeSeries> {
        val sites = listOf(
            "biceps" to "Bíceps",
            "triceps" to "Tríceps",
            "chest" to "Peito",
            "waist" to "Cintura",
            "legs" to "Pernas",
            "glutes" to "Glúteos"
        )
        return sites.mapNotNull { (key, name) ->
            val points = when (key) {
                "waist" -> weighIns.mapNotNull { mark ->
                    val cm = mark.waistCm?.takeIf { it in 50f..150f } ?: return@mapNotNull null
                    mark.epochDay to cm
                }
                else -> marks.mapNotNull { mark ->
                    val cm = siteCm(mark.circ, key) ?: return@mapNotNull null
                    mark.epochDay to cm
                }
            }.filter { it.first >= fromEpoch }.sortedBy { it.first }
            if (points.isEmpty()) return@mapNotNull null
            val from = points.first().second
            val to = points.last().second
            TapeSeries(
                key = key,
                name = name,
                fromCm = from,
                toCm = to,
                deltaCm = round1(to - from),
                points = points
            )
        }
    }

    fun whatGrew(series: List<TapeSeries>): String {
        val moved = series.filter { it.points.size >= 2 && abs(it.deltaCm) >= 0.4f }
        if (series.isEmpty()) return "Ainda sem fita. Bíceps, peito, cintura, perna e glúteo entram aqui."
        if (moved.isEmpty()) {
            val last = series.maxByOrNull { it.points.last().first } ?: return "Medidas estáveis."
            return if (series.all { it.points.size < 2 })
                "Primeira fita em ${legal(last.points.last().first)}. Remede daqui a 4 semanas."
            else
                "Medidas estáveis desde a última fita."
        }
        val up = moved.filter { it.deltaCm > 0f }.sortedByDescending { it.deltaCm }
        val down = moved.filter { it.deltaCm < 0f }.sortedBy { it.deltaCm }
        val bits = mutableListOf<String>()
        up.forEach { bits += "${it.name} ${fmtCm(it.fromCm)} → ${fmtCm(it.toCm)} cm" }
        down.forEach {
            bits += if (it.key == "waist")
                "Cintura ${fmtCm(it.fromCm)} → ${fmtCm(it.toCm)} cm"
            else
                "${it.name} ${fmtCm(it.deltaCm)} cm"
        }
        return bits.joinToString(". ") + "."
    }

    fun weightCurve(
        marks: List<DietAdapt.WeighIn>,
        fromEpoch: Long = Long.MIN_VALUE / 4
    ): WeightCurve {
        val points = marks.filter { it.epochDay >= fromEpoch && it.kg in 40f..220f }
            .sortedBy { it.epochDay }
            .map { it.epochDay to it.kg }
        if (points.isEmpty()) return WeightCurve()
        val from = points.first().second
        val to = points.last().second
        return WeightCurve(
            points = points,
            fromKg = from,
            toKg = to,
            deltaKg = round1(to - from)
        )
    }

    fun personalRecords(logs: List<LoadHistoryEntity>): List<PersonalRecord> {
        return logs.groupBy { it.exerciseId }.mapNotNull { (id, items) ->
            val def = ExerciseCatalog.get(id)
            if (def?.kind == MovementKind.CARDIO) return@mapNotNull null
            val best = items.mapNotNull { item ->
                if (item.loadKg <= 0f) return@mapNotNull null
                val reps = workReps(item.reps)
                val epley = reps?.let { epleyKg(item.loadKg, it) }
                val score = epley ?: item.loadKg
                RecordPick(item, reps, epley, score)
            }.maxWithOrNull(
                compareBy<RecordPick> { it.score }
                    .thenBy { it.item.loadKg }
                    .thenBy { it.reps ?: 0 }
                    .thenBy { it.item.epochDay }
            ) ?: return@mapNotNull null
            PersonalRecord(
                exerciseId = id,
                name = def?.name ?: runCatching { ExerciseCatalog.require(id).name }.getOrDefault(id),
                loadKg = best.item.loadKg,
                reps = best.reps,
                epochDay = best.item.epochDay,
                dateLabel = LocalDate.ofEpochDay(best.item.epochDay).format(dayFmt),
                epleyKg = best.epley
            )
        }.sortedByDescending { it.epleyKg ?: it.loadKg }
    }

    fun estimatedOneRms(logs: List<LoadHistoryEntity>): List<EstimatedOneRm> {
        val records = personalRecords(logs).associateBy { it.exerciseId }
        return COMPOUND_IDS.mapNotNull { id ->
            val rec = records[id] ?: return@mapNotNull null
            val reps = rec.reps ?: return@mapNotNull null
            val epley = rec.epleyKg ?: epleyKg(rec.loadKg, reps)
            EstimatedOneRm(
                exerciseId = id,
                name = rec.name,
                epleyKg = epley,
                fromLabel = rec.line,
                dateLabel = rec.dateLabel
            )
        }
    }

    fun epleyKg(loadKg: Float, reps: Int): Float {
        if (reps <= 1) return round1(loadKg)
        return round1(loadKg * (1f + reps / 30f))
    }

    fun workReps(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val t = raw.lowercase(loc)
        if ("min" in t) return null
        if (Regex("""\d+\s*s""").containsMatchIn(t)) return null
        val n = Regex("""\d+""").find(raw)?.value?.toIntOrNull() ?: return null
        return n.takeIf { it in 1..12 }
    }

    fun monthBoard(
        trainedEpochDays: Collection<Long>,
        trainingDays: Collection<DayOfWeek>,
        today: LocalDate = LocalDate.now(),
        month: YearMonth = YearMonth.from(today)
    ): MonthBoard {
        val trained = trainedEpochDays.toSet()
        val planned = trainingDays.toSet()
        val start = month.atDay(1)
        val pad = start.dayOfWeek.value - 1
        val cells = mutableListOf<CalCell>()
        repeat(pad) { cells += CalCell() }
        var trainedN = 0
        var missedN = 0
        var restN = 0
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val epoch = date.toEpochDay()
            val isToday = date == today
            val kind = when {
                date.isAfter(today) -> DayKind.FUTURE
                epoch in trained -> DayKind.TRAINED.also { trainedN++ }
                date.dayOfWeek in planned -> {
                    if (isToday) DayKind.OPEN else DayKind.MISSED.also { missedN++ }
                }
                else -> DayKind.REST.also { if (!date.isAfter(today)) restN++ }
            }
            cells += CalCell(
                dayOfMonth = day,
                epochDay = epoch,
                kind = kind,
                isToday = isToday,
                mark = when (kind) {
                    DayKind.TRAINED -> "T"
                    DayKind.MISSED -> "F"
                    DayKind.REST -> "·"
                    DayKind.OPEN -> "·"
                    else -> ""
                }
            )
        }
        while (cells.size % 7 != 0) cells += CalCell()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
        val weekEnd = weekStart + 6
        val weekVolume = trained.count { it in weekStart..weekEnd }
        val label = month.atDay(1).format(monthFmt).replaceFirstChar { it.titlecase(loc) }
        return MonthBoard(
            monthLabel = label,
            cells = cells,
            trained = trainedN,
            missed = missedN,
            rest = restN,
            streak = streak(trained, planned, today),
            weekVolume = weekVolume
        )
    }

    fun encodeMarks(marks: List<MeasureMark>): String =
        marks.sortedBy { it.epochDay }.takeLast(24).joinToString(";") { mark ->
            "${mark.epochDay}|${mark.circ.encoded()}"
        }

    fun decodeMarks(raw: String?): List<MeasureMark> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";").mapNotNull { part ->
            val split = part.split("|", limit = 2)
            if (split.isEmpty()) return@mapNotNull null
            val day = split[0].toLongOrNull() ?: return@mapNotNull null
            val circ = BodyCircumferences.decode(split.getOrNull(1))
            if (!circ.hasAny) return@mapNotNull null
            MeasureMark(day, circ)
        }
    }

    fun upsertMark(marks: List<MeasureMark>, circ: BodyCircumferences, epochDay: Long): List<MeasureMark> {
        if (!circ.hasAny) return marks
        return marks.filterNot { it.epochDay == epochDay } + MeasureMark(epochDay, circ)
    }

    fun fillCirc(previous: BodyCircumferences, next: BodyCircumferences): BodyCircumferences =
        BodyCircumferences(
            bicepsCm = next.bicepsCm ?: previous.bicepsCm,
            tricepsCm = next.tricepsCm ?: previous.tricepsCm,
            chestCm = next.chestCm ?: previous.chestCm,
            legsCm = next.legsCm ?: previous.legsCm,
            glutesCm = next.glutesCm ?: previous.glutesCm
        )

    fun fmtKg(value: Float): String =
        if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(loc, value)

    fun fmtCm(value: Float): String = fmtKg(value)

    fun weekdayShort(day: DayOfWeek): String =
        day.getDisplayName(TextStyle.SHORT, loc).replaceFirstChar { it.titlecase(loc) }

    private fun siteCm(circ: BodyCircumferences, key: String): Float? = when (key) {
        "biceps" -> circ.bicepsCm
        "triceps" -> circ.tricepsCm
        "chest" -> circ.chestCm
        "legs" -> circ.legsCm
        "glutes" -> circ.glutesCm
        else -> null
    }?.takeIf { it > 0f }

    private fun streak(
        trained: Set<Long>,
        planned: Set<DayOfWeek>,
        today: LocalDate
    ): Int {
        if (planned.isEmpty() || trained.isEmpty()) return 0
        var cursor = today
        if (cursor.dayOfWeek in planned && cursor.toEpochDay() !in trained) {
            cursor = cursor.minusDays(1)
        }
        var count = 0
        var guard = 0
        while (guard < 180) {
            guard++
            if (cursor.dayOfWeek in planned) {
                if (cursor.toEpochDay() in trained) count++ else break
            }
            cursor = cursor.minusDays(1)
        }
        return count
    }

    private fun legal(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dayFmt)

    private fun round1(value: Float): Float = (value * 10f).roundToInt() / 10f

    private data class RecordPick(
        val item: LoadHistoryEntity,
        val reps: Int?,
        val epley: Float?,
        val score: Float
    )
}
