package com.proset.app.domain.learning

import com.proset.app.data.local.entity.LoadHistoryEntity
import com.proset.app.data.local.entity.WorkoutDayEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class DeloadStatus {
    BUILDING,
    SUGGEST,
    DUE,
    ACTIVE
}

data class DeloadAdvice(
    val consecutiveWeeks: Int,
    val status: DeloadStatus,
    val headline: String,
    val body: String,
    val loadFactor: Float = 0.5f,
    val canApply: Boolean
) {
    val showBanner: Boolean
        get() = (status == DeloadStatus.SUGGEST || status == DeloadStatus.DUE) && canApply
}

/**
 * 6–8 semanas seguidas no ritmo → sugere deload (50% da carga, volume menor).
 * Sem nuvem: conta semanas com treino fechado no Room.
 */
object DeloadEngine {

    const val SUGGEST_AT = 6
    const val DUE_AT = 8
    const val LOAD_FACTOR = 0.5f

    fun advise(
        days: List<WorkoutDayEntity>,
        loads: List<LoadHistoryEntity>,
        today: LocalDate = LocalDate.now(),
        appliedWeekStart: Long? = null,
        snoozedWeekStart: Long? = null
    ): DeloadAdvice {
        val thisWeek = weekStart(today.toEpochDay())
        val completedWeeks = days.filter { it.completed }
            .map { weekStart(it.epochDay) }
            .toSortedSet()
        val streak = consecutiveHighWeeks(completedWeeks, loads, thisWeek)
        val appliedHere = appliedWeekStart == thisWeek || weekLooksLikeDeload(loads, thisWeek)
        val snoozed = snoozedWeekStart == thisWeek

        if (appliedHere) {
            return DeloadAdvice(
                consecutiveWeeks = streak.coerceAtLeast(1),
                status = DeloadStatus.ACTIVE,
                headline = "Semana de deload",
                body = "Cargas em 50%. Articulação e sistema nervoso recuperam. Semana que vem volta o ritmo.",
                loadFactor = LOAD_FACTOR,
                canApply = false
            )
        }

        val status = when {
            streak >= DUE_AT -> DeloadStatus.DUE
            streak >= SUGGEST_AT -> DeloadStatus.SUGGEST
            else -> DeloadStatus.BUILDING
        }
        val headline = when (status) {
            DeloadStatus.DUE -> "Deload agora · $streak semanas pesadas"
            DeloadStatus.SUGGEST -> "Hora de deload · $streak semanas no ritmo"
            else -> "$streak de $SUGGEST_AT–$DUE_AT semanas no ritmo"
        }
        val body = when (status) {
            DeloadStatus.DUE ->
                "Oito semanas (ou mais) com alta intensidade. Reduz 50% da carga e corta a última série. Regenera articulação e SNC — evita lesão e platô."
            DeloadStatus.SUGGEST ->
                "Seis a oito semanas seguidas no pesado. Uma semana a 50% da carga (e uma série a menos) protege o ganho."
            else ->
                "Quando chegar em $SUGGEST_AT semanas seguidas, eu te aviso para baixar 40–50% e regenerar."
        }
        return DeloadAdvice(
            consecutiveWeeks = streak,
            status = status,
            headline = headline,
            body = body,
            loadFactor = LOAD_FACTOR,
            canApply = !snoozed && (status == DeloadStatus.SUGGEST || status == DeloadStatus.DUE)
        )
    }

    private fun consecutiveHighWeeks(
        completedWeeks: Set<Long>,
        loads: List<LoadHistoryEntity>,
        thisWeek: Long
    ): Int {
        var cursor = thisWeek
        if (cursor !in completedWeeks) cursor -= 7
        var count = 0
        while (cursor in completedWeeks) {
            if (weekLooksLikeDeload(loads, cursor)) break
            count++
            cursor -= 7
        }
        return count
    }

    private fun weekLooksLikeDeload(loads: List<LoadHistoryEntity>, weekStartEpoch: Long): Boolean {
        val thisPeak = peakInWeek(loads, weekStartEpoch) ?: return false
        val prevPeak = peakInWeek(loads, weekStartEpoch - 7) ?: return false
        return prevPeak > 0f && thisPeak <= prevPeak * 0.62f
    }

    private fun peakInWeek(loads: List<LoadHistoryEntity>, weekStartEpoch: Long): Float? {
        val end = weekStartEpoch + 6
        return loads.filter { it.epochDay in weekStartEpoch..end }
            .maxOfOrNull { it.loadKg }
    }

    fun weekStart(epochDay: Long): Long =
        LocalDate.ofEpochDay(epochDay)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()
}
