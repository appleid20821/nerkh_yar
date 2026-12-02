package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Shared semantic rate / movement indicator colors
val RateUpColor = Color(0xFFD97706)
val RateDownColor = Color(0xFF059669)

enum class SeasonTheme(
    val key: String,
    val titleFa: String,
    val subtitleFa: String,
) {
    SPRING("spring", "بهار", "سبزه و شکوفه"),
    SUMMER("summer", "تابستان", "دریا و آفتاب"),
    AUTUMN("autumn", "پاییز", "برگ‌ریزان و طلایی"),
    WINTER("winter", "زمستان", "برف و یخ");

    fun next(): SeasonTheme {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun fromKey(key: String?): SeasonTheme =
            entries.firstOrNull { it.key == key } ?: SPRING
    }
}

@Immutable
data class SeasonalColors(
    val heroStart: Color,
    val heroEnd: Color,
    val heroAccent: Color,
    val onHeroAccent: Color,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchSurface: Color,
)

// ==========================================
// 1. بهار (Spring — Blossom & Fresh Meadow)
// ==========================================
private val SpringLightScheme = lightColorScheme(
    primary = Color(0xFF15803D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFFBE185D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF500724),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = Color(0xFFF8FCF7),
    onBackground = Color(0xFF142016),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF142016),
    surfaceVariant = Color(0xFFE7F2E6),
    onSurfaceVariant = Color(0xFF3E4D40),
    outline = Color(0xFFC5DAC6),
)

private val SpringDarkScheme = darkColorScheme(
    primary = Color(0xFF86EFAC),
    onPrimary = Color(0xFF003919),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFFF9A8D4),
    onSecondary = Color(0xFF5A0B2E),
    secondaryContainer = Color(0xFF831843),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0B140D),
    onBackground = Color(0xFFE3EFE4),
    surface = Color(0xFF122016),
    onSurface = Color(0xFFE3EFE4),
    surfaceVariant = Color(0xFF1D3022),
    onSurfaceVariant = Color(0xFFB3C9B6),
    outline = Color(0xFF314B37),
)

private val SpringSeasonalColors = SeasonalColors(
    heroStart = Color(0xFF14532D),
    heroEnd = Color(0xFF16A34A),
    heroAccent = Color(0xFFFDE68A),
    onHeroAccent = Color(0xFF281900),
    swatchPrimary = Color(0xFF16A34A),
    swatchSecondary = Color(0xFFEC4899),
    swatchSurface = Color(0xFFDCFCE7),
)

// ==========================================
// 2. تابستان (Summer — Azure Sea & Golden Sun)
// ==========================================
private val SummerLightScheme = lightColorScheme(
    primary = Color(0xFF0369A1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF082F49),
    secondary = Color(0xFFD97706),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF0E7490),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF083344),
    background = Color(0xFFF6FBFE),
    onBackground = Color(0xFF121D24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121D24),
    surfaceVariant = Color(0xFFE2EEF5),
    onSurfaceVariant = Color(0xFF3E4C56),
    outline = Color(0xFFC2D7E4),
)

private val SummerDarkScheme = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF00344F),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFFCD34D),
    onSecondary = Color(0xFF422006),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF67E8F9),
    onTertiary = Color(0xFF003642),
    tertiaryContainer = Color(0xFF155E75),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = Color(0xFF09131A),
    onBackground = Color(0xFFE1ECF4),
    surface = Color(0xFF101E28),
    onSurface = Color(0xFFE1ECF4),
    surfaceVariant = Color(0xFF1B2E3B),
    onSurfaceVariant = Color(0xFFB0C5D4),
    outline = Color(0xFF2D4454),
)

private val SummerSeasonalColors = SeasonalColors(
    heroStart = Color(0xFF0C4A6E),
    heroEnd = Color(0xFF0284C7),
    heroAccent = Color(0xFFFACC15),
    onHeroAccent = Color(0xFF2B1B00),
    swatchPrimary = Color(0xFF0284C7),
    swatchSecondary = Color(0xFFF59E0B),
    swatchSurface = Color(0xFFE0F2FE),
)

