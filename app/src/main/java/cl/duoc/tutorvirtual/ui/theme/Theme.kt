package cl.duoc.tutorvirtual.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = VerdeInstitucional,
    onPrimary = Blanco,
    primaryContainer = VerdeSuave,
    onPrimaryContainer = VerdeOscuro,
    secondary = CobreMate,
    onSecondary = Blanco,
    secondaryContainer = Color(0xFFF1DED2),
    onSecondaryContainer = Color(0xFF5A3826),
    tertiary = VerdeOscuro,
    onTertiary = Blanco,
    background = VerdeMuyClaro,
    onBackground = NegroVerdoso,
    surface = Blanco,
    onSurface = NegroVerdoso,
    surfaceContainer = VerdeSuave,
    surfaceVariant = Color(0xFFF1EFEB),
    onSurfaceVariant = TextoSecundario,
    outline = BordeVerde
)
private val DarkColors = darkColorScheme(
    primary = VerdeClaro,
    onPrimary = FondoOscuro,
    primaryContainer = VerdeOscuro,
    onPrimaryContainer = Blanco,
    secondary = Color(0xFFE8BFA9),
    onSecondary = FondoOscuro,
    secondaryContainer = Color(0xFF533B34),
    onSecondaryContainer = Blanco,
    tertiary = VerdeClaro,
    onTertiary = FondoOscuro,
    background = FondoOscuro,
    onBackground = Blanco,
    surface = SuperficieOscura,
    onSurface = Blanco,
    surfaceContainer = VerdeOscuro,
    surfaceVariant = Color(0xFF313B4A),
    onSurfaceVariant = Color(0xFFD3D9DF),
    outline = Color(0xFF758193)
)

@Composable
fun TutorVirtualESUCARTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
