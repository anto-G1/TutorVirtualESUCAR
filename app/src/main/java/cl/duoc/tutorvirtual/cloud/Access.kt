package cl.duoc.tutorvirtual.cloud

internal enum class Access(val label: String) {
    LOGIN("Iniciar sesión"), REGISTER("Crear cuenta"), RECOVER("Solicitar código"), RESET("Cambiar contraseña")
}
internal object AccessRules {
    fun email(value: String) = value.length <= 254 && Regex("""[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+""").matches(value)
    fun password(mode: Access, value: String) = when (mode) {
        Access.RECOVER -> true
        Access.LOGIN -> value.isNotBlank()
        else -> value.isNotBlank() && value.length >= 8
    }
    fun code(value: String) = Regex("[0-9]{6,10}").matches(value)
}
