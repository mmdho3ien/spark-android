# Spark — Design System Specification

## 1. Visual Philosophy & Anti-Material 3 Rules
Spark strictly rejects default Material 3 aesthetics (no M3 tonal surfaces, no pill-highlighted bottom nav bars, no generic rounded FABs, no soft drop shadows, no washed-out dark grey `#121212`).

Spark's visual identity is built on **Midnight Ink Dark-Only Contrast**, **Physical 3D Tactile Depth**, **Bold Condensed Display Typography**, and **Expressive Minimalist Character Presence**.

### Hard Rules
1. **Dark-Only MVP:** All screens render exclusively on the Midnight Ink dark canvas (`#0B0B14`).
2. **Zero Orange Policy:** Orange/coral tones are completely removed from the streak and brand system. The primary brand and flame color is **Lavender Purple (`#9C7CFF`)**.
3. **Custom Compose Foundation Primitives:** All interactive cards, buttons, toggles, nav bars, and pickers are custom-built on `androidx.compose.foundation` rather than Material 3 stock components.
4. **Physical Tactility:** Depth is communicated exclusively through solid hard-edge bottom lips (`3.5dp–4dp`), never blurry Gaussian shadows.

---

## 2. Color Tokens

### Core Surfaces & Borders
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `BgCanvas` | `#0B0B14` | Primary app background & bottom navigation bar |
| `SurfaceTactile` | `#0E0F1C` | Inner fill of 3D tactile outlined cards |
| `SurfaceElevated` | `#1B1C2B` | Solid borderless cards (character speech bubbles, checklist boxes, chips, inactive wheel slot) |
| `SurfaceFeatured` | `#211B47` | Highlighted reward banners (Weekly Chest, 2x XP Booster active state) |
| `BorderTactile` | `#25273B` | `1.5dp` side/top stroke & `3.5–4dp` 3D bottom lip of `TactileCard` |
| `BorderSubtle` | `#1E2030` | Dividers and inactive list outlines |
| `TrackBg` | `#232436` | Progress bar tracks and drum wheel center pill highlight |

### Brand, Actions & Semantics
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `AccentPrimary` | `#9C7CFF` | Primary brand lavender: Purple Flame base, progress fills, radio rings, active badges, Blaze highlights |
| `AccentPrimaryGlow` | `#C4B0FF` | Lighter lavender highlight for Flame core / Blaze aura & pressed borders |
| `AccentPrimaryDark` | `#6F4CE0` | 3D shadow lip or deep purple flame warning state |
| `CtaPrimaryBg` | `#F5F6FA` | High-contrast white primary pill button fill |
| `CtaPrimaryLip` | `#C6C9D8` | `4dp` 3D bottom lip of primary white pill button |
| `CtaPrimaryText` | `#0B0B14` | Primary pill button label & icon color |
| `SemanticXp` | `#5EA4FF` | Electric blue strictly for XP numbers, lightning icon, and rank promotion accents |
| `SemanticMastery` | `#2CE59B` | Emerald green for chapter mastery (Stage 3), completed checks, and Rank badge accents |
| `SemanticDanger` | `#FF5C7A` | Critical alert text (Cram Risk / Night Streak Warning text only — never used as primary brand accent) |

### Text Hierarchy
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `TextPrimary` | `#F5F6FA` | Headlines, card titles, primary numbers |
| `TextSecondary` | `#9B9EB5` | Subtitles, metadata, timestamps, section headers |
| `TextMuted` | `#5D6078` | Inactive states, placeholders, disabled nav icons (`#4A4D63`) |

### Subject & Project Palette (Pastel-Vivid)
Used exclusively for Book pills, Subject tags, and Project color markers:
- `SubjectBlue`: `#73B3FF`
- `SubjectPink`: `#FFA8D5`
- `SubjectMint`: `#6FE3B0`
- `SubjectYellow`: `#FFD166`
- `SubjectPurple`: `#A78BFA`
- `SubjectPeach`: `#FF9E7D`

