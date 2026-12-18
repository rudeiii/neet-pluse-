package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.NeetDao
import com.example.data.local.NeetDatabase
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.SyncPreferences
import com.example.data.model.AdminAuditLogDto
import com.example.data.model.AdminNotificationDto
import com.example.data.model.AppConfigDto
import com.example.data.model.ApprovalStatus
import com.example.data.model.CuratedTestItem
import com.example.data.model.DailyStudyLogDto
import com.example.data.model.DefaultNeetSyllabus
import com.example.data.model.GeneratedMcq
import com.example.data.model.ScheduleTaskDto
import com.example.data.model.StudentMonitoringSnapshot
import com.example.data.model.SubjectType
import com.example.data.model.SyllabusMetaDto
import com.example.data.model.TemplateTaskItem
import com.example.data.model.TestAttemptDto
import com.example.data.model.TestDifficulty
import com.example.data.model.UserProfileDto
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
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminRepository(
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

    private fun requireAdminUid(): String {
        val currentUser = auth.currentUser
            ?: throw SecurityException("Unauthorized: administrator sign-in required.")
        val uid = currentUser.uid
        if (uid.isBlank() || !com.example.data.model.AuthValidation.isVerifiedAdminIdentity(
                email = currentUser.email,
                emailVerified = currentUser.isEmailVerified,
                adminEmail = StudyRepository.ADMIN_EMAIL
            )
        ) {
            throw SecurityException("Unauthorized: this account does not have administrator privileges.")
        }
        return uid
    }

    private suspend fun recordAuditLog(
        action: String,
        targetId: String,
        summary: String,
        affectedRecordType: String = "system"
    ) {
        val adminUid = auth.currentUser?.uid ?: return
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val safeAction = action.trim().take(60).ifBlank { "ADMIN_ACTION" }
        val safeType = affectedRecordType.trim().take(60).ifBlank { "system" }
        val safeTarget = targetId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "system" }
        val safeSummary = summary.trim().take(240).ifBlank { safeAction }
        runCatching {
            db.collection("adminLogs").document(logId).set(
                mapOf(
                    "action" to safeAction,
                    "affectedRecordType" to safeType,
                    "targetId" to safeTarget,
                    "summary" to safeSummary,
                    "actorUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            UsageMonitor.recordFirestoreWrite()
        }.onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.CREATE, "adminLogs/$logId")
        }
    }

    suspend fun fetchAdminAuditLogs(limit: Long = 30L): Result<List<AdminAuditLogDto>> {
        return try {
            requireAdminUid()
            val snap = db.collection("adminLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 50L))
                .get()
                .await()
            UsageMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val logs = snap.documents.mapNotNull { doc ->
                doc.toObject(
                    AdminAuditLogDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            Result.success(logs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, "adminLogs")
            Result.failure(e)
        }
    }

    suspend fun updateAppConfig(
        maxDailyAiDoubts: Int,
        maxDailyAiTests: Int,
        announcementBanner: String,
        maintenanceMode: Boolean,
        featureFlags: Map<String, Boolean> = emptyMap(),
        maxAiRequestChars: Int = com.example.data.model.AiQuotaConfig.MAX_REQUEST_CHARS_DEFAULT,
        maxAiResponseTokens: Int = com.example.data.model.AiQuotaConfig.MAX_RESPONSE_TOKENS_DEFAULT,
        minimumSupportedVersion: String = "1.0.0"
    ): Result<AppConfigDto> {
        val docPath = "appConfig/settings"
        return try {
            val adminUid = requireAdminUid()
            val safeDoubts = maxDailyAiDoubts.coerceIn(1, 200).toLong()
            val safeTests = maxDailyAiTests.coerceIn(1, 50).toLong()
            val safeReqChars = maxAiRequestChars.coerceIn(
                com.example.data.model.AiQuotaConfig.MIN_REQUEST_CHARS,
                com.example.data.model.AiQuotaConfig.MAX_REQUEST_CHARS_LIMIT
            ).toLong()
            val safeRespTokens = maxAiResponseTokens.coerceIn(
                com.example.data.model.AiQuotaConfig.MIN_RESPONSE_TOKENS,
                com.example.data.model.AiQuotaConfig.MAX_RESPONSE_TOKENS_LIMIT
            ).toLong()
            val safeBanner = announcementBanner.trim().take(300)
            val safeMinVersion = com.example.data.model.AppVersionUtils.normalizeVersion(minimumSupportedVersion)
            val safeFlags = featureFlags.entries
                .filter { it.key.isNotBlank() && it.key.length <= 40 }
                .associate { it.key to it.value }
            val docRef = db.collection("appConfig").document("settings")
            val snap = docRef.get().await()
            UsageMonitor.recordFirestoreRead()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "maxDailyAiDoubts" to safeDoubts,
                        "maxDailyAiTests" to safeTests,
                        "maxAiRequestChars" to safeReqChars,
                        "maxAiResponseTokens" to safeRespTokens,
                        "announcementBanner" to safeBanner,
                        "maintenanceMode" to maintenanceMode,
                        "minimumSupportedVersion" to safeMinVersion,
                        "featureFlags" to safeFlags,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "maxDailyAiDoubts" to safeDoubts,
                        "maxDailyAiTests" to safeTests,
                        "maxAiRequestChars" to safeReqChars,
                        "maxAiResponseTokens" to safeRespTokens,
                        "announcementBanner" to safeBanner,
                        "maintenanceMode" to maintenanceMode,
                        "minimumSupportedVersion" to safeMinVersion,
                        "featureFlags" to safeFlags,
                        "updatedByUid" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            UsageMonitor.recordFirestoreWrite()
            val updated = AppConfigDto(
                id = "settings",
                maxDailyAiDoubts = safeDoubts,
                maxDailyAiTests = safeTests,
                maxAiRequestChars = safeReqChars,
                maxAiResponseTokens = safeRespTokens,
                announcementBanner = safeBanner,
                maintenanceMode = maintenanceMode,
                minimumSupportedVersion = safeMinVersion,
                featureFlags = safeFlags,
                updatedByUid = adminUid
            )
            syncPrefs.setCachedAppConfig(updated)
            recordAuditLog(
                action = "APP_CONFIG_UPDATE",
                targetId = "settings",
                summary = "Policy: $safeDoubts doubts/d, $safeTests tests/d, minVer=$safeMinVersion, maint=$maintenanceMode",
                affectedRecordType = "appConfig"
            )
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    data class PagedUsersResult(
        val users: List<UserProfileDto>,
        val lastDocument: DocumentSnapshot?,
        val hasMore: Boolean
    )

    suspend fun fetchRegisteredUsersPaged(
        pageSize: Long = 30L,
        afterDocument: DocumentSnapshot? = null
    ): Result<PagedUsersResult> {
        return try {
            requireAdminUid()
            val safeSize = pageSize.coerceIn(5L, 100L)
            var query: Query = db.collection("users").limit(safeSize)
            if (afterDocument != null) {
                query = query.startAfter(afterDocument)
            }
            val snap = query.get().await()
            UsageMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val users = snap.documents.mapNotNull { doc ->
                doc.toObject(
                    UserProfileDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }.sortedWith(
                compareBy<UserProfileDto> {
                    when (it.approvalStatus) {
                        ApprovalStatus.PENDING.raw -> 0
                        ApprovalStatus.APPROVED.raw -> 1
                        ApprovalStatus.SUSPENDED.raw -> 2
                        else -> 3
                    }
                }.thenBy { it.displayName.lowercase() }
            )
            Result.success(
                PagedUsersResult(
                    users = users,
                    lastDocument = snap.documents.lastOrNull(),
                    hasMore = snap.size().toLong() >= safeSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun fetchRegisteredUsers(): Result<List<UserProfileDto>> =
        fetchRegisteredUsersPaged(pageSize = 50L).map { it.users }

    suspend fun fetchStudentMonitoringSnapshot(studentUid: String): Result<StudentMonitoringSnapshot> {
        val basePath = "users/$studentUid"
        return try {
            requireAdminUid()
            val progressSnap = db.collection("users").document(studentUid)
                .collection("subjectProgress").limit(5).get().await()
            val tasksSnap = db.collection("users").document(studentUid)
                .collection("scheduleTasks")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(50).get().await()
            val logsSnap = db.collection("users").document(studentUid)
                .collection("studyLogs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(30).get().await()
            val attemptsSnap = db.collection("users").document(studentUid)
                .collection("testAttempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25).get().await()
            UsageMonitor.recordFirestoreRead(
                (progressSnap.size() + tasksSnap.size() + logsSnap.size() + attemptsSnap.size()).coerceAtLeast(1)
            )

            fun countCompleted(subjectId: String): Int {
                val doc = progressSnap.documents.firstOrNull { it.id == subjectId } ?: return 0
                @Suppress("UNCHECKED_CAST")
                return (doc.get("completedTopicIds") as? List<String>)?.size ?: 0
            }

            val tasks = tasksSnap.documents.mapNotNull {
                it.toObject(ScheduleTaskDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            val logs = logsSnap.documents.mapNotNull {
                it.toObject(DailyStudyLogDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            val attempts = attemptsSnap.documents.mapNotNull {
                it.toObject(TestAttemptDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

            val avgPct = if (attempts.isEmpty()) 0 else {
                attempts.map { a ->
                    if (a.percentage > 0L) a.percentage.toInt()
                    else if (a.maxScore <= 0L || a.score <= 0L) 0
                    else ((a.score * 100L) / a.maxScore).toInt().coerceIn(0, 100)
                }.average().toInt()
            }

            Result.success(
                StudentMonitoringSnapshot(
                    studentUid = studentUid,
                    physicsCompleted = countCompleted("physics"),
                    chemistryCompleted = countCompleted("chemistry"),
                    biologyCompleted = countCompleted("biology"),
                    totalPlannedTasks = tasks.size,
                    completedTasks = tasks.count { it.completed },
                    adminAssignedTasks = tasks.count { it.assignedByAdmin },
                    adminAssignedCompleted = tasks.count { it.assignedByAdmin && it.completed },
                    totalMinutesStudied = logs.sumOf { it.minutesStudied.toInt() },
                    totalQuestionsSolved = logs.sumOf { it.questionsSolvedCount.toInt() },
                    aiDoubtsUsed = logs.sumOf { it.aiDoubtCount.toInt() },
                    aiTestsUsed = logs.sumOf { it.aiTestCount.toInt() },
                    totalTestAttempts = attempts.size,
                    averageTestPercentage = avgPct,
                    recentTasks = tasks.take(15),
                    recentLogs = logs.take(10),
                    recentAttempts = attempts.take(10)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, basePath)
            Result.failure(e)
        }
    }

    suspend fun updateUserApproval(targetUid: String, newStatus: ApprovalStatus): Result<Unit> {
        val docPath = "users/$targetUid"
        return try {
            requireAdminUid()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "approvalStatus" to newStatus.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            UsageMonitor.recordFirestoreWrite()
            recordAuditLog(
                action = "USER_STATUS_${newStatus.raw.uppercase()}",
                targetId = targetUid,
                summary = "Updated student account status to ${newStatus.raw}",
                affectedRecordType = "users"
            )
            // Best-effort deduplicated account status notification
            val statusTitle = when (newStatus) {
                ApprovalStatus.APPROVED -> "Account Approved"
                ApprovalStatus.REJECTED -> "Registration Not Approved"
                ApprovalStatus.SUSPENDED -> "Account Suspended"
                ApprovalStatus.PENDING -> "Account Pending Review"
            }
            val statusMsg = when (newStatus) {
                ApprovalStatus.APPROVED -> "Your NeetPulse student account is approved. You can now access the full study workspace."
                ApprovalStatus.REJECTED -> "Your student registration was not approved by the administrator."
                ApprovalStatus.SUSPENDED -> "Your access has been temporarily suspended by the administrator."
                ApprovalStatus.PENDING -> "Your account is awaiting administrator approval."
            }
            runCatching {
                sendNotification(
                    title = statusTitle,
                    message = statusMsg,
                    category = "account",
                    targetScope = "selected",
                    targetUids = listOf(targetUid),
                    dedupeKey = "status_${targetUid}_${newStatus.raw}"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishSyllabusCatalogToCloud(
        notes: String,
        updatedSubjectIds: Set<String> = setOf("physics", "chemistry", "biology")
    ): Result<Long> {
        return try {
            val adminUid = requireAdminUid()
            val metaRef = db.collection("syllabusMeta").document("version")
            val metaSnap = metaRef.get().await()
            UsageMonitor.recordFirestoreRead()
            val existingMeta = if (metaSnap.exists()) {
                metaSnap.toObject(
                    SyllabusMetaDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null

            val currentRemote = existingMeta?.version ?: 0L
            val newVersion = maxOf(currentRemote, syncPrefs.getLocalSyllabusVersion()) + 1L

            val oldPhysicsVer = existingMeta?.physicsVersion ?: currentRemote.coerceAtLeast(1L)
            val oldChemVer = existingMeta?.chemistryVersion ?: currentRemote.coerceAtLeast(1L)
            val oldBioVer = existingMeta?.biologyVersion ?: currentRemote.coerceAtLeast(1L)

            val newPhysicsVer = if ("physics" in updatedSubjectIds) newVersion else oldPhysicsVer
            val newChemVer = if ("chemistry" in updatedSubjectIds) newVersion else oldChemVer
            val newBioVer = if ("biology" in updatedSubjectIds) newVersion else oldBioVer

            val subjectMap = mapOf(
                "physics" to ("Physics" to newPhysicsVer),
                "chemistry" to ("Chemistry" to newChemVer),
                "biology" to ("Biology" to newBioVer)
            )
            val allTopics = dao.getAllTopicsOnce()

            for (subjectId in updatedSubjectIds) {
                val (subjectName, subjVer) = subjectMap[subjectId] ?: continue
                val subjectTopics = allTopics.filter { it.subjectId == subjectId }
                val chaptersList = subjectTopics
                    .groupBy { it.chapterId }
                    .values
                    .sortedBy { it.first().chapterOrder }
                    .map { chTopics ->
                        val first = chTopics.first()
                        mapOf(
                            "id" to first.chapterId,
                            "name" to first.chapterName,
                            "unit" to first.unitName,
                            "orderIndex" to first.chapterOrder,
                            "topics" to chTopics.sortedBy { it.topicOrder }.map { t ->
                                mapOf(
                                    "id" to t.topicId,
                                    "title" to t.title,
                                    "weightage" to t.weightage,
                                    "isActive" to t.isActive
                                )
                            }
                        )
                    }

                val catRef = db.collection("syllabusCatalog").document(subjectId)
                val catSnap = catRef.get().await()
                UsageMonitor.recordFirestoreRead()
                if (catSnap.exists()) {
                    catRef.update(
                        mapOf(
                            "subjectName" to subjectName,
                            "version" to subjVer,
                            "chapters" to chaptersList,
                            "updatedByUid" to adminUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    catRef.set(
                        mapOf(
                            "subjectName" to subjectName,
                            "version" to subjVer,
                            "chapters" to chaptersList,
                            "updatedByUid" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                UsageMonitor.recordFirestoreWrite()
                syncPrefs.setSubjectSyllabusVersion(subjectId, subjVer)
            }

            val cleanNotes = notes.trim().take(500).ifBlank { "Updated NEET syllabus v$newVersion" }
            if (metaSnap.exists()) {
                metaRef.update(
                    mapOf(
                        "version" to newVersion,
                        "physicsVersion" to newPhysicsVer,
                        "chemistryVersion" to newChemVer,
                        "biologyVersion" to newBioVer,
                        "syllabusNotes" to cleanNotes,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                metaRef.set(
                    mapOf(
                        "version" to newVersion,
                        "physicsVersion" to newPhysicsVer,
                        "chemistryVersion" to newChemVer,
                        "biologyVersion" to newBioVer,
                        "syllabusNotes" to cleanNotes,
                        "updatedByUid" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            UsageMonitor.recordFirestoreWrite()
            syncPrefs.setLocalSyllabusVersion(newVersion)
            recordAuditLog(
                action = "SYLLABUS_PUBLISH",
                targetId = "v$newVersion",
                summary = "$cleanNotes (${updatedSubjectIds.joinToString()})",
                affectedRecordType = "syllabusCatalog"
            )
            Result.success(newVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, "syllabusCatalog")
            Result.failure(e)
        }
    }

    suspend fun addTopicAndPublish(
        subject: SubjectType,
        chapterName: String,
        topicTitle: String,
        weightage: String
    ): Result<Long> {
        val cleanChapter = chapterName.trim().take(100)
        val cleanTitle = topicTitle.trim().take(140)
        if (cleanChapter.isBlank() || cleanTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Chapter and topic title are required"))
        }

        val allTopics = dao.getAllTopicsOnce()
        val subjectTopics = allTopics.filter { it.subjectId == subject.id }
        val matchingChapter = subjectTopics.firstOrNull {
            it.chapterName.equals(cleanChapter, ignoreCase = true)
        }
        val chapterId = matchingChapter?.chapterId
            ?: "${subject.id}_c_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val chapterOrder = matchingChapter?.chapterOrder
            ?: ((subjectTopics.maxOfOrNull { it.chapterOrder } ?: 0) + 1)
        val topicOrder = (subjectTopics.filter { it.chapterId == chapterId }.maxOfOrNull { it.topicOrder } ?: 0) + 1
        val topicId = "${chapterId}_t_${UUID.randomUUID().toString().replace("-", "").take(6)}"

        dao.upsertTopics(
            listOf(
                SyllabusTopicEntity(
                    topicId = topicId,
                    subjectId = subject.id,
                    subjectName = subject.label,
                    chapterId = chapterId,
                    chapterName = matchingChapter?.chapterName ?: cleanChapter,
                    unitName = matchingChapter?.unitName ?: subject.label,
                    chapterOrder = chapterOrder,
                    topicOrder = topicOrder,
                    title = cleanTitle,
                    weightage = weightage
                )
            )
        )
        return publishSyllabusCatalogToCloud(
            notes = "Added topic: $cleanTitle (${subject.label})",
            updatedSubjectIds = setOf(subject.id)
        )
    }

    suspend fun updateOrArchiveTopicAndPublish(
        topicId: String,
        newTitle: String?,
        newWeightage: String?,
        archive: Boolean
    ): Result<Long> {
        val allTopics = dao.getAllTopicsOnce()
        val target = allTopics.firstOrNull { it.topicId == topicId }
            ?: return Result.failure(IllegalArgumentException("Topic not found"))

        val subjectId = target.subjectId
        return if (archive) {
            // Soft-archive preserves student completion and revision history while excluding from active totals
            dao.setTopicActive(topicId, false)
            publishSyllabusCatalogToCloud(
                notes = "Archived topic: ${target.title}",
                updatedSubjectIds = setOf(subjectId)
            )
        } else {
            val cleanTitle = (newTitle ?: target.title).trim().take(140).ifBlank { target.title }
            val cleanWeight = (newWeightage ?: target.weightage).trim().take(30).ifBlank { target.weightage }
            dao.upsertTopics(listOf(target.copy(title = cleanTitle, weightage = cleanWeight, isActive = true)))
            publishSyllabusCatalogToCloud(
                notes = "Updated topic: $cleanTitle",
                updatedSubjectIds = setOf(subjectId)
            )
        }
    }

    suspend fun reorderTopicAndPublish(topicId: String, moveUp: Boolean): Result<Long> {
        val allTopics = dao.getAllTopicsOnce()
        val target = allTopics.firstOrNull { it.topicId == topicId }
            ?: return Result.failure(IllegalArgumentException("Topic not found"))
        val chapterSiblings = allTopics
            .filter { it.chapterId == target.chapterId && it.isActive }
            .sortedBy { it.topicOrder }
            .toMutableList()
        val idx = chapterSiblings.indexOfFirst { it.topicId == topicId }
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (idx < 0 || swapIdx !in chapterSiblings.indices) {
            return Result.success(syncPrefs.getLocalSyllabusVersion())
        }
        val a = chapterSiblings[idx]
        val b = chapterSiblings[swapIdx]
        dao.upsertTopics(
            listOf(
                a.copy(topicOrder = b.topicOrder),
                b.copy(topicOrder = a.topicOrder)
            )
        )
        return publishSyllabusCatalogToCloud(
            notes = "Reordered topic: ${target.title}",
            updatedSubjectIds = setOf(target.subjectId)
        )
    }

    suspend fun publishDefaultTemplatesToCloud(): Result<Int> {
        return try {
            val adminUid = requireAdminUid()
            val templates = DefaultNeetSyllabus.defaultStudyTemplates()
            for (tpl in templates) {
                val docRef = db.collection("studyTemplates").document(tpl.templateId)
                val snap = docRef.get().await()
                UsageMonitor.recordFirestoreRead()
                val taskMaps = tpl.tasks.map { t ->
                    mapOf(
                        "title" to t.title,
                        "subject" to t.subject,
                        "chapterName" to t.chapterName,
                        "durationMinutes" to t.durationMinutes,
                        "priority" to t.priority,
                        "timeSlot" to t.timeSlot
                    )
                }
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "title" to tpl.title,
                            "description" to tpl.description,
                            "subject" to tpl.subject,
                            "tasks" to taskMaps,
                            "updatedByUid" to adminUid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "title" to tpl.title,
                            "description" to tpl.description,
                            "subject" to tpl.subject,
                            "tasks" to taskMaps,
                            "updatedByUid" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                UsageMonitor.recordFirestoreWrite()
            }
            recordAuditLog(
                action = "TEMPLATES_PUBLISH",
                targetId = "default_templates",
                summary = "Published ${templates.size} default NEET study templates"
            )
            Result.success(templates.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, "studyTemplates")
            Result.failure(e)
        }
    }

    suspend fun assignScheduleTaskToStudent(
        studentUid: String,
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
        val safePriority = if (priority in listOf("High", "Medium", "Low")) priority else "High"
        val safeDuration = durationMinutes.coerceIn(5, 600)
        val safeDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey.trim())) {
            dateKey.trim()
        } else {
            StudyRepository.todayDateKey()
        }
        val taskId = "admin_task_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docPath = "users/$studentUid/scheduleTasks/$taskId"
        return try {
            requireAdminUid()
            val payload = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "subject" to safeSubject,
                "chapterName" to chapterName.trim().take(120).ifEmpty { null },
                "dateKey" to safeDate,
                "timeSlot" to timeSlot.trim().take(40).ifEmpty { null },
                "durationMinutes" to safeDuration.toLong(),
                "priority" to safePriority,
                "completed" to false,
                "assignedByAdmin" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(studentUid)
                .collection("scheduleTasks").document(taskId)
                .set(payload)
                .await()
            UsageMonitor.recordFirestoreWrite()
            recordAuditLog(
                action = "TASK_ASSIGN",
                targetId = studentUid,
                summary = "Assigned '$cleanTitle' ($safeSubject) for $safeDate",
                affectedRecordType = "scheduleTasks"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun assignScheduleTaskToStudents(
        studentUids: List<String>,
        title: String,
        subject: String,
        chapterName: String,
        dateKey: String,
        timeSlot: String,
        durationMinutes: Int,
        priority: String
    ): Result<Int> {
        val cleanUids = studentUids.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(50)
        if (cleanUids.isEmpty()) return Result.failure(IllegalArgumentException("Select at least one student"))
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Task title cannot be empty"))
        val safeSubject = if (subject in listOf("Physics", "Chemistry", "Biology", "Revision")) subject else "Biology"
        val safePriority = if (priority in listOf("High", "Medium", "Low")) priority else "High"
        val safeDuration = durationMinutes.coerceIn(5, 600)
        val safeDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey.trim())) {
            dateKey.trim()
        } else {
            StudyRepository.todayDateKey()
        }
        return try {
            requireAdminUid()
            val batch = db.batch()
            val baseId = UUID.randomUUID().toString().replace("-", "").take(8)
            cleanUids.forEachIndexed { idx, uid ->
                val taskId = "admin_bulk_${baseId}_$idx"
                val ref = db.collection("users").document(uid)
                    .collection("scheduleTasks").document(taskId)
                val payload = mutableMapOf<String, Any?>(
                    "title" to cleanTitle,
                    "subject" to safeSubject,
                    "chapterName" to chapterName.trim().take(120).ifEmpty { null },
                    "dateKey" to safeDate,
                    "timeSlot" to timeSlot.trim().take(40).ifEmpty { null },
                    "durationMinutes" to safeDuration.toLong(),
                    "priority" to safePriority,
                    "completed" to false,
                    "assignedByAdmin" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(ref, payload)
            }
            batch.commit().await()
            UsageMonitor.recordFirestoreWrite(cleanUids.size)
            recordAuditLog(
                action = "TASK_BULK_ASSIGN",
                targetId = "batch_$baseId",
                summary = "Assigned '$cleanTitle' ($safeSubject) to ${cleanUids.size} students",
                affectedRecordType = "scheduleTasks"
            )
            Result.success(cleanUids.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, "users/scheduleTasks")
            Result.failure(e)
        }
    }

    suspend fun saveCustomStudyTemplate(
        title: String,
        description: String,
        subject: String,
        tasks: List<TemplateTaskItem>
    ): Result<Unit> {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("Template title must be at least 2 characters"))
        }
        val safeSubject = if (subject in listOf("Physics", "Chemistry", "Biology", "Mixed")) subject else "Mixed"
        val cleanTasks = tasks.take(40).map { t ->
            mapOf(
                "title" to t.title.trim().take(140),
                "subject" to (if (t.subject in listOf("Physics", "Chemistry", "Biology", "Revision")) t.subject else "Biology"),
                "chapterName" to t.chapterName.trim().take(120),
                "durationMinutes" to t.durationMinutes.coerceIn(5, 600),
                "priority" to (if (t.priority in listOf("High", "Medium", "Low")) t.priority else "Medium"),
                "timeSlot" to t.timeSlot.trim().take(40)
            )
        }
        val tplId = "tpl_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return try {
            val adminUid = requireAdminUid()
            db.collection("studyTemplates").document(tplId).set(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(400),
                    "subject" to safeSubject,
                    "tasks" to cleanTasks,
                    "updatedByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            UsageMonitor.recordFirestoreWrite()
            recordAuditLog(
                action = "TEMPLATE_CREATE",
                targetId = tplId,
                summary = "Created custom study template '$cleanTitle'"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.CREATE, "studyTemplates/$tplId")
            Result.failure(e)
        }
    }

    suspend fun fetchAllCuratedTestsAdmin(): Result<List<CuratedTestItem>> {
        return try {
            requireAdminUid()
            val snap = db.collection("curatedTests").limit(50).get().await()
            UsageMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val tests = snap.documents.mapNotNull { doc ->
                val title = doc.getString("title") ?: return@mapNotNull null
                val subject = doc.getString("subject") ?: "Biology"
                val topicFocus = doc.getString("topicFocus") ?: subject
                val difficulty = TestDifficulty.fromLabel(doc.getString("difficulty") ?: "Medium")
                val published = doc.getBoolean("published") ?: false
                val answerKeyProtected = doc.getBoolean("answerKeyProtected") ?: false
                @Suppress("UNCHECKED_CAST")
                val rawQs = doc.get("questions") as? List<Map<String, Any?>> ?: emptyList()

                val keyByNumber = mutableMapOf<Int, Pair<Int, String>>()
                if (answerKeyProtected) {
                    runCatching {
                        val keySnap = db.collection("curatedTests").document(doc.id)
                            .collection("meta").document("answerKey").get().await()
                        UsageMonitor.recordFirestoreRead()
                        @Suppress("UNCHECKED_CAST")
                        val rawAnswers = keySnap.get("answers") as? List<Map<String, Any?>> ?: emptyList()
                        rawAnswers.forEachIndexed { idx, aMap ->
                            val qNum = (aMap["questionNumber"] as? Number)?.toInt() ?: (idx + 1)
                            val ansIdx = ((aMap["correctOptionIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 3)
                            val exp = (aMap["explanation"] as? String).orEmpty().ifBlank { "Refer to NCERT." }
                            keyByNumber[qNum] = ansIdx to exp
                        }
                    }
                }

                val questions = rawQs.mapIndexedNotNull { idx, qMap ->
                    val qText = (qMap["questionText"] as? String).orEmpty()
                    @Suppress("UNCHECKED_CAST")
                    val opts = (qMap["options"] as? List<String>) ?: emptyList()
                    if (qText.isBlank() || opts.size < 4) return@mapIndexedNotNull null
                    val qNum = (qMap["questionNumber"] as? Number)?.toInt() ?: (idx + 1)
                    val keyPair = keyByNumber[qNum]
                    GeneratedMcq(
                        questionNumber = qNum,
                        questionText = qText,
                        options = opts.take(4),
                        correctOptionIndex = keyPair?.first ?: ((qMap["correctOptionIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
                        explanation = keyPair?.second ?: (qMap["explanation"] as? String).orEmpty().ifBlank { "Refer to NCERT." },
                        topicTag = (qMap["topicTag"] as? String).orEmpty().ifBlank { topicFocus }
                    )
                }
                val durationMinutes = (doc.getLong("durationMinutes")?.toInt() ?: 30).coerceIn(5, 240)
                val negativeMarking = doc.getBoolean("negativeMarking") ?: true
                @Suppress("UNCHECKED_CAST")
                val assignedUids = (doc.get("assignedStudentUids") as? List<String>) ?: emptyList()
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

    suspend fun saveCuratedTest(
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
    ): Result<CuratedTestItem> {
        val cleanTitle = title.trim().take(120)
        val cleanSubject = subject.trim().take(40).ifBlank { "Biology" }
        val cleanTopic = topicFocus.trim().take(120).ifBlank { cleanSubject }
        val safeDuration = durationMinutes.coerceIn(5, 240)
        val safeAssigned = assignedStudentUids.filter { it.isNotBlank() }.distinct().take(100)
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("Test title must be at least 2 characters"))
        }
        val safeQuestions = questions.take(30)
        if (safeQuestions.isEmpty()) {
            return Result.failure(IllegalArgumentException("At least 1 valid MCQ is required"))
        }
        val testId = existingTestId ?: "curated_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        // Store question stems & options without answer keys in student-readable test doc
        val publicQMaps = safeQuestions.mapIndexed { idx, q ->
            mapOf(
                "questionNumber" to (idx + 1),
                "questionText" to q.questionText.trim(),
                "options" to q.options.take(4),
                "topicTag" to q.topicTag.trim().ifBlank { cleanTopic }
            )
        }
        // Isolate answer keys & explanations in meta/answerKey (locked until student submits testSubmissions/{testId})
        val answerMaps = safeQuestions.mapIndexed { idx, q ->
            mapOf(
                "questionNumber" to (idx + 1),
                "correctOptionIndex" to q.correctOptionIndex.coerceIn(0, 3),
                "explanation" to q.explanation.trim().ifBlank { "Refer to NCERT." }
            )
        }
        val docPath = "curatedTests/$testId"
        return try {
            val adminUid = requireAdminUid()
            val docRef = db.collection("curatedTests").document(testId)
            val keyRef = docRef.collection("meta").document("answerKey")
            val snap = docRef.get().await()
            val keySnap = keyRef.get().await()
            UsageMonitor.recordFirestoreRead(2)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "subject" to cleanSubject,
                        "topicFocus" to cleanTopic,
                        "difficulty" to difficulty.label,
                        "published" to published,
                        "answerKeyProtected" to true,
                        "durationMinutes" to safeDuration.toLong(),
                        "negativeMarking" to negativeMarking,
                        "assignedStudentUids" to safeAssigned,
                        "questions" to publicQMaps,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "subject" to cleanSubject,
                        "topicFocus" to cleanTopic,
                        "difficulty" to difficulty.label,
                        "published" to published,
                        "answerKeyProtected" to true,
                        "durationMinutes" to safeDuration.toLong(),
                        "negativeMarking" to negativeMarking,
                        "assignedStudentUids" to safeAssigned,
                        "questions" to publicQMaps,
                        "updatedByUid" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (keySnap.exists()) {
                keyRef.update(
                    mapOf(
                        "answers" to answerMaps,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                keyRef.set(
                    mapOf(
                        "answers" to answerMaps,
                        "updatedByUid" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            UsageMonitor.recordFirestoreWrite(2)
            recordAuditLog(
                action = if (published) "CURATED_TEST_PUBLISH" else "CURATED_TEST_SAVE",
                targetId = testId,
                summary = "Saved curated test '$cleanTitle' (${safeQuestions.size} MCQs, ${safeDuration}m)",
                affectedRecordType = "curatedTests"
            )
            Result.success(
                CuratedTestItem(
                    testId = testId,
                    title = cleanTitle,
                    subject = cleanSubject,
                    topicFocus = cleanTopic,
                    difficulty = difficulty,
                    published = published,
                    questions = safeQuestions,
                    answerKeyProtected = true,
                    durationMinutes = safeDuration,
                    negativeMarking = negativeMarking,
                    assignedStudentUids = safeAssigned
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCuratedTestPublished(testId: String, published: Boolean): Result<Unit> {
        val docPath = "curatedTests/$testId"
        return try {
            val adminUid = requireAdminUid()
            db.collection("curatedTests").document(testId).update(
                mapOf(
                    "published" to published,
                    "updatedByUid" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            UsageMonitor.recordFirestoreWrite()
            recordAuditLog(
                action = if (published) "CURATED_TEST_PUBLISH" else "CURATED_TEST_UNPUBLISH",
                targetId = testId,
                summary = "Set curated test published=$published"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCuratedTest(testId: String): Result<Unit> {
        val docPath = "curatedTests/$testId"
        return try {
            requireAdminUid()
            db.collection("curatedTests").document(testId).delete().await()
            UsageMonitor.recordFirestoreWrite()
            recordAuditLog(
                action = "CURATED_TEST_DELETE",
                targetId = testId,
                summary = "Deleted curated test $testId",
                affectedRecordType = "curatedTests"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        title: String,
        message: String,
        category: String = "announcement",
        targetScope: String = "all",
        targetUids: List<String> = emptyList(),
        dedupeKey: String? = null
    ): Result<AdminNotificationDto> {
        val cleanTitle = title.trim().take(120)
        val cleanMessage = message.trim().take(600)
        if (cleanTitle.length < 2 || cleanMessage.length < 2) {
            return Result.failure(IllegalArgumentException("Title and message are required"))
        }
        val safeCategory = if (category in listOf("announcement", "account", "study", "test")) category else "announcement"
        val safeScope = if (targetScope == "selected" && targetUids.isNotEmpty()) "selected" else "all"
        val safeTargets = if (safeScope == "selected") targetUids.distinct().take(50) else emptyList()
        val cleanDedupe = dedupeKey?.trim()?.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")?.take(100).orEmpty()
        val notifId = if (cleanDedupe.isNotBlank()) "ntf_$cleanDedupe" else "ntf_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val docPath = "notifications/$notifId"
        return try {
            val adminUid = requireAdminUid()
            val ref = db.collection("notifications").document(notifId)
            if (cleanDedupe.isNotBlank()) {
                val existing = ref.get().await()
                UsageMonitor.recordFirestoreRead()
                if (existing.exists()) {
                    val dto = existing.toObject(
                        AdminNotificationDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: AdminNotificationDto(
                        id = notifId,
                        title = cleanTitle,
                        message = cleanMessage,
                        category = safeCategory,
                        targetScope = safeScope,
                        targetUids = safeTargets,
                        dedupeKey = cleanDedupe,
                        createdByUid = adminUid
                    )
                    return Result.success(dto)
                }
            }
            val payload = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "message" to cleanMessage,
                "category" to safeCategory,
                "targetScope" to safeScope,
                "targetUids" to safeTargets,
                "dedupeKey" to cleanDedupe.ifEmpty { null },
                "createdByUid" to adminUid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            UsageMonitor.recordFirestoreWrite()
            recordAuditLog(
                action = "NOTIFICATION_SEND",
                targetId = notifId,
                summary = "Sent $safeCategory notification '$cleanTitle' ($safeScope)",
                affectedRecordType = "notifications"
            )
            Result.success(
                AdminNotificationDto(
                    id = notifId,
                    title = cleanTitle,
                    message = cleanMessage,
                    category = safeCategory,
                    targetScope = safeScope,
                    targetUids = safeTargets,
                    dedupeKey = cleanDedupe,
                    createdByUid = adminUid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchNotificationsAdmin(limit: Long = 30L): Result<List<AdminNotificationDto>> {
        return try {
            requireAdminUid()
            val snap = db.collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 50L))
                .get()
                .await()
            UsageMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val list = snap.documents.mapNotNull {
                it.toObject(
                    AdminNotificationDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UsageMonitor.recordError(e.message)
            handleFirestoreError(e, OperationType.LIST, "notifications")
            Result.failure(e)
        }
    }
}
