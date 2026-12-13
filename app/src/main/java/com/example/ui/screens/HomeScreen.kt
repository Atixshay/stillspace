package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PsychologyAlt
import androidx.compose.material3.Button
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.AmbientPlaybackState
import com.example.data.MoodReportGenerator
import com.example.data.model.MoodLog
import com.example.data.model.MoodType
import com.example.ui.components.StillspaceTopBar
import com.example.ui.components.moodIcon
import com.example.ui.theme.LocalStillspaceColors
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.viewmodel.StillspaceUiState
import com.example.ui.viewmodel.StillspaceViewModel
import java.util.Calendar
import java.util.Locale

private const val SANCTUARY_BANNER_URL =
    "https://lh3.googleusercontent.com/aida/ALJJyrD-78rVuU46t2r1rAvIiFXUsjuQX9q0hftR0rta8PUsbfM5OpliCuhzhde20Cbv3s6s6w5V0eGFWdTAiLngWXUsguf9MbsRNkzRCvqFD8vGARievmun4i0y2bAqCp3nij-cqggsVvvktIZeetSxDgAofqh-PYrPiG5pT-yzFZzhbYf5IRzLyJsrhBqQEdyEGFD9cajH6SqPp2Tv0g3zwajHBqkfY4GYjJS3TCVO2hlQbwBmECooH9YAoTn94_KeJ87p7nGeRQ"

