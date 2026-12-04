package cl.duoc.tutorvirtual.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalEsucarIsDark = staticCompositionLocalOf { false }

// Primary and accent are raw brand colors. The foreground colors below
// are explicitly chosen for WCAG AA contrast, including the bright blue
// and amber accent in dark mode.
private val LightColors = lightColorScheme(
    primary = EsucarColors.LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4EDF6),
    onPrimaryContainer = EsucarColors.LightPrimary,
    secondary = EsucarColors.LightAccent,
    onSecondary = EsucarColors.LightText,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = EsucarColors.LightAccentText,
    tertiary = EsucarColors.InProgress,
    onTertiary = Color.White,
    background = EsucarColors.LightBackground,
    onBackground = EsucarColors.LightText,
    surface = EsucarColors.LightSurface,
    onSurface = EsucarColors.LightText,
    surfaceVariant = Color(0xFFEDF1F6),
    onSurfaceVariant = EsucarColors.LightSubtext,
    surfaceContainer = Color(0xFFF0F3F7),
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainerHigh = Color(0xFFE5EAF1),
    outline = Color(0xFF67758A),
    outlineVariant = Color(0xFFD5DEE9),
    error = EsucarColors.ErrorTextLight,
    onError = Color.White,
    errorContainer = EsucarColors.ErrorBgLight,
    onErrorContainer = EsucarColors.ErrorTextLight,
)

private val DarkColors = darkColorScheme(
    primary = EsucarColors.DarkPrimary,
    onPrimary = EsucarColors.DarkBackground,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = EsucarColors.DarkText,
    secondary = EsucarColors.DarkAccent,
    onSecondary = EsucarColors.DarkBackground,
    secondaryContainer = Color(0xFF664010),
    onSecondaryContainer = EsucarColors.DarkText,
    tertiary = EsucarColors.DarkAccent,
    onTertiary = EsucarColors.DarkBackground,
    background = EsucarColors.DarkBackground,
    onBackground = EsucarColors.DarkText,
    surface = EsucarColors.DarkSurface,
    onSurface = EsucarColors.DarkText,
    surfaceVariant = Color(0xFF293851),
    onSurfaceVariant = EsucarColors.DarkSubtext,
    surfaceContainer = Color(0xFF1E293B),
    surfaceContainerLow = Color(0xFF182338),
    surfaceContainerHigh = Color(0xFF2A3950),
    outline = Color(0xFF97A8BC),
    outlineVariant = Color(0xFF475569),
    error = EsucarColors.ErrorTextDark,
    onError = EsucarColors.DarkBackground,
    errorContainer = EsucarColors.ErrorBgDark,
    onErrorContainer = EsucarColors.ErrorTextDark,
)

@Composable
fun TutorVirtualESUCARTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalEsucarIsDark provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            content = content
        )
    }
}
