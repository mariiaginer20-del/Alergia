package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AllergyLog
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AllergyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("El usuario debe iniciar sesión con Google antes de acceder a Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "El usuario autenticado no coincide." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, defaultName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "El usuario autenticado ha cambiado." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = defaultName.trim().take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "patientName" to safeName,
                    "knownAllergies" to "",
                    "regularMedications" to emptyList<String>(),
                    "allergistName" to "",
                    "reminderEnabled" to true,
                    "reminderHour" to 20L,
                    "reminderMinute" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val safeName = profile.patientName.trim().take(80)
            val safeAllergies = profile.knownAllergies.trim().take(300)
            val safeMeds = profile.regularMedications
                .map { it.trim().take(60) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(15)
            val safeAllergist = profile.allergistName.trim().take(80)
            val safeHour = profile.reminderHour.coerceIn(0L, 23L)
            val safeMinute = profile.reminderMinute.coerceIn(0L, 59L)

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "patientName" to safeName,
                        "knownAllergies" to safeAllergies,
                        "regularMedications" to safeMeds,
                        "allergistName" to safeAllergist,
                        "reminderEnabled" to profile.reminderEnabled,
                        "reminderHour" to safeHour,
                        "reminderMinute" to safeMinute,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "patientName" to safeName,
                        "knownAllergies" to safeAllergies,
                        "regularMedications" to safeMeds,
                        "allergistName" to safeAllergist,
                        "reminderEnabled" to profile.reminderEnabled,
                        "reminderHour" to safeHour,
                        "reminderMinute" to safeMinute,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllergyLogs(userId: String): Flow<List<AllergyLog>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "El usuario autenticado no coincide." }
        val path = "users/$uid/allergy_logs"
        emitAll(
            db.collection("users").document(uid).collection("allergy_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AllergyLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveAllergyLog(log: AllergyLog): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/allergy_logs/${log.dateKey}"
        return try {
            val uid = requireUserId()
            val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
            require(dateRegex.matches(log.dateKey)) { "Formato de fecha inválido: ${log.dateKey}" }
            val monthKey = log.dateKey.substring(0, 7)

            val docRef = db.collection("users").document(uid)
                .collection("allergy_logs").document(log.dateKey)
            docPath = docRef.path

            val safeSeverity = log.severityLevel.coerceIn(1L, 5L)
            val safeMeds = if (log.tookMedication) {
                log.medications.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(15)
            } else {
                emptyList()
            }
            val safeMedNotes = if (log.tookMedication) log.medicationNotes.trim().take(300) else ""
            val safeSymptoms = log.symptoms.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(20)
            val safeTriggers = log.triggers.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(15)
            val safeNotes = log.notes.trim().take(1000)

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "severityLevel" to safeSeverity,
                        "tookMedication" to log.tookMedication,
                        "medications" to safeMeds,
                        "medicationNotes" to safeMedNotes,
                        "symptoms" to safeSymptoms,
                        "triggers" to safeTriggers,
                        "notes" to safeNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to log.dateKey,
                        "monthKey" to monthKey,
                        "severityLevel" to safeSeverity,
                        "tookMedication" to log.tookMedication,
                        "medications" to safeMeds,
                        "medicationNotes" to safeMedNotes,
                        "symptoms" to safeSymptoms,
                        "triggers" to safeTriggers,
                        "notes" to safeNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllergyLog(dateKey: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/allergy_logs/$dateKey"
        return try {
            val uid = requireUserId()
            require(dateKey.isNotBlank()) { "La fecha no puede estar vacía." }
            val docRef = db.collection("users").document(uid)
                .collection("allergy_logs").document(dateKey)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
