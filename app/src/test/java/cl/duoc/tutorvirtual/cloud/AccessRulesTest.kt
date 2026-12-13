package cl.duoc.tutorvirtual.cloud
import org.junit.Assert.*
import org.junit.Test
class AccessRulesTest {
    @Test fun rejectsInvalidAddresses() {
        for (v in listOf("", "x@", "x@a", "a b@x.cl","x@@a.cl","a@.cl","a".repeat(250)+"@abc.cl")) assertFalse(AccessRules.email(v))
        assertTrue(AccessRules.email("prueba+1@ejemplo.cl"))
    }
    @Test fun existingPasswordsRemainValid() {
        assertTrue(AccessRules.password(Access.LOGIN,"abc"))
        assertFalse(AccessRules.password(Access.LOGIN," "))
        assertTrue(AccessRules.password(Access.RECOVER,""))
    }
    @Test fun newPasswordsHaveMinimumLength() {
        for (m in listOf(Access.REGISTER,Access.RESET)) {
            assertFalse(AccessRules.password(m,"1234567"))
            assertFalse(AccessRules.password(m,"        "))
            assertTrue(AccessRules.password(m,"12345678"))
        }
    }
    @Test fun recoveryCodeIsNumeric() {
        assertFalse(AccessRules.code("12345"))
        assertFalse(AccessRules.code("12345a"))
        assertTrue(AccessRules.code("001234"))
        assertTrue(AccessRules.code("12345678"))
    }
}