---

## 3. Dual Typography System

Spark pairs a **high-impact condensed display typeface** with a **clean neo-grotesk UI typeface**.

- **Display Font (`FontDisplay`):** `Barlow Condensed` (Weights: `Bold 700`, `ExtraBold 800`, `Black 900`). Tight tracking (`-0.02em`).
- **UI Body Font (`FontUi`):** `Plus Jakarta Sans` (Weights: `Medium 500`, `SemiBold 600`, `Bold 700`).

| Style Token | Font | Size / Line Height | Weight | Usage |
| :--- | :--- | :--- | :--- | :--- |
| `TimerHero` | `FontDisplay` | `64sp / 68sp` | Black 900 | Full-screen Focus Timer digits (tabular numerals) |
| `DisplayLarge` | `FontDisplay` | `32sp / 36sp` | ExtraBold 800 | Screen headers (`Today`, `Study`, `Progress`), Drum Picker selected digit |
| `DisplayMedium` | `FontDisplay` | `24sp / 28sp` | ExtraBold 800 | Character prompts, modal titles, stat hero percentages (`55%`) |
| `CtaLabel` | `FontDisplay` | `20sp / 24sp` | ExtraBold 800 | Inside `PrimaryPillButton` (`Start Focus`, `Log Score`) |
| `TitleMedium` | `FontUi` | `17sp / 22sp` | Bold 700 | Card titles, task names, subject rows |
| `BodyMedium` | `FontUi` | `15sp / 20sp` | SemiBold 600 | Secondary labels, quest descriptions, routine items |
| `BodySmall` | `FontUi` | `13sp / 18sp` | Medium 500 | Subtitles, deadlines, chapter progress metadata |
| `SectionOverline` | `FontUi` | `12sp / 16sp` | Bold 700 | Uppercase section headers (`MORNING`, `YOUR BOOKS`, `APP`) with `+0.08em` tracking |

---

## 4. Spacing, Radii & Layout Grid
- **Screen Horizontal Padding:** `20dp`
- **Vertical Section Spacing:** `24dp`
- **Card Stack Spacing:** `12dp` (Standard) / `8dp` (Compact task lists)
- **Corner Radii:**
  - `RadiusCard`: `22dp` (`TactileCard`, `SoftElevatedCard`)
  - `RadiusCompactCard`: `18dp` (`TactileCard.Compact`)
  - `RadiusPill`: `999dp` (`PrimaryPillButton`, chips, progress bars, toggles)
  - `RadiusBadge`: `12dp` (Subject icons, S/M/L tags)

---

## 5. Signature Custom Components

### 5.1 `TactileCard` (Standard & Compact)
- **Visuals:** `SurfaceTactile` fill, `1.5dp` stroke (`BorderTactile`), and a solid `4dp` bottom border lip (`BorderTactile`, or `AccentPrimaryDark` when selected/active).
- **Variants:**
  - `Standard`: `16dp` vertical / `18dp` horizontal padding (Settings, Books, Weekly Quests, Exam Cards).
  - `Compact`: `12dp` vertical / `14dp` horizontal padding (Today To-Do items, Homework rows, Project task rows).
- **Press Interaction:** Translates downward by `3dp` while collapsing the bottom lip from `4dp` to `1dp` (`80ms` spring) + triggers light Android Haptic click.

### 5.2 `PrimaryPillButton`
- Full-width (or adaptive CTA width), height `56dp`, `RadiusPill`.
- Background `CtaPrimaryBg` (`#F5F6FA`), `4dp` bottom lip `CtaPrimaryLip` (`#C6C9D8`), label in `CtaLabel` (`#0B0B14`).
- Optional leading/trailing icon (`20dp`). Same `3dp` physical press-down animation as `TactileCard`.

### 5.3 `SoftElevatedCard`
- Borderless solid `SurfaceElevated` (`#1B1C2B`), `RadiusCard` (`22dp`).
- Used for character speech bubbles (with subtle top/left speech pointer), routine groups, and setup checklists.

