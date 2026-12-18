package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.NeetDatabase
import com.example.data.local.SyncPreferences
import com.example.data.model.AdminFeatureFlags
import com.example.data.model.AppVersionUtils
import com.example.data.model.AuthIntent
import com.example.data.model.AuthValidation
import com.example.data.model.StudentBackupAttempt
import com.example.data.model.StudentBackupLog
import com.example.data.model.StudentBackupTask
import com.example.data.model.StudentBackupTopic
import com.example.data.model.StudentDataExporter
import com.example.data.model.StudentRegistrationDraft
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.data.repository.AdminRepository
import com.example.data.repository.AiLearningRepository
import com.example.data.repository.StudyRepository
import com.example.firebase.ConnectivityObserver
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.components.GlassAmbientBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSurface
import com.example.ui.screens.AccountRejectedScreen
import com.example.ui.screens.AccountSuspendedScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AuthSessionErrorScreen
import com.example.ui.screens.BrandedSplashLoadingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DoubtSolverScreen
import com.example.ui.screens.ForceUpdateScreen
import com.example.ui.screens.MaintenanceModeScreen
import com.example.ui.screens.OnboardingCarouselScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.StudentNotificationsScreen
import com.example.ui.screens.StudentProfileScreen
import com.example.ui.screens.StudentSearchScreen
import com.example.ui.screens.StudyTrackingScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.screens.TestPracticeScreen
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeetPulseTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.ProfileGateState
import com.example.ui.viewmodel.StudyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var deepLinkAdminLogin by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        deepLinkAdminLogin = isAdminDeepLink(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            NeetPulseTheme {
                NeetPulseApp(
                    openAdminLoginDirectly = deepLinkAdminLogin,
                    onAdminRouteConsumed = { deepLinkAdminLogin = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isAdminDeepLink(intent)) {
            deepLinkAdminLogin = true
        }
    }

    private fun isAdminDeepLink(intent: android.content.Intent?): Boolean {
        val data = intent?.data ?: return false
        return data.scheme.equals("neetpulse", ignoreCase = true) &&
            data.host.equals("admin-login", ignoreCase = true)
    }
}

private data class NavTabItem(
    val index: Int,
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun NeetPulseApp(
    auth: FirebaseAuth = Firebase.auth,
    openAdminLoginDirectly: Boolean = false,
    onAdminRouteConsumed: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var pendingAuthIntent by remember { mutableStateOf(AuthIntent.STUDENT_LOGIN) }
    var pendingRegistrationDraft by remember { mutableStateOf<StudentRegistrationDraft?>(null) }
    var authBounceError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncPrefs = remember(context) { SyncPreferences(context.applicationContext) }
    var onboardingReady by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(false) }

    LaunchedEffect(syncPrefs) {
        showOnboarding = !syncPrefs.hasCompletedOnboarding()
        onboardingReady = true
    }

    GlassAmbientBackground {
        val user = currentUser
        if (user == null) {
            if (!onboardingReady && !openAdminLoginDirectly) {
                BrandedSplashLoadingScreen("Preparing NeetPulse...")
            } else if (showOnboarding && !openAdminLoginDirectly) {
                OnboardingCarouselScreen(
                    onFinished = {
                        showOnboarding = false
                        scope.launch { syncPrefs.setOnboardingCompleted(true) }
                    }
                )
            } else {
                AuthScreen(
                    initialErrorMessage = authBounceError,
                    openAdminLoginDirectly = openAdminLoginDirectly,
                    onAdminRouteConsumed = onAdminRouteConsumed,
                    onAuthSuccess = { intent, draft ->
                        pendingAuthIntent = intent
                        pendingRegistrationDraft = draft
                        authBounceError = null
                        currentUser = Firebase.auth.currentUser
                    },
                    onClearInitialError = { authBounceError = null }
                )
            }
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedWorkspace(
                    currentUserId = uid,
                    authIntent = pendingAuthIntent,
                    registrationDraft = pendingRegistrationDraft,
                    onSignedOut = { bounceError ->
                        pendingAuthIntent = AuthIntent.STUDENT_LOGIN
                        pendingRegistrationDraft = null
                        authBounceError = bounceError
                        currentUser = null
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    authIntent: AuthIntent,
    registrationDraft: StudentRegistrationDraft?,
    onSignedOut: (String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val studyViewModel: StudyViewModel = viewModel(
        key = "study_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val dao = NeetDatabase.getInstance(app).neetDao()
                val syncPrefs = SyncPreferences(app)
                StudyViewModel(
                    studyRepo = StudyRepository(db, dao, syncPrefs),
                    adminRepo = AdminRepository(db, dao, syncPrefs),
                    currentUserId = currentUserId,
                    authIntent = authIntent,
                    registrationDraft = registrationDraft
                )
            }
        }
    )

    val aiViewModel: AiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val dao = NeetDatabase.getInstance(app).neetDao()
                val syncPrefs = SyncPreferences(app)
                AiViewModel(
                    aiRepo = AiLearningRepository(dao, syncPrefs),
                    studyRepo = StudyRepository(db, dao, syncPrefs),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by studyViewModel.profileState.collectAsStateWithLifecycle()
    val statusBanner by studyViewModel.statusBanner.collectAsStateWithLifecycle()

    val performSignOut: (String?) -> Unit = { bounceMsg ->
        signOutUser(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { onSignedOut(bounceMsg) }
        )
    }

    when (val gate = profileState) {
        is ProfileGateState.Loading -> {
            BrandedSplashLoadingScreen("Verifying secure session...")
        }
        is ProfileGateState.AdminAccessDenied -> {
            LaunchedEffect(gate.message) {
                performSignOut(gate.message)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricCyan, strokeWidth = 3.dp)
            }
        }
        is ProfileGateState.Error -> {
            AuthSessionErrorScreen(
                message = gate.message,
                primaryActionLabel = "Retry",
                onPrimaryAction = { studyViewModel.initializeSession() },
                secondaryActionLabel = stringResource(R.string.sign_out),
                onSecondaryAction = { performSignOut(null) }
            )
        }
        is ProfileGateState.PendingApproval -> {
            PendingApprovalScreen(
                profile = gate.profile,
                justRegistered = gate.justRegistered,
                duplicateSignupDetected = gate.duplicateSignupDetected,
                bannerMessage = statusBanner,
                onRefreshStatus = { studyViewModel.refreshApprovalStatus() },
                onSignOut = { performSignOut(null) }
            )
        }
        is ProfileGateState.Rejected -> {
            AccountRejectedScreen(
                profile = gate.profile,
                bannerMessage = statusBanner,
                onRefreshStatus = { studyViewModel.refreshApprovalStatus() },
                onSignOut = { performSignOut(null) }
            )
        }
        is ProfileGateState.Suspended -> {
            AccountSuspendedScreen(
                profile = gate.profile,
                bannerMessage = statusBanner,
                onRefreshStatus = { studyViewModel.refreshApprovalStatus() },
                onSignOut = { performSignOut(null) }
            )
        }
        is ProfileGateState.Approved -> {
            ApprovedMainScaffold(
                profile = gate.profile,
                studyViewModel = studyViewModel,
                aiViewModel = aiViewModel,
                statusBanner = statusBanner,
                onSignOut = { performSignOut(null) }
            )
        }
    }
}

@Composable
private fun ApprovedMainScaffold(
    profile: com.example.data.model.UserProfileDto,
    studyViewModel: StudyViewModel,
    aiViewModel: AiViewModel,
    statusBanner: String?,
    onSignOut: () -> Unit
) {
    val isAdminBackendVerified by studyViewModel.isAdminVerified.collectAsStateWithLifecycle()
    val firebaseUser = remember(profile.userId) { Firebase.auth.currentUser }
    val isAdmin = isAdminBackendVerified &&
        AuthValidation.isVerifiedAdminIdentity(
            email = firebaseUser?.email,
            emailVerified = firebaseUser?.isEmailVerified == true,
            adminEmail = StudyRepository.ADMIN_EMAIL
        )

    val navItems = remember(isAdmin) {
        buildList {
            add(NavTabItem(0, R.string.nav_home, Icons.Rounded.Home))
            add(NavTabItem(1, R.string.nav_syllabus, Icons.AutoMirrored.Rounded.MenuBook))
            add(NavTabItem(2, R.string.nav_planner, Icons.Rounded.CalendarMonth))
            add(NavTabItem(3, R.string.nav_tests, Icons.Rounded.Quiz))
            add(NavTabItem(4, R.string.nav_profile, Icons.Rounded.Person))
            if (isAdmin) {
                add(NavTabItem(5, R.string.nav_admin, Icons.Rounded.AdminPanelSettings))
            }
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeSubScreen by remember { mutableStateOf<String?>(null) } // tracking | doubts | notifications | search
    var prefillSubject by remember { mutableStateOf<String?>(null) }
    var prefillQuestion by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner)
            studyViewModel.clearBanner()
        }
    }

    if (activeSubScreen != null) {
        BackHandler {
            activeSubScreen = null
        }
    } else if (selectedTab != 0) {
        BackHandler {
            selectedTab = 0
        }
    }

    val context = LocalContext.current
    val connectivityObserver = remember(context) { ConnectivityObserver(context) }
    DisposableEffect(connectivityObserver) {
        onDispose { connectivityObserver.unregister() }
    }
    val isOnline by connectivityObserver.isOnline.collectAsStateWithLifecycle()

    val metrics by studyViewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val topics by studyViewModel.syllabusTopics.collectAsStateWithLifecycle()
    val syllabusVersion by studyViewModel.syllabusVersion.collectAsStateWithLifecycle()
    val lastSyncMs by studyViewModel.lastSyncMs.collectAsStateWithLifecycle()
    val tasks by studyViewModel.scheduleTasks.collectAsStateWithLifecycle()
    val studyLogs by studyViewModel.studyLogs.collectAsStateWithLifecycle()
    val templates by studyViewModel.templates.collectAsStateWithLifecycle()
    val curatedTests by studyViewModel.curatedTests.collectAsStateWithLifecycle()
    val todayAiUsage by studyViewModel.todayAiUsage.collectAsStateWithLifecycle()
    val timerState by studyViewModel.timerState.collectAsStateWithLifecycle()
    val testAttempts by studyViewModel.testAttempts.collectAsStateWithLifecycle()
    val appConfig by studyViewModel.appConfig.collectAsStateWithLifecycle()
    val pendingSyncCount by studyViewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val usageSnapshot by studyViewModel.usageSnapshot.collectAsStateWithLifecycle()
    val studentNotifications by studyViewModel.studentNotifications.collectAsStateWithLifecycle()
    val notificationsBusy by studyViewModel.notificationsBusy.collectAsStateWithLifecycle()
    val notificationPrefs by studyViewModel.notificationPrefs.collectAsStateWithLifecycle()
    val adminUsers by studyViewModel.adminUsers.collectAsStateWithLifecycle()
    val adminUsersHasMore by studyViewModel.adminUsersHasMore.collectAsStateWithLifecycle()
    val adminNotifications by studyViewModel.adminNotifications.collectAsStateWithLifecycle()
    val studentMonitoring by studyViewModel.studentMonitoring.collectAsStateWithLifecycle()
    val monitoringBusy by studyViewModel.monitoringBusy.collectAsStateWithLifecycle()
    val adminCuratedTests by studyViewModel.adminCuratedTests.collectAsStateWithLifecycle()
    val adminLogs by studyViewModel.adminLogs.collectAsStateWithLifecycle()
    val adminBusy by studyViewModel.adminBusy.collectAsStateWithLifecycle()

    val aiDoubtEnabled = AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED)
    val aiTestEnabled = AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED)

    val doubtHistory by aiViewModel.doubtHistory.collectAsStateWithLifecycle()
    val doubtState by aiViewModel.doubtState.collectAsStateWithLifecycle()
    val testGenState by aiViewModel.testGenState.collectAsStateWithLifecycle()
    val evaluatedResult by aiViewModel.evaluatedResult.collectAsStateWithLifecycle()
    val revisionTipsState by aiViewModel.revisionTipsState.collectAsStateWithLifecycle()
    val questionExplanations by aiViewModel.questionExplanations.collectAsStateWithLifecycle()
    val adminDraftState by aiViewModel.adminDraftState.collectAsStateWithLifecycle()

    val isUpdateRequired = remember(appConfig.minimumSupportedVersion) {
        AppVersionUtils.isUpdateRequired(BuildConfig.VERSION_NAME, appConfig.minimumSupportedVersion)
    }

    if (isUpdateRequired && !isAdmin) {
        ForceUpdateScreen(
            currentVersion = BuildConfig.VERSION_NAME,
            minimumSupportedVersion = appConfig.minimumSupportedVersion,
            onRefresh = { studyViewModel.syncCloudDataManually() },
            onSignOut = onSignOut
        )
        return
    }

    if (appConfig.maintenanceMode && !isAdmin) {
        MaintenanceModeScreen(
            bannerMessage = appConfig.announcementBanner,
            onRefresh = { studyViewModel.syncCloudDataManually() },
            onSignOut = onSignOut
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    GlassSurface(
                        level = GlassLevel.HERO,
                        shape = RoundedCornerShape(18.dp),
                        accentColor = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    GlassBottomNavigationBar(
                        items = navItems,
                        selectedTab = selectedTab,
                        onSelectTab = {
                            activeSubScreen = null
                            selectedTab = it
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    GlassNavigationRail(
                        items = navItems,
                        selectedTab = selectedTab,
                        onSelectTab = {
                            activeSubScreen = null
                            selectedTab = it
                        }
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (!isOnline) {
                        GlassSurface(
                            level = GlassLevel.HIGHLIGHTED,
                            accentColor = AmberGlow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = "Offline mode",
                                    tint = AmberGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Offline Mode • Syllabus, Planner & saved history available locally",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SoftWhite
                                )
                            }
                        }
                    }

                    if (appConfig.announcementBanner.isNotBlank()) {
                        GlassSurface(
                            level = GlassLevel.HIGHLIGHTED,
                            accentColor = ElectricCyan,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = "Announcement",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = appConfig.announcementBanner,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (activeSubScreen) {
                            "tracking" -> StudyTrackingScreen(
                                metrics = metrics,
                                topics = topics,
                                tasks = tasks,
                                studyLogs = studyLogs,
                                dailyGoalMinutes = profile.dailyGoalMinutes,
                                onLogStudySession = studyViewModel::logStudySession,
                                onBack = { activeSubScreen = null }
                            )
                            "doubts" -> DoubtSolverScreen(
                                messages = doubtHistory,
                                doubtState = doubtState,
                                isOnline = isOnline,
                                doubtsUsedToday = todayAiUsage.first,
                                maxDailyAiDoubts = appConfig.maxDailyAiDoubts.toInt().coerceAtLeast(1),
                                maxRequestChars = appConfig.maxAiRequestChars.toInt(),
                                aiEnabled = aiDoubtEnabled && !appConfig.maintenanceMode,
                                prefillSubject = prefillSubject,
                                prefillQuestion = prefillQuestion,
                                onClearPrefill = {
                                    prefillSubject = null
                                    prefillQuestion = null
                                },
                                onAskDoubt = aiViewModel::askDoubt,
                                onRetryLastDoubt = aiViewModel::retryLastDoubt,
                                onNewConversation = aiViewModel::startNewConversation,
                                onClearHistory = aiViewModel::clearDoubtHistory,
                                onBack = { activeSubScreen = null }
                            )
                            "notifications" -> StudentNotificationsScreen(
                                notifications = studentNotifications,
                                isBusy = notificationsBusy,
                                isOnline = isOnline,
                                onRefresh = studyViewModel::loadStudentNotifications,
                                onBack = { activeSubScreen = null }
                            )
                            "search" -> StudentSearchScreen(
                                topics = topics,
                                tasks = tasks,
                                curatedTests = curatedTests,
                                testAttempts = testAttempts,
                                onOpenSyllabus = {
                                    activeSubScreen = null
                                    selectedTab = 1
                                },
                                onOpenPlanner = {
                                    activeSubScreen = null
                                    selectedTab = 2
                                },
                                onStartCuratedTest = { test ->
                                    activeSubScreen = null
                                    selectedTab = 3
                                    aiViewModel.startCuratedTest(test)
                                },
                                onOpenPastAttempt = { attempt ->
                                    activeSubScreen = null
                                    selectedTab = 3
                                    aiViewModel.openPastAttemptReview(attempt)
                                },
                                onBack = { activeSubScreen = null }
                            )
                            else -> when (selectedTab) {
                                0 -> DashboardScreen(
                                    profile = profile,
                                    metrics = metrics,
                                    tasks = tasks,
                                    timerState = timerState,
                                    isOnline = isOnline,
                                    todayAiUsage = todayAiUsage,
                                    syllabusVersion = syllabusVersion,
                                    lastSyncMs = lastSyncMs,
                                    onSelectTimerSubject = studyViewModel::setTimerSubject,
                                    onToggleTimerRun = studyViewModel::toggleTimerRunning,
                                    onSaveTimerSession = { studyViewModel.saveAndResetTimer() },
                                    onResetTimer = studyViewModel::resetTimerOnly,
                                    onLogStudySession = studyViewModel::logStudySession,
                                    onToggleTask = studyViewModel::toggleTask,
                                    onUpdatePreferences = studyViewModel::updatePreferences,
                                    onSyncCloud = studyViewModel::syncCloudDataManually,
                                    onSignOut = onSignOut,
                                    onNavigateToTab = {
                                        activeSubScreen = null
                                        selectedTab = it
                                    },
                                    appConfig = appConfig,
                                    pendingSyncCount = pendingSyncCount,
                                    usageSnapshot = usageSnapshot,
                                    curatedTests = curatedTests,
                                    recentAttempts = testAttempts,
                                    studyLogs = studyLogs,
                                    notificationsCount = studentNotifications.size,
                                    onOpenTracking = { activeSubScreen = "tracking" },
                                    onOpenDoubts = { activeSubScreen = "doubts" },
                                    onOpenNotifications = { activeSubScreen = "notifications" },
                                    onOpenSearch = { activeSubScreen = "search" },
                                    onStartCuratedTest = { test ->
                                        activeSubScreen = null
                                        selectedTab = 3
                                        aiViewModel.startCuratedTest(test)
                                    },
                                    onOpenPastAttempt = { attempt ->
                                        activeSubScreen = null
                                        selectedTab = 3
                                        aiViewModel.openPastAttemptReview(attempt)
                                    }
                                )
                                1 -> SyllabusScreen(
                                    topics = topics,
                                    syllabusVersion = syllabusVersion,
                                    onToggleTopic = studyViewModel::toggleTopic,
                                    onMarkRevised = studyViewModel::markTopicRevised,
                                    onCheckUpdates = studyViewModel::checkForSyllabusUpdate,
                                    onAskDoubtForTopic = { subj, q ->
                                        prefillSubject = subj
                                        prefillQuestion = q
                                        activeSubScreen = "doubts"
                                    }
                                )
                                2 -> PlannerScreen(
                                    tasks = tasks,
                                    templates = templates,
                                    onSaveTask = studyViewModel::saveTask,
                                    onToggleTask = studyViewModel::toggleTask,
                                    onDeleteTask = studyViewModel::deleteTask,
                                    onLoadTemplates = studyViewModel::loadStudyTemplates,
                                    onImportTemplate = studyViewModel::importTemplate
                                )
                                3 -> TestPracticeScreen(
                                    testGenState = testGenState,
                                    evaluatedResult = evaluatedResult,
                                    revisionTipsState = revisionTipsState,
                                    recentAttempts = testAttempts,
                                    curatedTests = curatedTests,
                                    isOnline = isOnline,
                                    testsUsedToday = todayAiUsage.second,
                                    maxDailyAiTests = appConfig.maxDailyAiTests.toInt().coerceAtLeast(1),
                                    aiTestsEnabled = aiTestEnabled && !appConfig.maintenanceMode,
                                    questionExplanations = questionExplanations,
                                    onGenerateTest = aiViewModel::generatePracticeTest,
                                    onStartCuratedTest = aiViewModel::startCuratedTest,
                                    onOpenPastAttempt = aiViewModel::openPastAttemptReview,
                                    onSelectAnswer = aiViewModel::selectAnswer,
                                    onToggleMarkForReview = aiViewModel::toggleMarkForReview,
                                    onSubmitTest = aiViewModel::submitActiveTest,
                                    onRequestRevisionTips = aiViewModel::requestWeakTopicTips,
                                    onRequestQuestionExplanation = aiViewModel::requestQuestionExplanation,
                                    onResetTest = aiViewModel::resetTestScreen
                                )
                                4 -> StudentProfileScreen(
                                    profile = profile,
                                    metrics = metrics,
                                    isOnline = isOnline,
                                    todayAiUsage = todayAiUsage,
                                    syllabusVersion = syllabusVersion,
                                    lastSyncMs = lastSyncMs,
                                    appConfig = appConfig,
                                    pendingSyncCount = pendingSyncCount,
                                    usageSnapshot = usageSnapshot,
                                    notifPrefs = notificationPrefs,
                                    onSavePreferences = studyViewModel::updatePreferences,
                                    onUpdateNotifPrefs = studyViewModel::updateNotificationPrefs,
                                    onSyncCloud = studyViewModel::syncCloudDataManually,
                                    onOpenNotifications = { activeSubScreen = "notifications" },
                                    onExportData = {
                                        val exportedIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
                                        val json = StudentDataExporter.buildJsonBackup(
                                            displayName = profile.displayName,
                                            targetYear = profile.targetYear,
                                            dailyGoalMinutes = profile.dailyGoalMinutes,
                                            appVersion = BuildConfig.VERSION_NAME,
                                            exportedAtIso = exportedIso,
                                            completedTopics = topics.filter { it.completed && it.isActive }.map {
                                                StudentBackupTopic(
                                                    topicId = it.topicId,
                                                    subject = it.subjectName,
                                                    chapter = it.chapterName,
                                                    title = it.title,
                                                    revisionCount = it.revisionCount
                                                )
                                            },
                                            scheduleTasks = tasks.map {
                                                StudentBackupTask(
                                                    title = it.title,
                                                    subject = it.subject,
                                                    dateKey = it.dateKey,
                                                    timeSlot = it.timeSlot,
                                                    durationMinutes = it.durationMinutes,
                                                    completed = it.completed
                                                )
                                            },
                                            studyLogs = studyLogs.map {
                                                StudentBackupLog(
                                                    dateKey = it.dateKey,
                                                    minutesStudied = it.minutesStudied,
                                                    questionsSolved = it.questionsSolvedCount,
                                                    topicsCompleted = it.topicsCompletedCount
                                                )
                                            },
                                            testAttempts = testAttempts.map {
                                                StudentBackupAttempt(
                                                    subject = it.subject,
                                                    topicFocus = it.topicFocus,
                                                    score = it.score,
                                                    maxScore = it.maxScore,
                                                    percentage = if (it.maxScore > 0) ((it.score * 100) / it.maxScore).coerceIn(0, 100) else 0,
                                                    source = it.source
                                                )
                                            }
                                        )
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "NeetPulse Study Backup")
                                            putExtra(Intent.EXTRA_TEXT, json)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Export Study Backup (JSON)"))
                                    },
                                    onSignOut = onSignOut
                                )
                                5 -> if (isAdmin) {
                                    AdminScreen(
                                        users = adminUsers,
                                        curatedTests = adminCuratedTests,
                                        adminDraftState = adminDraftState,
                                        isBusy = adminBusy,
                                        isOnline = isOnline,
                                        syllabusVersion = syllabusVersion,
                                        onLoadUsers = { studyViewModel.loadAdminUsers(reset = true) },
                                        onLoadCuratedTests = studyViewModel::loadAdminCuratedTests,
                                        onUpdateApproval = studyViewModel::setUserApproval,
                                        onAssignTaskToStudent = studyViewModel::assignTaskToStudent,
                                        onPublishSyllabus = studyViewModel::publishSyllabusToCloud,
                                        onAddTopicAndPublish = studyViewModel::addTopicAndPublish,
                                        onPublishTemplates = studyViewModel::publishTemplatesToCloud,
                                        onSaveCustomTemplate = studyViewModel::saveCustomTemplate,
                                        onGenerateAiDraft = aiViewModel::generateAdminDraftQuestions,
                                        onClearAiDraft = aiViewModel::clearAdminDraft,
                                        onSaveCuratedTest = { id, t, s, focus, diff, pub, qs, dur, neg ->
                                            studyViewModel.saveCuratedTest(id, t, s, focus, diff, pub, qs, dur, neg)
                                        },
                                        onToggleCuratedTestPublished = studyViewModel::toggleCuratedTestPublished,
                                        onDeleteCuratedTest = studyViewModel::deleteCuratedTest,
                                        appConfig = appConfig,
                                        adminLogs = adminLogs,
                                        syllabusTopics = topics,
                                        onLoadAdminLogs = studyViewModel::loadAdminAuditLogs,
                                        onSaveAppConfig = studyViewModel::updateAppConfig,
                                        onUpdateOrArchiveTopic = studyViewModel::updateOrArchiveTopic,
                                        onReorderTopic = studyViewModel::reorderTopic,
                                        usersHasMore = adminUsersHasMore,
                                        onLoadMoreUsers = { studyViewModel.loadAdminUsers(reset = false) },
                                        onAssignTaskToMultipleStudents = studyViewModel::assignTaskToMultipleStudents,
                                        studentMonitoring = studentMonitoring,
                                        monitoringBusy = monitoringBusy,
                                        onLoadStudentMonitoring = studyViewModel::loadStudentMonitoring,
                                        onClearStudentMonitoring = studyViewModel::clearStudentMonitoring,
                                        notifications = adminNotifications,
                                        onLoadNotifications = studyViewModel::loadAdminNotifications,
                                        onSendNotification = studyViewModel::sendAdminNotification,
                                        usageSnapshot = usageSnapshot
                                    )
                                } else {
                                    LaunchedEffect(Unit) {
                                        selectedTab = 0
                                    }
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
private fun GlassBottomNavigationBar(
    items: List<NavTabItem>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        GlassSurface(
            level = GlassLevel.HERO,
            shape = RoundedCornerShape(26.dp),
            accentColor = ElectricCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = selectedTab == item.index
                    val label = stringResource(item.labelRes)
                    val itemShape = RoundedCornerShape(20.dp)
                    val bgModifier = if (selected) {
                        Modifier
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        ElectricCyan.copy(alpha = 0.28f),
                                        AquaGlow.copy(alpha = 0.18f)
                                    )
                                ),
                                shape = itemShape
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        PureWhite.copy(alpha = 0.45f),
                                        ElectricCyan.copy(alpha = 0.65f)
                                    )
                                ),
                                shape = itemShape
                            )
                    } else {
                        Modifier
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(itemShape)
                            .then(bgModifier)
                            .clickable { onSelectTab(item.index) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("nav_tab_${item.index}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = label,
                            tint = if (selected) ElectricCyan else CoolGrey,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) PureWhite else CoolGrey,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassNavigationRail(
    items: List<NavTabItem>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    GlassSurface(
        level = GlassLevel.HERO,
        shape = RoundedCornerShape(24.dp),
        accentColor = ElectricCyan,
        modifier = Modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(88.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                val selected = selectedTab == item.index
                val label = stringResource(item.labelRes)
                val itemShape = RoundedCornerShape(18.dp)
                val bgModifier = if (selected) {
                    Modifier
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    ElectricCyan.copy(alpha = 0.30f),
                                    AquaGlow.copy(alpha = 0.18f)
                                )
                            ),
                            shape = itemShape
                        )
                        .border(
                            width = 1.dp,
                            color = ElectricCyan.copy(alpha = 0.6f),
                            shape = itemShape
                        )
                } else {
                    Modifier
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(itemShape)
                        .then(bgModifier)
                        .clickable { onSelectTab(item.index) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("nav_rail_${item.index}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = label,
                        tint = if (selected) ElectricCyan else CoolGrey,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) PureWhite else CoolGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
