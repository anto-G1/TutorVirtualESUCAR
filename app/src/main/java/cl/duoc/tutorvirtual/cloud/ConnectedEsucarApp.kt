package cl.duoc.tutorvirtual.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

private val Ink = Color(0xFF283348)
private val Copper = Color(0xFF9D6958)
private val Cream = Color(0xFFF8F6F2)

@Composable
fun ConnectedEsucarApp() {
    if (!BuildSettings.configured) {
        Surface(color = Cream, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Card(shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("ESUCAR", style = MaterialTheme.typography.labelLarge, color = Copper)
                        Text("Conexión pendiente", style = MaterialTheme.typography.headlineMedium)
                        Text("Para usar la plataforma se debe configurar SUPABASE_URL y SUPABASE_PUBLISHABLE_KEY en local.properties. Esta versión no inicia sesiones ficticias.")
                    }
                }
            }
        }
        return
    }
    val context = LocalContext.current
    val repository = remember(context) { EsucarRepository(context.applicationContext) }
    val vm: EsucarViewModel = viewModel(factory = EsucarViewModel.Factory(repository))
    val state by vm.state.collectAsState()
    if (state.profile == null) {
        LoginPage(state.loading, state.error, vm::login)
    } else {
        AcademicShell(state, vm)
    }
}

@Composable
private fun LoginPage(loading: Boolean, error: String?, onLogin: (String,String) -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Box(
        modifier = Modifier.fillMaxSize().background(Cream).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(26.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("TUTOR VIRTUAL  /  ESUCAR", style = MaterialTheme.typography.labelMedium, color = Copper)
                Text("Tu trabajo, en orden.", style = MaterialTheme.typography.headlineMedium, color = Ink)
                Text("Accede con la cuenta asignada por tu institución. Tu rol se valida con la base de datos.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = email, onValueChange = { email = it.trim() },
                    label = { Text("Correo electrónico") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true, enabled = !loading, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("Contraseña") }, visualTransformation = PasswordVisualTransformation(),
                    singleLine = true, enabled = !loading, modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = { onLogin(email,password) },
                    enabled = !loading && email.contains("@") && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("Iniciar sesión")
                }
                Text("Acceso restringido a estudiantes y profesores guía autorizados.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AcademicShell(state: EsucarUiState, vm: EsucarViewModel) {
    val profile = state.profile ?: return
    val teacher = profile.role == "TEACHER"
    var selected by rememberSaveable { mutableStateOf(0) }
    var milestoneId by rememberSaveable { mutableLongStateOf(-1L) }
    val tabs = if (teacher) listOf("Inicio", "Revisiones", "Perfil") else listOf("Inicio", "Hitos", "Perfil")
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(shadowElevation = 2.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ESUCAR", fontWeight = FontWeight.Bold, color = Ink)
                        Text(if (teacher) "Portal del profesor guía" else "Portal del estudiante", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = vm::refresh, enabled = !state.loading) { Text("Actualizar") }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index; milestoneId = -1L },
                        icon = { Text(listOf("◈","▤","◉")[index]) },
                        label = { Text(tab) }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.error != null) MessageBanner(state.error, true)
            if (state.notice != null) MessageBanner(state.notice, false)
            when(selected) {
                0 -> HomePage(state, teacher, onOpenWork = { selected = 1 })
                1 -> if (teacher) TeacherPage(state, vm) else {
                    val current = state.milestones.firstOrNull { it.id == milestoneId }
                    if (current == null) MilestonesPage(state) { milestoneId = it.id }
                    else StudentDetailPage(current, state, vm, onBack = { milestoneId = -1L })
                }
                else -> ProfilePage(profile, vm)
            }
        }
    }
}

@Composable
private fun MessageBanner(message:String,isError:Boolean) {
    Surface(color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer) {
        Text(message, Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun IntroSection(kicker: String,title: String,subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(kicker.uppercase(), color = Copper, style = MaterialTheme.typography.labelMedium)
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HomePage(state:EsucarUiState, teacher:Boolean, onOpenWork:()->Unit) {
    val approved = state.submissions.count { it.status=="APPROVED" }
    LazyColumn(
        modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item { IntroSection("Tu espacio académico","Hola, " + (state.profile?.displayName ?: "usuario"),
            if (teacher) "Revisa los avances de tus estudiantes asignados." else "Organiza y continúa tu Trabajo de Título.") }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Ink), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(if (teacher) "ENTREGAS VISIBLES" else "TU PROGRESO", color = Color(0xFFE7B5A0), style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (teacher) "${state.submissions.size} entregables asignados"
                        else "$approved / ${state.milestones.size} hitos aprobados",
                        style = MaterialTheme.typography.headlineSmall, color = Color.White
                    )
                    Text("Información recibida desde PostgreSQL con permisos por usuario.", color = Color(0xFFE5E8EE))
                    FilledTonalButton(onClick = onOpenWork) {
                        Text(if (teacher) "Ver entregables" else "Consultar mis hitos")
                    }
                }
            }
        }
        item {
            DetailCard("Sesión autorizada", "Rol validado por el servidor: " +
                if (teacher) "profesor guía." else "estudiante.")
        }
        if (state.profile?.programId == null && !teacher) {
            item { DetailCard("Programa no asignado","Solicita a la persona administradora la asociación de tu cuenta a un programa académico.") }
        }
    }
}

