package cl.duoc.tutorvirtual.cloud

import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.ui.text.style.TextAlign
import cl.duoc.tutorvirtual.ui.theme.AppearanceMode
import cl.duoc.tutorvirtual.ui.theme.EsucarColors
import cl.duoc.tutorvirtual.ui.theme.LocalEsucarIsDark
import cl.duoc.tutorvirtual.ui.theme.AppearancePreference
import cl.duoc.tutorvirtual.ui.components.StatusBadge
import cl.duoc.tutorvirtual.ui.components.statusKind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
private fun accentText() = if (LocalEsucarIsDark.current) EsucarColors.DarkAccent else EsucarColors.LightAccentText

@Composable
fun ConnectedEsucarApp(appearance: AppearancePreference) {
    if (!BuildSettings.configured) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Card(shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("ESUCAR", style = MaterialTheme.typography.labelLarge, color = accentText())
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
        LoginPage(state.loading, state.error, vm::access)
    } else {
        AcademicShell(state, vm, appearance)
    }
}

@Composable
private fun LoginPage(loading:Boolean, error:String?, submit:(Access,String,String,String,(Access)->Unit)->Unit) {
    var mode by rememberSaveable { mutableStateOf(Access.LOGIN) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeatPassword by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var notice by rememberSaveable { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    fun change(next:Access) {
        mode=next
        repeatPassword=""
        password=""
        code=""
        attempted=false
        sent=false
        notice=""
    }
    val badEmail = !AccessRules.email(email)
    val badPass = !AccessRules.password(mode,password)
    val verifying=mode==Access.RESET || mode==Access.CONFIRM
    val creating=mode==Access.REGISTER || mode==Access.RESET
    val mismatch=creating && repeatPassword!=password
    val badCode=verifying && verificationFields(code,email,if(mode==Access.RESET) "recovery" else "signup",BuildSettings.url)==null
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),contentAlignment=Alignment.Center) {
        Card(Modifier.widthIn(max=480.dp).fillMaxWidth().animateContentSize(),shape=RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("TUTOR VIRTUAL  /  ESUCAR",style=MaterialTheme.typography.labelMedium,color=accentText())
                Text(if(mode==Access.LOGIN) "Tu trabajo, en orden." else mode.label,style=MaterialTheme.typography.headlineMedium)
                if(mode==Access.REGISTER) Text("Usa tu correo institucional. El registro crea un perfil de estudiante.")
                if(mode==Access.RECOVER) Text("Cuando llegue el correo, mantén pulsado el botón y elige Copiar enlace. No lo abras. Vuelve aquí y pega el enlace.")
                AnimatedVisibility(notice.isNotEmpty()) { Text(notice) }
                if(verifying) Text("No abras el botón del correo. Mantén pulsado, elige Copiar enlace y pégalo aquí. También puedes usar el código. Si ya abriste el enlace, solicita otro.")
                OutlinedTextField(email,{email=it.trim()},label={Text("Correo electrónico")},singleLine=true,
                    enabled=!loading,modifier=Modifier.fillMaxWidth(),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email),isError=attempted && badEmail,
                    supportingText={if(attempted && badEmail) Text("⚠ Ingresa un correo válido.")})
                if(verifying) OutlinedTextField(code,{code=it.trim()},label={Text("Código o enlace del correo")},visualTransformation=PasswordVisualTransformation(),
                    enabled=!loading,singleLine=true,modifier=Modifier.fillMaxWidth(),isError=attempted && badCode,
                    supportingText={if(attempted && badCode) Text("⚠ Revisa el código o el enlace.")})
                if(mode!=Access.RECOVER && mode!=Access.CONFIRM) OutlinedTextField(password,{password=it},label={Text(if(mode==Access.RESET) "Nueva contraseña" else "Contraseña")},
                    visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
                    singleLine=true,enabled=!loading,modifier=Modifier.fillMaxWidth(),isError=attempted && badPass,
                    supportingText={if(attempted && badPass) Text(if(mode==Access.LOGIN) "⚠ Ingresa tu contraseña." else "⚠ Usa al menos 8 caracteres.")})
                if(creating) OutlinedTextField(repeatPassword,{repeatPassword=it},label={Text("Repite la contraseña")},
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
                    visualTransformation=PasswordVisualTransformation(),singleLine=true,enabled=!loading,
                    modifier=Modifier.fillMaxWidth(),isError=attempted && mismatch,
                    supportingText={if(attempted && mismatch) Text("⚠ Las contraseñas no coinciden.")})
                AnimatedVisibility(sent && error!=null) { Text(error.orEmpty(),color=MaterialTheme.colorScheme.error) }
                Button(onClick={
                    attempted=true
                    if(!badEmail && !badPass && !badCode && !mismatch) {
                        sent=true
                        submit(mode,email,password,code) { previous ->
                            change(when(previous) { Access.RECOVER -> Access.RESET; Access.REGISTER -> Access.CONFIRM; else -> Access.LOGIN })
                            notice=when(previous) {
                                Access.REGISTER -> "Revisa tu correo. Si ya confirmaste tu cuenta, vuelve a iniciar sesión."
                                Access.CONFIRM -> "Cuenta confirmada. Inicia sesión."
                                Access.RECOVER -> "Si la cuenta existe, revisa tu correo."
                                else -> "Contraseña actualizada. Inicia sesión."
                            }
                        }
                    }
                },enabled=!loading,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
                    if(loading) CircularProgressIndicator(Modifier.size(20.dp)) else Text(mode.label)
                }
                if(mode==Access.LOGIN) {
                    TextButton({change(Access.REGISTER)},enabled=!loading){Text("Crear cuenta")}
                    TextButton({change(Access.CONFIRM)},enabled=!loading){Text("Ya tengo el correo de confirmación")}
                    TextButton({change(Access.RESET)},enabled=!loading){Text("Ya tengo el correo de recuperación")}
                    TextButton({change(Access.RECOVER)},enabled=!loading){Text("Olvidé mi contraseña")}
                } else TextButton({change(Access.LOGIN)},enabled=!loading){Text("Volver al inicio de sesión")}
            }
        }
    }
}
@Composable
private fun AcademicShell(state: EsucarUiState, vm: EsucarViewModel, appearance: AppearancePreference) {
    val profile = state.profile ?: return
    val teacher = profile.role == "TEACHER"
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var milestoneId by rememberSaveable { mutableLongStateOf(-1L) }
    val portal = Portal.forRole(profile.role)
    val labels = listOf("Inicio", if (teacher) "Revisiones" else "Hitos", "FAQ", "Calendario", "Perfil", "Inicio", if (profile.role=="ADMIN") "Usuarios" else "Seguimiento")
    val icons = listOf(Icons.Filled.Home, Icons.Filled.List, Icons.Filled.HelpOutline, Icons.Filled.DateRange, Icons.Filled.Person, Icons.Filled.Home, Icons.Filled.List)
    val tabs = portal.routes.map { labels[it] }
    val navIcons = portal.routes.map { icons[it] }
    val select: (Int) -> Unit = { index ->
        selected = index
        milestoneId = -1L
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 720.dp

        @Composable
        fun contentArea() {
            Column(Modifier.fillMaxSize()) {
                AnimatedVisibility(state.loading) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (state.error != null) MessageBanner(state.error, true)
                if (state.notice != null) MessageBanner(state.notice, false)
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.fillMaxSize().widthIn(max = 1060.dp)) {
                        when (portal.route(selected)) {
                            0 -> HomePage(state, teacher, onOpenWork = { select(1) })
                            1 -> if (teacher) TeacherPage(state, vm) else {
                                if (isTablet) {
                                    Row(Modifier.fillMaxSize()) {
                                        Box(Modifier.weight(1f)) {
                                            MilestonesPage(state, selectedId = milestoneId) { milestoneId = it.id }
                                        }
                                        VerticalDivider()
                                        Box(Modifier.weight(1.15f)) {
                                            val current = state.milestones.firstOrNull { it.id == milestoneId }
                                            if (current == null) {
                                                Box(Modifier.fillMaxSize().padding(24.dp),
                                                    contentAlignment = Alignment.Center) {
                                                    DetailCard("Selecciona un hito",
                                                        "Elige una etapa en la lista para revisar sus detalles y registrar avances.")
                                                }
                                            } else StudentDetailPage(current,state,vm,onBack={milestoneId=-1L},showBack=true)
                                        }
                                    }
                                } else {
                                    val current = state.milestones.firstOrNull { it.id == milestoneId }
                                    if(current == null) MilestonesPage(state, selectedId = milestoneId) { milestoneId = it.id }
                                    else StudentDetailPage(current,state,vm,onBack={milestoneId=-1L})
                                }
                            }
                            5 -> DashboardPage(state, select)
                            6 -> PeoplePage(state, vm)
                            2 -> if (profile.role=="ADMIN") QuestionManager(state,vm) else FaqRemotePage(state)
                            3 -> CalendarRemotePage(state, vm)
                            else -> ProfilePage(profile,state.programs,vm,appearance)
                        }
                    }
                }
            }
        }

        if (isTablet) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier=Modifier.width(112.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(Modifier.height(14.dp))
                    tabs.forEachIndexed { index, tab ->
                        NavigationRailItem(
                            selected = selected == index,
                            onClick = { select(index) },
                            icon = { Icon(navIcons[index],contentDescription=null,modifier=Modifier.size(24.dp)) },
                            label = { Text(tab) },
                            alwaysShowLabel = true,
                            modifier = Modifier.heightIn(min=66.dp)
                        )
                    }
                }
                VerticalDivider()
                Scaffold(
                    modifier=Modifier.weight(1f),
                    containerColor=MaterialTheme.colorScheme.background,
                    topBar = { AcademicHeader(portal.heading, state.loading, vm::refresh) }
                ) { padding -> Box(Modifier.fillMaxSize().padding(padding)) { contentArea() } }
            }
        } else {
            Scaffold(
                containerColor=MaterialTheme.colorScheme.background,
                topBar={ AcademicHeader(portal.heading,state.loading,vm::refresh) },
                bottomBar={
                    NavigationBar {
                        tabs.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected=selected==index,
                                onClick={select(index)},
                                icon={Icon(navIcons[index],contentDescription=null,modifier=Modifier.size(24.dp))},
                                label={Text(tab)}
                            )
                        }
                    }
                }
            ) { padding -> Box(Modifier.fillMaxSize().padding(padding)) { contentArea() } }
        }
    }
}

