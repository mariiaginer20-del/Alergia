package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.AllergyCatalog
import com.example.model.AllergyLog
import com.example.model.UserProfile
import com.example.util.DateUtils
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale

data class GeneratedPdfResult(
    val file: File,
    val contentUri: Uri,
    val fileName: String
)

object AllergyPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 points (72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN

    private val tealColor = Color.rgb(14, 95, 88)
    private val mintBgColor = Color.rgb(236, 245, 242)
    private val darkTextColor = Color.rgb(21, 32, 29)
    private val mutedTextColor = Color.rgb(82, 98, 93)
    private val borderColor = Color.rgb(210, 222, 217)
    private val rowAltBgColor = Color.rgb(248, 251, 249)

    private fun severityArgb(level: Int): Int = when (level) {
        1 -> Color.rgb(42, 157, 111)
        2 -> Color.rgb(107, 191, 89)
        3 -> Color.rgb(229, 169, 59)
        4 -> Color.rgb(227, 116, 61)
        5 -> Color.rgb(209, 67, 67)
        else -> tealColor
    }

    fun generateReportFile(
        context: Context,
        profile: UserProfile?,
        logs: List<AllergyLog>,
        periodTitle: String,
        fileNameSuffix: String
    ): GeneratedPdfResult {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeSuffix = fileNameSuffix.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val fileName = "Informe_Alergia_${safeSuffix}.pdf"
        val outFile = File(reportsDir, fileName)

        FileOutputStream(outFile).use { fos ->
            writePdfToStream(fos, profile, logs, periodTitle)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        return GeneratedPdfResult(file = outFile, contentUri = uri, fileName = fileName)
    }

    fun writePdfToStream(
        outputStream: OutputStream,
        profile: UserProfile?,
        rawLogs: List<AllergyLog>,
        periodTitle: String
    ) {
        val logs = rawLogs.sortedBy { it.dateKey }
        val document = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 239, 232)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tealColor
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkTextColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkTextColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedTextColor
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 0.8f
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        // --- Header Banner ---
        fillPaint.color = tealColor
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 68f),
            10f, 10f, fillPaint
        )
        canvas.drawText("AlerDía · Informe Clínico para Alergología", MARGIN + 16f, MARGIN + 27f, titlePaint)
        val rangeSuffix = if (logs.size >= 2) {
            " (${DateUtils.formatShortDate(logs.first().dateKey)} – ${DateUtils.formatShortDate(logs.last().dateKey)})"
        } else ""
        canvas.drawText(
            "Alcance: $periodTitle$rangeSuffix   |   Generado el ${DateUtils.formatNowTimestamp()}",
            MARGIN + 16f,
            MARGIN + 47f,
            subtitlePaint
        )

        var y = MARGIN + 84f

        // --- Patient Info Card ---
        val patientName = profile?.patientName?.takeIf { it.isNotBlank() } ?: "Paciente (no especificado)"
        val allergistName = profile?.allergistName?.takeIf { it.isNotBlank() } ?: "No especificado"
        val knownAllergies = profile?.knownAllergies?.takeIf { it.isNotBlank() } ?: "Sin especificar"
        val regularMeds = profile?.regularMedications?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Ninguna especificada"
        val allergyLines = wrapText("Alergias conocidas: $knownAllergies", bodyPaint, CONTENT_WIDTH - 24f)
        val regularMedLines = wrapText("Medicación habitual: $regularMeds", bodyPaint, CONTENT_WIDTH - 24f)
        val patientCardHeight = 44f + (allergyLines.size + regularMedLines.size) * 13f

        fillPaint.color = mintBgColor
        canvas.drawRoundRect(
            RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + patientCardHeight),
            8f, 8f, fillPaint
        )
        canvas.drawText("Paciente: $patientName", MARGIN + 12f, y + 18f, boldBodyPaint)
        canvas.drawText("Especialista: $allergistName", MARGIN + CONTENT_WIDTH * 0.54f, y + 18f, bodyPaint)
        var infoY = y + 35f
        for (line in allergyLines) {
            canvas.drawText(line, MARGIN + 12f, infoY, bodyPaint)
            infoY += 13f
        }
        for (line in regularMedLines) {
            canvas.drawText(line, MARGIN + 12f, infoY, bodyPaint)
            infoY += 13f
        }
        y += patientCardHeight + 16f

        // --- Summary KPIs ---
        canvas.drawText("Resumen estadístico del período", MARGIN, y, sectionTitlePaint)
        y += 10f

        val totalDays = logs.size
        val avgSeverity = if (totalDays > 0) logs.map { it.severityLevel }.average() else 0.0
        val medDays = logs.count { it.tookMedication }
        val medPercent = if (totalDays > 0) (medDays * 100) / totalDays else 0
        val highDays = logs.count { it.severityLevel >= 4L }

        val kpiGap = 8f
        val kpiWidth = (CONTENT_WIDTH - kpiGap * 3) / 4f
        val kpis = listOf(
            Triple("Días registrados", "$totalDays", "registros diarios"),
            Triple("Nivel medio", String.format(Locale.US, "%.1f / 5", avgSeverity), "escala 1-5"),
            Triple("Días con medicación", "$medDays ($medPercent%)", "adherencia"),
            Triple("Días intensos (4-5)", "$highDays", "síntomas fuertes")
        )
        kpis.forEachIndexed { idx, (label, value, sub) ->
            val left = MARGIN + idx * (kpiWidth + kpiGap)
            val rect = RectF(left, y, left + kpiWidth, y + 54f)
            fillPaint.color = rowAltBgColor
            canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
            canvas.drawRoundRect(rect, 6f, 6f, strokePaint)
            canvas.drawText(label, left + 8f, y + 15f, mutedPaint)
            val valPaint = Paint(boldBodyPaint).apply { textSize = 13f; color = tealColor }
            canvas.drawText(value, left + 8f, y + 33f, valPaint)
            canvas.drawText(sub, left + 8f, y + 46f, mutedPaint)
        }
        y += 72f

        // --- Daily Evolution Mini Bar Chart (if logs exist) ---
        if (logs.isNotEmpty()) {
            val chartTitle = if (logs.size > 31) {
                "Evolución diaria reciente (últimos 31 registros · 1 = Muy leve, 5 = Crisis)"
            } else {
                "Evolución diaria de intensidad (1 = Muy leve, 5 = Crisis)"
            }
            canvas.drawText(chartTitle, MARGIN, y, sectionTitlePaint)
            y += 10f
            val chartRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 78f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(chartRect, 6f, 6f, fillPaint)
            canvas.drawRoundRect(chartRect, 6f, 6f, strokePaint)

            val chartLogs = logs.takeLast(31)
            val innerLeft = chartRect.left + 14f
            val innerRight = chartRect.right - 14f
            val innerBottom = chartRect.bottom - 16f
            val maxBarHeight = 46f
            val slotW = (innerRight - innerLeft) / chartLogs.size.coerceAtLeast(1)
            val barW = (slotW * 0.65f).coerceIn(4f, 16f)

            chartLogs.forEachIndexed { idx, log ->
                val sev = log.severityLevel.toInt().coerceIn(1, 5)
                val barH = (sev / 5f) * maxBarHeight
                val cx = innerLeft + idx * slotW + (slotW - barW) / 2f
                fillPaint.color = severityArgb(sev)
                canvas.drawRoundRect(
                    RectF(cx, innerBottom - barH, cx + barW, innerBottom),
                    2f, 2f, fillPaint
                )
                if (chartLogs.size <= 16 || idx % 3 == 0 || idx == chartLogs.lastIndex) {
                    val dayText = DateUtils.formatDayNumber(log.dateKey)
                    canvas.drawText(dayText, cx, chartRect.bottom - 4f, mutedPaint)
                }
            }
            y = chartRect.bottom + 18f
        }

        // --- Top Symptoms, Medications & Triggers ---
        val symptomCounts = logs.flatMap { it.symptoms }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(6)
        val medCounts = logs.flatMap { it.medications }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(6)
        val triggerCounts = logs.flatMap { it.triggers }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(5)

        val colW = (CONTENT_WIDTH - 16f) / 2f
        val leftItems = symptomCounts.map { "${it.key}: ${it.value} días" }
        val rightItems = buildList {
            if (medCounts.isNotEmpty()) {
                add("Medicación más usada:")
                medCounts.take(4).forEach { add("• ${it.key} (${it.value} días)") }
            }
            if (triggerCounts.isNotEmpty()) {
                add("Desencadenantes frecuentes:")
                triggerCounts.take(4).forEach { add("• ${it.key} (${it.value} días)") }
            }
        }
        val blockRows = maxOf(leftItems.size, rightItems.size, 1)
        val blockH = 26f + blockRows * 14f

        if (y + blockH > PAGE_HEIGHT - MARGIN) {
            drawPageFooter(canvas, pageNumber, mutedPaint)
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = MARGIN
        }

        canvas.drawText("Síntomas más frecuentes", MARGIN, y, sectionTitlePaint)
        canvas.drawText("Medicación y desencadenantes", MARGIN + colW + 16f, y, sectionTitlePaint)
        y += 14f

        if (leftItems.isEmpty()) {
            canvas.drawText("Sin síntomas registrados.", MARGIN, y, mutedPaint)
        } else {
            leftItems.forEachIndexed { idx, line ->
                canvas.drawText("• $line", MARGIN, y + idx * 14f, bodyPaint)
            }
        }
        if (rightItems.isEmpty()) {
            canvas.drawText("Sin medicación ni desencadenantes.", MARGIN + colW + 16f, y, mutedPaint)
        } else {
            rightItems.forEachIndexed { idx, line ->
                val p = if (line.endsWith(":")) boldBodyPaint else bodyPaint
                canvas.drawText(line, MARGIN + colW + 16f, y + idx * 14f, p)
            }
        }
        y += blockRows * 14f + 16f

        // --- Monthly Breakdown (when logs span multiple months) ---
        val monthGroups = logs.groupBy { it.monthKey.ifBlank { it.dateKey.take(7) } }
            .entries
            .sortedBy { it.key }
        if (monthGroups.size > 1) {
            val neededH = 38f + monthGroups.size * 18f
            if (y + neededH > PAGE_HEIGHT - MARGIN - 20f) {
                drawPageFooter(canvas, pageNumber, mutedPaint)
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN
            }
            canvas.drawText("Resumen comparativo por meses", MARGIN, y, sectionTitlePaint)
            y += 8f
            fillPaint.color = tealColor
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 18f, fillPaint)
            val mhp = Paint(boldBodyPaint).apply { color = Color.WHITE; textSize = 8.5f }
            canvas.drawText("Mes", MARGIN + 8f, y + 12f, mhp)
            canvas.drawText("Días", MARGIN + 160f, y + 12f, mhp)
            canvas.drawText("Nivel medio", MARGIN + 230f, y + 12f, mhp)
            canvas.drawText("Medicación", MARGIN + 330f, y + 12f, mhp)
            canvas.drawText("Días 4–5", MARGIN + 440f, y + 12f, mhp)
            y += 18f

            monthGroups.forEachIndexed { idx, (monthKey, mLogs) ->
                if (y + 18f > PAGE_HEIGHT - MARGIN - 22f) {
                    drawPageFooter(canvas, pageNumber, mutedPaint)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = MARGIN
                }
                if (idx % 2 == 1) {
                    fillPaint.color = rowAltBgColor
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 18f, fillPaint)
                }
                canvas.drawLine(MARGIN, y + 18f, PAGE_WIDTH - MARGIN, y + 18f, strokePaint)

                val mAvg = mLogs.map { it.severityLevel }.average()
                val mMedCount = mLogs.count { it.tookMedication }
                val mMedPct = (mMedCount * 100) / mLogs.size.coerceAtLeast(1)
                val mHigh = mLogs.count { it.severityLevel >= 4L }

                canvas.drawText(DateUtils.formatMonthTitle(monthKey), MARGIN + 8f, y + 12.5f, boldBodyPaint)
                canvas.drawText("${mLogs.size}", MARGIN + 160f, y + 12.5f, bodyPaint)
                canvas.drawText(String.format(Locale.US, "%.1f / 5", mAvg), MARGIN + 230f, y + 12.5f, bodyPaint)
                canvas.drawText("$mMedCount ($mMedPct%)", MARGIN + 330f, y + 12.5f, bodyPaint)
                canvas.drawText("$mHigh", MARGIN + 440f, y + 12.5f, bodyPaint)
                y += 18f
            }
            y += 16f
        }

        // --- Detailed Daily Table ---
        fun drawTableHeader(c: Canvas, startY: Float): Float {
            c.drawText("Registro cronológico diario", MARGIN, startY, sectionTitlePaint)
            val hy = startY + 8f
            fillPaint.color = tealColor
            c.drawRect(MARGIN, hy, PAGE_WIDTH - MARGIN, hy + 20f, fillPaint)
            val hp = Paint(boldBodyPaint).apply { color = Color.WHITE; textSize = 8.5f }
            c.drawText("Fecha", MARGIN + 6f, hy + 13f, hp)
            c.drawText("Nivel", MARGIN + 66f, hy + 13f, hp)
            c.drawText("Medicación", MARGIN + 126f, hy + 13f, hp)
            c.drawText("Síntomas / Desencadenantes / Notas", MARGIN + 244f, hy + 13f, hp)
            return hy + 20f
        }

        if (y + 56f > PAGE_HEIGHT - MARGIN - 20f) {
            drawPageFooter(canvas, pageNumber, mutedPaint)
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = MARGIN
        }

        y = drawTableHeader(canvas, y)

        if (logs.isEmpty()) {
            canvas.drawText("No hay registros diarios en este período.", MARGIN + 6f, y + 18f, mutedPaint)
        } else {
            logs.forEachIndexed { index, log ->
                val dateText = DateUtils.formatShortDate(log.dateKey)
                val sevInt = log.severityLevel.toInt().coerceIn(1, 5)
                val sevText = "$sevInt/5 ${AllergyCatalog.severityShortLabels[sevInt] ?: ""}"

                val medSummary = if (log.tookMedication) {
                    val listPart = log.medications.joinToString(", ").ifBlank { "Sí (sin detallar)" }
                    if (log.medicationNotes.isNotBlank()) "$listPart (${log.medicationNotes})" else listPart
                } else {
                    "No"
                }

                val detailParts = buildList {
                    if (log.symptoms.isNotEmpty()) add("Síntomas: ${log.symptoms.joinToString(", ")}")
                    if (log.triggers.isNotEmpty()) add("Posibles causas: ${log.triggers.joinToString(", ")}")
                    if (log.notes.isNotBlank()) add("Nota: ${log.notes}")
                }.ifEmpty { listOf("Sin observaciones adicionales") }.joinToString(" | ")

                val medLines = wrapText(medSummary, bodyPaint, 110f)
                val detailLines = wrapText(detailParts, bodyPaint, CONTENT_WIDTH - 250f)
                val lineCount = maxOf(medLines.size, detailLines.size, 1)
                val rowHeight = maxOf(22f, lineCount * 11.5f + 8f)

                if (y + rowHeight > PAGE_HEIGHT - MARGIN - 22f) {
                    drawPageFooter(canvas, pageNumber, mutedPaint)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = drawTableHeader(canvas, MARGIN)
                }

                if (index % 2 == 1) {
                    fillPaint.color = rowAltBgColor
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, fillPaint)
                }
                canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, strokePaint)

                canvas.drawText(dateText, MARGIN + 6f, y + 14f, bodyPaint)
                fillPaint.color = severityArgb(sevInt)
                canvas.drawCircle(MARGIN + 70f, y + 11f, 3.5f, fillPaint)
                canvas.drawText(sevText, MARGIN + 77f, y + 14f, boldBodyPaint)

                medLines.forEachIndexed { li, line ->
                    canvas.drawText(line, MARGIN + 126f, y + 13f + li * 11.5f, bodyPaint)
                }
                detailLines.forEachIndexed { li, line ->
                    canvas.drawText(line, MARGIN + 244f, y + 13f + li * 11.5f, bodyPaint)
                }

                y += rowHeight
            }
        }

        drawPageFooter(canvas, pageNumber, mutedPaint)
        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, paint: Paint) {
        canvas.drawText(
            "AlerDía · Registro personal de seguimiento de alergias",
            MARGIN,
            PAGE_HEIGHT - 16f,
            paint
        )
        canvas.drawText(
            "Página $pageNumber",
            PAGE_WIDTH - MARGIN - 45f,
            PAGE_HEIGHT - 16f,
            paint
        )
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
