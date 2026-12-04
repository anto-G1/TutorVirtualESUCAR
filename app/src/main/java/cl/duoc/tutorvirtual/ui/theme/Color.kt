package cl.duoc.tutorvirtual.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Sistema ESUCAR: fondos neutros (60%), superficies y estructura (30%),
 * acentos y estados (10%). Son proporciones de uso, no cuotas exactas.
 * Los tonos para texto sobre estados se ajustan para contraste WCAG AA.
 */
object EsucarColors {
    val LightBackground = Color(0xFFF7F8FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightPrimary = Color(0xFF1E3A5F)
    val LightAccent = Color(0xFFD97706)
    val LightAccentText = Color(0xFFB45309)
    val LightText = Color(0xFF1F2937)
    val LightSubtext = Color(0xFF4B5563)

    val DarkBackground = Color(0xFF0F172A)
    val DarkSurface = Color(0xFF1E293B)
    val DarkPrimary = Color(0xFF3B82F6)
    val DarkAccent = Color(0xFFF59E0B)
    val DarkText = Color(0xFFE2E8F0)
    val DarkSubtext = Color(0xFF94A3B8)

    val InProgress = Color(0xFF2563EB)
    val Completed = Color(0xFF10B981)
    val Pending = Color(0xFFF59E0B)
    val Urgent = Color(0xFFEF4444)

    // Tonos de lectura y superficies suaves para badges. No usar el color
    // semántico brillante como texto pequeño sobre superficies claras.
    val InfoTextLight = Color(0xFF1D4ED8)
    val SuccessTextLight = Color(0xFF065F46)
    val WarningTextLight = Color(0xFF92400E)
    val ErrorTextLight = Color(0xFF991B1B)
    val InfoBgLight = Color(0xFFDBEAFE)
    val SuccessBgLight = Color(0xFFD1FAE5)
    val WarningBgLight = Color(0xFFFEF3C7)
    val ErrorBgLight = Color(0xFFFEE2E2)

    val InfoTextDark = Color(0xFFBFDBFE)
    val SuccessTextDark = Color(0xFFA7F3D0)
    val WarningTextDark = Color(0xFFFDE68A)
    val ErrorTextDark = Color(0xFFFECACA)
    val InfoBgDark = Color(0xFF1E3A5F)
    val SuccessBgDark = Color(0xFF064E3B)
    val WarningBgDark = Color(0xFF78350F)
    val ErrorBgDark = Color(0xFF7F1D1D)
}

// Alias de compatibilidad con componentes previos. La pantalla conectada
// utiliza exclusivamente MaterialTheme y EsucarColors.
val VerdeInstitucional = EsucarColors.LightPrimary
val VerdeOscuro = EsucarColors.LightPrimary
val VerdeSalvia = Color(0xFFDDE7F2)
val VerdeSuave = Color(0xFFE6EDF5)
val VerdeMuyClaro = EsucarColors.LightBackground
val Blanco = EsucarColors.LightSurface
val NegroVerdoso = EsucarColors.LightText
val TextoSecundario = EsucarColors.LightSubtext
val BordeVerde = Color(0xFFB1BDCB)
val FondoOscuro = EsucarColors.DarkBackground
val SuperficieOscura = EsucarColors.DarkSurface
val VerdeClaro = Color(0xFFBFDBFE)
val CobreMate = EsucarColors.LightAccentText
