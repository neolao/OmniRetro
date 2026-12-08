package dev.neolao.omniretro.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.neolao.omniretro.R

/** The colours Material 3 has no role for, from the style. */
@Immutable
class ExtraColors(
    val focus: Color,
    val focusHalo: Color,
    val success: Color,
    val warning: Color,
    val info: Color,
)

val LocalExtraColors =
    staticCompositionLocalOf<ExtraColors> { error("OmniRetroTheme provides the extra colors") }

private val Lexend =
    FontFamily(
        Font(R.font.lexend_regular, FontWeight.Normal),
        Font(R.font.lexend_medium, FontWeight.Medium),
        Font(R.font.lexend_semibold, FontWeight.SemiBold),
        Font(R.font.lexend_bold, FontWeight.Bold),
    )

private fun text(
    size: Int,
    line: Int,
    weight: FontWeight,
): TextStyle = TextStyle(fontFamily = Lexend, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val Display = text(32, 40, FontWeight.Bold)
private val Title = text(22, 28, FontWeight.SemiBold)
private val Subtitle = text(18, 24, FontWeight.SemiBold)
private val Body = text(16, 24, FontWeight.Normal)
private val Label = text(14, 20, FontWeight.SemiBold)
private val Caption = text(12, 16, FontWeight.Normal)

private val OmniRetroTypography =
    Typography(
        displayLarge = Display,
        displayMedium = Display,
        displaySmall = Display,
        headlineLarge = Display,
        headlineMedium = Title,
        headlineSmall = Subtitle,
        titleLarge = Title,
        titleMedium = Subtitle,
        titleSmall = Label,
        bodyLarge = Body,
        bodyMedium = Body,
        bodySmall = Caption,
        labelLarge = Label,
        labelMedium = Label,
        labelSmall = Caption,
    )

private val OmniRetroShapes =
    Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )

private fun Long.color(): Color = Color(this)

/** Every role Material 3 components read, so none falls back to a default colour. */
private fun colorScheme(
    palette: Palette,
    dark: Boolean,
): ColorScheme {
    var base = lightColorScheme()
    if (dark) {
        base = darkColorScheme()
    }
    return base.copy(
        primary = palette.primary.color(),
        onPrimary = palette.onPrimary.color(),
        primaryContainer = palette.primaryContainer.color(),
        onPrimaryContainer = palette.onPrimaryContainer.color(),
        inversePrimary = palette.primaryContainer.color(),
        secondary = palette.primary.color(),
        onSecondary = palette.onPrimary.color(),
        secondaryContainer = palette.primaryContainer.color(),
        onSecondaryContainer = palette.onPrimaryContainer.color(),
        tertiary = palette.primary.color(),
        onTertiary = palette.onPrimary.color(),
        tertiaryContainer = palette.primaryContainer.color(),
        onTertiaryContainer = palette.onPrimaryContainer.color(),
        background = palette.background.color(),
        onBackground = palette.text.color(),
        surface = palette.surface.color(),
        onSurface = palette.text.color(),
        surfaceVariant = palette.surfaceHigh.color(),
        onSurfaceVariant = palette.textMuted.color(),
        surfaceTint = palette.primary.color(),
        inverseSurface = palette.text.color(),
        inverseOnSurface = palette.surface.color(),
        error = palette.error.color(),
        onError = palette.onError.color(),
        errorContainer = palette.surfaceHigh.color(),
        onErrorContainer = palette.error.color(),
        outline = palette.outline.color(),
        outlineVariant = palette.border.color(),
        scrim = SCRIM_COLOR.color(),
        surfaceBright = palette.surface.color(),
        surfaceDim = palette.background.color(),
        surfaceContainerLowest = palette.surface.color(),
        surfaceContainerLow = palette.surface.color(),
        // Dialogs read the high container: they sit on the surface, the navigation bar on the raised one.
        surfaceContainer = palette.surfaceHigh.color(),
        surfaceContainerHigh = palette.surface.color(),
        surfaceContainerHighest = palette.surfaceHigh.color(),
    )
}

private fun extraColors(palette: Palette): ExtraColors =
    ExtraColors(
        focus = palette.focus.color(),
        focusHalo = palette.focusHalo.color(),
        success = palette.success.color(),
        warning = palette.warning.color(),
        info = palette.info.color(),
    )

@Composable
fun OmniRetroTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    var palette = LightPalette
    if (dark) {
        palette = DarkPalette
    }
    CompositionLocalProvider(LocalExtraColors provides extraColors(palette)) {
        MaterialTheme(
            colorScheme = colorScheme(palette, dark),
            typography = OmniRetroTypography,
            shapes = OmniRetroShapes,
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                content = content,
            )
        }
    }
}
