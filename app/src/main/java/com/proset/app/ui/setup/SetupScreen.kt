package com.proset.app.ui.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.proset.app.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proset.app.ui.settings.rememberNotificationPermission
import com.proset.app.domain.model.BodyProfile
import com.proset.app.domain.model.CardioPreference
import com.proset.app.domain.model.DayActivity
import com.proset.app.domain.model.DietStyle
import com.proset.app.domain.model.ExperienceLevel
import com.proset.app.domain.model.MuscleGroup
import com.proset.app.domain.model.SessionLength
import com.proset.app.domain.model.SleepBand
import com.proset.app.domain.model.SupplementKind
import com.proset.app.domain.model.TrainPlace
import com.proset.app.domain.model.TrainingFocus
import com.proset.app.ui.components.cardioIcon
import com.proset.app.ui.theme.VoltLime
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private val RestrictableGroups = listOf(
    MuscleGroup.SHOULDERS, MuscleGroup.LEGS, MuscleGroup.BACK,
    MuscleGroup.CHEST, MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.CORE
)

private val MainGoals = listOf(
    TrainingFocus.HYPERTROPHY,
    TrainingFocus.FAT_LOSS,
    TrainingFocus.STRENGTH,
    TrainingFocus.SPECIFIC_GROUPS
)

