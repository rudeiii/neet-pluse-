package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.NeetDao
import com.example.data.local.NeetDatabase
import com.example.data.local.ScheduleTaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.SyncPreferences
import com.example.data.local.TestAttemptEntity
import com.example.data.model.AdminNotificationDto
import com.example.data.model.AppConfigDto
import com.example.data.model.ApprovalStatus
import com.example.data.model.AuthValidation
import com.example.data.model.CuratedTestItem
import com.example.data.model.DailyStudyLogDto
import com.example.data.model.DefaultNeetSyllabus
import com.example.data.model.EvaluatedTestResult
import com.example.data.model.GeneratedMcq
import com.example.data.model.ScheduleTaskDto
import com.example.data.model.StudentNotificationPrefs
import com.example.data.model.StudentRegistrationDraft
import com.example.data.model.StudyLogicHelpers
import com.example.data.model.StudyTemplateItem
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusMetaDto
import com.example.data.model.TemplateTaskItem
import com.example.data.model.TestAttemptDto
import com.example.data.model.TestDifficulty
import com.example.data.model.UserProfileDto
import com.google.firebase.Timestamp
import com.example.firebase.OperationType
import com.example.firebase.UsageMonitor
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class StudyRepository(
    private val db: FirebaseFirestore,
    private val dao: NeetDao,
    private val syncPrefs: SyncPreferences,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        dao = NeetDatabase.getInstance(context.applicationContext).neetDao(),
        syncPrefs = SyncPreferences(context.applicationContext)
    )

    companion object {
        const val ADMIN_EMAIL = "siddharth15raj@gmail.com"
        private val SUBJECT_IDS = listOf("physics", "chemistry", "biology")

        fun todayDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeSyllabusTopics(): Flow<List<SyllabusTopicEntity>> = dao.observeAllTopics()

    fun observeScheduleTasks(userId: String): Flow<List<ScheduleTaskEntity>> =
        dao.observeScheduleTasks(userId)

    fun observeStudyLogs(userId: String): Flow<List<DailyStudyLogEntity>> =
        dao.observeStudyLogs(userId)

    fun observeTestAttempts(userId: String): Flow<List<TestAttemptEntity>> =
        dao.observeTestAttempts(userId)

    suspend fun getPendingSyncCount(): Int = syncPrefs.getPendingSyncCount()

    suspend fun getCachedAppConfig(): AppConfigDto = syncPrefs.getCachedAppConfig()

    suspend fun fetchAppConfig(): Result<AppConfigDto> {
        return try {
            requireUserId()
            val snap = db.collection("appConfig").document("settings").get().await()
            UsageMonitor.recordFirestoreRead()
            if (!snap.exists()) {
                return Result.success(syncPrefs.getCachedAppConfig())
            }
            val dto = snap.toObject(
                AppConfigDto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: syncPrefs.getCachedAppConfig()
            syncPrefs.setCachedAppConfig(dto)
            Result.success(dto)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            Result.success(syncPrefs.getCachedAppConfig())
        }
    }

    data class ProfileLoadResult(
        val profile: UserProfileDto,
        val isNewlyRegistered: Boolean = false
    )

    fun isCurrentUserVerifiedAdmin(): Boolean {
        val currentUser = auth.currentUser ?: return false
        return AuthValidation.isVerifiedAdminIdentity(
            email = currentUser.email,
            emailVerified = currentUser.isEmailVerified,
            adminEmail = ADMIN_EMAIL
        )
    }

    /**
     * Verifies the authenticated UID against the Firestore backend (Source.SERVER) and
     * confirms both single-admin identity and matching /admins/{uid} record.
     * Never trusts cached or frontend-supplied role strings.
     */
    suspend fun verifyAdminOnBackend(expectedUid: String): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.uid.isBlank() || currentUser.uid != expectedUid) return false
        if (!AuthValidation.isVerifiedAdminIdentity(
                email = currentUser.email,
                emailVerified = currentUser.isEmailVerified,
                adminEmail = ADMIN_EMAIL
            )
        ) {
            return false
        }
        return try {
            val snap = db.collection("admins")
                .document(currentUser.uid)
                .get(com.google.firebase.firestore.Source.SERVER)
                .await()
            UsageMonitor.recordFirestoreRead()
            if (!snap.exists()) {
                false
            } else {
                val recordUid = snap.getString("userId").orEmpty()
                val recordEmail = snap.getString("email").orEmpty()
                recordUid == currentUser.uid &&
                    recordEmail.equals(ADMIN_EMAIL, ignoreCase = true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchOrRegisterProfile(
        registrationDraft: StudentRegistrationDraft? = null
    ): Result<ProfileLoadResult> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            UsageMonitor.recordFirestoreRead()
            val isBootstrappedAdmin = AuthValidation.isVerifiedAdminIdentity(
                email = currentUser.email,
                emailVerified = currentUser.isEmailVerified,
                adminEmail = ADMIN_EMAIL
            )
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfileDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfileDto(
                    id = uid,
                    userId = uid,
                    email = currentUser.email.orEmpty(),
                    displayName = currentUser.displayName ?: "NEET Aspirant"
                )
                val status = ApprovalStatus.fromRaw(existing.approvalStatus)
                val canUpdateLastLogin = status == ApprovalStatus.PENDING || status == ApprovalStatus.APPROVED
                val lastLoginMs = existing.lastLoginAt?.toDate()?.time
                if (canUpdateLastLogin && AuthValidation.shouldRefreshLastLogin(lastLoginMs, System.currentTimeMillis())) {
                    runCatching {
                        docRef.update(
                            mapOf(
                                "lastLoginAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        UsageMonitor.recordFirestoreWrite()
                    }
                }
                if (isBootstrappedAdmin) {
                    runCatching {
                        val adminRef = db.collection("admins").document(uid)
                        if (!adminRef.get().await().exists()) {
                            adminRef.set(
                                mapOf(
                                    "userId" to uid,
                                    "email" to currentUser.email.orEmpty().trim(),
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                            UsageMonitor.recordFirestoreWrite()
                        }
                    }
                }
                return Result.success(ProfileLoadResult(profile = existing, isNewlyRegistered = false))
            }

            val email = currentUser.email.orEmpty().trim()
            val rawName = registrationDraft?.fullName?.takeIf { it.isNotBlank() }
                ?: currentUser.displayName
                ?: email.substringBefore("@").ifBlank { "NEET Aspirant" }
            val displayName = AuthValidation.normalizeName(rawName).ifBlank { "NEET Aspirant" }
            val targetYear = (registrationDraft?.targetYear ?: 2027L).coerceIn(2024L, 2035L)
            val dailyGoalMinutes = (registrationDraft?.dailyGoalMinutes ?: 360L).coerceIn(30L, 960L)
            // Only the single verified bootstrapped admin may receive admin role; all signups default to pending student.
            val role = if (isBootstrappedAdmin) "admin" else "student"
            val approvalStatus = if (isBootstrappedAdmin) ApprovalStatus.APPROVED.raw else ApprovalStatus.PENDING.raw

            val payload = mapOf(
                "userId" to uid,
                "email" to email,
                "displayName" to displayName,
                "role" to role,
                "approvalStatus" to approvalStatus,
                "targetYear" to targetYear,
                "dailyGoalMinutes" to dailyGoalMinutes,
                "lastLoginAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            UsageMonitor.recordFirestoreWrite()
            if (isBootstrappedAdmin) {
                runCatching {
                    val adminRef = db.collection("admins").document(uid)
                    if (!adminRef.get().await().exists()) {
                        adminRef.set(
                            mapOf(
                                "userId" to uid,
                                "email" to email,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        UsageMonitor.recordFirestoreWrite()
                    }
                }
            }
            val nowTs = Timestamp.now()
            val created = UserProfileDto(
                id = uid,
                userId = uid,
                email = email,
                displayName = displayName,
                role = role,
                approvalStatus = approvalStatus,
                targetYear = targetYear,
                dailyGoalMinutes = dailyGoalMinutes,
                lastLoginAt = nowTs,
                createdAt = nowTs,
                updatedAt = nowTs
            )
            Result.success(ProfileLoadResult(profile = created, isNewlyRegistered = true))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun refreshProfile(uid: String): Result<UserProfileDto> {
        val docPath = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            UsageMonitor.recordFirestoreRead()
            val profile = snap.toObject(
                UserProfileDto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Profile not found"))
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStudentPreferences(
        userId: String,
        displayName: String,
        targetYear: Long,
        dailyGoalMinutes: Long
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val cleanName = displayName.trim().take(80).ifBlank { "NEET Aspirant" }
            val clampedYear = targetYear.coerceIn(2024L, 2035L)
            val clampedGoal = dailyGoalMinutes.coerceIn(30L, 960L)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "targetYear" to clampedYear,
                    "dailyGoalMinutes" to clampedGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            UsageMonitor.recordFirestoreWrite()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Local-first seed (0 Firestore reads). Called even before approval-gated network sync.
     */
    suspend fun ensureLocalSeedOnly(): Long {
        if (dao.countTopics() == 0) {
            val seeded = DefaultNeetSyllabus.createSeedTopics().map { seed ->
                SyllabusTopicEntity(
                    topicId = seed.topicId,
                    subjectId = seed.subjectId,
                    subjectName = seed.subjectName,
                    chapterId = seed.chapterId,
                    chapterName = seed.chapterName,
                    unitName = seed.unitName,
                    chapterOrder = seed.chapterOrder,
                    topicOrder = seed.topicOrder,
                    title = seed.title,
                    weightage = seed.weightage
                )
            }
            dao.upsertTopics(seeded)
            if (syncPrefs.getLocalSyllabusVersion() == 0L) {
                syncPrefs.setLocalSyllabusVersion(DefaultNeetSyllabus.BUNDLED_SYLLABUS_VERSION)
                SUBJECT_IDS.forEach { subj ->
                    syncPrefs.setSubjectSyllabusVersion(subj, DefaultNeetSyllabus.BUNDLED_SYLLABUS_VERSION)
                }
            }
        }
        return syncPrefs.getLocalSyllabusVersion().coerceAtLeast(DefaultNeetSyllabus.BUNDLED_SYLLABUS_VERSION)
    }

    /**
     * Cost-optimized incremental syllabus loader:
     * 1. Seeds bundled NCERT NEET syllabus into Room if Room is empty (0 Firestore reads).
     * 2. Reads ONLY 1 metadata doc (/syllabusMeta/version).
     * 3. Downloads ONLY the subject(s) in /syllabusCatalog/{subject} whose per-subject version increased!
     */
    suspend fun ensureLocalSyllabusAndCheckUpdates(forceRefresh: Boolean = false): Result<Long> {
        return try {
            ensureLocalSeedOnly()

            val localVersion = syncPrefs.getLocalSyllabusVersion()
            val metaSnap = db.collection("syllabusMeta").document("version").get().await()
            UsageMonitor.recordFirestoreRead()
            if (!metaSnap.exists()) {
                return Result.success(localVersion)
            }
            val meta = metaSnap.toObject(
                SyllabusMetaDto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val remoteVersion = meta?.version ?: localVersion

            val remoteSubjVersions = mapOf(
                "physics" to (metaSnap.getLong("physicsVersion") ?: remoteVersion),
                "chemistry" to (metaSnap.getLong("chemistryVersion") ?: remoteVersion),
                "biology" to (metaSnap.getLong("biologyVersion") ?: remoteVersion)
            )

            val subjectsToFetch = SUBJECT_IDS.filter { subjectId ->
                val remoteSubjVer = remoteSubjVersions[subjectId] ?: remoteVersion
                val localSubjVer = syncPrefs.getSubjectSyllabusVersion(subjectId)
                forceRefresh || remoteSubjVer > localSubjVer
            }

            if (subjectsToFetch.isEmpty() && remoteVersion <= localVersion) {
                return Result.success(localVersion)
            }

            val existingCompletedIds = dao.getAllTopicsOnce()
                .filter { it.completed }
                .associateBy { it.topicId }

            for (subjectId in subjectsToFetch) {
                val catSnap = db.collection("syllabusCatalog").document(subjectId).get().await()
                UsageMonitor.recordFirestoreRead()
                if (!catSnap.exists()) continue
                val subjectName = catSnap.getString("subjectName") ?: SubjectType.fromValue(subjectId).label
                @Suppress("UNCHECKED_CAST")
                val chaptersRaw = catSnap.get("chapters") as? List<Map<String, Any?>> ?: continue
                val subjectTopics = mutableListOf<SyllabusTopicEntity>()
                chaptersRaw.forEachIndexed { chIdx, chapterMap ->
                    val chapterId = (chapterMap["id"] as? String).orEmpty().ifBlank { "${subjectId}_c${chIdx + 1}" }
                    val chapterName = (chapterMap["name"] as? String).orEmpty().ifBlank { "Chapter ${chIdx + 1}" }
                    val unitName = (chapterMap["unit"] as? String).orEmpty().ifBlank { subjectName }
                    val chapterOrder = (chapterMap["orderIndex"] as? Number)?.toInt() ?: (chIdx + 1)
                    @Suppress("UNCHECKED_CAST")
                    val topicsRaw = chapterMap["topics"] as? List<Map<String, Any?>> ?: emptyList()
                    topicsRaw.forEachIndexed { tIdx, topicMap ->
                        val topicId = (topicMap["id"] as? String).orEmpty().ifBlank { "${chapterId}_t${tIdx + 1}" }
                        val title = (topicMap["title"] as? String).orEmpty().ifBlank { "Topic ${tIdx + 1}" }
                        val weightage = (topicMap["weightage"] as? String).orEmpty().ifBlank { "Core" }
                        val isActive = (topicMap["isActive"] as? Boolean) ?: true
                        val prev = existingCompletedIds[topicId]
                        subjectTopics.add(
                            SyllabusTopicEntity(
                                topicId = topicId,
                                subjectId = subjectId,
                                subjectName = subjectName,
                                chapterId = chapterId,
                                chapterName = chapterName,
                                unitName = unitName,
                                chapterOrder = chapterOrder,
                                topicOrder = tIdx + 1,
                                title = title,
                                weightage = weightage,
                                completed = prev?.completed ?: false,
                                revisionCount = prev?.revisionCount ?: 0,
                                lastStudiedAtMillis = prev?.lastStudiedAtMillis ?: 0L,
                                isActive = isActive
                            )
                        )
                    }
                }
                if (subjectTopics.isNotEmpty()) {
                    // Upsert preserves historical completion/revision records for any soft-archived topics
                    dao.upsertTopics(subjectTopics)
                }
                syncPrefs.setSubjectSyllabusVersion(subjectId, remoteSubjVersions[subjectId] ?: remoteVersion)
            }
            syncPrefs.setLocalSyllabusVersion(remoteVersion)
            Result.success(remoteVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.GET, "syllabusMeta/version")
            Result.failure(e)
        }
    }

    /**
     * Pushes locally queued offline mutations to Firestore before hydrating from cloud
     * so offline student edits are never overwritten by stale cloud snapshots.
     */
    suspend fun syncPendingChangesToCloud(userId: String): Result<Int> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            var pushedCount = 0

            // 1. Subject Progress
            for (subjectId in syncPrefs.getPendingProgressSubjects()) {
                val res = pushSubjectProgressRemote(uid, subjectId)
                if (res.isSuccess) {
                    syncPrefs.clearPendingProgressSubject(subjectId)
                    pushedCount++
                }
            }

            // 2. Deleted Tasks
            for (taskId in syncPrefs.getPendingDeletedTaskIds()) {
                val delRes = runCatching {
                    db.collection("users").document(uid)
                        .collection("scheduleTasks").document(taskId)
                        .delete().await()
                    UsageMonitor.recordFirestoreWrite()
                }
                if (delRes.isSuccess) {
                    syncPrefs.clearPendingDeletedTask(taskId)
                    pushedCount++
                }
            }

            // 3. Upserted / Toggled Tasks
            for (taskId in syncPrefs.getPendingTaskIds()) {
                val task = dao.getScheduleTaskById(taskId)
                if (task == null) {
                    syncPrefs.clearPendingTask(taskId)
                    continue
                }
                val res = pushScheduleTaskRemote(uid, task)
                if (res.isSuccess) {
                    syncPrefs.clearPendingTask(taskId)
                    pushedCount++
                }
            }

            // 4. Daily Study Logs
            for (dateKey in syncPrefs.getPendingLogDateKeys()) {
                val log = dao.getStudyLog(uid, dateKey)
                if (log == null) {
                    syncPrefs.clearPendingLogDateKey(dateKey)
                    continue
                }
                val res = upsertStudyLogRemote(uid, log)
                if (res.isSuccess) {
                    syncPrefs.clearPendingLogDateKey(dateKey)
                    pushedCount++
                }
            }

            // 5. Offline Test Attempts
            for (attemptId in syncPrefs.getPendingAttemptIds()) {
                val attempt = dao.getTestAttemptById(attemptId)
                if (attempt == null) {
                    syncPrefs.clearPendingAttemptId(attemptId)
                    continue
                }
                val res = pushTestAttemptRemote(uid, attempt, source = attempt.source)
                if (res.isSuccess) {
                    syncPrefs.clearPendingAttemptId(attemptId)
                    pushedCount++
                }
            }

            Result.success(pushedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            Result.failure(e)
        }
    }

    /**
     * One-time bounded user data hydration into Room (pushes dirty local records first,
     * avoids continuous snapshot listeners, and skips redundant pulls when unchanged).
     */
    suspend fun hydrateUserStudyDataOnce(userId: String, force: Boolean = false): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            if (syncPrefs.getPendingSyncCount() > 0) {
                syncPendingChangesToCloud(uid)
            }

            if (!force && syncPrefs.getLastHydratedUid() == uid) {
                return Result.success(Unit)
            }

            // 1. Subject Progress (max 3 docs)
            val progressSnap = db.collection("users").document(uid)
                .collection("subjectProgress")
                .get()
                .await()
            UsageMonitor.recordFirestoreRead(progressSnap.size().coerceAtLeast(1))
            val completedIds = mutableListOf<String>()
            for (doc in progressSnap.documents) {
                @Suppress("UNCHECKED_CAST")
                val ids = doc.get("completedTopicIds") as? List<String> ?: emptyList()
                completedIds.addAll(ids)
            }
            if (completedIds.isNotEmpty()) {
                dao.clearAllTopicCompletions()
                completedIds.chunked(200).forEach { chunk ->
                    dao.markTopicsCompleted(chunk)
                }
            }

            // 2. Schedule Tasks (bounded fetch)
            val tasksSnap = db.collection("users").document(uid)
                .collection("scheduleTasks")
                .limit(100)
                .get()
                .await()
            UsageMonitor.recordFirestoreRead(tasksSnap.size().coerceAtLeast(1))
            val taskEntities = tasksSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    ScheduleTaskDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                ScheduleTaskEntity(
                    taskId = dto.id.ifBlank { doc.id },
                    userId = uid,
                    title = dto.title,
                    subject = dto.subject,
                    chapterName = dto.chapterName,
                    dateKey = dto.dateKey,
                    timeSlot = dto.timeSlot,
                    durationMinutes = dto.durationMinutes.toInt(),
                    priority = dto.priority,
                    completed = dto.completed,
                    assignedByAdmin = dto.assignedByAdmin,
                    updatedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
            if (taskEntities.isNotEmpty()) {
                dao.upsertScheduleTasks(taskEntities)
            }

            // 3. Recent Study Logs (last 30 days)
            val logsSnap = db.collection("users").document(uid)
                .collection("studyLogs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()
            UsageMonitor.recordFirestoreRead(logsSnap.size().coerceAtLeast(1))
            val logEntities = logsSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    DailyStudyLogDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                DailyStudyLogEntity(
                    dateKey = dto.dateKey.ifBlank { doc.id },
                    userId = uid,
                    minutesStudied = dto.minutesStudied.toInt(),
                    physicsMinutes = dto.physicsMinutes.toInt(),
                    chemistryMinutes = dto.chemistryMinutes.toInt(),
                    biologyMinutes = dto.biologyMinutes.toInt(),
                    topicsCompletedCount = dto.topicsCompletedCount.toInt(),
                    questionsSolvedCount = dto.questionsSolvedCount.toInt(),
                    aiDoubtCount = dto.aiDoubtCount.toInt(),
                    aiTestCount = dto.aiTestCount.toInt(),
                    notes = dto.notes,
                    updatedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
            if (logEntities.isNotEmpty()) {
                dao.upsertStudyLogs(logEntities)
            }

            // 4. Recent Test Attempts (last 25)
            val testsSnap = db.collection("users").document(uid)
                .collection("testAttempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .get()
                .await()
            UsageMonitor.recordFirestoreRead(testsSnap.size().coerceAtLeast(1))
            val attemptEntities = testsSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(
                    TestAttemptDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                TestAttemptEntity(
                    attemptId = dto.id.ifBlank { doc.id },
                    userId = uid,
                    subject = dto.subject,
                    topicFocus = dto.topicFocus,
                    difficulty = dto.difficulty,
                    totalQuestions = dto.totalQuestions.toInt(),
                    correctCount = dto.correctCount.toInt(),
                    wrongCount = dto.wrongCount.toInt(),
                    score = dto.score.toInt(),
                    maxScore = dto.maxScore.toInt(),
                    weakTopicsCsv = dto.weakTopics.joinToString("|"),
                    durationSeconds = dto.durationSeconds.toInt(),
                    source = dto.source.ifBlank { "AI_GENERATED" },
                    createdAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
            if (attemptEntities.isNotEmpty()) {
                dao.upsertTestAttempts(attemptEntities)
            }

            syncPrefs.setLastHydratedUid(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun toggleTopicCompleted(userId: String, topic: SyllabusTopicEntity): Result<Unit> {
        val now = System.currentTimeMillis()
        val newCompleted = !topic.completed
        dao.setTopicCompleted(topic.topicId, newCompleted, now)

        val subjectId = topic.subjectId.lowercase(Locale.US)
        syncPrefs.markPendingProgressSubject(subjectId)
        if (newCompleted) {
            incrementTodayTopicsLocal(userId)
        }

        val docPath = "users/$userId/subjectProgress/$subjectId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            pushSubjectProgressRemote(uid, subjectId).getOrThrow()
            syncPrefs.clearPendingProgressSubject(subjectId)

            if (newCompleted) {
                val dateKey = todayDateKey()
                dao.getStudyLog(uid, dateKey)?.let { updated ->
                    if (upsertStudyLogRemote(uid, updated).isSuccess) {
                        syncPrefs.clearPendingLogDateKey(dateKey)
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun pushSubjectProgressRemote(uid: String, subjectId: String): Result<Unit> {
        return try {
            val completedInSubject = dao.getAllTopicsOnce()
                .filter { it.subjectId == subjectId && it.completed }
                .map { it.topicId }
                .take(300)

            val docRef = db.collection("users").document(uid)
                .collection("subjectProgress").document(subjectId)
            val snap = docRef.get().await()
            UsageMonitor.recordFirestoreRead()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "completedTopicIds" to completedInSubject,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "completedTopicIds" to completedInSubject,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            UsageMonitor.recordFirestoreWrite()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordTopicRevision(topicId: String) {
        dao.incrementTopicRevision(topicId, System.currentTimeMillis())
    }

    private suspend fun incrementTodayTopicsLocal(uid: String) {
        val dateKey = todayDateKey()
        val existing = dao.getStudyLog(uid, dateKey)
        val updated = (existing ?: DailyStudyLogEntity(dateKey = dateKey, userId = uid)).let {
            it.copy(
                topicsCompletedCount = (it.topicsCompletedCount + 1).coerceAtMost(200),
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        dao.upsertStudyLog(updated)
        syncPrefs.markPendingLogDateKey(dateKey)
    }

    suspend fun upsertScheduleTask(
        userId: String,
        existingTaskId: String?,
        title: String,
        subject: String,
        chapterName: String,
        dateKey: String,
        timeSlot: String,
        durationMinutes: Int,
        priority: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Task title cannot be empty"))
        }
        val safeSubject = if (subject in listOf("Physics", "Chemistry", "Biology", "Revision")) subject else "Biology"
        val safePriority = if (priority in listOf("High", "Medium", "Low")) priority else "Medium"
        val safeDuration = durationMinutes.coerceIn(5, 600)
        val safeChapter = chapterName.trim().take(120)
        val safeTimeSlot = timeSlot.trim().take(40)
        val taskId = existingTaskId ?: "task_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        val existingLocal = dao.getScheduleTaskById(taskId)
        val entity = ScheduleTaskEntity(
            taskId = taskId,
            userId = userId,
            title = cleanTitle,
            subject = safeSubject,
            chapterName = safeChapter,
            dateKey = dateKey,
            timeSlot = safeTimeSlot,
            durationMinutes = safeDuration,
            priority = safePriority,
            completed = existingLocal?.completed ?: false,
            assignedByAdmin = existingLocal?.assignedByAdmin ?: false,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertScheduleTask(entity)
        syncPrefs.markPendingTask(taskId)

        val docPath = "users/$userId/scheduleTasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            pushScheduleTaskRemote(uid, entity).getOrThrow()
            syncPrefs.clearPendingTask(taskId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun pushScheduleTaskRemote(uid: String, entity: ScheduleTaskEntity): Result<Unit> {
        return try {
            val docRef = db.collection("users").document(uid).collection("scheduleTasks").document(entity.taskId)
            val snap = docRef.get().await()
            UsageMonitor.recordFirestoreRead()
            if (snap.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "title" to entity.title,
                    "subject" to entity.subject,
                    "dateKey" to entity.dateKey,
                    "durationMinutes" to entity.durationMinutes.toLong(),
                    "priority" to entity.priority,
                    "completed" to entity.completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (entity.chapterName.isNotEmpty()) updateMap["chapterName"] = entity.chapterName
                if (entity.timeSlot.isNotEmpty()) updateMap["timeSlot"] = entity.timeSlot
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "title" to entity.title,
                    "subject" to entity.subject,
                    "chapterName" to entity.chapterName.ifEmpty { null },
                    "dateKey" to entity.dateKey,
                    "timeSlot" to entity.timeSlot.ifEmpty { null },
                    "durationMinutes" to entity.durationMinutes.toLong(),
                    "priority" to entity.priority,
                    "completed" to entity.completed,
                    "assignedByAdmin" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            UsageMonitor.recordFirestoreWrite()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleScheduleTask(userId: String, task: ScheduleTaskEntity): Result<Unit> {
        val newCompleted = !task.completed
        val updated = task.copy(completed = newCompleted, updatedAtMillis = System.currentTimeMillis())
        dao.upsertScheduleTask(updated)
        syncPrefs.markPendingTask(task.taskId)

        val docPath = "users/$userId/scheduleTasks/${task.taskId}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            pushScheduleTaskRemote(uid, updated).getOrThrow()
            syncPrefs.clearPendingTask(task.taskId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduleTask(userId: String, taskId: String): Result<Unit> {
        dao.deleteScheduleTask(taskId)
        syncPrefs.markPendingDeletedTask(taskId)
        val docPath = "users/$userId/scheduleTasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid).collection("scheduleTasks").document(taskId).delete().await()
            UsageMonitor.recordFirestoreWrite()
            syncPrefs.clearPendingDeletedTask(taskId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchStudyTemplates(): Result<List<StudyTemplateItem>> {
        return try {
            val snap = db.collection("studyTemplates").limit(20).get().await()
            UsageMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            if (snap.isEmpty) {
                return Result.success(DefaultNeetSyllabus.defaultStudyTemplates())
            }
            val list = snap.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val desc = doc.getString("description").orEmpty()
                val subject = doc.getString("subject") ?: "Mixed"
                @Suppress("UNCHECKED_CAST")
                val rawTasks = doc.get("tasks") as? List<Map<String, Any?>> ?: emptyList()
                val tasks = rawTasks.map { t ->
                    TemplateTaskItem(
                        title = (t["title"] as? String).orEmpty(),
                        subject = (t["subject"] as? String).orEmpty().ifBlank { "Biology" },
                        chapterName = (t["chapterName"] as? String).orEmpty(),
                        durationMinutes = (t["durationMinutes"] as? Number)?.toInt() ?: 45,
                        priority = (t["priority"] as? String).orEmpty().ifBlank { "Medium" },
                        timeSlot = (t["timeSlot"] as? String).orEmpty()
                    )
                }.filter { it.title.isNotBlank() }
                StudyTemplateItem(
                    templateId = doc.id,
                    title = title,
                    description = desc,
                    subject = subject,
                    tasks = tasks
                )
            }
            Result.success(if (list.isEmpty()) DefaultNeetSyllabus.defaultStudyTemplates() else list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, "studyTemplates")
            Result.success(DefaultNeetSyllabus.defaultStudyTemplates())
        }
    }

    suspend fun importStudyTemplate(
        userId: String,
        template: StudyTemplateItem,
        dateKey: String
    ): Result<Int> {
        val docPath = "users/$userId/scheduleTasks"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val batch = db.batch()
            val entities = mutableListOf<ScheduleTaskEntity>()
            template.tasks.forEach { tplTask ->
                val taskId = "task_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val safeSubject = if (tplTask.subject in listOf("Physics", "Chemistry", "Biology", "Revision")) tplTask.subject else "Biology"
                val safePriority = if (tplTask.priority in listOf("High", "Medium", "Low")) tplTask.priority else "Medium"
                val safeDuration = tplTask.durationMinutes.coerceIn(5, 600)
                entities.add(
                    ScheduleTaskEntity(
                        taskId = taskId,
                        userId = uid,
                        title = tplTask.title.take(140),
                        subject = safeSubject,
                        chapterName = tplTask.chapterName.take(120),
                        dateKey = dateKey,
                        timeSlot = tplTask.timeSlot.take(40),
                        durationMinutes = safeDuration,
                        priority = safePriority,
                        completed = false,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                val docRef = db.collection("users").document(uid).collection("scheduleTasks").document(taskId)
                val payload = mutableMapOf<String, Any?>(
                    "title" to tplTask.title.take(140),
                    "subject" to safeSubject,
                    "chapterName" to tplTask.chapterName.take(120).ifEmpty { null },
                    "dateKey" to dateKey,
                    "timeSlot" to tplTask.timeSlot.take(40).ifEmpty { null },
                    "durationMinutes" to safeDuration.toLong(),
                    "priority" to safePriority,
                    "completed" to false,
                    "assignedByAdmin" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(docRef, payload)
            }
            dao.upsertScheduleTasks(entities)
            batch.commit().await()
            UsageMonitor.recordFirestoreWrite(entities.size.coerceAtLeast(1))
            Result.success(entities.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logStudySession(
        userId: String,
        subject: SubjectType,
        minutes: Int,
        questionsSolved: Int,
        notes: String
    ): Result<Unit> {
        val safeMinutes = minutes.coerceIn(1, 720)
        val safeQuestions = questionsSolved.coerceIn(0, 500)
        val dateKey = todayDateKey()
        val existing = dao.getStudyLog(userId, dateKey)
        val base = existing ?: DailyStudyLogEntity(dateKey = dateKey, userId = userId)
        val updated = base.copy(
            minutesStudied = (base.minutesStudied + safeMinutes).coerceAtMost(1440),
            physicsMinutes = (base.physicsMinutes + if (subject == SubjectType.PHYSICS) safeMinutes else 0).coerceAtMost(1440),
            chemistryMinutes = (base.chemistryMinutes + if (subject == SubjectType.CHEMISTRY) safeMinutes else 0).coerceAtMost(1440),
            biologyMinutes = (base.biologyMinutes + if (subject == SubjectType.BIOLOGY || subject == SubjectType.REVISION) safeMinutes else 0).coerceAtMost(1440),
            questionsSolvedCount = (base.questionsSolvedCount + safeQuestions).coerceAtMost(1000),
            notes = notes.trim().take(500).ifBlank { base.notes },
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertStudyLog(updated)
        syncPrefs.markPendingLogDateKey(dateKey)
        val res = upsertStudyLogRemote(userId, updated)
        if (res.isSuccess) syncPrefs.clearPendingLogDateKey(dateKey)
        return res
    }

    suspend fun getTodayAiUsage(userId: String): Pair<Int, Int> {
        val log = dao.getStudyLog(userId, todayDateKey())
        return (log?.aiDoubtCount ?: 0) to (log?.aiTestCount ?: 0)
    }

    suspend fun recordAiDoubtUsed(userId: String) {
        val dateKey = todayDateKey()
        val existing = dao.getStudyLog(userId, dateKey)
        val base = existing ?: DailyStudyLogEntity(dateKey = dateKey, userId = userId)
        val updated = base.copy(
            aiDoubtCount = (base.aiDoubtCount + 1).coerceAtMost(200),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertStudyLog(updated)
        syncPrefs.markPendingLogDateKey(dateKey)
        if (upsertStudyLogRemote(userId, updated).isSuccess) {
            syncPrefs.clearPendingLogDateKey(dateKey)
        }
    }

    suspend fun recordAiTestUsed(userId: String) {
        val dateKey = todayDateKey()
        val existing = dao.getStudyLog(userId, dateKey)
        val base = existing ?: DailyStudyLogEntity(dateKey = dateKey, userId = userId)
        val updated = base.copy(
            aiTestCount = (base.aiTestCount + 1).coerceAtMost(100),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertStudyLog(updated)
        syncPrefs.markPendingLogDateKey(dateKey)
        if (upsertStudyLogRemote(userId, updated).isSuccess) {
            syncPrefs.clearPendingLogDateKey(dateKey)
        }
    }

    suspend fun getLastSyncTimestampMs(): Long = syncPrefs.getLastSyllabusCheckMs()

    private suspend fun upsertStudyLogRemote(userId: String, log: DailyStudyLogEntity): Result<Unit> {
        val docPath = "users/$userId/studyLogs/${log.dateKey}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid).collection("studyLogs").document(log.dateKey)
            val snap = docRef.get().await()
            UsageMonitor.recordFirestoreRead()
            if (snap.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "minutesStudied" to log.minutesStudied.toLong(),
                    "physicsMinutes" to log.physicsMinutes.toLong(),
                    "chemistryMinutes" to log.chemistryMinutes.toLong(),
                    "biologyMinutes" to log.biologyMinutes.toLong(),
                    "topicsCompletedCount" to log.topicsCompletedCount.toLong(),
                    "questionsSolvedCount" to log.questionsSolvedCount.toLong(),
                    "aiDoubtCount" to log.aiDoubtCount.toLong(),
                    "aiTestCount" to log.aiTestCount.toLong(),
                    "notes" to log.notes.ifBlank { null },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "dateKey" to log.dateKey,
                    "minutesStudied" to log.minutesStudied.toLong(),
                    "physicsMinutes" to log.physicsMinutes.toLong(),
                    "chemistryMinutes" to log.chemistryMinutes.toLong(),
                    "biologyMinutes" to log.biologyMinutes.toLong(),
                    "topicsCompletedCount" to log.topicsCompletedCount.toLong(),
                    "questionsSolvedCount" to log.questionsSolvedCount.toLong(),
                    "aiDoubtCount" to log.aiDoubtCount.toLong(),
                    "aiTestCount" to log.aiTestCount.toLong(),
                    "notes" to log.notes.ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            UsageMonitor.recordFirestoreWrite()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Idempotent test attempt submission:
     * Uses deterministic session attemptId so retries or double-taps cannot create duplicate attempts
     * or double-increment daily questionsSolvedCount.
     */
    suspend fun saveTestAttempt(userId: String, result: EvaluatedTestResult): Result<Unit> {
        val attemptId = result.attemptId.ifBlank {
            "test_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
        val alreadyRecordedLocally = dao.getTestAttemptById(attemptId) != null
        val weakList = result.weakTopics.take(20)
        val entity = TestAttemptEntity(
            attemptId = attemptId,
            userId = userId,
            subject = result.subject.take(40),
            topicFocus = result.topicFocus.take(120).ifBlank { result.subject },
            difficulty = result.difficulty.label,
            totalQuestions = result.totalQuestions,
            correctCount = result.correctCount,
            wrongCount = result.wrongCount,
            score = result.score,
            maxScore = result.maxScore,
            weakTopicsCsv = weakList.joinToString("|"),
            durationSeconds = result.durationSeconds.coerceIn(0, 18000),
            questionsJson = StudyLogicHelpers.encodeMcqsToJson(result.questions),
            selectedAnswersJson = StudyLogicHelpers.encodeSelectedAnswersToJson(result.selectedAnswers),
            source = result.source,
            createdAtMillis = System.currentTimeMillis()
        )
        if (!alreadyRecordedLocally) {
            dao.upsertTestAttempt(entity)
            syncPrefs.markPendingAttemptId(attemptId)

            val dateKey = todayDateKey()
            val existingLog = dao.getStudyLog(userId, dateKey)
            val baseLog = existingLog ?: DailyStudyLogEntity(dateKey = dateKey, userId = userId)
            val updatedLog = baseLog.copy(
                questionsSolvedCount = (baseLog.questionsSolvedCount + result.totalQuestions).coerceAtMost(1000),
                updatedAtMillis = System.currentTimeMillis()
            )
            dao.upsertStudyLog(updatedLog)
            syncPrefs.markPendingLogDateKey(dateKey)
        }

        val docPath = "users/$userId/testAttempts/$attemptId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            pushTestAttemptRemote(uid, entity, result.source).getOrThrow()
            syncPrefs.clearPendingAttemptId(attemptId)

            val dateKey = todayDateKey()
            dao.getStudyLog(uid, dateKey)?.let { log ->
                if (upsertStudyLogRemote(uid, log).isSuccess) {
                    syncPrefs.clearPendingLogDateKey(dateKey)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun pushTestAttemptRemote(
        uid: String,
        entity: TestAttemptEntity,
        source: String
    ): Result<Unit> {
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("testAttempts").document(entity.attemptId)
            val existingRemote = docRef.get().await()
            UsageMonitor.recordFirestoreRead()
            if (existingRemote.exists()) {
                return Result.success(Unit)
            }
            val safeSource = if (source == "CURATED_OFFICIAL") "CURATED_OFFICIAL" else "AI_GENERATED"
            val weakList = entity.weakTopicsCsv.split("|").filter { it.isNotBlank() }.take(20)
            val attempted = (entity.correctCount + entity.wrongCount).coerceIn(0, entity.totalQuestions)
            val unanswered = (entity.totalQuestions - attempted).coerceAtLeast(0)
            val pct = if (entity.maxScore <= 0 || entity.score <= 0) 0 else ((entity.score * 100) / entity.maxScore).coerceIn(0, 100)
            val payload = mapOf(
                "subject" to entity.subject,
                "topicFocus" to entity.topicFocus,
                "difficulty" to entity.difficulty,
                "totalQuestions" to entity.totalQuestions.toLong(),
                "attemptedCount" to attempted.toLong(),
                "correctCount" to entity.correctCount.toLong(),
                "wrongCount" to entity.wrongCount.toLong(),
                "unansweredCount" to unanswered.toLong(),
                "score" to entity.score.toLong(),
                "maxScore" to entity.maxScore.toLong(),
                "percentage" to pct.toLong(),
                "weakTopics" to weakList,
                "durationSeconds" to entity.durationSeconds.toLong(),
                "source" to safeSource,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            UsageMonitor.recordFirestoreWrite()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Commits the student's selected answers to users/{uid}/testSubmissions/{testId}
     * before reading the server-locked curatedTests/{testId}/meta/answerKey document.
     */
    suspend fun submitCuratedAnswersAndFetchKey(
        userId: String,
        testId: String,
        selectedAnswers: Map<Int, Int>,
        questions: List<GeneratedMcq>
    ): Result<List<GeneratedMcq>> {
        val docPath = "curatedTests/$testId/meta/answerKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val answersMap = selectedAnswers.mapKeys { it.key.toString() }.mapValues { it.value.toLong() }
            db.collection("users").document(uid)
                .collection("testSubmissions").document(testId)
                .set(
                    mapOf(
                        "testId" to testId,
                        "selectedAnswers" to answersMap,
                        "submittedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            UsageMonitor.recordFirestoreWrite()

            val keySnap = db.collection("curatedTests").document(testId)
                .collection("meta").document("answerKey")
                .get().await()
            UsageMonitor.recordFirestoreRead()
            if (!keySnap.exists()) {
                return Result.success(questions)
            }
            @Suppress("UNCHECKED_CAST")
            val rawAnswers = keySnap.get("answers") as? List<Map<String, Any?>> ?: return Result.success(questions)
            val keyByNum = mutableMapOf<Int, Pair<Int, String>>()
            rawAnswers.forEachIndexed { idx, aMap ->
                val qNum = (aMap["questionNumber"] as? Number)?.toInt() ?: (idx + 1)
                val ansIdx = ((aMap["correctOptionIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 3)
                val exp = (aMap["explanation"] as? String).orEmpty().ifBlank { "Refer to NCERT." }
                keyByNum[qNum] = ansIdx to exp
            }
            val merged = questions.map { q ->
                val keyPair = keyByNum[q.questionNumber]
                if (keyPair != null) {
                    q.copy(correctOptionIndex = keyPair.first, explanation = keyPair.second)
                } else {
                    q
                }
            }
            Result.success(merged)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchPublishedCuratedTests(): Result<List<CuratedTestItem>> {
        return try {
            val uid = requireUserId()
            val snap = db.collection("curatedTests")
                .whereEqualTo("published", true)
                .limit(25)
                .get()
                .await()
            UsageMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val tests = snap.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val subject = doc.getString("subject") ?: "Biology"
                val topicFocus = doc.getString("topicFocus") ?: subject
                val difficulty = TestDifficulty.fromLabel(doc.getString("difficulty") ?: "Medium")
                val published = doc.getBoolean("published") ?: false
                val answerKeyProtected = doc.getBoolean("answerKeyProtected") ?: false
                val durationMinutes = (doc.getLong("durationMinutes")?.toInt() ?: 30).coerceIn(5, 240)
                val negativeMarking = doc.getBoolean("negativeMarking") ?: true
                @Suppress("UNCHECKED_CAST")
                val assignedUids = (doc.get("assignedStudentUids") as? List<String>).orEmpty()
                if (assignedUids.isNotEmpty() && uid !in assignedUids) {
                    return@mapNotNull null
                }
                @Suppress("UNCHECKED_CAST")
                val rawQs = doc.get("questions") as? List<Map<String, Any?>> ?: emptyList()
                val questions = rawQs.mapIndexedNotNull { idx, qMap ->
                    val qText = (qMap["questionText"] as? String).orEmpty()
                    @Suppress("UNCHECKED_CAST")
                    val opts = (qMap["options"] as? List<String>) ?: emptyList()
                    if (qText.isBlank() || opts.size < 4) return@mapIndexedNotNull null
                    GeneratedMcq(
                        questionNumber = (qMap["questionNumber"] as? Number)?.toInt() ?: (idx + 1),
                        questionText = qText,
                        options = opts.take(4),
                        correctOptionIndex = ((qMap["correctOptionIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
                        explanation = (qMap["explanation"] as? String).orEmpty().ifBlank { "Refer to NCERT." },
                        topicTag = (qMap["topicTag"] as? String).orEmpty().ifBlank { topicFocus }
                    )
                }
                if (questions.isEmpty()) return@mapNotNull null
                CuratedTestItem(
                    testId = doc.id,
                    title = title,
                    subject = subject,
                    topicFocus = topicFocus,
                    difficulty = difficulty,
                    published = published,
                    questions = questions,
                    createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
                    answerKeyProtected = answerKeyProtected,
                    durationMinutes = durationMinutes,
                    negativeMarking = negativeMarking,
                    assignedStudentUids = assignedUids
                )
            }
            Result.success(tests)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, "curatedTests")
            Result.failure(e)
        }
    }

    suspend fun getNotificationPrefs(): StudentNotificationPrefs =
        syncPrefs.getNotificationPrefs()

    suspend fun updateNotificationPrefs(prefs: StudentNotificationPrefs) {
        syncPrefs.setNotificationPrefs(prefs)
    }

    /**
     * Fetches broadcast + student-targeted notifications in two bounded queries
     * matching firestore.rules, deduplicating by dedupeKey / document ID.
     */
    suspend fun fetchStudentNotifications(userId: String): Result<List<AdminNotificationDto>> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val prefs = syncPrefs.getNotificationPrefs()

            val allSnap = db.collection("notifications")
                .whereEqualTo("targetScope", "all")
                .limit(20)
                .get()
                .await()
            val mineSnap = db.collection("notifications")
                .whereArrayContains("targetUids", uid)
                .limit(20)
                .get()
                .await()
            UsageMonitor.recordFirestoreRead((allSnap.size() + mineSnap.size()).coerceAtLeast(1))

            val merged = (allSnap.documents + mineSnap.documents)
                .mapNotNull { doc ->
                    doc.toObject(
                        AdminNotificationDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .filter { dto ->
                    when (dto.category) {
                        "test" -> prefs.testAnnouncements
                        "study" -> prefs.studyReminders
                        "announcement" -> prefs.adminAnnouncements
                        else -> true // Always show critical account approval/status notices
                    }
                }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .distinctBy { it.dedupeKey.ifBlank { it.id } }

            Result.success(merged)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, "notifications")
            Result.failure(e)
        }
    }
}
