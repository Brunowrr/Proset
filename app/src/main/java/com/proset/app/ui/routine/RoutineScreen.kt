package com.proset.app.ui.routine

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proset.app.domain.catalog.CardioPlanner
import com.proset.app.domain.learning.WorkoutClock
import com.proset.app.domain.model.MovementKind
import com.proset.app.ui.components.CardioGlyph
import com.proset.app.ui.components.LimeGlyph
import com.proset.app.ui.components.sessionIcon
import com.proset.app.ui.theme.VoltLime

@Composable
fun RoutineRoute(viewModel: RoutineViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RoutineScreen(state)
}

@Composable
fun RoutineScreen(state: RoutineUiState) {
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text("ROTINA", style = MaterialTheme.typography.labelLarge, color = VoltLime)
        Text(
            if (state.hasConfig) state.splitLabel else "Sua divisão",
            style = if (openKey == null) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (state.hasConfig) VoltLime else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (openKey == null) {
            if (state.hasConfig) {
                Text(
                    state.summary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (state.detail.isNotBlank()) {
                    Text(
                        state.detail,
                        color = VoltLime,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.days.forEach { day ->
                val open = openKey == day.dayLabel
                val compact = openKey != null && !open
                DayCard(
                    day = day,
                    open = open,
                    compact = compact,
                    modifier = when {
                        openKey == null -> Modifier.weight(1f).fillMaxWidth()
                        open -> Modifier.weight(1f).fillMaxWidth()
                        else -> Modifier.fillMaxWidth().height(52.dp)
                    },
                    onToggle = { openKey = if (open) null else day.dayLabel }
                )
            }
        }
    }
}

@Composable
private fun DayCard(
    day: RoutineDayUi,
    open: Boolean,
    compact: Boolean,
    modifier: Modifier,
    onToggle: () -> Unit
) {
    val chevron by animateFloatAsState(if (open) 180f else 0f, label = "chev")
    Card(
        shape = RoundedCornerShape(if (compact) 16.dp else 22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (open) VoltLime.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        modifier = modifier.clickable(onClick = onToggle)
    ) {
        Column(Modifier.padding(if (compact) 8.dp else 12.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val cardioEx = day.session.exercises.find { it.definition.kind == MovementKind.CARDIO }
                val cardioOnly = cardioEx != null && day.session.exercises.all { it.definition.kind == MovementKind.CARDIO }
                if (cardioOnly && cardioEx != null) {
                    CardioGlyph(
                        style = CardioPlanner.Style.fromExerciseId(cardioEx.definition.id),
                        small = true,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                } else {
                    LimeGlyph(
                        icon = sessionIcon(day.session.title, day.session.letter),
                        contentDescription = day.session.title,
                        small = true,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        day.dayLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = VoltLime,
                        maxLines = 1
                    )
                    Text(
                        if (cardioOnly) "Aeróbico · ${CardioPlanner.Style.fromExerciseId(cardioEx!!.definition.id).label}"
                        else "Treino ${day.session.letter} · ${day.session.title}",
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compact) {
                        Text(
                            buildString {
                                if (day.shifted) append("Esta semana · ")
                                append("${day.session.exercises.size} ex · ${day.session.exercises.sumOf { it.sets }} séries")
                                if (day.durationLabel.isNotBlank()) append(" · ${day.durationLabel}")
                            },
                            color = if (day.shifted) VoltLime else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text("▾", color = VoltLime, modifier = Modifier.rotate(chevron))
            }
            if (open) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 4.dp)) {
                    day.session.exercises.forEachIndexed { index, exercise ->
                        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${index + 1}. ${exercise.definition.name}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (exercise.definition.kind == MovementKind.CARDIO)
                                        "${exercise.definition.muscleGroup.label} · ${exercise.reps}"
                                    else
                                        "${exercise.definition.muscleGroup.label} · ${exercise.sets}×${exercise.reps} · descanso ${WorkoutClock.formatRest(exercise.restSeconds)}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (exercise.technique != null) {
                                    Text(exercise.technique.label, color = VoltLime, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
