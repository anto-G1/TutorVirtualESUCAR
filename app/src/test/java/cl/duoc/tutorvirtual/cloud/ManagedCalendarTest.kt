package cl.duoc.tutorvirtual.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ManagedCalendarTest {
    @Test fun allInvalidFieldsAreReportedTogether() {
        assertEquals(setOf("title","start","end","note"),eventErrors(" ","2026-02-29","", "a".repeat(501)).keys)
        assertEquals(setOf("end"),eventErrors("Clase","2027-01-01","2026-12-31","").keys)
    }
    @Test
    fun normalizesFieldsAndDerivesYearFromStart() {
        assertEquals(
            mapOf("title" to "Reunión", "starts_on" to "2027-12-31",
                "ends_on" to "2028-01-01", "note" to "Sala 2", "academic_year" to 2027),
            institutionalEventFields(" Reunión ", " 2027-12-31 ", "2028-01-01", " Sala 2 ")
        )
    }

    @Test
    fun acceptsEqualDatesAndMaximumLengths() {
        val fields = institutionalEventFields("x".repeat(120), "2028-02-29", "2028-02-29", "x".repeat(500))
        assertEquals(2028, fields["academic_year"])
    }

    @Test
    fun rejectsOutOfBoundsTextAndInvalidDateRanges() {
        val start = "2027-01-02"
        assertThrows(IllegalArgumentException::class.java) { institutionalEventFields(" ", start, start, "") }
        assertThrows(IllegalArgumentException::class.java) { institutionalEventFields("x".repeat(121), start, start, "") }
        assertThrows(IllegalArgumentException::class.java) { institutionalEventFields("Evento", start, start, "x".repeat(501)) }
        assertThrows(IllegalArgumentException::class.java) { institutionalEventFields("Evento", "2027-02-29", start, "") }
        assertThrows(IllegalArgumentException::class.java) { institutionalEventFields("Evento", start, "2027-01-01", "") }
    }
}
