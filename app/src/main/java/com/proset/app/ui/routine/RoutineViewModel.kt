package com.proset.app.ui.routine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.proset.app.data.prefs.UserPreferencesRepository
import com.proset.app.data.repository.WorkoutRepository
import com.proset.app.domain.catalog.CardioPlanner
import com.proset.app.domain.catalog.MesoCycle
import com.proset.app.domain.learning.DeloadEngine
import com.proset.app.domain.learning.WorkoutClock
import com.proset.app.domain.model.GeneratedSession
import com.proset.app.domain.model.MovementKind
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class RoutineDayUi(
    val dayLabel: String,
    val session: GeneratedSession,
    val shifted: Boolean = false,
    val durationLabel: String = ""
)

data class RoutineUiState(
    val loading: Boolean = true,
    val hasConfig: Boolean = false,
    val splitLabel: String = "",
    val focusLabel: String = "",
    val bodyLabel: String = "",
    val avoidedLabel: String = "",
    val techniques: Boolean = false,
    val summary: String = "",
    val detail: String = "",
    val days: List<RoutineDayUi> = emptyList()
)

class RoutineViewModel(
    preferences: UserPreferencesRepository,
    repository: WorkoutRepository
) : ViewModel() {

    val uiState: StateFlow<RoutineUiState> = combine(
        preferences.config,
        preferences.catchUp,
        repository.observeHistory(),
        repository.observeLoads()
    ) { config, catch, history, loads ->
        if (config == null) {
            RoutineUiState(loading = false, hasConfig = false)
        } else {
            val clocked = MesoCycle.clockFromHistory(
                config,
                history.filter { it.completed }.map { it.epochDay },
                loads.map { MesoCycle.LoadMark(it.exerciseId, it.epochDay, it.loadKg) }
            )
            val plan = repository.weeklyPlan(clocked)
            val thisWeek = DeloadEngine.weekStart(LocalDate.now().toEpochDay())
            val overrides = if (catch.weekStart == thisWeek) catch.overrides else emptyMap()
            val days = plan.sessionsByDay.entries.sortedBy { it.key.value }.map { (day, original) ->
                val letter = overrides[day]
                val session = if (letter != null && letter != original.letter && original.letter != 'F') {
                    val swapped = repository.sessionFromLetter(clocked, letter) ?: original
                    val cardio = original.exercises.find { it.definition.kind == MovementKind.CARDIO }
                    if (cardio != null && swapped.exercises.none { it.definition.kind == MovementKind.CARDIO })
                        swapped.copy(exercises = swapped.exercises + cardio)
                    else swapped
                } else original
                RoutineDayUi(
                    dayLabel = day.getDisplayName(TextStyle.FULL, Locale("pt", "BR"))
                        .replaceFirstChar { it.titlecase(Locale("pt", "BR")) },
                    session = session,
                    shifted = letter != null && letter != original.letter,
                    durationLabel = WorkoutClock.ofSession(session).totalLabel
                )
            }
            val loc = Locale("pt", "BR")
            val trainCount = days.count { day ->
                day.session.exercises.any { it.definition.kind != MovementKind.CARDIO }
            }
            val hasCardio = days.any { day ->
                day.session.exercises.any { it.definition.kind == MovementKind.CARDIO }
            }
            val cardioBits = plan.sessionsByDay.entries.sortedBy { it.key.value }.mapNotNull { (day, session) ->
                val cardio = session.exercises.find { it.definition.kind == MovementKind.CARDIO } ?: return@mapNotNull null
                val short = day.getDisplayName(TextStyle.SHORT, loc).replaceFirstChar { it.titlecase(loc) }
                val style = CardioPlanner.Style.fromExerciseId(cardio.definition.id)
                "$short ${style.label.lowercase()} ${cardio.reps}"
            }
            val summary = listOf(
                config.bodyProfile.label,
                config.focus.label,
                "$trainCount treinos" + if (hasCardio) " + aeróbico" else "",
                config.experience.label
            ).joinToString(" · ")
            val detail = buildString {
                append(MesoCycle.chip(clocked))
                if (cardioBits.isNotEmpty()) {
                    append(" · ")
                    append(cardioBits.joinToString(" · "))
                }
            }
            RoutineUiState(
                loading = false,
                hasConfig = true,
                splitLabel = config.splitType.label,
                focusLabel = config.focus.label,
                bodyLabel = config.bodyProfile.label,
                avoidedLabel = if (config.avoidedGroups.isEmpty()) "Sem restrições" else
                    config.avoidedGroups.joinToString(" · ") { "sem ${it.label.lowercase()}" },
                techniques = config.advancedTechniquesEnabled,
                summary = summary,
                detail = detail,
                days = days
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutineUiState())
}
