package com.proset.app.ui.today

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proset.app.domain.screening.ProgramBrain
import com.proset.app.domain.learning.CatchUpAdvice
import com.proset.app.domain.learning.DeloadAdvice
import com.proset.app.domain.learning.DeloadStatus
import com.proset.app.domain.learning.HoldClock
import com.proset.app.domain.learning.ProximityCoach
import com.proset.app.domain.learning.WorkoutClock
import com.proset.app.domain.catalog.CardioPlanner
import com.proset.app.domain.catalog.MesoCycle
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.ui.components.CardioTile
import com.proset.app.platform.KeepScreenAwake
import com.proset.app.platform.ProximityEffect
import com.proset.app.platform.rememberHasProximity
import com.proset.app.ui.components.ExerciseDemoPlayer
import com.proset.app.ui.components.PlateCalculatorDialog
import com.proset.app.ui.components.PlateIconButton
import com.proset.app.ui.theme.VoltLime
import com.proset.app.ui.components.StampScene
import com.proset.app.ui.components.WaterAddButton

@Composable
fun TodayRoute(viewModel: TodayViewModel, onGoToSetup: () -> Unit, onGoToHistory: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayScreen(
        state = state,
        onOk = viewModel::confirmOk,
        onSkipRest = viewModel::skipRest,
        onBumpRest = viewModel::bumpRest,
        onPauseRest = viewModel::togglePauseRest,
        onExplain = viewModel::toggleExplain,
        onAutoRest = viewModel::setAutoRest,
        onLoadChange = viewModel::updateLoad,
        onPick = viewModel::pickExercise,
        onReplace = viewModel::replaceExercise,
        onReopen = viewModel::reopenWorkout,
        onApplyDeload = viewModel::applyDeload,
        onSnoozeDeload = viewModel::snoozeDeload,
        onAcceptCycle = viewModel::acceptCycle,
        onSnoozeCycle = viewModel::snoozeCycle,
        onAckCycle = viewModel::ackCycleSwap,
        onCatchUpPush = viewModel::applyCatchUpPush,
        onCatchUpMerge = viewModel::applyCatchUpMerge,
        onCatchUpDismiss = viewModel::dismissCatchUp,
        onRepCue = viewModel::cueRep,
        onFeel = viewModel::rateFeel,
        onSkipFeel = viewModel::skipFeel,
        onToggleAskFeel = { viewModel.setAskFeel(!state.askFeelEnabled) },
        onWater = viewModel::addWater,
        onGoToSetup = onGoToSetup,
        onGoToHistory = onGoToHistory
    )
}

