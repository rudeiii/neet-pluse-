# NeetPulse — Complete Database Architecture (Section 5)

This document defines the **technology-independent logical data model**, its **current physical implementation** (Cloud Firestore + on-device Room cache), and an **equivalent PostgreSQL / Supabase mapping** should the backend ever migrate.

---

## 1. Core Architectural Principles

1. **Unique Student Identity & Strict Isolation**: Every user is identified by an Auth-provider UID (`userId`). Personal records live strictly under `/users/{userId}/...` (Firestore) or enforce `student_id = auth.uid()` RLS policies (PostgreSQL).
2. **Single Dedicated Administrator**: No public admin registration exists. Role and approval changes are restricted server-side to the verified bootstrapped administrator (`siddharth15raj@gmail.com`).
3. **Structured Syllabus Hierarchy with Soft-Archive**: `Subject -> Chapter -> Topic` versions are tracked independently. Archiving a topic sets `isActive = false` rather than deleting it, preserving historical student completion and revision counts.
4. **Separation of Schedules & Study Tracking**: Study plan templates (`studyTemplates`), student-specific tasks (`scheduleTasks`), and study activity tracking (`studyLogs`, `subjectProgress`) are completely decoupled. Modifying student tasks never alters an admin template.
5. **100% Deterministic Progress Calculations**: Task completion, subject/overall syllabus completion, and test scoring (`+4 / -1`) are computed strictly in application code—never via AI—excluding inactive syllabus topics and safely handling zero denominators.
6. **Pre-Submission Answer Key Protection**: For admin-curated tests (`curatedTests/{testId}`), question stems/options contain no answer keys when `answerKeyProtected = true`. Answer keys live in `curatedTests/{testId}/meta/answerKey` and are unlocked by security rules **only** after the student commits `users/{uid}/testSubmissions/{testId}`.
7. **Cost Optimization**: Aggregated daily logs, compact per-subject completion arrays, bounded queries, per-subject syllabus version pointers, non-destructive Room caching (`MIGRATION_2_3`), and zero continuous snapshot listeners minimize reads, writes, and bandwidth.

---

## 2. Technology-Independent Logical Data Model & Physical Mapping

| Logical Entity | Firestore Path (Current Physical) | Room Table (Local Cache) | PostgreSQL Equivalent |
| --- | --- | --- | --- |
| `USERS` + `STUDENT_PROFILES` | `/users/{userId}` | DataStore / ViewModel state | `users`, `student_profiles` |
| `ADMIN_CONFIG` | `/admins/{adminUid}` | Verified server-side | `admin_config` |
| `SYLLABUS_VERSIONS` | `/syllabusMeta/version` | `SyncPreferences` (per-subject versions) | `syllabus_versions` |
| `SUBJECTS` / `CHAPTERS` / `TOPICS` | `/syllabusCatalog/{subjectId}` (`physics`, `chemistry`, `biology`) | `syllabus_topics` (with `isActive`) | `subjects`, `chapters`, `topics` |
| `STUDY_PLAN_TEMPLATES` | `/studyTemplates/{templateId}` | Bundled fallback + fetched list | `study_plan_templates` |
| `STUDENT_STUDY_PLANS` + `STUDY_TASKS` | `/users/{userId}/scheduleTasks/{taskId}` | `schedule_tasks` | `student_study_plans`, `study_tasks` |
| `TOPIC_COMPLETION_RECORDS` | `/users/{userId}/subjectProgress/{subjectId}` | `syllabus_topics.completed` | `topic_completion_records` (UNIQUE `student_id, topic_id`) |
| `STUDY_ACTIVITY_RECORDS` + `DAILY_PROGRESS_SUMMARIES` | `/users/{userId}/studyLogs/{dateKey}` | `daily_study_logs` | `study_activity_records`, `daily_progress_summaries` |
| `TEST_CATEGORIES` / `TESTS` / `TEST_QUESTIONS` / `TEST_OPTIONS` | `/curatedTests/{testId}` + `/curatedTests/{testId}/meta/answerKey` | In-memory active session | `test_categories`, `tests`, `test_questions`, `test_options` |
| `TEST_RESPONSES` | `/users/{userId}/testSubmissions/{testId}` | `test_attempts.selectedAnswersJson` | `test_responses` |
| `TEST_ATTEMPTS` + `TEST_RESULTS` | `/users/{userId}/testAttempts/{attemptId}` | `test_attempts` (with `source`) | `test_attempts`, `test_results` |
| `AI_USAGE_RECORDS` | Daily counters in `/users/{userId}/studyLogs/{dateKey}` (`aiDoubtCount`, `aiTestCount`) | `daily_study_logs` + in-memory `UsageMonitor` | `ai_usage_records` |
| `AI_CONVERSATION_METADATA` | Not stored in cloud (avoids unnecessary writes/storage) | `doubt_messages` (capped at last 50 locally) | `ai_conversation_metadata` (optional) |
| `APP_CONFIG` | `/appConfig/settings` | `SyncPreferences` cached config | `app_config` |
| `ADMIN_AUDIT_LOGS` | `/adminLogs/{logId}` (append-only, immutable) | Loaded on-demand by Admin Console | `admin_audit_logs` |

