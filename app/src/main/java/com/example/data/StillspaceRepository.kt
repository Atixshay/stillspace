package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.ChikaraMessage
import com.example.data.model.ChikaraPersona
import com.example.data.model.JournalEntry
import com.example.data.model.MoodLog
import com.example.data.model.MoodType
import com.example.data.model.SavedAffirmation
import com.example.data.model.SoundscapeTrack
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
private val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
private val REPO_CONTROL_CHARS_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")

class SafeRepositoryException(message: String) : Exception(message)

class StillspaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun sanitizeText(input: String, maxLen: Int): String =
        input.replace(REPO_CONTROL_CHARS_REGEX, "").trim().take(maxLen)

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw SafeRepositoryException("Please sign in with Google to access your private records.")
    }

    private fun <T> Flow<T>.withFirestoreLogging(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                val safeMsg = handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                throw SafeRepositoryException(safeMsg)
            }
            throw SafeRepositoryException("Unable to sync right now. Please try again.")
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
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
                .withFirestoreLogging(uid, path)
        )
    }

    fun observeMoodLogs(userId: String): Flow<List<MoodLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/mood_logs"
        emitAll(
            db.collection("users").document(uid).collection("mood_logs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MoodLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .withFirestoreLogging(uid, path)
        )
    }

    fun observeJournalEntries(userId: String): Flow<List<JournalEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/journal_entries"
        emitAll(
            db.collection("users").document(uid).collection("journal_entries")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        JournalEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .withFirestoreLogging(uid, path)
        )
    }

    fun observeSavedAffirmations(userId: String): Flow<List<SavedAffirmation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/saved_affirmations"
        emitAll(
            db.collection("users").document(uid).collection("saved_affirmations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedAffirmation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .withFirestoreLogging(uid, path)
        )
    }

    fun observeChikaraMessages(userId: String): Flow<List<ChikaraMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/chikara_messages"
        emitAll(
            db.collection("users").document(uid).collection("chikara_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChikaraMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .withFirestoreLogging(uid, path)
        )
    }

    suspend fun ensureUserProfile(
        preferredNameOverride: String?,
        emailOverride: String?
    ): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser
                ?: throw SafeRepositoryException("Please sign in with Google.")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()
            val fallbackName = sanitizeText(
                user.displayName?.split(" ")?.firstOrNull().orEmpty(),
                60
            ).ifBlank { "Friend" }
            val cleanOverride = preferredNameOverride?.let { sanitizeText(it, 60) }?.takeIf { it.isNotBlank() }
            val cleanEmail = sanitizeText((emailOverride ?: user.email).orEmpty(), 160)

            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "preferredName" to (cleanOverride ?: fallbackName),
                    "email" to cleanEmail,
                    "streakDays" to 1L,
                    "circleWaitlist" to false,
                    "defaultPersona" to ChikaraPersona.MENTOR.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (cleanOverride != null) {
                docRef.update(
                    mapOf(
                        "preferredName" to cleanOverride,
                        "email" to cleanEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun updateUserProfile(
        preferredName: String? = null,
        circleWaitlist: Boolean? = null,
        defaultPersona: ChikaraPersona? = null,
        streakDays: Long? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            preferredName?.let { sanitizeText(it, 60) }?.takeIf { it.isNotBlank() }?.let {
                updates["preferredName"] = it
            }
            circleWaitlist?.let { updates["circleWaitlist"] = it }
            defaultPersona?.let { updates["defaultPersona"] = it.id }
            streakDays?.coerceIn(0L, 36500L)?.let { updates["streakDays"] = it }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun logMood(
        dateKey: String,
        mood: MoodType,
        contextTags: List<String>,
        note: String = "",
        currentStreak: Long = 1L
    ): Result<Unit> {
        var path = "users/mood_logs"
        return try {
            val uid = requireUserId()
            val sanitizedKey = dateKey.trim()
            if (!DATE_KEY_REGEX.matches(sanitizedKey)) {
                return Result.failure(SafeRepositoryException("Invalid check-in date format."))
            }
            val boundedTags = contextTags
                .map { sanitizeText(it, 40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(6)
            val cleanNote = sanitizeText(note, 500)

            val docRef = db.collection("users").document(uid)
                .collection("mood_logs").document(sanitizedKey)
            path = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "moodId" to mood.id,
                    "contextTags" to boundedTags,
                    "dateKey" to sanitizedKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) {
                    updates["note"] = cleanNote
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "moodId" to mood.id,
                    "contextTags" to boundedTags,
                    "dateKey" to sanitizedKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) {
                    payload["note"] = cleanNote
                }
                docRef.set(payload).await()
                val nextStreak = (currentStreak + 1L).coerceAtMost(36500L)
                db.collection("users").document(uid).update(
                    mapOf(
                        "streakDays" to nextStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun saveJournalEntry(
        title: String,
        promptText: String,
        content: String,
        fontStyle: String,
        soundscape: SoundscapeTrack
    ): Result<Unit> {
        var path = "users/journal_entries"
        return try {
            val uid = requireUserId()
            val cleanContent = sanitizeText(content, 10000)
            if (cleanContent.isEmpty()) {
                return Result.failure(SafeRepositoryException("Write a few words before saving."))
            }
            val words = cleanContent.split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
            val cleanTitle = sanitizeText(title, 120).ifBlank {
                cleanContent.lineSequence().firstOrNull().orEmpty().take(36).let {
                    if (it.length >= 36) "$it..." else it
                }.ifBlank { "Quiet reflection" }
            }.take(120)
            val cleanPrompt = sanitizeText(promptText, 300)
            val validFont = if (fontStyle == "soft") "soft" else "serif"

            val docRef = db.collection("users").document(uid)
                .collection("journal_entries").document()
            path = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "wordCount" to words.coerceIn(0L, 50000L),
                "fontStyle" to validFont,
                "soundscape" to soundscape.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPrompt.isNotEmpty()) {
                payload["promptText"] = cleanPrompt
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun deleteJournalEntry(entryId: String): Result<Unit> {
        var path = "users/journal_entries"
        return try {
            val uid = requireUserId()
            if (!SAFE_ID_REGEX.matches(entryId)) {
                return Result.failure(SafeRepositoryException("Invalid journal entry reference."))
            }
            val docRef = db.collection("users").document(uid)
                .collection("journal_entries").document(entryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun toggleSavedAffirmation(mood: MoodType, quote: String): Result<Boolean> {
        var path = "users/saved_affirmations"
        return try {
            val uid = requireUserId()
            val cleanQuote = sanitizeText(quote, 500)
            if (cleanQuote.isEmpty()) {
                return Result.failure(SafeRepositoryException("Affirmation cannot be empty."))
            }
            val docId = "aff_${mood.id}_${cleanQuote.hashCode().absoluteValue}"
            val docRef = db.collection("users").document(uid)
                .collection("saved_affirmations").document(docId)
            path = docRef.path

            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "moodId" to mood.id,
                    "quote" to cleanQuote,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun saveChikaraMessage(
        persona: ChikaraPersona,
        sender: String,
        text: String
    ): Result<Unit> {
        var path = "users/chikara_messages"
        return try {
            val uid = requireUserId()
            val cleanText = sanitizeText(text, 8000)
            if (cleanText.isEmpty()) {
                return Result.failure(SafeRepositoryException("Message cannot be empty."))
            }
            val validSender = if (sender == "model") "model" else "user"
            val docRef = db.collection("users").document(uid)
                .collection("chikara_messages").document()
            path = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "personaId" to persona.id,
                "sender" to validSender,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun clearChikaraMessages(persona: ChikaraPersona): Result<Unit> {
        var path = "users/chikara_messages"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("chikara_messages")
            path = colRef.path
            val snapshot = colRef.whereEqualTo("personaId", persona.id).get().await()
            if (!snapshot.isEmpty) {
                snapshot.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    suspend fun exportAllUserDataJson(userId: String): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userDocRef = db.collection("users").document(uid)
            path = userDocRef.path

            val profileSnap = userDocRef.get().await()
            val moodsSnap = userDocRef.collection("mood_logs").orderBy("dateKey", Query.Direction.DESCENDING).get().await()
            val journalsSnap = userDocRef.collection("journal_entries").orderBy("createdAt", Query.Direction.DESCENDING).get().await()
            val affirmationsSnap = userDocRef.collection("saved_affirmations").orderBy("createdAt", Query.Direction.DESCENDING).get().await()
            val chikaraSnap = userDocRef.collection("chikara_messages").orderBy("createdAt", Query.Direction.ASCENDING).get().await()

            val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)

            val profileJson = JSONObject().apply {
                val p = profileSnap.toObject(UserProfile::class.java)
                put("preferredName", p?.preferredName.orEmpty())
                put("email", p?.email.orEmpty())
                put("streakDays", p?.streakDays ?: 0L)
                put("circleWaitlist", p?.circleWaitlist ?: false)
                put("defaultPersona", p?.defaultPersona.orEmpty())
            }

            val moodArray = JSONArray()
            moodsSnap.toObjects(MoodLog::class.java).forEach { log ->
                moodArray.put(JSONObject().apply {
                    put("dateKey", log.dateKey)
                    put("moodId", log.moodId)
                    put("contextTags", JSONArray(log.contextTags))
                    put("note", log.note)
                })
            }

            val journalArray = JSONArray()
            journalsSnap.toObjects(JournalEntry::class.java).forEach { entry ->
                journalArray.put(JSONObject().apply {
                    put("title", entry.title)
                    put("promptText", entry.promptText)
                    put("content", entry.content)
                    put("wordCount", entry.wordCount)
                    put("fontStyle", entry.fontStyle)
                    put("soundscape", entry.soundscape)
                    put("createdAt", entry.createdAt?.toDate()?.let { isoFmt.format(it) }.orEmpty())
                })
            }

            val affArray = JSONArray()
            affirmationsSnap.toObjects(SavedAffirmation::class.java).forEach { aff ->
                affArray.put(JSONObject().apply {
                    put("moodId", aff.moodId)
                    put("quote", aff.quote)
                })
            }

            val chatArray = JSONArray()
            chikaraSnap.toObjects(ChikaraMessage::class.java).forEach { msg ->
                chatArray.put(JSONObject().apply {
                    put("personaId", msg.personaId)
                    put("sender", msg.sender)
                    put("text", msg.text)
                    put("createdAt", msg.createdAt?.toDate()?.let { isoFmt.format(it) }.orEmpty())
                })
            }

            val root = JSONObject().apply {
                put("app", "Stillspace")
                put("exportedAtUtc", isoFmt.format(Date()))
                put("profile", profileJson)
                put("moodLogs", moodArray)
                put("journalEntries", journalArray)
                put("savedAffirmations", affArray)
                put("chikaraMessages", chatArray)
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.GET, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }

    private suspend fun deleteSubcollection(colRef: CollectionReference) {
        val snap = colRef.get().await()
        if (!snap.isEmpty) {
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userDocRef = db.collection("users").document(uid)
            path = userDocRef.path

            deleteSubcollection(userDocRef.collection("mood_logs"))
            deleteSubcollection(userDocRef.collection("journal_entries"))
            deleteSubcollection(userDocRef.collection("saved_affirmations"))
            deleteSubcollection(userDocRef.collection("chikara_messages"))
            userDocRef.delete().await()

            try {
                auth.currentUser?.delete()?.await()
            } catch (_: Exception) {
                // Re-authentication may be required by Firebase Auth; all personal data is already erased.
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(SafeRepositoryException(safeMsg))
        }
    }
}
