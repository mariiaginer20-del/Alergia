package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AllergyCatalog
import com.example.model.AllergyLog
import com.example.model.UserProfile
import com.example.pdf.AllergyPdfExporter
import com.example.ui.AllergyViewModel
import com.example.ui.MonthlySummaryStats
import com.example.ui.theme.severityColor
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MonthlySummaryScreen(
    selectedMonthKey: String,
    allLogs: List<AllergyLog>,
    profile: UserProfile?,
    onShiftMonth: (Int) -> Unit,
    onEditDate: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val summary = remember(selectedMonthKey, allLogs) {
        AllergyViewModel.computeMonthlySummary(selectedMonthKey, allLogs)
    }

    var exportAllHistory by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var selectedDayDetailDateKey by remember { mutableStateOf<String?>(null) }

    val exportLogs = remember(exportAllHistory, summary, allLogs) {
        if (exportAllHistory) allLogs else summary.logs
    }
    val exportPeriodTitle = remember(exportAllHistory, selectedMonthKey) {
        if (exportAllHistory) "Historial completo" else DateUtils.formatMonthTitle(selectedMonthKey)
    }
    val exportFileSuffix = remember(exportAllHistory, selectedMonthKey) {
        if (exportAllHistory) "Completo" else selectedMonthKey
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            AllergyPdfExporter.writePdfToStream(
                                outputStream = os,
                                profile = profile,
                                rawLogs = exportLogs,
                                periodTitle = exportPeriodTitle
                            )
                        } ?: error("No se pudo abrir el archivo de destino.")
                    }
                }
                isExporting = false
                if (result.isSuccess) {
                    onShowMessage("PDF guardado correctamente.")
                } else {
                    onShowMessage("No se pudo guardar el PDF: ${result.exceptionOrNull()?.localizedMessage ?: ""}")
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- Month Header ---
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onShiftMonth(-1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("prev_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Mes anterior"
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Resumen mensual",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = DateUtils.formatMonthTitle(selectedMonthKey),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { onShiftMonth(1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("next_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Mes siguiente"
                        )
                    }
                }
            }

            // --- Allergist PDF Export Card ---
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Column {
                            Text(
                                text = "Informe PDF para tu alergólogo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Incluye evolución diaria, medicación, síntomas y notas clínicas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !exportAllHistory,
                            onClick = { exportAllHistory = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("pdf_scope_month_button")
                        ) {
                            Text("Este mes (${summary.totalLoggedDays})")
                        }
                        SegmentedButton(
                            selected = exportAllHistory,
                            onClick = { exportAllHistory = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("pdf_scope_all_button")
                        ) {
                            Text("Todo (${allLogs.size})")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    val res = runCatching {
                                        withContext(Dispatchers.IO) {
                                            AllergyPdfExporter.generateReportFile(
                                                context = context,
                                                profile = profile,
                                                logs = exportLogs,
                                                periodTitle = exportPeriodTitle,
                                                fileNameSuffix = exportFileSuffix
                                            )
                                        }
                                    }
                                    isExporting = false
                                    res.onSuccess { pdf ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, pdf.contentUri)
                                            putExtra(
                                                Intent.EXTRA_SUBJECT,
                                                "Informe de Alergia - $exportPeriodTitle"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Compartir informe PDF")
                                        )
                                    }.onFailure { err ->
                                        onShowMessage("Error al generar PDF: ${err.localizedMessage ?: ""}")
                                    }
                                }
                            },
                            enabled = !isExporting && exportLogs.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_pdf_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir")
                        }

                        OutlinedButton(
                            onClick = {
                                savePdfLauncher.launch("Informe_Alergia_${exportFileSuffix}.pdf")
                            },
                            enabled = !isExporting && exportLogs.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_pdf_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar")
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    val res = runCatching {
                                        withContext(Dispatchers.IO) {
                                            AllergyPdfExporter.generateReportFile(
                                                context = context,
                                                profile = profile,
                                                logs = exportLogs,
                                                periodTitle = exportPeriodTitle,
                                                fileNameSuffix = exportFileSuffix
                                            )
                                        }
                                    }
                                    isExporting = false
                                    res.onSuccess { pdf ->
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(pdf.contentUri, "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(viewIntent)
                                        }.onFailure {
                                            onShowMessage("No hay visor PDF instalado; usa Compartir o Guardar.")
                                        }
                                    }
                                }
                            },
                            enabled = !isExporting && exportLogs.isNotEmpty(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("view_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = "Ver PDF",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (exportLogs.isEmpty()) {
                        Text(
                            text = "Registra al menos un día para habilitar la exportación en PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // --- 2x2 KPI Grid ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Días registrados",
                    value = "${summary.totalLoggedDays} / ${summary.daysInMonth}",
                    subtitle = "en el mes",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Nivel medio",
                    value = if (summary.totalLoggedDays > 0) {
                        String.format(Locale.US, "%.1f / 5", summary.averageSeverity)
                    } else "—",
                    subtitle = if (summary.totalLoggedDays > 0) {
                        AllergyCatalog.severityShortLabels[summary.averageSeverity.toInt().coerceIn(1, 5)] ?: ""
                    } else "sin datos",
                    accent = if (summary.totalLoggedDays > 0) {
                        severityColor(summary.averageSeverity.toInt().coerceIn(1, 5))
                    } else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Con medicación",
                    value = "${summary.medicationDays} días",
                    subtitle = "${summary.medicationRatePercent}% de los días",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Días intensos (4-5)",
                    value = "${summary.highSeverityDays}",
                    subtitle = "molestia alta/crisis",
                    accent = severityColor(4),
                    modifier = Modifier.weight(1f)
                )
            }

            // --- Monthly Calendar Heatmap ---
            MonthlyCalendarCard(
                monthKey = selectedMonthKey,
                summary = summary,
                onDayClick = { dateKey -> selectedDayDetailDateKey = dateKey }
            )

            // --- Daily Severity Bar Chart ---
            if (summary.logs.isNotEmpty()) {
                DailyTrendChartCard(summary = summary)
            }

            // --- Breakdown: Symptoms, Medications, Triggers ---
            FrequencyCard(
                title = "Síntomas más frecuentes",
                items = summary.topSymptoms,
                totalDays = summary.totalLoggedDays.coerceAtLeast(1),
                barColor = MaterialTheme.colorScheme.tertiary,
                emptyText = "No hay síntomas registrados este mes."
            )

            FrequencyCard(
                title = "Medicación utilizada",
                items = summary.topMedications,
                totalDays = summary.totalLoggedDays.coerceAtLeast(1),
                barColor = MaterialTheme.colorScheme.primary,
                emptyText = "No se registró medicación este mes."
            )

            FrequencyCard(
                title = "Desencadenantes habituales",
                items = summary.topTriggers,
                totalDays = summary.totalLoggedDays.coerceAtLeast(1),
                barColor = MaterialTheme.colorScheme.secondary,
                emptyText = "No hay desencadenantes registrados este mes."
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // --- Day Detail Bottom Sheet ---
    val detailDateKey = selectedDayDetailDateKey
    if (detailDateKey != null) {
        val log = allLogs.firstOrNull { it.dateKey == detailDateKey }
        ModalBottomSheet(
            onDismissRequest = { selectedDayDetailDateKey = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = DateUtils.formatDisplayDate(detailDateKey),
                    style = MaterialTheme.typography.titleLarge
                )
                if (log == null) {
                    Text(
                        text = "No hay registro guardado para este día.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            selectedDayDetailDateKey = null
                            onEditDate(detailDateKey)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Registrar este día")
                    }
                } else {
                    val sev = log.severityLevel.toInt().coerceIn(1, 5)
                    Surface(
                        color = severityColor(sev).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(severityColor(sev))
                            )
                            Text(
                                text = "Nivel $sev/5 · ${AllergyCatalog.severityTitles[sev] ?: ""}",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }

                    Text(
                        text = if (log.tookMedication) {
                            "Medicación: ${log.medications.joinToString(", ").ifBlank { "Sí" }}" +
                                if (log.medicationNotes.isNotBlank()) " (${log.medicationNotes})" else ""
                        } else {
                            "Medicación: No tomó"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (log.symptoms.isNotEmpty()) {
                        Text(
                            text = "Síntomas: ${log.symptoms.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (log.triggers.isNotEmpty()) {
                        Text(
                            text = "Desencadenantes: ${log.triggers.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (log.notes.isNotBlank()) {
                        Text(
                            text = "Notas: ${log.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider()
                    Button(
                        onClick = {
                            selectedDayDetailDateKey = null
                            onEditDate(detailDateKey)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Editar este día")
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonthlyCalendarCard(
    monthKey: String,
    summary: MonthlySummaryStats,
    onDayClick: (String) -> Unit
) {
    val firstOffset = remember(monthKey) { DateUtils.firstWeekdayOffsetMondayFirst(monthKey) }
    val daysInMonth = summary.daysInMonth
    val todayKey = DateUtils.todayDateKey()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Calendario de intensidad",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("L", "M", "X", "J", "V", "S", "D").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val totalCells = firstOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - firstOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val log = summary.logsByDay[dayNum]
                            val dateKey = DateUtils.buildDateKeyForDay(monthKey, dayNum)
                            val isFuture = dateKey > todayKey
                            val isToday = dateKey == todayKey
                            val sev = log?.severityLevel?.toInt()?.coerceIn(1, 5)

                            val bg = when {
                                sev != null -> severityColor(sev).copy(alpha = 0.22f)
                                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val borderModifier = if (isToday) {
                                Modifier.border(
                                    1.5.dp,
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(10.dp)
                                )
                            } else {
                                Modifier
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .then(borderModifier)
                                    .clickable(enabled = !isFuture) { onDayClick(dateKey) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (sev != null || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isFuture) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (log != null) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(severityColor(sev ?: 1))
                                            )
                                            if (log.tookMedication) {
                                                Icon(
                                                    imageVector = Icons.Filled.Medication,
                                                    contentDescription = "Con medicación",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(9.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                (1..5).forEach { lvl ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(severityColor(lvl))
                        )
                        Text(
                            text = "$lvl",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Medication,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Medicación",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyTrendChartCard(summary: MonthlySummaryStats) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Evolución del nivel de alergia",
                style = MaterialTheme.typography.titleMedium
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val levels = 5
                val stepY = size.height / levels
                for (i in 1..levels) {
                    val y = size.height - i * stepY
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val days = summary.daysInMonth.coerceAtLeast(1)
                val slotW = size.width / days
                val barW = (slotW * 0.62f).coerceIn(3.dp.toPx(), 12.dp.toPx())

                for (day in 1..days) {
                    val log = summary.logsByDay[day] ?: continue
                    val sev = log.severityLevel.toInt().coerceIn(1, 5)
                    val barH = (sev / 5f) * size.height
                    val left = (day - 1) * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = severityColor(sev),
                        topLeft = Offset(left, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Día 1",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Día ${summary.daysInMonth / 2}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Día ${summary.daysInMonth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FrequencyCard(
    title: String,
    items: List<Pair<String, Int>>,
    totalDays: Int,
    barColor: Color,
    emptyText: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            if (items.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.take(6).forEach { (label, count) ->
                    val fraction = (count.toFloat() / totalDays.toFloat()).coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$count ${if (count == 1) "día" else "días"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    }
                }
            }
        }
    }
}
