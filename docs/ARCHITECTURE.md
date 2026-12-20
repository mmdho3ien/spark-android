# Spark — Android Technical Architecture

## 1. Tech Stack & Core Decisions
- **Language:** Kotlin 2.x (Coroutines, StateFlow, Kotlinx Serialization)
- **UI Framework:** Jetpack Compose (`androidx.compose.foundation`, `androidx.compose.animation`, `androidx.compose.ui`) — **Custom Spark Design System**, avoiding Material 3 stock chrome.
- **Home Screen Widget:** Jetpack Glance (`androidx.glance:glance-appwidget`) + `WorkManager`.
- **Dependency Injection:** Hilt (`dagger.hilt.android`).
- **Navigation:** Navigation Compose with type-safe Kotlin `@Serializable` routes.
- **Authentication:** Firebase Authentication with **Google Sign-In** (via Android Credential Manager API — zero email/password forms).
- **Cloud & Offline Database:** **Cloud Firestore** with native **Offline Persistence** enabled (Single Source of Truth). No Room database in MVP to eliminate dual-DB sync bugs.
- **Local Preferences & Widget Cache:** Jetpack `DataStore` (Preferences) for instant settings reads (haptics, sound) and synchronous widget snapshot state.
- **Backend Tier:** 100% compatible with **Firebase Spark (Free) Plan** — zero Cloud Functions required. All gamification, streak rollover, and weekly quest logic runs deterministically in the domain layer.

---

## 2. Architecture Pattern & Module/Package Layout
Single-module Clean Architecture with strict **MVI / Unidirectional Data Flow (UDF)** per feature.

```text
com.spark.app
├── core/
│   ├── designsystem/         # Color tokens, Typography, TactileCard, PrimaryPillButton, DrumWheelPicker, SparkMascot
│   ├── feedback/             # HapticController & SoundEffectPlayer (bound to DataStore toggles)
│   ├── time/                 # ClockProvider & LocalDate boundary utilities (00:00 rollover, Monday quest reset)
│   └── util/                 # Result wrappers, extensions
├── data/
│   ├── auth/                 # GoogleAuthManager (Credential Manager + FirebaseAuth)
│   ├── local/                # SparkPreferencesDataStore (haptics, sound, widget snapshot cache)
│   ├── remote/               # Firestore data sources & DTO mappers
│   └── repository/           # Concrete repository implementations (Flow-based Firestore listeners)
├── domain/
│   ├── model/                # Pure Kotlin domain entities (Task, Book, Exam, Project, Routine, UserProfile, Quest, Achievement)
│   ├── engine/               # Pure business logic engines (100% unit-testable, zero Android dependencies)
│   │   ├── StreakEngine.kt           # Evaluates Spark/Blaze, day rollover, freeze consumption & 7-day rewards
│   │   ├── RoutineEngine.kt          # Evaluates daily routine rollover, mini-streaks, shared freeze wallet & milestones
│   │   ├── XpRankEngine.kt           # Calculates XP awards, 2x booster multiplier, Rank thresholds
│   │   ├── WeeklyQuestEngine.kt      # Hidden quest pool, Monday seed/draw, 1x reroll, chest reward & overflow protection
│   │   └── AchievementEngine.kt      # Evaluates all 8-tier achievements & triggers level-up events
│   └── repository/           # Repository interfaces
├── feature/
│   ├── auth/                 # One-tap Google Sign-In screen
│   ├── today/                # Today screen, Routine strip, Unified To-Do list
│   ├── study/                # Books, Homework, Exam Engine, Exam Detail, Score Logger, Focus Timer
│   ├── projects/             # Projects list & Project Detail (S/M/L tasks)
│   ├── progress/             # Rank header, Weekly Quests, Chest modal, 8-Tier Achievements, Streak calendar
│   └── settings/             # Profile, Haptic/Sound switches, Sign Out
├── widget/
│   ├── SparkGlanceWidget.kt          # Living Purple Flame widget UI (no quick-complete actions)
│   ├── SparkWidgetReceiver.kt        # GlanceAppWidgetReceiver
│   ├── WidgetStateUpdater.kt         # Pushes instant updates from app changes to DataStore + Glance
│   └── WidgetMoodSchedulerWorker.kt  # WorkManager worker scheduled for 12:00, 17:00, 21:00, 00:00 anchors
└── navigation/
    ├── SparkNavHost.kt
    └── SparkRoutes.kt
```

