package cl.duoc.tutorvirtual.cloud

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeParseException

internal const val MANAGED_EVENT_SOURCE = "Gestión ESUCAR"

internal fun institutionalEventFields(title: String, start: String, end: String, note: String): Map<String, Any> {
    val clean = title.trim()
    require(clean.length in 1..120) { "El título debe tener entre 1 y 120 caracteres." }
    require(note.trim().length <= 500) { "La nota admite hasta 500 caracteres." }
    val dates = try {
        LocalDate.parse(start.trim()) to LocalDate.parse(end.trim())
    } catch (_: DateTimeParseException) {
        throw IllegalArgumentException("Ingresa las fechas en formato AAAA-MM-DD.")
    }
    require(dates.second >= dates.first) { "La fecha final debe ser igual o posterior a la inicial." }
    return mapOf("title" to clean, "starts_on" to dates.first.toString(),
        "ends_on" to dates.second.toString(), "note" to note.trim(), "academic_year" to dates.first.year)
}

@Composable
internal fun ManagedCalendar(state: EsucarUiState, events: List<InstitutionalEvent>, vm: EsucarViewModel) {
    val admin = state.profile?.role == "ADMIN"
    val canManage = admin || state.profile?.role == "COORDINATOR"
    var editId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Eventos de gestión", style = MaterialTheme.typography.titleLarge)
        if (canManage) {
            OutlinedButton(onClick = { editId = 0 }, enabled = !state.loading) { Text("Crear evento") }
        }
        events.forEach { event ->
            Text(event.title, style = MaterialTheme.typography.titleMedium)
            Text("${event.startsOn} · ${event.endsOn}")
            if (event.note.isNotBlank()) Text(event.note)
            if (canManage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editId = event.id }, enabled = !state.loading) { Text("Editar") }
                    if (admin) {
                        TextButton(onClick = { deleteId = event.id }, enabled = !state.loading) { Text("Eliminar") }
                    }
                }
            }
        }
    }
    val edit = editId
    if (canManage && edit != null) {
        val event = events.firstOrNull { it.id == edit }
        if (edit == 0L || event != null) {
            EventEditor(event, onClose = { editId = null }) { title, start, end, note ->
                editId = null
                vm.saveEvent(event?.id, title, start, end, note)
            }
        }
    }
    val deleting = events.firstOrNull { it.id == deleteId }
    if (admin && deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("Eliminar evento") },
            text = { Text(deleting.title) },
            confirmButton = {
                TextButton(onClick = { deleteId = null; vm.deleteEvent(deleting.id) }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun EventEditor(event: InstitutionalEvent?, onClose: () -> Unit,
                        onSave: (String, String, String, String) -> Unit) {
    var title by rememberSaveable(event?.id) { mutableStateOf(event?.title.orEmpty()) }
    var start by rememberSaveable(event?.id) { mutableStateOf(event?.startsOn.orEmpty()) }
    var end by rememberSaveable(event?.id) { mutableStateOf(event?.endsOn.orEmpty()) }
    var note by rememberSaveable(event?.id) { mutableStateOf(event?.note.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (event == null) "Crear evento" else "Editar evento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true)
                OutlinedTextField(start, { start = it }, label = { Text("Inicio (AAAA-MM-DD)") }, singleLine = true)
                OutlinedTextField(end, { end = it }, label = { Text("Fin (AAAA-MM-DD)") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Nota") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                try {
                    institutionalEventFields(title, start, end, note)
                    onSave(title, start, end, note)
                } catch (invalid: IllegalArgumentException) {
                    error = invalid.message
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar") } }
    )
}
