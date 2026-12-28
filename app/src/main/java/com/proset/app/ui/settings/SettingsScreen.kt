package com.proset.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.proset.app.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proset.app.domain.nutrition.WaterGoal
import com.proset.app.domain.screening.ScreeningEngine
import com.proset.app.ui.theme.Ink
import com.proset.app.ui.theme.VoltLime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onAdjust: () -> Unit,
    onReset: () -> Unit
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val notice by viewModel.backupNotice.collectAsStateWithLifecycle()
    val config = ui.config
    val context = LocalContext.current
    val notify = rememberNotificationPermission()
    var waterOpen by remember { mutableStateOf(false) }
    var timeOpen by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf(false) }
    var customGlass by remember { mutableStateOf(ui.waterGlassMl.toString()) }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importBackup(context, uri)
    }
    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("CONTA", style = MaterialTheme.typography.labelLarge, color = VoltLime)
        Text("Ajustes", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.proset_logo),
                    contentDescription = "ProSet",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(config?.bodyProfile?.label ?: "ProSet", style = MaterialTheme.typography.titleMedium)
                    Text(config?.splitType?.label ?: "Staff de treino e nutrição", color = VoltLime)
                    if (config != null) {
                        Text(
                            "${config.experience.label} · ${config.cardioPreference.label}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        if (config != null) {
            val screening = ScreeningEngine.evaluate(config)
            val restrict = buildList {
                if (config.adaptedGroups.isNotEmpty()) {
                    add(config.adaptedGroups.joinToString(" · ") { "${it.label} adaptar" })
                }
                add(
                    if (config.avoidedGroups.isEmpty()) "Nenhuma"
                    else config.avoidedGroups.joinToString(" · ") { "${it.label} evitar" }
                )
            }.joinToString(" · ")
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                FactChip("Objetivo", config.effectiveGoals.joinToString(" + ") { it.label.substringBefore(" / ") }, Modifier.weight(1f))
                FactChip("Medidas", "${config.age} · ${formatNum(config.weightKg)} kg · ${formatNum(config.heightCm)} cm", Modifier.weight(1f))
                FactChip("IMC", "${screening.bmi} · ${screening.bmiClass}", Modifier.weight(1f))
                if (config.nutritionEnabled) {
                    FactChip("Meta", "${screening.calories} kcal · ${screening.proteinG}g P", Modifier.weight(1f))
                }
                FactChip("TMB / TDEE", "${screening.bmr} / ${screening.tdee}", Modifier.weight(1f))
                FactChip("Cuidado", restrict, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Text("TREINO", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                PrefTile(
                    icon = Icons.Outlined.Timer,
                    title = "Descanso",
                    sub = if (config.autoRestEnabled) "Timer sozinho" else "Manual",
                    on = config.autoRestEnabled,
                    onClick = { viewModel.setAutoRest(!config.autoRestEnabled) },
                    modifier = Modifier.weight(1f)
                )
                PrefTile(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Ficha",
                    sub = if (config.autoFichaSwap) "Troca sozinha" else "No prazo eu peço",
                    on = config.autoFichaSwap,
                    onClick = { viewModel.setAutoFichaSwap(!config.autoFichaSwap) },
                    modifier = Modifier.weight(1f)
                )
                PrefTile(
                    icon = Icons.Outlined.Sensors,
                    title = "Sensor",
                    sub = if (ui.proximity) "Peito perto" else "Desligado",
                    on = ui.proximity,
                    onClick = { viewModel.setProximity(!ui.proximity) },
                    modifier = Modifier.weight(1f)
                )
                PrefTile(
                    icon = Icons.Outlined.ThumbUp,
                    title = "Como foi",
                    sub = if (ui.askFeel) "No movimento" else "Desligado",
                    on = ui.askFeel,
                    onClick = { viewModel.setAskFeel(!ui.askFeel) },
                    modifier = Modifier.weight(1f)
                )
                PrefTile(
                    icon = Icons.Outlined.FitnessCenter,
                    title = "Treino",
                    sub = if (ui.workoutReminder) ui.workoutRemindLabel else "Sem aviso",
                    on = ui.workoutReminder,
                    onClick = { notify.set(!ui.workoutReminder, viewModel::setWorkoutReminder) },
                    onDoubleClick = { if (ui.workoutReminder) timeOpen = true },
                    modifier = Modifier.weight(1f)
                )
                PrefTile(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Alerta",
                    sub = if (ui.restAlert) "Na bolsa" else "Só na tela",
                    on = ui.restAlert,
                    onClick = { notify.set(!ui.restAlert, viewModel::setRestAlert) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("COMIDA", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                PrefTile(
                    icon = Icons.Outlined.Restaurant,
                    title = "Nutrição",
                    sub = if (config?.nutritionEnabled != false) "Cardápio ligado" else "Só treino",
                    on = config?.nutritionEnabled != false,
                    onClick = { viewModel.setNutrition(config?.nutritionEnabled == false) },
                    modifier = Modifier.weight(1f)
                )
                PrefTile(
                    icon = Icons.Outlined.WaterDrop,
                    title = "Água",
                    sub = if (ui.waterReminder) "+${ui.waterGlassMl} ml" else "Sem aviso",
                    on = ui.waterReminder,
                    onClick = { notify.set(!ui.waterReminder, viewModel::setWaterReminder) },
                    onDoubleClick = {
                        customGlass = ui.waterGlassMl.toString()
                        waterOpen = true
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("SOM E TELA", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                PrefTile(
                    icon = Icons.Outlined.RecordVoiceOver,
                    title = "Voz",
                    sub = if (ui.voiceCoach) "Fala o próximo" else "Desligada",
                    on = ui.voiceCoach,
                    onClick = { viewModel.setVoiceCoach(!ui.voiceCoach) },
                    modifier = Modifier.weight(1f)
                )
                PrefTile(
                    icon = Icons.Outlined.DarkMode,
                    title = "OLED",
                    sub = if (ui.oledBlack) "Preto + cards" else "Tinta",
                    on = ui.oledBlack,
                    onClick = { viewModel.setOledBlack(!ui.oledBlack) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("Som do descanso", style = MaterialTheme.typography.titleMedium, color = VoltLime)
            Text(
                "Toque para ouvir.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 4
            ) {
                listOf(
                    SoundChoice("spark", "Faísca", Icons.Outlined.AutoAwesome),
                    SoundChoice("chime", "Sino", Icons.Outlined.Notifications),
                    SoundChoice("pulse", "Batida", Icons.Outlined.GraphicEq),
                    SoundChoice("off", "Mudo", Icons.Outlined.VolumeOff)
                ).forEach { choice ->
                    SoundTile(
                        title = choice.title,
                        icon = choice.icon,
                        on = ui.sound == choice.id,
                        onClick = { viewModel.setSound(choice.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onAdjust,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Ajustar programa")
        }
        Text(
            "Homem ou mulher já está gravado. Você só muda objetivo, dias, restrições e descanso.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
        )
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("APARELHO", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                Text("Cópia neste aparelho", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Treino, comida e cargas. Sem nuvem. Trazer uma cópia substitui tudo o que está neste aparelho — não mistura.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = { viewModel.shareBackup(context) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.IosShare, null, modifier = Modifier.size(18.dp).padding(end = 6.dp))
                    Text("Guardar cópia")
                }
                OutlinedButton(
                    onClick = { confirmImport = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.UploadFile, null, modifier = Modifier.size(18.dp).padding(end = 6.dp))
                    Text("Trazer cópia")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { viewModel.reset(onReset) },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Começar do zero")
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "ProSet 1.0 · neste aparelho. Cópia em Ajustes. Widget: treino, água e calorias. Dois toques em Água: tamanho do copo. Dois toques em Treino: hora do aviso.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (waterOpen) {
        AlertDialog(
            onDismissRequest = { waterOpen = false },
            title = { Text("Copo de água") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Quanto soma cada toque no Nutri, no widget e no aviso.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WaterGoal.GLASS_OPTIONS.forEach { ml ->
                            FilterChip(
                                selected = ui.waterGlassMl == ml,
                                onClick = {
                                    viewModel.setWaterGlass(ml)
                                    customGlass = ml.toString()
                                },
                                label = { Text("$ml ml") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VoltLime,
                                    selectedLabelColor = Color(0xFF111111)
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customGlass,
                        onValueChange = { customGlass = it.filter(Char::isDigit).take(4) },
                        label = { Text("Outro (ml)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        customGlass.toIntOrNull()?.let(viewModel::setWaterGlass)
                        waterOpen = false
                    }
                ) { Text("Pronto") }
            }
        )
    }
    if (timeOpen) {
        val slots = listOf(
            6 to 0, 7 to 0, 8 to 0, 12 to 0,
            16 to 0, 17 to 0, 17 to 30, 18 to 0, 18 to 30, 19 to 0, 20 to 0, 21 to 0
        )
        AlertDialog(
            onDismissRequest = { timeOpen = false },
            title = { Text("Hora do treino") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "O aviso pinga neste horário nos dias de treino. Dois toques no card Treino abrem aqui.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.forEach { (h, m) ->
                            val on = ui.workoutHour == h && ui.workoutMinute == m
                            FilterChip(
                                selected = on,
                                onClick = {
                                    viewModel.setWorkoutRemindAt(h, m)
                                    timeOpen = false
                                },
                                label = { Text("%02d:%02d".format(h, m)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VoltLime,
                                    selectedLabelColor = Color(0xFF111111)
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { timeOpen = false }) { Text("Fechar") }
            }
        )
    }
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("Trazer cópia") },
            text = { Text("Substitui treino, comida e cargas pelo arquivo. O que está neste aparelho some. Sem nuvem.") },
            confirmButton = {
                Button(onClick = {
                    confirmImport = false
                    openBackup.launch(arrayOf("application/json", "text/*", "*/*"))
                }) { Text("Escolher arquivo") }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) { Text("Cancelar") }
            }
        )
    }
    notice?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::ackBackupNotice,
            title = { Text("Cópia") },
            text = { Text(msg) },
            confirmButton = {
                Button(onClick = viewModel::ackBackupNotice) { Text("Ok") }
            }
        )
    }
    }
}

private data class SoundChoice(
    val id: String,
    val title: String,
    val icon: ImageVector
)

@Composable
private fun FactChip(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleSmall, maxLines = 2)
        }
    }
}

@Composable
private fun PrefTile(
    icon: ImageVector,
    title: String,
    sub: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDoubleClick: (() -> Unit)? = null
) {
    val tap = if (onDoubleClick != null) {
        Modifier.pointerInput(onClick, onDoubleClick) {
            detectTapGestures(
                onDoubleTap = { onDoubleClick() },
                onTap = { onClick() }
            )
        }
    } else {
        Modifier.clickable(onClick = onClick)
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (on) VoltLime.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        modifier = modifier
            .heightIn(min = 108.dp)
            .then(tap)
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingIcon(icon, on)
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SoundTile(
    title: String,
    icon: ImageVector,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (on) VoltLime.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 6.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SettingIcon(icon, on)
            Text(title, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SettingIcon(icon: ImageVector, on: Boolean) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) VoltLime else Color(0xFF141910))
            .border(
                1.dp,
                if (on) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (on) Ink else VoltLime,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun formatNum(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(value)
