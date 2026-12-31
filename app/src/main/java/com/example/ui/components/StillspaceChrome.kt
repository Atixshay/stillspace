package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Diversity1
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Battery1Bar
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Diversity1
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.MoodType
import com.example.ui.theme.LocalStillspaceColors
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PlayfairDisplayFamily

object StillspaceRoutes {
    const val ROUTE_LOGIN = "login"
    const val ROUTE_REGISTER = "register"
    const val ROUTE_HOME = "home"
    const val ROUTE_MOOD_TRACKER = "mood_tracker"
    const val ROUTE_JOURNAL = "journal"
    const val ROUTE_CHIKARA = "chikara"
    const val ROUTE_CIRCLE = "circle"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_PRIVACY = "privacy_policy"
    const val ROUTE_TERMS = "terms"
    const val ROUTE_CREDITS = "credits"
}

fun moodIcon(mood: MoodType): ImageVector = when (mood) {
    MoodType.GROUNDED -> Icons.Rounded.Spa
    MoodType.DRIFTING -> Icons.Rounded.Cloud
    MoodType.OVERWHELMED -> Icons.Rounded.Waves
    MoodType.HAPPY -> Icons.Rounded.WbSunny
    MoodType.BURNTOUT -> Icons.Rounded.Battery1Bar
    MoodType.HOPEFUL -> Icons.Rounded.Flare
}