---

## 3. Cloud Firestore Schema & Offline Persistence Strategy

### 3.1 Offline-First Persistence Strategy
- **Single Source of Truth:** Cloud Firestore serves as the sole persistence layer for user data (no local Room mirror in MVP, avoiding dual-database conflict bugs).
- **Unlimited Persistent Local Cache:** The `@Singleton FirebaseFirestore` instance is configured with `PersistentCacheSettings` and `FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED`. Every read is served immediately from local disk when offline, and every write is applied optimistically to the local cache and queued for automatic background sync upon reconnect.
- **Reactive Streams:** All repositories expose cold `Flow<T>` streams built on Firestore snapshot listeners via `callbackFlow` (`awaitClose { registration.remove() }`). Listeners emit immediately from local cache and update seamlessly when remote changes arrive.
- **Date & Enum Representation:**
  - Calendar dates are stored as ISO-8601 strings (`"YYYY-MM-DD"`) rather than timestamps so local-day boundaries (`00:00` rollover, Monday quest reset) are timezone-safe and lexicographically sortable.
  - Enums are stored as uppercase string names (`"SPARK"`, `"MORNING"`, `"READ"`) with defensive fallback parsing in pure DTO mappers.
- **Atomic Rollovers:** Multi-document state transitions (such as midnight rollover freeze consumption, routine resets, and exam `AWAITING_SCORE` updates) execute inside idempotent Firestore `WriteBatch` operations guarded by `users/{uid}.lastRolloverDate`.

### 3.2 Collection & Document Schema
All user data is strictly scoped under `users/{uid}` to support single-player personal accounts and clean Firestore security rules (`request.auth.uid == uid`).