@Composable
fun SetupRoute(
    viewModel: SetupViewModel,
    onFinished: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notify = rememberNotificationPermission()
    SetupScreen(
        state = state,
        onBody = viewModel::setBody,
        onExperience = viewModel::setExperience,
        onToggleDay = viewModel::toggleDay,
        onToggleGoal = viewModel::toggleGoal,
        onToggleGroup = viewModel::toggleGroup,
        onCycleRestriction = viewModel::cycleRestriction,
        onAutoRest = viewModel::setAutoRest,
        onAutoFicha = viewModel::setAutoFichaSwap,
        onCardio = viewModel::setCardioPreference,
        onAge = viewModel::setAge,
        onWeight = viewModel::setWeight,
        onHeight = viewModel::setHeight,
        onMeals = viewModel::setMeals,
        onTargetWeight = viewModel::setTargetWeight,
        onDayActivity = viewModel::setDayActivity,
        onSleep = viewModel::setSleepBand,
        onSession = viewModel::setSessionLength,
        onPlace = viewModel::setTrainPlace,
        onDiet = viewModel::setDietStyle,
        onNutrition = viewModel::setNutrition,
        onToggleSupp = viewModel::toggleSupplement,
        onCirc = viewModel::setCirc,
        onNext = viewModel::next,
        onBack = viewModel::back,
        onSave = {
            viewModel.save {
                notify.set(true) { onFinished() }
            }
        },
        onCancel = onCancel
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    state: SetupUiState,
    onBody: (BodyProfile) -> Unit,
    onExperience: (ExperienceLevel) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onToggleGoal: (TrainingFocus) -> Unit,
    onToggleGroup: (MuscleGroup) -> Unit,
    onCycleRestriction: (MuscleGroup) -> Unit,
    onAutoRest: (Boolean) -> Unit,
    onAutoFicha: (Boolean) -> Unit,
    onCardio: (CardioPreference) -> Unit,
    onAge: (String) -> Unit,
    onWeight: (String) -> Unit,
    onHeight: (String) -> Unit,
    onMeals: (Int) -> Unit,
    onTargetWeight: (String) -> Unit,
    onDayActivity: (DayActivity) -> Unit,
    onSleep: (SleepBand) -> Unit,
    onSession: (SessionLength) -> Unit,
    onPlace: (TrainPlace) -> Unit,
    onDiet: (DietStyle) -> Unit,
    onNutrition: (Boolean) -> Unit,
    onToggleSupp: (SupplementKind) -> Unit,
    onCirc: (String, String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                painter = painterResource(R.drawable.proset_logo),
                contentDescription = "ProSet",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
            )
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text("PROSET", style = MaterialTheme.typography.labelLarge, color = VoltLime)
                Text(
                    if (state.identityLocked) "Ajustar o programa" else if (state.step == 0) "Staff de treino e nutrição" else "Me conta sobre você",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            if (onCancel != null) {
                TextButton(onClick = onCancel) { Text("✕") }
            }
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier.fillMaxWidth(),
            color = VoltLime
        )
        Spacer(Modifier.height(18.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (state.step) {
                0 -> {
                    Text("Eu monto o treino. Você só treina.", style = MaterialTheme.typography.titleLarge)
                    Text("Primeiro eu preciso te conhecer: corpo, rotina, comida e objetivo. Depois eu gero treino, refeições e o que vale de suplemento.")
                }
                1 -> {
                    Text("Você treina como?", style = MaterialTheme.typography.titleLarge)
                    BodyProfile.entries.forEach { SelectCard(state.body == it, it.label, it.description) { onBody(it) } }
                }
                2 -> {
                    Text("Informações", style = MaterialTheme.typography.titleLarge)
                    Text("Idade, peso e altura entram no IMC e na TMB. O peso-alvo puxa superávit ou déficit.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = state.ageText,
                        onValueChange = onAge,
                        label = { Text("Idade") },
                        suffix = { Text("anos") },
                        placeholder = { Text("28") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = state.weightText,
                            onValueChange = onWeight,
                            label = { Text("Peso") },
                            suffix = { Text("kg") },
                            placeholder = { Text("75") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.heightText,
                            onValueChange = onHeight,
                            label = { Text("Altura") },
                            suffix = { Text("cm") },
                            placeholder = { Text("175") },
                            supportingText = { Text("Pode ser 175 ou 1,75") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = state.targetWeightText,
                        onValueChange = onTargetWeight,
                        label = { Text("Peso que você quer") },
                        suffix = { Text("kg") },
                        placeholder = { Text("manter o atual") },
                        supportingText = { Text("Pode deixar vazio se for manter o atual") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Quer que eu cuide da comida também?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SelectCard(state.nutritionEnabled, "Sim, treino e comida", "Eu monto as refeições, a lista e a meta do dia.") { onNutrition(true) }
                    SelectCard(!state.nutritionEnabled, "Só treino", "Sem cardápio. A água continua no Hoje.") { onNutrition(false) }
                    if (state.nutritionEnabled) {
                        Text("Quantas refeições no dia?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4, 5).forEach { count ->
                                FilterChip(
                                    selected = state.mealCount == count,
                                    onClick = { onMeals(count) },
                                    label = { Text("$count refeições") }
                                )
                            }
                        }
                    }
                }
                3 -> when (state.lifeAsk) {
                    0 -> {
                        Text("Como é o seu dia?", style = MaterialTheme.typography.titleLarge)
                        Text("Fora da academia. Isso muda o gasto e o quanto você recupera.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        DayActivity.entries.forEach { SelectCard(state.dayActivity == it, it.label, it.description) { onDayActivity(it) } }
                    }
                    1 -> {
                        Text("Como você dorme?", style = MaterialTheme.typography.titleLarge)
                        Text("Sono curto = menos volume e mais descanso na ficha.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SleepBand.entries.forEach { SelectCard(state.sleepBand == it, it.label, it.description) { onSleep(it) } }
                    }
                    2 -> {
                        Text("Quanto tempo de treino?", style = MaterialTheme.typography.titleLarge)
                        Text("Isso define o tamanho da sessão.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SessionLength.entries.forEach { SelectCard(state.sessionLength == it, it.label, it.description) { onSession(it) } }
                    }
                    else -> {
                        Text("Onde você treina?", style = MaterialTheme.typography.titleLarge)
                        Text("Academia, casa ou os dois. Eu monto com o que você tem.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TrainPlace.entries.forEach { SelectCard(state.trainPlace == it, it.label, it.description) { onPlace(it) } }
                    }
                }
                4 -> {
                    Text("Comida e suplemento", style = MaterialTheme.typography.titleLarge)
                    Text("O cardápio e a lista seguem o que você come. Suplemento só entra se você usa ou quer usar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    DietStyle.entries.forEach { SelectCard(state.dietStyle == it, it.label, it.description) { onDiet(it) } }
                    Text("O que você já usa?", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SupplementKind.entries.forEach { kind ->
                            FilterChip(
                                selected = kind in state.supplements,
                                onClick = { onToggleSupp(kind) },
                                label = { Text(kind.label) }
                            )
                        }
                    }
                    Text("Pode não marcar nada. Comida fecha a ficha.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                5 -> {
                    Text("Medidas", style = MaterialTheme.typography.titleLarge)
                    Text("Opcional. Se você já fez avaliação, eu uso circunferências para achar o que está atrás e colocar volume extra.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CircField("Bíceps", state.bicepsCm) { onCirc("biceps", it) }
                    CircField("Tríceps", state.tricepsCm) { onCirc("triceps", it) }
                    CircField("Peito", state.chestCm) { onCirc("chest", it) }
                    CircField("Pernas", state.legsCm) { onCirc("legs", it) }
                    CircField("Glúteos", state.glutesCm) { onCirc("glutes", it) }
                    Text("Pode pular. Sem medidas, eu monto no padrão do seu biotipo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                6 -> {
                    if (state.identityLocked) {
                        Text(
                            "${state.body?.label ?: "Seu perfil"} já está gravado. Aqui você só ajusta o programa.",
                            color = VoltLime
                        )
                    }
                    Text("Qual é o objetivo?", style = MaterialTheme.typography.titleLarge)
                    Text("Pode marcar mais de um: hipertrofia + força, perda de gordura + força, e assim por diante.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MainGoals.forEach { SelectCard(it in state.goals, it.label, it.description) { onToggleGoal(it) } }
                    if (TrainingFocus.SPECIFIC_GROUPS in state.goals) {
                        Text(
                            "Marca o que quer priorizar. Abdominal entra no fim da sessão — barriga reduz com déficit e aeróbico, não com 200 abdominais.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RestrictableGroups.forEach { g ->
                                FilterChip(selected = g in state.groups, onClick = { onToggleGroup(g) }, label = { Text(g.label) })
                            }
                        }
                    }
                }
                7 -> {
                    Text("Qual é o seu nível?", style = MaterialTheme.typography.titleLarge)
                    Text("Iniciante, intermediário ou avançado. Isso define volume, descanso e técnicas. No fim você escolhe se a ficha troca sozinha ou fica fixa.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ExperienceLevel.entries.forEach { SelectCard(state.experience == it, it.label, it.description) { onExperience(it) } }
                }
                8 -> {
                    Text("Alguma região precisa de cuidado?", style = MaterialTheme.typography.titleLarge)
                    Text("Toque para ciclar: livre → adaptar (carga/pegada) → evitar. Bursite, por exemplo, dá para adaptar em vez de tirar o músculo inteiro.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RestrictableGroups.forEach { g ->
                            val label = when {
                                g in state.avoided -> "${g.label} · evitar"
                                g in state.adapted -> "${g.label} · adaptar"
                                else -> g.label
                            }
                            FilterChip(
                                selected = g in state.avoided || g in state.adapted,
                                onClick = { onCycleRestriction(g) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                9 -> {
                    Text("Quais dias você consegue treinar?", style = MaterialTheme.typography.titleLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            FilterChip(
                                selected = day in state.days,
                                onClick = { onToggleDay(day) },
                                label = { Text(day.getDisplayName(TextStyle.SHORT, Locale("pt", "BR")).replaceFirstChar { it.titlecase() }) }
                            )
                        }
                    }
                }
                10 -> when (state.prefAsk) {
                    0 -> {
                        Text("Descanso entre séries", style = MaterialTheme.typography.titleLarge)
                        Text("No automático, depois do OK eu conto o tempo, vibro e toco o alerta.")
                        SelectCard(state.autoRest, "Automático", "Eu conto o descanso e avanço sozinho.") { onAutoRest(true) }
                        SelectCard(!state.autoRest, "Manual", "Você decide quando começar a próxima série.") { onAutoRest(false) }
                    }
                    1 -> {
                        Text("Troca da ficha", style = MaterialTheme.typography.titleLarge)
                        Text("Compostos ficam. Acessórios eu troco no prazo do seu perfil — ou a ficha não muda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SelectCard(state.autoFichaSwap, "Automática", "Eu travo os compostos e troco acessórios sozinho quando o bloco fecha. Aviso na hora.") { onAutoFicha(true) }
                        SelectCard(!state.autoFichaSwap, "Ficha fixa", "No prazo eu te peço para mudar o ciclo. Compostos ficam; séries e modo ainda mudam na mesma ficha.") { onAutoFicha(false) }
                    }
                    else -> {
                        Text("Onde você faz o aeróbico", style = MaterialTheme.typography.titleLarge)
                        Text("Eu escolho os dias — não é esteira, bike ou rua todo treino. Pode cair no fim da sessão ou no sábado/domingo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        CardioPreference.entries.forEach { pref ->
                            Card(
                                onClick = { onCardio(pref) },
                                colors = CardDefaults.cardColors(containerColor = if (state.cardioPreference == pref) VoltLime.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (state.cardioPreference == pref) 8.dp else 4.dp),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = cardioIcon(pref),
                                        contentDescription = pref.label,
                                        tint = VoltLime,
                                        modifier = Modifier.size(28.dp).padding(end = 12.dp)
                                    )
                                    Column {
                                        Text(pref.label, style = MaterialTheme.typography.titleMedium)
                                        Text(pref.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.generating) {
                        CircularProgressIndicator(color = VoltLime)
                        Text("Estou cruzando dados, medidas e objetivo…")
                    } else {
                        Text("Pronto. Esse é o seu programa.", style = MaterialTheme.typography.titleLarge)
                        Text(state.coachReason, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.screening?.let { screen ->
                            Text(
                                if (state.nutritionEnabled)
                                    "TMB ${screen.bmr} · TDEE ${screen.tdee} · ${screen.weeklySetsPerMuscle} séries/semana por grupo."
                                else
                                    "${screen.weeklySetsPerMuscle} séries/semana por grupo. Sem cardápio.",
                                color = VoltLime
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack, enabled = state.canBack) { Text("Voltar") }
            Button(
                onClick = { if (state.step < state.lastStep) onNext() else onSave() },
                enabled = state.canContinue && !state.saving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Text(
                    when {
                        state.step == 0 -> "Vamos"
                        state.step == 10 && state.prefAsk >= 2 -> "Gerar meu treino"
                        state.step == 11 -> "Começar"
                        else -> "Continuar"
                    }
                )
            }
        }
        if (onCancel != null) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(52.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VoltLime),
                border = BorderStroke(1.5.dp, VoltLime)
            ) {
                Text(
                    if (state.identityLocked) "Cancelar · manter o programa atual" else "Cancelar",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun CircField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = { Text("cm") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectCard(selected: Boolean, title: String, body: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = if (selected) VoltLime.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 8.dp else 4.dp),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
