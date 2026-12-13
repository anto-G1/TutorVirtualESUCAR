package cl.duoc.tutorvirtual.cloud

import androidx.compose.foundation.layout.*
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
private fun ManagementCard(content:@Composable ColumnScope.()->Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.animateContentSize().padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}

@Composable
private fun Waiting(state:EsucarUiState) {
    Text(if(state.loading) "Consultando datos…" else "Pulsa Actualizar para volver a consultar el panel.",Modifier.padding(24.dp))
}

@Composable
internal fun DashboardPage(state:EsucarUiState,select:(Int)->Unit) {
    val panel=state.dashboard ?: return Waiting(state)
    val admin=state.profile?.role=="ADMIN"
    val students=panel.people.filter { it.role=="STUDENT" }
    val steps=students.flatMap { it.steps }
    val teachers=panel.people.count { it.role=="TEACHER" }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            Text(if(admin) "Resumen general" else "Avance académico",style=MaterialTheme.typography.headlineSmall)
            val studentLabel=if(students.size==1) "estudiante" else "estudiantes"
            val teacherLabel=if(teachers==1) "docente" else "docentes"
            Text("${students.size} $studentLabel · $teachers $teacherLabel",color=MaterialTheme.colorScheme.primary)
        }
        item {
            ManagementCard {
                Text("Hitos aprobados",style=MaterialTheme.typography.titleMedium)
                Text(if(steps.isEmpty()) "Sin hitos asignados" else "${steps.percent()} %",style=MaterialTheme.typography.headlineLarge)
                val progress by animateFloatAsState(steps.percent()/100f,label="Avance de hitos")
                LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth())
                Text("${steps.approved()} de ${steps.size} hitos de los programas asignados")
                stages.forEach { (key,label) ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(label)
                        Text(steps.count { it.status==key }.toString(),style=MaterialTheme.typography.titleSmall)
                    }
                }
                Button({select(1)}) { Text(if(admin) "Gestionar usuarios" else "Ver estudiantes y profesores") }
            }
        }
        if(admin) item {
            ManagementCard {
                Text("Usuarios por rol · ${panel.people.size}",style=MaterialTheme.typography.titleMedium)
                roles.forEach { (role,label) -> Text("$label · ${panel.people.count { it.role==role }}") }
                Text("Preguntas publicadas: ${panel.questions.count { it.active }} · Archivadas: ${panel.questions.count { !it.active }}")
                OutlinedButton({select(3)}) { Text("Gestionar preguntas") }
            }
        }
        item {
            ManagementCard {
                Text("Calendario académico",style=MaterialTheme.typography.titleMedium)
                Text("${state.institutionalEvents.size} actividades institucionales cargadas")
                OutlinedButton({select(2)}) { Text("Abrir calendario") }
            }
        }
    }
}

@Composable
internal fun PeoplePage(state:EsucarUiState,vm:EsucarViewModel) {
    val people=state.dashboard?.people ?: return Waiting(state)
    val admin=state.profile?.role=="ADMIN"
    var group by rememberSaveable { mutableStateOf(if(admin) "" else "STUDENT") }
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf("") }
    var target by remember { mutableStateOf<Member?>(null) }
    var choice by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(false) }
    val rows=people.filter { (group.isBlank() || it.role==group) &&
        "${it.name} ${it.program} ${it.guides} ${it.id.take(8)}".contains(query.trim(),true) }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            Text(if(admin) "Gestión de usuarios" else "Seguimiento académico",style=MaterialTheme.typography.headlineSmall)
            if(admin) Box {
                OutlinedButton({filter=true}) { Text(roles[group] ?: "Todos los roles") }
                DropdownMenu(filter,{filter=false}) {
                    (listOf("")+roles.keys).forEach { key ->
                        DropdownMenuItem({Text(roles[key] ?: "Todos los roles")},{group=key;filter=false})
                    }
                }
            } else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(group=="STUDENT",{group="STUDENT"},{Text("Estudiantes")})
                FilterChip(group=="TEACHER",{group="TEACHER"},{Text("Profesores")})
            }
            OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Buscar por nombre o programa")},singleLine=true)
            Text("Resultados: ${rows.size}",Modifier.padding(top=8.dp))
        }
        items(rows,key={it.id}) { member ->
            ManagementCard {
                Text(member.name,style=MaterialTheme.typography.titleMedium)
                Text((roles[member.role] ?: member.role) + if(admin) " · ID ${member.id.take(8)}" else "")
                if(member.role=="TEACHER") Text("Estudiantes asignados: ${member.assigned}")
                if(member.role=="STUDENT") {
                    Text(member.program.ifBlank { "Sin programa asignado" })
                    Text("Guía: "+member.guides.ifBlank { "Sin asignar" })
                    val steps=member.steps
                    if(steps.isNotEmpty()) {
                        Text("${steps.approved()} de ${steps.size} aprobados · ${steps.size-steps.approved()} pendientes")
                        val progress by animateFloatAsState(steps.percent()/100f,label="Avance de hitos")
                LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth())
                        TextButton({expanded=if(expanded==member.id) "" else member.id}) {
                            Text(if(expanded==member.id) "Ocultar hitos" else "Ver avance por hito")
                        }
                        if(expanded==member.id) steps.forEach { step ->
                            Text(step.title,style=MaterialTheme.typography.titleSmall)
                            Text(if(step.status=="APPROVED") "Aprobado" else stages[step.status] ?: step.status,
                                color=MaterialTheme.colorScheme.primary)
                        }
                    } else Text("Sin hitos asignados")
                }
                if(admin && member.id!=state.profile?.id)
                    OutlinedButton({target=member;choice=member.role},enabled=!state.loading) { Text("Cambiar rol") }
                else if(admin) Text("Tu cuenta")
            }
        }
    }
    target?.let { person ->
        AlertDialog(onDismissRequest={target=null},title={Text("Cambiar rol de ${person.name}")},text={
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Rol actual: ${roles[person.role]}. Al confirmar cambiarán sus permisos.")
                roles.forEach { (key,label) ->
                    TextButton({choice=key}) { Text(if(choice==key) "✓ $label" else label) }
                }
            }
        },confirmButton={Button({vm.editRole(person,choice);target=null},enabled=choice!=person.role && !state.loading){Text("Confirmar")}},
        dismissButton={TextButton({target=null}){Text("Cancelar")}})
    }
}

