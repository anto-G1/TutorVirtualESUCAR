package cl.duoc.tutorvirtual.cloud

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ChileHolidayTest {
    @Test
    fun usesSpanishLocalNameRatherThanEnglishName() {
        val json = """{"date":"2026-01-01","name":"New Year's Day","localName":"Año Nuevo","countryCode":"CL","global":true,"types":["Public"]}"""
        val row = com.google.gson.Gson().fromJson(json, HolidayResponse::class.java)
        assertEquals("Año Nuevo", nationalChileHolidays(2026, listOf(row)).single().name)
    }
    @Test
    fun selectsNationalPublicHolidaysForTheRequestedYear() {
        val holiday = HolidayResponse("2026-09-18", " Fiestas Patrias ", "CL", true, listOf("Public"))
        val earlier = holiday.copy(date = "2026-01-01", localName = "Año Nuevo")
        val rows = listOf(
            holiday, earlier, holiday,
            holiday.copy(national = false), holiday.copy(countryCode = "PE"),
            holiday.copy(types = listOf("Bank")), holiday.copy(date = "2027-09-18"),
            holiday.copy(date = "2026-02-30"), holiday.copy(localName = " ")
        )

        assertEquals(
            listOf(
                ChileHoliday(LocalDate.of(2026, 1, 1), "Año Nuevo"),
                ChileHoliday(LocalDate.of(2026, 9, 18), "Fiestas Patrias")
            ),
            nationalChileHolidays(2026, rows)
        )
    }
}
