package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.example.notifications.DailyReminderScheduler
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    userEmail: String?,
    isSaving: Boolean,
    onSaveProfileAndReminder: (
        patientName: String,
        knownAllergies: String,
        allergistName: String,
        regularMedications: List<String>,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int
    ) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var hasPermission by remember {
        mutableStateOf(DailyReminderScheduler.hasNotificationPermission(context))
    }

    var reminderEnabled by remember(profile?.updatedAt) {
        mutableStateOf(profile?.reminderEnabled ?: true)
    }
    var reminderHour by remember(profile?.updatedAt) {
        mutableIntStateOf((profile?.reminderHour ?: 20L).toInt().coerceIn(0, 23))
    }
    var reminderMinute by remember(profile?.updatedAt) {
        mutableIntStateOf((profile?.reminderMinute ?: 0L).toInt().coerceIn(0, 59))
    }

    var patientName by remember(profile?.updatedAt) {
        mutableStateOf(profile?.patientName ?: "")
    }
    var knownAllergies by remember(profile?.updatedAt) {
        mutableStateOf(profile?.knownAllergies ?: "")
    }
    var allergistName by remember(profile?.updatedAt) {
        mutableStateOf(profile?.allergistName ?: "")
    }
    val regularMeds = remember(profile?.updatedAt) {
        mutableStateListOf<String>().apply {
            profile?.regularMedications?.let { addAll(it) }
        }
    }

    var showTimePicker by remember { mutableStateOf(false) }
    var showAddRegularMedDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            DailyReminderScheduler.scheduleDailyReminder(context, reminderHour, reminderMinute)
            onShowMessage("Notificaciones activadas. Aviso diario programado a las ${DateUtils.formatTime(reminderHour, reminderMinute)}.")
        } else {
            onShowMessage("Sin permiso de notificaciones no podremos enviarte el aviso diario.")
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
            Text(
                text = "Ajustes y perfil clínico",
                style = MaterialTheme.typography.headlineSmall
            )

            // --- Daily Notification Reminder Card ---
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
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Recordatorio diario",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notificación diaria",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Te recuerda anotar tu nivel, medicación y síntomas cada día",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { checked ->
                                reminderEnabled = checked
                                if (checked && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.testTag("reminder_enabled_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Hora del aviso: ${DateUtils.formatTime(reminderHour, reminderMinute)}",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            enabled = reminderEnabled,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("pick_reminder_time_button")
                        ) {
                            Text("Cambiar hora")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Permitir notificaciones")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val shown = DailyReminderScheduler.showReminderNotification(context)
                                    if (shown) {
                                        onShowMessage("Notificación de prueba enviada.")
                                    } else {
                                        onShowMessage("Activa el permiso de notificaciones en los ajustes del sistema.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_notification_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Probar notificación ahora")
                            }
                        }
                    }
                }
            }

            // --- Patient Clinical Info Card ---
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
                            imageVector = Icons.Filled.MedicalInformation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Datos para tu informe PDF",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedTextField(
                        value = patientName,
                        onValueChange = { if (it.length <= 80) patientName = it },
                        label = { Text("Nombre del paciente") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("patient_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = knownAllergies,
                        onValueChange = { if (it.length <= 300) knownAllergies = it },
                        label = { Text("Alergias conocidas o diagnóstico") },
                        placeholder = { Text("Ej: Polen de gramíneas, olivo, ácaros del polvo") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("known_allergies_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = allergistName,
                        onValueChange = { if (it.length <= 80) allergistName = it },
                        label = { Text("Nombre de tu alergólogo (opcional)") },
                        placeholder = { Text("Ej: Dra. Martínez") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("allergist_name_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Text(
                        text = "Tu medicación habitual (accesos rápidos)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        regularMeds.forEach { med ->
                            InputChip(
                                selected = true,
                                onClick = { regularMeds.remove(med) },
                                label = { Text(med) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Quitar $med",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddRegularMedDialog = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Añadir")
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfileAndReminder(
                                patientName,
                                knownAllergies,
                                allergistName,
                                regularMeds.toList(),
                                reminderEnabled,
                                reminderHour,
                                reminderMinute
                            )
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_settings_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Guardar perfil y recordatorio")
                        }
                    }
                }
            }

            // --- Account Card ---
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
                        text = "Cuenta sincronizada",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = userEmail?.takeIf { it.isNotBlank() } ?: "Sesión activa con Google",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cerrar sesión")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Hora del recordatorio diario") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        reminderHour = timePickerState.hour
                        reminderMinute = timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showAddRegularMedDialog) {
        var newMed by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddRegularMedDialog = false },
            title = { Text("Añadir medicación habitual") },
            text = {
                OutlinedTextField(
                    value = newMed,
                    onValueChange = { if (it.length <= 60) newMed = it },
                    placeholder = { Text("Ej: Ebastina 10 mg") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newMed.trim()
                        if (trimmed.isNotEmpty() && trimmed !in regularMeds && regularMeds.size < 15) {
                            regularMeds.add(trimmed)
                        }
                        showAddRegularMedDialog = false
                    },
                    enabled = newMed.trim().isNotEmpty()
                ) {
                    Text("Añadir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRegularMedDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
