# NeetPulse — Project & Production Documentation

## 1. Overview
**NeetPulse** (`com.aistudio.neetpulse.krtmwx`) is a production Android application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Firebase Authentication (Google Sign-In via Credential Manager), Cloud Firestore, Firebase App Check, and Firebase AI Logic. It uses a unified **Dark Navy + Full Glassmorphism** design across every screen and strictly isolates AI to two approved modules: the **AI Doubt Solver** and **AI-powered Test Features** (MCQ drafting/generation, post-test per-question explanations, and weak-topic revision tips).

## 2. Final Product Decisions Preserved
- **Platform:** Android (`minSdk 24`, `targetSdk 37`, adaptive phone/tablet navigation).
- **Single Authorized Admin:** `siddharth15raj@gmail.com` (server-enforced in `firestore.rules` using verified email token + `/admins/{uid}` document). No public admin signup exists.
- **Student Approval Gate:** Students register with no invite/referral code and start in `pending` status until explicitly approved by the administrator. `pending`, `rejected`, and `suspended` accounts are blocked in both UI and Firestore security rules.
- **AI Scope Boundary:** AI is never used for creating/modifying study schedules, study tracking, progress math, official test scoring (`+4/-1` deterministic backend logic), or account management.
- **Student Privacy & Isolation:** All student subcollections (`subjectProgress`, `scheduleTasks`, `studyLogs`, `testSubmissions`, `testAttempts`) are strictly isolated per UID. Admin AI monitoring records metadata only (counts, tokens, estimated cost, model routing, error category) — never private prompt text.

