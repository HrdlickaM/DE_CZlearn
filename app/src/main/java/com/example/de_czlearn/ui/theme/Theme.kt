package com.example.de_czlearn.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.de_czlearn.model.Gender
import com.example.de_czlearn.model.ThemeMode

data class GenderPalette(
    val der: Color,
    val derBg: Color,
    val die: Color,
    val dieBg: Color,
    val das: Color,
    val dasBg: Color,
    val plural: Color,
    val pluralBg: Color,
    val warning: Color,
    val warningBg: Color,
    val isDark: Boolean
) {
    fun colorFor(gender: Gender): Color = when (gender) {
        Gender.DER -> der
        Gender.DIE -> die
        Gender.DAS -> das
        Gender.PLURAL -> plural
        Gender.NONE -> if (isDark) DarkSecondary else LightSecondary
    }

    fun bgFor(gender: Gender): Color = when (gender) {
        Gender.DER -> derBg
        Gender.DIE -> dieBg
        Gender.DAS -> dasBg
        Gender.PLURAL -> pluralBg
        Gender.NONE -> if (isDark) DarkSurfaceVariant else LightSurfaceVariant
    }

    fun colorForArticle(article: String): Color = when (article.lowercase()) {
        "der" -> der
        "die" -> die
        "das" -> das
        else -> if (isDark) DarkSecondary else LightSecondary
    }

    fun bgForArticle(article: String): Color = when (article.lowercase()) {
        "der" -> derBg
        "die" -> dieBg
        "das" -> dasBg
        else -> if (isDark) DarkSurfaceVariant else LightSurfaceVariant
    }
}

val LocalGenderPalette = staticCompositionLocalOf {
    GenderPalette(
        der = DerDark,
        derBg = DerBgDark,
        die = DieDark,
        dieBg = DieBgDark,
        das = DasDark,
        dasBg = DasBgDark,
        plural = PluralDark,
        pluralBg = PluralBgDark,
        warning = WarningAmberDark,
        warningBg = WarningAmberBgDark,
        isDark = true
    )
}

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF281900),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = Color(0xFF141B23),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = Color(0xFF1E2835),
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkOutline,
    error = DarkError,
    onError = Color(0xFF3F070D),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

@Composable
fun DE_CZLearnTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val genderPalette = if (useDark) {
        GenderPalette(
            der = DerDark,
            derBg = DerBgDark,
            die = DieDark,
            dieBg = DieBgDark,
            das = DasDark,
            dasBg = DasBgDark,
            plural = PluralDark,
            pluralBg = PluralBgDark,
            warning = WarningAmberDark,
            warningBg = WarningAmberBgDark,
            isDark = true
        )
    } else {
        GenderPalette(
            der = DerLight,
            derBg = DerBgLight,
            die = DieLight,
            dieBg = DieBgLight,
            das = DasLight,
            dasBg = DasBgLight,
            plural = PluralLight,
            pluralBg = PluralBgLight,
            warning = WarningAmberLight,
            warningBg = WarningAmberBgLight,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalGenderPalette provides genderPalette) {
        MaterialTheme(
            colorScheme = if (useDark) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
