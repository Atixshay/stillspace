package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.MoodReportGenerator
import com.example.data.PinSecurity
import com.example.data.PinVerificationResult
import com.example.data.PreferencesRepository
import com.example.ui.components.PrivacyLockGateScreen
import com.example.ui.theme.StillspaceTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Stillspace", appName)
    }

    @Test
    fun `manifest disables automatic backup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val flags = context.applicationInfo.flags
        assertEquals(0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun `pin hashing verifies valid pin and rejects wrong pin`() {
        val salt = PinSecurity.generateSaltBase64()
        val hash = PinSecurity.hashPinBase64("4829", salt)

        assertTrue(PinSecurity.verifyPin("4829", hash, salt))
        assertFalse(PinSecurity.verifyPin("4820", hash, salt))
        assertFalse(PinSecurity.verifyPin("abcd", hash, salt))
        assertFalse(hash.contains("4829"))
    }

    @Test
    fun `preferences repository enforces atomic pin verification and lockout`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.clearAllPreferences()
        repo.setPrivacyLock(enabled = true, pin = "7391")

        val baseTime = 1_700_000_000_000L
        assertEquals(PinVerificationResult.Success, repo.verifyPrivacyPin("7391", nowMs = baseTime))

        // First 4 invalid attempts count down cleanly
        assertEquals(PinVerificationResult.Invalid(4), repo.verifyPrivacyPin("0000", nowMs = baseTime))
        assertEquals(PinVerificationResult.Invalid(3), repo.verifyPrivacyPin("0000", nowMs = baseTime))
        assertEquals(PinVerificationResult.Invalid(2), repo.verifyPrivacyPin("0000", nowMs = baseTime))
        assertEquals(PinVerificationResult.Invalid(1), repo.verifyPrivacyPin("0000", nowMs = baseTime))

        // 5th invalid attempt locks out for 30 seconds
        val lockout = repo.verifyPrivacyPin("0000", nowMs = baseTime)
        assertTrue(lockout is PinVerificationResult.LockedOut)

        // Even the correct PIN is rejected during active lockout
        val duringLockout = repo.verifyPrivacyPin("7391", nowMs = baseTime + 5_000L)
        assertTrue(duringLockout is PinVerificationResult.LockedOut)

        // Once lockout expires, the correct PIN unlocks cleanly
        val afterLockout = repo.verifyPrivacyPin("7391", nowMs = baseTime + PinSecurity.LOCKOUT_DURATION_MS + 1_000L)
        assertEquals(PinVerificationResult.Success, afterLockout)

        // Invalid monthKey is ignored safely
        repo.markMonthlyDigestHandled("../bad")
        assertEquals("", repo.preferences.first().lastHandledMonthlyDigestMonth)
        repo.markMonthlyDigestHandled("2026-12")
        assertEquals("2026-12", repo.preferences.first().lastHandledMonthlyDigestMonth)
        repo.clearAllPreferences()
    }

    @Test
    fun `mood sheet cache writer confines files inside mood_sheets directory`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uri = MoodReportGenerator.writeMoodSheetToCacheFile(
            context = context,
            csvContent = "\"Date\",\"Mood\"\n\"2026-12-10\",\"Grounded\"\n",
            fileNamePrefix = "../../etc/passwd"
        )
        assertNotNull(uri)
        assertEquals("content", uri.scheme)
        assertTrue(uri.toString().contains("mood_sheets"))

        val expectedDir = File(context.cacheDir, "mood_sheets").canonicalPath
        val files = File(expectedDir).listFiles().orEmpty()
        assertTrue(files.isNotEmpty())
        assertTrue(files.all { it.canonicalPath.startsWith(expectedDir + File.separator) })
        assertTrue(files.none { it.name.contains("..") })
    }

    @Test
    fun `privacy lock gate renders title and lockout state`() {
        composeTestRule.setContent {
            StillspaceTheme {
                PrivacyLockGateScreen(
                    pinError = "Too many attempts. Locked for 30s.",
                    lockoutSecondsLeft = 30,
                    isVerifying = false,
                    onSubmitPin = {},
                    onClearPinError = {},
                    onSignOut = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Stillspace is locked").assertIsDisplayed()
        composeTestRule.onNodeWithText("Too many attempts. Locked for 30s.").assertIsDisplayed()
    }

    @Test
    fun `credits screen renders team names and validates github links`() {
        assertTrue(com.example.ui.screens.isAllowedCreditsUrl("https://github.com/Arct-Development"))
        assertTrue(com.example.ui.screens.isAllowedCreditsUrl("https://github.com/Atixshay"))
        assertFalse(com.example.ui.screens.isAllowedCreditsUrl("http://github.com/Atixshay"))
        assertFalse(com.example.ui.screens.isAllowedCreditsUrl("https://evil.example/Atixshay"))
        assertFalse(com.example.ui.screens.isAllowedCreditsUrl("javascript:alert(1)"))

        composeTestRule.setContent {
            StillspaceTheme {
                com.example.ui.screens.CreditsScreen(
                    backLabel = "Back to settings",
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Arct Developments").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("github.com/Arct-Development").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Atishay").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("github.com/Atixshay").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Vedika").performScrollTo().assertIsDisplayed()
    }
}