@Composable
private fun AcademicHeader(portal:String, loading:Boolean, onRefresh:()->Unit) {
    Surface(shadowElevation=1.dp) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=18.dp, vertical=10.dp),
            horizontalArrangement=Arrangement.SpaceBetween,
            verticalAlignment=Alignment.CenterVertically
        ) {
            Column {
                Text("ESUCAR",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
                Text(portal,
                    style=MaterialTheme.typography.labelSmall,
                    color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick=onRefresh,enabled=!loading,modifier=Modifier.heightIn(min=48.dp)) {
                Text("Actualizar")
            }
        }
    }
}

@Composable
private fun MessageBanner(message:String,isError:Boolean) {
    val dark=LocalEsucarIsDark.current
    val background=when {
        isError -> MaterialTheme.colorScheme.errorContainer
        dark -> EsucarColors.SuccessBgDark
        else -> EsucarColors.SuccessBgLight
    }
    val foreground=when {
        isError -> MaterialTheme.colorScheme.onErrorContainer
        dark -> EsucarColors.SuccessTextDark
        else -> EsucarColors.SuccessTextLight
    }
    Surface(color=background) {
        Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(if(isError) "!" else "✓",color=foreground,fontWeight=FontWeight.Bold)
            Text(message,style=MaterialTheme.typography.bodySmall,color=foreground)
        }
    }
}

