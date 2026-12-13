package cl.duoc.tutorvirtual.cloud

import androidx.lifecycle.ViewModel
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class EsucarUiState(
    val dashboard: Dashboard?=null,
    val loading: Boolean=true,
    val profile: Profile?=null,
    val milestones: List<Milestone> = emptyList(),
    val programs: List<AcademicProgram> = emptyList(),
    val submissions: List<Submission> = emptyList(),
    val files: List<SubmissionFile> = emptyList(),
    val reviews: List<ReviewEntry> = emptyList(),
    val students: List<Profile> = emptyList(),
    val faq: List<FaqEntry> = emptyList(),
    val calendar: List<CalendarEntry> = emptyList(),
    val institutionalEvents: List<InstitutionalEvent> = emptyList(),
    val error: String?=null,
    val notice: String?=null
)

private fun userError(t: Throwable): String = when(t) {
    is HttpException -> when(t.code()) {
        400,401 -> "Credenciales incorrectas o sesión expirada."
        403 -> "No tienes autorización para esta acción."
        429 -> "Demasiados intentos. Espera antes de volver a intentarlo."
        422 -> "Revisa el correo y los requisitos de la contraseña."
        409 -> "Se detectó un conflicto. Actualiza la información."
        else -> "El servidor devolvió un error (" + t.code() + ")."
    }
    is IOException -> "No hay conexión con el servidor."
    else -> t.message?.take(150) ?: "No fue posible completar la operación."
}

class EsucarViewModel(private val repo: EsucarRepository): ViewModel() {
    private val mutable=MutableStateFlow(EsucarUiState())
    val state=mutable.asStateFlow()
    init { if(repo.hasSession()) load() else mutable.update { it.copy(loading=false) } }

    private fun execute(block: suspend()->Unit) {
        viewModelScope.launch {
            mutable.update { it.copy(loading=true,error=null,notice=null) }
            try { block() }
            catch(e:Exception) { mutable.update { it.copy(error=userError(e)) } }
            finally { mutable.update { it.copy(loading=false) } }
        }
    }

    internal fun access(mode:Access,email:String,password:String,code:String,done:(Access)->Unit) {
        if (mode == Access.LOGIN) { login(email,password); return }
        execute {
            try { repo.account(mode,email,password,code) }
            catch(e:HttpException) {
                if(mode in setOf(Access.RESET,Access.CONFIRM) && e.code() in listOf(400,401,403))
                    throw IllegalArgumentException("El código o enlace no es válido o ha vencido. Solicita otro correo.")
                throw e
            }
            done(mode)
        }
    }

    fun login(email:String,password:String)=execute {
        val profile=repo.signIn(email,password)
        mutable.update { it.copy(profile=profile) }
        refreshLists()
    }

    fun load()=execute {
        mutable.update { it.copy(profile=repo.currentProfile()) }
        refreshLists()
    }

    private suspend fun refreshManagement(profile: Profile) = kotlinx.coroutines.supervisorScope {
        val failed = mutableListOf<String>()
        suspend fun section(label: String, read: suspend () -> (EsucarUiState) -> EsucarUiState) {
            try {
                val applyResult = read()
                mutable.update { if (it.profile?.id == profile.id) applyResult(it) else it }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                failed.add(label)
                mutable.update { if (it.profile?.id == profile.id)
                    it.copy(error="No se pudo cargar: " + failed.joinToString() + ". Pulsa Actualizar.")
                    else it }
            }
        }
        launch { section("panel de gestión") {
            val panel=repo.dashboard()
            return@section { it.copy(dashboard=panel) }
        } }
        launch { section("FAQ") {
            val rows = repo.faq()
            return@section { it.copy(faq = rows) }
        } }
        launch { section("calendario institucional") {
            val rows = try { repo.institutionalEvents() } catch(e: Exception) {
                if (e !is IOException && (e !is HttpException || e.code() !in 500..599)) throw e
                kotlinx.coroutines.delay(450)
                repo.institutionalEvents()
            }
            return@section { it.copy(institutionalEvents = rows) }
        } }
        launch { section("programas") {
            val rows = repo.academicPrograms()
            return@section { it.copy(programs = rows) }
        } }
        if (profile.programId != null) launch { section("fechas del programa") {
            val rows = repo.calendar()
            return@section { it.copy(calendar = rows) }
        } }
        Unit
    }

