package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.ScheduleTaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TestAttemptEntity
import com.example.data.model.AdminAuditLogDto
import com.example.data.model.AdminNotificationDto
import com.example.data.model.AppConfigDto
import com.example.data.model.ApprovalStatus
import com.example.data.model.AuthIntent
import com.example.data.model.CuratedTestItem
import com.example.data.model.DefaultNeetSyllabus
import com.example.data.model.GeneratedMcq
import com.example.data.model.StudentMonitoringSnapshot
import com.example.data.model.StudentNotificationPrefs
import com.example.data.model.StudentRegistrationDraft
import com.example.data.model.StudyTemplateItem
import com.example.data.model.SubjectProgressSummary
import com.example.data.model.SubjectType
import com.example.data.model.TemplateTaskItem
import com.example.data.model.TestDifficulty
import com.example.data.model.UserProfileDto
import com.example.data.repository.AdminRepository
import com.example.data.repository.StudyRepository
import com.example.firebase.UsageMonitor
import com.example.firebase.UsageSnapshot
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface ProfileGateState {
    data object Loading : ProfileGateState
    data class Approved(val profile: UserProfileDto) : ProfileGateState
    data class PendingApproval(
        val profile: UserProfileDto,
        val justRegistered: Boolean = false,
        val duplicateSignupDetected: Boolean = false
    ) : ProfileGateState
    data class Rejected(val profile: UserProfileDto) : ProfileGateState
    data class Suspended(val profile: UserProfileDto) : ProfileGateState
    data class AdminAccessDenied(val message: String) : ProfileGateState
    data class Error(val message: String) : ProfileGateState
}

data class StudyDashboardMetrics(
    val overallProgressPercent: Int = 0,
    val completedTopicsCount: Int = 0,
    val totalTopicsCount: Int = 0,
    val subjectSummaries: List<SubjectProgressSummary> = emptyList(),
    val todayMinutes: Int = 0,
    val todayQuestionsSolved: Int = 0,
    val currentStreakDays: Int = 0,
    val recent7DaysLogs: List<Pair<String, Int>> = emptyList(),
    val todayTasksTotal: Int = 0,
    val todayTasksCompleted: Int = 0
)

data class FocusTimerState(
    val isRunning: Boolean = false,
    val subject: SubjectType = SubjectType.BIOLOGY,
    val elapsedSeconds: Int = 0
)

