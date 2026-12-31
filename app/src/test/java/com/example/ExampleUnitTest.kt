package com.example

import com.example.data.ChikaraAiService
import com.example.data.PinSecurity
import com.example.data.model.ChikaraMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun pinFormat_enforcesFourDigitsOnly() {
        assertTrue(PinSecurity.isValidPinFormat("4829"))
        assertFalse(PinSecurity.isValidPinFormat("123"))
        assertFalse(PinSecurity.isValidPinFormat("12345"))
        assertFalse(PinSecurity.isValidPinFormat("12a4"))
        assertFalse(PinSecurity.isValidPinFormat(""))
    }

    @Test
    fun chikaraSanitizer_stripsControlCharactersAndBoundsLength() {
        val service = ChikaraAiService()
        assertEquals("hello", service.sanitizePromptInput("  hello\u0000\u0007 "))
        val longInput = "a".repeat(2500)
        assertEquals(2000, service.sanitizePromptInput(longInput).length)
    }

    @Test
    fun chikaraHistory_dropsLeadingModelOpenerAndTrailingUserTurn() {
        val service = ChikaraAiService()
        val rawHistory = listOf(
            ChikaraMessage(sender = "model", text = "Leading opener should be dropped"),
            ChikaraMessage(sender = "user", text = "I feel overwhelmed"),
            ChikaraMessage(sender = "model", text = "Let's slow down together."),
            ChikaraMessage(sender = "user", text = "Trailing unsent turn should drop")
        )
        val normalized = service.buildValidAlternatingHistory(rawHistory)
        assertEquals(2, normalized.size)
        assertEquals("user", normalized[0].role)
        assertEquals("model", normalized[1].role)
    }

    @Test
    fun navSlider_mapsEachHorizontalAreaToDiscreteTabAndPreventsBetweenJitter() {
        val width = 400 // 4 slots: 0..100 (Home), 100..200 (Journal), 200..300 (Chikara), 300..400 (Circle)
        assertEquals(0, com.example.ui.components.resolveNavDragSlot(40f, width, 4, null))
        assertEquals(1, com.example.ui.components.resolveNavDragSlot(150f, width, 4, null))
        assertEquals(2, com.example.ui.components.resolveNavDragSlot(250f, width, 4, null))
        assertEquals(3, com.example.ui.components.resolveNavDragSlot(360f, width, 4, null))

        // Tiny boundary jitter right across 100px keeps Journal (1) locked until 12% margin (12px) is crossed
        assertEquals(1, com.example.ui.components.resolveNavDragSlot(95f, width, 4, previousSlot = 1))
        assertEquals(0, com.example.ui.components.resolveNavDragSlot(85f, width, 4, previousSlot = 1))

        // Out-of-bounds drag coordinates clamp safely to first and last slot
        assertEquals(0, com.example.ui.components.resolveNavDragSlot(-40f, width, 4, previousSlot = 0))
        assertEquals(3, com.example.ui.components.resolveNavDragSlot(520f, width, 4, previousSlot = 3))
    }

    @Test
    fun moodReportGenerator_computesMonthlyOverviewDeltaAndSafeCsvSheet() {
        val novLog = com.example.data.model.MoodLog(
            dateKey = "2026-11-10",
            moodId = com.example.data.model.MoodType.OVERWHELMED.id,
            contextTags = listOf("Work")
        )
        val decLog1 = com.example.data.model.MoodLog(
            dateKey = "2026-12-10",
            moodId = com.example.data.model.MoodType.GROUNDED.id,
            contextTags = listOf("Need quiet"),
            note = "=HYPERLINK(\"http://bad.example\")"
        )
        val decLog2 = com.example.data.model.MoodLog(
            dateKey = "2026-12-11",
            moodId = com.example.data.model.MoodType.HOPEFUL.id,
            contextTags = listOf("Need quiet", "Good music")
        )

        val report = com.example.data.MoodReportGenerator.buildMonthlyReport(
            moodLogs = listOf(novLog, decLog1, decLog2),
            monthKey = "2026-12"
        )
        assertEquals(2, report.totalCheckIns)
        assertEquals(100, report.steadyPercent)
        assertEquals(100, report.deltaVsPreviousSteadyPct)
        assertEquals(2, report.longestStreakInPeriod)
        assertEquals("Need quiet", report.topTags.first().first)

        val csv = com.example.data.MoodReportGenerator.buildMoodSheetCsv(
            report = report,
            userName = "Maya",
            registeredEmail = "maya@example.com"
        )
        assertTrue(csv.contains("\"Stillspace Mood Sheet\",\"December 2026 Mood Report\""))
        assertTrue(csv.contains("\"Registered Email\",\"maya@example.com\""))
        // Spreadsheet formula prefix must be neutralized with leading single quote
        assertTrue(csv.contains("\"'=HYPERLINK"))
    }

    @Test
    fun gmailMoodSheetSender_validatesEmailAndPreventsHeaderInjection() {
        assertTrue(com.example.data.GmailMoodSheetSender.isValidRecipientEmail("maya@example.com"))
        assertFalse(com.example.data.GmailMoodSheetSender.isValidRecipientEmail("maya@example.com\r\nBcc: evil@attacker.com"))
        assertFalse(com.example.data.GmailMoodSheetSender.isValidRecipientEmail("not-an-email"))
        assertFalse(com.example.data.GmailMoodSheetSender.isValidRecipientEmail(""))

        val cleanedSubject = com.example.data.GmailMoodSheetSender.sanitizeEmailHeader(
            "Stillspace December\r\nBcc: attacker@evil.com\u0000"
        )
        assertFalse(cleanedSubject.contains("\r"))
        assertFalse(cleanedSubject.contains("\n"))
        assertFalse(cleanedSubject.contains("\u0000"))

        assertEquals(
            "stillspace_2026_12.csv",
            com.example.data.GmailMoodSheetSender.sanitizeAttachmentFileName("stillspace 2026/12.csv")
        )
    }

    @Test
    fun moodReportGenerator_neutralizesLeadingWhitespaceFormulasAndControlChars() {
        assertEquals("\"'   =SUM(1,2)\"", com.example.data.MoodReportGenerator.escapeCsvCell("   =SUM(1,2)"))
        assertEquals("\"' +cmd|' /C calc'!A0\"", com.example.data.MoodReportGenerator.escapeCsvCell(" +cmd|' /C calc'!A0"))
        assertEquals("\"'@IMPORTXML(1)\"", com.example.data.MoodReportGenerator.escapeCsvCell("@IMPORTXML(1)"))
        assertEquals("\"Calm day\"", com.example.data.MoodReportGenerator.escapeCsvCell("Calm\u0000 day"))
    }

    @Test
    fun gmailMoodSheetSender_rejectsUnsafeBearerTokens() {
        assertTrue(com.example.data.GmailMoodSheetSender.isSafeBearerToken("ya29.a0AfH6SMBxValidToken_123-456"))
        assertFalse(com.example.data.GmailMoodSheetSender.isSafeBearerToken(""))
        assertFalse(com.example.data.GmailMoodSheetSender.isSafeBearerToken("bad\r\nX-Injected: true"))
        assertFalse(com.example.data.GmailMoodSheetSender.isSafeBearerToken("has space token"))
        assertFalse(com.example.data.GmailMoodSheetSender.isSafeBearerToken("null\u0000byte"))
    }

    @Test
    fun moodReportGenerator_buildsEscapedStyledHtmlEmailWithPreviewAndOverflow() {
        val logs = (1..8).map { day ->
            com.example.data.model.MoodLog(
                dateKey = "2026-12-%02d".format(day),
                moodId = if (day % 2 == 0) {
                    com.example.data.model.MoodType.GROUNDED.id
                } else {
                    com.example.data.model.MoodType.OVERWHELMED.id
                },
                contextTags = listOf(if (day == 8) "<img src=x onerror=alert(1)>" else "Sleep"),
                note = if (day == 8) "Felt \"steady\" & calm <script>bad()</script>" else "Check-in $day"
            )
        }
        val report = com.example.data.MoodReportGenerator.buildMonthlyReport(
            moodLogs = logs,
            monthKey = "2026-12"
        )
        val html = com.example.data.MoodReportGenerator.buildEmailHtml(
            report = report,
            userName = "Maya <Admin>'s & Co",
            aiInsight = "Pause & breathe <script>x()</script>\nYou showed up steadily."
        )

        assertTrue(html.contains("STILLSPACE · MONTHLY DIGEST"))
        assertTrue(html.contains("December 2026 Mood Report"))
        assertTrue(html.contains("Chikara Reflection"))
        assertTrue(html.contains("stillspace_mood_sheet_2026-12.csv"))
        assertTrue(html.contains("+ 1 more check-in"))
        assertTrue(html.contains("Emotional Balance"))
        assertTrue(html.contains("50%"))
        assertTrue(html.contains("8 day"))
        // Raw HTML / script payloads must never appear unescaped
        assertFalse(html.contains("<script>"))
        assertFalse(html.contains("<img src=x"))
        assertTrue(html.contains("&lt;script&gt;bad()&lt;/script&gt;"))
        assertTrue(html.contains("&lt;img src=x onerror=alert(1)&gt;"))
        assertTrue(html.contains("Maya &lt;Admin&gt;&#39;s &amp; Co"))
        assertTrue(html.contains("Pause &amp; breathe &lt;script&gt;x()&lt;/script&gt;<br/>You showed up steadily."))
    }

    @Test
    fun moodReportGenerator_escapeHtmlStripsControlCharsAndEscapesEntities() {
        assertEquals(
            "&lt;a href=&quot;x&quot;&gt;O&#39;Neill &amp; Co&lt;/a&gt;",
            com.example.data.MoodReportGenerator.escapeHtml("<a href=\"x\">O'Neill & Co\u0000</a>")
        )
    }

    @Test
    fun moodType_everyAffirmationHasQuoteAndAuthor() {
        com.example.data.model.MoodType.entries.forEach { mood ->
            assertTrue("Missing authored quotes for ${mood.id}", mood.authoredQuotes.isNotEmpty())
            assertEquals(mood.authoredQuotes.size, mood.quotes.size)
            mood.authoredQuotes.forEach { item ->
                assertTrue(item.quote.isNotBlank())
                assertTrue(item.author.isNotBlank())
                assertTrue(item.formatted().contains(item.author))
            }
        }
    }
}
