package cl.esucar;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.web.server.ResponseStatusException;
class CalendarTest {
    LocalDate day=LocalDate.of(2026,12,13);
    @Test void createsManagedEvent() {
        var e=new CalendarService.Event(" Clase ",day,day,null);
        assertEquals("Clase",e.fields(true).get("title"));
        assertEquals("Gestión ESUCAR",e.fields(true).get("source_document"));
        assertEquals(2026,e.fields(true).get("academic_year"));
        assertFalse(e.fields(false).containsKey("source_document"));
    }
    @Test void rejectsReversedDates() {
        assertThrows(ResponseStatusException.class,()->new CalendarService.Event("Clase",day,day.minusDays(1),"").fields(false));
    }
    @Test void rejectsBlankTitle() {
        assertThrows(ResponseStatusException.class,()->new CalendarService.Event(" ",day,day,"").fields(true));
    }
}
