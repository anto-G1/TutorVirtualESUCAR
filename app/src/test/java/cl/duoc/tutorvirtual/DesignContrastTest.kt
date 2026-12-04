package cl.duoc.tutorvirtual

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Contraste WCAG 2.1 AA (normal 4.5:1; texto grande 3:1).
 * Pruebas de pares representativos de tokens de color; no sustituye
 * TalkBack, capturas ni auditoría visual en emulador.
 */
class DesignContrastTest {
    private fun luminance(hex: String): Double {
        val v = hex.removePrefix("#")
        val components = (0..2).map { i ->
            val channel = v.substring(i * 2, i * 2 + 2).toInt(16) / 255.0
            if (channel <= 0.04045) channel / 12.92
            else ((channel + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * components[0] + 0.7152 * components[1] + 0.0722 * components[2]
    }

    private fun contrast(first: String, second: String): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    @Test fun normalTextMeetsAa() {
        val pairs = listOf(
            "#1F2937" to "#F7F8FA", // body light/background
            "#4B5563" to "#FFFFFF", // secondary light/surface
            "#FFFFFF" to "#1E3A5F", // button foreground / brand light
            "#B45309" to "#FFFFFF", // amber small text on white
            "#E2E8F0" to "#0F172A", // body dark/background
            "#94A3B8" to "#1E293B", // secondary dark/surface
            "#0F172A" to "#3B82F6", // primary dark button foreground
            "#0F172A" to "#F59E0B", // secondary dark button foreground
            "#1D4ED8" to "#DBEAFE", // badge info light
            "#065F46" to "#D1FAE5", // badge success light
            "#92400E" to "#FEF3C7", // badge pending light
            "#991B1B" to "#FEE2E2", // badge urgent light
            "#BFDBFE" to "#1E3A5F", // badge info dark
            "#A7F3D0" to "#064E3B", // badge success dark
            "#FDE68A" to "#78350F", // badge pending dark
            "#FECACA" to "#7F1D1D" // badge urgent dark
        )
        pairs.forEach { (text, surface) ->
            assertTrue("Insufficient contrast: $text on $surface", contrast(text, surface) >= 4.5)
        }
    }
}
