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
