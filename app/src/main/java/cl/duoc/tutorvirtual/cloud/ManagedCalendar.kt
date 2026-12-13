package cl.duoc.tutorvirtual.cloud

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate


internal const val MANAGED_EVENT_SOURCE = "Gestión ESUCAR"

internal fun institutionalEventFields(title: String, start: String, end: String, note: String): Map<String, Any> {
    val errors=eventErrors(title,start,end,note)
    require(errors.isEmpty()) { errors.values.first() }
    val from=LocalDate.parse(start.trim())
    return mapOf("title" to title.trim(),"starts_on" to from.toString(),"ends_on" to end.trim(),
        "note" to note.trim(),"academic_year" to from.year)
}

internal fun eventErrors(title:String,start:String,end:String,note:String):Map<String,String> = buildMap {
    if(title.trim().length !in 1..120) put("title","Ingresa un título de 1 a 120 caracteres.")
    if(note.trim().length>500) put("note","Máximo 500 caracteres.")
    val from=runCatching {LocalDate.parse(start.trim())}.getOrNull()
    val until=runCatching {LocalDate.parse(end.trim())}.getOrNull()
    if(from==null) put("start","Usa una fecha válida, por ejemplo 2026-12-15.")
    if(until==null) put("end","Usa el formato AAAA-MM-DD.")
    else if(from!=null && until<from) put("end","El fin no puede ser anterior al inicio.")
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
    var attempted by rememberSaveable { mutableStateOf(false) }
    val errors=if(attempted) eventErrors(title,start,end,note) else emptyMap()
    AlertDialog(onDismissRequest=onClose,title={Text(if(event==null) "Crear evento" else "Editar evento")},
        text={
            Column(Modifier.verticalScroll(rememberScrollState()).animateContentSize(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                @Composable fun field(key:String,label:String,value:String,change:(String)->Unit) {
                    OutlinedTextField(value,change,label={Text(label)},singleLine=key!="note",
                        isError=key in errors,modifier=Modifier.fillMaxWidth(),
                        supportingText={
                            if(key in errors) Text("⚠ "+errors[key])
                            else if(key=="note") Text("${note.trim().length}/500")
                        })
                }
                field("title","Título",title){title=it}
                field("start","Inicio (AAAA-MM-DD)",start){start=it}
                field("end","Fin (AAAA-MM-DD)",end){end=it}
                field("note","Nota",note){note=it}
            }
        },confirmButton={Button({
            attempted=true
            if(eventErrors(title,start,end,note).isEmpty()) onSave(title,start,end,note)
        }){Text("Guardar")}},dismissButton={TextButton(onClose){Text("Cancelar")}})
}
