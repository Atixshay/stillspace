package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.MoodLog
import com.example.data.model.MoodType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriodType(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class MoodPeriodReport(
    val periodType: ReportPeriodType,
    val periodKey: String,
    val title: String,
    val dateRangeLabel: String,
    val totalCheckIns: Int,
    val steadyPercent: Int,
    val driftingPercent: Int,
    val overwhelmedPercent: Int,
    val topMood: MoodType?,
    val moodCounts: Map<MoodType, Int>,
    val topTags: List<Pair<String, Int>>,
    val longestStreakInPeriod: Int,
    val deltaVsPreviousSteadyPct: Int?,
    val overviewSummary: String,
    val logs: List<MoodLog>
)

object MoodReportGenerator {

    private val dateKeyRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val monthKeyRegex = Regex("^[0-9]{4}-[0-9]{2}$")

    fun currentMonthKey(now: Date = Date()): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(now)

    fun previousMonthKey(referenceMonthKey: String = currentMonthKey()): String {
        if (!monthKeyRegex.matches(referenceMonthKey)) return currentMonthKey()
        val cal = Calendar.getInstance()
        val parts = referenceMonthKey.split("-")
        cal.set(parts[0].toInt(), parts[1].toInt() - 1, 1)
        cal.add(Calendar.MONTH, -1)
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    fun formatMonthLabel(monthKey: String): String {
        if (!monthKeyRegex.matches(monthKey)) return monthKey
        val fmtIn = SimpleDateFormat("yyyy-MM", Locale.US)
        val fmtOut = SimpleDateFormat("MMMM yyyy", Locale.US)
        val parsed = runCatching { fmtIn.parse(monthKey) }.getOrNull() ?: return monthKey
        return fmtOut.format(parsed)
    }

    fun formatShortMonthName(monthKey: String): String {
        if (!monthKeyRegex.matches(monthKey)) return monthKey
        val fmtIn = SimpleDateFormat("yyyy-MM", Locale.US)
        val fmtOut = SimpleDateFormat("MMMM", Locale.US)
        val parsed = runCatching { fmtIn.parse(monthKey) }.getOrNull() ?: return monthKey
        return fmtOut.format(parsed)
    }

    fun availableMonthKeys(moodLogs: List<MoodLog>, now: Date = Date()): List<String> {
        val current = currentMonthKey(now)
        val prev = previousMonthKey(current)
        val logMonths = moodLogs.mapNotNull { log ->
            if (log.dateKey.length >= 7 && dateKeyRegex.matches(log.dateKey)) {
                log.dateKey.substring(0, 7)
            } else {
                null
            }
        }
        return (logMonths + current + prev).distinct().sortedDescending()
    }

    fun buildWeeklyReport(moodLogs: List<MoodLog>, now: Date = Date()): MoodPeriodReport {
        val fmtKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtLabel = SimpleDateFormat("MMM d", Locale.US)
        val cal = Calendar.getInstance().apply { time = now }
        val endDate = cal.time
        val keys = mutableSetOf<String>()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        val startDate = cal.time
        repeat(7) {
            keys.add(fmtKey.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val weeklyLogs = moodLogs
            .filter { it.dateKey in keys }
            .sortedBy { it.dateKey }

        // Previous 7 days for steadiness comparison
        val prevCal = Calendar.getInstance().apply {
            time = startDate
            add(Calendar.DAY_OF_YEAR, -7)
        }
        val prevKeys = mutableSetOf<String>()
        repeat(7) {
            prevKeys.add(fmtKey.format(prevCal.time))
            prevCal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val prevLogs = moodLogs.filter { it.dateKey in prevKeys }
        val prevSteady = if (prevLogs.isNotEmpty()) computeSteadyPct(prevLogs) else null

        return buildReportFromLogs(
            periodType = ReportPeriodType.WEEKLY,
            periodKey = "weekly_${fmtKey.format(endDate)}",
            title = "Weekly Mood Report",
            dateRangeLabel = "${fmtLabel.format(startDate)} – ${fmtLabel.format(endDate)}",
            logs = weeklyLogs,
            previousSteadyPct = prevSteady,
            comparisonLabel = "last week"
        )
    }

    fun buildMonthlyReport(
        moodLogs: List<MoodLog>,
        monthKey: String = currentMonthKey()
    ): MoodPeriodReport {
        val safeMonth = if (monthKeyRegex.matches(monthKey)) monthKey else currentMonthKey()
        val monthLogs = moodLogs
            .filter { it.dateKey.startsWith("$safeMonth-") }
            .sortedBy { it.dateKey }

        val prevKey = previousMonthKey(safeMonth)
        val prevLogs = moodLogs.filter { it.dateKey.startsWith("$prevKey-") }
        val prevSteady = if (prevLogs.isNotEmpty()) computeSteadyPct(prevLogs) else null

        val monthName = formatShortMonthName(safeMonth)
        val prevName = formatShortMonthName(prevKey)
        return buildReportFromLogs(
            periodType = ReportPeriodType.MONTHLY,
            periodKey = safeMonth,
            title = "${formatMonthLabel(safeMonth)} Mood Report",
            dateRangeLabel = monthName,
            logs = monthLogs,
            previousSteadyPct = prevSteady,
            comparisonLabel = prevName
        )
    }

    private fun computeSteadyPct(logs: List<MoodLog>): Int {
        if (logs.isEmpty()) return 0
        val steadyCount = logs.count {
            it.moodId == MoodType.GROUNDED.id ||
                it.moodId == MoodType.HAPPY.id ||
                it.moodId == MoodType.HOPEFUL.id
        }
        return (steadyCount * 100) / logs.size
    }

    private fun buildReportFromLogs(
        periodType: ReportPeriodType,
        periodKey: String,
        title: String,
        dateRangeLabel: String,
        logs: List<MoodLog>,
        previousSteadyPct: Int?,
        comparisonLabel: String
    ): MoodPeriodReport {
        val total = logs.size
        val counts = MoodType.entries.associateWith { type ->
            logs.count { it.moodId == type.id }
        }
        val steadyCount = (counts[MoodType.GROUNDED] ?: 0) +
            (counts[MoodType.HAPPY] ?: 0) +
            (counts[MoodType.HOPEFUL] ?: 0)
        val driftingCount = (counts[MoodType.DRIFTING] ?: 0) +
            (counts[MoodType.BURNTOUT] ?: 0)
        val overwhelmedCount = counts[MoodType.OVERWHELMED] ?: 0

        val steadyPct = if (total > 0) (steadyCount * 100) / total else 0
        val driftingPct = if (total > 0) (driftingCount * 100) / total else 0
        val overwhelmedPct = if (total > 0) (overwhelmedCount * 100) / total else 0

        val topMood = counts.entries
            .filter { it.value > 0 }
            .maxByOrNull { it.value }
            ?.key

        val tagFreq = linkedMapOf<String, Int>()
        logs.forEach { log ->
            log.contextTags.forEach { rawTag ->
                val clean = rawTag.trim()
                if (clean.isNotEmpty()) {
                    tagFreq[clean] = (tagFreq[clean] ?: 0) + 1
                }
            }
        }
        val topTags = tagFreq.entries
            .sortedByDescending { it.value }
            .take(4)
            .map { it.key to it.value }

        val longestRun = computeLongestConsecutiveDays(logs.map { it.dateKey })
        val delta = previousSteadyPct?.let { steadyPct - it }

        val summary = buildNarrativeOverview(
            periodType = periodType,
            dateRangeLabel = dateRangeLabel,
            total = total,
            steadyPct = steadyPct,
            topMood = topMood,
            topMoodCount = topMood?.let { counts[it] ?: 0 } ?: 0,
            topTag = topTags.firstOrNull()?.first,
            longestRun = longestRun,
            delta = delta,
            comparisonLabel = comparisonLabel
        )

        return MoodPeriodReport(
            periodType = periodType,
            periodKey = periodKey,
            title = title,
            dateRangeLabel = dateRangeLabel,
            totalCheckIns = total,
            steadyPercent = steadyPct,
            driftingPercent = driftingPct,
            overwhelmedPercent = overwhelmedPct,
            topMood = topMood,
            moodCounts = counts,
            topTags = topTags,
            longestStreakInPeriod = longestRun,
            deltaVsPreviousSteadyPct = delta,
            overviewSummary = summary,
            logs = logs
        )
    }

    private fun buildNarrativeOverview(
        periodType: ReportPeriodType,
        dateRangeLabel: String,
        total: Int,
        steadyPct: Int,
        topMood: MoodType?,
        topMoodCount: Int,
        topTag: String?,
        longestRun: Int,
        delta: Int?,
        comparisonLabel: String
    ): String {
        if (total == 0) {
            return if (periodType == ReportPeriodType.WEEKLY) {
                "No mood check-ins were logged during $dateRangeLabel yet. Even one pause today starts your rhythm."
            } else {
                "No check-ins were recorded for $dateRangeLabel yet. Log today's mood to build your monthly reflection sheet."
            }
        }
        val periodPhrase = if (periodType == ReportPeriodType.WEEKLY) "this past week" else "during $dateRangeLabel"
        val moodPhrase = topMood?.let {
            "Your most frequent state was ${it.title} ($topMoodCount time${if (topMoodCount == 1) "" else "s"})."
        }.orEmpty()
        val tagPhrase = topTag?.let { " '$it' showed up most in your context notes." }.orEmpty()
        val deltaPhrase = when {
            delta == null -> ""
            delta > 0 -> " You felt $delta% steadier compared to $comparisonLabel."
            delta < 0 -> " Your calm share shifted ${-delta}% compared to $comparisonLabel—be extra gentle with yourself."
            else -> " Your steadiness matched $comparisonLabel."
        }
        val streakPhrase = if (longestRun >= 2) " Longest check-in run: $longestRun days." else ""
        return "You checked in $total time${if (total == 1) "" else "s"} $periodPhrase with $steadyPct% grounded or hopeful days. $moodPhrase$tagPhrase$deltaPhrase$streakPhrase".trim()
    }

    private fun computeLongestConsecutiveDays(dateKeys: List<String>): Int {
        if (dateKeys.isEmpty()) return 0
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val epochs = dateKeys.distinct().mapNotNull { key ->
            runCatching { fmt.parse(key)?.time }.getOrNull()?.let { it / 86_400_000L }
        }.sorted()
        if (epochs.isEmpty()) return 0
        var best = 1
        var current = 1
        for (i in 1 until epochs.size) {
            if (epochs[i] == epochs[i - 1] + 1L) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    internal fun escapeCsvCell(raw: String): String {
        val cleaned = raw.replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]"), "")
        // Neutralize spreadsheet formula prefixes (=, +, -, @, tab, cr), including after leading spaces
        val trimmedStart = cleaned.trimStart()
        val startsWithFormula = (cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) ||
            (trimmedStart.isNotEmpty() && trimmedStart[0] in charArrayOf('=', '+', '-', '@'))
        val safeFormula = if (startsWithFormula) "'$cleaned" else cleaned
        val escaped = safeFormula.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildMoodSheetCsv(
        report: MoodPeriodReport,
        userName: String,
        registeredEmail: String
    ): String {
        val fmtKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtDay = SimpleDateFormat("EEEE", Locale.US)
        val sb = StringBuilder()

        fun row(vararg cells: String) {
            sb.append(cells.joinToString(",") { escapeCsvCell(it) }).append('\n')
        }

        row("Stillspace Mood Sheet", report.title)
        row("Member", userName.ifBlank { "Member" })
        row("Registered Email", registeredEmail.ifBlank { "Not available" })
        row("Period", report.dateRangeLabel)
        row("Total Check-Ins", report.totalCheckIns.toString())
        row("Calm & Hopeful %", "${report.steadyPercent}%")
        row("Drifting & Low Battery %", "${report.driftingPercent}%")
        row("Overwhelmed %", "${report.overwhelmedPercent}%")
        row("Most Frequent Mood", report.topMood?.title ?: "None yet")
        row(
            "Top Contexts",
            if (report.topTags.isEmpty()) "None" else report.topTags.joinToString("; ") { "${it.first} (${it.second})" }
        )
        row("Overview", report.overviewSummary)
        sb.append('\n')

        row("Date", "Day", "Mood", "Feeling Summary", "Context Tags", "Note")
        if (report.logs.isEmpty()) {
            row("-", "-", "No check-ins recorded", "-", "-", "-")
        } else {
            report.logs.forEach { log ->
                val mood = MoodType.fromId(log.moodId)
                val dayName = runCatching {
                    fmtKey.parse(log.dateKey)?.let { fmtDay.format(it) }.orEmpty()
                }.getOrDefault("")
                row(
                    log.dateKey,
                    dayName,
                    mood.title,
                    mood.homeSubtitle,
                    log.contextTags.joinToString("; "),
                    log.note
                )
            }
        }
        return sb.toString()
    }

    fun buildEmailBody(
        report: MoodPeriodReport,
        userName: String,
        aiInsight: String? = null
    ): String = buildString {
        appendLine("Hi ${userName.ifBlank { "there" }},")
        appendLine()
        appendLine("Here is your Stillspace ${report.title} (${report.dateRangeLabel}).")
        appendLine()
        appendLine("How your ${if (report.periodType == ReportPeriodType.WEEKLY) "week" else "month"} went:")
        appendLine(report.overviewSummary)
        appendLine()
        appendLine("Summary Highlights:")
        appendLine("• Total check-ins: ${report.totalCheckIns}")
        appendLine("• Calm, happy & hopeful: ${report.steadyPercent}%")
        appendLine("• Drifting & low battery: ${report.driftingPercent}%")
        appendLine("• Overwhelmed: ${report.overwhelmedPercent}%")
        report.topMood?.let { appendLine("• Most frequent mood: ${it.title}") }
        if (report.topTags.isNotEmpty()) {
            appendLine("• Top context tags: ${report.topTags.joinToString(", ") { "${it.first} (${it.second})" }}")
        }
        if (!aiInsight.isNullOrBlank()) {
            appendLine()
            appendLine("Chikara Reflection:")
            appendLine(aiInsight.trim())
        }
        appendLine()
        appendLine("Your full Stillspace Mood Sheet (.csv) is attached.")
        appendLine("— Stillspace")
    }

    internal fun escapeHtml(raw: String): String =
        raw.replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]"), "")
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun moodAccentColors(mood: MoodType): Pair<String, String> = when (mood) {
        MoodType.GROUNDED -> "#E5F2EB" to "#215545"
        MoodType.HAPPY -> "#E8F4E5" to "#2D6A3E"
        MoodType.HOPEFUL -> "#E4F1F4" to "#1F5D6B"
        MoodType.DRIFTING -> "#F6EFE2" to "#7D5B20"
        MoodType.BURNTOUT -> "#F5EAE4" to "#87482E"
        MoodType.OVERWHELMED -> "#F7E5E1" to "#9A442D"
    }

    private fun buildBalanceBarRow(label: String, percent: Int, fillHex: String): String {
        val clamped = percent.coerceIn(0, 100)
        val remainder = 100 - clamped
        val filledCell = if (clamped > 0) {
            """<td width="$clamped%" style="background-color:$fillHex;height:8px;border-radius:999px;font-size:0;line-height:0;">&nbsp;</td>"""
        } else {
            ""
        }
        val emptyCell = if (remainder > 0) {
            """<td width="$remainder%" style="height:8px;font-size:0;line-height:0;">&nbsp;</td>"""
        } else {
            ""
        }
        return """
          <tr>
            <td style="padding:6px 0 3px 0;">
              <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0">
                <tr>
                  <td style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:13px;color:#3F443E;line-height:1.3;">${escapeHtml(label)}</td>
                  <td align="right" style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:13px;font-weight:600;color:#1C1B18;line-height:1.3;">$clamped%</td>
                </tr>
              </table>
              <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="margin-top:5px;background-color:#ECE6DC;border-radius:999px;">
                <tr>
                  $filledCell
                  $emptyCell
                </tr>
              </table>
            </td>
          </tr>
        """.trimIndent()
    }

    fun buildEmailHtml(
        report: MoodPeriodReport,
        userName: String,
        aiInsight: String? = null
    ): String {
        val safeName = escapeHtml(userName.ifBlank { "there" })
        val safeTitle = escapeHtml(report.title)
        val safeRange = escapeHtml(report.dateRangeLabel)
        val safeSummary = escapeHtml(report.overviewSummary)
        val periodBadge = if (report.periodType == ReportPeriodType.WEEKLY) {
            "STILLSPACE · WEEKLY DIGEST"
        } else {
            "STILLSPACE · MONTHLY DIGEST"
        }
        val periodNoun = if (report.periodType == ReportPeriodType.WEEKLY) "week" else "month"
        val streakLabel = if (report.longestStreakInPeriod > 0) {
            "${report.longestStreakInPeriod} day${if (report.longestStreakInPeriod == 1) "" else "s"}"
        } else {
            "—"
        }
        val deltaNote = report.deltaVsPreviousSteadyPct?.let { delta ->
            val text = when {
                delta > 0 -> "↑ $delta% steadier than your previous $periodNoun"
                delta < 0 -> "↓ ${-delta}% calm shift compared to your previous $periodNoun"
                else -> "Steady rhythm matching your previous $periodNoun"
            }
            val color = if (delta >= 0) "#215545" else "#9A442D"
            """<p style="margin:12px 0 0 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;font-weight:600;color:$color;">${escapeHtml(text)}</p>"""
        }.orEmpty()

        val topMoodBadge = report.topMood?.let { mood ->
            val (bg, fg) = moodAccentColors(mood)
            """
              <span style="display:inline-block;padding:6px 12px;margin:4px 6px 4px 0;background-color:$bg;color:$fg;border-radius:999px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;font-weight:600;">Most frequent: ${escapeHtml(mood.title)}</span>
            """.trimIndent()
        }.orEmpty()

        val tagPills = report.topTags.joinToString("\n") { (tag, count) ->
            """<span style="display:inline-block;padding:6px 11px;margin:4px 6px 4px 0;background-color:#F4EFE7;color:#4E534C;border:1px solid #E5DDD0;border-radius:999px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;">${escapeHtml(tag)} &middot; $count</span>"""
        }

        val tagsSection = if (topMoodBadge.isNotEmpty() || tagPills.isNotEmpty()) {
            """
              <tr>
                <td style="padding:18px 28px 4px 28px;">
                  <p style="margin:0 0 8px 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;font-weight:700;letter-spacing:0.12em;text-transform:uppercase;color:#6B6E66;">Patterns &amp; Context</p>
                  <div>
                    $topMoodBadge
                    $tagPills
                  </div>
                </td>
              </tr>
            """.trimIndent()
        } else {
            ""
        }

        val chikaraSection = if (!aiInsight.isNullOrBlank()) {
            val formattedInsight = escapeHtml(aiInsight.trim()).replace("\r\n", "\n").replace("\n", "<br/>")
            """
              <tr>
                <td style="padding:20px 28px 4px 28px;">
                  <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="background-color:#EEF6F2;border-left:4px solid #215545;border-radius:12px;">
                    <tr>
                      <td style="padding:16px 18px;">
                        <p style="margin:0 0 6px 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;font-weight:700;letter-spacing:0.12em;text-transform:uppercase;color:#215545;">Chikara Reflection</p>
                        <p style="margin:0;font-family:Georgia,'Times New Roman',serif;font-size:15px;line-height:1.6;color:#1F3029;">$formattedInsight</p>
                      </td>
                    </tr>
                  </table>
                </td>
              </tr>
            """.trimIndent()
        } else {
            ""
        }

        val recentLogs = report.logs.sortedByDescending { it.dateKey }.take(7)
        val extraCount = (report.logs.size - recentLogs.size).coerceAtLeast(0)
        val fmtKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtShort = SimpleDateFormat("MMM d", Locale.US)

        val logRowsHtml = if (recentLogs.isEmpty()) {
            """
              <tr>
                <td colspan="3" style="padding:14px 12px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:13px;color:#6B6E66;text-align:center;">No check-ins recorded for this period yet.</td>
              </tr>
            """.trimIndent()
        } else {
            recentLogs.mapIndexed { idx, log ->
                val mood = MoodType.fromId(log.moodId)
                val (bg, fg) = moodAccentColors(mood)
                val dateLabel = runCatching {
                    fmtKey.parse(log.dateKey)?.let { fmtShort.format(it) }
                }.getOrNull() ?: log.dateKey
                val noteSnippet = log.note.trim().let {
                    if (it.length > 96) "${it.take(96)}…" else it
                }
                val tagsLabel = log.contextTags.take(2).joinToString(", ") { it.trim() }
                val detailParts = listOf(tagsLabel, noteSnippet).filter { it.isNotBlank() }
                val detailText = if (detailParts.isEmpty()) "—" else detailParts.joinToString(" — ")
                val borderTop = if (idx == 0) "" else "border-top:1px solid #EFE9DF;"
                """
                  <tr>
                    <td width="64" valign="top" style="padding:11px 8px 11px 12px;$borderTop font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;font-weight:600;color:#4E534C;white-space:nowrap;">${escapeHtml(dateLabel)}</td>
                    <td width="112" valign="top" style="padding:9px 8px;$borderTop white-space:nowrap;">
                      <span style="display:inline-block;padding:4px 9px;background-color:$bg;color:$fg;border-radius:999px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;font-weight:600;">${escapeHtml(mood.title)}</span>
                    </td>
                    <td valign="top" style="padding:11px 12px 11px 8px;$borderTop font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;line-height:1.45;color:#4E534C;">${escapeHtml(detailText)}</td>
                  </tr>
                """.trimIndent()
            }.joinToString("\n")
        }

        val extraLogsNote = if (extraCount > 0) {
            """<p style="margin:10px 0 0 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;color:#6B6E66;">+ $extraCount more check-in${if (extraCount == 1) "" else "s"} included in the attached CSV mood sheet.</p>"""
        } else {
            ""
        }

        val safeAttachmentLabel = escapeHtml("stillspace_mood_sheet_${report.periodKey}.csv")

        return """
          <!DOCTYPE html>
          <html lang="en">
          <head>
            <meta charset="UTF-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <title>$safeTitle</title>
          </head>
          <body style="margin:0;padding:0;background-color:#FAF6F0;color:#1C1B18;-webkit-font-smoothing:antialiased;">
            <div style="display:none;max-height:0;overflow:hidden;opacity:0;color:transparent;">$safeSummary</div>
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="background-color:#FAF6F0;">
              <tr>
                <td align="center" style="padding:28px 14px 40px 14px;">
                  <table role="presentation" width="600" cellpadding="0" cellspacing="0" border="0" style="width:100%;max-width:600px;background-color:#FFFFFF;border:1px solid #E8E0D5;border-radius:20px;overflow:hidden;">
                    <tr>
                      <td style="background-color:#215545;padding:30px 28px 28px 28px;">
                        <p style="margin:0 0 12px 0;">
                          <span style="display:inline-block;padding:5px 11px;background-color:#2E6A57;color:#D6F5E8;border-radius:999px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:10px;font-weight:700;letter-spacing:0.14em;">$periodBadge</span>
                        </p>
                        <h1 style="margin:0;font-family:Georgia,'Times New Roman',serif;font-size:28px;font-weight:400;line-height:1.2;color:#FAF6F0;">$safeTitle</h1>
                        <p style="margin:8px 0 0 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:13px;color:#CBE6DA;">$safeRange &nbsp;&middot;&nbsp; Prepared for $safeName</p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:26px 28px 8px 28px;">
                        <p style="margin:0 0 14px 0;font-family:Georgia,'Times New Roman',serif;font-size:16px;line-height:1.5;color:#1C1B18;">Hi $safeName,</p>
                        <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="background-color:#F7F2EA;border-radius:14px;border:1px solid #EDE5D8;">
                          <tr>
                            <td style="padding:16px 18px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:14px;line-height:1.6;color:#2E322D;">$safeSummary</td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:18px 22px 6px 22px;">
                        <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0">
                          <tr>
                            <td width="33.33%" valign="top" style="padding:0 6px;">
                              <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="background-color:#FAF6F0;border:1px solid #EAE2D6;border-radius:14px;">
                                <tr>
                                  <td align="center" style="padding:14px 8px;">
                                    <p style="margin:0;font-family:Georgia,'Times New Roman',serif;font-size:24px;color:#215545;line-height:1.1;">${report.totalCheckIns}</p>
                                    <p style="margin:5px 0 0 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;color:#6B6E66;letter-spacing:0.04em;">Check-ins</p>
                                  </td>
                                </tr>
                              </table>
                            </td>
                            <td width="33.33%" valign="top" style="padding:0 6px;">
                              <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="background-color:#EEF6F2;border:1px solid #D3E6DC;border-radius:14px;">
                                <tr>
                                  <td align="center" style="padding:14px 8px;">
                                    <p style="margin:0;font-family:Georgia,'Times New Roman',serif;font-size:24px;color:#215545;line-height:1.1;">${report.steadyPercent}%</p>
                                    <p style="margin:5px 0 0 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;color:#416356;letter-spacing:0.04em;">Calm &amp; hopeful</p>
                                  </td>
                                </tr>
                              </table>
                            </td>
                            <td width="33.33%" valign="top" style="padding:0 6px;">
                              <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="background-color:#FAF6F0;border:1px solid #EAE2D6;border-radius:14px;">
                                <tr>
                                  <td align="center" style="padding:14px 8px;">
                                    <p style="margin:0;font-family:Georgia,'Times New Roman',serif;font-size:24px;color:#9A442D;line-height:1.1;">${escapeHtml(streakLabel)}</p>
                                    <p style="margin:5px 0 0 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;color:#6B6E66;letter-spacing:0.04em;">Longest run</p>
                                  </td>
                                </tr>
                              </table>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:18px 28px 4px 28px;">
                        <p style="margin:0 0 8px 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;font-weight:700;letter-spacing:0.12em;text-transform:uppercase;color:#6B6E66;">Emotional Balance</p>
                        <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0">
                          ${buildBalanceBarRow("Calm, happy & hopeful", report.steadyPercent, "#2D6A57")}
                          ${buildBalanceBarRow("Drifting & low battery", report.driftingPercent, "#C48F3A")}
                          ${buildBalanceBarRow("Overwhelmed", report.overwhelmedPercent, "#9A442D")}
                        </table>
                        $deltaNote
                      </td>
                    </tr>
                    $tagsSection
                    $chikaraSection
                    <tr>
                      <td style="padding:22px 28px 8px 28px;">
                        <p style="margin:0 0 10px 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;font-weight:700;letter-spacing:0.12em;text-transform:uppercase;color:#6B6E66;">Recent Check-Ins</p>
                        <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="border:1px solid #EAE2D6;border-radius:14px;overflow:hidden;background-color:#FCFAF6;">
                          $logRowsHtml
                        </table>
                        $extraLogsNote
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:22px 28px 26px 28px;">
                        <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="border-top:1px solid #ECE4D8;">
                          <tr>
                            <td style="padding-top:16px;">
                              <p style="margin:0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;line-height:1.55;color:#5D615A;">
                                <strong style="color:#1C1B18;">Attached:</strong> $safeAttachmentLabel &mdash; open in Google Sheets, Excel, or Numbers for your complete log.
                              </p>
                              <p style="margin:12px 0 0 0;font-family:Georgia,'Times New Roman',serif;font-size:14px;color:#215545;">
                                Take one slow breath today. &mdash; <strong>Stillspace</strong>
                              </p>
                              <p style="margin:8px 0 0 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;color:#82857E;">
                                Sent privately from your own Google account &middot; <a href="https://stillspacewebsite.pages.dev/" style="color:#215545;text-decoration:none;font-weight:600;">stillspacewebsite.pages.dev</a>
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </td>
              </tr>
            </table>
          </body>
          </html>
        """.trimIndent()
    }

    fun writeMoodSheetToCacheFile(
        context: Context,
        csvContent: String,
        fileNamePrefix: String
    ): Uri {
        val dir = File(context.cacheDir, "mood_sheets").apply { mkdirs() }
        // Keep cache tidy by removing older temporary mood sheets
        dir.listFiles()?.forEach { oldFile ->
            if (oldFile.isFile && System.currentTimeMillis() - oldFile.lastModified() > 60_000L) {
                oldFile.delete()
            }
        }
        val cleanPrefix = fileNamePrefix
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .trim('_')
            .take(80)
            .ifBlank { "mood_sheet" }
        val file = File(dir, "$cleanPrefix.csv")
        val dirCanonical = dir.canonicalPath + File.separator
        require(file.canonicalPath.startsWith(dirCanonical)) {
            "Unsafe mood sheet file path."
        }
        file.writeText(csvContent, Charsets.UTF_8)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
