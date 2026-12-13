package cl.duoc.tutorvirtual.cloud
import org.junit.Test
import org.junit.Assert.*
class ManagementTest {
    @Test fun emptyProgram() { assertEquals(0,emptyList<Step>().percent()) }
    @Test fun pendingIsNotApproved() {
        val steps=listOf(Step("A","SUBMITTED"),Step("B","APPROVED"),Step("C","OBSERVED"))
        assertEquals(33,steps.percent())
        assertEquals(1,steps.approved())
    }
    @Test fun questionValidation() {
        val q=Question(0,"Guía","Pregunta","Respuesta")
        assertTrue(q.valid())
        assertFalse(q.copy(answer="   ").valid())
        assertFalse(q.copy(question="a".repeat(601)).valid())
        assertFalse(q.copy(chapter="a".repeat(201)).valid())
    }
}
