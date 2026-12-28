package com.proset.app.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import android.graphics.Paint as AndroidPaint
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.proset.app.domain.learning.LaudoEngine
import com.proset.app.domain.learning.LiftEvolution
import com.proset.app.domain.learning.DeloadStatus
import com.proset.app.domain.learning.ReportKind
import com.proset.app.ui.theme.Danger
import com.proset.app.ui.theme.VoltLime

@Composable
fun HistoryRoute(viewModel: HistoryViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val exporting by viewModel.exporting.collectAsStateWithLifecycle()
    val context = LocalContext.current
    HistoryScreen(
        ui = ui,
        exporting = exporting,
        onClear = viewModel::clearHistory,
        onExport = { kind -> viewModel.exportPdf(context, kind) },
        onRange = viewModel::setRange,
        onLogMeasures = viewModel::logMeasures
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    ui: HistoryDashboardUi,
    exporting: Boolean = false,
    onClear: () -> Unit,
    onExport: (ReportKind) -> Unit = {},
    onRange: (Int) -> Unit = {},
    onLogMeasures: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> }
) {
    var panel by rememberSaveable { mutableStateOf("train") }
    val shownPanel = if (ui.nutritionEnabled) panel else "train"
    var reportKind by rememberSaveable { mutableStateOf("both") }
    var bodyOpen by rememberSaveable { mutableStateOf(false) }
    var reportPick by rememberSaveable { mutableStateOf(false) }
    var moreEvo by rememberSaveable { mutableStateOf(false) }
    var moreSessions by rememberSaveable { mutableStateOf(false) }
    var moreFood by rememberSaveable { mutableStateOf(false) }
    var calOpen by rememberSaveable { mutableStateOf(false) }
    var rmOpen by rememberSaveable { mutableStateOf(false) }
    val kind = when {
        !ui.nutritionEnabled -> ReportKind.TRAIN
        reportKind == "train" -> ReportKind.TRAIN
        reportKind == "food" -> ReportKind.FOOD
        else -> ReportKind.BOTH
    }
    val reportCta = when (kind) {
        ReportKind.TRAIN -> "Gerar PDF do treino"
        ReportKind.FOOD -> "Gerar PDF da alimentação"
        ReportKind.BOTH -> "Gerar PDF completo"
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Painel", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        item { HeroStrip(ui) }
        item {
            BodyStrip(
                open = bodyOpen,
                onToggle = { bodyOpen = !bodyOpen },
                weight = ui.weight,
                grew = ui.measureGrew,
                due = ui.measureDue,
                lastLabel = ui.lastMeasureLabel,
                series = ui.measureSeries,
                draft = ui.measureDraft,
                onSave = onLogMeasures
            )
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                (if (ui.nutritionEnabled) listOf("train" to "Treino", "food" to "Alimentação") else listOf("train" to "Treino")).forEach { (id, label) ->
                    val on = shownPanel == id
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) VoltLime else Color.Transparent)
                            .clickable { panel = id }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (on) Color(0xFF111111) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    listOf(7 to "7", 30 to "30", 90 to "90", 0 to "Tudo").forEach { (days, label) ->
                        FilterChip(
                            selected = ui.rangeDays == days,
                            onClick = { onRange(days) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VoltLime,
                                selectedLabelColor = Color(0xFF111111)
                            )
                        )
                    }
                }
                FilterChip(
                    selected = reportPick,
                    onClick = { reportPick = !reportPick },
                    label = { Text("PDF") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoltLime,
                        selectedLabelColor = Color(0xFF111111)
                    )
                )
            }
        }
        if (reportPick) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        (if (ui.nutritionEnabled) listOf(
                            "train" to "Treino",
                            "food" to "Comida",
                            "both" to "Os dois"
                        ) else listOf("train" to "Treino")).forEach { (id, label) ->
                            FilterChip(
                                selected = reportKind == id,
                                onClick = { reportKind = id },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VoltLime,
                                    selectedLabelColor = Color(0xFF111111)
                                )
                            )
                        }
                    }
                    Button(
                        onClick = { onExport(kind) },
                        enabled = !exporting,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (exporting) "Montando o PDF…" else reportCta)
                    }
                }
            }
        }
        if (shownPanel == "train") {
        item {
            MonthCalCard(
                board = ui.calendar,
                open = calOpen,
                onToggle = { calOpen = !calOpen }
            )
        }
        item { RecordsRmCard(ui.records.take(3), ui.oneRms, rmOpen) { rmOpen = !rmOpen } }
        item {
            val today = ui.today
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("HOJE", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                        Text(
                            today?.title ?: "Sem treino hoje",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        when {
                            today == null -> ""
                            today.completed -> "Fechado"
                            else -> "Em andamento"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        item {
            val advice = ui.deload
            if (advice != null && (advice.consecutiveWeeks >= 4 || advice.status != DeloadStatus.BUILDING)) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("DELOAD", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                        Text(advice.headline, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        if (ui.evolutions.isNotEmpty()) {
            val ranked = ui.evolutions.sortedByDescending { it.deltaKg }
            val shown = if (moreEvo) ranked else ranked.take(2)
            item { Text("Cargas", color = VoltLime, style = MaterialTheme.typography.labelLarge) }
            items(shown, key = { it.exerciseId }) { evo ->
                EvolutionCard(evo)
            }
            if (ranked.size > 2) {
                item {
                    TextButton(onClick = { moreEvo = !moreEvo }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (moreEvo) "Menos" else "Mais cargas · ${ranked.size}")
                    }
                }
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Ainda coletando")
                        Text(
                            "Fecha as séries com a carga real.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (ui.marks.isNotEmpty() && ui.evolutions.isEmpty()) {
            item { Text("Marcas atuais", color = VoltLime, style = MaterialTheme.typography.labelLarge) }
            items(ui.marks, key = { it.first }) { (name, kg) ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text("primeira marca neste aparelho", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${fmtKg(kg)} kg", color = VoltLime, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
        item {
            Text("Treinos · ${ui.items.size}", color = VoltLime, style = MaterialTheme.typography.labelLarge)
        }
        if (ui.items.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Nenhum treino neste período")
                        Text("O de hoje está no card de cima. Troca o filtro ou fecha uma sessão.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            val shownSessions = if (moreSessions) ui.items else ui.items.take(3)
            shownSessions.groupBy { it.epochDay }.forEach { (epoch, rows) ->
                val head = rows.first()
                item(key = "sess-head-$epoch") {
                    DateHead(date = head.dateLabel, weekday = head.weekdayLabel)
                }
                items(rows, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (item.completed) VoltLime else MaterialTheme.colorScheme.outline),
                            )
                            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(item.timeLabel, color = if (item.completed) VoltLime else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (ui.items.size > 3) {
                item {
                    TextButton(onClick = { moreSessions = !moreSessions }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (moreSessions) "Menos" else "Ver todos · ${ui.items.size}")
                    }
                }
            }
        }
        } else {
        ui.foodGoal?.let { goal ->
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("HOJE · META", color = VoltLime, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Text(
                                "${goal.kcalEaten}/${goal.kcalGoal} kcal",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(goal.verdict, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                        Box(
                            Modifier
                                .padding(top = 10.dp)
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(goal.pct.coerceIn(0f, 1f))
                                    .height(6.dp)
                                    .background(VoltLime)
                            )
                        }
                    }
                }
            }
        }
        if (ui.food.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Nenhuma refeição neste período")
                        Text(
                            "Na Nutrição, toque no círculo quando comer. A refeição some de lá e aparece aqui.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val shownFood = if (moreFood) ui.food else ui.food.take(3)
            shownFood.groupBy { it.epochDay }.forEach { (epoch, rows) ->
                val head = rows.first()
                item(key = "food-head-$epoch") {
                    DateHead(date = head.dateLabel, weekday = weekdayPt(epoch))
                }
                items(rows, key = { it.id }) { log ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(VoltLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✓", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                                Text(log.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    buildString {
                                        append(log.food)
                                        if (log.calories > 0) append(" · ${log.calories} kcal")
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(log.timeLabel, color = VoltLime)
                        }
                    }
                }
            }
            if (ui.food.size > 3) {
                item {
                    TextButton(onClick = { moreFood = !moreFood }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (moreFood) "Menos" else "Ver todos · ${ui.food.size}")
                    }
                }
            }
        }
        }
        if (ui.items.isNotEmpty() || ui.evolutions.isNotEmpty() || ui.marks.isNotEmpty() || ui.food.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = onClear,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("Apagar histórico e evolução")
                }
            }
        }
    }
}

@Composable
private fun HeroStrip(ui: HistoryDashboardUi) {
    val recap = ui.recap
    val kg = ui.weight.toKg?.let(::fmtKg) ?: "—"
    val train = recap?.line
        ?.substringBefore(" · ")
        ?.replace(" treinos", "")
        ?.replace(" de ", "/")
        ?: "—"
    val kcal = (ui.foodGoal?.kcalEaten ?: 0).toString()
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = VoltLime.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(recap?.kicker ?: "ESTA SEMANA", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth()) {
                HeroStat(kg, "peso", Modifier.weight(1f))
                HeroStat(train, "treinos", Modifier.weight(1f))
                if (ui.nutritionEnabled) HeroStat(kcal, "kcal hoje", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun BodyStrip(
    open: Boolean,
    onToggle: () -> Unit,
    weight: LaudoEngine.WeightCurve,
    grew: String,
    due: Boolean,
    lastLabel: String,
    series: List<LaudoEngine.TapeSeries>,
    draft: MeasureDraft,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    val waist = series.find { it.key == "waist" }?.toCm
    val biceps = series.find { it.key == "biceps" }?.toCm
    val tape = buildString {
        if (waist != null) append("Cintura ${fmtKg(waist)}")
        if (biceps != null) {
            if (isNotEmpty()) append(" · ")
            append("bíceps ${fmtKg(biceps)}")
        }
        if (isEmpty()) append("Toque para gravar a fita")
        else append(" cm")
        if (!open) append(" · abrir")
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (due) VoltLime.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(bottom = if (open) 18.dp else 8.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("CORPO", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                    Text(weight.line, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(tape, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Text(if (open) "▴" else "▾", color = VoltLime, fontWeight = FontWeight.Bold)
            }
            if (open && weight.points.size >= 2) {
                Sparkline(weight.points, "kg", compact = true, modifier = Modifier.padding(horizontal = 10.dp))
            }
            if (open) {
                MeasureFields(
                    grew = grew,
                    lastLabel = lastLabel,
                    draft = draft,
                    onSave = onSave
                )
            }
        }
    }
}

@Composable
private fun RecordsRmCard(
    records: List<LaudoEngine.PersonalRecord>,
    oneRms: List<LaudoEngine.EstimatedOneRm>,
    rmOpen: Boolean,
    onToggleRm: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("RECORDES", color = VoltLime, style = MaterialTheme.typography.labelLarge)
            if (records.isEmpty()) {
                Text(
                    "Fecha séries com a carga real.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                records.forEach { rec ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(rec.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(rec.line, color = VoltLime, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (oneRms.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleRm)
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "1RM · ${oneRms.size}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(if (rmOpen) "▴" else "▾", color = VoltLime, fontWeight = FontWeight.Bold)
                }
                if (rmOpen) {
                    oneRms.forEach { rm ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(rm.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Text("${fmtKg(rm.epleyKg)} kg", color = VoltLime, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvolutionCard(evo: LiftEvolution) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(evo.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${fmtKg(evo.fromKg)} → ${fmtKg(evo.toKg)} kg",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("+${fmtKg(evo.deltaKg)}", color = VoltLime, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Sparkline(evo.points, "kg", compact = true)
        }
    }
}

@Composable
private fun DateHead(date: String, weekday: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(date, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(weekday, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun MonthCalCard(
    board: LaudoEngine.MonthBoard,
    open: Boolean,
    onToggle: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(bottom = if (open) 12.dp else 0.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("CALENDÁRIO", color = VoltLime, style = MaterialTheme.typography.labelLarge)
                    Text(
                        board.monthLabel.replaceFirstChar { it.titlecase() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${board.summary}${if (open) "" else " · abrir"}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(if (open) "▴" else "▾", color = VoltLime, fontWeight = FontWeight.Bold)
            }
            if (open) {
                Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth()) {
                board.headers.forEach { h ->
                    Text(
                        h.take(1),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            board.cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { cell ->
                        val bg = when (cell.kind) {
                            LaudoEngine.DayKind.TRAINED -> VoltLime
                            LaudoEngine.DayKind.MISSED -> Danger.copy(alpha = 0.18f)
                            LaudoEngine.DayKind.OPEN -> Color.Transparent
                            LaudoEngine.DayKind.REST -> MaterialTheme.colorScheme.surfaceVariant
                            else -> Color.Transparent
                        }
                        val fg = when (cell.kind) {
                            LaudoEngine.DayKind.TRAINED -> Color(0xFF111111)
                            LaudoEngine.DayKind.MISSED -> Danger
                            LaudoEngine.DayKind.EMPTY -> Color.Transparent
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .then(
                                    if (cell.isToday) Modifier.border(1.5.dp, VoltLime, RoundedCornerShape(10.dp))
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cell.kind != LaudoEngine.DayKind.EMPTY && cell.dayOfMonth > 0) {
                                Text(
                                    cell.dayOfMonth.toString(),
                                    color = fg,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (cell.kind == LaudoEngine.DayKind.TRAINED) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
            Text(
                "Verde treinou · vazio folga · vermelho faltou",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
                }
            }
        }
    }
}

@Composable
private fun MeasureFields(
    grew: String,
    lastLabel: String,
    draft: MeasureDraft,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var biceps by rememberSaveable(draft.biceps) { mutableStateOf(draft.biceps) }
    var triceps by rememberSaveable(draft.triceps) { mutableStateOf(draft.triceps) }
    var chest by rememberSaveable(draft.chest) { mutableStateOf(draft.chest) }
    var waist by rememberSaveable(draft.waist) { mutableStateOf(draft.waist) }
    var legs by rememberSaveable(draft.legs) { mutableStateOf(draft.legs) }
    var glutes by rememberSaveable(draft.glutes) { mutableStateOf(draft.glutes) }
    Column(
        Modifier.padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(grew, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (lastLabel.isNotBlank()) {
            Text(
                "Última fita $lastLabel. A cada 4 semanas.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircDraft("Bíceps", biceps, Modifier.weight(1f)) { biceps = it }
            CircDraft("Tríceps", triceps, Modifier.weight(1f)) { triceps = it }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircDraft("Peito", chest, Modifier.weight(1f)) { chest = it }
            CircDraft("Cintura", waist, Modifier.weight(1f)) { waist = it }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircDraft("Pernas", legs, Modifier.weight(1f)) { legs = it }
            CircDraft("Glúteos", glutes, Modifier.weight(1f)) { glutes = it }
        }
        Button(
            onClick = { onSave(biceps, triceps, chest, waist, legs, glutes) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Gravar medidas")
        }
    }
}

@Composable
private fun CircDraft(label: String, value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = { Text("cm") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun Sparkline(
    points: List<Pair<Long, Float>>,
    unit: String = "kg",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val values = points.map { it.second }
    val min = values.minOrNull() ?: return
    val span = ((values.maxOrNull() ?: min) - min).coerceAtLeast(0.5f)
    val lastKg = fmtKg(values.last())
    val h = if (compact) 48.dp else 96.dp
    Canvas(modifier.fillMaxWidth().height(h)) {
        val padL = 8.dp.toPx()
        val padR = 8.dp.toPx()
        val padT = if (compact) 12.dp.toPx() else 18.dp.toPx()
        val padB = if (compact) 8.dp.toPx() else 22.dp.toPx()
        val plotW = size.width - padL - padR
        val plotH = size.height - padT - padB
        val pts = values.mapIndexed { i, v ->
            val x = padL + if (values.size == 1) plotW / 2f else i / (values.size - 1).toFloat() * plotW
            val y = padT + (1f - (v - min) / span) * plotH
            Offset(x, y)
        }
        val baseline = padT + plotH
        val fill = Path().apply {
            moveTo(pts.first().x, baseline)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(pts.last().x, baseline)
            close()
        }
        drawPath(
            fill,
            brush = Brush.verticalGradient(
                colors = listOf(VoltLime.copy(alpha = 0.32f), VoltLime.copy(alpha = 0.02f)),
                startY = pts.minOf { it.y },
                endY = baseline
            )
        )
        val line = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(line, VoltLime, style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        pts.forEachIndexed { i, p ->
            val r = if (compact) {
                if (i == pts.lastIndex) 6f else 4f
            } else {
                if (i == pts.lastIndex) 10f else 6f
            }
            drawCircle(VoltLime, radius = r, center = p)
        }
        drawIntoCanvas { canvas ->
            val paint = AndroidPaint().apply {
                isAntiAlias = true
                textSize = 12.dp.toPx()
                color = android.graphics.Color.parseColor("#C8F542")
                isFakeBoldText = true
                textAlign = AndroidPaint.Align.RIGHT
            }
            canvas.nativeCanvas.drawText("$lastKg $unit", size.width - padR, 14.dp.toPx(), paint)
        }
    }
}

private fun weekdayPt(epochDay: Long): String {
    val loc = Locale("pt", "BR")
    return LocalDate.ofEpochDay(epochDay)
        .format(DateTimeFormatter.ofPattern("EEEE", loc))
        .replaceFirstChar { it.titlecase(loc) }
}

private fun fmtKg(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else "%.1f".format(value)
