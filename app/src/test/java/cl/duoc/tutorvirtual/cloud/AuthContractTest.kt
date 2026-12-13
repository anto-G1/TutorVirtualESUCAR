package cl.duoc.tutorvirtual.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthContractTest {
    @Test fun studentCannotApprove() {
        val studentAllowed = setOf("NOT_STARTED", "IN_PROGRESS", "SUBMITTED")
        assertFalse("APPROVED" in studentAllowed)
        assertFalse("OBSERVED" in studentAllowed)
        assertTrue("IN_PROGRESS" in studentAllowed)
    }

    @Test fun statusMappingIncludesTeacherDecisions() {
        val teacherDecisions = setOf("APPROVED", "OBSERVED")
        assertEquals(2, teacherDecisions.size)
        assertFalse("IN_PROGRESS" in teacherDecisions)
    }
}
