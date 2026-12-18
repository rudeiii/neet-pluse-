package com.example.firebase

import com.example.data.model.AiPolicyHelpers
import com.example.data.model.AiRequestMetadata
import com.example.data.model.DailyAiUsageStat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UsageSnapshot(
    val firestoreReads: Int = 0,
    val firestoreWrites: Int = 0,
    val aiDoubtCalls: Int = 0,
    val aiTestCalls: Int = 0,
    val aiTipCalls: Int = 0,
    val aiExplanationCalls: Int = 0,
    val aiSuccessCount: Int = 0,
    val aiFailureCount: Int = 0,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
    val primaryModelCalls: Int = 0,
    val fallbackModelCalls: Int = 0,
    val estimatedCostUsd: Double = 0.0,
    val errorCount: Int = 0,
    val lastSanitizedError: String = "",
    val dailyStats: List<DailyAiUsageStat> = emptyList(),
    val recentMetadata: List<AiRequestMetadata> = emptyList()
)

/**
 * Operational telemetry store for Firebase and AI requests (metadata only, zero private prompts).
 * Keeps aggregate counters, token consumption, estimated costs, and daily trends without extra
 * Firestore writes.
 */
object UsageMonitor {
    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private const val MAX_METADATA_HISTORY = 25
    private const val MAX_DAILY_HISTORY = 14

    private val _snapshot = MutableStateFlow(UsageSnapshot())
    val snapshot: StateFlow<UsageSnapshot> = _snapshot.asStateFlow()

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun recordFirestoreRead(count: Int = 1) {
        if (count <= 0) return
        _snapshot.update { it.copy(firestoreReads = it.firestoreReads + count) }
    }

    fun recordFirestoreWrite(count: Int = 1) {
        if (count <= 0) return
        _snapshot.update { it.copy(firestoreWrites = it.firestoreWrites + count) }
    }

    fun recordAiDoubtCall() {
        _snapshot.update { it.copy(aiDoubtCalls = it.aiDoubtCalls + 1) }
    }

    fun recordAiTestCall() {
        _snapshot.update { it.copy(aiTestCalls = it.aiTestCalls + 1) }
    }

    fun recordAiTipCall() {
        _snapshot.update { it.copy(aiTipCalls = it.aiTipCalls + 1) }
    }

    fun recordAiExplanationCall() {
        _snapshot.update { it.copy(aiExplanationCalls = it.aiExplanationCalls + 1) }
    }

    fun recordAiCallOutcome(
        requestType: String,
        subject: String,
        modelName: String,
        succeeded: Boolean,
        promptTokens: Int = 0,
        outputTokens: Int = 0,
        errorCategory: String = "",
        conversationId: String = ""
    ) {
        val safeIn = promptTokens.coerceAtLeast(0)
        val safeOut = outputTokens.coerceAtLeast(0)
        val deltaTotal = safeIn + safeOut
        val deltaCost = if (succeeded) AiPolicyHelpers.estimateCostUsd(modelName, safeIn, safeOut) else 0.0
        val isFallback = modelName.contains("flash-lite", ignoreCase = true)
        val today = todayKey()

        val meta = AiRequestMetadata(
            id = "req_${System.currentTimeMillis()}_${requestType.take(4)}",
            requestType = requestType,
            subject = subject.take(40),
            modelName = modelName.take(48),
            status = if (succeeded) "SUCCESS" else "ERROR",
            promptTokens = safeIn,
            outputTokens = safeOut,
            errorCategory = errorCategory.take(32),
            conversationId = conversationId.take(48)
        )

        _snapshot.update { cur ->
            val existingDaily = cur.dailyStats.associateBy { it.dateKey }.toMutableMap()
            val prev = existingDaily[today] ?: DailyAiUsageStat(dateKey = today)
            existingDaily[today] = prev.copy(
                totalRequests = prev.totalRequests + 1,
                doubtRequests = prev.doubtRequests + if (requestType == "DOUBT") 1 else 0,
                testRequests = prev.testRequests + if (requestType == "TEST" || requestType == "ADMIN_DRAFT") 1 else 0,
                explanationRequests = prev.explanationRequests + if (requestType == "EXPLANATION" || requestType == "TIPS") 1 else 0,
                failedRequests = prev.failedRequests + if (succeeded) 0 else 1,
                totalTokens = prev.totalTokens + deltaTotal,
                estimatedCostUsd = prev.estimatedCostUsd + deltaCost
            )
            val sortedDaily = existingDaily.values
                .sortedBy { it.dateKey }
                .takeLast(MAX_DAILY_HISTORY)

            cur.copy(
                aiSuccessCount = cur.aiSuccessCount + if (succeeded) 1 else 0,
                aiFailureCount = cur.aiFailureCount + if (succeeded) 0 else 1,
                promptTokens = cur.promptTokens + safeIn,
                outputTokens = cur.outputTokens + safeOut,
                totalTokens = cur.totalTokens + deltaTotal,
                primaryModelCalls = cur.primaryModelCalls + if (isFallback) 0 else 1,
                fallbackModelCalls = cur.fallbackModelCalls + if (isFallback) 1 else 0,
                estimatedCostUsd = cur.estimatedCostUsd + deltaCost,
                dailyStats = sortedDaily,
                recentMetadata = (listOf(meta) + cur.recentMetadata).take(MAX_METADATA_HISTORY)
            )
        }
    }

