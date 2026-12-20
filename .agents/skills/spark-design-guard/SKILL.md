---
name: spark-design-guard
description: Enforces Spark's Midnight Ink dark-only visual system, Anti-Material 3 rules, Zero Orange policy, and custom Compose Foundation primitive guidelines for all UI work in this repository.
---

# Spark Design Guard

Always read `docs/design-system.md` before writing, reviewing, or modifying any UI code in this repository.

## Mandatory Hard Rules

1. **No Material 3 Stock Chrome**
   - Do **not** depend on or import `androidx.compose.material3.*`.
   - Never use Material 3 `NavigationBar` / BottomBar pill indicators, M3 FABs, M3 tonal surfaces, M3 `Card` / `Button` / `Switch`, soft Gaussian drop shadows, or washed-out `#121212` dark grey.
   - All custom UI primitives (`TactileCard`, `PrimaryPillButton`, `SoftElevatedCard`, `MinimalBottomBar`, `ThickProgressBar`, `DrumWheelPicker`, `InvertedToggleSwitch`, `SparkMascot`, etc.) **must** be built directly on `androidx.compose.foundation`, `androidx.compose.animation`, and `androidx.compose.ui`.

2. **Midnight Ink Dark-Only Canvas**
   - Every screen, sheet, modal, bottom bar, and widget renders exclusively on the Midnight Ink dark canvas (`#0B0B14`).
   - Do not add Light Mode or dynamic Material You theming.
   - Communicate depth strictly through solid hard-edge bottom lips (`3.5dp–4dp` with `#25273B` / `#C6C9D8` / `#6F4CE0`) and physical `3dp` press-down spring motion — never blurry drop shadows.

3. **Zero Orange Policy**
   - Orange and coral hues are strictly forbidden in the brand, streak, and flame system.
   - The primary brand and flame color is **Lavender Purple** (`#9C7CFF`), with `#C4B0FF` glow/highlight and `#6F4CE0` deep lip/warning accent.
   - Use `#5EA4FF` strictly for XP/Rank accents, `#2CE59B` for mastery/completion, and `#FF5C7A` only for critical warning text (never as a primary brand accent).

4. **Typography & Layout Discipline**
   - Display headlines, headers, hero numbers, and CTA labels use `Barlow Condensed` (700/800/900).
   - UI body, titles, metadata, and overlines use `Plus Jakarta Sans` (500/600/700).
   - Consult `docs/design-system.md` for exact color tokens, typography scale, spacing (`20dp` horizontal padding, `22dp`/`18dp`/`999dp` radii), and component press physics before every UI change.
