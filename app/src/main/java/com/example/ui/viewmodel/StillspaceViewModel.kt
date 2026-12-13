package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AmbientPlaybackState
import com.example.audio.AmbientSoundPlayer
import com.example.data.AppPreferences
import com.example.data.ChikaraAiService
import com.example.data.ChikaraFriendlyException
import com.example.data.MoodPeriodReport
import com.example.data.MoodReportGenerator
import com.example.data.PinVerificationResult
import com.example.data.PreferencesRepository
import com.example.data.ReportPeriodType
import com.example.data.SafeRepositoryException
import com.example.data.StillspaceRepository
import com.example.data.model.ChikaraMessage
import com.example.data.model.ChikaraPersona
import com.example.data.model.JournalEntry
import com.example.data.model.MoodLog
import com.example.data.model.MoodType
import com.example.data.model.SavedAffirmation
import com.example.data.model.SoundscapeTrack
import com.example.data.model.StillspaceDefaults
import com.example.data.model.UserProfile
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StillspaceUiState(
    val userProfile: UserProfile? = null,
    val moodLogs: List<MoodLog> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val savedAffirmations: List<SavedAffirmation> = emptyList(),
    val chikaraMessages: List<ChikaraMessage> = emptyList(),
    val selectedMood: MoodType = MoodType.GROUNDED,
    val selectedContextTags: Set<String> = setOf("Need quiet"),
    val affirmationIndex: Int = 0,
    val isSavingMood: Boolean = false,
    val moodSavedMessage: String? = null,
    val journalPromptIndex: Int = 0,
    val journalFontStyle: String = "serif",
    val isSavingJournal: Boolean = false,
    val journalSavedMessage: String? = null,
    val activePersona: ChikaraPersona = ChikaraPersona.MENTOR,
    val streamingReply: String? = null,
    val isSendingChikara: Boolean = false,
    val chikaraError: String? = null,
    val isBreathingOpen: Boolean = false,
    val breathingPhase: String = "Inhale",
    val breathingSecondsLeft: Int = 4,
    val isPrivacyLocked: Boolean = false,
    val showPinSetupDialog: Boolean = false,
    val pinError: String? = null,
    val pinLockoutSecondsLeft: Int = 0,
    val isVerifyingPin: Boolean = false,
    val isExportingData: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val dataError: String? = null,
    val statusMessage: String? = null,
    val registeredEmail: String = "",
    val selectedTrackerMonthKey: String = MoodReportGenerator.currentMonthKey(),
    val activeReportSheet: MoodPeriodReport? = null,
    val reportAiInsight: String? = null,
    val isGeneratingReportInsight: Boolean = false,
    val reportInsightError: String? = null,
    val isSendingMoodEmail: Boolean = false,
    val moodEmailSuccessMessage: String? = null,
    val moodEmailError: String? = null
)

private class ChikaraRateLimiter(
    private val minIntervalMs: Long = 2_500L,
    private val windowMs: Long = 60_000L,
    private val maxInWindow: Int = 10
) {
    private val timestamps = ArrayDeque<Long>()

    fun tryAcquire(nowMs: Long = System.currentTimeMillis()): String? {
        while (timestamps.isNotEmpty() && nowMs - timestamps.first() > windowMs) {
            timestamps.removeFirst()
        }
        val last = timestamps.lastOrNull()
        if (last != null && nowMs - last < minIntervalMs) {
            return "Take a slow breath—you can send another message in a couple of seconds."
        }
        if (timestamps.size >= maxInWindow) {
            return "You've reached the calm pace limit (10 messages per minute). Pause for a moment before continuing."
        }
        timestamps.addLast(nowMs)
        return null
    }
}

