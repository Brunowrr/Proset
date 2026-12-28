package com.proset.app.platform

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.proset.app.domain.learning.CoachReport
import com.proset.app.domain.learning.LaudoEngine
import com.proset.app.domain.learning.ReportKind
import com.proset.app.domain.nutrition.WaterGoal
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object CoachPdf {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 36f
    private val TEXT = 0xFFF3F4EF.toInt()
    private val MUTED = 0xFF8D9288.toInt()
    private val PAPER = 0xFF070708.toInt()
    private val LIME = 0xFFC8F542.toInt()
    private val HEADER = 0xFF070708.toInt()
    private val CARD = 0xFF121417.toInt()
    private val LINE = 0x29FFFFFF

    fun write(context: Context, report: CoachReport): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val tag = when (report.kind) {
            ReportKind.TRAIN -> "treino"
            ReportKind.FOOD -> "alimentacao"
            ReportKind.BOTH -> "completo"
        }
        val file = File(dir, "proset-$tag-${report.fileStamp}.pdf")
        val doc = PdfDocument()
        val pager = Pager(doc)
        pager.header(report)
        pager.kpis(kpiItems(report))
        if (report.kind.includeTrain) {
            pager.section("Calendário · ${report.calendar.monthLabel}")
            pager.body(report.calendar.summary)
            pager.monthGrid(report.calendar)
            pager.section("Recordes")
            if (report.records.isEmpty()) {
                pager.body("Ainda sem recorde. Fecha as séries com a carga e as reps reais.")
            } else {
                report.records.take(12).forEach { rec ->
                    pager.row(rec.name, rec.line, rec.dateLabel)
                }
            }
            pager.section("1RM estimado")
            pager.muted("Supino, terra e agacho. Fórmula de Epley — conversa de academia, não teste de 1RM.")
            if (report.oneRms.isEmpty()) {
                pager.body("Quando houver carga × reps nesses compostos, o 1RM aparece aqui.")
            } else {
                report.oneRms.forEach { rm ->
                    pager.row(rm.name, rm.fromLabel, "${CoachReport.fmtKg(rm.epleyKg)} kg")
                }
            }
            pager.section("Medidas")
            pager.body(report.measureGrew.ifBlank { "Ainda sem fita neste período." })
            report.measures.filter { it.points.size >= 2 }.forEach { tape ->
                val delta = when {
                    tape.deltaCm > 0f -> "+${LaudoEngine.fmtCm(tape.deltaCm)} cm"
                    tape.deltaCm < 0f -> "${LaudoEngine.fmtCm(tape.deltaCm)} cm"
                    else -> "estável"
                }
                pager.row(
                    tape.name,
                    "${LaudoEngine.fmtCm(tape.fromCm)} → ${LaudoEngine.fmtCm(tape.toCm)} cm",
                    delta
                )
            }
        }
        if (report.kind.includeTrain || report.kind.includeFood) {
            pager.section("Peso")
            pager.body(report.weight.line)
            if (report.weight.points.size >= 2) {
                report.weight.points.takeLast(8).forEach { (day, kg) ->
                    pager.row(
                        LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        "",
                        "${CoachReport.fmtKg(kg)} kg"
                    )
                }
            }
        }
        if (report.kind.includeTrain) {
            pager.section("Treinos concluídos")
            pager.body(
                "${report.workoutsDone} de ${report.workoutsExpected} sessões previstas no período · aderência ${report.workoutAdherencePct}%."
            )
            if (report.sessions.isEmpty()) {
                pager.body("Nenhum treino fechado neste período.")
            } else {
                report.sessions.take(24).forEach { row ->
                    pager.row(row.dateLabel, row.title, row.timeLabel)
                }
                if (report.sessions.size > 24) {
                    pager.muted("+${report.sessions.size - 24} sessões neste período.")
                }
            }
            pager.section("Progresso de cargas")
            if (report.loads.isEmpty()) {
                pager.body("Ainda sem variação de carga no período. Fecha as séries com o peso real.")
            } else {
                report.loads.take(12).forEach { load ->
                    val delta = when {
                        load.deltaKg > 0f -> "+${CoachReport.fmtKg(load.deltaKg)} kg"
                        load.deltaKg < 0f -> "${CoachReport.fmtKg(load.deltaKg)} kg"
                        else -> "estável"
                    }
                    pager.row(
                        load.name,
                        "${CoachReport.fmtKg(load.fromKg)} → ${CoachReport.fmtKg(load.toKg)} kg",
                        delta
                    )
                }
            }
        }
        if (report.kind.includeFood) {
            pager.section("Aderência à dieta")
            pager.body(
                if (report.dietDaysLogged == 0) {
                    "Nenhuma refeição marcada no período. Na Nutrição, toque no círculo quando comer."
                } else {
                    "${report.dietOkDays} de ${report.dietDaysLogged} dias registrados bateram ~75% da meta · aderência ${report.dietAdherencePct}%."
                }
            )
            if (report.dietDaysLogged > 0) {
                pager.row("Calorias (média)", "${report.avgKcal} kcal", "meta ${report.kcalGoal}")
                pager.row("Proteína (média)", "${report.avgProtein} g", "meta ${report.proteinGoal} g")
            }
            pager.section("Água")
            pager.body(
                if (report.waterDaysLogged == 0) {
                    "Sem registro de água no período. O botão de água da Nutrição e do widget passam a contar no próximo relatório."
                } else {
                    "Média ${WaterGoal.fmt(report.avgWaterMl)} em ${report.waterDaysLogged} dias registrados · ${report.waterPct}% da meta de treino (${WaterGoal.fmt(report.waterGoalMl)})."
                }
            )
        }
        if (report.kind.includeTrain) {
            pager.section("Leitura do staff")
            pager.body(report.insight)
        }
        pager.footer()
        pager.finish()
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun share(context: Context, file: File, kind: ReportKind = ReportKind.BOTH, windowLabel: String = "Últimos 30 dias") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val about = when (kind) {
            ReportKind.TRAIN -> "${windowLabel} de treino. Gerado no ProSet, neste aparelho."
            ReportKind.FOOD -> "${windowLabel} de alimentação e água. Gerado no ProSet, neste aparelho."
            ReportKind.BOTH -> "${windowLabel} de treino, dieta e água. Gerado no ProSet, neste aparelho."
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, shareSubject(kind))
            putExtra(Intent.EXTRA_TEXT, about)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Enviar relatório")
        if (context !is android.app.Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun shareSubject(kind: ReportKind): String = when (kind) {
        ReportKind.TRAIN -> "ProSet · relatório de treino"
        ReportKind.FOOD -> "ProSet · relatório de alimentação"
        ReportKind.BOTH -> "ProSet · relatório"
    }

    private fun kpiItems(report: CoachReport): List<Pair<String, String>> {
        val train = listOf(
            "${report.workoutsDone}" to "treinos",
            "${report.workoutAdherencePct}%" to "treino"
        )
        val food = listOf(
            "${report.dietAdherencePct}%" to "dieta",
            WaterGoal.fmt(report.avgWaterMl) to "água média"
        )
        return when (report.kind) {
            ReportKind.TRAIN -> train
            ReportKind.FOOD -> food
            ReportKind.BOTH -> train + food
        }
    }

    private class Pager(private val doc: PdfDocument) {
        private var pageNum = 1
        private var page = newPage()
        private var y = 0f
        private val canvas: Canvas get() = page.canvas

        private val titlePaint = paint(TEXT, 18f, true)
        private val kickerPaint = paint(LIME, 9f, true).apply { letterSpacing = 0.12f }
        private val bodyPaint = paint(TEXT, 10.5f, false)
        private val mutedPaint = paint(MUTED, 9.5f, false)
        private val kpiNum = paint(TEXT, 16f, true)
        private val kpiLab = paint(MUTED, 8f, true)
        private val rowPaint = paint(TEXT, 10f, false)
        private val rowMuted = paint(MUTED, 9.5f, false)
        private val accent = paint(LIME, 10f, true)
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        fun header(report: CoachReport) {
            fill.color = HEADER
            canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 108f, fill)
            fill.color = LIME
            canvas.drawRect(0f, 108f, PAGE_W.toFloat(), 112f, fill)
            canvas.drawText("PROSET", MARGIN, 38f, paint(LIME, 11f, true).apply { letterSpacing = 0.18f })
            canvas.drawText(headerTitle(report.kind), MARGIN, 64f, paint(0xFFF3F4EF.toInt(), 16f, true))
            canvas.drawText(
                "${report.windowLabel} · ${report.periodLabel}",
                MARGIN,
                86f,
                paint(0xFF8D9288.toInt(), 10f, false)
            )
            y = 132f
            canvas.drawText(report.profileLine, MARGIN, y, titlePaint)
            y += 16f
            canvas.drawText(report.goalLine.ifBlank { "Programa local neste aparelho." }, MARGIN, y, mutedPaint)
            y += 18f
        }

        fun kpis(items: List<Pair<String, String>>) {
            need(64f)
            val gap = 8f
            val n = items.size.coerceAtLeast(1)
            val w = (PAGE_W - MARGIN * 2 - gap * (n - 1)) / n
            items.forEachIndexed { i, (num, lab) ->
                val left = MARGIN + i * (w + gap)
                fill.color = CARD
                canvas.drawRoundRect(RectF(left, y, left + w, y + 52f), 10f, 10f, fill)
                canvas.drawText(num, left + 10f, y + 24f, kpiNum)
                canvas.drawText(lab.uppercase(Locale("pt", "BR")), left + 10f, y + 40f, kpiLab)
            }
            y += 66f
        }

        fun section(title: String) {
            need(36f)
            y += 6f
            canvas.drawText(title.uppercase(Locale("pt", "BR")), MARGIN, y, kickerPaint)
            y += 6f
            fill.color = LINE
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 1f, fill)
            y += 14f
        }

        fun body(text: String) {
            wrap(text, bodyPaint, PAGE_W - MARGIN * 2)
        }

        fun muted(text: String) {
            wrap(text, mutedPaint, PAGE_W - MARGIN * 2)
        }

        fun row(left: String, mid: String, right: String) {
            need(18f)
            canvas.drawText(ellipsize(left, rowPaint, 210f), MARGIN, y, rowPaint)
            canvas.drawText(ellipsize(mid, rowMuted, 200f), 250f, y, rowMuted)
            val rw = accent.measureText(right)
            canvas.drawText(right, PAGE_W - MARGIN - rw, y, accent)
            y += 16f
        }

        fun monthGrid(board: LaudoEngine.MonthBoard) {
            if (board.cells.isEmpty()) return
            need(22f)
            val colW = (PAGE_W - MARGIN * 2) / 7f
            board.headers.forEachIndexed { i, h ->
                canvas.drawText(h, MARGIN + i * colW, y, mutedPaint)
            }
            y += 14f
            board.cells.chunked(7).forEach { row ->
                need(16f)
                row.forEachIndexed { i, cell ->
                    if (cell.kind == LaudoEngine.DayKind.EMPTY || cell.dayOfMonth <= 0) return@forEachIndexed
                    val paint = when (cell.kind) {
                        LaudoEngine.DayKind.TRAINED -> accent
                        LaudoEngine.DayKind.MISSED -> mutedPaint
                        else -> rowPaint
                    }
                    val label = buildString {
                        append(cell.dayOfMonth)
                        if (cell.mark.isNotBlank() && cell.kind != LaudoEngine.DayKind.REST) {
                            append(cell.mark)
                        }
                    }
                    canvas.drawText(label, MARGIN + i * colW, y, paint)
                }
                y += 15f
            }
            y += 4f
        }

        fun footer() {
            need(28f)
            y += 10f
            canvas.drawText(
                "Gerado em ${reportStamp()} neste aparelho. Sem login, sem nuvem. ProSet.",
                MARGIN,
                PAGE_H - 22f,
                mutedPaint
            )
            canvas.drawText("$pageNum", PAGE_W - MARGIN - 12f, PAGE_H - 22f, mutedPaint)
        }

        fun finish() {
            doc.finishPage(page)
        }

        private fun need(space: Float) {
            if (y + space <= PAGE_H - 40f) return
            footer()
            doc.finishPage(page)
            pageNum++
            page = newPage()
            y = MARGIN + 8f
            canvas.drawText("PROSET · continuação", MARGIN, y, kickerPaint)
            y += 18f
        }

        private fun wrap(text: String, paint: Paint, maxWidth: Float) {
            val words = text.split(" ")
            var line = ""
            words.forEach { word ->
                val trial = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(trial) > maxWidth && line.isNotEmpty()) {
                    need(16f)
                    canvas.drawText(line, MARGIN, y, paint)
                    y += 14f
                    line = word
                } else {
                    line = trial
                }
            }
            if (line.isNotEmpty()) {
                need(16f)
                canvas.drawText(line, MARGIN, y, paint)
                y += 16f
            }
        }

        private fun ellipsize(text: String, paint: Paint, max: Float): String {
            if (paint.measureText(text) <= max) return text
            var cut = text
            while (cut.isNotEmpty() && paint.measureText("$cut…") > max) {
                cut = cut.dropLast(1)
            }
            return "$cut…"
        }

        private fun newPage(): PdfDocument.Page {
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
            val next = doc.startPage(info)
            next.canvas.drawColor(PAPER)
            return next
        }

        private fun paint(color: Int, size: Float, bold: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        }

        private fun reportStamp(): String =
            java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("d/MM/yyyy", Locale("pt", "BR")))
    }

    private fun headerTitle(kind: ReportKind): String = when (kind) {
        ReportKind.TRAIN -> "Relatório de treino · personal"
        ReportKind.FOOD -> "Relatório de alimentação · nutricionista"
        ReportKind.BOTH -> "Relatório para personal / nutricionista"
    }
}
