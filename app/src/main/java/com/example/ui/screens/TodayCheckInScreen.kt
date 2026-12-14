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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.example.ui.theme.severityColor
import com.example.util.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayCheckInScreen(
    selectedDateKey: String,
    existingLog: AllergyLog?,
    profile: UserProfile?,
    isSaving: Boolean,
    onShiftDate: (Int) -> Unit,
    onSelectToday: () -> Unit,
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

    // Form state synced whenever dateKey or existingLog changes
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

    // Custom chip dialogs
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

    LaunchedEffect(hasNotificationPermission, profile?.reminderEnabled) {
        if (hasNotificationPermission && (profile?.reminderEnabled != false)) {
            val hour = (profile?.reminderHour ?: 20L).toInt()
            val minute = (profile?.reminderMinute ?: 0L).toInt()
            DailyReminderScheduler.scheduleDailyReminder(context, hour, minute)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- Date Selector Header Card ---
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftDate(-1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("prev_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Día anterior"
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isToday) "Registro de hoy" else "Registro del día",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = DateUtils.formatDisplayDate(selectedDateKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }

                        IconButton(
                            onClick = { onShiftDate(1) },
                            enabled = !isToday,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("next_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Día siguiente"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (existingLog != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Ya registrado · Puedes editarlo",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = if (isToday) "Pendiente de registrar hoy" else "Sin registro este día",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (!isToday) {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = onSelectToday,
                                modifier = Modifier.testTag("jump_to_today_button")
                            ) {
                                Text("Ir a hoy")
                            }
                        }
                    }
                }
            }

            // --- Runtime Notification Permission Prompt (Android 13+) ---
            if (!hasNotificationPermission && !dismissPermissionBanner && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Activa tu recordatorio diario",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "Para avisarte cada día y no olvidar registrar cómo llevas la alergia, necesitamos permiso de notificaciones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.testTag("enable_notifications_button")
                            ) {
                                Text("Permitir avisos")
                            }
                            TextButton(onClick = { dismissPermissionBanner = true }) {
                                Text("Ahora no")
                            }
                        }
                    }
                }
            }

            // --- 1. Severity Level Card ---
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "1. Nivel de alergia",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..5).forEach { level ->
                            val selected = severityLevel == level
                            val levelColor = severityColor(level)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { severityLevel = level }
                                    .minimumInteractiveComponentSize()
                                    .testTag("severity_level_$level"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) levelColor.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) levelColor else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) levelColor else levelColor.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$level",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = AllergyCatalog.severityShortLabels[level] ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = severityColor(severityLevel).copy(alpha = 0.10f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = AllergyCatalog.severityTitles[severityLevel] ?: "",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = AllergyCatalog.severityDescriptions[severityLevel] ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // --- 2. Medication Card ---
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "2. ¿Has tomado medicación?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !tookMedication,
                            onClick = { tookMedication = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("medication_no_button")
                        ) {
                            Text("No he tomado")
                        }
                        SegmentedButton(
                            selected = tookMedication,
                            onClick = { tookMedication = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("medication_yes_button")
                        ) {
                            Text("Sí, he tomado")
                        }
                    }

                    AnimatedVisibility(
                        visible = tookMedication,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "¿Qué has tomado?",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableMeds.forEach { med ->
                                    val isSelected = med in selectedMeds
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            if (isSelected) selectedMeds.remove(med)
                                            else if (selectedMeds.size < 15) selectedMeds.add(med)
                                        },
                                        label = { Text(med) },
                                        leadingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                                OutlinedButton(
                                    onClick = { customMedDialogOpen = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("add_custom_med_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Otro")
                                }
                            }

                            OutlinedTextField(
                                value = medicationNotes,
                                onValueChange = { if (it.length <= 300) medicationNotes = it },
                                label = { Text("Dosis u hora (opcional)") },
                                placeholder = { Text("Ej: 1 comprimido por la mañana, 2 pulverizaciones") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("medication_notes_input"),
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                    }
                }
            }

            // --- 3. Symptoms Card ---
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
                        text = "3. ¿Qué síntomas tienes?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableSymptoms.forEach { symptom ->
                            val isSelected = symptom in selectedSymptoms
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedSymptoms.remove(symptom)
                                    else if (selectedSymptoms.size < 20) selectedSymptoms.add(symptom)
                                },
                                label = { Text(symptom) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                        OutlinedButton(
                            onClick = { customSymptomDialogOpen = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_custom_symptom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Otro síntoma")
                        }
                    }
                }
            }

            // --- 4. Triggers & Notes Card ---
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
                        text = "4. Posibles desencadenantes y notas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableTriggers.forEach { trigger ->
                            val isSelected = trigger in selectedTriggers
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedTriggers.remove(trigger)
                                    else if (selectedTriggers.size < 15) selectedTriggers.add(trigger)
                                },
                                label = { Text(trigger) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                        OutlinedButton(
                            onClick = { customTriggerDialogOpen = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_custom_trigger_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Otro")
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 1000) notes = it },
                        label = { Text("Observaciones del día (opcional)") },
                        placeholder = { Text("Ej: Peor al salir por la tarde, viento fuerte, dormí peor...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_notes_input"),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            // --- Save Button ---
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
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = if (existingLog != null) "Actualizar registro" else "Guardar registro",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (customMedDialogOpen) {
        AddCustomChipDialog(
            title = "Añadir medicamento",
            placeholder = "Ej: Bilastina 20 mg",
            onDismiss = { customMedDialogOpen = false },
            onConfirm = { text ->
                if (text !in selectedMeds && selectedMeds.size < 15) {
                    selectedMeds.add(text)
                }
                customMedDialogOpen = false
            }
        )
    }

    if (customSymptomDialogOpen) {
        AddCustomChipDialog(
            title = "Añadir síntoma",
            placeholder = "Ej: Presión en senos nasales",
            onDismiss = { customSymptomDialogOpen = false },
            onConfirm = { text ->
                if (text !in selectedSymptoms && selectedSymptoms.size < 20) {
                    selectedSymptoms.add(text)
                }
                customSymptomDialogOpen = false
            }
        )
    }

    if (customTriggerDialogOpen) {
        AddCustomChipDialog(
            title = "Añadir desencadenante",
            placeholder = "Ej: Limpieza o humedad",
            onDismiss = { customTriggerDialogOpen = false },
            onConfirm = { text ->
                if (text !in selectedTriggers && selectedTriggers.size < 15) {
                    selectedTriggers.add(text)
                }
                customTriggerDialogOpen = false
            }
        )
    }
}

@Composable
private fun AddCustomChipDialog(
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
                enabled = value.trim().isNotEmpty()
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