@Composable
private fun IntroSection(kicker: String,title: String,subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(kicker.uppercase(), color = accentText(), style = MaterialTheme.typography.labelMedium)
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HomePage(state:EsucarUiState, teacher:Boolean, onOpenWork:()->Unit) {
    val approved = state.submissions.count { it.status == "APPROVED" }
    val pending = state.submissions.count { it.status == "SUBMITTED" || it.status == "OBSERVED" }
    val inProgress = state.submissions.count { it.status == "IN_PROGRESS" }
    val displayName = state.profile?.displayName?.trim().orEmpty()
    val name = displayName.takeUnless { it.isBlank() || it.equals("usuario",ignoreCase=true) }
        ?: if (teacher) "Profesor guía" else "Estudiante"
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            IntroSection("Tu espacio académico", "Hola, $name",
                if (teacher) "Revisa los avances y evaluaciones de tus estudiantes."
                else "Organiza tus etapas y prepara tu trabajo de título.")
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(26.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(if (teacher) "SEGUIMIENTO DOCENTE" else "TU PROGRESO ACADÉMICO",
                        color=MaterialTheme.colorScheme.onPrimary,
                        style=MaterialTheme.typography.labelLarge)
                    Text(
                        if (teacher) "${state.submissions.size} entregables de estudiantes asignados"
                        else "$approved de ${state.milestones.size} hitos aprobados",
                        color=MaterialTheme.colorScheme.onPrimary,
                        style=MaterialTheme.typography.headlineSmall
                    )
                    if (!teacher && state.milestones.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { approved.toFloat() / state.milestones.size.toFloat() },
                            modifier=Modifier.fillMaxWidth().height(8.dp),
                            color=MaterialTheme.colorScheme.secondary,
                            trackColor=MaterialTheme.colorScheme.onPrimary.copy(alpha=0.25f)
                        )
                    }
                    Text(
                        if (teacher) "Consulta únicamente las entregas de estudiantes asignados."
                        else "Tus avances se conservan en tu cuenta para continuar en otro dispositivo.",
                        style=MaterialTheme.typography.bodyMedium,
                        color=MaterialTheme.colorScheme.onPrimary
                    )
                    FilledTonalButton(onClick=onOpenWork,modifier=Modifier.heightIn(min=48.dp)) {
                        Text(if(teacher) "Revisar entregables" else "Continuar con mis hitos")
                    }
                }
            }
        }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 580.dp
                if (wide) {
                    Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.weight(1f)) {
                            DetailCard(if (teacher) "Entregas por revisar" else "Hitos en desarrollo",
                                if (teacher) "$pending entregas enviadas u observadas"
                                else "$inProgress hitos activos")
                        }
                        Box(Modifier.weight(1f)) {
                            DetailCard(if (teacher) "Evaluaciones realizadas" else "Hitos aprobados",
                                "$approved confirmados")
                        }
                    }
                } else {
                    Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
                        DetailCard(if (teacher) "Entregas por revisar" else "Hitos en desarrollo",
                            if (teacher) "$pending entregas enviadas u observadas" else "$inProgress hitos activos")
                        DetailCard(if (teacher) "Evaluaciones realizadas" else "Hitos aprobados",
                            "$approved confirmados")
                    }
                }
            }
        }
        item {
            DetailCard("Apoyo metodológico",
                "${state.faq.size} preguntas y respuestas disponibles en la sección FAQ, con su documento de origen.")
        }
        item {
            DetailCard("Planificación institucional",
                if (state.institutionalEvents.isNotEmpty())
                    "${state.institutionalEvents.size} actividades generales de 2026 disponibles en Calendario."
                else "Consulta el calendario académico para conocer las actividades publicadas.")
        }
        if (state.profile?.programId == null && !teacher) {
            item { DetailCard("Programa no asignado",
                "Pide al administrador académico que asocie esta cuenta a tu programa.") }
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
private fun MilestonesPage(state:EsucarUiState,selectedId:Long = -1L,onOpen:(Milestone)->Unit) {
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item { IntroSection("Seguimiento","Mis hitos","Avances registrados en el servidor, asociados a tu cuenta.") }
        if(state.milestones.isEmpty()) item { DetailCard("Todavía no hay hitos","Revisa la asignación de tu programa o tu conexión con el servidor.") }
        items(state.milestones,key={it.id}) { milestone ->
            val current=state.submissions.firstOrNull { it.milestoneId==milestone.id && it.studentId==state.profile?.id }
            Card(modifier=Modifier.fillMaxWidth().clickable { onOpen(milestone) },shape=RoundedCornerShape(18.dp), colors=CardDefaults.cardColors(containerColor=if (milestone.id==selectedId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),border=if(milestone.id==selectedId) androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.primary) else null) {
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("ETAPA ${milestone.position}",style=MaterialTheme.typography.labelSmall,color=accentText())
                    Text(milestone.title,style=MaterialTheme.typography.titleLarge)
                    Text(milestone.description,maxLines=3,overflow=TextOverflow.Ellipsis)
                    StatusBadge(statusKind(current?.status))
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
private fun StudentDetailPage(milestone:Milestone,state:EsucarUiState,vm:EsucarViewModel,onBack:()->Unit,showBack:Boolean=false) {
    val current=state.submissions.firstOrNull { it.milestoneId==milestone.id && it.studentId==state.profile?.id }
    val evidence = remember(state.files,current?.id) { state.files.filter { it.submissionId == current?.id } }
    val history = remember(state.reviews,current?.id) { state.reviews.filter { it.submissionId == current?.id } }
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        if (showBack) item { TextButton(onClick=onBack,modifier=Modifier.heightIn(min=48.dp)) { Text("← Volver a mis hitos") } }
        item { IntroSection("ETAPA ${milestone.position}",milestone.title,milestone.description) }
        item { Card(shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) { Text("Estado actual",style=MaterialTheme.typography.titleMedium); StatusBadge(statusKind(current?.status)) } } }
        item {
            Card(shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Text("Documentos de la entrega",style=MaterialTheme.typography.titleMedium)
                    EvidenceList(evidence,vm)
                    EvidencePicker(current,vm,state.loading)
                }
            }
        }
        item {
            Card(shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text("Historial de evaluaciones",style=MaterialTheme.typography.titleMedium)
                    ReviewHistory(history)
                }
            }
        }
        if(current?.status=="APPROVED") item { DetailCard("Hito aprobado","La entrega quedó cerrada y no admite cambios. Si requiere una rectificación, solicita el procedimiento académico correspondiente.") }
        else if(current?.status=="SUBMITTED") item { DetailCard("Entrega en revisión","El docente guía revisará tu avance. Podrás adjuntar una nueva versión cuando registre observaciones.") }
        else {
            item { Text("Actualizar avance",style=MaterialTheme.typography.titleMedium) }
            item { OutlinedButton(onClick={vm.updateMilestone(milestone.id,"NOT_STARTED")},enabled=!state.loading && current?.status!="NOT_STARTED",modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text("Marcar por iniciar")} }
            item { OutlinedButton(onClick={vm.updateMilestone(milestone.id,"IN_PROGRESS")},enabled=!state.loading && current?.status!="IN_PROGRESS",modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text("Marcar en desarrollo")} }
            item { Button(onClick={vm.updateMilestone(milestone.id,"SUBMITTED")},enabled=!state.loading && current?.status!="SUBMITTED",modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {Text("Enviar a revisión")} }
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
                    Text(student?.displayName?.takeUnless { it.isBlank() || it.equals("Usuario",ignoreCase=true) } ?: "Estudiante asignado",style=MaterialTheme.typography.titleMedium)
                    Text(
                        state.milestones.firstOrNull { it.id == submission.milestoneId }?.title ?: "Hito ${submission.milestoneId}",
                        style=MaterialTheme.typography.bodyMedium
                    )
                    StatusBadge(statusKind(submission.status))
                    Text("Documentos adjuntos",style=MaterialTheme.typography.titleSmall)
                    EvidenceList(state.files.filter { it.submissionId==submission.id },vm)
                    Text("Historial de revisiones",style=MaterialTheme.typography.titleSmall)
                    ReviewHistory(state.reviews.filter { it.submissionId==submission.id })
                    if(submission.status=="OBSERVED") {
                        Text(
                            "En espera de una versión corregida del estudiante.",
                            style=MaterialTheme.typography.bodySmall,
                            color=MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if(submission.status=="SUBMITTED") {
                        OutlinedTextField(
                            value=comments[submission.id].orEmpty(),
                            onValueChange={comments=comments+(submission.id to it.take(2000))},
                            label={Text("Observaciones para el estudiante")},
                            supportingText={Text("${comments[submission.id].orEmpty().length}/2000")},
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
private fun ProfilePage(profile:Profile,programs:List<AcademicProgram>,vm:EsucarViewModel,appearance:AppearancePreference) {
    LazyColumn(contentPadding=PaddingValues(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { IntroSection("Cuenta académica","Mi perfil","Tu rol se determina mediante autorización del servidor.") }
        item { PasswordEditor(vm) }
        item { DetailCard("Nombre",profile.displayName.takeUnless { it.isBlank() || it.equals("Usuario",ignoreCase=true) } ?: "Nombre pendiente de actualización") }
        item {
            var name by rememberSaveable(profile.id, profile.displayName) { mutableStateOf(profile.displayName) }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre visible") },
                    isError = name.trim().length !in 1..100,
                    supportingText={Text(if(name.trim().length !in 1..100) "⚠ Ingresa entre 1 y 100 caracteres." else "${name.trim().length}/100")},
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(onClick = { vm.updateName(name) },
                enabled = name.trim() != profile.displayName && name.trim().length in 1..100) {
                Text("Guardar nombre")
            }
        }
        item {
            DetailCard("Rol", when (profile.role) {
                "STUDENT" -> "Estudiante"
                "TEACHER" -> "Profesor guía"
                "COORDINATOR" -> "Coordinación"
                "ADMIN" -> "Administración"
                else -> profile.role
            })
        }
        item { val program = programs.firstOrNull { it.id == profile.programId }; DetailCard("Programa", program?.let { "${it.name} · Promoción ${it.cohort}" } ?: if (profile.programId == null) "Por asignar" else "Programa académico no disponible") }
        item { Text("Apariencia",style=MaterialTheme.typography.titleMedium) }
        item { Text("Elige la visualización más cómoda para estudiar. Automático sigue la configuración de tu teléfono.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                AppearanceMode.entries.forEach { mode ->
                    Surface(
                        onClick = { appearance.chooseMode(mode) },
                        modifier=Modifier.fillMaxWidth().heightIn(min=56.dp),
                        shape=RoundedCornerShape(14.dp),
                        color=if (appearance.mode==mode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=14.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                            Text(mode.label,style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurface)
                            if (appearance.mode==mode) Text("✓ Seleccionado",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
        item { OutlinedButton(onClick=vm::signOut,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) { Text("Cerrar sesión") } }
    }
}

/** La búsqueda muestra únicamente registros publicados en la API institucional. */
@Composable
private fun FaqRemotePage(state: EsucarUiState) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedChapter by rememberSaveable { mutableStateOf("Todos") }
    val chapters = remember(state.faq) { listOf("Todos") + state.faq.map { it.chapter }.distinct() }
    val results = remember(state.faq,query,selectedChapter) {
        state.faq.filter {
            (selectedChapter == "Todos" || it.chapter == selectedChapter) &&
            (query.isBlank() || it.question.contains(query, ignoreCase=true) ||
                it.answer.contains(query, ignoreCase=true) ||
                it.chapter.contains(query, ignoreCase=true))
        }
    }
    LazyColumn(
        modifier=Modifier.fillMaxSize(),
        contentPadding=PaddingValues(24.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)
    ) {
        item {
            IntroSection("Consulta académica", "Preguntas frecuentes",
                "Orientaciones de la guía metodológica para escribir y preparar tu defensa.")
        }
        item {
            Text(
                "Las respuestas son orientaciones generales: prevalecen la pauta de tu programa y las indicaciones de tu profesor guía.",
                style=MaterialTheme.typography.bodyMedium,
                color=MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            OutlinedTextField(
                value=query, onValueChange={query=it},
                label={Text("Buscar preguntas o respuestas")},
                singleLine=true, modifier=Modifier.fillMaxWidth(),
                shape=RoundedCornerShape(14.dp)
            )
        }
        if (state.faq.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement=Arrangement.spacedBy(8.dp)
                ) {
                    chapters.forEach { chapter ->
                        FilterChip(
                            selected=selectedChapter==chapter,
                            onClick={ selectedChapter=chapter },
                            label={ Text(chapter.removePrefix("Capítulo "),maxLines=1) },
                            modifier=Modifier.heightIn(min=48.dp)
                        )
                    }
                }
            }
            item {
                Text(
                    "${results.size} preguntas encontradas",
                    style=MaterialTheme.typography.bodySmall,
                    color=MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (state.faq.isEmpty() && (state.loading || state.error != null)) {
            item { Text(if (state.loading) "Consultando preguntas…" else "Pulsa Actualizar para volver a consultar las preguntas.") }
        } else if (state.faq.isEmpty()) {
            item { DetailCard("Sin preguntas publicadas",
                "La guía aparecerá aquí cuando sus preguntas y respuestas estén disponibles en Supabase.") }
        } else if (results.isEmpty()) {
            item { DetailCard("Sin coincidencias", "Cambia el capítulo o prueba otra palabra.") }
        }
        items(results,key={it.id}) { entry ->
            var expanded by rememberSaveable(entry.id) { mutableStateOf(false) }
            Card(
                modifier=Modifier.fillMaxWidth(),
                onClick={expanded=!expanded},
                shape=RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(entry.chapter,style=MaterialTheme.typography.labelMedium,color=accentText())
                    Text(entry.question,style=MaterialTheme.typography.titleMedium)
                    if (expanded) {
                        Text(entry.answer,style=MaterialTheme.typography.bodyMedium)
                        HorizontalDivider()
                        Text(
                            "Fuente: Guía metodológica ESUCAR" +
                            (entry.sourcePage?.let { " · Página $it" } ?: ""),
                            style=MaterialTheme.typography.bodySmall,
                            color=MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("Toca para consultar la respuesta",
                            style=MaterialTheme.typography.bodySmall,
                            color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Separa fechas por programa del calendario general histórico de 2026. */
@Composable
private fun CalendarRemotePage(state: EsucarUiState, vm: EsucarViewModel) {
    val onRefresh = vm::refresh
    val holidayVm: ChileHolidayViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val holidays by holidayVm.state.collectAsState()
    val programId = state.profile?.programId
    val management = state.profile?.role in setOf("COORDINATOR", "ADMIN")
    val managed = state.institutionalEvents.filter { it.sourceDocument == MANAGED_EVENT_SOURCE }
    val programDates = state.calendar.filter { programId != null && it.programId == programId }
    val generalDates = state.institutionalEvents.filter { it.academicYear == 2026 && it.sourceDocument != MANAGED_EVENT_SOURCE }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            IntroSection(
                "Planificación", "Calendario académico",
                when (state.profile?.role) {
                    "ADMIN" -> "Puedes crear, editar y eliminar eventos de gestión."
                    "COORDINATOR" -> "Puedes crear y editar eventos de gestión. Solo Administración puede eliminarlos."
                    else -> "Consulta los hitos de tu programa y las actividades institucionales publicadas."
                }
            )
        }
        if (management) item { ManagedCalendar(state, managed, vm) }
        if (!management || programId != null) {
            item {
                Text(
                    "Fechas sujetas a modificaciones por la Escuela. Confirma cualquier entrega con tu profesor guía.",
                    style=MaterialTheme.typography.bodyMedium,
                    color=MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                Text("Mi programa", style=MaterialTheme.typography.titleLarge)
            }
            if (programDates.isEmpty()) {
                item {
                    DetailCard(
                        "Sin fechas particulares confirmadas",
                        "No existen fechas cargadas para este programa. Esto no significa que no haya entregas pendientes."
                    )
                }
            } else {
                items(programDates, key = { "program_${it.id}" }) { event ->
                    CalendarItemCard(
                        title=event.title, start=event.startsOn, end=event.endsOn,
                        note=event.note,
                        source=event.sourceDocument
                    )
                }
            }

        }
        item { Spacer(Modifier.height(8.dp)) }
        item {
            Text("Actividades institucionales · 2026",
                style=MaterialTheme.typography.titleLarge)
        }
        item {
            Text(
                "Calendario general del año 2026: se presenta como referencia documental, no como calendario vigente de 2027 ni como plazo individual.",
                color=MaterialTheme.colorScheme.onSurfaceVariant,
                style=MaterialTheme.typography.bodySmall
            )
        }
        if (generalDates.isEmpty() && (state.loading || state.error != null)) {
            item { Text(if (state.loading) "Consultando calendario…" else "Pulsa Actualizar para volver a consultar las actividades.") }
        } else if (generalDates.isEmpty()) {
            item {
                Card(
                    shape=RoundedCornerShape(22.dp),
                    modifier=Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier=Modifier.fillMaxWidth().padding(26.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp),
                        horizontalAlignment=Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.EventBusy, contentDescription=null,
                            modifier=Modifier.size(36.dp),
                            tint=MaterialTheme.colorScheme.primary
                        )
                        Text("Calendario institucional aún no publicado",
                            style=MaterialTheme.typography.titleMedium,
                            textAlign=TextAlign.Center)
                        Text(
                            "Los eventos de 2026 aparecerán aquí cuando la migración correspondiente esté aplicada en Supabase.",
                            style=MaterialTheme.typography.bodyMedium,
                            textAlign=TextAlign.Center,
                            color=MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick=onRefresh, enabled=!state.loading,
                            modifier=Modifier.heightIn(min=48.dp)
                        ) { Text("Actualizar calendario") }
                    }
                }
            }
        } else {
            items(generalDates, key = { "general_${it.id}" }) { event ->
                CalendarItemCard(
                    title=event.title, start=event.startsOn, end=event.endsOn,
                    note=event.note, source=event.sourceDocument
                )
            }
        }
        if (!management && managed.isNotEmpty()) item { ManagedCalendar(state, managed, vm) }
        item {
            Text("Feriados nacionales · ${holidayVm.year}", style = MaterialTheme.typography.titleLarge)
        }
        when {
            holidays.loading -> item { Text("Consultando feriados…") }
            holidays.failed -> item {
                Column {
                    Text("No fue posible consultar los feriados.")
                    OutlinedButton(onClick = holidayVm::reload) { Text("Reintentar") }
                }
            }
            holidays.holidays.isEmpty() -> item { Text("La fuente no informó feriados nacionales.") }
        }
        items(holidays.holidays) { holiday ->
            CalendarItemCard(
                title = holiday.name,
                start = holiday.date.toString(),
                end = null,
                note = null,
                source = "Nager.Date"
            )
        }
    }
}

@Composable
private fun CalendarItemCard(
    title:String, start:String, end:String?, note:String?, source:String
) {
    Card(
        modifier=Modifier.fillMaxWidth(),
        shape=RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(title,style=MaterialTheme.typography.titleMedium)
            Text(
                if (end.isNullOrBlank() || start == end) formatEsucarDate(start) else "${formatEsucarDate(start)} — ${formatEsucarDate(end)}",
                color=MaterialTheme.colorScheme.primary,
                style=MaterialTheme.typography.titleSmall
            )
            if (!note.isNullOrBlank()) {
                Text(note, style=MaterialTheme.typography.bodyMedium)
            }
            Text(
                "Fuente: $source",
                color=MaterialTheme.colorScheme.onSurfaceVariant,
                style=MaterialTheme.typography.bodySmall
            )
        }
    }
}

private val esucarDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-CL"))
private fun formatEsucarDate(iso: String): String = runCatching { LocalDate.parse(iso).format(esucarDateFormat) }.getOrDefault(iso)

@Composable
private fun PasswordEditor(vm:EsucarViewModel) {
    val ui by vm.state.collectAsState()
    var open by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var tried by remember { mutableStateOf(false) }
    fun close() { first="";second="";tried=false;open=false }
    OutlinedButton({open=true},enabled=!ui.loading) { Text("Cambiar contraseña") }
    if(!open) return
    val short=!AccessRules.password(Access.RESET,first)
    val mismatch=first!=second
    AlertDialog(onDismissRequest={if(!ui.loading) close()},title={Text("Cambiar contraseña")},
        text={Column(Modifier.verticalScroll(rememberScrollState()).animateContentSize()) {
            Text("Elige una contraseña nueva de al menos 8 caracteres.")
            OutlinedTextField(first,{first=it},label={Text("Nueva contraseña")},
                visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
                enabled=!ui.loading,singleLine=true,isError=first.isNotEmpty() && short,
                supportingText={if(first.isNotEmpty() && short) Text("⚠ Mínimo 8 caracteres.")})
            OutlinedTextField(second,{second=it},label={Text("Repite la contraseña")},
                visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
                enabled=!ui.loading,singleLine=true,isError=second.isNotEmpty() && mismatch,
                supportingText={if(second.isNotEmpty() && mismatch) Text("⚠ Las contraseñas no coinciden.")})
            if(tried && ui.error!=null) Text(ui.error.orEmpty(),color=MaterialTheme.colorScheme.error)
        }},
        confirmButton={Button({tried=true;vm.changePassword(first,second){close()}},enabled=!short&&!mismatch&&!ui.loading){Text("Guardar contraseña")}},
        dismissButton={TextButton({close()},enabled=!ui.loading){Text("Cancelar")}})
}
