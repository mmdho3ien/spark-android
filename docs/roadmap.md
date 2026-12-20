# Spark — Atomic Implementation Roadmap (For Antigravity Web)

Execute phases strictly in order. Every task is atomic, self-contained, and includes clear verification criteria. Do not move to the next phase until all tasks in the current phase compile cleanly and meet their acceptance criteria.

---

## Phase 1: Project Foundation & Custom Design System
- [x] **T1.1 — Project & Dependencies Setup**
  - Initialize Kotlin Android project (`minSdk = 26`, `targetSdk = 35`) with Jetpack Compose Foundation, Navigation Compose, Hilt, Coroutines, DataStore, WorkManager, Jetpack Glance, Firebase BOM (`firebase-auth`, `firebase-firestore`), and Credential Manager.
  - Configure `Barlow Condensed` (700/800/900) and `Plus Jakarta Sans` (500/600/700) font resources in `res/font/`.
  - **Done when:** Clean Gradle sync & empty dark `#0B0B14` activity launches edge-to-edge with dark status/nav bars.
- [ ] **T1.2 — Design Tokens & Theme Wrapper (`SparkTheme`)**
  - Implement `SparkColors`, `SparkTypography`, `SparkSpacing`, and `CompositionLocalProvider` matching `docs/DESIGN_SYSTEM.md` (zero orange, strict Midnight Ink palette).
  - **Done when:** All tokens are accessible via `SparkTheme.colors` and `SparkTheme.typography` without relying on Material 3 defaults.
- [ ] **T1.3 — Haptic & Sound Feedback Engine**
  - Build `SparkPreferencesDataStore` (`hapticsEnabled`, `soundEnabled`) and `FeedbackController` (light tactile click, wheel tick, success chime/burst).
  - **Done when:** Triggering feedback respects DataStore toggles safely.
- [ ] **T1.4 — Core Tactile Components**
  - Build `TactileCard` (`Standard` & `Compact` variants with `4dp` bottom lip and `3dp` press physics), `PrimaryPillButton`, `SoftElevatedCard`, `ThickProgressBar`, and `InvertedToggleSwitch`.
  - **Done when:** Preview gallery displays all components with crisp tactile press-down animation and haptic feedback.
- [ ] **T1.5 — Drum Wheel Picker & Minimal Bottom Navigation**
  - Build snap-scrolling `DrumWheelPicker` (scaled/faded neighbors, centered dark pill, tick haptics on snap).
  - Build `MinimalBottomBar` (4 icon-only tabs: `Today`, `Study`, `Projects`, `Progress`; `#0B0B14` background, no text labels, no M3 pill).
  - **Done when:** Wheel picker snaps accurately to integer ranges and bottom bar switches routes cleanly.
- [ ] **T1.6 — Modular Purple Flame Character (`SparkMascot`)**
  - Build standalone `SparkMascot(mood: FlameMood, size: Dp)` using custom Compose Canvas/Vector paths for all 6 states (`MORNING_CALM`, `MIDDAY_FROWN`, `EVENING_ANNOYED`, `NIGHT_CRITICAL`, `SPARK_SECURED`, `BLAZE_ACTIVE`) strictly in the lavender/purple/white spectrum.
  - **Done when:** All 6 mood states render cleanly at multiple sizes and can be swapped later without editing calling screens.

---

## Phase 2: Authentication, Cloud Firestore & Domain Engines
- [ ] **T2.1 — Firebase Auth (One-Tap Google Sign-In)**
  - Implement `GoogleAuthManager` via Credential Manager + `FirebaseAuth`.
  - Build clean dark `AuthScreen` featuring `SparkMascot`, Spark condensed branding, and a single `PrimaryPillButton` ("Continue with Google").
  - **Done when:** User signs in with Google, session persists across restarts, and initial `UserProfileDoc` is provisioned in Firestore.
- [ ] **T2.2 — Offline-First Firestore Setup & Domain Models**
  - Enable Firestore offline persistence with unlimited cache size.
  - Define all Kotlin domain models and Firestore DTO mappers specified in `docs/ARCHITECTURE.md`.
  - **Done when:** Repositories expose reactive `Flow<T>` streams that work offline and sync on reconnect.
