package cl.duoc.tutorvirtual.cloud

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.DELETE
import retrofit2.http.Path
import retrofit2.http.Headers
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Query

data class Credentials(val email: String, val password: String)
data class RefreshPayload(@SerializedName("refresh_token") val refreshToken: String)
data class AuthUser(val id: String)
data class AuthTokens(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("expires_in") val expiresIn: Long,
    val user: AuthUser
)
data class Profile(
    val id: String,
    @SerializedName("display_name") val displayName: String,
    val role: String,
    @SerializedName("program_id") val programId: Long?
)
data class AcademicProgram(
    val id: Long,
    val code: String,
    val name: String,
    val cohort: String
)
data class Milestone(val id: Long, val position: Int, val title: String, val description: String)
data class Submission(
    val id: String,
    @SerializedName("student_id") val studentId: String,
    @SerializedName("milestone_id") val milestoneId: Long,
    val status: String
)
data class SubmissionFile(
    val id: String,
    @SerializedName("submission_id") val submissionId: String,
    @SerializedName("student_id") val studentId: String,
    @SerializedName("storage_path") val storagePath: String,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("mime_type") val mimeType: String,
    @SerializedName("byte_size") val byteSize: Int,
    @SerializedName("uploaded_at") val uploadedAt: String
)
data class NewSubmissionFile(
    @SerializedName("submission_id") val submissionId: String,
    @SerializedName("student_id") val studentId: String,
    @SerializedName("storage_path") val storagePath: String,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("mime_type") val mimeType: String,
    @SerializedName("byte_size") val byteSize: Int
)
data class ReviewEntry(
    val id: String,
    @SerializedName("submission_id") val submissionId: String,
    @SerializedName("teacher_id") val teacherId: String,
    val decision: String,
    val comment: String,
    @SerializedName("reviewed_at") val reviewedAt: String
)

data class ProgressPayload(
    @SerializedName("p_milestone_id") val milestoneId: Long,
    @SerializedName("p_status") val status: String
)
data class ReviewPayload(
    @SerializedName("p_submission_id") val submissionId: String,
    @SerializedName("p_decision") val decision: String,
    @SerializedName("p_comment") val comment: String
)

/** Información institucional pública para usuarios autenticados, leída desde PostgreSQL. */
data class FaqEntry(
    val id: Long,
    val chapter: String,
    val question: String,
    val answer: String,
    @SerializedName("source_document") val sourceDocument: String,
    @SerializedName("source_page") val sourcePage: Int?
)

data class InstitutionalEvent(
    val id: Long,
    val title: String,
    @SerializedName("starts_on") val startsOn: String,
    @SerializedName("ends_on") val endsOn: String,
    @SerializedName("source_document") val sourceDocument: String,
    val note: String,
    @SerializedName("academic_year") val academicYear: Int
)

data class CalendarEntry(
    val id: Long,
    @SerializedName("program_id") val programId: Long,
    val title: String,
    @SerializedName("starts_on") val startsOn: String,
    @SerializedName("ends_on") val endsOn: String?,
    @SerializedName("source_document") val sourceDocument: String,
    val note: String?
)

interface EsucarApi {
    @POST("rest/v1/rpc/eft_dashboard")
    suspend fun dashboard(@Header("apikey") key:String, @Header("Authorization") bearer:String,
        @Body args:Map<String,String>): Dashboard
    @POST("rest/v1/rpc/eft_change_role")
    suspend fun changeRole(@Header("apikey") key:String, @Header("Authorization") bearer:String,
        @Body args:Map<String,String>): Boolean
    @POST("rest/v1/rpc/eft_manage_faq")
    suspend fun writeFaq(@Header("apikey") key:String, @Header("Authorization") bearer:String,
        @Body args:Map<String, @JvmSuppressWildcards Any>): Boolean
    @POST("auth/v1/signup")
    suspend fun register(@Header("apikey") key:String, @Body data:Credentials)
    @POST("auth/v1/recover")
    suspend fun recover(@Header("apikey") key:String, @Body data:Map<String,String>)
    @POST("auth/v1/verify")
    suspend fun verifyCode(@Header("apikey") key:String, @Body data:Map<String,String>): AuthTokens
    @retrofit2.http.PUT("auth/v1/user")
    suspend fun resetPassword(@Header("apikey") key:String, @Header("Authorization") token:String, @Body data:Map<String,String>)
    @POST("auth/v1/token")
    suspend fun login(
        @Header("apikey") apiKey: String,
        @Query("grant_type") grantType: String = "password",
        @Body credentials: Credentials
    ): AuthTokens

