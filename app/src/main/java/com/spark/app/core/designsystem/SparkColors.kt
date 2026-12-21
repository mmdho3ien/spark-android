package com.spark.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Spark Midnight Ink dark-only color system.
 * Strictly zero Material 3 tonal surfaces and zero orange tones in brand/streak/flame tokens.
 */
@Immutable
data class SparkColors(
    // Core Surfaces & Borders
    val bgCanvas: Color = Color(0xFF0B0B14),
    val surfaceTactile: Color = Color(0xFF0E0F1C),
    val surfaceElevated: Color = Color(0xFF1B1C2B),
    val surfaceFeatured: Color = Color(0xFF211B47),
    val borderTactile: Color = Color(0xFF25273B),
    val borderSubtle: Color = Color(0xFF1E2030),
    val trackBg: Color = Color(0xFF232436),

    // Brand, Actions & Semantics
    val accentPrimary: Color = Color(0xFF9C7CFF),
    val accentPrimaryGlow: Color = Color(0xFFC4B0FF),
    val accentPrimaryDark: Color = Color(0xFF6F4CE0),
    val ctaPrimaryBg: Color = Color(0xFFF5F6FA),
    val ctaPrimaryLip: Color = Color(0xFFC6C9D8),
    val ctaPrimaryText: Color = Color(0xFF0B0B14),
    val semanticXp: Color = Color(0xFF5EA4FF),
    val semanticMastery: Color = Color(0xFF2CE59B),
    val semanticDanger: Color = Color(0xFFFF5C7A),
    val semanticDangerLip: Color = Color(0xFFB8324F),

    // Full-Bleed Celebration Canvases (Strictly Zero Orange)
    val celebrationLavender: Color = Color(0xFF8A66FF),
    val celebrationDeepLavender: Color = Color(0xFF4F34B8),

    // Text Hierarchy & Neutral Accents
    val textPrimary: Color = Color(0xFFF5F6FA),
    val textSecondary: Color = Color(0xFF9B9EB5),
    val textMuted: Color = Color(0xFF5D6078),
    val navIconInactive: Color = Color(0xFF4A4D63),
    val rankSilver: Color = Color(0xFFDCE0EE),

    // Subject & Project Palette (Pastel-Vivid)
    val subjectBlue: Color = Color(0xFF73B3FF),
    val subjectPink: Color = Color(0xFFFFA8D5),
    val subjectMint: Color = Color(0xFF6FE3B0),
    val subjectYellow: Color = Color(0xFFFFD166),
    val subjectPurple: Color = Color(0xFFA78BFA),
    val subjectPeach: Color = Color(0xFFFF9E7D),
)