class StudyViewModel(
    private val studyRepo: StudyRepository,
    private val adminRepo: AdminRepository,
    val currentUserId: String,
    private val authIntent: AuthIntent = AuthIntent.STUDENT_LOGIN,
    private val registrationDraft: StudentRegistrationDraft? = null
) : ViewModel() {

    private var lastStatusCheckMs: Long = 0L
    private var lastPermissionReverifyMs: Long = 0L
    private var statusRefreshJob: Job? = null

    private val _profileState = MutableStateFlow<ProfileGateState>(ProfileGateState.Loading)
    val profileState: StateFlow<ProfileGateState> = _profileState.asStateFlow()

    private val _isAdminVerified = MutableStateFlow(false)
    val isAdminVerified: StateFlow<Boolean> = _isAdminVerified.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _syllabusVersion = MutableStateFlow(DefaultNeetSyllabus.BUNDLED_SYLLABUS_VERSION)
    val syllabusVersion: StateFlow<Long> = _syllabusVersion.asStateFlow()

    private val _templates = MutableStateFlow(DefaultNeetSyllabus.defaultStudyTemplates())
    val templates: StateFlow<List<StudyTemplateItem>> = _templates.asStateFlow()

    private val _curatedTests = MutableStateFlow<List<CuratedTestItem>>(emptyList())
    val curatedTests: StateFlow<List<CuratedTestItem>> = _curatedTests.asStateFlow()

    private val _appConfig = MutableStateFlow(AppConfigDto())
    val appConfig: StateFlow<AppConfigDto> = _appConfig.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfileDto>>(emptyList())
    val adminUsers: StateFlow<List<UserProfileDto>> = _adminUsers.asStateFlow()

    private var lastAdminUserDoc: DocumentSnapshot? = null
    private val _adminUsersHasMore = MutableStateFlow(false)
    val adminUsersHasMore: StateFlow<Boolean> = _adminUsersHasMore.asStateFlow()

    private val _adminNotifications = MutableStateFlow<List<AdminNotificationDto>>(emptyList())
    val adminNotifications: StateFlow<List<AdminNotificationDto>> = _adminNotifications.asStateFlow()

    private val _studentNotifications = MutableStateFlow<List<AdminNotificationDto>>(emptyList())
    val studentNotifications: StateFlow<List<AdminNotificationDto>> = _studentNotifications.asStateFlow()

    private val _notificationsBusy = MutableStateFlow(false)
    val notificationsBusy: StateFlow<Boolean> = _notificationsBusy.asStateFlow()

    private val _notificationPrefs = MutableStateFlow(StudentNotificationPrefs())
    val notificationPrefs: StateFlow<StudentNotificationPrefs> = _notificationPrefs.asStateFlow()

    private val _studentMonitoring = MutableStateFlow<StudentMonitoringSnapshot?>(null)
    val studentMonitoring: StateFlow<StudentMonitoringSnapshot?> = _studentMonitoring.asStateFlow()

    private val _monitoringBusy = MutableStateFlow(false)
    val monitoringBusy: StateFlow<Boolean> = _monitoringBusy.asStateFlow()

    private val _adminCuratedTests = MutableStateFlow<List<CuratedTestItem>>(emptyList())
    val adminCuratedTests: StateFlow<List<CuratedTestItem>> = _adminCuratedTests.asStateFlow()

    private val _adminLogs = MutableStateFlow<List<AdminAuditLogDto>>(emptyList())
    val adminLogs: StateFlow<List<AdminAuditLogDto>> = _adminLogs.asStateFlow()

    private val _adminBusy = MutableStateFlow(false)
    val adminBusy: StateFlow<Boolean> = _adminBusy.asStateFlow()

    private val _lastSyncMs = MutableStateFlow(0L)
    val lastSyncMs: StateFlow<Long> = _lastSyncMs.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    val usageSnapshot: StateFlow<UsageSnapshot> = UsageMonitor.snapshot

    private val _timerState = MutableStateFlow(FocusTimerState())
    val timerState: StateFlow<FocusTimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    val syllabusTopics: StateFlow<List<SyllabusTopicEntity>> = studyRepo.observeSyllabusTopics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val scheduleTasks: StateFlow<List<ScheduleTaskEntity>> = studyRepo.observeScheduleTasks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val studyLogs: StateFlow<List<DailyStudyLogEntity>> = studyRepo.observeStudyLogs(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val todayAiUsage: StateFlow<Pair<Int, Int>> = studyLogs
        .map { logs ->
            val today = StudyRepository.todayDateKey()
            val todayLog = logs.firstOrNull { it.dateKey == today }
            (todayLog?.aiDoubtCount ?: 0) to (todayLog?.aiTestCount ?: 0)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0 to 0)

    val testAttempts: StateFlow<List<TestAttemptEntity>> = studyRepo.observeTestAttempts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dashboardMetrics: StateFlow<StudyDashboardMetrics> = combine(
        syllabusTopics,
        scheduleTasks,
        studyLogs
    ) { topics, tasks, logs ->
        computeMetrics(topics, tasks, logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StudyDashboardMetrics())

    init {
        initializeSession()
    }

    private suspend fun refreshPendingSyncCount() {
        _pendingSyncCount.value = studyRepo.getPendingSyncCount()
    }

    private fun isBootstrappedAdminProfile(profile: UserProfileDto): Boolean =
        studyRepo.isCurrentUserVerifiedAdmin() &&
            profile.role.equals("admin", ignoreCase = true)

    private fun clearSensitiveInMemoryState() {
        timerJob?.cancel()
        timerJob = null
        lastAdminUserDoc = null
        _isAdminVerified.value = false
        _adminUsersHasMore.value = false
        _timerState.value = FocusTimerState()
        _adminUsers.value = emptyList()
        _adminNotifications.value = emptyList()
        _studentNotifications.value = emptyList()
        _studentMonitoring.value = null
        _adminCuratedTests.value = emptyList()
        _adminLogs.value = emptyList()
        _curatedTests.value = emptyList()
    }

    private fun handlePotentialRevocation(err: Throwable?) {
        if (err !is FirebaseFirestoreException || err.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) return
        val now = System.currentTimeMillis()
        if (now - lastPermissionReverifyMs < 10_000L) return
        lastPermissionReverifyMs = now
        refreshApprovalStatus(forceBypassCooldown = true, silentIfApproved = true)
    }

    fun initializeSession() {
        viewModelScope.launch {
            _profileState.value = ProfileGateState.Loading
            try {
                // Local-only seed first (0 Firestore reads, works regardless of approval gate)
                _syllabusVersion.value = studyRepo.ensureLocalSeedOnly()
                _appConfig.value = studyRepo.getCachedAppConfig()
                refreshPendingSyncCount()

                val profileRes = studyRepo.fetchOrRegisterProfile(registrationDraft)
                val loadResult = profileRes.getOrElse { err ->
                    _profileState.value = ProfileGateState.Error(
                        err.localizedMessage ?: "Failed to load profile."
                    )
                    return@launch
                }
                val profile = loadResult.profile
                // Backend-authoritative check: read /admins/{uid} from Source.SERVER + verified email identity.
                val backendAdminOk = studyRepo.isCurrentUserVerifiedAdmin() &&
                    studyRepo.verifyAdminOnBackend(currentUserId)
                _isAdminVerified.value = backendAdminOk
                val isAdmin = backendAdminOk
                val status = ApprovalStatus.fromRaw(profile.approvalStatus)

                // Dedicated Administrator Login guard: reject non-admin accounts immediately
                if (authIntent == AuthIntent.ADMIN_LOGIN && !isAdmin) {
                    clearSensitiveInMemoryState()
                    _profileState.value = ProfileGateState.AdminAccessDenied(
                        "This account is not authorized as the administrator. Please use the Student Sign-In screen."
                    )
                    return@launch
                }

                lastStatusCheckMs = System.currentTimeMillis()

                when {
                    isAdmin || status == ApprovalStatus.APPROVED -> {
                        _profileState.value = ProfileGateState.Approved(profile)
                        if (authIntent == AuthIntent.STUDENT_SIGNUP && !loadResult.isNewlyRegistered) {
                            _statusBanner.value = "Account already registered and approved."
                        }
                        studyRepo.ensureLocalSyllabusAndCheckUpdates(forceRefresh = false)
                            .onSuccess { ver -> _syllabusVersion.value = ver }
                            .onFailure { handlePotentialRevocation(it) }
                        studyRepo.fetchAppConfig()
                            .onSuccess { cfg -> _appConfig.value = cfg }
                        studyRepo.hydrateUserStudyDataOnce(currentUserId, force = false)
                        _notificationPrefs.value = studyRepo.getNotificationPrefs()
                        _lastSyncMs.value = studyRepo.getLastSyncTimestampMs()
                        refreshPendingSyncCount()
                        loadPublishedCuratedTests()
                        loadStudentNotifications()
                    }
                    status == ApprovalStatus.SUSPENDED -> {
                        clearSensitiveInMemoryState()
                        _profileState.value = ProfileGateState.Suspended(profile)
                    }
                    status == ApprovalStatus.REJECTED -> {
                        clearSensitiveInMemoryState()
                        _profileState.value = ProfileGateState.Rejected(profile)
                    }
                    else -> {
                        clearSensitiveInMemoryState()
                        _profileState.value = ProfileGateState.PendingApproval(
                            profile = profile,
                            justRegistered = loadResult.isNewlyRegistered,
                            duplicateSignupDetected = (authIntent == AuthIntent.STUDENT_SIGNUP && !loadResult.isNewlyRegistered)
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _profileState.value = ProfileGateState.Error(e.localizedMessage ?: "Unexpected error")
            }
        }
    }

    fun refreshApprovalStatus(
        forceBypassCooldown: Boolean = false,
        silentIfApproved: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val elapsed = now - lastStatusCheckMs
        if (!forceBypassCooldown && elapsed < 15_000L && lastStatusCheckMs > 0L) {
            val waitSec = ((15_000L - elapsed) / 1000L).coerceAtLeast(1L)
            _statusBanner.value = "Status checked recently. Please wait ${waitSec}s before checking again."
            return
        }
        statusRefreshJob?.cancel()
        statusRefreshJob = viewModelScope.launch {
            if (!silentIfApproved) {
                _profileState.value = ProfileGateState.Loading
            }
            lastStatusCheckMs = System.currentTimeMillis()
            studyRepo.refreshProfile(currentUserId)
                .onSuccess { profile ->
                    val isAdmin = studyRepo.isCurrentUserVerifiedAdmin() &&
                        studyRepo.verifyAdminOnBackend(currentUserId)
                    _isAdminVerified.value = isAdmin
                    val status = ApprovalStatus.fromRaw(profile.approvalStatus)
                    when {
                        isAdmin || status == ApprovalStatus.APPROVED -> {
                            _profileState.value = ProfileGateState.Approved(profile)
                            if (!silentIfApproved) {
                                studyRepo.ensureLocalSyllabusAndCheckUpdates(forceRefresh = false)
                                    .onSuccess { ver -> _syllabusVersion.value = ver }
                                studyRepo.fetchAppConfig()
                                    .onSuccess { cfg -> _appConfig.value = cfg }
                                studyRepo.hydrateUserStudyDataOnce(currentUserId, force = false)
                                refreshPendingSyncCount()
                                loadPublishedCuratedTests()
                            }
                        }
                        status == ApprovalStatus.SUSPENDED -> {
                            clearSensitiveInMemoryState()
                            _profileState.value = ProfileGateState.Suspended(profile)
                        }
                        status == ApprovalStatus.REJECTED -> {
                            clearSensitiveInMemoryState()
                            _profileState.value = ProfileGateState.Rejected(profile)
                        }
                        else -> {
                            clearSensitiveInMemoryState()
                            _profileState.value = ProfileGateState.PendingApproval(profile)
                            if (!silentIfApproved) {
                                _statusBanner.value = "Registration is still awaiting admin approval."
                            }
                        }
                    }
                }
                .onFailure { err ->
                    if (!silentIfApproved) {
                        _profileState.value = ProfileGateState.Error(
                            err.localizedMessage ?: "Could not check approval status."
                        )
                    }
                }
        }
    }

    fun checkForSyllabusUpdate() {
        viewModelScope.launch {
            studyRepo.ensureLocalSyllabusAndCheckUpdates(forceRefresh = true)
                .onSuccess { ver ->
                    _syllabusVersion.value = ver
                    _statusBanner.value = "Syllabus synced (v$ver)"
                }
                .onFailure { err ->
                    handlePotentialRevocation(err)
                    _statusBanner.value = err.localizedMessage ?: "Syllabus check failed"
                }
        }
    }

    fun syncCloudDataManually() {
        viewModelScope.launch {
            val pushed = studyRepo.syncPendingChangesToCloud(currentUserId).getOrDefault(0)
            studyRepo.fetchAppConfig().onSuccess { _appConfig.value = it }
            studyRepo.hydrateUserStudyDataOnce(currentUserId, force = true)
                .onSuccess {
                    _lastSyncMs.value = System.currentTimeMillis()
                    refreshPendingSyncCount()
                    loadPublishedCuratedTests()
                    _statusBanner.value = if (pushed > 0) {
                        "Uploaded $pushed offline changes & synced with cloud"
                    } else {
                        "Study data synced with cloud"
                    }
                }
                .onFailure { err ->
                    refreshPendingSyncCount()
                    handlePotentialRevocation(err)
                    _statusBanner.value = err.localizedMessage ?: "Sync failed"
                }
        }
    }

    fun loadPublishedCuratedTests() {
        viewModelScope.launch {
            studyRepo.fetchPublishedCuratedTests()
                .onSuccess { _curatedTests.value = it }
                .onFailure { handlePotentialRevocation(it) }
        }
    }

    fun loadStudentNotifications() {
        viewModelScope.launch {
            _notificationsBusy.value = true
            studyRepo.fetchStudentNotifications(currentUserId)
                .onSuccess { _studentNotifications.value = it }
                .onFailure { err ->
                    handlePotentialRevocation(err)
                }
            _notificationsBusy.value = false
        }
    }

    fun updateNotificationPrefs(prefs: StudentNotificationPrefs) {
        viewModelScope.launch {
            studyRepo.updateNotificationPrefs(prefs)
            _notificationPrefs.value = prefs
            loadStudentNotifications()
            _statusBanner.value = "Notification preferences saved"
        }
    }

    fun toggleTopic(topic: SyllabusTopicEntity) {
        viewModelScope.launch {
            studyRepo.toggleTopicCompleted(currentUserId, topic)
                .onFailure { err ->
                    handlePotentialRevocation(err)
                    _statusBanner.value = "Saved locally; will sync when online (${err.localizedMessage})"
                }
            refreshPendingSyncCount()
        }
    }

    fun markTopicRevised(topicId: String) {
        viewModelScope.launch {
            studyRepo.recordTopicRevision(topicId)
            _statusBanner.value = "Revision recorded"
        }
    }

    fun saveTask(
        existingTaskId: String?,
        title: String,
        subject: String,
        chapterName: String,
        dateKey: String,
        timeSlot: String,
        durationMinutes: Int,
        priority: String
    ) {
        viewModelScope.launch {
            studyRepo.upsertScheduleTask(
                userId = currentUserId,
                existingTaskId = existingTaskId,
                title = title,
                subject = subject,
                chapterName = chapterName,
                dateKey = dateKey,
                timeSlot = timeSlot,
                durationMinutes = durationMinutes,
                priority = priority
            ).onSuccess {
                _statusBanner.value = if (existingTaskId == null) "Study task added" else "Study task updated"
            }.onFailure { err ->
                _statusBanner.value = "Saved locally; pending cloud sync (${err.localizedMessage})"
            }
            refreshPendingSyncCount()
        }
    }

    fun toggleTask(task: ScheduleTaskEntity) {
        viewModelScope.launch {
            studyRepo.toggleScheduleTask(currentUserId, task)
            refreshPendingSyncCount()
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            studyRepo.deleteScheduleTask(currentUserId, taskId)
            refreshPendingSyncCount()
        }
    }

    fun loadStudyTemplates() {
        viewModelScope.launch {
            studyRepo.fetchStudyTemplates()
                .onSuccess { _templates.value = it }
        }
    }

    fun importTemplate(template: StudyTemplateItem, dateKey: String) {
        viewModelScope.launch {
            studyRepo.importStudyTemplate(currentUserId, template, dateKey)
                .onSuccess { count ->
                    _statusBanner.value = "Imported $count tasks to $dateKey"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to import template"
                }
        }
    }

    fun logStudySession(subject: SubjectType, minutes: Int, questionsSolved: Int, notes: String) {
        viewModelScope.launch {
            studyRepo.logStudySession(currentUserId, subject, minutes, questionsSolved, notes)
                .onSuccess {
                    _statusBanner.value = "Logged ${minutes}m of ${subject.label}"
                }
                .onFailure {
                    _statusBanner.value = "Logged ${minutes}m locally (pending sync)"
                }
            refreshPendingSyncCount()
        }
    }

    fun updatePreferences(displayName: String, targetYear: Long, dailyGoalMinutes: Long) {
        viewModelScope.launch {
            studyRepo.updateStudentPreferences(currentUserId, displayName, targetYear, dailyGoalMinutes)
                .onSuccess {
                    val current = (_profileState.value as? ProfileGateState.Approved)?.profile
                    if (current != null) {
                        _profileState.value = ProfileGateState.Approved(
                            current.copy(
                                displayName = displayName.trim().take(80),
                                targetYear = targetYear,
                                dailyGoalMinutes = dailyGoalMinutes
                            )
                        )
                    }
                    _statusBanner.value = "Study goals updated"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not update preferences"
                }
        }
    }

    // Focus Timer (100% local, zero backend calls until user saves)
    fun setTimerSubject(subject: SubjectType) {
        _timerState.value = _timerState.value.copy(subject = subject)
    }

    fun toggleTimerRunning() {
        val currentlyRunning = _timerState.value.isRunning
        if (currentlyRunning) {
            timerJob?.cancel()
            timerJob = null
            _timerState.value = _timerState.value.copy(isRunning = false)
        } else {
            _timerState.value = _timerState.value.copy(isRunning = true)
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    _timerState.value = _timerState.value.copy(
                        elapsedSeconds = _timerState.value.elapsedSeconds + 1
                    )
                }
            }
        }
    }

    fun saveAndResetTimer(questionsSolved: Int = 0, notes: String = "") {
        timerJob?.cancel()
        timerJob = null
        val elapsedMins = (_timerState.value.elapsedSeconds / 60).coerceAtLeast(1)
        val subj = _timerState.value.subject
        _timerState.value = FocusTimerState(subject = subj)
        logStudySession(subj, elapsedMins, questionsSolved, notes.ifBlank { "Focus timer session" })
    }

    fun resetTimerOnly() {
        timerJob?.cancel()
        timerJob = null
        _timerState.value = FocusTimerState(subject = _timerState.value.subject)
    }

    // Admin actions
    fun loadAdminUsers(reset: Boolean = true) {
        viewModelScope.launch {
            _adminBusy.value = true
            val cursor = if (reset) null else lastAdminUserDoc
            adminRepo.fetchRegisteredUsersPaged(pageSize = 30L, afterDocument = cursor)
                .onSuccess { page ->
                    lastAdminUserDoc = page.lastDocument
                    _adminUsersHasMore.value = page.hasMore
                    _adminUsers.value = if (reset) {
                        page.users
                    } else {
                        (_adminUsers.value + page.users).distinctBy { it.userId }
                    }
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to load users" }
            _adminBusy.value = false
        }
    }

    fun loadStudentMonitoring(studentUid: String) {
        viewModelScope.launch {
            _monitoringBusy.value = true
            _studentMonitoring.value = null
            adminRepo.fetchStudentMonitoringSnapshot(studentUid)
                .onSuccess { _studentMonitoring.value = it }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to load student progress" }
            _monitoringBusy.value = false
        }
    }

    fun clearStudentMonitoring() {
        _studentMonitoring.value = null
    }

    fun loadAdminNotifications() {
        viewModelScope.launch {
            adminRepo.fetchNotificationsAdmin()
                .onSuccess { _adminNotifications.value = it }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to load notifications" }
        }
    }

    fun sendAdminNotification(
        title: String,
        message: String,
        category: String,
        targetScope: String,
        targetUids: List<String>
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.sendNotification(
                title = title,
                message = message,
                category = category,
                targetScope = targetScope,
                targetUids = targetUids
            ).onSuccess {
                loadAdminNotifications()
                loadAdminAuditLogs()
                _statusBanner.value = "Notification sent ($targetScope)"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to send notification"
            }
            _adminBusy.value = false
        }
    }

    fun loadAdminAuditLogs() {
        viewModelScope.launch {
            adminRepo.fetchAdminAuditLogs()
                .onSuccess { _adminLogs.value = it }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to load audit logs" }
        }
    }

    fun updateAppConfig(
        maxDailyAiDoubts: Int,
        maxDailyAiTests: Int,
        announcementBanner: String,
        maintenanceMode: Boolean,
        featureFlags: Map<String, Boolean> = _appConfig.value.featureFlags,
        maxAiRequestChars: Int = _appConfig.value.maxAiRequestChars.toInt(),
        maxAiResponseTokens: Int = _appConfig.value.maxAiResponseTokens.toInt(),
        minimumSupportedVersion: String = _appConfig.value.minimumSupportedVersion
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.updateAppConfig(
                maxDailyAiDoubts = maxDailyAiDoubts,
                maxDailyAiTests = maxDailyAiTests,
                announcementBanner = announcementBanner,
                maintenanceMode = maintenanceMode,
                featureFlags = featureFlags,
                maxAiRequestChars = maxAiRequestChars,
                maxAiResponseTokens = maxAiResponseTokens,
                minimumSupportedVersion = minimumSupportedVersion
            ).onSuccess { updated ->
                _appConfig.value = updated
                loadAdminAuditLogs()
                _statusBanner.value = "System configuration updated"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update configuration"
            }
            _adminBusy.value = false
        }
    }

    fun setUserApproval(targetUid: String, status: ApprovalStatus) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.updateUserApproval(targetUid, status)
                .onSuccess {
                    _adminUsers.value = _adminUsers.value.map {
                        if (it.userId == targetUid) it.copy(approvalStatus = status.raw) else it
                    }
                    loadAdminAuditLogs()
                    _statusBanner.value = "User updated to ${status.raw}"
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Approval update failed" }
            _adminBusy.value = false
        }
    }

    fun publishSyllabusToCloud(notes: String) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.publishSyllabusCatalogToCloud(notes)
                .onSuccess { ver ->
                    _syllabusVersion.value = ver
                    loadAdminAuditLogs()
                    _statusBanner.value = "Published NEET syllabus v$ver to cloud"
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Publish failed" }
            _adminBusy.value = false
        }
    }

    fun addTopicAndPublish(
        subject: SubjectType,
        chapterName: String,
        topicTitle: String,
        weightage: String
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.addTopicAndPublish(subject, chapterName, topicTitle, weightage)
                .onSuccess { ver ->
                    _syllabusVersion.value = ver
                    loadAdminAuditLogs()
                    _statusBanner.value = "Added topic & published v$ver"
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to add topic" }
            _adminBusy.value = false
        }
    }

    fun updateOrArchiveTopic(
        topicId: String,
        newTitle: String?,
        newWeightage: String?,
        archive: Boolean
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.updateOrArchiveTopicAndPublish(topicId, newTitle, newWeightage, archive)
                .onSuccess { ver ->
                    _syllabusVersion.value = ver
                    loadAdminAuditLogs()
                    _statusBanner.value = if (archive) "Archived topic (v$ver)" else "Updated topic (v$ver)"
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Topic update failed" }
            _adminBusy.value = false
        }
    }

    fun reorderTopic(topicId: String, moveUp: Boolean) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.reorderTopicAndPublish(topicId, moveUp)
                .onSuccess { ver ->
                    _syllabusVersion.value = ver
                    loadAdminAuditLogs()
                    _statusBanner.value = "Reordered topic & published v$ver"
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Reorder failed" }
            _adminBusy.value = false
        }
    }

    fun assignTaskToMultipleStudents(
        studentUids: List<String>,
        title: String,
        subject: String,
        chapterName: String,
        dateKey: String,
        timeSlot: String,
        durationMinutes: Int,
        priority: String
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.assignScheduleTaskToStudents(
                studentUids = studentUids,
                title = title,
                subject = subject,
                chapterName = chapterName,
                dateKey = dateKey,
                timeSlot = timeSlot,
                durationMinutes = durationMinutes,
                priority = priority
            ).onSuccess { count ->
                loadAdminAuditLogs()
                _statusBanner.value = "Assigned task to $count student(s)"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Bulk assign failed"
            }
            _adminBusy.value = false
        }
    }

    fun publishTemplatesToCloud() {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.publishDefaultTemplatesToCloud()
                .onSuccess { count ->
                    loadAdminAuditLogs()
                    _statusBanner.value = "Published $count study templates"
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to publish templates" }
            _adminBusy.value = false
        }
    }

    fun assignTaskToStudent(
        studentUid: String,
        title: String,
        subject: String,
        chapterName: String,
        dateKey: String,
        timeSlot: String,
        durationMinutes: Int,
        priority: String
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.assignScheduleTaskToStudent(
                studentUid = studentUid,
                title = title,
                subject = subject,
                chapterName = chapterName,
                dateKey = dateKey,
                timeSlot = timeSlot,
                durationMinutes = durationMinutes,
                priority = priority
            ).onSuccess {
                loadAdminAuditLogs()
                _statusBanner.value = "Study task assigned to student"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to assign task"
            }
            _adminBusy.value = false
        }
    }

    fun saveCustomTemplate(
        title: String,
        description: String,
        subject: String,
        tasks: List<TemplateTaskItem>
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.saveCustomStudyTemplate(title, description, subject, tasks)
                .onSuccess {
                    loadStudyTemplates()
                    loadAdminAuditLogs()
                    _statusBanner.value = "Custom study template published"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save template"
                }
            _adminBusy.value = false
        }
    }

    fun loadAdminCuratedTests() {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.fetchAllCuratedTestsAdmin()
                .onSuccess { _adminCuratedTests.value = it }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Failed to load curated tests" }
            _adminBusy.value = false
        }
    }

    fun saveCuratedTest(
        existingTestId: String?,
        title: String,
        subject: String,
        topicFocus: String,
        difficulty: TestDifficulty,
        published: Boolean,
        questions: List<GeneratedMcq>,
        durationMinutes: Int = 30,
        negativeMarking: Boolean = true,
        assignedStudentUids: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.saveCuratedTest(
                existingTestId = existingTestId,
                title = title,
                subject = subject,
                topicFocus = topicFocus,
                difficulty = difficulty,
                published = published,
                questions = questions,
                durationMinutes = durationMinutes,
                negativeMarking = negativeMarking,
                assignedStudentUids = assignedStudentUids
            ).onSuccess { saved ->
                loadAdminCuratedTests()
                loadAdminAuditLogs()
                if (saved.published) loadPublishedCuratedTests()
                _statusBanner.value = if (saved.published) "Published curated test: ${saved.title}" else "Saved draft: ${saved.title}"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save curated test"
            }
            _adminBusy.value = false
        }
    }

    fun toggleCuratedTestPublished(testId: String, published: Boolean) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.toggleCuratedTestPublished(testId, published)
                .onSuccess {
                    loadAdminCuratedTests()
                    loadPublishedCuratedTests()
                    loadAdminAuditLogs()
                    _statusBanner.value = if (published) "Test published to students" else "Test moved to draft"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update test status"
                }
            _adminBusy.value = false
        }
    }

    fun deleteCuratedTest(testId: String) {
        viewModelScope.launch {
            _adminBusy.value = true
            adminRepo.deleteCuratedTest(testId)
                .onSuccess {
                    loadAdminCuratedTests()
                    loadPublishedCuratedTests()
                    loadAdminAuditLogs()
                    _statusBanner.value = "Curated test deleted"
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to delete curated test"
                }
            _adminBusy.value = false
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun computeMetrics(
        topics: List<SyllabusTopicEntity>,
        tasks: List<ScheduleTaskEntity>,
        logs: List<DailyStudyLogEntity>
    ): StudyDashboardMetrics {
        val activeTopics = topics.filter { it.isActive }
        val total = activeTopics.size
        val completed = activeTopics.count { it.completed }
        val overallPct = if (total == 0) 0 else ((completed * 100f) / total).toInt()

        val subjects = listOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.BIOLOGY).map { subj ->
            val subTopics = activeTopics.filter { it.subjectId == subj.id }
            SubjectProgressSummary(
                subject = subj,
                totalTopics = subTopics.size,
                completedTopics = subTopics.count { it.completed }
            )
        }

        val todayKey = StudyRepository.todayDateKey()
        val todayTasks = tasks.filter { it.dateKey == todayKey }
        val todayLog = logs.firstOrNull { it.dateKey == todayKey }

        val logsByDate = logs.associateBy { it.dateKey }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortSdf = SimpleDateFormat("EEE", Locale.US)

        val cal = Calendar.getInstance()
        val last7 = mutableListOf<Pair<String, Int>>()
        for (offset in 6 downTo 0) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = sdf.format(c.time)
            val label = shortSdf.format(c.time)
            last7.add(label to (logsByDate[key]?.minutesStudied ?: 0))
        }

        var streak = 0
        for (offset in 0..29) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = sdf.format(c.time)
            val mins = logsByDate[key]?.minutesStudied ?: 0
            if (mins > 0) {
                streak++
            } else if (offset > 0) {
                break
            }
        }

        return StudyDashboardMetrics(
            overallProgressPercent = overallPct,
            completedTopicsCount = completed,
            totalTopicsCount = total,
            subjectSummaries = subjects,
            todayMinutes = todayLog?.minutesStudied ?: 0,
            todayQuestionsSolved = todayLog?.questionsSolvedCount ?: 0,
            currentStreakDays = streak,
            recent7DaysLogs = last7,
            todayTasksTotal = todayTasks.size,
            todayTasksCompleted = todayTasks.count { it.completed }
        )
    }

    override fun onCleared() {
        super.onCleared()
        statusRefreshJob?.cancel()
        clearSensitiveInMemoryState()
    }
}
