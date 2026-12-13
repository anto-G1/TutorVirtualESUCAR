package cl.duoc.tutorvirtual.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.ui.theme.EsucarColors
import cl.duoc.tutorvirtual.ui.theme.LocalEsucarIsDark

enum class StatusKind { PENDING, IN_PROGRESS, SUBMITTED, COMPLETED, OBSERVED, URGENT, UNKNOWN }

/**
 * Etiqueta redundante: icono, texto y color; nunca depende solo del tono.
 * Contrastes de texto calculados para WCAG AA sobre superficies opacas.
 */
@Composable
fun StatusBadge(kind: StatusKind, modifier: Modifier = Modifier, label: String? = null) {
    val dark = LocalEsucarIsDark.current
    val title = label ?: when (kind) {
        StatusKind.PENDING -> "Por iniciar"
        StatusKind.IN_PROGRESS -> "En desarrollo"
        StatusKind.SUBMITTED -> "En revisión"
        StatusKind.COMPLETED -> "Aprobado"
        StatusKind.OBSERVED -> "Con observaciones"
        StatusKind.URGENT -> "Urgente"
        StatusKind.UNKNOWN -> "Sin estado"
    }
    val symbol = when (kind) {
        StatusKind.PENDING -> "◷"
        StatusKind.IN_PROGRESS -> "▶"
        StatusKind.SUBMITTED -> "◉"
        StatusKind.COMPLETED -> "✓"
        StatusKind.OBSERVED -> "!"
        StatusKind.URGENT -> "!"
        StatusKind.UNKNOWN -> "·"
    }
    val foreground: Color
    val background: Color
    when (kind) {
        StatusKind.COMPLETED -> {
            foreground = if (dark) EsucarColors.SuccessTextDark else EsucarColors.SuccessTextLight
            background = if (dark) EsucarColors.SuccessBgDark else EsucarColors.SuccessBgLight
        }
        StatusKind.IN_PROGRESS, StatusKind.SUBMITTED -> {
            foreground = if (dark) EsucarColors.InfoTextDark else EsucarColors.InfoTextLight
            background = if (dark) EsucarColors.InfoBgDark else EsucarColors.InfoBgLight
        }
        StatusKind.OBSERVED, StatusKind.PENDING -> {
            foreground = if (dark) EsucarColors.WarningTextDark else EsucarColors.WarningTextLight
            background = if (dark) EsucarColors.WarningBgDark else EsucarColors.WarningBgLight
        }
        StatusKind.URGENT -> {
            foreground = if (dark) EsucarColors.ErrorTextDark else EsucarColors.ErrorTextLight
            background = if (dark) EsucarColors.ErrorBgDark else EsucarColors.ErrorBgLight
        }
        StatusKind.UNKNOWN -> {
            foreground = MaterialTheme.colorScheme.onSurface
            background = MaterialTheme.colorScheme.surfaceVariant
        }
    }
    Surface(
        modifier = modifier.semantics { contentDescription = title },
        shape = RoundedCornerShape(100),
        color = background
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(symbol, color = foreground, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Text(title, color = foreground, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
        }
    }
}

fun statusKind(value: String?): StatusKind = when (value) {
    "NOT_STARTED", "POR_INICIAR", null -> StatusKind.PENDING
    "IN_PROGRESS", "EN_DESARROLLO" -> StatusKind.IN_PROGRESS
    "SUBMITTED", "ENVIADO" -> StatusKind.SUBMITTED
    "APPROVED", "APROBADO" -> StatusKind.COMPLETED
    "OBSERVED" -> StatusKind.OBSERVED
    "URGENT", "OVERDUE" -> StatusKind.URGENT
    else -> StatusKind.UNKNOWN
}
