package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NeetDao {

    // Syllabus
    @Query("SELECT * FROM syllabus_topics ORDER BY subjectId, chapterOrder, topicOrder")
    fun observeAllTopics(): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT * FROM syllabus_topics")
    suspend fun getAllTopicsOnce(): List<SyllabusTopicEntity>

    @Query("SELECT COUNT(*) FROM syllabus_topics")
    suspend fun countTopics(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopics(topics: List<SyllabusTopicEntity>)

    @Query("UPDATE syllabus_topics SET completed = :completed, lastStudiedAtMillis = :timestamp WHERE topicId = :topicId")
    suspend fun setTopicCompleted(topicId: String, completed: Boolean, timestamp: Long)

    @Query("UPDATE syllabus_topics SET revisionCount = revisionCount + 1, lastStudiedAtMillis = :timestamp WHERE topicId = :topicId")
    suspend fun incrementTopicRevision(topicId: String, timestamp: Long)

    @Query("UPDATE syllabus_topics SET completed = 0")
    suspend fun clearAllTopicCompletions()

    @Query("UPDATE syllabus_topics SET completed = 1 WHERE topicId IN (:topicIds)")
    suspend fun markTopicsCompleted(topicIds: List<String>)

    @Query("UPDATE syllabus_topics SET isActive = :isActive WHERE topicId = :topicId")
    suspend fun setTopicActive(topicId: String, isActive: Boolean)

    @Query("DELETE FROM syllabus_topics WHERE subjectId = :subjectId")
    suspend fun deleteTopicsBySubject(subjectId: String)

    // Schedule Tasks
    @Query("SELECT * FROM schedule_tasks WHERE userId = :userId ORDER BY dateKey ASC, completed ASC, timeSlot ASC")
    fun observeScheduleTasks(userId: String): Flow<List<ScheduleTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScheduleTask(task: ScheduleTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScheduleTasks(tasks: List<ScheduleTaskEntity>)

    @Query("DELETE FROM schedule_tasks WHERE taskId = :taskId")
    suspend fun deleteScheduleTask(taskId: String)

    @Query("SELECT * FROM schedule_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getScheduleTaskById(taskId: String): ScheduleTaskEntity?

    // Daily Study Logs
    @Query("SELECT * FROM daily_study_logs WHERE userId = :userId ORDER BY dateKey DESC")
    fun observeStudyLogs(userId: String): Flow<List<DailyStudyLogEntity>>

    @Query("SELECT * FROM daily_study_logs WHERE dateKey = :dateKey AND userId = :userId LIMIT 1")
    suspend fun getStudyLog(userId: String, dateKey: String): DailyStudyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyLog(log: DailyStudyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyLogs(logs: List<DailyStudyLogEntity>)

    // Test Attempts
    @Query("SELECT * FROM test_attempts WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeTestAttempts(userId: String): Flow<List<TestAttemptEntity>>

    @Query("SELECT * FROM test_attempts WHERE attemptId = :attemptId LIMIT 1")
    suspend fun getTestAttemptById(attemptId: String): TestAttemptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTestAttempt(attempt: TestAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTestAttempts(attempts: List<TestAttemptEntity>)

    // Doubt History
    @Query("SELECT * FROM doubt_messages WHERE userId = :userId ORDER BY id ASC")
    fun observeDoubtMessages(userId: String): Flow<List<DoubtMessageEntity>>

    @Query("SELECT * FROM doubt_messages WHERE userId = :userId AND conversationId = :conversationId ORDER BY id ASC")
    fun observeDoubtMessagesForConversation(userId: String, conversationId: String): Flow<List<DoubtMessageEntity>>

    @Query("SELECT * FROM doubt_messages WHERE userId = :userId ORDER BY id ASC")
    suspend fun getDoubtMessagesOnce(userId: String): List<DoubtMessageEntity>

    @Query("SELECT * FROM doubt_messages WHERE userId = :userId AND conversationId = :conversationId ORDER BY id ASC")
    suspend fun getDoubtMessagesForConversationOnce(userId: String, conversationId: String): List<DoubtMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoubtMessage(message: DoubtMessageEntity)

    @Query("DELETE FROM doubt_messages WHERE userId = :userId AND id NOT IN (SELECT id FROM doubt_messages WHERE userId = :userId ORDER BY id DESC LIMIT :keepCount)")
    suspend fun trimOldDoubtMessages(userId: String, keepCount: Int = 60)

    @Query("DELETE FROM doubt_messages WHERE userId = :userId AND conversationId = :conversationId")
    suspend fun clearDoubtConversation(userId: String, conversationId: String)

    @Query("DELETE FROM doubt_messages WHERE userId = :userId")
    suspend fun clearDoubtHistory(userId: String)
}