    private suspend fun refreshLists() {
        val profile = mutable.value.profile ?: return
        if (profile.role in setOf("COORDINATOR", "ADMIN")) {
            refreshManagement(profile)
            return
        }
        val milestones=repo.milestones()
        val programs=repo.academicPrograms()
        val submissions=repo.submissions()
        val files=repo.files()
        val reviews=repo.reviews()
        val faq=repo.faq()
        val calendar=repo.calendar()
        // El calendario institucional se publica con una migración independiente.
        // Si la tabla aún no existe, la app conserva login, hitos y revisiones.
        val institutional=try {
            repo.institutionalEvents()
        } catch (e:HttpException) {
            if (e.code()==404) emptyList() else throw e
        }
        val students=if(mutable.value.profile?.role=="TEACHER")
            repo.visibleProfiles().filter { it.role=="STUDENT" } else emptyList()
        mutable.update { it.copy(
            milestones=milestones,programs=programs,submissions=submissions,students=students,
            files=files,reviews=reviews,
            faq=faq,calendar=calendar,institutionalEvents=institutional
        ) }
    }

    fun refresh()=execute {
        mutable.update { it.copy(profile=repo.currentProfile()) }
        refreshLists()
    }

    fun updateMilestone(id:Long,status:String)=execute {
        repo.saveProgress(id,status)
        refreshLists()
        mutable.update { it.copy(notice="Avance guardado en PostgreSQL.") }
    }

    fun review(id:String,decision:String,comment:String)=execute {
        repo.review(id,decision,comment)
        refreshLists()
        mutable.update { it.copy(notice="Revisión registrada.") }
    }

    fun uploadFile(context: Context, submission: Submission, uri: Uri, temporaryPhoto: java.io.File? = null) = execute {
        try {
            repo.uploadFile(context.applicationContext, submission, uri)
        } finally {
            temporaryPhoto?.delete()
        }
        refreshLists()
        mutable.update { it.copy(notice="Documento guardado en el servidor.") }
    }

    /** Propaga el archivo privado a un visor Android autorizado mediante FileProvider. */
    fun openFile(context:Context,file:SubmissionFile,onReady:(Uri,String)->Unit)=execute {
        val contentUri=repo.downloadFile(context.applicationContext,file)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            onReady(contentUri,file.mimeType)
        }
        mutable.update { it.copy(notice="Archivo descargado de forma privada.") }
    }


    fun changePassword(password:String,confirmation:String,done:()->Unit) = execute {
        check(mutable.value.profile!=null) { "Vuelve a iniciar sesión." }
        try { repo.changePassword(password,confirmation) }
        catch (e:HttpException) {
            if(e.code()==422) throw IllegalArgumentException("Usa una contraseña distinta y más segura.")
            if(e.code()==403) throw IllegalArgumentException("Vuelve a iniciar sesión antes de cambiar la contraseña.")
            throw e
        }
        mutable.update { it.copy(notice="Contraseña actualizada. Usa la nueva en tu próximo inicio de sesión.") }
        done()
    }

    fun updateName(name: String) = execute {
        val profile = repo.updateName(name)
        mutable.update { it.copy(profile = profile, notice = "Nombre actualizado.") }
    }

    fun saveEvent(id: Long?, title: String, start: String, end: String, note: String) = execute {
        repo.saveEvent(id, title, start, end, note)
        val events = repo.institutionalEvents()
        mutable.update { it.copy(institutionalEvents = events, notice = "Evento guardado.") }
    }

    fun deleteEvent(id: Long) = execute {
        repo.deleteEvent(id)
        val events = repo.institutionalEvents()
        mutable.update { it.copy(institutionalEvents = events, notice = "Evento eliminado.") }
    }

    fun editRole(person:Member, next:String) = execute {
        val owner=mutable.value.profile ?: return@execute
        require(owner.role=="ADMIN" && owner.id!=person.id)
        repo.changeRole(person,next)
        mutable.update { it.copy(notice="Rol actualizado. La persona debe volver a iniciar sesión.") }
        refreshLists()
    }

    fun saveQuestion(q:Question, done:()->Unit) = execute {
        require(mutable.value.profile?.role=="ADMIN")
        repo.writeFaq(q)
        done()
        mutable.update { it.copy(notice=if(q.active) "Pregunta publicada." else "Pregunta archivada.") }
        refreshLists()
    }

    fun signOut() {
        repo.clearSession()
        mutable.value=EsucarUiState(loading=false)
    }

    class Factory(private val repo:EsucarRepository): ViewModelProvider.Factory {
        override fun <T:ViewModel> create(modelClass:Class<T>):T {
            require(modelClass.isAssignableFrom(EsucarViewModel::class.java))
            @Suppress("UNCHECKED_CAST")
            return EsucarViewModel(repo) as T
        }
    }
}
