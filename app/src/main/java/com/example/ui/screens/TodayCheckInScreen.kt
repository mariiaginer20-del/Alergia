package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AllergyCatalog
import com.example.model.AllergyLog
import com.example.model.UserProfile
import com.example.notifications.DailyReminderScheduler
import com.example.ui.components.EditorialCircleIconButton
import com.example.ui.components.PastelHighlightsGrid
import com.example.ui.components.WeekDayStrip
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.PastelOlive
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelPinkSoft
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.WarmCreamBg
import com.example.ui.theme.severityColor
import com.example.util.DateUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayCheckInScreen(
    selectedDateKey: String,
    existingLog: AllergyLog?,
    allLogs: List<AllergyLog>,
    profile: UserProfile?,
    isSaving: Boolean,
    onSelectDate: (String) -> Unit,
    onShiftDate: (Int) -> Unit,
    onSelectToday: () -> Unit,
    onOpenSummaryTab: () -> Unit,
    onSaveLog: (
        dateKey: String,
        severityLevel: Int,
        tookMedication: Boolean,
        medications: List<String>,
        medicationNotes: String,
        symptoms: List<String>,
        triggers: List<String>,
        notes: String
    ) -> Unit,
    onReminderPermissionGranted: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val todayKey = DateUtils.todayDateKey()
    val isToday = selectedDateKey == todayKey

    var hasNotificationPermission by remember {
        mutableStateOf(DailyReminderScheduler.hasNotificationPermission(context))
    }
    var dismissPermissionBanner by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            val hour = (profile?.reminderHour ?: 20L).toInt()
            val minute = (profile?.reminderMinute ?: 0L).toInt()
            onReminderPermissionGranted(hour, minute)
        }
    }

    var severityLevel by remember(selectedDateKey, existingLog?.updatedAt) {
        mutableIntStateOf((existingLog?.severityLevel ?: 1L).toInt().coerceIn(1, 5))
    }
    var tookMedication by remember(selectedDateKey, existingLog?.updatedAt) {
        mutableStateOf(existingLog?.tookMedication ?: false)
    }
    val selectedMeds = remember(selectedDateKey, existingLog?.updatedAt) {
        mutableStateListOf<String>().apply {
            existingLog?.medications?.let { addAll(it) }
        }
    }
    var medicationNotes by remember(selectedDateKey, existingLog?.updatedAt) {
        mutableStateOf(existingLog?.medicationNotes ?: "")
    }
    val selectedSymptoms = remember(selectedDateKey, existingLog?.updatedAt) {
        mutableStateListOf<String>().apply {
            existingLog?.symptoms?.let { addAll(it) }
        }
    }
    val selectedTriggers = remember(selectedDateKey, existingLog?.updatedAt) {
        mutableStateListOf<String>().apply {
            existingLog?.triggers?.let { addAll(it) }
        }
    }
    var notes by remember(selectedDateKey, existingLog?.updatedAt) {
        mutableStateOf(existingLog?.notes ?: "")
    }

    var customMedDialogOpen by remember { mutableStateOf(false) }
    var customSymptomDialogOpen by remember { mutableStateOf(false) }
    var customTriggerDialogOpen by remember { mutableStateOf(false) }

    val availableMeds = remember(profile?.regularMedications, selectedMeds.toList()) {
        ((profile?.regularMedications ?: emptyList()) + AllergyCatalog.defaultMedications + selectedMeds)
            .distinct()
    }
    val availableSymptoms = remember(selectedSymptoms.toList()) {
        (AllergyCatalog.defaultSymptoms + selectedSymptoms).distinct()
    }
    val availableTriggers = remember(selectedTriggers.toList()) {
        (AllergyCatalog.defaultTriggers + selectedTriggers).distinct()
    }

    val weekDays = remember(selectedDateKey) {
        DateUtils.buildWeekStripEndingTodayOrAround(selectedDateKey)
    }
    val loggedDatesSet = remember(allLogs) {
        allLogs.map { it.dateKey }.toSet()
    }
    val currentMonthCount = remember(allLogs) {
        val m = DateUtils.currentMonthKey()
        allLogs.count { it.monthKey == m }
    }

    LaunchedEffect(hasNotificationPermission, profile?.reminderEnabled) {
        if (hasNotificationPermission && (profile?.reminderEnabled != false)) {
            val hour = (profile?.reminderHour ?: 20L).toInt()
            val minute = (profile?.reminderMinute ?: 0L).toInt()
            DailyReminderScheduler.scheduleDailyReminder(context, hour, minute)
        }
    }

    val firstName = profile?.patientName
        ?.trim()
        ?.split(" ")
        ?.firstOrNull()
        ?.takeIf { it.isNotBlank() }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- Top Editorial Header Row ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                EditorialCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Día anterior",
                    onClick = { onShiftDate(-1) },
                    modifier = Modifier.testTag("prev_day_button")
                )

                Surface(
                    color = PastelPink,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.clickable { onSelectToday() }
                ) {
                    Text(
                        text = if (isToday) "Hoy · ${DateUtils.formatShortDate(selectedDateKey)}"
                        else DateUtils.formatShortDate(selectedDateKey),
                        style = MaterialTheme.typography.labelLarge,
                        color = CharcoalInk,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }

                EditorialCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Día siguiente",
                    enabled = !isToday,
                    onClick = { onShiftDate(1) },
                    modifier = Modifier.testTag("next_day_button")
                )
            }

            // --- Week Day Strip (like reference MO 11 .. SU 18) ---
            WeekDayStrip(
                days = weekDays,
                selectedDateKey = selectedDateKey,
                loggedDates = loggedDatesSet,
                onSelectDate = onSelectDate
            )

            // --- Hero Greeting & Oversized Score (Screen 1 Signature!) ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (firstName != null) "$firstName, ¿cómo llevas tu alergia?"
                    else "¿Cómo llevas tu alergia hoy?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$severityLevel.0",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = PastelPink,
                        modifier = Modifier
                            .padding(start = 2.dp, top = 6.dp)
                            .size(20.dp)
                    )
                }

                Text(
                    text = "${AllergyCatalog.severityShortLabels[severityLevel]} · " +
                        if (existingLog != null) "guardado" else "sin guardar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Pill CTA + circular quick icons (mirroring "Emergency" + stethoscope + doc icons!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveLog(
                                selectedDateKey,
                                severityLevel,
                                tookMedication,
                                if (tookMedication) selectedMeds.toList() else emptyList(),
                                if (tookMedication) medicationNotes else "",
                                selectedSymptoms.toList(),
                                selectedTriggers.toList(),
                                notes
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CharcoalInk,
                            contentColor = WarmCreamBg
                        ),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("hero_save_pill_button")
                    ) {
                        Text(
                            text = if (existingLog != null) "Actualizar hoy" else "Guardar hoy",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    EditorialCircleIconButton(
                        icon = Icons.Filled.PictureAsPdf,
                        contentDescription = "Ir a exportar PDF",
                        onClick = onOpenSummaryTab,
                        modifier = Modifier.testTag("hero_pdf_shortcut_button")
                    )

                    EditorialCircleIconButton(
                        icon = Icons.Filled.BarChart,
                        contentDescription = "Ver resumen mensual",
                        onClick = onOpenSummaryTab
                    )
                }
            }

            // --- Runtime Notification Permission Prompt (Android 13+) ---
            if (!hasNotificationPermission && !dismissPermissionBanner && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Surface(
                    color = PastelYellow,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = CharcoalInk
                            )
                            Text(
                                text = "Activa el aviso diario",
                                style = MaterialTheme.typography.titleMedium,
                                color = CharcoalInk
                            )
                        }
                        Text(
                            text = "Recibe un recordatorio cada día para anotar tu nivel, síntomas y medicación.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalInk.copy(alpha = 0.85f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                shape = RoundedCornerShape(50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CharcoalInk,
                                    contentColor = WarmCreamBg
                                ),
                                modifier = Modifier.testTag("enable_notifications_button")
                            ) {
                                Text("Permitir avisos")
                            }
                            TextButton(onClick = { dismissPermissionBanner = true }) {
                                Text("Más tarde", color = CharcoalInk)
                            }
                        }
                    }
                }
            }

            // --- Daily Highlights Pastel Shapes (Screen 1 Signature!) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Resumen del día",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Toca una figura para completar tu registro",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenSummaryTab) {
                    Text("Ver mes", color = MaterialTheme.colorScheme.onBackground)
                }
            }

            PastelHighlightsGrid(
                medValue = if (tookMedication) "${selectedMeds.size.coerceAtLeast(1)} medic." else "Sin medic.",
                medSub = "medicación",
                symptomValue = "${selectedSymptoms.size} sínt.",
                symptomSub = "síntomas",
                severityValue = "$severityLevel / 5",
                severitySub = AllergyCatalog.severityShortLabels[severityLevel] ?: "nivel",
                triggerValue = "$currentMonthCount días",
                triggerSub = "este mes",
                onMedicationClick = { scope.launch { scrollState.animateScrollTo(780) } },
                onSymptomsClick = { scope.launch { scrollState.animateScrollTo(1150) } },
                onSeverityClick = { scope.launch { scrollState.animateScrollTo(520) } },
                onTriggersClick = onOpenSummaryTab
            )

            // --- 1. Severity Stepper & Selector (matching Screenshot 2 Dosage style!) ---
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Nivel de alergia",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = AllergyCatalog.severityTitles[severityLevel] ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Stepper [- 3 +] directly inspired by Screenshot 2's Dosage control
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { if (severityLevel > 1) severityLevel-- },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Bajar nivel", modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = "$severityLevel",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                onClick = { if (severityLevel < 5) severityLevel++ },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Add, contentDescription = "Subir nivel", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Circular numbered level buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (1..5).forEach { level ->
                            val selected = severityLevel == level
                            val dotColor = severityColor(level)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { severityLevel = level }
                                    .padding(vertical = 4.dp)
                                    .testTag("severity_level_$level")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) CharcoalInk
                                            else dotColor.copy(alpha = 0.25f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$level",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PastelPink else CharcoalInk
                                    )
                                }
                                Text(
                                    text = AllergyCatalog.severityShortLabels[level] ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        color = PastelYellow.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = AllergyCatalog.severityDescriptions[severityLevel] ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalInk,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // --- 2. Medication Card ---
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "¿Has tomado medicación?",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditorialTogglePill(
                            label = "No he tomado",
                            selected = !tookMedication,
                            selectedBg = CharcoalInk,
                            selectedText = WarmCreamBg,
                            onClick = { tookMedication = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("medication_no_button")
                        )
                        EditorialTogglePill(
                            label = "Sí, he tomado",
                            selected = tookMedication,
                            selectedBg = PastelPink,
                            selectedText = CharcoalInk,
                            onClick = { tookMedication = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("medication_yes_button")
                        )
                    }

                    AnimatedVisibility(
                        visible = tookMedication,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableMeds.forEach { med ->
                                    val isSelected = med in selectedMeds
                                    EditorialSelectChip(
                                        label = med,
                                        selected = isSelected,
                                        selectedBg = PastelYellow,
                                        onClick = {
                                            if (isSelected) selectedMeds.remove(med)
                                            else if (selectedMeds.size < 15) selectedMeds.add(med)
                                        }
                                    )
                                }
                                EditorialAddChip(
                                    label = "+ Otro",
                                    onClick = { customMedDialogOpen = true },
                                    modifier = Modifier.testTag("add_custom_med_button")
                                )
                            }

                            OutlinedTextField(
                                value = medicationNotes,
                                onValueChange = { if (it.length <= 300) medicationNotes = it },
                                label = { Text("Dosis u hora (opcional)") },
                                placeholder = { Text("Ej: 1 comprimido por la mañana") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("medication_notes_input"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedBorderColor = CharcoalInk
                                )
                            )
                        }
                    }
                }
            }

            // --- 3. Symptoms Card ---
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "¿Qué síntomas tienes?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableSymptoms.forEach { symptom ->
                            val isSelected = symptom in selectedSymptoms
                            EditorialSelectChip(
                                label = symptom,
                                selected = isSelected,
                                selectedBg = PastelPinkSoft,
                                onClick = {
                                    if (isSelected) selectedSymptoms.remove(symptom)
                                    else if (selectedSymptoms.size < 20) selectedSymptoms.add(symptom)
                                }
                            )
                        }
                        EditorialAddChip(
                            label = "+ Otro síntoma",
                            onClick = { customSymptomDialogOpen = true },
                            modifier = Modifier.testTag("add_custom_symptom_button")
                        )
                    }
                }
            }

            // --- 4. Triggers & Notes Card ---
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Desencadenantes y notas",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableTriggers.forEach { trigger ->
                            val isSelected = trigger in selectedTriggers
                            EditorialSelectChip(
                                label = trigger,
                                selected = isSelected,
                                selectedBg = PastelOlive.copy(alpha = 0.55f),
                                onClick = {
                                    if (isSelected) selectedTriggers.remove(trigger)
                                    else if (selectedTriggers.size < 15) selectedTriggers.add(trigger)
                                }
                            )
                        }
                        EditorialAddChip(
                            label = "+ Otro",
                            onClick = { customTriggerDialogOpen = true },
                            modifier = Modifier.testTag("add_custom_trigger_button")
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 1000) notes = it },
                        label = { Text("Observaciones para tu alergólogo") },
                        placeholder = { Text("Ej: Más estornudos al salir al parque, viento...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_notes_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = CharcoalInk
                        )
                    )
                }
            }

            // --- Primary Dark Charcoal Save CTA ---
            Button(
                onClick = {
                    onSaveLog(
                        selectedDateKey,
                        severityLevel,
                        tookMedication,
                        if (tookMedication) selectedMeds.toList() else emptyList(),
                        if (tookMedication) medicationNotes else "",
                        selectedSymptoms.toList(),
                        selectedTriggers.toList(),
                        notes
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_daily_log_button"),
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CharcoalInk,
                    contentColor = WarmCreamBg
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = PastelPink,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = if (existingLog != null) "Actualizar registro" else "Guardar registro",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(92.dp))
        }
    }

    if (customMedDialogOpen) {
        AddCustomEditorialChipDialog(
            title = "Añadir medicamento",
            placeholder = "Ej: Bilastina 20 mg",
            onDismiss = { customMedDialogOpen = false },
            onConfirm = { text ->
                if (text !in selectedMeds && selectedMeds.size < 15) selectedMeds.add(text)
                customMedDialogOpen = false
            }
        )
    }

    if (customSymptomDialogOpen) {
        AddCustomEditorialChipDialog(
            title = "Añadir síntoma",
            placeholder = "Ej: Presión en senos nasales",
            onDismiss = { customSymptomDialogOpen = false },
            onConfirm = { text ->
                if (text !in selectedSymptoms && selectedSymptoms.size < 20) selectedSymptoms.add(text)
                customSymptomDialogOpen = false
            }
        )
    }

    if (customTriggerDialogOpen) {
        AddCustomEditorialChipDialog(
            title = "Añadir desencadenante",
            placeholder = "Ej: Limpieza o humedad",
            onDismiss = { customTriggerDialogOpen = false },
            onConfirm = { text ->
                if (text !in selectedTriggers && selectedTriggers.size < 15) selectedTriggers.add(text)
                customTriggerDialogOpen = false
            }
        )
    }
}

@Composable
private fun EditorialTogglePill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) selectedBg else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) CharcoalInk else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) selectedText else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EditorialSelectChip(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) selectedBg else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CharcoalInk else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = CharcoalInk,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) CharcoalInk else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EditorialAddChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun AddCustomEditorialChipDialog(
    title: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { if (it.length <= 60) value = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = value.trim()
                    if (trimmed.isNotEmpty()) onConfirm(trimmed)
                },
                enabled = value.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CharcoalInk,
                    contentColor = WarmCreamBg
                )
            ) {
                Text("Añadir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
