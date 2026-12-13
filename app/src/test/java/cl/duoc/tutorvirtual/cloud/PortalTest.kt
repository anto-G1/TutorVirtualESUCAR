package cl.duoc.tutorvirtual.cloud

import org.junit.Assert.assertEquals
import org.junit.Test

class PortalTest {
    @Test fun studentStartsOnHome() {
        assertEquals(listOf(0,1,2,3,4), Portal.forRole("STUDENT").routes)
    }
    @Test fun teacherRetainsReviewTab() {
        assertEquals(1, Portal.forRole("TEACHER").route(1))
    }
    @Test fun managersStartOnCalendarWithoutStudentWork() {
        for (role in listOf("ADMIN", "COORDINATOR")) {
            val portal = Portal.forRole(role)
            assertEquals(listOf(3,2,4), portal.routes)
            assertEquals(3, portal.route(99))
        }
    }
    @Test fun unknownRoleOnlyShowsProfile() {
        assertEquals(listOf(4), Portal.forRole("UNASSIGNED").routes)
    }
}
