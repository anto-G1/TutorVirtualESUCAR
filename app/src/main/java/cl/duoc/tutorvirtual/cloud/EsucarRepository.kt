package cl.duoc.tutorvirtual.cloud

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/** La autoridad para roles, permisos y estados es el servidor, nunca Android. */
class EsucarRepository internal constructor(
    private val session:SessionStore,
    private val api:EsucarApi,
    private val publicKey:String,
    private val calendarService:EsucarApi=api
) {
    constructor(context:Context):this(SecureSession(context), EsucarApiFactory.create(BuildSettings.url),
        BuildSettings.publicKey, EsucarApiFactory.create(
            cl.duoc.tutorvirtual.BuildConfig.CALENDAR_URL.ifBlank { BuildSettings.url }))
    private val refreshMutex = Mutex()

    internal suspend fun account(mode:Access, email:String, password:String, code:String) {
        require(AccessRules.email(email) && AccessRules.password(mode,password))
        when(mode) {
            Access.REGISTER -> api.register(publicKey, Credentials(email,password))
            Access.RECOVER -> api.recover(publicKey,mapOf("email" to email))
            Access.CONFIRM,Access.RESET -> {
                val type=if(mode==Access.RESET) "recovery" else "signup"
                val data=requireNotNull(verificationFields(code,email,type,BuildSettings.url)) {
                    "Revisa el código o copia el enlace original del correo."
                }
                val auth=api.verifyCode(publicKey,data)
                if(mode==Access.RESET) api.resetPassword(publicKey,"Bearer "+auth.accessToken,mapOf("password" to password))
            }
            Access.LOGIN -> error("Usa el inicio de sesión")
        }
    }

    internal suspend fun changePassword(password:String, confirmation:String) {
        require(AccessRules.password(Access.RESET,password)) { "Usa al menos 8 caracteres." }
        require(password==confirmation) { "Las contraseñas no coinciden." }
        authorized { api.resetPassword(publicKey,it,mapOf("password" to password)) }
    }

    suspend fun dashboard() = authorized { api.dashboard(publicKey,it,emptyMap()) }
    suspend fun changeRole(person: Member, next: String) {
        require(next in roles && next != person.role)
        check(authorized { api.changeRole(publicKey,it,mapOf("target" to person.id,
            "previous_role" to person.role,"new_role" to next)) })
    }
    suspend fun writeFaq(q: Question) {
        require(q.valid()) { "Revisa el capítulo, la pregunta y la respuesta." }
        check(authorized { api.writeFaq(publicKey,it,mapOf("entry_id" to q.id,"section_name" to q.chapter.trim(),
            "prompt_text" to q.question.trim(),"response_text" to q.answer.trim(),"published" to q.active)) })
    }

    fun hasSession() = session.load() != null
    fun clearSession() = session.clear()

    private fun persist(tokens: AuthTokens): StoredSession =
        StoredSession(tokens.accessToken,tokens.refreshToken,tokens.user.id,
            System.currentTimeMillis()/1000L + tokens.expiresIn).also(session::save)

    suspend fun signIn(email: String,password: String): Profile {
        require(AccessRules.email(email.trim()) && password.isNotBlank()) { "Ingresa un correo y contraseña válidos." }
        val stored = persist(api.login(publicKey, credentials=Credentials(email.trim(), password)))
        return try { readProfile(stored) } catch (e: Exception) { session.clear(); throw e }
    }

    private suspend fun refreshed(old: StoredSession): StoredSession = refreshMutex.withLock {
        val latest = session.load() ?: throw IllegalStateException("Sesión cerrada")
        if (latest.token != old.token) return@withLock latest
        try { persist(api.refresh(publicKey, payload=RefreshPayload(latest.refresh))) }
        catch (e: HttpException) {
            if (e.code()==400 || e.code()==401) {
                session.clear()
                throw IllegalStateException("Tu sesión expiró; inicia sesión nuevamente.")
            }
            throw e
        }
    }

    private suspend fun validSession(): StoredSession {
        val current = session.load() ?: throw IllegalStateException("Inicia sesión para continuar.")
        return if (current.expiresAt > System.currentTimeMillis()/1000L + 60) current else refreshed(current)
    }

    private suspend fun <T> authorized(block: suspend (String)->T): T {
        val stored=validSession()
        return try { block("Bearer " + stored.token) }
        catch (e: HttpException) {
            if (e.code()!=401) throw e
            val renewed=refreshed(stored)
            block("Bearer " + renewed.token)
        }
    }

    private suspend fun readProfile(stored: StoredSession): Profile = authorized { bearer ->
        api.profiles(publicKey,bearer).firstOrNull { it.id==stored.uid }
            ?: throw IllegalStateException("Tu cuenta todavía no tiene un perfil académico.")
    }

    suspend fun currentProfile(): Profile = readProfile(validSession())
    suspend fun milestones(): List<Milestone> = authorized { api.milestones(publicKey,it) }
    suspend fun academicPrograms(): List<AcademicProgram> = authorized { api.academicPrograms(publicKey,it) }
    suspend fun submissions(): List<Submission> = authorized { api.submissions(publicKey,it) }
    suspend fun visibleProfiles(): List<Profile> = authorized { api.profiles(publicKey,it) }
    suspend fun files(): List<SubmissionFile> = authorized { api.submissionFiles(publicKey,it) }
    suspend fun reviews(): List<ReviewEntry> = authorized { api.reviews(publicKey,it) }

    /**
     * Obtiene un archivo seleccionado por SAF, valida tamaño y tipo, y lo guarda
     * en el bucket privado evidence. Solo se registra como entregado cuando
     * PostgREST confirma el registro de metadatos.
     */
    suspend fun uploadFile(
        context: Context,
        submission: Submission,
        source: Uri
    ): SubmissionFile = withContext(Dispatchers.IO) {
        require(submission.status in setOf("NOT_STARTED","IN_PROGRESS","OBSERVED")) {
            "Este hito no admite nuevos archivos en su estado actual."
        }
        val mime = context.contentResolver.getType(source)
            ?: throw IllegalArgumentException("Formato de archivo no identificado.")
        val suffix = when(mime) {
            "application/pdf" -> "pdf"
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            else -> throw IllegalArgumentException("Solo se permiten PDF, JPEG y PNG.")
        }
        val title = context.contentResolver.query(source,null,null,null,null)?.use { cursor ->
            val index=cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if(index>=0 && cursor.moveToFirst()) cursor.getString(index) else null
        }?.take(160)?.takeIf { it.isNotBlank() } ?: "archivo.$suffix"
        val bytes = context.contentResolver.openInputStream(source)?.use { readEvidence(it) }
            ?: throw IOException("No fue posible abrir el archivo seleccionado.")
        submitEvidence(submission,mime,suffix,title,bytes)
    }

    internal suspend fun submitEvidence(submission:Submission,mime:String,suffix:String,title:String,bytes:ByteArray):SubmissionFile {
        val identity=validSession().uid
        require(identity==submission.studentId) { "No puedes subir un documento a otro estudiante." }
        val objectPath="$identity/${submission.id}/${UUID.randomUUID()}.$suffix"
        val body=okhttp3.RequestBody.create(okhttp3.MediaType.parse(mime),bytes)
        authorized { bearer -> api.uploadEvidence(publicKey,bearer,path=objectPath,data=body).close() }
        return try {
            authorized { bearer ->
                api.registerFile(
                    publicKey,bearer,
                    data=NewSubmissionFile(
                        submissionId=submission.id,
                        studentId=identity,
                        storagePath=objectPath,
                        fileName=title,
                        mimeType=mime,
                        byteSize=bytes.size
                    )
                ).singleOrNull()
                    ?: throw IOException("El servidor no confirmó el documento.")
            }
        } catch(e:Exception) {
            // Compensación: el objeto no debe quedar huérfano si falló metadata.
            runCatching {
                authorized { bearer -> api.removeEvidenceObject(publicKey,bearer,path=objectPath).close() }
            }
            throw e
        }
    }

    /** Archivo privado temporal; jamás se comparte una URL pública de Storage. */
    suspend fun downloadFile(context:Context,file:SubmissionFile): Uri = withContext(Dispatchers.IO) {
        val local=downloadTo(context.filesDir,file)
        try { FileProvider.getUriForFile(context,"${context.packageName}.fileprovider",local) }
        catch(e:Exception) {local.delete();throw e}
    }

    internal suspend fun downloadTo(root:File,file:SubmissionFile):File {
        require(file.storagePath.matches(Regex("[0-9a-f-]{36}/[0-9a-f-]{36}/[0-9a-f-]{36}\\.(pdf|jpg|png)"))) {
            "Ruta inválida de documento."
        }
        val folder=File(root,"respaldos/cloud").apply { mkdirs() }
        val extension=file.storagePath.substringAfterLast('.')
        val local=File(folder,"${UUID.randomUUID()}.$extension")
        try {
            val response=authorized { bearer ->
                api.downloadEvidence(publicKey,bearer,path=file.storagePath)
            }
            response.use { data ->
                data.byteStream().use { input ->
                    local.outputStream().use { output -> input.copyTo(output) }
                }
            }
            return local
        } catch(e:Exception) {
            local.delete()
            throw e
        }
    }

    suspend fun updateName(name: String): Profile {
        val clean = name.trim()
        require(clean.length in 1..100) { "El nombre debe tener entre 1 y 100 caracteres." }
        val id = validSession().uid
        return authorized { api.updateName(publicKey, it, "eq.$id", mapOf("display_name" to clean)) }
            .singleOrNull() ?: error("No se pudo actualizar el perfil.")
    }

    suspend fun saveEvent(id: Long?, title: String, start: String, end: String, note: String) {
        val data = institutionalEventFields(title, start, end, note)
        val changed = authorized {
            if (id == null) calendarService.createEvent(publicKey, it, data + ("source_document" to MANAGED_EVENT_SOURCE))
            else calendarService.updateEvent(publicKey, it, "eq.$id", data)
        }
        check(changed.size == 1) { "El servidor no confirmó el cambio del evento." }
    }

    suspend fun deleteEvent(id: Long) {
        val deleted = authorized { calendarService.deleteEvent(publicKey, it, "eq.$id") }
        check(deleted.size == 1) { "El servidor no confirmó la eliminación del evento." }
    }

    suspend fun faq(): List<FaqEntry> = authorized { api.faq(publicKey,it) }
    suspend fun calendar(): List<CalendarEntry> = authorized { api.calendar(publicKey,it) }
    suspend fun institutionalEvents(): List<InstitutionalEvent> = authorized { calendarService.institutionalEvents(publicKey,it) }
    suspend fun saveProgress(id: Long,status: String): Submission {
        require(status in setOf("NOT_STARTED","IN_PROGRESS","SUBMITTED")) { "Solo el profesor guía puede aprobar." }
        return authorized { api.updateProgress(publicKey,it,data=ProgressPayload(id,status)) }
    }
    suspend fun review(id: String,decision: String,note: String): Submission {
        require(decision in setOf("APPROVED","OBSERVED")) { "Decisión inválida." }
        require(note.length<=2000) { "Comentario demasiado extenso." }
        return authorized { api.review(publicKey,it,data=ReviewPayload(id,decision,note)) }
    }
}

object BuildSettings {
    val url: String get() = cl.duoc.tutorvirtual.BuildConfig.SUPABASE_URL
    val publicKey: String get() = cl.duoc.tutorvirtual.BuildConfig.SUPABASE_PUBLISHABLE_KEY
    val configured: Boolean get() = url.startsWith("https://") && publicKey.isNotBlank()
}

internal fun readEvidence(input:java.io.InputStream):ByteArray {
    val output=java.io.ByteArrayOutputStream()
    val buffer=ByteArray(8192)
    while(true) {
        val count=input.read(buffer)
        if(count<0) break
        require(output.size()+count<=10*1024*1024) { "Máximo 10 MB por archivo." }
        output.write(buffer,0,count)
    }
    require(output.size()>0) { "El archivo seleccionado está vacío." }
    return output.toByteArray()
}
