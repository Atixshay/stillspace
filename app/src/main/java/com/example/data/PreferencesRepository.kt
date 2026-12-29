package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.stillspaceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stillspace_prefs"
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPalette: AccentPalette = AccentPalette.DEEP_SAGE,
    val liquidGlassNav: Boolean = true,
    val sweetSerifJournal: Boolean = true,
    val privacyLockEnabled: Boolean = false,
    val hasConfiguredPin: Boolean = false,
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val autoPlayJournalAudio: Boolean = false,
    val monthlyMoodEmailEnabled: Boolean = true,
    val lastHandledMonthlyDigestMonth: String = "",
    val pendingPreferredName: String = "",
    val pendingPrivacyLockOptIn: Boolean = false
)

object PinSecurity {
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    const val MAX_FAILED_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MS = 30_000L

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 4 && pin.all { it.isDigit() }

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashPinBase64(pin: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val derived = factory.generateSecret(spec).encoded
            Base64.encodeToString(derived, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPin(candidatePin: String, expectedHashBase64: String, saltBase64: String): Boolean {
        if (!isValidPinFormat(candidatePin) || expectedHashBase64.isBlank() || saltBase64.isBlank()) {
            return false
        }
        val candidateBytes = Base64.decode(hashPinBase64(candidatePin, saltBase64), Base64.NO_WRAP)
        val expectedBytes = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
        return MessageDigest.isEqual(candidateBytes, expectedBytes)
    }
}

sealed interface PinVerificationResult {
    data object Success : PinVerificationResult
    data class Invalid(val remainingAttempts: Int) : PinVerificationResult
    data class LockedOut(val remainingSeconds: Int) : PinVerificationResult
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val LIQUID_GLASS_NAV = booleanPreferencesKey("liquid_glass_nav")
        val SWEET_SERIF_JOURNAL = booleanPreferencesKey("sweet_serif_journal")
        val PRIVACY_LOCK_ENABLED = booleanPreferencesKey("privacy_lock_enabled")
        val PRIVACY_LOCK_PIN_HASH = stringPreferencesKey("privacy_lock_pin_hash")
        val PRIVACY_LOCK_PIN_SALT = stringPreferencesKey("privacy_lock_pin_salt")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL_MS = longPreferencesKey("pin_lockout_until_ms")
        // Legacy plaintext key purged if ever present from earlier local builds
        val LEGACY_PRIVACY_LOCK_PIN = stringPreferencesKey("privacy_lock_pin")
        val AUTO_PLAY_JOURNAL_AUDIO = booleanPreferencesKey("auto_play_journal_audio")
        val MONTHLY_MOOD_EMAIL_ENABLED = booleanPreferencesKey("monthly_mood_email_enabled")
        val LAST_HANDLED_MONTHLY_DIGEST_MONTH = stringPreferencesKey("last_handled_monthly_digest_month")
        val PENDING_PREFERRED_NAME = stringPreferencesKey("pending_preferred_name")
        val PENDING_PRIVACY_LOCK_OPT_IN = booleanPreferencesKey("pending_privacy_lock_opt_in")
    }

    val preferences: Flow<AppPreferences> = context.stillspaceDataStore.data.map { prefs ->
        val hasHash = !prefs[Keys.PRIVACY_LOCK_PIN_HASH].isNullOrBlank() &&
            !prefs[Keys.PRIVACY_LOCK_PIN_SALT].isNullOrBlank()
        AppPreferences(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            accentPalette = AccentPalette.fromLabel(prefs[Keys.ACCENT_PALETTE]),
            liquidGlassNav = prefs[Keys.LIQUID_GLASS_NAV] ?: true,
            sweetSerifJournal = prefs[Keys.SWEET_SERIF_JOURNAL] ?: true,
            privacyLockEnabled = (prefs[Keys.PRIVACY_LOCK_ENABLED] ?: false) && hasHash,
            hasConfiguredPin = hasHash,
            pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
            pinLockoutUntilMs = prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L,
            autoPlayJournalAudio = prefs[Keys.AUTO_PLAY_JOURNAL_AUDIO] ?: false,
            monthlyMoodEmailEnabled = prefs[Keys.MONTHLY_MOOD_EMAIL_ENABLED] ?: true,
            lastHandledMonthlyDigestMonth = prefs[Keys.LAST_HANDLED_MONTHLY_DIGEST_MONTH] ?: "",
            pendingPreferredName = prefs[Keys.PENDING_PREFERRED_NAME] ?: "",
            pendingPrivacyLockOptIn = prefs[Keys.PENDING_PRIVACY_LOCK_OPT_IN] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.stillspaceDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.stillspaceDataStore.edit { it[Keys.ACCENT_PALETTE] = palette.label }
    }

    suspend fun setLiquidGlassNav(enabled: Boolean) {
        context.stillspaceDataStore.edit { it[Keys.LIQUID_GLASS_NAV] = enabled }
    }

    suspend fun setSweetSerifJournal(enabled: Boolean) {
        context.stillspaceDataStore.edit { it[Keys.SWEET_SERIF_JOURNAL] = enabled }
    }

    suspend fun setPrivacyLock(enabled: Boolean, pin: String? = null) {
        context.stillspaceDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PRIVACY_LOCK_PIN)
            if (pin != null && PinSecurity.isValidPinFormat(pin)) {
                val salt = PinSecurity.generateSaltBase64()
                val hash = PinSecurity.hashPinBase64(pin, salt)
                prefs[Keys.PRIVACY_LOCK_PIN_SALT] = salt
                prefs[Keys.PRIVACY_LOCK_PIN_HASH] = hash
                prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
                prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
                prefs[Keys.PRIVACY_LOCK_ENABLED] = enabled
            } else if (!enabled) {
                prefs[Keys.PRIVACY_LOCK_ENABLED] = false
                prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
                prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
            } else {
                val hasPin = !prefs[Keys.PRIVACY_LOCK_PIN_HASH].isNullOrBlank() &&
                    !prefs[Keys.PRIVACY_LOCK_PIN_SALT].isNullOrBlank()
                prefs[Keys.PRIVACY_LOCK_ENABLED] = hasPin
            }
        }
    }

