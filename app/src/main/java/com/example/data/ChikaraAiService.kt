package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.ChikaraMessage
import com.example.data.model.ChikaraPersona
import com.example.data.model.MoodType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ChikaraAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_USER_PROMPT_CHARS = 2000

private val CONTROL_CHARS_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class ChikaraFriendlyException(message: String) : Exception(message)

class ChikaraAiService {

    internal fun sanitizePromptInput(raw: String): String =
        raw.replace(CONTROL_CHARS_REGEX, "")
            .trim()
            .take(MAX_USER_PROMPT_CHARS)

    private fun buildSystemInstruction(
        persona: ChikaraPersona,
        userName: String,
        currentMood: MoodType
    ): Content = content {
        val safeName = userName.replace(CONTROL_CHARS_REGEX, "").trim().take(60).ifBlank { "Friend" }
        text(
            """
            ${persona.systemPrompt}
            User's preferred name: $safeName.
            User's current checked-in mood: ${currentMood.title} (${currentMood.homeSubtitle}).
            Your opening greeting shown to the user was: "${persona.defaultOpener(safeName)}".
            Respond naturally in character without using markdown headings or bullet-point lists unless asked.
            """.trimIndent()
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        persona: ChikaraPersona,
        userName: String,
        currentMood: MoodType
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            // Shared with thinking tokens; 4096 prevents premature ResponseStoppedException
            maxOutputTokens = 4096
        },
        systemInstruction = buildSystemInstruction(persona, userName, currentMood)
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Primary model hit transient error (${e.javaClass.simpleName}); falling back")
            }
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    internal fun buildValidAlternatingHistory(historyMessages: List<ChikaraMessage>): List<Content> {
        // Gemini requires multi-turn chat history to start with a 'user' turn and alternate user/model.
        val cleaned = mutableListOf<Pair<String, String>>()
        historyMessages.takeLast(14).forEach { msg ->
            val role = if (msg.sender == "model") "model" else "user"
            val text = sanitizePromptInput(msg.text)
            if (text.isBlank()) return@forEach
            if (cleaned.isEmpty() && role == "model") return@forEach
            if (cleaned.isNotEmpty() && cleaned.last().first == role) {
                val merged = (cleaned.last().second + "\n" + text).take(MAX_USER_PROMPT_CHARS)
                cleaned[cleaned.lastIndex] = role to merged
            } else {
                cleaned.add(role to text)
            }
        }
        // Must end with a 'model' turn because sendMessageStream(userMessage) appends a 'user' turn
        while (cleaned.isNotEmpty() && cleaned.last().first != "model") {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned.map { (role, text) ->
            content(role) { text(text) }
        }
    }

    suspend fun streamReply(
        persona: ChikaraPersona,
        userName: String,
        currentMood: MoodType,
        historyMessages: List<ChikaraMessage>,
        userMessage: String,
        onDelta: (String) -> Unit
    ): String {
        val cleanPrompt = sanitizePromptInput(userMessage)
        require(cleanPrompt.isNotBlank()) { "Please enter a message for Chikara." }

        val primary by lazy {
            createModel(
                modelName = "gemini-4-hydrogen",
                level = ThinkingLevel.LOW,
                persona = persona,
                userName = userName,
                currentMood = currentMood
            )
        }
        val fallback by lazy {
            createModel(
                modelName = "gemini-3.5-flash-lite",
                level = ThinkingLevel.MINIMAL,
                persona = persona,
                userName = userName,
                currentMood = currentMood
            )
        }

        val history = buildValidAlternatingHistory(historyMessages)

        return try {
            runWithFallback(primary = primary, fallback = fallback) { model ->
                val chat = model.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(cleanPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onDelta(accumulated.toString())
                    }
                }
                accumulated.toString().trim()
            }
        } catch (e: TimeoutCancellationException) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Chikara response timed out after fallback")
            }
            throw ChikaraFriendlyException("Chikara took a little too long to respond. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Chikara quota exceeded")
            }
            throw ChikaraFriendlyException("Chikara is getting a lot of visitors right now. Please try again in a moment.")
        } catch (e: ResponseStoppedException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Chikara response stopped cleanly early")
            }
            throw ChikaraFriendlyException("Chikara paused mid-thought. Please try phrasing that a little differently.")
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Chikara inference error: ${e.javaClass.simpleName}", e)
            }
            val msg = e.message.orEmpty().lowercase()
            val friendly = when {
                "recaptcha" in msg || "attestation" in msg ->
                    "Device verification failed (reCAPTCHA). Please check Firebase App Check settings for this build."
                "app check" in msg || "appcheck" in msg ->
                    "App Check blocked Chikara AI for this build. Unenforce Firebase AI Logic App Check or register this build's provider in Firebase Console."
                "403" in msg || "permission_denied" in msg || "permission denied" in msg ->
                    "Chikara AI access was denied (403). Check Firebase AI Logic & App Check settings in Firebase Console."
                "network" in msg || "unavailable" in msg || "connect" in msg ->
                    "You seem to be offline. Reconnect to chat with Chikara."
                else ->
                    "Chikara couldn't respond right now. Please try again in a moment."
            }
            throw ChikaraFriendlyException(friendly)
        }
    }

    suspend fun generateMoodReportInsight(
        userName: String,
        report: MoodPeriodReport
    ): String {
        val safeName = userName.replace(CONTROL_CHARS_REGEX, "").trim().take(60).ifBlank { "Friend" }
        val periodWord = if (report.periodType == ReportPeriodType.WEEKLY) "week" else "month"
        val prompt = buildString {
            appendLine("Summarize how $safeName's $periodWord went based ONLY on these mood check-in metrics:")
            appendLine("- Period: ${report.title} (${report.dateRangeLabel})")
            appendLine("- Total check-ins: ${report.totalCheckIns}")
            appendLine("- Grounded/Happy/Hopeful: ${report.steadyPercent}%")
            appendLine("- Drifting/Low Battery: ${report.driftingPercent}%")
            appendLine("- Overwhelmed: ${report.overwhelmedPercent}%")
            report.topMood?.let { appendLine("- Top mood: ${it.title}") }
            if (report.topTags.isNotEmpty()) {
                appendLine("- Frequent context tags: ${report.topTags.joinToString(", ") { "${it.first} (${it.second})" }}")
            }
            report.deltaVsPreviousSteadyPct?.let { delta ->
                appendLine("- Steadiness delta vs prior period: ${if (delta >= 0) "+$delta%" else "$delta%"}")
            }
            appendLine("Write 3 warm, supportive plain-text sentences (no markdown headers/bullets): one noting what stood out, one gentle observation on patterns or triggers, and one small realistic intention for the next $periodWord.")
        }

        val persona = ChikaraPersona.MENTOR
        val primary by lazy {
            createModel(
                modelName = "gemini-4-hydrogen",
                level = ThinkingLevel.LOW,
                persona = persona,
                userName = safeName,
                currentMood = report.topMood ?: MoodType.GROUNDED
            )
        }
        val fallback by lazy {
            createModel(
                modelName = "gemini-3.5-flash-lite",
                level = ThinkingLevel.MINIMAL,
                persona = persona,
                userName = safeName,
                currentMood = report.topMood ?: MoodType.GROUNDED
            )
        }

        return try {
            val response = runWithFallback(primary = primary, fallback = fallback) { model ->
                model.generateContent(prompt)
            }
            response.text?.trim().orEmpty().ifBlank { report.overviewSummary }
        } catch (e: TimeoutCancellationException) {
            throw ChikaraFriendlyException("Chikara took too long to reflect on your report. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Mood report insight error: ${e.javaClass.simpleName}")
            }
            throw ChikaraFriendlyException("Couldn't generate a Chikara reflection right now. Your full Mood Sheet is still ready below.")
        }
    }
}