## 3. Architecture & Technology Stack
- **UI Layer:** Jetpack Compose + centralized Dark Navy Glassmorphism theme (`Theme.kt`, `GlassComponents.kt`, `FormattedAcademicText.kt`). Adaptive `GlassBottomNavigationBar` on compact screens and `GlassNavigationRail` on expanded screens (`>= 720dp`).
- **State Layer:** Lifecycle-aware `ViewModel` + `StateFlow` (`StudyViewModel`, `AiViewModel`) keyed per authenticated UID (`key(uid)`).
- **Local Cache & Offline Mode:** Room database (`NeetDatabase` v4 with `MIGRATION_3_4`) for syllabus catalog, schedule tasks, study logs, test attempts, and conversation-scoped doubt history; `SyncPreferences` DataStore for syllabus versions, pending offline sync queues, cached `appConfig`, onboarding flag, notification preferences, and AI telemetry.
- **Cloud Backend:** Named Cloud Firestore database (`ai-studio-android-neetpuls-d2631aa7-cfcb-4ccf-b550-cd0b682bbcd5`), Google Sign-In via Jetpack `CredentialManager`, and Firebase AI Logic (`Firebase.ai` + App Check).
- **Model Routing (Cost-Optimized):**
  - `gemini-4-hydrogen` (`ThinkingLevel.LOW`) for standard/detailed/multimodal doubts and MCQ generation, with automatic failover to `gemini-3.5-flash-lite`.
  - `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) directly for concise doubts, weak-topic revision tips, and per-question post-test explanations.

## 4. Database Structure & Security Rules (`firestore.rules`)
- **Global Default Deny:** All paths denied unless explicitly matched.
- **`/admins/{adminUid}`:** Bootstrapped admin registry.
- **`/users/{userId}`:** Student profile (`role`, `approvalStatus`, `targetYear`, `dailyGoalMinutes`, timestamps). Self-role escalation and self-approval are blocked server-side.
  - `/subjectProgress/{subjectId}` (`physics`, `chemistry`, `biology`)
  - `/scheduleTasks/{taskId}` (admin-assigned tasks protected from forging `assignedByAdmin: true` by students)
  - `/studyLogs/{dateKey}` (`yyyy-MM-dd`)
  - `/testSubmissions/{testId}` (unlocks protected curated answer key only after submission)
  - `/testAttempts/{attemptId}` (immutable after create; `allow update: if false`)
- **`/syllabusMeta/{metaId}` & `/syllabusCatalog/{subjectId}`:** Versioned curriculum read by approved users, written only by admin.
- **`/studyTemplates/{templateId}`:** Admin-managed schedule templates.
- **`/curatedTests/{testId}` & `/meta/answerKey`:** Answer key hidden from students until `/users/{uid}/testSubmissions/{testId}` exists.
- **`/appConfig/{configId}`:** AI quotas (`maxDailyAiDoubts`, `maxDailyAiTests`, `maxAiRequestChars`, `maxAiResponseTokens`), feature flags, `maintenanceMode`, `announcementBanner`, and `minimumSupportedVersion`.
- **`/adminLogs/{logId}`:** Append-only immutable audit log (`allow update, delete: if false`).
- **`/notifications/{notifId}`:** Scoped broadcasts (`all` or `selected` UIDs).
- **Composite Indexes:** Configured in `firestore.indexes.json` for `users`, `curatedTests`, `scheduleTasks`, `testAttempts`, and `notifications`.

## 5. Key App Flows & Screens
- **Lifecycle Gates:** Branded splash loader -> skippable 3-slide first-launch onboarding -> Auth suite (Welcome, Student Login, Student Signup, Admin Login, Password Recovery, Auth Error) -> Approval Status Gates (`Pending`, `Rejected`, `Suspended`) -> `ForceUpdateScreen` (when below `minimumSupportedVersion`, bypassed by Admin) -> `MaintenanceModeScreen` (when `maintenanceMode` is ON, bypassed by Admin).
- **Student Panel:** Home Dashboard (focus timer, daily overview, quick actions), Syllabus Tracker (Physics/Chemistry/Biology with revision count & search), Editable Study Plan (templates + custom tasks), Study Tracking sub-screen, AI Doubt Solver sub-screen (depth chips, image attachment via zero-permission Photo Picker, conversation isolation, formatted scientific output, retry on error), Tests (curated + AI practice tests, `+4/-1` deterministic scoring, mark-for-review, per-question AI explanation & weak-topic tips), Notifications inbox, Global Search, and Profile & Settings (profile edits, notification prefs, cloud sync, JSON data export backup, privacy summary, version info, sign out).
- **Admin Panel:** Overview KPIs, Student Management (search/filter/pagination, approve/reject/suspend, single & bulk task assignment, monitoring snapshots), Syllabus Management (add/edit/archive/reorder/publish versioned catalog), Study Templates, Curated Tests (builder with AI draft + duplicate/ambiguity review flags), Notifications Composer, System Settings (quotas, prompt/token caps, feature toggles, announcement banner, maintenance mode, minimum supported version, immutable audit logs, snapshot export), and AI Usage Dashboard (metadata-only volume, success rate, tokens, estimated cost, model split, 7-day trend).

## 6. Build, Security & Release Configuration
- **Application ID:** `com.aistudio.neetpulse.krtmwx`
- **Version:** `versionCode = 1`, `versionName = "1.0"` (in `app/build.gradle.kts`).
- **Permissions:** Only `INTERNET` and `ACCESS_NETWORK_STATE` (zero storage/camera/location permissions; images use Android Photo Picker and backups use `Intent.ACTION_SEND`).
- **Auto Backup & Data Extraction:** `backup_rules.xml` and `data_extraction_rules.xml` exclude Firebase auth caches, App Check debug tokens, and stale Room DB snapshots.
- **ProGuard / R8:** `proguard-rules.pro` keeps Firestore DTOs (`@Keep` / `com.example.data.model.**`), Room entities/DAOs, Firebase, and Credential Manager classes ready for release minification (`isMinifyEnabled = true` when preparing Play Store production bundles).
- **Secrets Policy:** Zero hardcoded API keys in source or APK. Gemini runs via Firebase AI Logic with App Check. If adding any third-party key in the future, configure it in AI Studio Secrets / `.env` (never `local.properties`).

### Build Commands
- Debug build & compile check: `./gradlew :app:compileDebugKotlin`
- Pure JVM unit tests: `./gradlew :app:testDebugUnitTest --tests "com.example.StudyLogicUnitTest" --tests "com.example.ExampleUnitTest"`
- Release APK: `./gradlew :app:assembleRelease` (requires `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` env vars)
- Release AAB (Play Store): `./gradlew :app:bundleRelease` (requires upload keystore env vars)

## 7. Backup, Recovery & Maintenance Procedures
- **Student Backup:** Students can export a portable, credential-free JSON backup (`neetpulse_student_backup_v1`) anytime from **Profile & Settings → Export Data**.
- **Admin Snapshot:** Admins can export a system status summary from **Admin → Settings → Export Backup Summary**.
- **Cloud Backup:** Configure scheduled Firestore exports in the Google Cloud / Firebase Console for disaster recovery.
- **Maintenance Mode & Updates:** Toggle **Maintenance Mode** or raise **Min Supported App Version** from **Admin → Settings**; verified admin accounts bypass both gates so recovery is always possible.

## 8. Manual Owner Actions Required Before Play Store Launch
1. **Release Signing Keystore:** Provision an upload keystore (`my-upload-key.jks`) and supply `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in CI/release environment.
2. **Firebase App Check (Production):** Confirm Play Integrity / reCAPTCHA Enterprise registration in Firebase Console matches the production package name and release SHA-256 fingerprint.
3. **Google Sign-In SHA-256:** Register the Play App Signing SHA-1 and SHA-256 certificates in Firebase Console so Google Sign-In works on Play Store builds.
4. **Firestore Indexes & Backup:** Deploy `firestore.indexes.json` via Firebase Console/CLI and enable scheduled automated Firestore backups.
5. **Play Store Listing & Privacy Policy URL:** Host a public Privacy Policy URL matching the in-app **Privacy & Data Summary** disclosure, complete the Play Console Data Safety form, and test the signed release AAB on a physical Android device before publishing.
6. **Optional Email/Password Auth:** If direct email/password login is ever desired alongside Google Sign-In, enable it manually in the Firebase Console (intentionally omitted by default in favor of Google Sign-In via Credential Manager).
