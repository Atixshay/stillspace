package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.findActivity
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutStillspace
import com.example.data.AppPreferences
import com.example.data.ChikaraAiService
import com.example.data.GmailAuthOutcome
import com.example.data.GmailMoodSheetSender
import com.example.data.MoodPeriodReport
import com.example.data.MoodReportGenerator
import com.example.data.PreferencesRepository
import com.example.data.ReportPeriodType
import com.example.data.StillspaceRepository
import com.example.data.configureAppCheck
import com.example.ui.components.BreathingExerciseDialog
import com.example.ui.components.MoodReportModal
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.PrivacyLockGateScreen
import com.example.ui.components.StillspaceBottomNav
import com.example.ui.components.StillspaceRoutes
import com.example.ui.screens.ChikaraAiScreen
import com.example.ui.screens.CircleScreen
import com.example.ui.screens.CreditsScreen
import com.example.ui.screens.DailyMoodTrackerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JournalCornerScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TermsScreen
import com.example.ui.theme.StillspaceTheme
import com.example.ui.viewmodel.StillspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run immediately after super.onCreate before Firebase.ai / setContent / ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val appContext = LocalContext.current.applicationContext
            val preferencesRepository = remember(appContext) { PreferencesRepository(appContext) }
            val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )

            StillspaceTheme(
                themeMode = prefs.themeMode,
                accentPalette = prefs.accentPalette
            ) {
                StillspaceRoot(
                    preferencesRepository = preferencesRepository,
                    prefs = prefs
                )
            }
        }
    }
}

