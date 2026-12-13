package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val code = (rootError as? FirebaseFirestoreException)?.code
    if (BuildConfig.DEBUG) {
        val currentUser = Firebase.auth.currentUser
        val sanitizedLog = JSONObject().apply {
            put("code", code?.name ?: rootError.javaClass.simpleName)
            put("operationType", operationType.value)
            put("hasPath", !path.isNullOrBlank())
            put("authenticated", currentUser != null)
        }.toString()
        Log.w("FirestoreError", sanitizedLog)
    }

    return when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "You don't have permission to access this record. Please sign in again."
        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "You appear to be offline. Changes will sync when your connection returns."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Your session has expired. Please sign in with Google again."
        FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
            "Some information couldn't be saved because it didn't match expected limits."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Too many requests right now. Please pause a moment and try again."
        else ->
            "Unable to sync right now. Please try again in a moment."
    }
}
