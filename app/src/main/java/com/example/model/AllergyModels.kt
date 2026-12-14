package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientName: String = "",
    val knownAllergies: String = "",
    val regularMedications: List<String> = emptyList(),
    val allergistName: String = "",
    val reminderEnabled: Boolean = true,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AllergyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val monthKey: String = "",
    val severityLevel: Long = 1L,
    val tookMedication: Boolean = false,
    val medications: List<String> = emptyList(),
    val medicationNotes: String = "",
    val symptoms: List<String> = emptyList(),
    val triggers: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object AllergyCatalog {
    val severityTitles: Map<Int, String> = mapOf(
        1 to "Muy leve / Sin síntomas",
        2 to "Leve",
        3 to "Moderado",
        4 to "Intenso",
        5 to "Muy intenso / Crisis"
    )

    val severityShortLabels: Map<Int, String> = mapOf(
        1 to "Muy leve",
        2 to "Leve",
        3 to "Moderado",
        4 to "Intenso",
        5 to "Crisis"
    )

    val severityDescriptions: Map<Int, String> = mapOf(
        1 to "Día tranquilo, sin molestias apreciables",
        2 to "Molestias puntuales que no limitan tu rutina",
        3 to "Síntomas notables durante parte del día",
        4 to "Molestias frecuentes que afectan descanso o actividad",
        5 to "Síntomas severos o crisis que requieren rescate"
    )

    val defaultSymptoms: List<String> = listOf(
        "Estornudos",
        "Congestión nasal",
        "Goteo nasal",
        "Picor de ojos",
        "Ojos llorosos",
        "Picor de garganta",
        "Tos seca",
        "Fatiga",
        "Falta de aire / Pitos",
        "Dolor de cabeza",
        "Urticaria / Erupción"
    )

    val defaultMedications: List<String> = listOf(
        "Antihistamínico oral",
        "Spray nasal corticoides",
        "Colirio antihistamínico",
        "Inhalador de rescate",
        "Lavado nasal suero"
    )

    val defaultTriggers: List<String> = listOf(
        "Polen / Exterior",
        "Ácaros / Polvo",
        "Mascotas",
        "Humedad / Moho",
        "Cambio de clima",
        "Ejercicio exterior",
        "Alimento",
        "Estrés"
    )
}