    @POST("auth/v1/token")
    suspend fun refresh(
        @Header("apikey") apiKey: String,
        @Query("grant_type") grantType: String = "refresh_token",
        @Body payload: RefreshPayload
    ): AuthTokens

    @GET("rest/v1/profiles")
    suspend fun profiles(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,display_name,role,program_id"
    ): List<Profile>

    @GET("rest/v1/academic_programs")
    suspend fun academicPrograms(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,code,name,cohort",
        @Query("order") order: String = "id.asc"
    ): List<AcademicProgram>

    @GET("rest/v1/milestones")
    suspend fun milestones(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,position,title,description",
        @Query("order") order: String = "position.asc"
    ): List<Milestone>

    @GET("rest/v1/submissions")
    suspend fun submissions(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,student_id,milestone_id,status"
    ): List<Submission>

    @GET("rest/v1/faq_entries")
    suspend fun faq(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,chapter,question,answer,source_document,source_page",
        @Query("active") active: String = "eq.true",
        @Query("order") order: String = "id.asc"
    ): List<FaqEntry>

    @GET("rest/v1/academic_calendar")
    suspend fun calendar(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,program_id,title,starts_on,ends_on,source_document,note",
        @Query("order") order: String = "starts_on.asc"
    ): List<CalendarEntry>


    @Headers("Prefer: return=representation")
    @POST("rest/v1/institutional_calendar_events")
    suspend fun createEvent(@Header("apikey") key: String, @Header("Authorization") bearer: String,
        @Body event: Map<String, @JvmSuppressWildcards Any>): List<InstitutionalEvent>

    @Headers("Prefer: return=representation")
    @retrofit2.http.PATCH("rest/v1/institutional_calendar_events")
    suspend fun updateEvent(@Header("apikey") key: String, @Header("Authorization") bearer: String,
        @Query("id") filter: String, @Body event: Map<String, @JvmSuppressWildcards Any>): List<InstitutionalEvent>

    @Headers("Prefer: return=representation")
    @DELETE("rest/v1/institutional_calendar_events")
    suspend fun deleteEvent(@Header("apikey") key: String, @Header("Authorization") bearer: String,
        @Query("id") filter: String): List<InstitutionalEvent>

    @Headers("Prefer: return=representation")
    @retrofit2.http.PATCH("rest/v1/profiles")
    suspend fun updateName(@Header("apikey") key: String, @Header("Authorization") bearer: String,
        @Query("id") filter: String, @Body name: Map<String, String>): List<Profile>

    @GET("rest/v1/institutional_calendar_events")
    suspend fun institutionalEvents(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,title,starts_on,ends_on,source_document,note,academic_year",
        @Query("order") order: String = "starts_on.asc"
    ): List<InstitutionalEvent>

    @GET("rest/v1/submission_files")
    suspend fun submissionFiles(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,submission_id,student_id,storage_path,file_name,mime_type,byte_size,uploaded_at",
        @Query("order") order: String = "uploaded_at.desc"
    ): List<SubmissionFile>

    @GET("rest/v1/reviews")
    suspend fun reviews(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("select") fields: String = "id,submission_id,teacher_id,decision,comment,reviewed_at",
        @Query("order") order: String = "reviewed_at.desc"
    ): List<ReviewEntry>

    @POST("rest/v1/submission_files")
    suspend fun registerFile(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body data: NewSubmissionFile
    ): List<SubmissionFile>

    @POST("storage/v1/object/evidence/{path}")
    suspend fun uploadEvidence(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("x-upsert") upsert: String = "false",
        @Path(value = "path", encoded = true) path: String,
        @Body data: RequestBody
    ): ResponseBody

    @GET("storage/v1/object/authenticated/evidence/{path}")
    suspend fun downloadEvidence(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Path(value = "path", encoded = true) path: String
    ): ResponseBody

    @DELETE("storage/v1/object/evidence/{path}")
    suspend fun removeEvidenceObject(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Path(value = "path", encoded = true) path: String
    ): ResponseBody

    @POST("rest/v1/rpc/set_my_submission")
    suspend fun updateProgress(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body data: ProgressPayload
    ): Submission

    @POST("rest/v1/rpc/submit_review")
    suspend fun review(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Body data: ReviewPayload
    ): Submission
}

object EsucarApiFactory {
    fun create(baseUrl: String): EsucarApi {
        require(baseUrl.startsWith("https://")) { "Se requiere una URL HTTPS de Supabase" }
        return Retrofit.Builder()
            .baseUrl(baseUrl.trimEnd('/') + "/")
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create())
            .build()
            .create(EsucarApi::class.java)
    }
}