- [ ] **T2.3 — Gamification Pure Domain Engines + Unit Tests**
  - Implement `StreakEngine` (`Spark`: 50% + 30m; `Blaze`: 80% with min 3 tasks + 90m; 7-day freeze rewards; cap 3).
  - Implement `RoutineEngine` (0 daily XP, milestone XP at 14/30/60d, shared routine freeze wallet cap 3).
  - Implement `XpRankEngine` (rank ladder, 2x XP booster logic).
  - Implement `WeeklyQuestEngine` (hidden pool, 3 tiers, 1x reroll, chest & freeze-to-booster overflow).
  - Implement `AchievementEngine` (all 8-tier achievements).
  - **Done when:** Unit test suite verifies every edge case (including `< 3` tasks Blaze floor, `3/3` freeze chest overflow, and routine 0 daily XP).
- [ ] **T2.4 — Idempotent Day Rollover Coordinator**
  - Implement `DayRolloverCoordinator` running on app launch/date change using atomic Firestore `WriteBatch` for missed day freeze consumption, routine reset, exam `AWAITING_SCORE` transitions, and Monday quest rotation.
  - **Done when:** Simulating date jumps accurately rolls over streaks, routines, exams, and weekly quests without double-applying changes.

---

## Phase 3: Today Tab & Daily Routines
- [ ] **T3.1 — Daily Routine CRUD & Manager Screen**
  - Build Routine creation/edit sheet (Title, `Morning`/`Day`/`Night` slot, `Check` vs `Counter` mode + target count).
  - **Done when:** User can create, edit, and delete daily routines synced to Firestore.
- [ ] **T3.2 — Today Screen: Hero Header & Routine Strip**
  - Build top stats bar (`XP ⚡`, `Streak`, `Freezes` + Settings trigger).
  - Build `SparkMascot` hero card showing live Spark/Blaze progress bars.
  - Build time-aware Routine Strip showing `Morning`, `Day`, `Night` routines with check/counter interaction and individual `miniStreak` badges (no "days until milestone" indicators).
  - **Done when:** Checking/incrementing routines updates Firestore immediately and awards 0 direct XP (awards milestone XP + celebration only on hitting milestones).
- [ ] **T3.3 — Unified Today To-Do List**
  - Build manual task add bar/modal (Title + S/M/L size optional default S).
  - Render `TactileCard.Compact` rows displaying source color pill (Study/Project/Manual), bidirectional completion sync, and delete/unpin actions.
  - Trigger `StreakEngine` evaluation immediately on every completion.
  - **Done when:** Completing tasks updates Spark/Blaze status in real time and syncs back to source Study/Project items.

---

## Phase 4: Study & School Hub + Focus Timer
- [ ] **T4.1 — Books & Fast Chapter Creation**
  - Build `Study` tab segmented pill switcher (`Exams`, `Homework`, `Books`).
  - Build `AddBookSheet` (Name + 6-color palette picker + `DrumWheelPicker` for chapter count `1..30` → auto-generates `Chapter 1..N`) and optional inline chapter renaming.
  - **Done when:** User creates a 12-chapter book in under 5 seconds and sees all chapters generated.
- [ ] **T4.2 — Homework Tracker with `+ Today` Shortcut**
  - Build sub-5s `AddHomeworkSheet` (Book color pills + Title + `Today`/`Tomorrow`/`Custom` deadline chips).
  - Add one-tap `+ Today` button on each homework card pushing a linked `TodayTaskDoc`.
  - **Done when:** Checking off the homework in `Today` marks it done in `Study -> Homework` and awards XP.
- [ ] **T4.3 — Exam Engine (3-Stage Mastery & Readiness Pulse)**
  - Build `AddExamSheet` (Select Book → multi-select chapter chips → pick Exam Date).
  - Build `ExamDetailScreen` displaying Readiness Pulse badge and chapter cards with interactive 3-stage mastery (`Read`, `Practice`, `Review`).
  - Build stage-selector modal when tapping `+ Today` on an exam chapter (`Read` / `Practice` / `Review`).
  - **Done when:** Completing an exam stage from `Today` automatically fills that exact stage in the Exam Detail view.
- [ ] **T4.4 — Awaiting Score & `1–20` Grade Logger**
  - Add collapsible `Awaiting Score` section in `Study -> Exams` for past exams.
  - Build `LogScoreSheet` featuring `SparkMascot` prompt ("What score did you get?") + `DrumWheelPicker` (`1–20`) + `PrimaryPillButton`.
  - **Done when:** Submitting a score awards tiered bonus XP and moves the exam to archived state.
