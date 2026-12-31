package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.data.model.ChikaraPersona
import com.example.ui.components.StillspaceTopBar
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.LocalStillspaceColors
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.StillspaceUiState

@Composable
fun SettingsScreen(
    uiState: StillspaceUiState,
    prefs: AppPreferences,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPalette: (AccentPalette) -> Unit,
    onSetLiquidGlassNav: (Boolean) -> Unit,
    onSetSweetSerifJournal: (Boolean) -> Unit,
    onSetDefaultPersona: (ChikaraPersona) -> Unit,
    onTogglePrivacyLock: (Boolean) -> Unit,
    onOpenPinSetup: () -> Unit,
    onSetAutoPlayAudio: (Boolean) -> Unit,
    onSetMonthlyMoodEmail: (Boolean) -> Unit,
    onRequestWeeklyReport: () -> Unit,
    onRequestMonthlyReport: () -> Unit,
    onUpdatePreferredName: (String) -> Unit,
    onExportData: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenMoodTracker: () -> Unit,
    onPrivacyLockClick: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenCredits: () -> Unit,
    onSignOut: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    val streak = uiState.userProfile?.streakDays ?: 1L
    val userName = uiState.userProfile?.preferredName?.ifBlank { "Maya" } ?: "Maya"
    val email = uiState.userProfile?.email?.ifBlank { "Signed in with Google" } ?: "Signed in with Google"
    val defaultPersona = ChikaraPersona.fromId(uiState.userProfile?.defaultPersona)

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isDeletingAccount) showDeleteConfirmDialog = false },
            title = { Text("Delete account & all data?") },
            text = {
                Text(
                    "This permanently erases your mood check-ins, journal entries, saved affirmations, Chikara conversations, and local PIN settings. This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAccount()
                    },
                    enabled = !uiState.isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("settings_confirm_delete_button")
                ) {
                    Text("Erase everything")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmDialog = false },
                    enabled = !uiState.isDeletingAccount
                ) {
                    Text("Keep my space")
                }
            }
        )
    }

    if (showEditNameDialog) {
        var draftName by remember(userName) { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Preferred name") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text("What should Chikara call you?") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftName.isNotBlank()) {
                            onUpdatePreferredName(draftName.trim())
                            showEditNameDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            StillspaceTopBar(
                streakDays = streak,
                isPrivacyLockEnabled = prefs.privacyLockEnabled,
                isSettingsActive = true,
                onBackClick = onBack,
                onStreakClick = onOpenMoodTracker,
                onPrivacyLockClick = onPrivacyLockClick,
                onSettingsClick = onBack
            )

            // Header & Identity Card
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Customize your space",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Settings & Preferences",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLowest,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userName.firstOrNull()?.uppercase() ?: "M",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { showEditNameDialog = true },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("settings_edit_name_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit preferred name",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = extended.surfaceContainerLow
                        ) {
                            Text(
                                text = if (prefs.privacyLockEnabled) "Private lock on" else "Lock off",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Theme & Look
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Theme & Look",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLowest,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Color mode
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Color mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                    ThemeMode.entries.forEach { mode ->
                                        val selected = prefs.themeMode == mode
                                        Surface(
                                            onClick = { onSetThemeMode(mode) },
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary else extended.surfaceContainerLow,
                                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_theme_${mode.key}")
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Whimsy accent
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Whimsy accent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = prefs.accentPalette.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AccentPalette.entries.forEach { palette ->
                                    val selected = prefs.accentPalette == palette
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onSetAccentPalette(palette) }
                                            .testTag("settings_accent_${palette.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(palette.swatch)
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(
                                                            width = 2.5.dp,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            shape = CircleShape
                                                        )
                                                    } else {
                                                        Modifier.border(
                                                            width = 1.dp,
                                                            color = extended.outlineVariant.copy(alpha = 0.5f),
                                                            shape = CircleShape
                                                        )
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.4f))

                        SettingToggleRow(
                            title = "Liquid glass nav bar",
                            subtitle = "Translucent floating dock",
                            checked = prefs.liquidGlassNav,
                            onCheckedChange = onSetLiquidGlassNav,
                            testTag = "settings_liquid_glass_switch"
                        )

                        HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.4f))

                        SettingToggleRow(
                            title = "Sweet serif journal font",
                            subtitle = "Playfair Display for calm reading",
                            checked = prefs.sweetSerifJournal,
                            onCheckedChange = onSetSweetSerifJournal,
                            testTag = "settings_serif_font_switch"
                        )
                    }
                }
            }

            // Chikara AI Configuration (Firebase AI Logic — zero API key required)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chikara AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Connected",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLowest,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Chikara runs securely on Gemini via Firebase AI Logic—no manual API key needed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Default Chikara persona",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChikaraPersona.entries.forEach { personaOption ->
                                val selected = defaultPersona == personaOption
                                Surface(
                                    onClick = { onSetDefaultPersona(personaOption) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        extended.surfaceContainerLow
                                    },
                                    contentColor = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = if (selected) null else BorderStroke(
                                        1.dp,
                                        extended.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_persona_${personaOption.id}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(
                                            text = personaOption.title,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = personaOption.roleDesc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Privacy & Audio
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Privacy & Audio",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLowest,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingToggleRow(
                            title = "4-digit personal lock",
                            subtitle = "Require PIN on app open",
                            checked = prefs.privacyLockEnabled,
                            onCheckedChange = onTogglePrivacyLock,
                            testTag = "settings_privacy_lock_switch"
                        )

                        if (prefs.privacyLockEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onOpenPinSetup,
                                    modifier = Modifier.testTag("settings_change_pin_button")
                                ) {
                                    Text(
                                        text = "Customize 4-digit PIN",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.4f))

                        SettingToggleRow(
                            title = "Auto-play lo-fi in Journal",
                            subtitle = "Soft rain & ASMR whisper",
                            checked = prefs.autoPlayJournalAudio,
                            onCheckedChange = onSetAutoPlayAudio,
                            testTag = "settings_autoplay_audio_switch"
                        )
                    }
                }
            }

            // Mood Reports & Monthly Email Sheet
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mood Reports & Monthly Sheet",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLowest,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val targetMail = uiState.registeredEmail.ifBlank { "your registered Google email" }
                        SettingToggleRow(
                            title = "Monthly mood sheet email",
                            subtitle = "Automatically sends your monthly CSV mood sheet to $targetMail via Gmail each new month",
                            checked = prefs.monthlyMoodEmailEnabled,
                            onCheckedChange = onSetMonthlyMoodEmail,
                            testTag = "settings_monthly_mood_email_switch"
                        )

                        HorizontalDivider(color = extended.outlineVariant.copy(alpha = 0.4f))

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
                                    .testTag("settings_weekly_report_button")
                            ) {
                                Text("Weekly report", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onRequestMonthlyReport,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_monthly_report_button")
                            ) {
                                Text("Monthly sheet", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Your Data & Privacy Rights (India DPDP Act & GDPR)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Your Data & Privacy Rights",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = extended.surfaceContainerLowest,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Your entries are encrypted in transit and never sold. Under DPDP & GDPR rules, you can download or permanently erase everything anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = onExportData,
                            enabled = !uiState.isExportingData && !uiState.isDeletingAccount,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_export_data_button")
                        ) {
                            if (uiState.isExportingData) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (uiState.isExportingData) "Preparing JSON export..." else "Export my data (JSON)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = { showDeleteConfirmDialog = true },
                            enabled = !uiState.isDeletingAccount && !uiState.isExportingData,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_delete_account_button")
                        ) {
                            if (uiState.isDeletingAccount) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.error,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (uiState.isDeletingAccount) "Erasing your records..." else "Delete account & all data",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Legal & Sign Out
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier.testTag("settings_privacy_policy_link")
                    ) {
                        Text(
                            text = "Privacy Policy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                    TextButton(
                        onClick = onOpenTerms,
                        modifier = Modifier.testTag("settings_terms_link")
                    ) {
                        Text(
                            text = "Terms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                    TextButton(
                        onClick = onOpenCredits,
                        modifier = Modifier.testTag("settings_credits_link")
                    ) {
                        Text(
                            text = "Credits",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }

                Button(
                    onClick = onSignOut,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Sign out of Stillspace",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
