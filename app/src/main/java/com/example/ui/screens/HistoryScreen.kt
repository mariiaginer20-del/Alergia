package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AllergyCatalog
import com.example.model.AllergyLog
import com.example.model.UserProfile
import com.example.pdf.AllergyPdfExporter
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.PastelOliveSoft
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelYellowSoft
import com.example.ui.theme.WarmCreamBg
import com.example.ui.theme.severityColor
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class HistoryFilter(val label: String) {
    ALL("Todos"),
    HIGH_SEVERITY("Nivel 3–5"),
    WITH_MEDICATION("Con medicación")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    allLogs: List<AllergyLog>,
    profile: UserProfile?,
    onEditDate: (String) -> Unit,
    onDeleteLog: (String) -> Unit,
    onGoToToday: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var pendingDeleteDateKey by remember { mutableStateOf<String?>(null) }

    val filteredLogs = remember(allLogs, filter) {
        when (filter) {
            HistoryFilter.ALL -> allLogs
            HistoryFilter.HIGH_SEVERITY -> allLogs.filter { it.severityLevel >= 3L }
            HistoryFilter.WITH_MEDICATION -> allLogs.filter { it.tookMedication }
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
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Historial",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${allLogs.size} ${if (allLogs.size == 1) "día registrado" else "días registrados"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (allLogs.isNotEmpty()) {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = runCatching {
                                    withContext(Dispatchers.IO) {
                                        AllergyPdfExporter.generateReportFile(
                                            context = context,
                                            profile = profile,
                                            logs = allLogs,
                                            periodTitle = "Historial completo",
                                            fileNameSuffix = "Completo"
                                        )
                                    }
                                }
                                res.onSuccess { pdf ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, pdf.contentUri)
                                        putExtra(Intent.EXTRA_SUBJECT, "Historial completo de alergia")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Exportar todo el historial en PDF")
                                    )
                                }.onFailure {
                                    onShowMessage("Error al generar el PDF.")
                                }
                            }
                        },
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CharcoalInk,
                            contentColor = WarmCreamBg
                        ),
                        modifier = Modifier.testTag("history_export_all_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF completo", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { option ->
                    val selected = filter == option
                    Surface(
                        onClick = { filter = option },
                        shape = RoundedCornerShape(50.dp),
                        color = if (selected) PastelPink else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            if (selected) CharcoalInk else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) CharcoalInk else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredLogs.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(PastelYellowSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EventNote,
                                contentDescription = null,
                                tint = CharcoalInk,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = if (allLogs.isEmpty()) "Aún no hay registros diarios"
                            else "No hay días con este filtro",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (allLogs.isEmpty()) {
                                "Anota tu nivel de alergia de hoy para empezar tu seguimiento mensual."
                            } else {
                                "Prueba seleccionando otro filtro arriba."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (allLogs.isEmpty()) {
                            Button(
                                onClick = onGoToToday,
                                shape = RoundedCornerShape(50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CharcoalInk,
                                    contentColor = WarmCreamBg
                                ),
                                modifier = Modifier.testTag("empty_history_register_today_button")
                            ) {
                                Text("Registrar hoy")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredLogs, key = { it.dateKey }) { log ->
                        val sev = log.severityLevel.toInt().coerceIn(1, 5)
                        val sevColor = severityColor(sev)

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditDate(log.dateKey) }
                                .testTag("history_card_${log.dateKey}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(sevColor.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$sev",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = CharcoalInk,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = DateUtils.formatDisplayDate(log.dateKey),
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = AllergyCatalog.severityTitles[sev] ?: "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row {
                                        IconButton(
                                            onClick = { onEditDate(log.dateKey) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Editar registro",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteDateKey = log.dateKey },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Eliminar registro",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (log.tookMedication) {
                                    Surface(
                                        color = PastelYellowSoft,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Medication,
                                                contentDescription = null,
                                                tint = CharcoalInk,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = buildString {
                                                    append(log.medications.joinToString(", ").ifBlank { "Tomó medicación" })
                                                    if (log.medicationNotes.isNotBlank()) append(" · ${log.medicationNotes}")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CharcoalInk
                                            )
                                        }
                                    }
                                }

                                if (log.symptoms.isNotEmpty() || log.triggers.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        log.symptoms.forEach { symptom ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                shape = RoundedCornerShape(50.dp)
                                            ) {
                                                Text(
                                                    text = symptom,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        log.triggers.forEach { trigger ->
                                            Surface(
                                                color = PastelOliveSoft,
                                                shape = RoundedCornerShape(50.dp)
                                            ) {
                                                Text(
                                                    text = trigger,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CharcoalInk,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (log.notes.isNotBlank()) {
                                    Text(
                                        text = log.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(92.dp)) }
                }
            }
        }
    }

    val deleteKey = pendingDeleteDateKey
    if (deleteKey != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteDateKey = null },
            title = { Text("¿Eliminar registro?") },
            text = { Text("Se borrará el registro del ${DateUtils.formatShortDate(deleteKey)}.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLog(deleteKey)
                        pendingDeleteDateKey = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDateKey = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