@Composable
internal fun QuestionManager(state:EsucarUiState,vm:EsucarViewModel) {
    val list=state.dashboard?.questions ?: return Waiting(state)
    var query by rememberSaveable { mutableStateOf("") }
    var archived by rememberSaveable { mutableStateOf(false) }
    var edit by remember { mutableStateOf<Question?>(null) }
    var toggle by remember { mutableStateOf<Question?>(null) }
    val rows=list.filter { it.active!=archived && "${it.chapter} ${it.question} ${it.answer}".contains(query.trim(),true) }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            Text("Preguntas frecuentes",style=MaterialTheme.typography.headlineSmall)
            Button({edit=Question()},enabled=!state.loading) { Text("Nueva pregunta") }
            OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Buscar en las preguntas")},singleLine=true)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(!archived,{archived=false},{Text("Publicadas")})
                FilterChip(archived,{archived=true},{Text("Archivadas")})
            }
            Text("Resultados: ${rows.size}")
        }
        items(rows,key={it.id}) { q ->
            ManagementCard {
                Text(q.chapter,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                Text(q.question,style=MaterialTheme.typography.titleMedium)
                Text(q.answer)
                Row {
                    TextButton({edit=q},enabled=!state.loading){Text("Editar")}
                    TextButton({toggle=q},enabled=!state.loading){Text(if(q.active) "Archivar" else "Restaurar")}
                }
            }
        }
    }
    toggle?.let { q ->
        AlertDialog(onDismissRequest={toggle=null},title={Text(if(q.active) "¿Archivar pregunta?" else "¿Volver a publicar?")},
            text={Text(q.question)},confirmButton={Button({vm.saveQuestion(q.copy(active=!q.active)) {};toggle=null}){Text("Confirmar")}},
            dismissButton={TextButton({toggle=null}){Text("Cancelar")}})
    }
    edit?.let { q ->
        AlertDialog(onDismissRequest={if(!state.loading) edit=null},title={Text(if(q.id==0L) "Nueva pregunta" else "Editar pregunta")},
            text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                OutlinedTextField(q.chapter,{edit=q.copy(chapter=it)},label={Text("Capítulo")},isError=q.chapter.length>200)
                OutlinedTextField(q.question,{edit=q.copy(question=it)},label={Text("Pregunta")},isError=q.question.length>600)
                OutlinedTextField(q.answer,{edit=q.copy(answer=it)},label={Text("Respuesta")},minLines=3,maxLines=8,isError=q.answer.length>10000)
                if(!q.valid()) Text("Completa los tres campos. Máximos: 200, 600 y 10.000 caracteres.")
                state.error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
            }},confirmButton={Button({vm.saveQuestion(q){edit=null;archived=!q.active;query=""}},enabled=q.valid()&&!state.loading){
                Text(if(q.id==0L) "Publicar" else "Guardar")
            }},dismissButton={TextButton({edit=null},enabled=!state.loading){Text("Cancelar")}})
    }
}
