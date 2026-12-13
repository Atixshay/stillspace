package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AmbientPlaybackState
import com.example.data.model.JournalEntry
import com.example.data.model.SoundscapeTrack
import com.example.data.model.StillspaceDefaults
import com.example.ui.components.StillspaceTopBar
import com.example.ui.theme.LocalStillspaceColors
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.NunitoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.viewmodel.StillspaceUiState
import com.example.ui.viewmodel.StillspaceViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalCornerScreen(
    uiState: StillspaceUiState,
    ambientState: AmbientPlaybackState,
    autoPlayAudio: Boolean,
    isPrivacyLockEnabled: Boolean,
    contentPadding: PaddingValues,
    onJournalEntered: (Boolean) -> Unit,
    onToggleAudio: () -> Unit,
    onSelectSoundscape: (SoundscapeTrack) -> Unit,
    onCyclePrompt: () -> Unit,
    onSetFontStyle: (String) -> Unit,
    onSaveEntry: (title: String, body: String, onSuccess: () -> Unit) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onOpenMoodTracker: () -> Unit,
    onOpenSettings: () -> Unit,
    onPrivacyLockClick: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftBody by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onJournalEntered(autoPlayAudio)
    }

    val streak = uiState.userProfile?.streakDays ?: 1L
    val activePrompt = StillspaceDefaults.journalPrompts[
        uiState.journalPromptIndex % StillspaceDefaults.journalPrompts.size
    ]
    val words = draftBody.trim().let {
        if (it.isEmpty()) 0 else it.split(Regex("\\s+")).count { w -> w.isNotBlank() }
    }
    val bodyFontFamily = if (uiState.journalFontStyle == "serif") PlayfairDisplayFamily else NunitoFamily

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 104.dp
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            StillspaceTopBar(
                streakDays = streak,
                isPrivacyLockEnabled = isPrivacyLockEnabled,
                onStreakClick = onOpenMoodTracker,
                onPrivacyLockClick = onPrivacyLockClick,
                onSettingsClick = onOpenSettings
            )

            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = StillspaceViewModel.headerDateLabel(),
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Private space",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "Journal Corner",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Soft Lo-Fi & Gentle ASMR Audio Player
            Surface(
                shape = MaterialTheme.shapes.large,
                color = extended.surfaceContainerLow,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onToggleAudio,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("journal_audio_play_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (ambientState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_toggle_audio),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = ambientState.activeTrack.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = ambientState.activeTrack.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (ambientState.isPlaying) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                extended.surfaceContainerHigh
                            },
                            contentColor = if (ambientState.isPlaying) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ) {
                            Text(
                                text = if (ambientState.isPlaying) "Playing" else "Paused",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SoundscapeTrack.entries.forEach { track ->
                            val selected = ambientState.activeTrack == track
                            Surface(
                                onClick = { onSelectSoundscape(track) },
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    extended.surfaceContainerLowest
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = if (selected) null else BorderStroke(
                                    1.dp,
                                    extended.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("soundscape_pill_${track.id}")
                            ) {
                                Text(
                                    text = track.pillLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Writing Canvas Card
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
                            onClick = onCyclePrompt,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("journal_new_prompt_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "New prompt",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        // Font switcher (Serif / Soft)
                        Surface(
                            shape = CircleShape,
                            color = extended.surfaceContainerLow,
                            border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("serif" to "Serif", "soft" to "Soft").forEach { (key, label) ->
                                    val selected = uiState.journalFontStyle == key
                                    Surface(
                                        onClick = { onSetFontStyle(key) },
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primary else extended.surfaceContainerLow,
                                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("journal_font_$key")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = if (key == "serif") PlayfairDisplayFamily else NunitoFamily
                                            ),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = activePrompt,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        placeholder = {
                            Text(
                                text = "Optional page title...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = extended.surfaceContainerLow.copy(alpha = 0.6f),
                            unfocusedContainerColor = extended.surfaceContainerLow.copy(alpha = 0.6f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = extended.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("journal_title_input")
                    )

                    OutlinedTextField(
                        value = draftBody,
                        onValueChange = { draftBody = it },
                        placeholder = {
                            Text(
                                text = "Let it out at your own pace... nobody else is reading this.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        minLines = 5,
                        maxLines = 12,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = bodyFontFamily,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = extended.surfaceContainerLow.copy(alpha = 0.6f),
                            unfocusedContainerColor = extended.surfaceContainerLow.copy(alpha = 0.6f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = extended.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("journal_body_input")
                    )

                    HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$words ${if (words == 1) "word" else "words"}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                onSaveEntry(draftTitle, draftBody) {
                                    draftTitle = ""
                                    draftBody = ""
                                }
                            },
                            enabled = draftBody.isNotBlank() && !uiState.isSavingJournal,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("journal_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = when {
                                    uiState.isSavingJournal -> "Saving..."
                                    uiState.journalSavedMessage != null -> uiState.journalSavedMessage
                                    else -> "Save entry"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Recent Pages
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent pages",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val count = uiState.journalEntries.size
                    Text(
                        text = "$count ${if (count == 1) "entry" else "entries"}",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.journalEntries.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = extended.surfaceContainerLow,
                        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Your saved journal pages will rest safely here. Write a few lines above whenever you are ready.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    uiState.journalEntries.forEach { entry ->
                        JournalEntryCard(
                            entry = entry,
                            onDelete = { onDeleteEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    onDelete: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    val formattedDate = entry.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM dd", Locale.US).format(it)
    } ?: "Today"
    val entryFont = if (entry.fontStyle == "serif") PlayfairDisplayFamily else NunitoFamily

    Surface(
        shape = MaterialTheme.shapes.large,
        color = extended.surfaceContainerLow,
        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("journal_entry_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formattedDate,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_journal_entry_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_delete_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = entry.content,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = entryFont),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${entry.wordCount} words · ${SoundscapeTrack.fromId(entry.soundscape).pillLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