```text
users/{uid}                             # UserProfileDto
  ├── displayName: String
  ├── photoUrl: String?
  ├── xp: Long                          # Total combined Rank XP
  ├── rank: Int                         # Current Rank level (1-based)
  ├── currentStreak: Int
  ├── longestStreak: Int
  ├── mainFreezes: Int                  # Main Streak Freeze wallet (max 3)
  ├── routineFreezes: Int               # Shared Routine Freeze wallet (max 3)
  ├── consecutiveSparkDays: Int         # No-freeze Spark days (7 -> +1 Main Freeze)
  ├── consecutiveBlazeDays: Int         # No-freeze Blaze days (7 -> +2 Main Freezes)
  ├── consecutiveRoutineDays: Int       # Routine consistency days (7 -> +1 Routine Freeze)
  ├── xpBoosterExpiresAtEpochMs: Long?  # Active 24h 2x XP booster (Chest overflow)
  ├── lastRolloverDate: String?         # "YYYY-MM-DD" for idempotent daily rollover
  │
  ├── dailyLogs/{YYYY-MM-DD}            # DailyLogDto (daily streak & calendar history)
  │     ├── date: String                # "YYYY-MM-DD"
  │     ├── studyMinutesLogged: Int
  │     ├── tasksTotal: Int
  │     ├── tasksCompleted: Int
  │     ├── streakState: String         # "NONE" | "SPARK" | "BLAZE" | "FROZEN"
  │     └── blazeBonusAwarded: Boolean
  │
  ├── todayTasks/{taskId}               # TodayTaskDto (Unified Today To-Do List)
  │     ├── title: String
  │     ├── size: String                # "S" | "M" | "L" (default "S")
  │     ├── isCompleted: Boolean
  │     ├── sourceType: String          # "MANUAL" | "HOMEWORK" | "EXAM_STAGE" | "PROJECT_TASK"
  │     ├── sourceId: String?           # Foreign ref for bidirectional sync
  │     ├── examStage: String?          # "READ" | "PRACTICE" | "REVIEW" (for EXAM_STAGE)
  │     ├── colorKey: String?           # Optional subject or project color tag
  │     └── createdDate: String         # "YYYY-MM-DD"
  │
  ├── routines/{routineId}              # RoutineDto (Everyday habits)
  │     ├── title: String
  │     ├── slot: String                # "MORNING" | "DAY" | "NIGHT"
  │     ├── mode: String                # "CHECK" | "COUNTER"
  │     ├── targetCount: Int            # 1 for CHECK, N for COUNTER
  │     ├── currentCount: Int
  │     ├── isCompletedToday: Boolean
  │     ├── miniStreak: Int
  │     ├── lastCompletedDate: String?  # "YYYY-MM-DD"
  │     └── highestMilestoneAwarded: Int # Prevents duplicate 14d/30d/60d XP payouts
  │
  ├── books/{bookId}                    # BookDto (Book -> Chapter, flat 2-level hierarchy)
  │     ├── name: String
  │     ├── colorKey: String
  │     └── chapters: List<ChapterDto>  # [{ index: Int, title: String }]
  │
  ├── homework/{homeworkId}             # HomeworkDto
  │     ├── bookId: String
  │     ├── title: String
  │     ├── dueDate: String             # "YYYY-MM-DD"
  │     ├── isCompleted: Boolean
  │     └── linkedTodayTaskId: String?  # Ref when pushed via "+ Today"
  │
  ├── exams/{examId}                    # ExamDto (3-stage chapter mastery)
  │     ├── bookId: String
  │     ├── title: String
  │     ├── examDate: String            # "YYYY-MM-DD"
  │     ├── status: String              # "UPCOMING" | "AWAITING_SCORE" | "ARCHIVED"
  │     ├── score: Int?                 # 1..20 (logged via Drum Wheel Picker)
  │     └── chapters: List<ExamChapterProgressDto>
  │           # [{ chapterIndex: Int, read: Boolean, practice: Boolean, review: Boolean }]
  │
  ├── projects/{projectId}              # ProjectDto (Flat Project -> Task list)
  │     ├── title: String
  │     ├── colorKey: String
  │     ├── deadline: String?           # Optional "YYYY-MM-DD"
  │     ├── isCleared: Boolean          # True once final task closes (+150 XP bonus)
  │     └── tasks: List<ProjectTaskDto>
  │           # [{ id: String, title: String, size: "S"|"M"|"L", isCompleted: Boolean, linkedTodayTaskId: String? }]
  │
  ├── weeklyQuests/{YYYY-MM-DD}         # WeeklyQuestCycleDto (keyed by Monday weekStartDate)
  │     ├── weekStartDate: String       # Monday "YYYY-MM-DD"
  │     ├── isChestUnlocked: Boolean
  │     ├── isChestClaimed: Boolean
  │     ├── rerollUsed: Boolean         # 1 free reroll per week
  │     └── quests: List<WeeklyQuestDto>
  │           # [{ id: String, weekStartDate: String, tier: "BRONZE"|"SILVER"|"GOLD",
  │           #    type: String, target: Int, progress: Int, isCompleted: Boolean, isRerolled: Boolean }]
  │
  ├── achievements/{achievementId}      # AchievementDto (All 8-tier achievements visible Day 1)
  │     ├── category: String            # STUDY_HOURS | EXAM_MASTERY | HIGH_GRADES | TASKS_COMPLETED |
  │     │                               # PROJECTS_CLEARED | BLAZE_DAYS | STREAK_LENGTH | ROUTINE_CONSISTENCY
  │     ├── currentLevel: Int           # 0..8 (8 unlockable visual/XP tiers: 1..8)
  │     └── currentProgress: Long
  │
  └── studySessions/{sessionId}         # StudySessionDto (Study Focus Timer logs)
        ├── date: String                # "YYYY-MM-DD"
        ├── bookId: String
        ├── linkedEntityId: String?     # Optional examId or homeworkId
        ├── mode: String                # "POMODORO" | "STOPWATCH"
        ├── durationMinutes: Int
        ├── deepFocusEarned: Boolean    # True if user stayed in-app (+25% XP bonus)
        ├── tag: String                 # "READING" | "PRACTICE" | "REVIEW" | "HOMEWORK"
        ├── note: String?
        └── xpEarned: Int
```

### 3.3 Security & Indexing Notes
- **User Isolation:** All queries operate strictly on subcollections under `users/{uid}`, requiring no cross-user composite indexes.
- **Embedded Lists vs. Subcollections:** `Book.chapters`, `Exam.chapters`, `Project.tasks`, and `WeeklyQuestCycle.quests` are stored as bounded embedded arrays inside their parent documents. This guarantees single-listener real-time updates, eliminates N+1 subcollection subscriptions, and keeps parent-level transitions (e.g., `Project.isCleared`, `WeeklyChestState.isUnlocked`) atomic offline.

