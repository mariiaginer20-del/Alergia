package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.WarmCreamBg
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
            onShowMessage("Notificaciones activadas a las ${DateUtils.formatTime(reminderHour, reminderMinute)}.")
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
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Ajustes y perfil",
                style = MaterialTheme.typography.headlineMedium
            )

            // --- Notification Reminder Card (styled after Screenshot 2!) ---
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
                        text = "Notificación diaria",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { checked ->
                                reminderEnabled = checked
                                if (checked && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = WarmCreamBg,
                                checkedTrackColor = CharcoalInk,
                                uncheckedThumbColor = CharcoalInk,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier.testTag("reminder_enabled_switch")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Activar recordatorio",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Aviso diario para registrar alergia y síntomas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Dropdown-style time pill matching Screenshot 2's "At 10:00 ⌄"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { if (reminderEnabled) showTimePicker = true },
                            shape = RoundedCornerShape(50.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("pick_reminder_time_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "A las ${DateUtils.formatTime(reminderHour, reminderMinute)}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Cambiar hora",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val shown = DailyReminderScheduler.showReminderNotification(context)
                                    if (shown) onShowMessage("Notificación de prueba enviada.")
                                    else onShowMessage("Activa el permiso de notificaciones en los ajustes del sistema.")
                                }
                            },
                            shape = RoundedCornerShape(50.dp),
                            color = PastelYellow,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("test_notification_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = CharcoalInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        "Permitir"
                                    } else {
                                        "Probar aviso"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CharcoalInk
                                )
                            }
                        }
                    }
                }
            }

            // --- Patient Clinical Info Card ---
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
                        text = "Datos para tu informe PDF",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = patientName,
                        onValueChange = { if (it.length <= 80) patientName = it },
                        label = { Text("Nombre del paciente") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("patient_name_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = CharcoalInk
                        )
                    )

                    OutlinedTextField(
                        value = knownAllergies,
                        onValueChange = { if (it.length <= 300) knownAllergies = it },
                        label = { Text("Alergias conocidas o diagnóstico") },
                        placeholder = { Text("Ej: Gramíneas, olivo, ácaros") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("known_allergies_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = CharcoalInk
                        )
                    )

                    OutlinedTextField(
                        value = allergistName,
                        onValueChange = { if (it.length <= 80) allergistName = it },
                        label = { Text("Alergólogo (opcional)") },
                        placeholder = { Text("Ej: Dra. Martínez") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("allergist_name_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = CharcoalInk
                        )
                    )

                    Text(
                        text = "Tu medicación habitual",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        regularMeds.forEach { med ->
                            Surface(
                                onClick = { regularMeds.remove(med) },
                                shape = RoundedCornerShape(50.dp),
                                color = PastelPink
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(med, style = MaterialTheme.typography.labelMedium, color = CharcoalInk)
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Quitar $med",
                                        tint = CharcoalInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = { showAddRegularMedDialog = true },
                            shape = RoundedCornerShape(50.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text("Añadir", style = MaterialTheme.typography.labelMedium)
                            }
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
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CharcoalInk,
                            contentColor = WarmCreamBg
                        )
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PastelPink,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Guardar perfil y recordatorio")
                        }
                    }
                }
            }

            // --- Account Card ---
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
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

            Spacer(modifier = Modifier.height(92.dp))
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
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CharcoalInk,
                        contentColor = WarmCreamBg
                    )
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
                    enabled = newMed.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CharcoalInk,
                        contentColor = WarmCreamBg
                    )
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
