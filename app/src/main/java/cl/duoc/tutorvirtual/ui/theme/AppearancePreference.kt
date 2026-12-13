package cl.duoc.tutorvirtual.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

enum class AppearanceMode(val label: String) {
    SYSTEM("Automático"),
    LIGHT("Claro"),
    DARK("Oscuro")
}

class AppearancePreference(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("esucar_appearance", Context.MODE_PRIVATE)

    var mode by mutableStateOf(
        runCatching { AppearanceMode.valueOf(prefs.getString("mode", null) ?: "SYSTEM") }
            .getOrDefault(AppearanceMode.SYSTEM)
    )
        private set

    fun chooseMode(next: AppearanceMode) {
        mode = next
        prefs.edit().putString("mode", next.name).apply()
    }
}

@Composable
fun rememberAppearancePreference(): AppearancePreference {
    val context = LocalContext.current
    return remember(context) { AppearancePreference(context) }
}