### 5.4 `MinimalBottomBar`
- Height `68dp` + navigation bar inset. Background strictly `BgCanvas` (`#0B0B14`), no top divider shadow.
- **4 Icon-Only Destinations:** `Today`, `Study`, `Projects`, `Progress`.
- **No text labels. No Material 3 pill background.**
- Inactive state: `26dp` outlined icon in `#4A4D63`.
- Active state: `26dp` filled icon in `#F5F6FA` with subtle scale pop (`1.0 → 1.08 → 1.0`).

### 5.5 `ThickProgressBar`
- Height `12dp`, `RadiusPill`, track `TrackBg` (`#232436`), animated spring fill in `AccentPrimary` (`#9C7CFF`) or `SemanticMastery` (`#2CE59B`).
- Used for Daily Spark/Blaze progress, Project progress, Rank XP bar, and Exam 3-Stage Mastery segmented bar.

### 5.6 `DrumWheelPicker`
- Vertical snap-scroll picker with `5` visible rows.
- Center selected item sits inside a `TrackBg` (`#232436`) pill container (`RadiusCard`), rendered in `DisplayLarge` (`#F5F6FA`).
- Items above/below scale down and fade (`alpha 0.45 → 0.15`).
- Triggers crisp `TEXT_HANDLE_MOVE` / clock-tick haptic on every snapped step.
- **Used in 3 places:** Exam Score Logger (`1–20`), Book Chapter Count (`1–30`), and Pomodoro Duration (`15–90 min`).

### 5.7 `InvertedToggleSwitch`
- Width `52dp`, height `30dp`, `RadiusPill`.
- Active: Pure white `#F5F6FA` track with dark `#0B0B14` thumb (`22dp`).
- Inactive: `TrackBg` (`#232436`) track with muted `#5D6078` thumb.

### 5.8 `DuotoneIcon`
- Consistent `2dp` rounded stroke icons with `20%` opacity tinted fill inside, matching the high-contrast dark UI style.

---

## 6. Modular Character Specification (`SparkMascot`)
The Purple Flame character is isolated as a standalone composable (`SparkMascot(mood: FlameMood, size: Dp)`) so its final vector/Lottie artwork can be upgraded in future iterations without touching screen logic.

- **Visual DNA:** Minimalist geometric purple flame silhouette (`#9C7CFF`) with two expressive large high-contrast eyes (white sclera, dark pupils) peeking cleanly over cards or centered in the widget.
- **Strict Modular States (`enum class FlameMood`):**
  1. `MORNING_CALM` — Bright lavender `#9C7CFF`, relaxed happy eyes.
  2. `MIDDAY_FROWN` — Muted lavender `#7D63CC`, slightly lowered brows.
  3. `EVENING_ANNOYED` — Deep purple `#5E42B5`, sharp eyes, tense posture.
  4. `NIGHT_CRITICAL` — Small contracted dark violet `#472E96` with jitter animation & urgent glare.
  5. `SPARK_SECURED` — Vibrant `#9C7CFF` with crisp white core highlight & cheerful eyes.
  6. `BLAZE_ACTIVE` — Enlarged radiant lavender-white flame (`#9C7CFF` + `#C4B0FF` + `#F5F6FA` inner glow) signifying peak daily output (no orange or blue shift in v1.0).

---

## 7. Motion, Haptics & Sound Guidelines
- **Global Controls:** Bound directly to `Settings -> Haptic feedback` and `Settings -> Sound effects`.
- **Press Physics:** `spring(dampingRatio = 0.65f, stiffness = 700f)` for tactile buttons and cards.
- **Celebrations:** Full-screen non-blocking dark scrim (`#0B0B14` at `88%` alpha) + centered vector/particle burst + condensed hero title + single `PrimaryPillButton` (`Continue`).
- **Rule:** Animations must never block rapid consecutive task check-offs.
