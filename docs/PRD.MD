# Spark — Product Requirements Document (PRD)

## 1. Product Overview
**Spark** is a personal, online-first, gamified life-management Android application designed to build sustainable daily discipline across three core pillars: **Study & School**, **Work & Projects**, and **Daily Routines**.

- **Target User:** Single-player personal use (online account required for cloud backup and accurate continuity).
- **UI Language:** 100% English.
- **Theme:** Dark-only (Midnight Ink aesthetic).
- **Core Loop (Aha Moment):** Complete real study sessions and manually curated daily tasks to ignite and level up the daily flame (`Spark` → `Blaze`), watch exam mastery bars fill up, earn Rank XP, unlock Weekly Quest chests, and see the home screen Living Widget react in real time.

---

## 2. Information Architecture & MVP Screen Map

The MVP is structured around **4 Primary Tabs**, **Dedicated Full-Screen Views**, and **1 Android Home Screen Widget**.

### Primary Tabs (Bottom Navigation — Icon Only)
1. **Today (Command Center)**
   - **Top Bar:** Profile/Settings drawer trigger (left); Live Stats Cluster (right): `Total XP`, `Current Streak`, `Main Freezes`.
   - **Living Flame Hero Card:** Displays the modular Purple Flame character reacting to today's completion state + dual-threshold progress indicator (`Spark` vs. `Blaze`).
   - **Daily Routines Strip:** Separated from main tasks and grouped dynamically by time of day (`Morning`, `Day`, `Night`).
   - **Unified Today To-Do List:** Manual daily task list combining ad-hoc tasks plus tasks pushed via one-tap `+ Today` shortcuts from Study and Projects.
2. **Study (Academic Hub)**
   - Segmented pill switcher: `Exams`, `Homework`, `Books`.
   - **Books:** Fast book setup (Name + Subject Color + Chapter Count via Drum Wheel Picker → auto-generates `Chapter 1..N`).
   - **Homework:** Sub-5-second creation (Subject Pill + Title + Quick Deadline chips `Today`/`Tomorrow`/`Custom`) + `+ Today` shortcut.
   - **Exams:** Active upcoming exams with readiness pace indicator & 3-stage mastery bars + collapsible `Awaiting Score` section for past exams.
   - Direct trigger to launch the **Focus Timer**.
3. **Projects (Work Hub)**
   - Clean vertical list of active Projects (e.g., Content Creation, Learning) with color tag, optional deadline, and auto-calculated completion progress bar.
   - **Project Detail View:** Flat list of tasks tagged with one-tap size pills (`S`, `M`, `L`) and `+ Today` shortcut.
4. **Progress (Gamification Hub)**
   - **Rank & XP Header:** Glossy hexagonal current Rank badge, total XP, and progress bar to next rank.
   - **Weekly Quests:** 3 tiered quests (`Bronze`, `Silver`, `Gold`), `1x Reroll` button per week, and a `Reward Chest` card unlocked upon completing all 3.
   - **Achievements Grid:** All achievements visible upfront (no secret achievements), each scaling from **Level 1 to Level 8**.
   - **Streak & Freezes Overview:** Streak calendar + Main Freeze Wallet (max 3) + Shared Routine Freeze Wallet (max 3).

### Dedicated Views & Modals
- **Focus Timer (Full-Screen):** Distraction-free study session screen (Pomodoro or Stopwatch) exclusive to Study.
- **Exam Detail & Score Logger:** Chapter-level 3-stage control (`Read`, `Practice`, `Review`) + post-exam `1–20` Drum Wheel Picker for grade logging.
- **Routine Manager:** Add/edit daily routines (Check vs. Counter type, Morning/Day/Night slot).
- **Settings:** Profile, Google Account sign-out, `Haptic feedback` toggle, `Sound effects` toggle.
- **Celebration Overlays:** High-impact Rank-Up, Achievement Level-Up, Project Clear, and Weekly Chest opening animations.

---

## 3. Detailed Feature Mechanics

### 3.1 Study & School
- **Books & Chapters:**
  - Depth is strictly limited to `Book → Chapter` (no nested sub-lessons).
  - Entering chapter count `N` auto-creates `Chapter 1` through `Chapter N`; titles can optionally be renamed later.
- **Exam 3-Stage Mastery Engine:**
  - Each exam links to 1 Book, selected Chapters, and an Exam Date.
  - Every included chapter progresses through **3 distinct stages**:
    1. `Read` (Read & Understand)
    2. `Practice` (Exercises & Tests)
    3. `Review` (Final Mastery Review)
  - **Readiness Pulse:** Calculates `(Remaining Stages) / (Days Left)` to display a clear status badge (`Ahead`, `X stages today`, or `Cram Risk`).
  - **Today Integration:** Tapping `+ Today` on an exam chapter prompts the user to pick which stage (`Read`, `Practice`, or `Review`) to push to Today. Completing that item in `Today` automatically updates the corresponding stage in the Exam.
  - **Grading & Archival:** Once `Current Date > Exam Date`, the exam moves to `Awaiting Score`. Logging a `1–20` score via Drum Wheel Picker awards tiered closure bonus XP and archives the exam:
    - `18–20`: High Bonus (`+120 XP`)
    - `14–17`: Medium Bonus (`+75 XP`)
    - `1–13`: Completion Closure Bonus (`+30 XP`, never punitive)
- **Study Focus Timer (Study-Only):**
  - User switches freely between **Pomodoro** (custom work/break via Drum Wheel Picker) and **Stopwatch** (count-up).
  - Must be linked to a Book, Homework, or Exam Chapter.
  - **Deep Focus Bonus:** Staying inside the app until session completion grants **+25% Bonus XP**. Leaving the app forfeits only the +25% bonus; logged study minutes are never deleted or penalized.
  - **5-Second Session Log:** On stop/completion, user taps one output tag (`Reading`, `Practice`, `Review`, `Homework`) with an optional 1-line note.