    suspend fun verifyPrivacyPin(candidatePin: String, nowMs: Long = System.currentTimeMillis()): PinVerificationResult {
        var outcome: PinVerificationResult = PinVerificationResult.Invalid(PinSecurity.MAX_FAILED_ATTEMPTS)
        context.stillspaceDataStore.edit { mutable ->
            val lockoutUntil = mutable[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L
            if (lockoutUntil > nowMs) {
                val remainingSec = (((lockoutUntil - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(1)
                outcome = PinVerificationResult.LockedOut(remainingSec)
                return@edit
            }

            val hash = mutable[Keys.PRIVACY_LOCK_PIN_HASH].orEmpty()
            val salt = mutable[Keys.PRIVACY_LOCK_PIN_SALT].orEmpty()
            if (PinSecurity.verifyPin(candidatePin, hash, salt)) {
                mutable[Keys.PIN_FAILED_ATTEMPTS] = 0
                mutable[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
                outcome = PinVerificationResult.Success
                return@edit
            }

            val nextAttempts = (mutable[Keys.PIN_FAILED_ATTEMPTS] ?: 0) + 1
            if (nextAttempts >= PinSecurity.MAX_FAILED_ATTEMPTS) {
                val nextLockout = nowMs + PinSecurity.LOCKOUT_DURATION_MS
                mutable[Keys.PIN_FAILED_ATTEMPTS] = 0
                mutable[Keys.PIN_LOCKOUT_UNTIL_MS] = nextLockout
                outcome = PinVerificationResult.LockedOut((PinSecurity.LOCKOUT_DURATION_MS / 1000L).toInt())
            } else {
                mutable[Keys.PIN_FAILED_ATTEMPTS] = nextAttempts
                outcome = PinVerificationResult.Invalid(PinSecurity.MAX_FAILED_ATTEMPTS - nextAttempts)
            }
        }
        return outcome
    }

    suspend fun setAutoPlayJournalAudio(enabled: Boolean) {
        context.stillspaceDataStore.edit { it[Keys.AUTO_PLAY_JOURNAL_AUDIO] = enabled }
    }

    suspend fun setMonthlyMoodEmailEnabled(enabled: Boolean) {
        context.stillspaceDataStore.edit { it[Keys.MONTHLY_MOOD_EMAIL_ENABLED] = enabled }
    }

    suspend fun markMonthlyDigestHandled(monthKey: String) {
        val clean = monthKey.trim()
        if (!Regex("^[0-9]{4}-[0-9]{2}$").matches(clean)) return
        context.stillspaceDataStore.edit { it[Keys.LAST_HANDLED_MONTHLY_DIGEST_MONTH] = clean }
    }

    suspend fun saveRegistrationDraft(preferredName: String, enablePrivacyLock: Boolean) {
        context.stillspaceDataStore.edit { prefs ->
            prefs[Keys.PENDING_PREFERRED_NAME] = preferredName.trim().take(60)
            prefs[Keys.PENDING_PRIVACY_LOCK_OPT_IN] = enablePrivacyLock
        }
    }

    suspend fun clearRegistrationDraft() {
        context.stillspaceDataStore.edit { prefs ->
            prefs.remove(Keys.PENDING_PREFERRED_NAME)
            prefs.remove(Keys.PENDING_PRIVACY_LOCK_OPT_IN)
        }
    }

    suspend fun clearAllPreferences() {
        context.stillspaceDataStore.edit { it.clear() }
    }
}
