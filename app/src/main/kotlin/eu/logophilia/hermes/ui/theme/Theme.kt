package eu.logophilia.hermes.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.core.view.WindowCompat
import eu.logophilia.hermes.R

/**
 * The bundled variable fonts (§8 Visual identity): **EB Garamond** for body
 * text and **Comfortaa** for headings — latin subsets with their `wght` axes
 * intact, so every weight below is a true instance of the same file. The OFL
 * license files ship in the APK (`app/src/main/assets/licenses/`); no
 * user-side font installation is involved.
 */
private fun variableFont(resId: Int, weight: FontWeight, style: FontStyle = FontStyle.Normal) =
    Font(
        resId = resId,
        weight = weight,
        style = style,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
    )

private val EBGaramond = FontFamily(
    variableFont(R.font.ebgaramond, FontWeight.Normal),
    variableFont(R.font.ebgaramond, FontWeight.Medium),
    variableFont(R.font.ebgaramond, FontWeight.SemiBold),
    variableFont(R.font.ebgaramond, FontWeight.Bold),
    variableFont(R.font.ebgaramond_italic, FontWeight.Normal, FontStyle.Italic),
    variableFont(R.font.ebgaramond_italic, FontWeight.Bold, FontStyle.Italic),
)

private val Comfortaa = FontFamily(
    variableFont(R.font.comfortaa, FontWeight.Normal),
    variableFont(R.font.comfortaa, FontWeight.Medium),
    variableFont(R.font.comfortaa, FontWeight.SemiBold),
    variableFont(R.font.comfortaa, FontWeight.Bold),
)

/**
 * §8 Typography: Comfortaa on the display/headline/title roles and on the
 * label tier (buttons, chips, navigation labels — 0.0.6), EB Garamond on
 * the body roles; all other style properties stay at the Material 3
 * defaults. (EB Garamond's default figures are lining; a "lnum" experiment
 * was reverted as a rendering no-op in 0.0.6.)
 */
private fun hermesTypography(): Typography {
    val defaults = Typography()
    return defaults.copy(
        displayLarge = defaults.displayLarge.copy(fontFamily = Comfortaa),
        displayMedium = defaults.displayMedium.copy(fontFamily = Comfortaa),
        displaySmall = defaults.displaySmall.copy(fontFamily = Comfortaa),
        headlineLarge = defaults.headlineLarge.copy(fontFamily = Comfortaa),
        headlineMedium = defaults.headlineMedium.copy(fontFamily = Comfortaa),
        headlineSmall = defaults.headlineSmall.copy(fontFamily = Comfortaa),
        titleLarge = defaults.titleLarge.copy(fontFamily = Comfortaa),
        titleMedium = defaults.titleMedium.copy(fontFamily = Comfortaa),
        titleSmall = defaults.titleSmall.copy(fontFamily = Comfortaa),
        bodyLarge = defaults.bodyLarge.copy(fontFamily = EBGaramond),
        bodyMedium = defaults.bodyMedium.copy(fontFamily = EBGaramond),
        bodySmall = defaults.bodySmall.copy(fontFamily = EBGaramond),
        labelLarge = defaults.labelLarge.copy(fontFamily = Comfortaa),
        labelMedium = defaults.labelMedium.copy(fontFamily = Comfortaa),
        labelSmall = defaults.labelSmall.copy(fontFamily = Comfortaa),
    )
}

/**
 * Light mode uses the fixed Embers brand light palette (SPECIFICATION.md §8
 * Visual identity).
 */
private val HermesLightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = Color.White,
    background = PearledIvory,
    onBackground = Ink,
    surface = LightSurface,
    onSurface = Ink,
    surfaceVariant = LightSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

/**
 * Dark mode uses the fixed brand dark palette (SPECIFICATION.md §8 Visual
 * identity): jet-black background, Pearled Ivory ink, Anthracite alternating
 * Vault rows, and Rich Gold highlights/primary actions with black ink.
 */
private val HermesDarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color.Black,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color.Black,
    secondary = DarkSecondary,
    onSecondary = Color.Black,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = PearledIvory,
    tertiary = DarkTertiary,
    onTertiary = Color.Black,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = PearledIvory,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = PearledIvory,
    surface = DarkSurface,
    onSurface = PearledIvory,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = PearledIvory,
    inverseOnSurface = Color.Black,
    inversePrimary = LightPrimary,
)

/**
 * The resolved theme (user choice or device setting), so in-app assets such
 * as the Home logo follow the selected theme rather than the system alone.
 */
val LocalHermesDarkTheme = staticCompositionLocalOf { false }

/**
 * Application theme. [darkTheme] is the resolved result of the Settings
 * choice (Light, Dark or System); it defaults to the device setting.
 */
@Composable
fun HermesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) HermesDarkColors else HermesLightColors

    // Match the system bar icons to the resolved theme, including when the
    // user chooses Light/Dark against the device setting.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalHermesDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = hermesTypography(),
            content = content,
        )
    }
}
