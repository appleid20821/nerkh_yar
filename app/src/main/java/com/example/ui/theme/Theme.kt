package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val LocalSeasonalColors = staticCompositionLocalOf {
    seasonalColorsFor(SeasonTheme.SPRING)
}

val NerkhyarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object ThemePreferenceStore {
    private const val PREFS_NAME = "nerkhyar_theme_prefs"
    private const val KEY_SEASON = "selected_season"

    fun loadSeasonTheme(context: Context): SeasonTheme {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return SeasonTheme.fromKey(prefs.getString(KEY_SEASON, SeasonTheme.SPRING.key))
    }

    fun saveSeasonTheme(context: Context, season: SeasonTheme) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SEASON, season.key)
            .apply()
    }
}

object NerkhyarTheme {
    val seasonalColors: SeasonalColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSeasonalColors.current
}

@Composable
fun NerkhyarTheme(
    seasonTheme: SeasonTheme = SeasonTheme.SPRING,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = colorSchemeForSeason(seasonTheme, darkTheme)
    val seasonal = seasonalColorsFor(seasonTheme)

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSeasonalColors provides seasonal,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NerkhyarTypography,
            shapes = NerkhyarShapes,
            content = content,
        )
    }
}