    fun recordError(rawMessage: String?) {
        val sanitized = rawMessage.orEmpty()
            .replace(EMAIL_REGEX, "[redacted]")
            .replace("\n", " ")
            .trim()
            .take(120)
        _snapshot.update {
            it.copy(
                errorCount = it.errorCount + 1,
                lastSanitizedError = sanitized.ifBlank { "Operation error" }
            )
        }
    }

    fun exportAiTelemetryJson(): String {
        val s = _snapshot.value
        val root = JSONObject()
        root.put("aiDoubtCalls", s.aiDoubtCalls)
        root.put("aiTestCalls", s.aiTestCalls)
        root.put("aiTipCalls", s.aiTipCalls)
        root.put("aiExplanationCalls", s.aiExplanationCalls)
        root.put("aiSuccessCount", s.aiSuccessCount)
        root.put("aiFailureCount", s.aiFailureCount)
        root.put("promptTokens", s.promptTokens)
        root.put("outputTokens", s.outputTokens)
        root.put("totalTokens", s.totalTokens)
        root.put("primaryModelCalls", s.primaryModelCalls)
        root.put("fallbackModelCalls", s.fallbackModelCalls)
        root.put("estimatedCostUsd", s.estimatedCostUsd)

        val dailyArr = JSONArray()
        s.dailyStats.forEach { d ->
            dailyArr.put(
                JSONObject().apply {
                    put("dateKey", d.dateKey)
                    put("totalRequests", d.totalRequests)
                    put("doubtRequests", d.doubtRequests)
                    put("testRequests", d.testRequests)
                    put("explanationRequests", d.explanationRequests)
                    put("failedRequests", d.failedRequests)
                    put("totalTokens", d.totalTokens)
                    put("estimatedCostUsd", d.estimatedCostUsd)
                }
            )
        }
        root.put("dailyStats", dailyArr)
        return root.toString()
    }

    fun hydrateAiTelemetryJson(raw: String) {
        if (raw.isBlank()) return
        runCatching {
            val root = JSONObject(raw)
            val dailyArr = root.optJSONArray("dailyStats") ?: JSONArray()
            val daily = (0 until dailyArr.length()).mapNotNull { idx ->
                val obj = dailyArr.optJSONObject(idx) ?: return@mapNotNull null
                val dateKey = obj.optString("dateKey")
                if (dateKey.isBlank()) return@mapNotNull null
                DailyAiUsageStat(
                    dateKey = dateKey,
                    totalRequests = obj.optInt("totalRequests"),
                    doubtRequests = obj.optInt("doubtRequests"),
                    testRequests = obj.optInt("testRequests"),
                    explanationRequests = obj.optInt("explanationRequests"),
                    failedRequests = obj.optInt("failedRequests"),
                    totalTokens = obj.optInt("totalTokens"),
                    estimatedCostUsd = obj.optDouble("estimatedCostUsd", 0.0)
                )
            }
            _snapshot.update { cur ->
                if (cur.aiSuccessCount > 0 || cur.aiFailureCount > 0 || cur.dailyStats.isNotEmpty()) cur
                else cur.copy(
                    aiDoubtCalls = root.optInt("aiDoubtCalls"),
                    aiTestCalls = root.optInt("aiTestCalls"),
                    aiTipCalls = root.optInt("aiTipCalls"),
                    aiExplanationCalls = root.optInt("aiExplanationCalls"),
                    aiSuccessCount = root.optInt("aiSuccessCount"),
                    aiFailureCount = root.optInt("aiFailureCount"),
                    promptTokens = root.optInt("promptTokens"),
                    outputTokens = root.optInt("outputTokens"),
                    totalTokens = root.optInt("totalTokens"),
                    primaryModelCalls = root.optInt("primaryModelCalls"),
                    fallbackModelCalls = root.optInt("fallbackModelCalls"),
                    estimatedCostUsd = root.optDouble("estimatedCostUsd", 0.0),
                    dailyStats = daily
                )
            }
        }
    }
}