### 3.2 Work & Projects
- **Flat Structure:** `Project → Task List` (no Kanban, no nested subtasks).
- **One-Tap Task Sizing:**
  - `S` (Small, <15 min): `+15 XP`
  - `M` (Medium, ~1 hr): `+40 XP`
  - `L` (Large, multi-hr): `+90 XP`
- **No Timer:** Completion is strictly check-based.
- **Today Shortcut:** Tapping `+ Today` pins the task to the `Today` list; completion syncs bidirectionally.
- **Project Clear Bonus:** Closing the final remaining task of a project awards a `+150 XP` bonus and triggers a celebration state.

### 3.3 Daily Routines
- **Frequency:** All routines are strictly `Everyday`.
- **Selectable Modes:**
  - `Check` (binary done/not done)
  - `Counter` (target count per day, e.g., `2/2` brushing teeth, `8/8` glasses of water)
- **Time Buckets:** `Morning`, `Day`, `Night` (displayed cleanly in `Today` without cluttering main tasks).
- **Individual Mini-Streaks:** Each routine tracks its own independent consecutive day count (strictly display the current streak count only — **do not** show "X days left to next milestone" bars or labels).
- **XP Economy Rule:** Daily routine check-offs award **0 direct XP** to prevent XP farming. XP is earned strictly upon hitting consistency milestones (e.g., 14-day, 30-day, 60-day streaks) and unlocking Routine Achievements.
- **Shared Routine Freeze Wallet:** Separate from the main streak freeze wallet. Cap: **3 freezes**. Earns `+1 Routine Freeze` for every 7 days of routine consistency; automatically or manually saves a missed routine without resetting its mini-streak.

---

## 4. Gamification Engine

### 4.1 Dual-Tier Streak System (`Spark` vs. `Blaze`)
| Tier | Daily Qualification Formula | Rewards |
| :--- | :--- | :--- |
| **Spark** (Normal Streak) | `>= 50%` of Today's tasks completed **AND** `>= 30 min` Study Timer logged | Preserves daily streak. **7 consecutive days without freeze = +1 Main Freeze** |
| **Blaze** (High-Tier Streak) | `>= 80%` of Today's tasks completed (minimum floor: **at least 3 tasks in Today**) **AND** `>= 90 min` Study Timer logged | **+50% Bonus Daily XP** & elevated flame state. **7 consecutive Blaze days without freeze = +2 Main Freezes** |

- **Main Streak Freeze Wallet:** Hard cap of **3 freezes**. Automatically protects the main streak if a day is missed and balance `> 0`.
- **Today Task Floor Rule:** If the user has fewer than 3 tasks on their Today list, `Blaze` cannot trigger (prevents `1/1 = 100%` exploitation), though `Spark` still evaluates normally if at least 1 task exists and `>= 50%` is completed.

### 4.2 Rank & XP System
- Single combined linear Rank ladder fueled by all eligible XP sources (Study Timer, Exam Stages & Scores, S/M/L Tasks, Project Clear, Weekly Quests, Achievements, Routine Milestones).
- Escalating XP thresholds per rank (e.g., `Novice` → `Igniter` → `Vanguard` → `Architect` → `Apex`, etc.), each with a dedicated hexagonal badge.

### 4.3 Weekly Quests & Reward Chest
- **Hidden Client-Side Pool:** Every Monday at 00:00 local time, the app randomly draws **3 quests** (`Bronze`, `Silver`, `Gold`) from an internal hardcoded quest pool not browseable by the user.
- **Weekly Reroll:** User gets **1 free reroll per week** to replace any single active quest with another from the same tier.
- **Reward Chest:** Completing all 3 tiers unlocks an interactive Chest awarding **XP or +1 Main Streak Freeze**.
- **Overflow Protection:** If the Main Freeze Wallet is already at `3/3`, any Freeze rolled from the Chest automatically converts into a **24-Hour 2x XP Booster**.

### 4.4 8-Tier Achievements
- All achievements are visible from Day 1 (no hidden/mystery achievements).
- Every achievement progresses from **Level 1 to Level 8**, upgrading its visual frame/badge tier and scaling its XP payout at each level.
- Categories cover: Study Hours, Exam Mastery, High Grades (18+), Tasks Completed, Projects Cleared, Blaze Days, Streak Length, and Routine Consistency.

### 4.5 Living Home Screen Widget
- **Behavioral Purpose:** Pure visual nudge and urgency cue — **no quick-complete buttons** on the widget. Tapping launches Spark directly to `Today`.
- **Progressive Daily Mood States** (while today's `Spark` is incomplete):
  - `05:00 – 11:59` (`Morning`): Calm, bright purple flame.
  - `12:00 – 16:59` (`Midday`): Slightly dimmed, frowning flame.
  - `17:00 – 20:59` (`Evening`): Darker purple, annoyed/urgent flame.
  - `21:00 – 23:59` (`Night / Critical`): Small, shaking, angry flame signaling streak danger.
- **Secured State:** Instantly switches to `Secured (Spark)` or `Supercharged (Blaze)` the moment daily thresholds are met.

---

## 5. Explicit Out of Scope (MVP)
The following features are intentionally excluded from v1.0:
- Fitness / gym workout tracking
- Heavy monthly analytics dashboards & complex charts
- Focus Timer ambient audio / white noise
- School class timetables & note/photo attachments
- Nested subtasks & Kanban boards
- Social features, friends, or leaderboards
- Light Mode
- Paid backend infrastructure / Firebase Cloud Functions
