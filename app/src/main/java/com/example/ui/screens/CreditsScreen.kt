package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalStillspaceColors
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PlayfairDisplayFamily

private const val ARCT_GITHUB_URL = "https://github.com/Arct-Development"
private const val ATISHAY_GITHUB_URL = "https://github.com/Atixshay"

internal fun isAllowedCreditsUrl(rawUrl: String): Boolean {
    val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
    val scheme = parsed.scheme?.lowercase() ?: return false
    val host = parsed.host?.lowercase() ?: return false
    return scheme == "https" && (host == "github.com" || host == "www.github.com")
}

private fun openCreditUrl(context: Context, url: String) {
    if (!isAllowedCreditsUrl(url)) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
fun CreditsScreen(
    backLabel: String,
    onBack: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = extended.surfaceContainerLow,
                    border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("credits_back_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(text = backLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(
                    text = "Stillspace · 2026",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.credits_eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = stringResource(R.string.credits_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = extended.surfaceContainerLow,
                border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = stringResource(R.string.cd_stillspace_logo),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Built with calm & care",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.credits_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            CreditProfileCard(
                monogram = "AD",
                roleLabel = "DEVELOPMENT COLLECTIVE",
                name = "Arct Developments",
                description = "Engineering home behind Stillspace's architecture, tooling, and releases.",
                accentBg = MaterialTheme.colorScheme.primary,
                accentFg = MaterialTheme.colorScheme.onPrimary,
                linkLabel = "github.com/Arct-Development",
                linkIcon = Icons.Rounded.Code,
                buttonTestTag = "credits_arct_github_button",
                onLinkClick = { openCreditUrl(context, ARCT_GITHUB_URL) }
            )

            CreditProfileCard(
                monogram = "A",
                roleLabel = "DEVELOPER & CREATOR",
                name = "Atishay",
                description = "App engineering, Android experience, backend security, and release builds.",
                accentBg = MaterialTheme.colorScheme.secondaryContainer,
                accentFg = MaterialTheme.colorScheme.onSecondaryContainer,
                linkLabel = "github.com/Atixshay",
                linkIcon = Icons.Rounded.Code,
                buttonTestTag = "credits_atishay_github_button",
                onLinkClick = { openCreditUrl(context, ATISHAY_GITHUB_URL) }
            )

            CreditProfileCard(
                monogram = "V",
                roleLabel = "CO-CREATOR & DEVELOPER",
                name = "Vedika",
                description = "Creative direction, thoughtful product shaping, and bringing Stillspace's warmth to life.",
                accentBg = MaterialTheme.colorScheme.tertiaryContainer,
                accentFg = MaterialTheme.colorScheme.onTertiaryContainer
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Thank you for spending a quiet moment here.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = PlayfairDisplayFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Button(
                onClick = onBack,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("credits_done_button")
            ) {
                Text(text = backLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CreditProfileCard(
    monogram: String,
    roleLabel: String,
    name: String,
    description: String,
    accentBg: Color,
    accentFg: Color,
    linkLabel: String? = null,
    linkIcon: ImageVector? = null,
    buttonTestTag: String? = null,
    onLinkClick: (() -> Unit)? = null
) {
    val extended = LocalStillspaceColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = extended.surfaceContainerLowest,
        border = BorderStroke(1.dp, extended.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = monogram,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = accentFg
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = roleLabel,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (linkLabel != null && onLinkClick != null) {
                OutlinedButton(
                    onClick = onLinkClick,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .then(if (buttonTestTag != null) Modifier.testTag(buttonTestTag) else Modifier)
                ) {
                    if (linkIcon != null) {
                        Icon(
                            imageVector = linkIcon,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                    }
                    Text(
                        text = linkLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = stringResource(R.string.cd_external_link),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
