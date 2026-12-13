package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChikaraPersona
import com.example.ui.components.StillspaceTopBar
import com.example.ui.theme.LocalStillspaceColors
import com.example.ui.viewmodel.StillspaceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChikaraAiScreen(
    uiState: StillspaceUiState,
    isPrivacyLockEnabled: Boolean,
    contentPadding: PaddingValues,
    onSelectPersona: (ChikaraPersona) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenMoodTracker: () -> Unit,
    onOpenSettings: () -> Unit,
    onPrivacyLockClick: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    var composerText by rememberSaveable { mutableStateOf("") }
    val userName = uiState.userProfile?.preferredName?.ifBlank { "Maya" } ?: "Maya"
    val streak = uiState.userProfile?.streakDays ?: 1L
    val persona = uiState.activePersona
    val thread = uiState.chikaraMessages.filter { it.personaId == persona.id }
    val listState = rememberLazyListState()
    val isKeyboardOpen = WindowInsets.isImeVisible

    LaunchedEffect(persona.id, thread.size, uiState.isSendingChikara, uiState.streamingReply, isKeyboardOpen) {
        val totalItems = 1 + thread.size + (if (uiState.isSendingChikara) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .imePadding()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = if (isKeyboardOpen) {
                        8.dp
                    } else {
                        contentPadding.calculateBottomPadding() + 4.dp
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(if (isKeyboardOpen) 8.dp else 12.dp)
        ) {
            StillspaceTopBar(
                streakDays = streak,
                isPrivacyLockEnabled = isPrivacyLockEnabled,
                onStreakClick = onOpenMoodTracker,
                onPrivacyLockClick = onPrivacyLockClick,
                onSettingsClick = onOpenSettings
            )

            AnimatedVisibility(
                visible = !isKeyboardOpen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Title & Meaning
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "力 · Inner strength to keep going",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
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
                            text = "Talk with Chikara",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // 3-Persona Switcher (fixed min-height prevents IntrinsicSize measurement collapse)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChikaraPersona.entries.forEach { option ->
                            val selected = option == persona
                            val containerColor = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                extended.surfaceContainerLowest
                            }
                            val contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            val iconTint = when {
                                selected -> MaterialTheme.colorScheme.onPrimary
                                option == ChikaraPersona.MENTOR -> MaterialTheme.colorScheme.primary
                                option == ChikaraPersona.FRIEND -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.tertiary
                            }
                            val icon = when (option) {
                                ChikaraPersona.MENTOR -> Icons.Rounded.Psychology
                                ChikaraPersona.FRIEND -> Icons.Rounded.SentimentVerySatisfied
                                ChikaraPersona.SISTER -> Icons.Rounded.Favorite
                            }

                            Surface(
                                onClick = { onSelectPersona(option) },
                                shape = MaterialTheme.shapes.large,
                                color = containerColor,
                                border = if (selected) null else BorderStroke(
                                    1.dp,
                                    extended.outlineVariant.copy(alpha = 0.5f)
                                ),
                                shadowElevation = if (selected) 4.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 90.dp)
                                    .testTag("persona_button_${option.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = option.title,
                                        tint = iconTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = option.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = contentColor,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = option.chipSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) contentColor.copy(alpha = 0.85f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Active Persona Context Strip
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = extended.surfaceContainerLow,
                        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = persona.roleTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = persona.roleDesc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (thread.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearChat,
                                    modifier = Modifier.testTag("chikara_clear_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(text = "Reset", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            if (isKeyboardOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${persona.tag} · ${persona.roleTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (thread.isNotEmpty()) {
                        TextButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("chikara_clear_chat_button")
                        ) {
                            Text(text = "Reset", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Main Chat Surface (takes remaining viewport height cleanly with always-accessible composer)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = extended.surfaceContainerLowest,
                border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "opener_${persona.id}") {
                            ChikaraModelBubble(
                                senderTag = persona.tag,
                                text = persona.defaultOpener(userName)
                            )
                        }

                        items(
                            items = thread,
                            key = { msg -> msg.id.ifBlank { "${msg.sender}_${msg.text.hashCode()}_${msg.createdAt?.seconds ?: 0}" } }
                        ) { msg ->
                            if (msg.sender == "user") {
                                ChikaraUserBubble(text = msg.text)
                            } else {
                                ChikaraModelBubble(
                                    senderTag = persona.tag,
                                    text = msg.text
                                )
                            }
                        }

                        if (uiState.isSendingChikara) {
                            item(key = "streaming") {
                                val streamingText = uiState.streamingReply.orEmpty()
                                ChikaraModelBubble(
                                    senderTag = persona.tag,
                                    text = streamingText.ifBlank { "Listening..." }
                                )
                            }
                        }
                    }

                    if (uiState.chikaraError != null) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.chikaraError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.4f))

                    if (!isKeyboardOpen) {
                        // Quick Prompt Chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            persona.quickReplies.forEachIndexed { idx, prompt ->
                                val isFirst = idx == 0
                                Surface(
                                    onClick = { if (!uiState.isSendingChikara) onSendMessage(prompt) },
                                    enabled = !uiState.isSendingChikara,
                                    shape = CircleShape,
                                    color = if (isFirst) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        extended.surfaceContainerLow
                                    },
                                    contentColor = if (isFirst) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = if (isFirst) null else BorderStroke(
                                        1.dp,
                                        extended.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.testTag("chikara_quick_reply_$idx")
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Composer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = composerText,
                            onValueChange = { if (it.length <= 2000) composerText = it },
                            placeholder = {
                                Text(
                                    text = "Say what's on your mind...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            },
                            singleLine = true,
                            shape = CircleShape,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (composerText.isNotBlank() && !uiState.isSendingChikara) {
                                        onSendMessage(composerText)
                                        composerText = ""
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = extended.surfaceContainerLow,
                                unfocusedContainerColor = extended.surfaceContainerLow,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = extended.outlineVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chikara_composer_input")
                        )

                        IconButton(
                            onClick = {
                                if (composerText.isNotBlank() && !uiState.isSendingChikara) {
                                    onSendMessage(composerText)
                                    composerText = ""
                                }
                            },
                            enabled = composerText.isNotBlank() && !uiState.isSendingChikara,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chikara_send_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (composerText.isNotBlank() && !uiState.isSendingChikara) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (uiState.isSendingChikara) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = stringResource(R.string.cd_send_message),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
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
private fun ChikaraModelBubble(senderTag: String, text: String) {
    val extended = LocalStillspaceColors.current
    Column(
        modifier = Modifier.fillMaxWidth(0.92f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = senderTag,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = RoundedCornerShape(
                topStart = 6.dp,
                topEnd = 18.dp,
                bottomEnd = 18.dp,
                bottomStart = 18.dp
            ),
            color = extended.surfaceContainerLow
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ChikaraUserBubble(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "You",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 6.dp,
                bottomEnd = 18.dp,
                bottomStart = 18.dp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}
