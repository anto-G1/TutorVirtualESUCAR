package cl.duoc.tutorvirtual.cloud

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/** La autoridad para roles, permisos y estados es el servidor, nunca Android. */
class EsucarRepository(context: Context) {
    private val session = SecureSession(context)
    private val api = EsucarApiFactory.create(BuildSettings.url)
    private val publicKey = BuildSettings.publicKey
    private val refreshMutex = Mutex()

    fun hasSession() = session.load() != null
    fun clearSession() = session.clear()

    private fun persist(tokens: AuthTokens): StoredSession =
        StoredSession(tokens.accessToken,tokens.refreshToken,tokens.user.id,
            System.currentTimeMillis()/1000L + tokens.expiresIn).also(session::save)

    suspend fun signIn(email: String,password: String): Profile {
        require(email.contains("@") && password.isNotBlank()) { "Ingresa un correo y contraseña válidos." }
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
    suspend fun faq(): List<FaqEntry> = authorized { api.faq(publicKey,it) }
    suspend fun calendar(): List<CalendarEntry> = authorized { api.calendar(publicKey,it) }
    suspend fun institutionalEvents(): List<InstitutionalEvent> = authorized { api.institutionalEvents(publicKey,it) }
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
