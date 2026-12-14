package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AllergyRepository
import com.example.data.ReminderPreferences
import com.example.model.AllergyLog
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.notifications.DailyReminderScheduler
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonthlySummaryStats(
    val monthKey: String,
    val logs: List<AllergyLog>,
    val daysInMonth: Int,
    val totalLoggedDays: Int,
    val averageSeverity: Double,
    val medicationDays: Int,
    val medicationRatePercent: Int,
    val highSeverityDays: Int,
    val logsByDay: Map<Int, AllergyLog>,
    val topSymptoms: List<Pair<String, Int>>,
    val topMedications: List<Pair<String, Int>>,
    val topTriggers: List<Pair<String, Int>>
)

class AllergyViewModel(
    private val repository: AllergyRepository,
    private val currentUserId: String,
    private val defaultDisplayName: String,
    private val reminderPreferences: ReminderPreferences
) : ViewModel() {

    val logsState: StateFlow<UiState<List<AllergyLog>>> = repository.observeAllergyLogs(currentUserId)
        .map<List<AllergyLog>, UiState<List<AllergyLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing allergy logs", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudieron cargar los registros."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "No se pudo cargar tu perfil."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, defaultDisplayName)
        }
    }

    fun selectDateKey(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftSelectedDate(deltaDays: Int) {
        val shifted = DateUtils.shiftDate(_selectedDateKey.value, deltaDays)
        val today = DateUtils.todayDateKey()
        if (shifted <= today) {
            _selectedDateKey.value = shifted
        }
    }

    fun shiftSelectedMonth(deltaMonths: Int) {
        _selectedMonthKey.value = DateUtils.shiftMonth(_selectedMonthKey.value, deltaMonths)
    }

    fun selectMonthKey(monthKey: String) {
        _selectedMonthKey.value = monthKey
    }

    fun saveDailyLog(
        dateKey: String,
        severityLevel: Int,
        tookMedication: Boolean,
        medications: List<String>,
        medicationNotes: String,
        symptoms: List<String>,
        triggers: List<String>,
        notes: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val log = AllergyLog(
                userId = currentUserId,
                dateKey = dateKey,
                monthKey = dateKey.take(7),
                severityLevel = severityLevel.coerceIn(1, 5).toLong(),
                tookMedication = tookMedication,
                medications = medications,
                medicationNotes = medicationNotes,
                symptoms = symptoms,
                triggers = triggers,
                notes = notes
            )
            val result = repository.saveAllergyLog(log)
            _isSaving.value = false
            onComplete(result)
        }
    }

    fun deleteDailyLog(dateKey: String, onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteAllergyLog(dateKey)
            _isSaving.value = false
            onComplete(result)
        }
    }

    fun saveProfileAndReminder(
        appContext: Context,
        patientName: String,
        knownAllergies: String,
        allergistName: String,
        regularMedications: List<String>,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val profile = UserProfile(
                userId = currentUserId,
                patientName = patientName,
                knownAllergies = knownAllergies,
                allergistName = allergistName,
                regularMedications = regularMedications,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour.toLong(),
                reminderMinute = reminderMinute.toLong()
            )
            val result = repository.saveUserProfile(profile)
            if (result.isSuccess) {
                reminderPreferences.saveSettings(reminderEnabled, reminderHour, reminderMinute)
                if (reminderEnabled) {
                    DailyReminderScheduler.scheduleDailyReminder(appContext, reminderHour, reminderMinute)
                } else {
                    DailyReminderScheduler.cancelDailyReminder(appContext)
                }
            }
            _isSaving.value = false
            onComplete(result)
        }
    }

    fun syncReminderLocally(
        appContext: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        viewModelScope.launch {
            reminderPreferences.saveSettings(enabled, hour, minute)
            if (enabled) {
                DailyReminderScheduler.scheduleDailyReminder(appContext, hour, minute)
            } else {
                DailyReminderScheduler.cancelDailyReminder(appContext)
            }
        }
    }

    companion object {
        private const val TAG = "AllergyViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun computeMonthlySummary(monthKey: String, allLogs: List<AllergyLog>): MonthlySummaryStats {
            val monthLogs = allLogs
                .filter { it.monthKey == monthKey }
                .sortedBy { it.dateKey }
            val daysInMonth = DateUtils.daysInMonth(monthKey)
            val totalLogged = monthLogs.size
            val avgSeverity = if (totalLogged > 0) {
                monthLogs.map { it.severityLevel.toDouble() }.average()
            } else {
                0.0
            }
            val medDays = monthLogs.count { it.tookMedication }
            val medPercent = if (totalLogged > 0) (medDays * 100) / totalLogged else 0
            val highDays = monthLogs.count { it.severityLevel >= 4L }

            val logsByDay = monthLogs.mapNotNull { log ->
                val day = log.dateKey.takeLast(2).toIntOrNull()
                if (day != null) day to log else null
            }.toMap()

            val topSymptoms = monthLogs.flatMap { it.symptoms }
                .groupingBy { it }.eachCount()
                .entries.sortedByDescending { it.value }
                .map { it.key to it.value }

            val topMeds = monthLogs.flatMap { it.medications }
                .groupingBy { it }.eachCount()
                .entries.sortedByDescending { it.value }
                .map { it.key to it.value }

            val topTriggers = monthLogs.flatMap { it.triggers }
                .groupingBy { it }.eachCount()
                .entries.sortedByDescending { it.value }
                .map { it.key to it.value }

            return MonthlySummaryStats(
                monthKey = monthKey,
                logs = monthLogs,
                daysInMonth = daysInMonth,
                totalLoggedDays = totalLogged,
                averageSeverity = avgSeverity,
                medicationDays = medDays,
                medicationRatePercent = medPercent,
                highSeverityDays = highDays,
                logsByDay = logsByDay,
                topSymptoms = topSymptoms,
                topMedications = topMeds,
                topTriggers = topTriggers
            )
        }
    }
}
