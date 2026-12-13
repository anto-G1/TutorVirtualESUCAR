package cl.duoc.tutorvirtual.cloud

import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody
import org.junit.*
import org.junit.Assert.*
import retrofit2.HttpException
import retrofit2.Response

private class MemoryStore : SessionStore {
    var current:StoredSession?=null
    override fun save(session:StoredSession){current=session}
    override fun load()=current
    override fun clear(){current=null}
}

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectedLogicTest {
    private val dispatcher=StandardTestDispatcher()
    private val store=MemoryStore()
    private val calls=mutableListOf<String>()
    private val responses=mutableMapOf<String,Any>()
    private val errors=mutableMapOf<String,MutableList<Int>>()
    private var role="STUDENT"
    private val mail="qa@example.invalid"
    private val person=Member("other","Prueba","STUDENT","A","B",0,emptyList())
    private val q=Question(1,"Guía","¿Cómo?","Así")
    private val event=InstitutionalEvent(1,"Evento","2026-12-01","2026-12-02","Gestión ESUCAR","",2026)
    private val submission=Submission("sub","me",1,"IN_PROGRESS")
    private val api=Proxy.newProxyInstance(EsucarApi::class.java.classLoader,arrayOf(EsucarApi::class.java)){_,method,args->
        val name=method.name
        calls.add(name)
        errors[name]?.removeFirstOrNull()?.let { code ->
            if(code==0) throw java.util.concurrent.CancellationException()
            throw HttpException(Response.error<String>(code,ResponseBody.create(null,"error")))
        }
        responses[name] ?: when(name) {
            "login","refresh","verifyCode" -> AuthTokens(name,"refresh",3600,AuthUser("me"))
            "profiles" -> listOf(Profile("me","Yo",role,1),Profile("other","Otro","STUDENT",1))
            "updateName" -> listOf(Profile("me",(args[3] as Map<*,*>)["display_name"].toString(),role,1))
            "dashboard" -> Dashboard(listOf(person),listOf(q))
            "changeRole","writeFaq" -> true
            "institutionalEvents","createEvent","updateEvent","deleteEvent" -> listOf(event)
            "submissions" -> listOf(submission)
            "milestones" -> listOf(Milestone(1,1,"Tema","Prueba"))
            "faq" -> listOf(FaqEntry(1,"Guía","P","R","Doc",1))
            "updateProgress","review" -> submission
            "register","recover","resetPassword" -> Unit
            "uploadEvidence","removeEvidenceObject" -> ResponseBody.create(null,"")
            "registerFile" -> listOf(SubmissionFile("1","sub","me","ruta","a.pdf","application/pdf",3,"hoy"))
            "submissionFiles","reviews","calendar","academicPrograms" -> emptyList<Any>()
            else -> error(name)
        }
    } as EsucarApi
    private val repo=EsucarRepository(store,api,"public-test")
    @Before fun setup(){ Dispatchers.setMain(dispatcher) }
    @After fun cleanup(){ Dispatchers.resetMain() }
    private suspend fun login()=repo.signIn(mail,"sample")
    private fun TestScope.open(asRole:String):EsucarViewModel {
        role=asRole
        val vm=EsucarViewModel(repo)
        vm.login(mail,"sample")
        advanceUntilIdle()
        return vm
    }
    @Test fun loginPersistsAndClears()=runTest {
        assertFalse(repo.hasSession())
        assertEquals("me",login().id)
        assertEquals("login",store.current?.token)
        assertEquals(role,repo.currentProfile().role)
        repo.clearSession()
        assertFalse(repo.hasSession())
        assertTrue(runCatching {repo.currentProfile()}.exceptionOrNull() is IllegalStateException)
    }
    @Test fun missingProfileClearsTokens()=runTest {
        responses["profiles"]=emptyList<Profile>()
        assertTrue(runCatching {login()}.isFailure)
        assertNull(store.current)
    }
    @Test fun invalidLoginNeverCallsService()=runTest {
        assertTrue(runCatching {repo.signIn("a@", "x")}.isFailure)
        assertTrue(runCatching {repo.signIn(mail, " ")}.isFailure)
        assertTrue(calls.isEmpty())
    }
    @Test fun tokenRefreshOnExpiry()=runTest {
        store.current=StoredSession("old","refresh","me",0)
        assertEquals("me",repo.currentProfile().id)
        assertEquals("refresh",store.current?.token)
    }
    @Test fun unauthorizedReadsRefreshOnce()=runTest {
        login()
        errors["faq"]=mutableListOf(401)
        assertEquals(1,repo.faq().size)
        assertEquals(1,calls.count{it=="refresh"})
        errors["faq"]=mutableListOf(403)
        assertTrue(runCatching {repo.faq()}.isFailure)
        assertEquals(1,calls.count{it=="refresh"})
    }
    @Test fun invalidRefreshEndsSession()=runTest {
        store.current=StoredSession("old","refresh","me",0)
        errors["refresh"]=mutableListOf(400)
        assertTrue(runCatching {repo.currentProfile()}.isFailure)
        assertFalse(repo.hasSession())
    }
    @Test fun signupConfirmationAndRecovery()=runTest {
        val vm=EsucarViewModel(repo)
        val done=mutableListOf<Access>()
        for(mode in listOf(Access.REGISTER,Access.CONFIRM,Access.RECOVER,Access.RESET)){
            vm.access(mode,mail,"sample123","123456"){done.add(it)}
            advanceUntilIdle()
        }
        assertEquals(4,done.size)
        assertEquals(listOf("register","verifyCode","recover","verifyCode","resetPassword"),calls)
        assertFalse(repo.hasSession())
        vm.access(Access.LOGIN,mail,"sample",""){}
        advanceUntilIdle()
        assertEquals(role,vm.state.value.profile?.role)
    }
    @Test fun expiredCodeCannotChangePassword()=runTest {
        val vm=EsucarViewModel(repo)
        errors["verifyCode"]=mutableListOf(403)
        vm.access(Access.RESET,mail,"sample123","123456"){fail()}
        advanceUntilIdle()
        assertTrue(vm.state.value.error.orEmpty().contains("vencido"))
        assertFalse("resetPassword" in calls)
    }
    @Test fun rejectUntrustedLinkAndWrongPurpose(){
        val server="https://test.supabase.co"
        val link=server+"/auth/v1/verify?type=recovery&token="+"a".repeat(40)
        assertEquals("a".repeat(40),verificationFields(link,mail,"recovery",server)?.get("token_hash"))
        assertNull(verificationFields(link,mail,"signup",server))
        assertNull(verificationFields(link.replace(".co/",".co.invalid/"),mail,"recovery",server))
        assertNull(verificationFields(link.replace("https","http"),mail,"recovery",server))
        assertNull(verificationFields("123",mail,"signup",server))
        assertNull(verificationFields("123456",mail,"other",server))
    }
    @Test fun studentProgressAndLogout()=runTest {
        val vm=open("STUDENT")
        assertEquals(1,vm.state.value.milestones.size)
        vm.updateMilestone(1,"SUBMITTED")
        advanceUntilIdle()
        assertNotNull(vm.state.value.notice)
        vm.updateMilestone(1,"APPROVED")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
        assertEquals(1,calls.count{it=="updateProgress"})
        vm.signOut()
        assertNull(vm.state.value.profile)
        assertFalse(repo.hasSession())
    }
    @Test fun teacherOnlySeesStudents()=runTest {
        val vm=open("TEACHER")
        assertEquals("other",vm.state.value.students.single().id)
        vm.review("id","APPROVED","Bien")
        advanceUntilIdle()
        assertNotNull(vm.state.value.notice)
        vm.review("id","BAD","")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
        assertTrue(runCatching {repo.review("id","OBSERVED","x".repeat(2001))}.isFailure)
        assertEquals(1,calls.count{it=="review"})
    }
    @Test fun adminCanEditRolesAndFaq()=runTest {
        val vm=open("ADMIN")
        assertEquals(q,vm.state.value.dashboard?.questions?.single())
        vm.editRole(person,"TEACHER")
        advanceUntilIdle()
        assertTrue("changeRole" in calls)
        var saved=false
        vm.saveQuestion(q){saved=true}
        advanceUntilIdle()
        assertTrue(saved)
        assertTrue("writeFaq" in calls)
        vm.editRole(person.copy(id="me"),"ADMIN")
        advanceUntilIdle()
        assertEquals(1,calls.count{it=="changeRole"})
        assertTrue(runCatching{repo.changeRole(person,"INVALID")}.isFailure)
        assertTrue(runCatching{repo.writeFaq(Question())}.isFailure)
    }
    @Test fun coordinatorCannotAdministerAccounts()=runTest {
        val vm=open("COORDINATOR")
        vm.editRole(person,"ADMIN")
        advanceUntilIdle()
        vm.saveQuestion(q){fail()}
        advanceUntilIdle()
        assertFalse("writeFaq" in calls || "changeRole" in calls)
    }
    @Test fun calendarsRetryIndependently()=runTest {
        errors["institutionalEvents"]=mutableListOf(500)
        val vm=open("COORDINATOR")
        assertEquals(2,calls.count{it=="institutionalEvents"})
        assertEquals(event,vm.state.value.institutionalEvents.single())
        assertEquals(1,vm.state.value.faq.size)
        assertNull(vm.state.value.error)
    }
    @Test fun brokenCalendarDoesNotHideFaq()=runTest {
        errors["institutionalEvents"]=mutableListOf(503,503)
        val vm=open("COORDINATOR")
        assertEquals(1,vm.state.value.faq.size)
        assertTrue(vm.state.value.error.orEmpty().contains("calendario"))
        vm.refresh()
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(1,vm.state.value.institutionalEvents.size)
    }
    @Test fun legacyCalendarMayBeMissing()=runTest {
        errors["institutionalEvents"]=mutableListOf(404)
        val vm=open("STUDENT")
        assertTrue(vm.state.value.institutionalEvents.isEmpty())
        assertEquals(1,vm.state.value.faq.size)
    }
    @Test fun calendarWritesRequireConfirmation()=runTest {
        val vm=open("ADMIN")
        for(id in listOf(null,1L)){
            vm.saveEvent(id,"Clase","2026-12-01","2026-12-02","")
            advanceUntilIdle()
            assertNotNull(vm.state.value.notice)
        }
        assertTrue("createEvent" in calls && "updateEvent" in calls)
        vm.deleteEvent(1)
        advanceUntilIdle()
        assertNotNull(vm.state.value.notice)
        responses["deleteEvent"]=emptyList<InstitutionalEvent>()
        vm.deleteEvent(1)
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
    }
    @Test fun restoredSessionUpdatesOwnName()=runTest {
        login()
        val vm=EsucarViewModel.Factory(repo).create(EsucarViewModel::class.java)
        advanceUntilIdle()
        assertEquals("me",vm.state.value.profile?.id)
        vm.updateName(" Nombre ")
        advanceUntilIdle()
        assertEquals("Nombre",vm.state.value.profile?.displayName)
        vm.updateName(" ")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
    }
    @Test fun loginErrorsAreActionable()=runTest {
        for(code in listOf(400,401,403,409,422,429,500)){
            errors["login"]=mutableListOf(code)
            val vm=open("STUDENT")
            assertFalse(vm.state.value.loading)
            assertNotNull(vm.state.value.error)
            assertNull(vm.state.value.profile)
        }
    }
    @Test fun attachmentReadBoundary(){
        assertThrows(IllegalArgumentException::class.java){readEvidence(byteArrayOf().inputStream())}
        val max=10*1024*1024
        assertEquals(max,readEvidence(ByteArray(max).inputStream()).size)
        assertThrows(IllegalArgumentException::class.java){readEvidence(ByteArray(max+1).inputStream())}
    }
    @Test fun uploadingAsAnotherStudentFails()=runTest {
        login()
        assertTrue(runCatching{repo.submitEvidence(submission.copy(studentId="other"),"application/pdf","pdf","a.pdf",byteArrayOf(1))}.isFailure)
        assertFalse("uploadEvidence" in calls)
    }
    @Test fun missingMetadataRemovesUploadedObject()=runTest {
        login()
        responses["registerFile"]=emptyList<SubmissionFile>()
        assertTrue(runCatching{repo.submitEvidence(submission,"application/pdf","pdf","a.pdf",byteArrayOf(1))}.exceptionOrNull() is IOException)
        assertEquals("removeEvidenceObject",calls.last())
    }
    @Test fun successfulUploadReturnsRegisteredFile()=runTest {
        login()
        val file=repo.submitEvidence(submission,"application/pdf","pdf","a.pdf",byteArrayOf(1,2,3))
        assertEquals(3,file.byteSize)
        assertFalse("removeEvidenceObject" in calls)
    }
    private val file=SubmissionFile("id","sub","me","a".repeat(36)+"/"+"b".repeat(36)+"/"+"c".repeat(36)+".pdf","doc.pdf","application/pdf",3,"")
    @Test fun downloadWritesOnlyInPrivateFolder()=runTest {
        login()
        val root=java.nio.file.Files.createTempDirectory("qa-eft").toFile()
        try {
            responses["downloadEvidence"]=ResponseBody.create(null,byteArrayOf(1,2,3))
            val result=repo.downloadTo(root,file)
            assertEquals(root.resolve("respaldos/cloud"),result.parentFile)
            assertArrayEquals(byteArrayOf(1,2,3),result.readBytes())
            assertTrue(result.delete())
            assertTrue(runCatching{repo.downloadTo(root,file.copy(storagePath="../file"))}.isFailure)
            assertEquals(1,calls.count{it=="downloadEvidence"})
            errors["downloadEvidence"]=mutableListOf(403)
            assertTrue(runCatching{repo.downloadTo(root,file)}.isFailure)
            assertTrue(result.parentFile!!.listFiles().orEmpty().isEmpty())
        } finally {root.resolve("respaldos/cloud").delete();root.resolve("respaldos").delete();root.delete()}
    }
    @Test fun holidayCalendarReloadsAfterError()=runTest {
        var count=0
        val fake=object:ChileHolidayApi {
            override suspend fun holidays(year:Int):List<HolidayResponse>{
                if(count++==0) throw IOException()
                return listOf(HolidayResponse("$year-01-01","Año Nuevo","CL",true,listOf("Public")))
            }
        }
        val vm=ChileHolidayViewModel(fake)
        advanceUntilIdle()
        assertTrue(vm.state.value.failed)
        vm.reload()
        assertTrue(vm.state.value.loading)
        advanceUntilIdle()
        assertFalse(vm.state.value.failed)
        assertEquals("Año Nuevo",vm.state.value.holidays.single().name)
    }
    @Test fun coordinatorDeniedWriteIsReported()=runTest {
        val vm=open("COORDINATOR")
        errors["deleteEvent"]=mutableListOf(403)
        vm.deleteEvent(1)
        advanceUntilIdle()
        assertTrue(vm.state.value.error.orEmpty().contains("autorización"))
    }
    @Test fun networkFailuresDoNotLoseOtherLists()=runTest {
        errors["faq"]=mutableListOf(500)
        val vm=open("ADMIN")
        assertTrue(vm.state.value.error.orEmpty().contains("FAQ"))
        assertNotNull(vm.state.value.dashboard)
        assertEquals(event,vm.state.value.institutionalEvents.single())
    }
    @Test fun unexpectedLoginModeRejected()=runTest {
        assertTrue(runCatching{repo.account(Access.LOGIN,mail,"abc","")}.isFailure)
        assertTrue(runCatching{repo.account(Access.RESET,mail,"abc123456","x")}.isFailure)
        assertTrue(calls.isEmpty())
    }
    @Test fun changePasswordOnlyAfterValidationAndSuccess()=runTest {
        val vm=open("STUDENT")
        var count=0
        vm.changePassword("short","short"){count++}
        advanceUntilIdle()
        vm.changePassword("example-123","example-456"){count++}
        advanceUntilIdle()
        assertFalse("resetPassword" in calls)
        errors["resetPassword"]=mutableListOf(422,403)
        repeat(2) {
            vm.changePassword("example-123","example-123"){count++}
            advanceUntilIdle()
            assertNotNull(vm.state.value.error)
            assertEquals(0,count)
        }
        vm.changePassword("example-123","example-123"){count++}
        advanceUntilIdle()
        assertEquals(1,count)
        assertTrue(vm.state.value.notice.orEmpty().contains("actualizada"))
    }
}
