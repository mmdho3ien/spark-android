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
users/{uid}                           # UserProfileDoc
  ├── displayName, photoUrl
  ├── totalXp: Long
  ├── currentRankLevel: Int
  ├── mainStreakCount: Int
  ├── mainConsecutiveNoFreezeDays: Int
  ├── blazeConsecutiveNoFreezeDays: Int
  ├── mainFreezeCount: Int            # Max 3
  ├── routineFreezeCount: Int         # Max 3 (Shared Routine Wallet)
  ├── routineConsecutiveDays: Int     # Tracks 7-day recharge for routine freeze
  ├── xpBoosterExpiresAt: Timestamp?  # Active 24h 2x XP booster from Chest overflow
  ├── lastEvaluatedDate: String       # "YYYY-MM-DD" for idempotent daily rollover
  │
  ├── daily_logs/{YYYY-MM-DD}         # DailyLogDoc (tracks daily state & streak calendar)
  │     ├── studyMinutesLogged: Int
  │     ├── streakStatus: "NONE" | "SPARK" | "BLAZE" | "FROZEN"
  │     ├── blazeBonusAwarded: Boolean
  │
  ├── today_tasks/{taskId}            # TodayTaskDoc (Unified Today To-Do List)
  │     ├── title: String
  │     ├── dateKey: String           # "YYYY-MM-DD"
  │     ├── isCompleted: Boolean
  │     ├── completedAt: Timestamp?
  │     ├── sourceType: "MANUAL" | "HOMEWORK" | "EXAM_STAGE" | "PROJECT_TASK"
  │     ├── sourceId: String?         # Foreign ref for bidirectional sync
  │     ├── sourceSubMeta: String?    # e.g., "READ" | "PRACTICE" | "REVIEW" for exam chapters
  │     ├── size: "S" | "M" | "L"     # Default "S" for manual/homework
  │     ├── colorHex: String?         # Subject or Project color tag
  │
  ├── books/{bookId}                  # BookDoc
  │     ├── name: String
  │     ├── colorHex: String
  │     ├── chapters: List<{ index: Int, title: String }>
  │
  ├── homeworks/{homeworkId}          # HomeworkDoc
  │     ├── bookId: String
  │     ├── title: String
  │     ├── dueDate: String           # "YYYY-MM-DD"
  │     ├── isCompleted: Boolean
  │
  ├── exams/{examId}                  # ExamDoc
  │     ├── bookId: String
  │     ├── title: String
  │     ├── examDate: String          # "YYYY-MM-DD"
  │     ├── status: "UPCOMING" | "AWAITING_SCORE" | "ARCHIVED"
  │     ├── score: Int?               # 1..20
  │     ├── chapters: List<{ chapterIndex: Int, readDone: Boolean, practiceDone: Boolean, reviewDone: Boolean }>
  │
  ├── study_sessions/{sessionId}      # StudySessionDoc
  │     ├── dateKey: String
  │     ├── bookId: String
  │     ├── linkedEntityId: String?   # Optional examId or homeworkId
  │     ├── mode: "POMODORO" | "STOPWATCH"
  │     ├── durationMinutes: Int
  │     ├── deepFocusEarned: Boolean
  │     ├── tag: "READING" | "PRACTICE" | "REVIEW" | "HOMEWORK"
  │     ├── note: String?
  │     ├── xpEarned: Int
  │
  ├── projects/{projectId}            # ProjectDoc
  │     ├── title: String
  │     ├── colorHex: String
  │     ├── deadline: String?
  │     ├── isCleared: Boolean
  │     └── tasks/{projectTaskId}     # ProjectTaskDoc (Subcollection)
  │           ├── title: String
  │           ├── size: "S" | "M" | "L"
  │           ├── isCompleted: Boolean
  │
  ├── routines/{routineId}            # RoutineDoc
  │     ├── title: String
  │     ├── timeSlot: "MORNING" | "DAY" | "NIGHT"
  │     ├── type: "CHECK" | "COUNTER"
  │     ├── targetCount: Int          # 1 for CHECK, N for COUNTER
  │     ├── currentCountToday: Int
  │     ├── lastCompletedDate: String?
  │     ├── miniStreak: Int
  │     ├── highestMilestoneAwarded: Int # Prevents duplicate 14d/30d XP payouts
  │
  ├── weekly_quests/{YYYY-Www}        # WeeklyQuestCycleDoc
  │     ├── rerollUsed: Boolean
  │     ├── chestClaimed: Boolean
  │     ├── quests: List<{ id, tier: "BRONZE"|"SILVER"|"GOLD", metricType, target, progress, completed, xpReward }>
  │
  └── achievements/{achievementId}    # AchievementProgressDoc
        ├── currentValue: Long
        ├── unlockedLevel: Int        # 0..8