// ==========================================
// 3. پاییز (Autumn — Maple Rust & Warm Saffron)
// ==========================================
private val AutumnLightScheme = lightColorScheme(
    primary = Color(0xFFC2410C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF9F1239),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE4E6),
    onSecondaryContainer = Color(0xFF4C0519),
    tertiary = Color(0xFFA16207),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF9C3),
    onTertiaryContainer = Color(0xFF422006),
    background = Color(0xFFFDF8F3),
    onBackground = Color(0xFF241812),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF241812),
    surfaceVariant = Color(0xFFF5E9DE),
    onSurfaceVariant = Color(0xFF564337),
    outline = Color(0xFFE2CCBA),
)

private val AutumnDarkScheme = darkColorScheme(
    primary = Color(0xFFFDBA74),
    onPrimary = Color(0xFF4D1A00),
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFFDA4AF),
    onSecondary = Color(0xFF5C061F),
    secondaryContainer = Color(0xFF881337),
    onSecondaryContainer = Color(0xFFFFE4E6),
    tertiary = Color(0xFFFDE047),
    onTertiary = Color(0xFF3E2400),
    tertiaryContainer = Color(0xFF713F12),
    onTertiaryContainer = Color(0xFFFEF9C3),
    background = Color(0xFF17100B),
    onBackground = Color(0xFFF4E6DB),
    surface = Color(0xFF221710),
    onSurface = Color(0xFFF4E6DB),
    surfaceVariant = Color(0xFF322218),
    onSurfaceVariant = Color(0xFFD4BEB0),
    outline = Color(0xFF4B3527),
)

private val AutumnSeasonalColors = SeasonalColors(
    heroStart = Color(0xFF7C2D12),
    heroEnd = Color(0xFFEA580C),
    heroAccent = Color(0xFFFCD34D),
    onHeroAccent = Color(0xFF2E1800),
    swatchPrimary = Color(0xFFEA580C),
    swatchSecondary = Color(0xFFBE123C),
    swatchSurface = Color(0xFFFFEDD5),
)

// ==========================================
// 4. زمستان (Winter — Frost Indigo & Glacial Silver)
// ==========================================
private val WinterLightScheme = lightColorScheme(
    primary = Color(0xFF1E40AF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF172554),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = Color(0xFF4338CA),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = Color(0xFF1E1B4B),
    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF121826),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121826),
    surfaceVariant = Color(0xFFE5EAF4),
    onSurfaceVariant = Color(0xFF404A5E),
    outline = Color(0xFFC6D0E3),
)

private val WinterDarkScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF002766),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFA5B4FC),
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF312E81),
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF0B101B),
    onBackground = Color(0xFFE2E8F4),
    surface = Color(0xFF121A2B),
    onSurface = Color(0xFFE2E8F4),
    surfaceVariant = Color(0xFF1D2840),
    onSurfaceVariant = Color(0xFFB4C0D9),
    outline = Color(0xFF314060),
)

private val WinterSeasonalColors = SeasonalColors(
    heroStart = Color(0xFF0F172A),
    heroEnd = Color(0xFF1D4ED8),
    heroAccent = Color(0xFFBAE6FD),
    onHeroAccent = Color(0xFF082032),
    swatchPrimary = Color(0xFF1D4ED8),
    swatchSecondary = Color(0xFF38BDF8),
    swatchSurface = Color(0xFFDBEAFE),
)

fun colorSchemeForSeason(season: SeasonTheme, darkTheme: Boolean): ColorScheme =
    when (season) {
        SeasonTheme.SPRING -> if (darkTheme) SpringDarkScheme else SpringLightScheme
        SeasonTheme.SUMMER -> if (darkTheme) SummerDarkScheme else SummerLightScheme
        SeasonTheme.AUTUMN -> if (darkTheme) AutumnDarkScheme else AutumnLightScheme
        SeasonTheme.WINTER -> if (darkTheme) WinterDarkScheme else WinterLightScheme
    }

fun seasonalColorsFor(season: SeasonTheme): SeasonalColors =
    when (season) {
        SeasonTheme.SPRING -> SpringSeasonalColors
        SeasonTheme.SUMMER -> SummerSeasonalColors
        SeasonTheme.AUTUMN -> AutumnSeasonalColors
        SeasonTheme.WINTER -> WinterSeasonalColors
    }
