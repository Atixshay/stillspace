package com.example.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed interface GmailAuthOutcome {
    data class Authorized(val accessToken: String) : GmailAuthOutcome
    data class NeedsConsent(val intentSender: IntentSender) : GmailAuthOutcome
    data class Failure(val message: String) : GmailAuthOutcome
}

object GmailMoodSheetSender {

    private const val TAG = "GmailMoodSheetSender"
    private const val GMAIL_SEND_SCOPE = "https://www.googleapis.com/auth/gmail.send"
    private const val GMAIL_SEND_ENDPOINT = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val HEADER_STRIP_REGEX = Regex("[\\r\\n\\u0000-\\u001F\\u007F]")
    private val BEARER_TOKEN_REGEX = Regex("^[^\\s\\u0000-\\u001F\\u007F]{1,4096}$")
    private const val MAX_BODY_CHARS = 50_000
    private const val MAX_HTML_BODY_CHARS = 100_000
    private const val MAX_CSV_CHARS = 500_000

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun authorizeGmailSend(activity: Activity): GmailAuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GMAIL_SEND_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(activity)
                .authorize(request)
                .await()

            val token = result.accessToken
            val pendingIntent = result.pendingIntent
            when {
                !result.hasResolution() && !token.isNullOrBlank() -> {
                    GmailAuthOutcome.Authorized(token)
                }
                pendingIntent != null -> {
                    GmailAuthOutcome.NeedsConsent(pendingIntent.intentSender)
                }
                else -> {
                    GmailAuthOutcome.Failure("Could not verify Gmail access on this device.")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Gmail OAuth authorization error: ${e.javaClass.simpleName}")
            }
            GmailAuthOutcome.Failure("Gmail permission isn't available right now. You can still share the CSV file.")
        }
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): String? {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            result.accessToken?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Gmail consent result error: ${e.javaClass.simpleName}")
            }
            null
        }
    }

    fun isValidRecipientEmail(email: String): Boolean {
        val clean = sanitizeEmailHeader(email, maxLength = 254)
        return EMAIL_REGEX.matches(clean)
    }

    internal fun sanitizeEmailHeader(raw: String, maxLength: Int = 180): String =
        raw.replace(HEADER_STRIP_REGEX, " ").trim().take(maxLength)

    internal fun sanitizeAttachmentFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
            .ifBlank { "stillspace_mood_sheet.csv" }

    internal fun isSafeBearerToken(token: String): Boolean =
        BEARER_TOKEN_REGEX.matches(token)

    internal fun buildRawMimeBase64Url(
        toEmail: String,
        subject: String,
        bodyText: String,
        csvAttachmentName: String,
        csvContent: String,
        bodyHtml: String? = null
    ): String {
        val cleanTo = sanitizeEmailHeader(toEmail, maxLength = 254)
        require(EMAIL_REGEX.matches(cleanTo)) { "Invalid recipient email address." }

        val cleanSubject = sanitizeEmailHeader(subject, maxLength = 180)
        val encodedSubject = "=?UTF-8?B?${Base64.encodeToString(cleanSubject.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)}?="
        val safeFileName = sanitizeAttachmentFileName(csvAttachmentName)

        val boundedBody = bodyText.take(MAX_BODY_CHARS)
        val safeHtml = bodyHtml?.takeIf { it.isNotBlank() && it.length <= MAX_HTML_BODY_CHARS }
        val boundedCsv = csvContent.take(MAX_CSV_CHARS)
        val mixedBoundary = "stillspace_mix_${UUID.randomUUID().toString().replace("-", "")}"
        val altBoundary = "stillspace_alt_${UUID.randomUUID().toString().replace("-", "")}"
        val bodyBase64 = Base64.encodeToString(boundedBody.toByteArray(Charsets.UTF_8), Base64.DEFAULT).trimEnd()
        val csvBase64 = Base64.encodeToString(boundedCsv.toByteArray(Charsets.UTF_8), Base64.DEFAULT).trimEnd()

        val mime = buildString {
            append("To: ").append(cleanTo).append("\r\n")
            append("Subject: ").append(encodedSubject).append("\r\n")
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: multipart/mixed; boundary=\"").append(mixedBoundary).append("\"\r\n")
            append("\r\n")
            if (safeHtml != null) {
                val htmlBase64 = Base64.encodeToString(safeHtml.toByteArray(Charsets.UTF_8), Base64.DEFAULT).trimEnd()
                append("--").append(mixedBoundary).append("\r\n")
                append("Content-Type: multipart/alternative; boundary=\"").append(altBoundary).append("\"\r\n")
                append("\r\n")
                append("--").append(altBoundary).append("\r\n")
                append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
                append("Content-Transfer-Encoding: base64\r\n")
                append("\r\n")
                append(bodyBase64).append("\r\n")
                append("--").append(altBoundary).append("\r\n")
                append("Content-Type: text/html; charset=\"UTF-8\"\r\n")
                append("Content-Transfer-Encoding: base64\r\n")
                append("\r\n")
                append(htmlBase64).append("\r\n")
                append("--").append(altBoundary).append("--\r\n")
            } else {
                append("--").append(mixedBoundary).append("\r\n")
                append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
                append("Content-Transfer-Encoding: base64\r\n")
                append("\r\n")
                append(bodyBase64).append("\r\n")
            }
            append("--").append(mixedBoundary).append("\r\n")
            append("Content-Type: text/csv; charset=\"UTF-8\"; name=\"").append(safeFileName).append("\"\r\n")
            append("Content-Disposition: attachment; filename=\"").append(safeFileName).append("\"\r\n")
            append("Content-Transfer-Encoding: base64\r\n")
            append("\r\n")
            append(csvBase64).append("\r\n")
            append("--").append(mixedBoundary).append("--\r\n")
        }

        return Base64.encodeToString(
            mime.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }

    suspend fun sendMoodSheetEmail(
        accessToken: String,
        toEmail: String,
        subject: String,
        bodyText: String,
        csvAttachmentName: String,
        csvContent: String,
        bodyHtml: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = accessToken.trim()
            if (!isSafeBearerToken(cleanToken)) {
                return@withContext Result.failure(
                    IllegalStateException("Gmail authorization token was invalid. Please try again.")
                )
            }
            val rawMessage = buildRawMimeBase64Url(
                toEmail = toEmail,
                subject = subject,
                bodyText = bodyText,
                csvAttachmentName = csvAttachmentName,
                csvContent = csvContent,
                bodyHtml = bodyHtml
            )
            val jsonPayload = JSONObject().apply {
                put("raw", rawMessage)
            }.toString()

            val request = Request.Builder()
                .url(GMAIL_SEND_ENDPOINT)
                .addHeader("Authorization", "Bearer $cleanToken")
                .post(jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val errorReason = if (!response.isSuccessful) {
                    runCatching {
                        val rawErr = response.body?.string().orEmpty()
                        val errObj = JSONObject(rawErr).optJSONObject("error")
                        val status = errObj?.optString("status").orEmpty()
                        val msg = errObj?.optString("message").orEmpty().take(120)
                        listOf(status, msg).filter { it.isNotBlank() }.joinToString(": ")
                    }.getOrDefault("")
                } else ""
                when {
                    response.isSuccessful -> Result.success(Unit)
                    response.code == 401 || response.code == 403 -> {
                        val detail = when {
                            "disabled" in errorReason.lowercase() || "not been used" in errorReason.lowercase() ->
                                "Gmail API isn't enabled in Google Cloud Console yet. Use Share CSV for now."
                            "insufficient" in errorReason.lowercase() || "scope" in errorReason.lowercase() ->
                                "Gmail send scope wasn't granted. Please allow email access when prompted."
                            else ->
                                "Gmail send permission is needed (${response.code}). Please allow access or use Share CSV."
                        }
                        if (BuildConfig.DEBUG) {
                            Log.w(TAG, "Gmail send HTTP ${response.code}: $errorReason")
                        }
                        Result.failure(IllegalStateException(detail))
                    }
                    response.code == 429 -> {
                        Result.failure(
                            IllegalStateException("Too many email requests right now. Please wait a moment.")
                        )
                    }
                    else -> {
                        if (BuildConfig.DEBUG) {
                            Log.w(TAG, "Gmail send HTTP status: ${response.code} $errorReason")
                        }
                        Result.failure(
                            IllegalStateException("Couldn't send via Gmail (${response.code}). Please try again or use Share CSV.")
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Gmail send network failure: ${e.javaClass.simpleName}")
            }
            Result.failure(
                IllegalStateException("Check your internet connection and try sending again.")
            )
        }
    }
}