class StillspaceViewModel(
    private val repository: StillspaceRepository,
    private val aiService: ChikaraAiService,
    private val preferencesRepository: PreferencesRepository,
    private val currentUserId: String
) : ViewModel() {

    private val ambientPlayer = AmbientSoundPlayer()
    val ambientState: StateFlow<AmbientPlaybackState> = ambientPlayer.state

    private val _uiState = MutableStateFlow(StillspaceUiState())
    val uiState: StateFlow<StillspaceUiState> = _uiState.asStateFlow()

    val preferences = preferencesRepository.preferences

    private val chikaraRateLimiter = ChikaraRateLimiter()
    private var hasUserTouchedPersona = false
    private var hasUserTouchedMood = false
    private var breathingJob: Job? = null
    private var lockoutTickerJob: Job? = null

    init {
        initializeUserAndSync()
        observeStreams()
    }

    private fun initializeUserAndSync() {
        viewModelScope.launch {
            val prefs = try {
                preferencesRepository.preferences.first()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                AppPreferences()
            }

            val needsFirstTimePin = prefs.pendingPrivacyLockOptIn && !prefs.hasConfiguredPin
            if (prefs.pendingPrivacyLockOptIn && prefs.hasConfiguredPin) {
                preferencesRepository.setPrivacyLock(enabled = true)
            }

            val nowMs = System.currentTimeMillis()
            val remainingLockout = if (prefs.pinLockoutUntilMs > nowMs) {
                (((prefs.pinLockoutUntilMs - nowMs) + 999L) / 1000L).toInt()
            } else {
                0
            }

            val authEmail = Firebase.auth.currentUser?.email.orEmpty()
            _uiState.update {
                it.copy(
                    journalFontStyle = if (prefs.sweetSerifJournal) "serif" else "soft",
                    isPrivacyLocked = prefs.privacyLockEnabled && !prefs.pendingPrivacyLockOptIn,
                    showPinSetupDialog = needsFirstTimePin,
                    pinLockoutSecondsLeft = remainingLockout,
                    registeredEmail = authEmail.ifBlank { it.registeredEmail }
                )
            }

            if (remainingLockout > 0) {
                startLockoutCountdown(remainingLockout)
            }

            repository.ensureUserProfile(
                preferredNameOverride = prefs.pendingPreferredName.ifBlank { null },
                emailOverride = null
            )

            if (prefs.pendingPreferredName.isNotBlank() || prefs.pendingPrivacyLockOptIn) {
                preferencesRepository.clearRegistrationDraft()
            }
        }
    }

    private fun toSafeUiError(error: Throwable?, fallback: String): String {
        if (error == null) return fallback
        if (error is SafeRepositoryException || error is ChikaraFriendlyException) {
            return error.message ?: fallback
        }
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (firestoreError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Unable to access your private records. Please verify your sign-in."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Offline right now — changes will sync automatically when reconnected."
            else -> fallback
        }
    }

    private fun observeStreams() {
        viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(dataError = toSafeUiError(error, "Unable to sync your profile.")) }
                }
                .collect { profile ->
                    _uiState.update { state ->
                        val nextPersona = if (!hasUserTouchedPersona && profile != null) {
                            ChikaraPersona.fromId(profile.defaultPersona)
                        } else {
                            state.activePersona
                        }
                        val resolvedEmail = profile?.email?.takeIf { it.isNotBlank() }
                            ?: Firebase.auth.currentUser?.email.orEmpty()
                        state.copy(
                            userProfile = profile,
                            activePersona = nextPersona,
                            registeredEmail = resolvedEmail,
                            dataError = null
                        )
                    }
                }
        }

        viewModelScope.launch {
            repository.observeMoodLogs(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(dataError = toSafeUiError(error, "Unable to sync your mood check-ins.")) }
                }
                .collect { logs ->
                    val todayKey = todayDateKey()
                    val todayLog = logs.firstOrNull { it.dateKey == todayKey }
                    _uiState.update { state ->
                        if (!hasUserTouchedMood && todayLog != null) {
                            state.copy(
                                moodLogs = logs,
                                selectedMood = MoodType.fromId(todayLog.moodId),
                                selectedContextTags = todayLog.contextTags.toSet()
                            )
                        } else {
                            state.copy(moodLogs = logs)
                        }
                    }
                }
        }

        viewModelScope.launch {
            repository.observeJournalEntries(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(dataError = toSafeUiError(error, "Unable to sync your journal.")) }
                }
                .collect { entries ->
                    _uiState.update { it.copy(journalEntries = entries) }
                }
        }

        viewModelScope.launch {
            repository.observeSavedAffirmations(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(dataError = toSafeUiError(error, "Unable to sync saved affirmations.")) }
                }
                .collect { affirmations ->
                    _uiState.update { it.copy(savedAffirmations = affirmations) }
                }
        }

        viewModelScope.launch {
            repository.observeChikaraMessages(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(dataError = toSafeUiError(error, "Unable to sync Chikara messages.")) }
                }
                .collect { messages ->
                    _uiState.update { it.copy(chikaraMessages = messages) }
                }
        }
    }

    fun selectMood(mood: MoodType, persistToday: Boolean = false) {
        hasUserTouchedMood = true
        _uiState.update {
            it.copy(
                selectedMood = mood,
                affirmationIndex = 0,
                moodSavedMessage = null
            )
        }
        if (persistToday) {
            logTodayMood()
        }
    }

    fun toggleContextTag(tag: String) {
        _uiState.update { state ->
            val next = if (tag in state.selectedContextTags) {
                state.selectedContextTags - tag
            } else {
                (state.selectedContextTags + tag).take(6).toSet()
            }
            state.copy(selectedContextTags = next, moodSavedMessage = null)
        }
    }

    fun logTodayMood(note: String = "") {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingMood = true, moodSavedMessage = null) }
            val result = repository.logMood(
                dateKey = todayDateKey(),
                mood = state.selectedMood,
                contextTags = state.selectedContextTags.toList(),
                note = note,
                currentStreak = state.userProfile?.streakDays ?: 1L
            )
            _uiState.update {
                it.copy(
                    isSavingMood = false,
                    moodSavedMessage = if (result.isSuccess) "Checked in for today" else null,
                    statusMessage = result.exceptionOrNull()?.let { err ->
                        toSafeUiError(err, "Couldn't save your check-in.")
                    }
                )
            }
        }
    }

    fun shuffleAffirmation() {
        _uiState.update { it.copy(affirmationIndex = it.affirmationIndex + 1) }
    }

    fun toggleSaveCurrentAffirmation() {
        val state = _uiState.value
        val mood = state.selectedMood
        val quote = mood.quotes[state.affirmationIndex % mood.quotes.size]
        viewModelScope.launch {
            val result = repository.toggleSavedAffirmation(mood, quote)
            result.onSuccess { saved ->
                _uiState.update {
                    it.copy(statusMessage = if (saved) "Affirmation saved" else "Removed from saved")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = toSafeUiError(err, "Couldn't update saved affirmation."))
                }
            }
        }
    }

    fun cycleJournalPrompt() {
        _uiState.update {
            it.copy(journalPromptIndex = (it.journalPromptIndex + 1) % StillspaceDefaults.journalPrompts.size)
        }
    }

    fun setJournalFontStyle(style: String) {
        val clean = if (style == "soft") "soft" else "serif"
        _uiState.update { it.copy(journalFontStyle = clean) }
        viewModelScope.launch {
            preferencesRepository.setSweetSerifJournal(clean == "serif")
        }
    }

    fun saveJournalEntry(title: String, body: String, onSuccess: () -> Unit = {}) {
        val state = _uiState.value
        val prompt = StillspaceDefaults.journalPrompts[state.journalPromptIndex % StillspaceDefaults.journalPrompts.size]
        val track = ambientPlayer.state.value.activeTrack
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingJournal = true, journalSavedMessage = null) }
            val result = repository.saveJournalEntry(
                title = title,
                promptText = prompt,
                content = body,
                fontStyle = state.journalFontStyle,
                soundscape = track
            )
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSavingJournal = false,
                        journalSavedMessage = "Saved privately"
                    )
                }
                onSuccess()
            } else {
                _uiState.update {
                    it.copy(
                        isSavingJournal = false,
                        statusMessage = toSafeUiError(result.exceptionOrNull(), "Couldn't save your entry.")
                    )
                }
            }
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteJournalEntry(entryId)
            result.onSuccess {
                _uiState.update { it.copy(statusMessage = "Entry deleted") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = toSafeUiError(err, "Couldn't delete entry.")) }
            }
        }
    }

    fun onJournalScreenEntered(autoPlayEnabled: Boolean) {
        if (autoPlayEnabled && !ambientPlayer.state.value.isPlaying) {
            ambientPlayer.play(ambientPlayer.state.value.activeTrack)
        }
    }

    fun toggleAmbientPlayPause() {
        ambientPlayer.togglePlayPause()
    }

    fun selectSoundscape(track: SoundscapeTrack) {
        ambientPlayer.selectTrack(track, autoStart = true)
    }

    fun pauseAudioForSignOut() {
        ambientPlayer.pause()
    }

    fun selectChikaraPersona(persona: ChikaraPersona, saveAsDefault: Boolean = false) {
        hasUserTouchedPersona = true
        _uiState.update { it.copy(activePersona = persona, chikaraError = null) }
        if (saveAsDefault) {
            viewModelScope.launch {
                repository.updateUserProfile(defaultPersona = persona)
            }
        }
    }

    fun sendChikaraMessage(rawText: String) {
        val text = aiService.sanitizePromptInput(rawText)
        if (text.isEmpty() || _uiState.value.isSendingChikara) return

        val rateLimitReason = chikaraRateLimiter.tryAcquire()
        if (rateLimitReason != null) {
            _uiState.update { it.copy(chikaraError = rateLimitReason) }
            return
        }

        val state = _uiState.value
        val persona = state.activePersona
        val userName = state.userProfile?.preferredName ?: "Maya"
        val personaHistory = state.chikaraMessages.filter { it.personaId == persona.id }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSendingChikara = true,
                    streamingReply = "",
                    chikaraError = null
                )
            }

            val saveUserResult = repository.saveChikaraMessage(
                persona = persona,
                sender = "user",
                text = text
            )
            if (saveUserResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isSendingChikara = false,
                        streamingReply = null,
                        chikaraError = toSafeUiError(saveUserResult.exceptionOrNull(), "Couldn't send message.")
                    )
                }
                return@launch
            }

            try {
                val finalReply = aiService.streamReply(
                    persona = persona,
                    userName = userName,
                    currentMood = state.selectedMood,
                    historyMessages = personaHistory,
                    userMessage = text,
                    onDelta = { accumulated ->
                        _uiState.update { it.copy(streamingReply = accumulated) }
                    }
                )
                val safeReply = finalReply.ifBlank {
                    "I'm right here with you, $userName. Take a slow breath and tell me what feels heaviest."
                }
                repository.saveChikaraMessage(
                    persona = persona,
                    sender = "model",
                    text = safeReply
                )
                _uiState.update {
                    it.copy(
                        isSendingChikara = false,
                        streamingReply = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSendingChikara = false,
                        streamingReply = null,
                        chikaraError = toSafeUiError(e, "Chikara couldn't respond right now. Please try again.")
                    )
                }
            }
        }
    }

    fun clearPersonaConversation() {
        val persona = _uiState.value.activePersona
        viewModelScope.launch {
            val result = repository.clearChikaraMessages(persona)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        chikaraError = null,
                        statusMessage = "Started a fresh ${persona.title} conversation"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(chikaraError = toSafeUiError(err, "Couldn't reset conversation."))
                }
            }
        }
    }

    fun toggleCircleWaitlist() {
        val current = _uiState.value.userProfile?.circleWaitlist ?: false
        viewModelScope.launch {
            val result = repository.updateUserProfile(circleWaitlist = !current)
            result.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = toSafeUiError(err, "Couldn't update waitlist status."))
                }
            }
        }
    }

    fun startBreathingExercise() {
        breathingJob?.cancel()
        _uiState.update {
            it.copy(
                isBreathingOpen = true,
                breathingPhase = "Inhale",
                breathingSecondsLeft = 4
            )
        }
        breathingJob = viewModelScope.launch {
            val phases = listOf(
                "Inhale" to 4,
                "Hold" to 7,
                "Exhale" to 8
            )
            while (isActive) {
                for ((phase, seconds) in phases) {
                    for (remaining in seconds downTo 1) {
                        if (!isActive) return@launch
                        _uiState.update {
                            it.copy(
                                breathingPhase = phase,
                                breathingSecondsLeft = remaining
                            )
                        }
                        delay(1000L)
                    }
                }
            }
        }
    }

    fun stopBreathingExercise() {
        breathingJob?.cancel()
        breathingJob = null
        _uiState.update { it.copy(isBreathingOpen = false) }
    }

    fun verifyPrivacyPin(candidatePin: String) {
        if (_uiState.value.isVerifyingPin || _uiState.value.pinLockoutSecondsLeft > 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingPin = true, pinError = null) }
            when (val result = preferencesRepository.verifyPrivacyPin(candidatePin)) {
                PinVerificationResult.Success -> {
                    lockoutTickerJob?.cancel()
                    _uiState.update {
                        it.copy(
                            isVerifyingPin = false,
                            isPrivacyLocked = false,
                            pinError = null,
                            pinLockoutSecondsLeft = 0
                        )
                    }
                }
                is PinVerificationResult.Invalid -> {
                    _uiState.update {
                        it.copy(
                            isVerifyingPin = false,
                            pinError = "PIN doesn't match (${result.remainingAttempts} attempt${if (result.remainingAttempts == 1) "" else "s"} left)."
                        )
                    }
                }
                is PinVerificationResult.LockedOut -> {
                    _uiState.update {
                        it.copy(
                            isVerifyingPin = false,
                            pinError = "Too many attempts. Locked for ${result.remainingSeconds}s.",
                            pinLockoutSecondsLeft = result.remainingSeconds
                        )
                    }
                    startLockoutCountdown(result.remainingSeconds)
                }
            }
        }
    }

    private fun startLockoutCountdown(seconds: Int) {
        lockoutTickerJob?.cancel()
        lockoutTickerJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0 && isActive) {
                _uiState.update {
                    it.copy(
                        pinLockoutSecondsLeft = remaining,
                        pinError = "Too many attempts. Try again in ${remaining}s."
                    )
                }
                delay(1000L)
                remaining--
            }
            _uiState.update { it.copy(pinLockoutSecondsLeft = 0, pinError = null) }
        }
    }

    fun clearPinError() {
        if (_uiState.value.pinLockoutSecondsLeft == 0) {
            _uiState.update { it.copy(pinError = null) }
        }
    }

    fun lockPrivacyScreen() {
        _uiState.update { it.copy(isPrivacyLocked = true, pinError = null) }
    }

    fun openPinSetupDialog() {
        _uiState.update { it.copy(showPinSetupDialog = true) }
    }

    fun closePinSetupDialog() {
        _uiState.update { it.copy(showPinSetupDialog = false) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { preferencesRepository.setAccentPalette(palette) }
    }

    fun setLiquidGlassNav(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLiquidGlassNav(enabled) }
    }

    fun setSweetSerifJournal(enabled: Boolean) {
        _uiState.update { it.copy(journalFontStyle = if (enabled) "serif" else "soft") }
        viewModelScope.launch { preferencesRepository.setSweetSerifJournal(enabled) }
    }

    fun setPrivacyLock(enabled: Boolean, pin: String? = null) {
        viewModelScope.launch {
            preferencesRepository.setPrivacyLock(enabled, pin)
            if (!enabled) {
                _uiState.update { it.copy(isPrivacyLocked = false, showPinSetupDialog = false) }
            } else {
                _uiState.update {
                    it.copy(
                        showPinSetupDialog = false,
                        statusMessage = if (pin != null) "Personal 4-digit PIN saved securely" else "4-digit privacy lock enabled"
                    )
                }
            }
        }
    }

    fun setAutoPlayJournalAudio(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoPlayJournalAudio(enabled) }
    }

    fun setMonthlyMoodEmailEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setMonthlyMoodEmailEnabled(enabled)
            _uiState.update {
                it.copy(
                    statusMessage = if (enabled) {
                        "Monthly mood sheet reminders turned on"
                    } else {
                        "Monthly mood sheet reminders paused"
                    }
                )
            }
        }
    }

    fun markMonthlyDigestHandled(monthKey: String) {
        viewModelScope.launch {
            preferencesRepository.markMonthlyDigestHandled(monthKey)
        }
    }

    fun selectTrackerMonth(monthKey: String) {
        _uiState.update { it.copy(selectedTrackerMonthKey = monthKey) }
    }

    fun requestWeeklyReport() {
        val report = MoodReportGenerator.buildWeeklyReport(_uiState.value.moodLogs)
        _uiState.update {
            it.copy(
                activeReportSheet = report,
                reportAiInsight = null,
                reportInsightError = null,
                isGeneratingReportInsight = false,
                moodEmailSuccessMessage = null,
                moodEmailError = null
            )
        }
    }

    fun requestMonthlyReport(monthKey: String? = null) {
        val targetMonth = monthKey ?: _uiState.value.selectedTrackerMonthKey
        val report = MoodReportGenerator.buildMonthlyReport(_uiState.value.moodLogs, targetMonth)
        _uiState.update {
            it.copy(
                selectedTrackerMonthKey = targetMonth,
                activeReportSheet = report,
                reportAiInsight = null,
                reportInsightError = null,
                isGeneratingReportInsight = false,
                moodEmailSuccessMessage = null,
                moodEmailError = null
            )
        }
    }

    fun dismissReportSheet() {
        _uiState.update {
            it.copy(
                activeReportSheet = null,
                reportAiInsight = null,
                reportInsightError = null,
                isGeneratingReportInsight = false,
                isSendingMoodEmail = false,
                moodEmailSuccessMessage = null,
                moodEmailError = null
            )
        }
    }

    fun beginSendingMoodEmail() {
        _uiState.update {
            it.copy(
                isSendingMoodEmail = true,
                moodEmailSuccessMessage = null,
                moodEmailError = null
            )
        }
    }

    fun completeMoodEmailSuccess(recipientEmail: String, monthKeyToMark: String? = null) {
        if (!monthKeyToMark.isNullOrBlank()) {
            markMonthlyDigestHandled(monthKeyToMark)
        }
        val msg = "Mood Sheet sent to $recipientEmail"
        _uiState.update {
            it.copy(
                isSendingMoodEmail = false,
                moodEmailSuccessMessage = msg,
                moodEmailError = null,
                statusMessage = msg
            )
        }
    }

    fun failMoodEmail(errorMessage: String) {
        _uiState.update {
            it.copy(
                isSendingMoodEmail = false,
                moodEmailSuccessMessage = null,
                moodEmailError = errorMessage,
                statusMessage = errorMessage
            )
        }
    }

    fun askChikaraAboutReport() {
        val report = _uiState.value.activeReportSheet ?: return
        if (_uiState.value.isGeneratingReportInsight) return
        val limitMsg = chikaraRateLimiter.tryAcquire()
        if (limitMsg != null) {
            _uiState.update { it.copy(reportInsightError = limitMsg) }
            return
        }
        val userName = _uiState.value.userProfile?.preferredName ?: "Maya"
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingReportInsight = true,
                    reportInsightError = null
                )
            }
            try {
                val insight = aiService.generateMoodReportInsight(userName, report)
                _uiState.update {
                    it.copy(
                        isGeneratingReportInsight = false,
                        reportAiInsight = insight
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGeneratingReportInsight = false,
                        reportInsightError = toSafeUiError(e, "Couldn't generate a Chikara reflection right now.")
                    )
                }
            }
        }
    }

    fun updatePreferredName(name: String) {
        viewModelScope.launch {
            val result = repository.updateUserProfile(preferredName = name)
            result.onSuccess {
                _uiState.update { it.copy(statusMessage = "Updated preferred name") }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = toSafeUiError(err, "Couldn't update name.")) }
            }
        }
    }

    fun exportUserData(onReady: (String) -> Unit) {
        if (_uiState.value.isExportingData) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingData = true) }
            val result = repository.exportAllUserDataJson(currentUserId)
            _uiState.update { it.copy(isExportingData = false) }
            result.onSuccess { json ->
                onReady(json)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = toSafeUiError(err, "Couldn't prepare your export right now."))
                }
            }
        }
    }

    fun deleteAccountAndData(onDeleted: () -> Unit) {
        if (_uiState.value.isDeletingAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingAccount = true) }
            ambientPlayer.pause()
            val result = repository.deleteAllUserData(currentUserId)
            if (result.isSuccess) {
                preferencesRepository.clearAllPreferences()
                _uiState.update { it.copy(isDeletingAccount = false) }
                onDeleted()
            } else {
                _uiState.update {
                    it.copy(
                        isDeletingAccount = false,
                        statusMessage = toSafeUiError(result.exceptionOrNull(), "Couldn't delete your data right now.")
                    )
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearJournalSavedBanner() {
        _uiState.update { it.copy(journalSavedMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        breathingJob?.cancel()
        lockoutTickerJob?.cancel()
        ambientPlayer.release()
    }

    companion object {
        fun todayDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun headerDateLabel(): String =
            SimpleDateFormat("EEE · MMM dd", Locale.US).format(Date()).uppercase(Locale.US)

        fun monthReportLabel(): String =
            SimpleDateFormat("MMMM", Locale.US).format(Date()) + " mood report"
    }
}