- [ ] **T4.5 — Full-Screen Study Focus Timer**
  - Build distraction-free `FocusTimerScreen` with `Pomodoro` (duration via `DrumWheelPicker`) and `Stopwatch` toggle, linked to Book/Homework/Exam.
  - Implement screen-off-safe timestamp tracking and `Deep Focus (+25% XP)` detection (leaving app while screen is interactive forfeits bonus only, keeps minutes).
  - Build 5-second post-session log sheet (`Reading`, `Practice`, `Review`, `Homework` + optional 1-line note).
  - **Done when:** Completing a 30m session credits `DailyLogDoc.studyMinutesLogged`, updates Spark/Blaze eligibility, and awards XP.

---

## Phase 5: Work & Projects Hub
- [ ] **T5.1 — Projects List & Creation**
  - Build `Projects` tab with `TactileCard` project cards showing color indicator, optional deadline, `ThickProgressBar`, and task count.
  - Build `AddProjectSheet` (Title, Color, optional Deadline).
  - **Done when:** Creating projects and viewing real-time completion percentages works smoothly.
- [ ] **T5.2 — Project Detail (`S / M / L` Tasks & Project Clear Bonus)**
  - Build `ProjectDetailScreen` with quick-add task input and one-tap `S` / `M` / `L` pill selector.
  - Add `+ Today` shortcut per task with bidirectional completion sync.
  - Implement `Project Clear Bonus (+150 XP)` trigger when the final task is checked off.
  - **Done when:** Closing all tasks in a project awards the bonus XP and updates the project to cleared state.

---

## Phase 6: Progress Hub, Celebrations & Settings
- [ ] **T6.1 — Progress Tab: Rank Header & Weekly Quests**
  - Build glossy hexagonal Rank Badge header + XP bar.
  - Build `WeeklyQuests` section (`Bronze`, `Silver`, `Gold` cards with progress bars), `1x Reroll` action, and `Reward Chest` card (`SurfaceFeatured`).
  - Handle Chest opening animation and `3/3` freeze overflow conversion to `24h 2x XP Booster` banner.
  - **Done when:** Quests track live progress from Study/Projects/Today, reroll works once per week, and chest awards properly.
- [ ] **T6.2 — 8-Tier Achievements Grid & Streak Calendar**
  - Build Achievements list/grid showing all achievements with Level `1–8` visual badges and progress bars.
  - Build Streak Calendar showing `Spark`, `Blaze`, `Frozen`, and missed days alongside Main Freeze (3) and Routine Freeze (3) wallets.
  - **Done when:** Crossing any achievement threshold upgrades its level badge and awards escalating XP.
- [ ] **T6.3 — Celebration Overlays & Settings Screen**
  - Build reusable `CelebrationOverlay` for Rank-Up, Achievement Level-Up, Project Clear, and Weekly Chest.
  - Build `SettingsScreen` matching the reference layout (`Profile`, `Haptic feedback` InvertedToggleSwitch, `Sound effects` InvertedToggleSwitch, `Sign out`).
  - **Done when:** Toggles immediately control app-wide haptics/sound and celebrations fire smoothly without blocking UI state.

---

## Phase 7: Living Home Screen Widget & Polish
- [ ] **T7.1 — Jetpack Glance Living Widget**
  - Build `SparkGlanceWidget` rendering `SparkMascot` mood artwork, current streak count, and subtle status subtitle on `#0B0B14` rounded container.
  - Ensure **zero quick-complete buttons**; tapping anywhere launches `MainActivity` to `Today`.
  - **Done when:** Widget adds cleanly to Android home screen and renders crisp dark UI.
- [ ] **T7.2 — Real-Time Push & Scheduled Anchor Updates**
  - Connect `WidgetStateUpdater` to Today task completion and Study Timer completion for instant widget refresh.
  - Implement `WidgetMoodSchedulerWorker` (`WorkManager`) updating mood states at `12:00`, `17:00`, `21:00`, and `00:00`.
  - **Done when:** Widget automatically shifts through Morning → Midday → Evening → Night urgency states and calms immediately upon hitting `Spark` or `Blaze`.
- [ ] **T7.3 — End-to-End QA & Edge-Case Hardening**
  - Verify offline mode (airplane mode task/timer usage → reconnect Firestore sync).
  - Audit all screens against `docs/DESIGN_SYSTEM.md` (zero Material 3 leakage, zero orange, crisp contrast, smooth 60fps scrolling).
  - **Done when:** Release APK builds cleanly and passes full daily workflow walkthrough.