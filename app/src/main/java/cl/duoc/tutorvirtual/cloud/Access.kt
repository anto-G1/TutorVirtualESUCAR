package cl.duoc.tutorvirtual.cloud

internal enum class Access(val label: String) {
    LOGIN("Iniciar sesión"), REGISTER("Crear cuenta"), CONFIRM("Confirmar cuenta"), RECOVER("Solicitar código"), RESET("Cambiar contraseña")
}
internal object AccessRules {
    fun email(value: String) = value.length <= 254 && Regex("""[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+""").matches(value)
    fun password(mode: Access, value: String) = when (mode) {
        Access.RECOVER, Access.CONFIRM -> true
        Access.LOGIN -> value.isNotBlank()
        else -> value.isNotBlank() && value.length >= 8
    }
    fun code(value: String) = Regex("[0-9]{6,10}").matches(value)
}


internal fun verificationFields(input:String,email:String,type:String,server:String):Map<String,String>? {
    if(type!="signup" && type!="recovery") return null
    if(AccessRules.code(input)) return mapOf("email" to email,"token" to input,"type" to type)
    if(input.length>4096) return null
    val uri=runCatching { java.net.URI(input) }.getOrNull() ?: return null
    val expected=runCatching { java.net.URI(server) }.getOrNull() ?: return null
    if(uri.scheme!="https" || uri.host==null || uri.host!=expected.host ||
        uri.port!=expected.port || uri.userInfo!=null || uri.path!="/auth/v1/verify") return null
    val fields=uri.rawQuery?.split('&')?.associate { it.substringBefore('=') to it.substringAfter('=',"") } ?: return null
    if(fields["type"]!=type) return null
    val token=fields["token"] ?: return null
    if(!Regex("[A-Za-z0-9_-]{20,512}").matches(token)) return null
    return mapOf("token_hash" to token,"type" to type)
}