@Composable
fun StillspaceTopBar(
    streakDays: Long,
    isPrivacyLockEnabled: Boolean,
    isSettingsActive: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    onStreakClick: () -> Unit,
    onPrivacyLockClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalStillspaceColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("top_bar_back_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(extended.surfaceContainerLow)
                            .border(
                                width = 1.dp,
                                color = extended.outlineVariant.copy(alpha = 0.6f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = stringResource(R.string.cd_stillspace_logo),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Text(
                text = "Stillspace",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Surface(
                onClick = onStreakClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .testTag("top_bar_streak_chip")
                    .height(34.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${streakDays}d",
                        style = MonoSmallStyle,
                        maxLines = 1
                    )
                }
            }

            IconButton(
                onClick = onPrivacyLockClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_bar_privacy_lock_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPrivacyLockEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else extended.surfaceContainerLow
                        )
                        .border(
                            width = 1.dp,
                            color = extended.outlineVariant.copy(alpha = 0.6f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPrivacyLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = stringResource(R.string.cd_privacy_lock),
                        tint = if (isPrivacyLockEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_bar_settings_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSettingsActive) MaterialTheme.colorScheme.primary
                            else extended.surfaceContainerLow
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSettingsActive) MaterialTheme.colorScheme.primary
                            else extended.outlineVariant.copy(alpha = 0.6f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = if (isSettingsActive) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PrimaryDestinations = listOf(
    NavDestination(
        route = StillspaceRoutes.ROUTE_HOME,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_item_home"
    ),
    NavDestination(
        route = StillspaceRoutes.ROUTE_JOURNAL,
        label = "Journal",
        selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_item_journal"
    ),
    NavDestination(
        route = StillspaceRoutes.ROUTE_CHIKARA,
        label = "Chikara",
        selectedIcon = Icons.Rounded.Spa,
        unselectedIcon = Icons.Outlined.Spa,
        testTag = "nav_item_chikara"
    ),
    NavDestination(
        route = StillspaceRoutes.ROUTE_CIRCLE,
        label = "Circle",
        selectedIcon = Icons.Rounded.Diversity1,
        unselectedIcon = Icons.Outlined.Diversity1,
        testTag = "nav_item_circle"
    )
)

internal fun resolveNavDragSlot(
    xPx: Float,
    widthPx: Int,
    slotCount: Int,
    previousSlot: Int?
): Int {
    if (widthPx <= 0 || slotCount <= 1) return 0
    val slotWidth = widthPx.toFloat() / slotCount.toFloat()
    val raw = (xPx / slotWidth).toInt().coerceIn(0, slotCount - 1)
    if (previousSlot == null || raw == previousSlot) return raw
    val margin = slotWidth * 0.12f
    val prevLeft = previousSlot * slotWidth
    val prevRight = (previousSlot + 1) * slotWidth
    return when {
        xPx < prevLeft - margin -> raw
        xPx > prevRight + margin -> raw
        else -> previousSlot
    }
}

@Composable
fun StillspaceBottomNav(
    currentRoute: String?,
    liquidGlassEnabled: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalStillspaceColors.current
    val haptic = LocalHapticFeedback.current
    val effectiveCurrent = if (currentRoute == StillspaceRoutes.ROUTE_MOOD_TRACKER) {
        StillspaceRoutes.ROUTE_HOME
    } else {
        currentRoute
    }
    val activeIndex = PrimaryDestinations.indexOfFirst { it.route == effectiveCurrent }
    val latestOnNavigate by rememberUpdatedState(onNavigate)
    val latestActiveIndex by rememberUpdatedState(activeIndex)

    var isDragging by remember { mutableStateOf(false) }
    var dragSlotIndex by remember { mutableStateOf<Int?>(null) }
    var pendingSlotIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(activeIndex, pendingSlotIndex) {
        val pending = pendingSlotIndex ?: return@LaunchedEffect
        if (activeIndex == pending) {
            pendingSlotIndex = null
        } else {
            kotlinx.coroutines.delay(500L)
            pendingSlotIndex = null
        }
    }

    val glassBaseBrush = if (liquidGlassEnabled) {
        if (extended.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xD12A2C28),
                    Color(0xB81A1B18)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xD4FFFFFF),
                    Color(0xB5EFEAE0)
                )
            )
        }
    } else {
        Brush.verticalGradient(
            listOf(extended.surfaceContainerLow, extended.surfaceContainerLow)
        )
    }

    val glassSheenBrush = if (liquidGlassEnabled) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = if (extended.isDark) 0.16f else 0.58f),
            0.45f to Color.White.copy(alpha = if (extended.isDark) 0.04f else 0.14f),
            1.0f to MaterialTheme.colorScheme.primary.copy(alpha = if (extended.isDark) 0.08f else 0.05f)
        )
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    val refractiveBorderBrush = if (liquidGlassEnabled) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (extended.isDark) 0.36f else 0.95f),
                MaterialTheme.colorScheme.primary.copy(alpha = if (extended.isDark) 0.28f else 0.22f),
                Color.White.copy(alpha = if (extended.isDark) 0.14f else 0.72f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                extended.outlineVariant.copy(alpha = 0.5f),
                extended.outlineVariant.copy(alpha = 0.5f)
            )
        )
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isDragging) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "glass_pill_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 372.dp)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (liquidGlassEnabled) 18.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                )
        ) {
            // Layer 1: Blurred frosted glass aura under-layer (only the backdrop blurs, keeping icons crisp)
            if (liquidGlassEnabled) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .blur(16.dp)
                )
            }

            // Layer 2: Translucent glass capsule + specular top sheen + refractive border
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(glassBaseBrush)
                    .background(glassSheenBrush)
                    .border(
                        width = if (liquidGlassEnabled) 1.3.dp else 1.dp,
                        brush = refractiveBorderBrush,
                        shape = CircleShape
                    )
            )

            // Layer 3: Gliding discrete-area glass indicator + interactive slide/tap slots
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .pointerInput(Unit) {
                        var currentSlotInDrag: Int? = null
                        try {
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    val initialSlot = resolveNavDragSlot(
                                        xPx = startOffset.x,
                                        widthPx = size.width,
                                        slotCount = PrimaryDestinations.size,
                                        previousSlot = null
                                    )
                                    isDragging = true
                                    dragSlotIndex = initialSlot
                                    currentSlotInDrag = initialSlot
                                    if (initialSlot != latestActiveIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val nextSlot = resolveNavDragSlot(
                                        xPx = change.position.x,
                                        widthPx = size.width,
                                        slotCount = PrimaryDestinations.size,
                                        previousSlot = currentSlotInDrag
                                    )
                                    if (nextSlot != currentSlotInDrag) {
                                        currentSlotInDrag = nextSlot
                                        dragSlotIndex = nextSlot
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    val finalSlot = currentSlotInDrag ?: dragSlotIndex
                                    currentSlotInDrag = null
                                    dragSlotIndex = null
                                    isDragging = false
                                    if (finalSlot != null) {
                                        pendingSlotIndex = finalSlot
                                        latestOnNavigate(PrimaryDestinations[finalSlot].route)
                                    }
                                },
                                onDragCancel = {
                                    currentSlotInDrag = null
                                    dragSlotIndex = null
                                    isDragging = false
                                }
                            )
                        } finally {
                            isDragging = false
                            dragSlotIndex = null
                        }
                    }
                    .testTag("stillspace_bottom_nav")
            ) {
                val count = PrimaryDestinations.size
                val slotWidth = maxWidth / count
                val resolvedSlot = dragSlotIndex ?: pendingSlotIndex ?: activeIndex
                val showPill = resolvedSlot in 0 until count

                val animatedOffsetX by animateDpAsState(
                    targetValue = slotWidth * resolvedSlot.coerceAtLeast(0),
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "glass_active_pill_offset"
                )

                if (showPill) {
                    val activePillBrush = if (liquidGlassEnabled) {
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.primary
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(animatedOffsetX.roundToPx(), 0) }
                            .width(slotWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp, vertical = 1.dp)
                            .scale(pillScale)
                            .clip(CircleShape)
                            .background(activePillBrush)
                            .then(
                                if (liquidGlassEnabled) {
                                    Modifier.border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.55f),
                                                Color.White.copy(alpha = 0.08f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryDestinations.forEachIndexed { index, dest ->
                        val selected = resolvedSlot == index
                        val contentColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val interactionSource = remember(dest.route) { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        isDragging = false
                                        dragSlotIndex = null
                                        pendingSlotIndex = index
                                        onNavigate(dest.route)
                                    }
                                )
                                .semantics { this.selected = selected }
                                .testTag(dest.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BreathingExerciseDialog(
    phase: String,
    secondsLeft: Int,
    onDismiss: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    val targetScale = when (phase) {
        "Inhale" -> 1.12f
        "Hold" -> 1.12f
        else -> 0.85f
    }
    val circleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "breath_circle_scale"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = extended.surfaceContainerLowest,
            tonalElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .testTag("breathing_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4-7-8 calm breath",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_breathing_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(extended.surfaceContainerLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .scale(circleScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = phase,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${secondsLeft}s",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Breathe in for 4 seconds, hold for 7, exhale slowly for 8.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onDismiss,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("done_breathing_button")
                ) {
                    Text(
                        text = "I feel steadier",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyLockGateScreen(
    pinError: String?,
    lockoutSecondsLeft: Int,
    isVerifying: Boolean,
    onSubmitPin: (String) -> Unit,
    onClearPinError: () -> Unit,
    onSignOut: () -> Unit
) {
    val extended = LocalStillspaceColors.current
    var enteredPin by remember { mutableStateOf("") }
    val isLockedOut = lockoutSecondsLeft > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.cd_privacy_lock),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Stillspace is locked",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Enter your personal 4-digit privacy PIN to open your journal and mood logs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            PinDotsRow(length = enteredPin.length)

            if (pinError != null) {
                Text(
                    text = pinError,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            PinKeypad(
                enabled = !isLockedOut && !isVerifying,
                onDigit = { digit ->
                    if (!isLockedOut && !isVerifying && enteredPin.length < 4) {
                        val next = enteredPin + digit
                        enteredPin = next
                        onClearPinError()
                        if (next.length == 4) {
                            onSubmitPin(next)
                            enteredPin = ""
                        }
                    }
                },
                onBackspace = {
                    if (!isLockedOut && !isVerifying && enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                        onClearPinError()
                    }
                },
                surfaceColor = extended.surfaceContainerLow
            )

            TextButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("lock_gate_sign_out_button")
            ) {
                Text(
                    text = "Sign out instead",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PinSetupDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    val extended = LocalStillspaceColors.current
    var draftPin by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = extended.surfaceContainerLowest,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .testTag("pin_setup_dialog")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Set 4-digit privacy PIN",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Choose a personal 4-digit PIN to protect your journal and mood check-ins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                PinDotsRow(length = draftPin.length)
                PinKeypad(
                    enabled = true,
                    onDigit = { d -> if (draftPin.length < 4) draftPin += d },
                    onBackspace = { if (draftPin.isNotEmpty()) draftPin = draftPin.dropLast(1) },
                    surfaceColor = extended.surfaceContainerLow
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSavePin(draftPin) },
                        enabled = draftPin.length == 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_setup_save_button")
                    ) {
                        Text("Save PIN")
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDotsRow(length: Int) {
    val extended = LocalStillspaceColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(4) { idx ->
            val filled = idx < length
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else extended.surfaceContainerHigh
                    )
                    .border(
                        width = 1.dp,
                        color = if (filled) MaterialTheme.colorScheme.primary
                        else extended.outlineVariant,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun PinKeypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    surfaceColor: Color
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "back")
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(modifier = Modifier.size(60.dp))
                        "back" -> Surface(
                            onClick = onBackspace,
                            enabled = enabled,
                            shape = CircleShape,
                            color = surfaceColor,
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("pin_key_backspace")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Delete digit",
                                    tint = if (enabled) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                        }
                        else -> Surface(
                            onClick = { onDigit(key) },
                            enabled = enabled,
                            shape = CircleShape,
                            color = surfaceColor,
                            modifier = Modifier
                                .size(60.dp)
                                .testTag("pin_key_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