private enum class HomeMoodTab(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: StillspaceUiState,
    ambientState: AmbientPlaybackState,
    isPrivacyLockEnabled: Boolean,
    monthlyEmailEnabled: Boolean,
    lastHandledDigestMonth: String,
    contentPadding: PaddingValues,
    onSelectMood: (MoodType) -> Unit,
    onToggleAmbient: () -> Unit,
    onOpenMoodTracker: () -> Unit,
    onOpenMonthlyDigest: (String) -> Unit,
    onDismissMonthlyDigest: (String) -> Unit,
    onRequestWeeklyReport: () -> Unit,
    onRequestMonthlyReport: () -> Unit,
    onOpenChikara: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenSettings: () -> Unit,
    onPrivacyLockClick: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    var activeTab by remember { mutableStateOf(HomeMoodTab.DAILY) }
    val userName = uiState.userProfile?.preferredName?.ifBlank { "Maya" } ?: "Maya"
    val streak = uiState.userProfile?.streakDays ?: 1L
    val selectedMood = uiState.selectedMood
    val affirmation = selectedMood.authoredQuotes[uiState.affirmationIndex % selectedMood.authoredQuotes.size]
    val previousMonthKey = remember { MoodReportGenerator.previousMonthKey() }
    val previousMonthReport = remember(uiState.moodLogs, previousMonthKey) {
        MoodReportGenerator.buildMonthlyReport(uiState.moodLogs, previousMonthKey)
    }
    val showMonthlyRecapBanner = monthlyEmailEnabled &&
        previousMonthReport.totalCheckIns > 0 &&
        lastHandledDigestMonth != previousMonthKey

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
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            StillspaceTopBar(
                streakDays = streak,
                isPrivacyLockEnabled = isPrivacyLockEnabled,
                onStreakClick = onOpenMoodTracker,
                onPrivacyLockClick = onPrivacyLockClick,
                onSettingsClick = onOpenSettings
            )

            // Welcome Pause Hero
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = greetingPeriodLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Breathe out the whirlwind, $userName",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "You are safe to slow down here. Check in with how your mind actually feels right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Whimsy Sanctuary Illustration Banner
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = extended.surfaceContainerLow,
                border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    AsyncImage(
                        model = SANCTUARY_BANNER_URL,
                        placeholder = painterResource(R.drawable.img_sanctuary_banner),
                        error = painterResource(R.drawable.img_sanctuary_banner),
                        contentDescription = stringResource(R.string.cd_sanctuary_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(extended.surfaceContainerLowest.copy(alpha = 0.96f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Rain on sage leaves · Lo-fi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            onClick = onToggleAmbient,
                            shape = CircleShape,
                            color = if (ambientState.isPlaying) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                extended.surfaceContainer
                            },
                            contentColor = if (ambientState.isPlaying) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("home_ambient_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (ambientState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_toggle_audio),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (ambientState.isPlaying) "Playing" else "Listen",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            if (showMonthlyRecapBanner) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_monthly_recap_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "How ${previousMonthReport.dateRangeLabel} went",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            IconButton(
                                onClick = { onDismissMonthlyDigest(previousMonthKey) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss monthly recap",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = previousMonthReport.overviewSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.92f)
                        )
                        Button(
                            onClick = { onOpenMonthlyDigest(previousMonthKey) },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("home_open_monthly_digest_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "View & Email ${previousMonthReport.dateRangeLabel} Sheet",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Mood check-in section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mood check-in",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clickable(onClick = onOpenMoodTracker)
                            .testTag("home_mood_heading_link")
                    )

                    Surface(
                        shape = CircleShape,
                        color = extended.surfaceContainerLow,
                        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HomeMoodTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                Surface(
                                    onClick = { activeTab = tab },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else extended.surfaceContainerLow,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("home_tab_${tab.name.lowercase()}")
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when (activeTab) {
                    HomeMoodTab.DAILY -> {
                        val homeMoods = MoodType.homeMoods
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (rowIndex in 0 until 2) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (colIndex in 0 until 2) {
                                        val mood = homeMoods[rowIndex * 2 + colIndex]
                                        val isSelected = selectedMood == mood
                                        HomeMoodCard(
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Weekly report",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(onClick = onRequestWeeklyReport)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("home_request_weekly_report_link")
                                    )
                                    Text(
                                        text = "Monthly sheet",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(onClick = onRequestMonthlyReport)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("home_request_monthly_report_link")
                                    )
                                }
                                Text(
                                    text = "Open full tracker →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenMoodTracker)
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("home_open_full_tracker_link")
                                )
                            }
                        }
                    }
                    HomeMoodTab.WEEKLY -> {
                        WeeklyMoodPreviewCard(
                            moodLogs = uiState.moodLogs,
                            onOpenTracker = onOpenMoodTracker,
                            onRequestWeeklyReport = onRequestWeeklyReport
                        )
                    }
                    HomeMoodTab.MONTHLY -> {
                        MonthlyMoodPreviewCard(
                            moodLogs = uiState.moodLogs,
                            onOpenTracker = onOpenMoodTracker,
                            onRequestMonthlyReport = onRequestMonthlyReport
                        )
                    }
                }
            }

            // Gen-Z Everyday Affirmation Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = extended.surfaceContainerLowest,
                border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.4f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedMood.affirmationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "\"${affirmation.quote}\"",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "— ${affirmation.author}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // 2-Column Sanctuary Actions: Chikara & 4-7-8 Breath
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Chikara AI Card
                Surface(
                    onClick = onOpenChikara,
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLow,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("home_chikara_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PsychologyAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Chikara AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Mentor, Friend, or Sister—talk it out your way.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Mentor", "Sister").forEach { tag ->
                                Surface(
                                    shape = CircleShape,
                                    color = extended.surfaceContainerLowest
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4-7-8 Breathing Card
                Surface(
                    onClick = onOpenBreathing,
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("home_breathing_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Air,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = "2 min",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "4-7-8 Breath",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Tap for an instant anxiety & stress reset.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Take a breath",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Journal Corner Quick Entry
            Surface(
                onClick = onOpenJournal,
                shape = MaterialTheme.shapes.large,
                color = extended.surfaceContainerLowest,
                border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_journal_quick_entry")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(extended.surfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Journal corner",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Soft lo-fi + gentle ASMR whisper",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMoodCard(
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
        mood == MoodType.GROUNDED || mood == MoodType.DRIFTING -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = if (isSelected) null else BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = if (isSelected) 4.dp else 0.dp,
        modifier = modifier.testTag("home_mood_card_${mood.id}")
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
                        text = "Selected",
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
                text = mood.homeSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subtitleColor
            )
        }
    }
}

@Composable
private fun WeeklyMoodPreviewCard(
    moodLogs: List<MoodLog>,
    onOpenTracker: () -> Unit,
    onRequestWeeklyReport: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    val recentWeek = buildLast7DaysStatus(moodLogs)
    val checkedInCount = recentWeek.count { it.second != null }

    Surface(
        onClick = onOpenTracker,
        shape = MaterialTheme.shapes.large,
        color = extended.surfaceContainerLowest,
        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "This week's rhythm",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$checkedInCount/7 days",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                recentWeek.forEach { (shortDay, log) ->
                    val mood = log?.let { MoodType.fromId(it.moodId) }
                    val isToday = shortDay.endsWith("*")
                    val label = shortDay.removeSuffix("*")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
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
                                contentDescription = mood?.title ?: "No check-in",
                                tint = when {
                                    mood == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isToday -> MaterialTheme.colorScheme.onPrimary
                                    mood == MoodType.OVERWHELMED || mood == MoodType.HAPPY -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = label.take(1),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onRequestWeeklyReport,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Weekly Mood Report", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MonthlyMoodPreviewCard(
    moodLogs: List<MoodLog>,
    onOpenTracker: () -> Unit,
    onRequestMonthlyReport: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    val currentReport = remember(moodLogs) {
        MoodReportGenerator.buildMonthlyReport(moodLogs)
    }

    Surface(
        onClick = onOpenTracker,
        shape = MaterialTheme.shapes.large,
        color = extended.surfaceContainerLowest,
        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "How ${currentReport.dateRangeLabel} is going",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (currentReport.totalCheckIns > 0) "${currentReport.steadyPercent}% steadier" else "0 check-ins",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = currentReport.overviewSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onRequestMonthlyReport,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("View & Email Monthly Mood Sheet", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun greetingPeriodLabel(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Morning pause"
        in 12..16 -> "Afternoon pause"
        else -> "Evening pause"
    }
}

internal fun buildLast7DaysStatus(moodLogs: List<MoodLog>): List<Pair<String, MoodLog?>> {
    val byDate = moodLogs.associateBy { it.dateKey }
    val fmtKey = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val fmtDay = java.text.SimpleDateFormat("EEE", Locale.US)
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    val result = mutableListOf<Pair<String, MoodLog?>>()
    for (i in 0 until 7) {
        val date = cal.time
        val key = fmtKey.format(date)
        val dayName = fmtDay.format(date) + if (i == 6) "*" else ""
        result.add(dayName to byDate[key])
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
}
