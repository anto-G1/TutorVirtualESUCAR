package cl.duoc.tutorvirtual.cloud

internal val roles = linkedMapOf("STUDENT" to "Estudiante", "TEACHER" to "Profesor guía",
    "COORDINATOR" to "Coordinación", "ADMIN" to "Administración")
internal val stages = linkedMapOf("NOT_STARTED" to "Sin iniciar", "IN_PROGRESS" to "En curso",
    "SUBMITTED" to "Por revisar", "OBSERVED" to "Con observaciones", "APPROVED" to "Aprobados")

data class Step(val title:String, val status:String)
data class Member(val id:String,val name:String,val role:String,val program:String,
    val guides:String,val assigned:Int,val steps:List<Step>)
data class Question(val id:Long=0,val chapter:String="",val question:String="",val answer:String="",val active:Boolean=true) {
    fun valid() = chapter.trim().length in 1..200 && question.trim().length in 1..600 && answer.trim().length in 1..10000
}
data class Dashboard(val people:List<Member>, val questions:List<Question>)
internal fun List<Step>.approved() = count { it.status=="APPROVED" }
internal fun List<Step>.percent() = if(isEmpty()) 0 else approved()*100/size