@Composable
private fun StillspaceRoot(
    preferencesRepository: PreferencesRepository,
    prefs: AppPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )
    var isCheckingSession by remember { mutableStateOf(Firebase.auth.currentUser == null) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingSession = false
                    authError = null
                },
                onUnauthenticated = {
                    isCheckingSession = false
                },
                scope = scope
            )
        } else {
            isCheckingSession = false
        }
    }

    val user = currentUser
    when {
        isCheckingSession && user == null -> {
            StillspaceSplashLoading()
        }

        user == null -> {
            val authNavController = rememberNavController()
            NavHost(
                navController = authNavController,
                startDestination = StillspaceRoutes.ROUTE_LOGIN
            ) {
                composable(StillspaceRoutes.ROUTE_LOGIN) {
                    LoginScreen(
                        isLoading = isAuthLoading,
                        errorMessage = authError,
                        onGoogleSignIn = {
                            isAuthLoading = true
                            authError = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isAuthLoading = false
                                    authError = null
                                },
                                onAuthError = { msg ->
                                    isAuthLoading = false
                                    authError = msg
                                },
                                onAuthCancelled = {
                                    isAuthLoading = false
                                },
                                scope = scope
                            )
                        },
                        onNavigateRegister = {
                            authError = null
                            authNavController.navigate(StillspaceRoutes.ROUTE_REGISTER)
                        },
                        onNavigatePrivacy = {
                            authError = null
                            authNavController.navigate(StillspaceRoutes.ROUTE_PRIVACY)
                        },
                        onNavigateTerms = {
                            authError = null
                            authNavController.navigate(StillspaceRoutes.ROUTE_TERMS)
                        }
                    )
                }

                composable(StillspaceRoutes.ROUTE_REGISTER) {
                    RegisterScreen(
                        isLoading = isAuthLoading,
                        errorMessage = authError,
                        onCreateSpaceWithGoogle = { preferredName, enablePrivacyLock ->
                            isAuthLoading = true
                            authError = null
                            scope.launch {
                                preferencesRepository.saveRegistrationDraft(
                                    preferredName = preferredName,
                                    enablePrivacyLock = enablePrivacyLock
                                )
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isAuthLoading = false
                                        authError = null
                                    },
                                    onAuthError = { msg ->
                                        isAuthLoading = false
                                        authError = msg
                                    },
                                    onAuthCancelled = {
                                        isAuthLoading = false
                                    },
                                    scope = scope
                                )
                            }
                        },
                        onNavigateLogin = {
                            authError = null
                            authNavController.popBackStack()
                        }
                    )
                }

                composable(StillspaceRoutes.ROUTE_PRIVACY) {
                    PrivacyPolicyScreen(
                        backLabel = "Back to login",
                        onBack = { authNavController.popBackStack() }
                    )
                }

                composable(StillspaceRoutes.ROUTE_TERMS) {
                    TermsScreen(
                        backLabel = "Back to login",
                        onBack = { authNavController.popBackStack() }
                    )
                }
            }
        }

        else -> {
            key(user.uid) {
                AuthenticatedStillspaceApp(
                    userId = user.uid,
                    preferencesRepository = preferencesRepository,
                    prefs = prefs,
                    onSignOutRequested = {
                        signOutStillspace(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthenticatedStillspaceApp(
    userId: String,
    preferencesRepository: PreferencesRepository,
    prefs: AppPreferences,
    onSignOutRequested: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val repository = remember(appContext, userId) { StillspaceRepository(appContext) }
    val aiService = remember { ChikaraAiService() }

    val viewModel: StillspaceViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                StillspaceViewModel(
                    repository = repository,
                    aiService = aiService,
                    preferencesRepository = preferencesRepository,
                    currentUserId = userId
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ambientState by viewModel.ambientState.collectAsStateWithLifecycle()

    // Protect private journal/mood previews in Android Recents & screenshots when Privacy Lock is active
    val windowSecureActive = prefs.privacyLockEnabled || uiState.isPrivacyLocked
    DisposableEffect(context, windowSecureActive) {
        val window = context.findActivity()?.window
        if (windowSecureActive) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    if (uiState.isPrivacyLocked) {
        PrivacyLockGateScreen(
            pinError = uiState.pinError,
            lockoutSecondsLeft = uiState.pinLockoutSecondsLeft,
            isVerifying = uiState.isVerifyingPin,
            onSubmitPin = { candidate -> viewModel.verifyPrivacyPin(candidate) },
            onClearPinError = { viewModel.clearPinError() },
            onSignOut = {
                viewModel.pauseAudioForSignOut()
                onSignOutRequested()
            }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val memberName = uiState.userProfile?.preferredName?.ifBlank { "Maya" } ?: "Maya"

    var pendingGmailSend by remember { mutableStateOf<Pair<MoodPeriodReport, String?>?>(null) }
    var autoAttemptedMonthKey by remember(userId) { mutableStateOf<String?>(null) }

    suspend fun dispatchPreparedMoodSheet(
        accessToken: String,
        report: MoodPeriodReport,
        aiInsight: String?
    ) {
        val recipient = uiState.registeredEmail.trim()
        if (!GmailMoodSheetSender.isValidRecipientEmail(recipient)) {
            viewModel.failMoodEmail("No valid registered email address found for your account.")
            return
        }
        val csv = MoodReportGenerator.buildMoodSheetCsv(
            report = report,
            userName = memberName,
            registeredEmail = recipient
        )
        val body = MoodReportGenerator.buildEmailBody(
            report = report,
            userName = memberName,
            aiInsight = aiInsight
        )
        val bodyHtml = MoodReportGenerator.buildEmailHtml(
            report = report,
            userName = memberName,
            aiInsight = aiInsight
        )
        val result = GmailMoodSheetSender.sendMoodSheetEmail(
            accessToken = accessToken,
            toEmail = recipient,
            subject = "Stillspace ${report.title}",
            bodyText = body,
            csvAttachmentName = "stillspace_mood_sheet_${report.periodKey}.csv",
            csvContent = csv,
            bodyHtml = bodyHtml
        )
        result.onSuccess {
            val monthToMark = if (report.periodType == ReportPeriodType.MONTHLY) report.periodKey else null
            viewModel.completeMoodEmailSuccess(recipientEmail = recipient, monthKeyToMark = monthToMark)
        }.onFailure { err ->
            viewModel.failMoodEmail(err.message ?: "Couldn't send via Gmail right now. Please try Share CSV.")
        }
    }

    val gmailConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pending = pendingGmailSend
        pendingGmailSend = null
        if (pending == null) {
            viewModel.failMoodEmail("Email request expired. Please tap send again.")
            return@rememberLauncherForActivityResult
        }
        if (result.resultCode != Activity.RESULT_OK) {
            viewModel.failMoodEmail("Gmail permission was cancelled. You can still share the CSV file.")
            return@rememberLauncherForActivityResult
        }
        val token = GmailMoodSheetSender.extractTokenFromIntent(context, result.data)
        if (token.isNullOrBlank()) {
            viewModel.failMoodEmail("Couldn't obtain Gmail send permission. Please try again.")
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            dispatchPreparedMoodSheet(
                accessToken = token,
                report = pending.first,
                aiInsight = pending.second
            )
        }
    }

    fun sendReportViaGmail(report: MoodPeriodReport, aiInsight: String?) {
        val recipient = uiState.registeredEmail.trim()
        if (!GmailMoodSheetSender.isValidRecipientEmail(recipient)) {
            viewModel.failMoodEmail("No valid registered email address found on your account.")
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            viewModel.failMoodEmail("Unable to start Gmail authorization right now.")
            return
        }
        viewModel.beginSendingMoodEmail()
        coroutineScope.launch {
            when (val outcome = GmailMoodSheetSender.authorizeGmailSend(activity)) {
                is GmailAuthOutcome.Authorized -> {
                    dispatchPreparedMoodSheet(
                        accessToken = outcome.accessToken,
                        report = report,
                        aiInsight = aiInsight
                    )
                }
                is GmailAuthOutcome.NeedsConsent -> {
                    pendingGmailSend = report to aiInsight
                    try {
                        gmailConsentLauncher.launch(
                            IntentSenderRequest.Builder(outcome.intentSender).build()
                        )
                    } catch (_: Exception) {
                        pendingGmailSend = null
                        viewModel.failMoodEmail("Couldn't open Gmail permission screen. Try Share CSV instead.")
                    }
                }
                is GmailAuthOutcome.Failure -> {
                    viewModel.failMoodEmail(outcome.message)
                }
            }
        }
    }

    // Automatic new-month Mood Sheet Gmail delivery (only runs silently if already authorized)
    LaunchedEffect(
        prefs.monthlyMoodEmailEnabled,
        prefs.lastHandledMonthlyDigestMonth,
        uiState.registeredEmail,
        uiState.moodLogs.size,
        uiState.userProfile
    ) {
        if (!prefs.monthlyMoodEmailEnabled || uiState.userProfile == null) return@LaunchedEffect
        val recipient = uiState.registeredEmail.trim()
        if (!GmailMoodSheetSender.isValidRecipientEmail(recipient)) return@LaunchedEffect
        val prevMonthKey = MoodReportGenerator.previousMonthKey()
        if (prefs.lastHandledMonthlyDigestMonth == prevMonthKey || autoAttemptedMonthKey == prevMonthKey) {
            return@LaunchedEffect
        }
        val prevReport = MoodReportGenerator.buildMonthlyReport(uiState.moodLogs, prevMonthKey)
        if (prevReport.totalCheckIns <= 0) return@LaunchedEffect
        val activity = context.findActivity() ?: return@LaunchedEffect

        autoAttemptedMonthKey = prevMonthKey
        val outcome = GmailMoodSheetSender.authorizeGmailSend(activity)
        if (outcome is GmailAuthOutcome.Authorized) {
            val csv = MoodReportGenerator.buildMoodSheetCsv(
                report = prevReport,
                userName = memberName,
                registeredEmail = recipient
            )
            val body = MoodReportGenerator.buildEmailBody(
                report = prevReport,
                userName = memberName,
                aiInsight = null
            )
            val bodyHtml = MoodReportGenerator.buildEmailHtml(
                report = prevReport,
                userName = memberName,
                aiInsight = null
            )
            val sendResult = GmailMoodSheetSender.sendMoodSheetEmail(
                accessToken = outcome.accessToken,
                toEmail = recipient,
                subject = "Stillspace ${prevReport.title}",
                bodyText = body,
                csvAttachmentName = "stillspace_mood_sheet_${prevReport.periodKey}.csv",
                csvContent = csv,
                bodyHtml = bodyHtml
            )
            if (sendResult.isSuccess) {
                viewModel.completeMoodEmailSuccess(
                    recipientEmail = recipient,
                    monthKeyToMark = prevMonthKey
                )
            }
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val topLevelRoutes = remember {
        setOf(
            StillspaceRoutes.ROUTE_HOME,
            StillspaceRoutes.ROUTE_JOURNAL,
            StillspaceRoutes.ROUTE_CHIKARA,
            StillspaceRoutes.ROUTE_CIRCLE
        )
    }

    fun navigateTopLevel(route: String) {
        // Always pop overlay screens (Settings, Mood Tracker, Legal) cleanly so users never get stuck on Settings
        while (navController.currentBackStackEntry?.destination?.route !in topLevelRoutes &&
            navController.previousBackStackEntry != null
        ) {
            navController.popBackStack()
        }
        if (navController.currentBackStackEntry?.destination?.route == route) {
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isKeyboardOpen = WindowInsets.isImeVisible
    val showBottomBar = currentRoute != StillspaceRoutes.ROUTE_PRIVACY &&
        currentRoute != StillspaceRoutes.ROUTE_TERMS &&
        currentRoute != StillspaceRoutes.ROUTE_CREDITS &&
        !isKeyboardOpen

    val handleTopBarLockClick: () -> Unit = {
        if (prefs.privacyLockEnabled && prefs.hasConfiguredPin) {
            viewModel.lockPrivacyScreen()
        } else {
            viewModel.openPinSetupDialog()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 84.dp)
            )
        },
        bottomBar = {
            if (showBottomBar) {
                StillspaceBottomNav(
                    currentRoute = currentRoute,
                    liquidGlassEnabled = prefs.liquidGlassNav,
                    onNavigate = { route -> navigateTopLevel(route) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = StillspaceRoutes.ROUTE_HOME,
            enterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) },
            exitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) },
            popEnterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) },
            popExitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) }
        ) {
            composable(StillspaceRoutes.ROUTE_HOME) {
                HomeScreen(
                    uiState = uiState,
                    ambientState = ambientState,
                    isPrivacyLockEnabled = prefs.privacyLockEnabled,
                    monthlyEmailEnabled = prefs.monthlyMoodEmailEnabled,
                    lastHandledDigestMonth = prefs.lastHandledMonthlyDigestMonth,
                    contentPadding = innerPadding,
                    onSelectMood = { mood -> viewModel.selectMood(mood, persistToday = false) },
                    onToggleAmbient = { viewModel.toggleAmbientPlayPause() },
                    onOpenMoodTracker = { navController.navigate(StillspaceRoutes.ROUTE_MOOD_TRACKER) },
                    onOpenMonthlyDigest = { monthKey ->
                        viewModel.markMonthlyDigestHandled(monthKey)
                        viewModel.requestMonthlyReport(monthKey)
                    },
                    onDismissMonthlyDigest = { monthKey ->
                        viewModel.markMonthlyDigestHandled(monthKey)
                    },
                    onRequestWeeklyReport = { viewModel.requestWeeklyReport() },
                    onRequestMonthlyReport = { viewModel.requestMonthlyReport() },
                    onOpenChikara = { navigateTopLevel(StillspaceRoutes.ROUTE_CHIKARA) },
                    onOpenBreathing = { viewModel.startBreathingExercise() },
                    onOpenJournal = { navigateTopLevel(StillspaceRoutes.ROUTE_JOURNAL) },
                    onOpenSettings = {
                        if (currentRoute != StillspaceRoutes.ROUTE_SETTINGS) {
                            navController.navigate(StillspaceRoutes.ROUTE_SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onPrivacyLockClick = handleTopBarLockClick
                )
            }

            composable(StillspaceRoutes.ROUTE_MOOD_TRACKER) {
                DailyMoodTrackerScreen(
                    uiState = uiState,
                    isPrivacyLockEnabled = prefs.privacyLockEnabled,
                    contentPadding = innerPadding,
                    onBack = { navController.popBackStack() },
                    onSelectMood = { mood -> viewModel.selectMood(mood, persistToday = false) },
                    onToggleContextTag = { tag -> viewModel.toggleContextTag(tag) },
                    onLogTodayMood = { viewModel.logTodayMood() },
                    onToggleSaveAffirmation = { viewModel.toggleSaveCurrentAffirmation() },
                    onShuffleAffirmation = { viewModel.shuffleAffirmation() },
                    onSelectTrackerMonth = { monthKey -> viewModel.selectTrackerMonth(monthKey) },
                    onRequestWeeklyReport = { viewModel.requestWeeklyReport() },
                    onRequestMonthlyReport = { monthKey -> viewModel.requestMonthlyReport(monthKey) },
                    onOpenSettings = {
                        navController.navigate(StillspaceRoutes.ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onPrivacyLockClick = handleTopBarLockClick
                )
            }

            composable(StillspaceRoutes.ROUTE_JOURNAL) {
                JournalCornerScreen(
                    uiState = uiState,
                    ambientState = ambientState,
                    autoPlayAudio = prefs.autoPlayJournalAudio,
                    isPrivacyLockEnabled = prefs.privacyLockEnabled,
                    contentPadding = innerPadding,
                    onJournalEntered = { auto -> viewModel.onJournalScreenEntered(auto) },
                    onToggleAudio = { viewModel.toggleAmbientPlayPause() },
                    onSelectSoundscape = { track -> viewModel.selectSoundscape(track) },
                    onCyclePrompt = { viewModel.cycleJournalPrompt() },
                    onSetFontStyle = { style -> viewModel.setJournalFontStyle(style) },
                    onSaveEntry = { title, body, clear ->
                        viewModel.saveJournalEntry(title, body, clear)
                    },
                    onDeleteEntry = { entryId -> viewModel.deleteJournalEntry(entryId) },
                    onOpenMoodTracker = { navController.navigate(StillspaceRoutes.ROUTE_MOOD_TRACKER) },
                    onOpenSettings = {
                        navController.navigate(StillspaceRoutes.ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onPrivacyLockClick = handleTopBarLockClick
                )
            }

            composable(StillspaceRoutes.ROUTE_CHIKARA) {
                ChikaraAiScreen(
                    uiState = uiState,
                    isPrivacyLockEnabled = prefs.privacyLockEnabled,
                    contentPadding = innerPadding,
                    onSelectPersona = { persona -> viewModel.selectChikaraPersona(persona) },
                    onSendMessage = { msg -> viewModel.sendChikaraMessage(msg) },
                    onClearChat = { viewModel.clearPersonaConversation() },
                    onOpenMoodTracker = { navController.navigate(StillspaceRoutes.ROUTE_MOOD_TRACKER) },
                    onOpenSettings = {
                        navController.navigate(StillspaceRoutes.ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onPrivacyLockClick = handleTopBarLockClick
                )
            }

            composable(StillspaceRoutes.ROUTE_CIRCLE) {
                CircleScreen(
                    uiState = uiState,
                    isPrivacyLockEnabled = prefs.privacyLockEnabled,
                    contentPadding = innerPadding,
                    onToggleWaitlist = { viewModel.toggleCircleWaitlist() },
                    onOpenChikara = { navigateTopLevel(StillspaceRoutes.ROUTE_CHIKARA) },
                    onOpenMoodTracker = { navController.navigate(StillspaceRoutes.ROUTE_MOOD_TRACKER) },
                    onOpenSettings = {
                        navController.navigate(StillspaceRoutes.ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onPrivacyLockClick = handleTopBarLockClick
                )
            }

            composable(StillspaceRoutes.ROUTE_SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    prefs = prefs,
                    contentPadding = innerPadding,
                    onBack = { navController.popBackStack() },
                    onSetThemeMode = { mode -> viewModel.setThemeMode(mode) },
                    onSetAccentPalette = { palette -> viewModel.setAccentPalette(palette) },
                    onSetLiquidGlassNav = { enabled -> viewModel.setLiquidGlassNav(enabled) },
                    onSetSweetSerifJournal = { enabled -> viewModel.setSweetSerifJournal(enabled) },
                    onSetDefaultPersona = { persona ->
                        viewModel.selectChikaraPersona(persona, saveAsDefault = true)
                    },
                    onTogglePrivacyLock = { enabled ->
                        if (enabled) {
                            viewModel.openPinSetupDialog()
                        } else {
                            viewModel.setPrivacyLock(enabled = false)
                        }
                    },
                    onOpenPinSetup = { viewModel.openPinSetupDialog() },
                    onSetAutoPlayAudio = { enabled -> viewModel.setAutoPlayJournalAudio(enabled) },
                    onSetMonthlyMoodEmail = { enabled -> viewModel.setMonthlyMoodEmailEnabled(enabled) },
                    onRequestWeeklyReport = { viewModel.requestWeeklyReport() },
                    onRequestMonthlyReport = { viewModel.requestMonthlyReport() },
                    onUpdatePreferredName = { name -> viewModel.updatePreferredName(name) },
                    onExportData = {
                        viewModel.exportUserData { json ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "Stillspace Personal Data Export")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            try {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, "Export Stillspace Data (JSON)")
                                )
                            } catch (_: Exception) {
                                viewModel.failMoodEmail("No app available to open the export file.")
                            }
                        }
                    },
                    onDeleteAccount = {
                        viewModel.deleteAccountAndData {
                            onSignOutRequested()
                        }
                    },
                    onOpenMoodTracker = { navController.navigate(StillspaceRoutes.ROUTE_MOOD_TRACKER) },
                    onPrivacyLockClick = handleTopBarLockClick,
                    onOpenPrivacyPolicy = { navController.navigate(StillspaceRoutes.ROUTE_PRIVACY) },
                    onOpenTerms = { navController.navigate(StillspaceRoutes.ROUTE_TERMS) },
                    onOpenCredits = { navController.navigate(StillspaceRoutes.ROUTE_CREDITS) },
                    onSignOut = {
                        viewModel.pauseAudioForSignOut()
                        onSignOutRequested()
                    }
                )
            }

            composable(StillspaceRoutes.ROUTE_PRIVACY) {
                PrivacyPolicyScreen(
                    backLabel = "Back to settings",
                    onBack = { navController.popBackStack() }
                )
            }

            composable(StillspaceRoutes.ROUTE_TERMS) {
                TermsScreen(
                    backLabel = "Back to settings",
                    onBack = { navController.popBackStack() }
                )
            }

            composable(StillspaceRoutes.ROUTE_CREDITS) {
                CreditsScreen(
                    backLabel = "Back to settings",
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    val activeReport = uiState.activeReportSheet
    if (activeReport != null) {
        val availableMonths = remember(uiState.moodLogs) {
            MoodReportGenerator.availableMonthKeys(uiState.moodLogs)
        }
        val shareCsvSheet: (MoodPeriodReport, String?) -> Unit = { report, aiInsight ->
            val csv = MoodReportGenerator.buildMoodSheetCsv(
                report = report,
                userName = memberName,
                registeredEmail = uiState.registeredEmail
            )
            val fileUri = MoodReportGenerator.writeMoodSheetToCacheFile(
                context = context,
                csvContent = csv,
                fileNamePrefix = "stillspace_mood_sheet_${report.periodKey}"
            )
            val emailBody = MoodReportGenerator.buildEmailBody(
                report = report,
                userName = memberName,
                aiInsight = aiInsight
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "Stillspace ${report.title}")
                putExtra(Intent.EXTRA_TEXT, emailBody)
                putExtra(Intent.EXTRA_STREAM, fileUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (report.periodType == ReportPeriodType.MONTHLY) {
                viewModel.markMonthlyDigestHandled(report.periodKey)
            }
            try {
                context.startActivity(
                    Intent.createChooser(shareIntent, "Share Mood Sheet (.csv)")
                )
            } catch (_: Exception) {
                viewModel.failMoodEmail("No app found on this device to open or share CSV files.")
            }
        }

        MoodReportModal(
            report = activeReport,
            availableMonths = availableMonths,
            registeredEmail = uiState.registeredEmail,
            aiInsight = uiState.reportAiInsight,
            isGeneratingInsight = uiState.isGeneratingReportInsight,
            insightError = uiState.reportInsightError,
            isSendingEmail = uiState.isSendingMoodEmail,
            emailSuccessMessage = uiState.moodEmailSuccessMessage,
            emailErrorMessage = uiState.moodEmailError,
            onSelectWeekly = { viewModel.requestWeeklyReport() },
            onSelectMonth = { monthKey -> viewModel.requestMonthlyReport(monthKey) },
            onAskChikara = { viewModel.askChikaraAboutReport() },
            onEmailMoodSheet = { report, insight -> sendReportViaGmail(report, insight) },
            onShareMoodSheet = { report, insight -> shareCsvSheet(report, insight) },
            onDismiss = { viewModel.dismissReportSheet() }
        )
    }

    if (uiState.isBreathingOpen) {
        BreathingExerciseDialog(
            phase = uiState.breathingPhase,
            secondsLeft = uiState.breathingSecondsLeft,
            onDismiss = { viewModel.stopBreathingExercise() }
        )
    }

    if (uiState.showPinSetupDialog) {
        PinSetupDialog(
            onDismiss = { viewModel.closePinSetupDialog() },
            onSavePin = { pin -> viewModel.setPrivacyLock(enabled = true, pin = pin) }
        )
    }
}

@Composable
private fun StillspaceSplashLoading() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Eco,
                    contentDescription = stringResource(R.string.cd_stillspace_logo),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "Stillspace",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