@Composable
private fun DetailCard(title:String,subtitle:String) {
    Card(shape=RoundedCornerShape(18.dp), modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(title,style=MaterialTheme.typography.titleMedium)
            Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MilestonesPage(state:EsucarUiState,onOpen:(Milestone)->Unit) {
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item { IntroSection("Seguimiento","Mis hitos","Avances registrados en el servidor, asociados a tu cuenta.") }
        if(state.milestones.isEmpty()) item { DetailCard("Todavía no hay hitos","Revisa la asignación de tu programa o tu conexión con el servidor.") }
        items(state.milestones,key={it.id}) { milestone ->
            val current=state.submissions.firstOrNull { it.milestoneId==milestone.id && it.studentId==state.profile?.id }
            Card(modifier=Modifier.fillMaxWidth().clickable { onOpen(milestone) },shape=RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("ETAPA ${milestone.position}",style=MaterialTheme.typography.labelSmall,color=Copper)
                    Text(milestone.title,style=MaterialTheme.typography.titleLarge)
                    Text(milestone.description,maxLines=3,overflow=TextOverflow.Ellipsis)
                    Text(current?.status?.let(::statusLabel) ?: "Por iniciar",color=MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

private fun statusLabel(status:String):String = when(status) {
    "NOT_STARTED"->"Por iniciar";"IN_PROGRESS"->"En desarrollo";"SUBMITTED"->"Enviado a revisión"
    "APPROVED"->"Aprobado";"OBSERVED"->"Con observaciones";else->status
}

@Composable
private fun StudentDetailPage(milestone:Milestone,state:EsucarUiState,vm:EsucarViewModel,onBack:()->Unit) {
    val current=state.submissions.firstOrNull { it.milestoneId==milestone.id && it.studentId==state.profile?.id }
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { TextButton(onClick=onBack) { Text("← Volver a hitos") } }
        item { IntroSection("ETAPA ${milestone.position}",milestone.title,milestone.description) }
        item { DetailCard("Estado actual",current?.status?.let(::statusLabel) ?: "Por iniciar") }
        if(current?.status=="APPROVED") item { DetailCard("Hito aprobado","Solo un profesor guía puede modificar una aprobación.") }
        else {
            item { Text("Actualizar avance",style=MaterialTheme.typography.titleMedium) }
            item { Button(onClick={vm.updateMilestone(milestone.id,"NOT_STARTED")},enabled=!state.loading,modifier=Modifier.fillMaxWidth()) {Text("Marcar por iniciar")} }
            item { Button(onClick={vm.updateMilestone(milestone.id,"IN_PROGRESS")},enabled=!state.loading,modifier=Modifier.fillMaxWidth()) {Text("Marcar en desarrollo")} }
            item { Button(onClick={vm.updateMilestone(milestone.id,"SUBMITTED")},enabled=!state.loading,modifier=Modifier.fillMaxWidth()) {Text("Enviar a revisión")} }
            item { Text("La confirmación solo se muestra cuando el servidor acepta el cambio.",style=MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun TeacherPage(state:EsucarUiState,vm:EsucarViewModel) {
    var comments by remember { mutableStateOf(mapOf<String,String>()) }
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { IntroSection("Seguimiento docente","Revisiones","Solo se muestran entregables de estudiantes asignados.") }
        if(state.submissions.isEmpty()) item { DetailCard("Sin entregas asignadas","Pide al administrador la asignación de estudiantes.") }
        items(state.submissions,key={it.id}) { submission ->
            val student=state.students.firstOrNull { it.id==submission.studentId }
            Card(shape=RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(student?.displayName ?: "Estudiante asignado",style=MaterialTheme.typography.titleMedium)
                    Text("Hito ${submission.milestoneId} · ${statusLabel(submission.status)}")
                    if(submission.status in setOf("SUBMITTED","OBSERVED")) {
                        OutlinedTextField(
                            value=comments[submission.id].orEmpty(),
                            onValueChange={comments=comments+(submission.id to it.take(2000))},
                            label={Text("Observaciones para el estudiante")},
                            modifier=Modifier.fillMaxWidth(),minLines=2
                        )
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick={vm.review(submission.id,"OBSERVED",comments[submission.id].orEmpty())},
                                enabled=!state.loading
                            ) { Text("Observar") }
                            Button(
                                onClick={vm.review(submission.id,"APPROVED",comments[submission.id].orEmpty())},
                                enabled=!state.loading
                            ) { Text("Aprobar") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePage(profile:Profile,vm:EsucarViewModel) {
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { IntroSection("Cuenta académica","Mi perfil","Tu rol se determina mediante autorización del servidor.") }
        item { DetailCard("Nombre",profile.displayName) }
        item { DetailCard("Rol",if(profile.role=="TEACHER") "Profesor guía" else "Estudiante") }
        item { DetailCard("Programa",profile.programId?.toString() ?: "Por asignar") }
        item { OutlinedButton(onClick=vm::signOut,modifier=Modifier.fillMaxWidth()) { Text("Cerrar sesión") } }
    }
}