@Composable
fun TodayScreen(
    state: TodayUiState,
    onOk: (String) -> Unit,
    onSkipRest: () -> Unit,
    onBumpRest: (Int) -> Unit,
    onPauseRest: () -> Unit,
    onExplain: () -> Unit,
    onAutoRest: (Boolean) -> Unit,
    onLoadChange: (Long, String) -> Unit,
    onPick: (Int) -> Unit,
    onReplace: (String) -> Unit,
    onReopen: () -> Unit,
    onApplyDeload: () -> Unit,
    onSnoozeDeload: () -> Unit,
    onAcceptCycle: () -> Unit = {},
    onSnoozeCycle: () -> Unit = {},
    onAckCycle: () -> Unit = {},
    onCatchUpPush: () -> Unit,
    onCatchUpMerge: () -> Unit,
    onCatchUpDismiss: () -> Unit,
    onRepCue: () -> Unit = {},
    onFeel: (com.proset.app.domain.learning.SetReaction.Feel) -> Unit = {},
    onSkipFeel: () -> Unit = {},
    onToggleAskFeel: () -> Unit = {},
    onWater: () -> Unit = {},
    onGoToSetup: () -> Unit,
    onGoToHistory: () -> Unit = {}
) {
    Box(Modifier.fillMaxSize()) {
    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = VoltLime)
        }
        state.needsSetup -> EmptyState("Eu sou o ProSet", "Me conta quem você é que eu monto o treino.", "Começar", onGoToSetup)
        state.restDay -> Box(Modifier.fillMaxSize()) {
            RestDayScene(
                dateLabel = state.dateLabel,
                nextWhen = state.nextTrainWhen,
                nextSession = state.nextTrainSession,
                nextWait = state.nextTrainWait,
                cardioLine = state.cardioWeekLine,
                recap = state.weekRecap,
                waterMl = state.waterMl,
                waterGoalMl = state.waterGoalMl,
                waterGlassMl = state.waterGlassMl,
                onWater = onWater
            )
            Column(Modifier.align(Alignment.TopCenter).padding(20.dp)) {
                CycleBanner(state.fichaCycle, onAcceptCycle, onSnoozeCycle, onAckCycle)
            }
        }
        state.feelAsk != null -> FeelAskScene(
            ask = state.feelAsk,
            onFeel = onFeel,
            onSkip = onSkipFeel,
            onDisable = onToggleAskFeel
        )
        state.workoutFinished || (state.exercises.isNotEmpty() && state.currentSet == null && state.doneCount == state.totalCount) ->
            FinishedState(state, onReopen, onGoToHistory, onWater)
        state.stampTitle != null -> StampScene(state.stampTitle, state.stampSub.orEmpty())
        state.resting -> RestOverlay(state, onSkipRest, onBumpRest, onPauseRest, onAutoRest)
        else -> SetPlayer(
            state, onOk, onExplain, onLoadChange, onPick, onReplace,
            onApplyDeload, onSnoozeDeload, onAcceptCycle, onSnoozeCycle, onAckCycle,
            onCatchUpPush, onCatchUpMerge, onCatchUpDismiss, onRepCue, onToggleAskFeel, onWater
        )
    }
    state.reactNotice?.let { note ->
        ReactToast(note, Modifier.align(Alignment.TopCenter).padding(start = 14.dp, end = 14.dp, top = 42.dp))
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetPlayer(
    state: TodayUiState,
    onOk: (String) -> Unit,
    onExplain: () -> Unit,
    onLoadChange: (Long, String) -> Unit,
    onPick: (Int) -> Unit,
    onReplace: (String) -> Unit,
    onApplyDeload: () -> Unit,
    onSnoozeDeload: () -> Unit,
    onAcceptCycle: () -> Unit,
    onSnoozeCycle: () -> Unit,
    onAckCycle: () -> Unit,
    onCatchUpPush: () -> Unit,
    onCatchUpMerge: () -> Unit,
    onCatchUpDismiss: () -> Unit,
    onRepCue: () -> Unit,
    onToggleAskFeel: () -> Unit,
    onWater: () -> Unit
) {
    val exercise = state.current ?: return
    val set = state.currentSet ?: return
    var load by remember(set.id, set.loadKg) { mutableStateOf(set.loadKg) }
    var platesOpen by remember { mutableStateOf(false) }
    var holding by remember(set.id) { mutableStateOf(false) }
    var counting by remember(set.id) { mutableStateOf(false) }
    val loadNum = load.replace(",", ".").toFloatOrNull() ?: 0f
    val hold = HoldClock.isHold(exercise.exerciseId, set.reps, exercise.muscle)
    val holdTarget = HoldClock.targetSeconds(set.reps) ?: 45
    val proxCount = state.proximityEnabled && ProximityCoach.counts(exercise.exerciseId)
    val proxHold = state.proximityEnabled && ProximityCoach.holds(exercise.exerciseId)
    val hasSensor = rememberHasProximity()
    val countTarget = ProximityCoach.targetReps(set.reps)
    val cardio = exercise.muscle == MuscleGroup.CARDIO || exercise.restSeconds == 0

    if (holding && hold) {
        HoldOverlay(
            name = exercise.name,
            setIndex = set.index,
            setCount = exercise.sets.size,
            initialTotal = holdTarget,
            waitForNear = proxHold && hasSensor,
            onDone = { onOk(load) },
            onCancel = { holding = false }
        )
        return
    }

    if (counting && proxCount) {
        ProximityCountOverlay(
            name = exercise.name,
            setIndex = set.index,
            setCount = exercise.sets.size,
            target = countTarget,
            hasSensor = hasSensor,
            onRepCue = onRepCue,
            onDone = { onOk(load) },
            onCancel = { counting = false }
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            TrainNotice(
                state = state,
                onCatchUpPush = onCatchUpPush,
                onCatchUpMerge = onCatchUpMerge,
                onCatchUpDismiss = onCatchUpDismiss,
                onApplyDeload = onApplyDeload,
                onSnoozeDeload = onSnoozeDeload,
                onAcceptCycle = onAcceptCycle,
                onSnoozeCycle = onSnoozeCycle,
                onAckCycle = onAckCycle
            )
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            state.dateLabel.uppercase(),
                            color = VoltLime,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (pendingNoticeCount(state) > 1) {
                            Box(
                                Modifier
                                    .padding(end = 8.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(VoltLime)
                            )
                        }
                        WaterAddButton(
                            done = state.waterGoalMl > 0 && state.waterMl >= state.waterGoalMl,
                            glassMl = state.waterGlassMl,
                            onAdd = onWater,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (state.askFeelEnabled) VoltLime else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(onClick = onToggleAskFeel),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.ThumbUp,
                                contentDescription = if (state.askFeelEnabled) {
                                    "Desligar pergunta de como foi"
                                } else {
                                    "Ligar pergunta de como foi"
                                },
                                tint = if (state.askFeelEnabled) Color(0xFF111111) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(VoltLime),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(state.splitLetter, color = Color(0xFF111111), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        }
                        Column(Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(state.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("${state.doneCount} de ${state.totalCount} exercícios", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    state.duration?.takeIf { it.totalSeconds > 0 && !state.workoutFinished }?.let { clock ->
                        val started = state.exercises.any { ex -> ex.sets.any { it.done } } || state.resting
                        var now by remember { mutableStateOf(LocalTime.now()) }
                        LaunchedEffect(started, state.doneCount, state.resting) {
                            now = LocalTime.now()
                            if (!started) return@LaunchedEffect
                            while (true) {
                                delay(1000)
                                now = LocalTime.now()
                            }
                        }
                        Text(
                            clock.line(started, now),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        color = VoltLime,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                    ExercisePicker(state, onPick)
                }
            }
            Spacer(Modifier.height(18.dp))
            if (cardio) {
                CardioTile(
                    style = CardioPlanner.Style.fromExerciseId(exercise.exerciseId),
                    reps = set.reps,
                    note = exercise.notes,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp)
                )
            } else {
                Text(
                    exercise.muscleLabel.uppercase() + if (exercise.equipment.isNotBlank()) " · ${exercise.equipment}" else "",
                    color = VoltLime,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        "${set.index}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        "/ ${exercise.sets.size}  ·  ${if (hold) "${holdTarget}s" else "${set.reps} reps"}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                if (exercise.notes.isNotBlank()) {
                    Text(
                        exercise.notes,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (exercise.swaps.isNotEmpty()) {
                    Text(
                        "Aparelho ocupado?",
                        color = VoltLime,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        exercise.swaps.forEach { swap ->
                            FilterChip(
                                selected = false,
                                onClick = { onReplace(swap.id) },
                                label = { Text(swap.name) }
                            )
                        }
                    }
                }
            }

            if (exercise.technique != null) {
                Text(
                    "O que é ${exercise.technique.label}?",
                    color = VoltLime,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp).clickable(onClick = onExplain)
                )
                if (state.showTechniqueInfo) {
                    Text(exercise.technique.whatIs, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                    Text(exercise.technique.instruction, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp))
                }
            }

            if (!cardio) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)) {
                    exercise.sets.forEach { item ->
                        val current = item.id == set.id
                        Box(
                            Modifier
                                .size(34.dp)
                                .border(
                                    2.dp,
                                    if (item.done || current) VoltLime else Color.Transparent,
                                    CircleShape
                                )
                                .clip(CircleShape)
                                .background(
                                    when {
                                        item.done -> VoltLime
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${item.index}",
                                color = if (item.done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                ExerciseDemoPlayer(
                    muscleGroup = exercise.muscle,
                    exerciseName = exercise.name,
                    formCues = exercise.formCues,
                    demo = exercise.demo,
                    stillUri = exercise.demo.thumbnailUrl,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                Text(exercise.notes.ifBlank { "Marque quando terminar o tempo." }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ExerciseDemoPlayer(
                    muscleGroup = exercise.muscle,
                    exerciseName = exercise.name,
                    formCues = exercise.formCues,
                    demo = exercise.demo,
                    stillUri = exercise.demo.thumbnailUrl,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            if (!cardio && !hold) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = load,
                        onValueChange = { load = it; onLoadChange(set.id, it) },
                        label = { Text("Carga (kg) — opcional") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    if (exercise.usesBar) {
                        PlateIconButton(onClick = { platesOpen = true })
                    }
                }
                if (platesOpen && exercise.usesBar) {
                    PlateCalculatorDialog(
                        totalKg = loadNum,
                        defaultBarKg = state.barKg,
                        onDismiss = { platesOpen = false }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            if (hold) {
                Button(
                    onClick = { holding = true },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (proxHold && hasSensor) "Celular no chão · começar" else "Iniciar cronômetro")
                }
                TextButton(onClick = { onOk(load) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Já fiz · marcar série")
                }
            } else if (proxCount) {
                Button(
                    onClick = { counting = true },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (hasSensor) "Contar no sensor" else "Contar na tela")
                }
                TextButton(onClick = { onOk(load) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Já fiz · marcar série")
                }
            } else {
                SlideToOk(onConfirm = { onOk(load) }, resetKey = set.id)
                TextButton(onClick = { onOk(load) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ou toque aqui")
                }
            }
            val helper = when {
                cardio -> "Marque quando terminar o tempo."
                hold && proxHold && hasSensor -> "Peito perto do celular. Eu conto os ${holdTarget}s sem você tocar."
                hold -> "Eu conto os ${holdTarget}s. Você só segura a posição."
                proxCount && hasSensor -> "Celular no chão, abaixo do peito. Cada descida bipa. Meta ${countTarget}."
                proxCount -> "Este aparelho não tem sensor. Toque para contar na tela."
                else -> null
            }
            helper?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun pendingNoticeCount(state: TodayUiState): Int {
    var n = 0
    if (state.catchUp != null) n++
    if (state.fichaCycle?.show == true) n++
    val deload = state.deload
    if (deload != null && (deload.showBanner || deload.status == DeloadStatus.ACTIVE)) n++
    return n
}

@Composable
private fun TrainNotice(
    state: TodayUiState,
    onCatchUpPush: () -> Unit,
    onCatchUpMerge: () -> Unit,
    onCatchUpDismiss: () -> Unit,
    onApplyDeload: () -> Unit,
    onSnoozeDeload: () -> Unit,
    onAcceptCycle: () -> Unit,
    onSnoozeCycle: () -> Unit,
    onAckCycle: () -> Unit
) {
    val catchUp = state.catchUp
    val cycle = state.fichaCycle
    val deload = state.deload
    when {
        catchUp != null -> {
            CatchUpCard(catchUp, onCatchUpPush, onCatchUpMerge, onCatchUpDismiss)
            Spacer(Modifier.height(12.dp))
        }
        cycle != null && cycle.show -> {
            CycleBanner(cycle, onAcceptCycle, onSnoozeCycle, onAckCycle)
            Spacer(Modifier.height(12.dp))
        }
        deload != null && (deload.showBanner || deload.status == DeloadStatus.ACTIVE) -> {
            DeloadCard(deload, onApplyDeload, onSnoozeDeload)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CatchUpCard(
    advice: CatchUpAdvice,
    onPush: () -> Unit,
    onMerge: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("SEMANA", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Text(advice.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(advice.body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (advice.canApply) {
                Button(
                    onClick = onPush,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) {
                    Text(advice.pushLabel)
                }
                if (advice.canMerge && advice.mergeLabel != null) {
                    OutlinedButton(
                        onClick = onMerge,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(advice.mergeLabel)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(advice.dismissLabel)
                }
            } else {
                Text(
                    "Você já começou o treino de hoje. Reabre se quiser que eu reorganize a semana.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(advice.dismissLabel)
                }
            }
        }
    }
}

@Composable
private fun CycleBanner(
    advice: MesoCycle.CycleAdvice?,
    onAccept: () -> Unit,
    onSnooze: () -> Unit,
    onAck: () -> Unit
) {
    if (advice == null || !advice.show) return
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("FICHA", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Text(advice.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(advice.body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (advice.canAccept) {
                Button(
                    onClick = onAccept,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) {
                    Text("Mudar ciclo")
                }
                TextButton(onClick = onSnooze, modifier = Modifier.fillMaxWidth()) {
                    Text("Agora não")
                }
            } else {
                TextButton(onClick = onAck, modifier = Modifier.fillMaxWidth()) {
                    Text("Entendi")
                }
            }
        }
    }
}

@Composable
private fun DeloadCard(
    advice: DeloadAdvice,
    onApply: () -> Unit,
    onSnooze: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("DELOAD", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Text(advice.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(advice.body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (advice.canApply) {
                Button(
                    onClick = onApply,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) {
                    Text("Aplicar 50% nas cargas de hoje")
                }
                TextButton(onClick = onSnooze, modifier = Modifier.fillMaxWidth()) {
                    Text("Agora não")
                }
            }
        }
    }
}

@Composable
private fun HoldOverlay(
    name: String,
    setIndex: Int,
    setCount: Int,
    initialTotal: Int,
    waitForNear: Boolean = false,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    var elapsed by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(initialTotal.coerceAtLeast(8)) }
    var paused by remember { mutableStateOf(waitForNear) }
    var countUp by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var near by remember { mutableStateOf(false) }
    val remaining = (total - elapsed).coerceAtLeast(0)
    val shown = if (countUp) elapsed else remaining
    val progress = if (total <= 0) 0f else elapsed / total.toFloat()
    val minutes = shown / 60
    val seconds = shown % 60
    val label = "%d:%02d".format(minutes, seconds)
    val caption = if (countUp) "$elapsed de ${total}s" else "faltam ${remaining}s"

    fun complete() {
        if (finished) return
        finished = true
        onDone()
    }

    KeepScreenAwake()
    if (waitForNear) {
        ProximityEffect(
            enabled = !finished,
            onNear = { near = true },
            onFar = { near = false }
        )
        LaunchedEffect(near) {
            if (near) paused = false
            else {
                delay(800)
                if (!near) paused = true
            }
        }
    }

    LaunchedEffect(Unit) {
        while (!finished && elapsed < total) {
            delay(1000)
            if (!paused && !finished) elapsed++
        }
        if (!finished) complete()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ISOMETRIA", color = VoltLime, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onCancel) { Text("✕") }
        }
        Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            when {
                waitForNear && paused && elapsed == 0 -> "Peito perto do celular para eu começar"
                waitForNear && paused -> "Volta na posição · eu pausei"
                else -> "Série $setIndex de $setCount · segura a posição"
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        RestRing(progress = progress.coerceIn(0f, 1f), paused = paused, label = label)
        Text(caption, color = VoltLime, modifier = Modifier.padding(top = 10.dp), fontSize = 13.sp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            FilterChip(
                selected = !countUp,
                onClick = { countUp = false },
                label = { Text("Decrescente") }
            )
            FilterChip(
                selected = countUp,
                onClick = { countUp = true },
                label = { Text("Crescente") }
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            OutlinedButton(
                onClick = { total = (total - 15).coerceAtLeast((elapsed + 5).coerceAtLeast(8)) },
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("−15 s") }
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(if (paused) MaterialTheme.colorScheme.surface else VoltLime)
                    .clickable(onClick = { paused = !paused }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (paused) "Retomar" else "Pausar",
                    color = if (paused) VoltLime else Color(0xFF111111),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
            OutlinedButton(
                onClick = { total += 15 },
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("+15 s") }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = ::complete, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) {
            Text("Terminei")
        }
        TextButton(onClick = onCancel) {
            Text("Cancelar · não marcar a série")
        }
    }
}

@Composable
private fun ProximityCountOverlay(
    name: String,
    setIndex: Int,
    setCount: Int,
    target: Int,
    hasSensor: Boolean,
    onRepCue: () -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    var count by remember { mutableIntStateOf(0) }
    var near by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var lastAt by remember { mutableStateOf(0L) }
    val flash = remember { Animatable(0f) }
    val progress = if (target <= 0) 0f else (count / target.toFloat()).coerceIn(0f, 1f)

    fun tick() {
        if (finished) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastAt < 340L) return
        lastAt = now
        count++
        if (count >= target) {
            finished = true
            onDone()
        } else {
            onRepCue()
        }
    }

    KeepScreenAwake()
    if (hasSensor) {
        ProximityEffect(
            enabled = !finished,
            onNear = {
                near = true
                armed = true
            },
            onFar = {
                near = false
                if (armed) {
                    armed = false
                    tick()
                }
            }
        )
    }
    LaunchedEffect(count) {
        if (count <= 0) return@LaunchedEffect
        flash.snapTo(0.42f)
        flash.animateTo(0f, tween(220))
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(VoltLime.copy(alpha = flash.value))
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("SENSOR", color = VoltLime, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = onCancel) { Text("✕") }
            }
            Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Série $setIndex de $setCount · meta $target",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(12.dp))
            RestRing(
                progress = progress,
                paused = !near,
                label = "$count"
            )
            Text(
                if (near) "Perto" else "Longe · sobe para contar",
                color = VoltLime,
                modifier = Modifier.padding(top = 10.dp),
                fontSize = 13.sp
            )
            Text(
                if (hasSensor) "Celular no chão, abaixo do peito. Cada descida bipa. Sem tocar."
                else "Sem sensor neste aparelho. Toque no anel para contar.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
                textAlign = TextAlign.Center,
                fontSize = 13.sp
            )
            if (!hasSensor) {
                Box(
                    Modifier
                        .padding(top = 18.dp)
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(VoltLime)
                        .clickable(onClick = ::tick),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+1", color = Color(0xFF111111), fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(onClick = { if (!finished) { finished = true; onDone() } }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) {
                Text("Terminei")
            }
            TextButton(onClick = onCancel) {
                Text("Cancelar · não marcar a série")
            }
        }
    }
}

@Composable
private fun RestOverlay(
    state: TodayUiState,
    onSkip: () -> Unit,
    onBump: (Int) -> Unit,
    onPause: () -> Unit,
    onAutoRest: (Boolean) -> Unit
) {
    val minutes = state.restLeft / 60
    val seconds = state.restLeft % 60
    val progress = if (state.restTotal <= 0) 0f else state.restLeft / state.restTotal.toFloat()
    val current = state.current
    val why = current?.let {
        ProgramBrain.restCaption(it.exerciseId, it.restSeconds, it.muscle, it.restSeconds >= 75)
    }.orEmpty()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("RECUPERAÇÃO", color = VoltLime, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onSkip) { Text("✕") }
        }
        Spacer(Modifier.height(8.dp))
        RestRing(progress = progress.coerceIn(0f, 1f), paused = state.restPaused, label = "%d:%02d".format(minutes, seconds), onSwipeSkip = onSkip)
        Text(
            "Desliza o relógio para baixo para pular.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (why.isNotBlank()) {
            Text(why, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp), fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            OutlinedButton(onClick = { onBump(-15) }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(16.dp)) { Text("−15 s") }
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(if (state.restPaused) MaterialTheme.colorScheme.surface else VoltLime)
                    .clickable(onClick = onPause),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (state.restPaused) "Retomar" else "Pausar",
                    color = if (state.restPaused) VoltLime else Color(0xFF111111),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
            OutlinedButton(onClick = { onBump(15) }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(16.dp)) { Text("+15 s") }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onSkip, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) {
            Text("Pular só esta vez")
        }
        TextButton(onClick = { onAutoRest(false); onSkip() }) {
            Text("Sem descanso no resto do treino")
        }
    }
}

@Composable
private fun RestRing(progress: Float, paused: Boolean, label: String, onSwipeSkip: () -> Unit = {}) {
    val pulse = rememberInfiniteTransition(label = "rest-glow")
    val glow by pulse.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val scale = if (paused) 1f else glow
    var pulled by remember { mutableStateOf(0f) }
    Box(
        Modifier
            .size(252.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (pulled > 70f) onSwipeSkip()
                        pulled = 0f
                    },
                    onVerticalDrag = { _, drag ->
                        pulled = (pulled + drag).coerceAtLeast(0f)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            drawCircle(
                color = VoltLime.copy(alpha = 0.16f * (if (paused) 0.45f else scale)),
                radius = r * 0.58f * scale,
                center = c
            )
            val tickR = r * 0.78f
            for (i in 0 until 48) {
                val ang = Math.toRadians(i * 7.5 - 90.0)
                val major = i % 4 == 0
                val inner = tickR - if (major) 14.dp.toPx() else 8.dp.toPx()
                val outer = tickR
                val start = Offset(c.x + (cos(ang) * inner).toFloat(), c.y + (sin(ang) * inner).toFloat())
                val end = Offset(c.x + (cos(ang) * outer).toFloat(), c.y + (sin(ang) * outer).toFloat())
                drawLine(
                    color = if (major) VoltLime.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.12f),
                    start = start,
                    end = end,
                    strokeWidth = if (major) 3f else 2f,
                    cap = StrokeCap.Round
                )
            }
            val arcR = r * 0.70f
            val topLeft = Offset(c.x - arcR, c.y - arcR)
            val arcSize = Size(arcR * 2, arcR * 2)
            drawArc(
                color = Color(0xFF1C2026),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 14f, cap = StrokeCap.Round)
            )
            drawArc(
                color = VoltLime,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 14f, cap = StrokeCap.Round)
            )
        }
        Text(label, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp, color = VoltLime)
    }
}

@Composable
private fun FinishedState(
    state: TodayUiState,
    onReopen: () -> Unit,
    onGoToHistory: () -> Unit,
    onWater: () -> Unit
) {
    val rec = state.recovery
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Outlined.CheckCircle, null, tint = VoltLime, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(12.dp))
            Text("Treino fechado", style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Treino ${state.splitLetter} · ${state.title}", color = VoltLime, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(
                if (state.finishedAtLabel.isNotBlank()) "Painel às ${state.finishedAtLabel}." else "Foi para o Painel.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
                textAlign = TextAlign.Center
            )
            rec?.let {
                Text(
                    "${it.hoursLabel} · ${it.nextLabel}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Button(onClick = onGoToHistory, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) {
                Text("Ver no Painel")
            }
            TextButton(onClick = onReopen, modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
                Text("Errei · reabrir o treino", color = VoltLime)
            }
        }
    }
        WaterAddButton(
            done = state.waterGoalMl > 0 && state.waterMl >= state.waterGoalMl,
            glassMl = state.waterGlassMl,
            onAdd = onWater,
            modifier = Modifier.align(Alignment.TopEnd).padding(20.dp)
        )
    }
}

@Composable
private fun RestDayScene(
    dateLabel: String,
    nextWhen: String,
    nextSession: String,
    nextWait: String,
    cardioLine: String,
    recap: com.proset.app.domain.learning.WeekStaff.Recap? = null,
    waterMl: Int = 0,
    waterGoalMl: Int = 2500,
    waterGlassMl: Int = 250,
    onWater: () -> Unit = {}
) {
    val pulse = rememberInfiniteTransition(label = "rest")
    val ring = pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring"
    )
    val ringA = pulse.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringA"
    )
    val ring2 = pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(1150)
        ),
        label = "ring2"
    )
    val ring2A = pulse.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(1150)
        ),
        label = "ring2A"
    )
    val blink = pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blink"
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            WaterAddButton(
                done = waterGoalMl > 0 && waterMl >= waterGoalMl,
                glassMl = waterGlassMl,
                onAdd = onWater
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = ring.value
                        scaleY = ring.value
                        alpha = ringA.value
                    }
                    .border(2.dp, VoltLime, CircleShape)
            )
            Box(
                Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = ring2.value
                        scaleY = ring2.value
                        alpha = ring2A.value
                    }
                    .border(2.dp, VoltLime, CircleShape)
            )
            Row(
                Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, VoltLime.copy(alpha = 0.35f), CircleShape),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(width = 8.dp, height = 24.dp).clip(RoundedCornerShape(2.dp)).background(VoltLime))
                Spacer(Modifier.size(8.dp))
                Box(Modifier.size(width = 8.dp, height = 24.dp).clip(RoundedCornerShape(2.dp)).background(VoltLime))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(VoltLime.copy(alpha = 0.08f))
                .border(1.dp, VoltLime.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .graphicsLayer { alpha = blink.value }
                    .clip(CircleShape)
                    .background(VoltLime)
            )
            Text(
                "SISTEMA",
                color = VoltLime,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 1.5.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            dateLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Text("Folga", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold)
        Text(
            "Hoje não tem treino.",
            color = VoltLime,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "O sistema não libera sessão hoje. Recuperação no calendário.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 18.dp)
        )
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("PRÓXIMO CHAMADO", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                if (nextWhen.isNotBlank()) {
                    Text(nextWhen, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                }
                Text(
                    nextSession.ifBlank { "Próximo dia de treino" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (nextWait.isNotBlank()) {
                    Text(nextWait, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                if (cardioLine.isNotBlank()) {
                    Text(
                        "Aeróbico da semana: $cardioLine",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        recap?.takeIf { it.show }?.let {
            Spacer(Modifier.height(12.dp))
            WeekRecapCard(it)
        }
    }
}

@Composable
private fun WeekRecapCard(recap: com.proset.app.domain.learning.WeekStaff.Recap) {
    if (!recap.show) return
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(recap.kicker, color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Text(recap.line, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (recap.sub.isNotBlank()) {
                Text(recap.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ReactToast(
    note: com.proset.app.domain.learning.SetReaction.Notice,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C16)),
        modifier = modifier.fillMaxWidth().border(1.dp, VoltLime.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text("SISTEMA", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Text(note.headline, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(note.body, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun FeelAskScene(
    ask: com.proset.app.domain.learning.SetReaction.Ask,
    onFeel: (com.proset.app.domain.learning.SetReaction.Feel) -> Unit,
    onSkip: () -> Unit,
    onDisable: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "MOVIMENTO FECHADO",
                color = VoltLime,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 1.6.sp,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(VoltLime)
                    .clickable(onClick = onDisable),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.ThumbUp,
                    contentDescription = "Desligar pergunta de como foi",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Box(
            Modifier
                .padding(top = 28.dp, bottom = 8.dp)
                .size(88.dp)
                .clip(CircleShape)
                .background(VoltLime)
                .align(Alignment.CenterHorizontally),
            contentAlignment = Alignment.Center
        ) {
            Text("✓", color = Color(0xFF111111), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            "Como foi?",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            ask.name,
            color = VoltLime,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp)
        )
        Text(
            "Isso muda a carga da próxima sessão.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        )
        listOf(
            Triple(com.proset.app.domain.learning.SetReaction.Feel.LIGHT, "Leve", "Próxima sobe um pouco"),
            Triple(com.proset.app.domain.learning.SetReaction.Feel.ON_POINT, "No ponto", "Mantém a carga"),
            Triple(com.proset.app.domain.learning.SetReaction.Feel.HEAVY, "Pesado", "Próxima alivia")
        ).forEach { (feel, title, sub) ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clickable { onFeel(feel) }
            ) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("Pular")
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String, action: String? = null, onAction: (() -> Unit)? = null, icon: Boolean = false) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
        if (icon) {
            Icon(Icons.Outlined.Bedtime, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(16.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) { Text(action) }
        }
    }
}

@Composable
private fun ExercisePicker(state: TodayUiState, onPick: (Int) -> Unit) {
    val remaining = state.exercises.mapIndexed { index, item -> index to item }.filter { !it.second.allDone }
    val listState = rememberLazyListState()
    LaunchedEffect(state.currentIndex, remaining.size) {
        val pos = remaining.indexOfFirst { it.first == state.currentIndex }.coerceAtLeast(0)
        if (remaining.isNotEmpty()) listState.animateScrollToItem(pos)
    }
    if (remaining.isEmpty()) return
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)
    ) {
        items(remaining.size) { pos ->
            val (index, item) = remaining[pos]
            val label = muralLabel(item)
            FilterChip(
                selected = index == state.currentIndex,
                onClick = { onPick(index) },
                label = {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            )
        }
    }
}

private fun muralLabel(item: ExerciseUi): String {
    if (item.muscle == MuscleGroup.CARDIO) {
        return CardioPlanner.Style.fromExerciseId(item.exerciseId).label
    }
    val parts = item.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    var out = parts.firstOrNull().orEmpty()
    for (i in 1 until parts.size) {
        val next = "$out ${parts[i]}"
        if (next.length > 16) break
        out = next
    }
    return out.ifBlank { item.name }
}

@Composable
private fun SlideToOk(onConfirm: () -> Unit, resetKey: Long) {
    val density = LocalDensity.current
    var trackWidth by remember { mutableFloatStateOf(1f) }
    var offset by remember(resetKey) { mutableFloatStateOf(0f) }
    val knobPx = with(density) { 52.dp.toPx() }
    val max = (trackWidth - knobPx - 10f).coerceAtLeast(1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .onSizeChanged { trackWidth = it.width.toFloat() }
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction = ((offset + knobPx) / trackWidth).coerceIn(0f, 1f))
                .height(62.dp)
                .background(VoltLime.copy(alpha = 0.45f))
        )
        Text(
            "Deslize para concluir a série",
            modifier = Modifier.align(Alignment.Center),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .padding(5.dp)
                .offset { IntOffset(offset.roundToInt(), 0) }
                .size(52.dp)
                .clip(CircleShape)
                .background(VoltLime)
                .pointerInput(max, resetKey) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offset / max >= 0.68f) {
                                offset = max
                                onConfirm()
                            } else {
                                offset = 0f
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            offset = (offset + dragAmount).coerceIn(0f, max)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text("OK", color = Color(0xFF111111), fontWeight = FontWeight.Black)
        }
    }
}
