package com.proset.app.domain.learning

import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.domain.catalog.ExerciseCatalog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

data class LiftEvolution(
    val exerciseId: String,
    val name: String,
    val fromKg: Float,
    val toKg: Float,
    val deltaKg: Float,
    val points: List<Pair<Long, Float>>
)

data class OverloadPoint(
    val weekStartEpoch: Long,
    val label: String,
    val kg: Float
)

data class OverloadSeries(
    val exerciseId: String,
    val name: String,
    val startKg: Float,
    val currentKg: Float,
    val deltaKg: Float,
    val weeks: List<OverloadPoint>
)

/**
 * Staff local: aprende com cargas reais, sem API de IA.
 * Compara o primeiro e o último registro de cada exercício e gera o recado de evolução.
 */
object LearningEngine {

    private val mainLifts = listOf(
        "agachamento", "supino_reto", "puxada_frente", "levantamento_terra",
        "remada_curvada", "barra_fixa", "supino_inclinado", "desenvolvimento_militar",
        "leg_press", "stiff", "hip_thrust"
    )
    private val weekFmt = DateTimeFormatter.ofPattern("d/M")

    fun evolutions(logs: List<LoadHistoryEntity>): List<LiftEvolution> {
        return logs.groupBy { it.exerciseId }.mapNotNull { (id, items) ->
            val ordered = items.sortedWith(compareBy({ it.epochDay }, { it.id }))
            val byDay = ordered
                .groupBy { it.epochDay }
                .mapValues { (_, dayLogs) -> dayLogs.maxOf { it.loadKg } }
                .toSortedMap()
            val points = if (byDay.size >= 2) {
                byDay.entries.map { it.key to it.value }
            } else if (ordered.size >= 2 && ordered.last().loadKg > ordered.first().loadKg) {
                listOf(ordered.first().epochDay to ordered.first().loadKg, ordered.last().epochDay to ordered.last().loadKg)
            } else {
                return@mapNotNull null
            }
            val from = points.first().second
            val to = points.last().second
            val delta = ((to - from) * 10).toInt() / 10f
            if (delta <= 0f) return@mapNotNull null
            LiftEvolution(
                exerciseId = id,
                name = runCatching { ExerciseCatalog.require(id).name }.getOrDefault(id),
                fromKg = from,
                toKg = to,
                deltaKg = delta,
                points = points
            )
        }.sortedByDescending { it.deltaKg }
    }

    fun latestMarks(logs: List<LoadHistoryEntity>): List<Pair<String, Float>> {
        val evolved = evolutions(logs).map { it.exerciseId }.toSet()
        return logs.groupBy { it.exerciseId }.mapNotNull { (id, items) ->
            if (id in evolved) return@mapNotNull null
            val last = items.maxByOrNull { it.id } ?: return@mapNotNull null
            val name = runCatching { ExerciseCatalog.require(id).name }.getOrDefault(id)
            name to last.loadKg
        }.sortedBy { it.first }
    }

    fun overloadProgress(logs: List<LoadHistoryEntity>, maxWeeks: Int = 8): List<OverloadSeries> {
        val byId = logs.groupBy { it.exerciseId }
        val preferred = mainLifts.filter { it in byId.keys }
        val ids = preferred.ifEmpty { byId.keys.toList() }
        return ids.mapNotNull { id ->
            val weekly = byId[id].orEmpty()
                .groupBy { weekStart(it.epochDay) }
                .mapValues { (_, items) -> items.maxOf { it.loadKg } }
                .toSortedMap()
                .entries
                .toList()
                .takeLast(maxWeeks)
            if (weekly.isEmpty()) return@mapNotNull null
            val points = weekly.map { (week, kg) ->
                OverloadPoint(
                    weekStartEpoch = week,
                    label = LocalDate.ofEpochDay(week).format(weekFmt),
                    kg = kg
                )
            }
            val start = points.first().kg
            val current = points.last().kg
            val delta = ((current - start) * 10).toInt() / 10f
            OverloadSeries(
                exerciseId = id,
                name = runCatching { ExerciseCatalog.require(id).name }.getOrDefault(id),
                startKg = start,
                currentKg = current,
                deltaKg = delta,
                weeks = points
            )
        }.sortedWith(compareByDescending<OverloadSeries> { it.weeks.size }.thenByDescending { it.deltaKg })
    }

    fun insight(evolutions: List<LiftEvolution>, overload: List<OverloadSeries> = emptyList()): String {
        val topWeek = overload.firstOrNull { it.weeks.size >= 2 && it.deltaKg > 0f }
        if (topWeek != null) {
            val n = topWeek.weeks.size
            return "Progressão: ${topWeek.name} ${fmt(topWeek.startKg)} → ${fmt(topWeek.currentKg)} kg em $n semanas. Sobrecarga progressiva no composto."
        }
        val top = evolutions.firstOrNull()
            ?: return "Vou aprendendo com cada série que você fecha. Carga, descanso e o que você come entram na conta."
        return "Você evoluiu em ${top.name}: ${fmt(top.fromKg)} → ${fmt(top.toKg)} kg. Na próxima eu já parto de ${fmt(top.toKg)} kg."
    }

    private fun weekStart(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()


    private fun fmt(value: Float): String =
        if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(value)
}
