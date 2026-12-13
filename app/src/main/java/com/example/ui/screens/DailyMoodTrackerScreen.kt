package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MoodReportGenerator
import com.example.data.model.MoodType
import com.example.data.model.StillspaceDefaults
import com.example.ui.components.StillspaceTopBar
import com.example.ui.components.moodIcon
import com.example.ui.theme.LocalStillspaceColors
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.viewmodel.StillspaceUiState
import com.example.ui.viewmodel.StillspaceViewModel

private enum class TrackerViewTab(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyMoodTrackerScreen(
    uiState: StillspaceUiState,
    isPrivacyLockEnabled: Boolean,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onSelectMood: (MoodType) -> Unit,
    onToggleContextTag: (String) -> Unit,
    onLogTodayMood: () -> Unit,
    onToggleSaveAffirmation: () -> Unit,
    onShuffleAffirmation: () -> Unit,
    onSelectTrackerMonth: (String) -> Unit,
    onRequestWeeklyReport: () -> Unit,
    onRequestMonthlyReport: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onPrivacyLockClick: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    var activeTab by remember { mutableStateOf(TrackerViewTab.DAILY) }

    val selectedMood = uiState.selectedMood
    val currentAffirmation = selectedMood.authoredQuotes[uiState.affirmationIndex % selectedMood.authoredQuotes.size]
    val isCurrentQuoteSaved = uiState.savedAffirmations.any {
        it.moodId == selectedMood.id && it.quote == currentAffirmation.formatted()
    }
    val streak = uiState.userProfile?.streakDays ?: 1L

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 104.dp
                ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            StillspaceTopBar(
                streakDays = streak,
                isPrivacyLockEnabled = isPrivacyLockEnabled,
                onBackClick = onBack,
                onStreakClick = {},
                onPrivacyLockClick = onPrivacyLockClick,
                onSettingsClick = onOpenSettings
            )

            // Clean Header + Full-width Timeframe Switcher (avoids narrow squished circle)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = StillspaceViewModel.headerDateLabel(),
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Daily Mood Tracker",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = extended.surfaceContainerLow,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TrackerViewTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                onClick = { activeTab = tab },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else extended.surfaceContainerLow,
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tracker_tab_${tab.name.lowercase()}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                TrackerViewTab.DAILY -> {
                    // 6 Mood Cards (2x3)
                    val allMoods = MoodType.entries
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (rowIndex in 0 until 3) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                for (colIndex in 0 until 2) {
                                    val mood = allMoods[rowIndex * 2 + colIndex]
                                    val isSelected = selectedMood == mood
                                    TrackerMoodOptionCard(
                                        mood = mood,
                                        isSelected = isSelected,
                                        onClick = { onSelectMood(mood) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }

                    // Feeling Context Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "What's coloring today?",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StillspaceDefaults.contextTags.forEach { tag ->
                                val active = tag in uiState.selectedContextTags
                                Surface(
                                    onClick = { onToggleContextTag(tag) },
                                    shape = CircleShape,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        extended.surfaceContainerLow
                                    },
                                    contentColor = if (active) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = if (active) null else BorderStroke(
                                        1.dp,
                                        extended.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.testTag("tracker_tag_${tag.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Log Check-In CTA
                    Button(
                        onClick = onLogTodayMood,
                        enabled = !uiState.isSavingMood,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("log_today_mood_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = uiState.moodSavedMessage ?: if (uiState.isSavingMood) "Saving check-in..." else "Log today's mood",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                TrackerViewTab.WEEKLY -> {
                    val last7 = buildLast7DaysStatus(uiState.moodLogs)
                    val loggedCount = last7.count { it.second != null }

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = extended.surfaceContainerLowest,
                        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "This week's check-ins",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$loggedCount/7 days",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                last7.forEach { (rawDay, log) ->
                                    val isToday = rawDay.endsWith("*")
                                    val dayLabel = rawDay.removeSuffix("*")
                                    val mood = log?.let { MoodType.fromId(it.moodId) }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        mood == null -> extended.surfaceContainer
                                                        isToday -> MaterialTheme.colorScheme.primary
                                                        mood == MoodType.OVERWHELMED || mood == MoodType.HAPPY -> MaterialTheme.colorScheme.secondaryContainer
                                                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (mood != null) moodIcon(mood) else Icons.Rounded.MoreHoriz,
                                                contentDescription = mood?.title ?: "Unlogged day",
                                                tint = when {
                                                    mood == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    isToday -> MaterialTheme.colorScheme.onPrimary
                                                    mood == MoodType.OVERWHELMED || mood == MoodType.HAPPY -> MaterialTheme.colorScheme.onSecondaryContainer
                                                    else -> MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = dayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (loggedCount > 0) {
                                    "You checked in $loggedCount time${if (loggedCount == 1) "" else "s"} over the last 7 days. Every small pause builds steadiness."
                                } else {
                                    "Switch to Daily and tap 'Log today's mood' to begin filling your weekly rhythm."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = onRequestWeeklyReport,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("tracker_weekly_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Open Weekly Mood Report & Sheet",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                TrackerViewTab.MONTHLY -> {
                    val availableMonths = remember(uiState.moodLogs) {
                        MoodReportGenerator.availableMonthKeys(uiState.moodLogs)
                    }
                    val currentIdx = availableMonths.indexOf(uiState.selectedTrackerMonthKey).let {
                        if (it >= 0) it else 0
                    }
                    val activeMonthKey = availableMonths.getOrElse(currentIdx) {
                        MoodReportGenerator.currentMonthKey()
                    }
                    val monthlyReport = remember(uiState.moodLogs, activeMonthKey) {
                        MoodReportGenerator.buildMonthlyReport(uiState.moodLogs, activeMonthKey)
                    }

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = extended.surfaceContainerLowest,
                        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        val older = availableMonths.getOrNull(currentIdx + 1)
                                        if (older != null) onSelectTrackerMonth(older)
                                    },
                                    enabled = currentIdx + 1 < availableMonths.size,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous month"
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = MoodReportGenerator.formatMonthLabel(activeMonthKey),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${monthlyReport.totalCheckIns} check-in${if (monthlyReport.totalCheckIns == 1) "" else "s"}",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val newer = availableMonths.getOrNull(currentIdx - 1)
                                        if (newer != null) onSelectTrackerMonth(newer)
                                    },
                                    enabled = currentIdx > 0,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Next month"
                                    )
                                }
                            }

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = extended.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "How ${monthlyReport.dateRangeLabel} has gone",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = monthlyReport.overviewSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            MonthlyProgressRow(
                                label = "Grounded, Happy & Hopeful",
                                percent = monthlyReport.steadyPercent,
                                barColor = MaterialTheme.colorScheme.primary
                            )
                            MonthlyProgressRow(
                                label = "Drifting & Low Battery",
                                percent = monthlyReport.driftingPercent,
                                barColor = MaterialTheme.colorScheme.outline
                            )
                            MonthlyProgressRow(
                                label = "Overwhelmed",
                                percent = monthlyReport.overwhelmedPercent,
                                barColor = MaterialTheme.colorScheme.secondary
                            )

                            Button(
                                onClick = { onRequestMonthlyReport(activeMonthKey) },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("tracker_monthly_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "View & Email Monthly Mood Sheet",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Quick Report Request Card (always accessible on Daily, Weekly, or Monthly)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = extended.surfaceContainerLow,
                border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Mood reports & CSV mood sheet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Request a snapshot for the past 7 days or any month, and email the mood sheet to your registered account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRequestWeeklyReport,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tracker_request_weekly_button")
                        ) {
                            Text("Weekly report", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { onRequestMonthlyReport(uiState.selectedTrackerMonthKey) },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tracker_request_monthly_button")
                        ) {
                            Text("Monthly sheet", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Everyday Affirmations Deck
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Everyday affirmation",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Matched to your mood",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLowest,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Text(
                                    text = selectedMood.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "\"${currentAffirmation.quote}\"",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "— ${currentAffirmation.author}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onToggleSaveAffirmation,
                                shape = CircleShape,
                                color = if (isCurrentQuoteSaved) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    extended.surfaceContainerLow
                                },
                                contentColor = if (isCurrentQuoteSaved) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("save_affirmation_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentQuoteSaved) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isCurrentQuoteSaved) "Saved" else "Save",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            Surface(
                                onClick = onShuffleAffirmation,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("shuffle_affirmation_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Another one",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackerMoodOptionCard(
    mood: MoodType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalStillspaceColors.current
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else extended.surfaceContainerLowest
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        mood == MoodType.GROUNDED || mood == MoodType.DRIFTING || mood == MoodType.HOPEFUL -> MaterialTheme.colorScheme.primary
        mood == MoodType.BURNTOUT -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.secondary
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = if (isSelected) null else BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = if (isSelected) 4.dp else 0.dp,
        modifier = modifier.testTag("tracker_mood_card_${mood.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = moodIcon(mood),
                    contentDescription = mood.title,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
                if (isSelected) {
                    Text(
                        text = "Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.9f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mood.title,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor
            )
            Text(
                text = mood.trackerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subtitleColor
            )
        }
    }
}

@Composable
private fun MonthlyProgressRow(
    label: String,
    percent: Int,
    barColor: Color
) {
    val extended = LocalStillspaceColors.current
    val fraction = (percent.coerceIn(0, 100)) / 100f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$percent%",
                style = MonoSmallStyle,
                color = barColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(extended.surfaceContainer)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
        }
    }
}