---

## 3. PostgreSQL / Supabase Reference DDL (Migration-Ready)

```sql
CREATE TABLE users (
    user_id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    role TEXT NOT NULL CHECK (role IN ('student', 'admin')),
    account_status TEXT NOT NULL CHECK (account_status IN ('pending', 'approved', 'rejected', 'suspended')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_login_at TIMESTAMPTZ
);

CREATE TABLE subjects (
    subject_id TEXT PRIMARY KEY,
    subject_name TEXT NOT NULL,
    display_order INT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE chapters (
    chapter_id TEXT PRIMARY KEY,
    subject_id TEXT NOT NULL REFERENCES subjects(subject_id),
    chapter_name TEXT NOT NULL,
    display_order INT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE topics (
    topic_id TEXT PRIMARY KEY,
    chapter_id TEXT NOT NULL REFERENCES chapters(chapter_id),
    topic_name TEXT NOT NULL,
    display_order INT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE topic_completion_records (
    completion_id TEXT PRIMARY KEY,
    student_id TEXT NOT NULL REFERENCES users(user_id),
    topic_id TEXT NOT NULL REFERENCES topics(topic_id),
    completion_status TEXT NOT NULL CHECK (completion_status IN ('Not Started', 'In Progress', 'Completed')),
    completed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, topic_id)
);

CREATE TABLE study_tasks (
    task_id TEXT PRIMARY KEY,
    student_id TEXT NOT NULL REFERENCES users(user_id),
    subject_id TEXT NOT NULL,
    task_title TEXT NOT NULL,
    scheduled_date DATE NOT NULL,
    duration_minutes INT NOT NULL CHECK (duration_minutes BETWEEN 5 AND 600),
    priority TEXT NOT NULL CHECK (priority IN ('High', 'Medium', 'Low')),
    task_status TEXT NOT NULL CHECK (task_status IN ('Pending', 'In Progress', 'Completed', 'Skipped')),
    assigned_by_admin BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE test_results (
    result_id TEXT PRIMARY KEY,
    attempt_id TEXT NOT NULL UNIQUE,
    student_id TEXT NOT NULL REFERENCES users(user_id),
    total_questions INT NOT NULL CHECK (total_questions >= 1),
    attempted_questions INT NOT NULL CHECK (attempted_questions >= 0),
    correct_answers INT NOT NULL CHECK (correct_answers >= 0),
    incorrect_answers INT NOT NULL CHECK (incorrect_answers >= 0),
    unanswered_questions INT NOT NULL CHECK (unanswered_questions >= 0),
    total_score INT NOT NULL,
    maximum_score INT NOT NULL CHECK (maximum_score >= 1),
    percentage INT NOT NULL CHECK (percentage BETWEEN 0 AND 100),
    source TEXT NOT NULL CHECK (source IN ('AI_GENERATED', 'CURATED_OFFICIAL')),
    evaluated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (correct_answers + incorrect_answers <= total_questions)
);

CREATE TABLE admin_audit_logs (
    log_id TEXT PRIMARY KEY,
    admin_user_id TEXT NOT NULL REFERENCES users(user_id),
    action_type TEXT NOT NULL,
    affected_record_type TEXT NOT NULL,
    affected_record_id TEXT NOT NULL,
    action_summary TEXT NOT NULL,
    action_timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

---

## 4. Indexing Strategy (`firestore.indexes.json`)

Only query-driven composite indexes are declared to avoid unnecessary write costs:
- `users`: `(approvalStatus ASC, displayName ASC)` — Admin approval queue.
- `curatedTests`: `(published ASC, createdAt DESC)` — Approved student live mock test catalog.
- `curatedTests`: `(subject ASC, published ASC)` — Subject-filtered mock tests.
- `scheduleTasks`: `(dateKey ASC, completed ASC)` — Student daily planner & pending task filter.
- `testAttempts`: `(subject ASC, createdAt DESC)` — Subject-filtered test history.

---

## 5. Security, Retention, Backup & Recovery

- **Zero-Trust Security Rules (`firestore.rules`)**: Global default-deny; `approvalStatus == 'approved'` required server-side for all student curriculum and personal records; pre-submission answer-key locking on `curatedTests/{testId}/meta/answerKey`; append-only `adminLogs` and immutable `testAttempts`; verified `email_verified == true` single-admin gate.
- **Data Retention**:
  - Account suspension sets `approvalStatus = 'suspended'` without deleting student history.
  - Syllabus archival sets `isActive = false` without wiping student completion or revision records.
  - Local AI doubt chat history is capped at the 50 most recent messages per student to bound storage.
  - Audit logs (`adminLogs`) cannot be modified or deleted by any client role.
  - Room local database upgrades use explicit `Migration(2, 3)` (`fallbackToDestructiveMigration` removed) so offline academic data survives app updates.
- **Backup & Recovery**:
  - Enable scheduled Cloud Firestore Point-in-Time Recovery (PITR) / daily exports to a restricted Cloud Storage bucket in production.
  - Never expose backup buckets or secrets in client builds; verify restoration periodically into a staging database ID before promoting.
