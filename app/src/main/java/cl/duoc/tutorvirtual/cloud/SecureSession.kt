package cl.duoc.tutorvirtual.cloud

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SessionStore {
    fun save(session:StoredSession)
    fun load():StoredSession?
    fun clear()
}

data class StoredSession(val token: String, val refresh: String, val uid: String, val expiresAt: Long)

/** Token cifrado con Android Keystore: nunca en SharedPreferences en texto plano. */
class SecureSession(context: Context) : SessionStore {
    private val preferences = context.applicationContext.getSharedPreferences("esucar_secure_session", Context.MODE_PRIVATE)
    private val alias = "esucar_session_aes_v1"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build())
        return generator.generateKey()
    }

    override fun save(session: StoredSession) {
        val json = JSONObject().apply {
            put("token",session.token); put("refresh",session.refresh)
            put("uid",session.uid); put("expiry",session.expiresAt)
        }.toString()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key())
        val encrypted = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        preferences.edit()
            .putString("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    override fun load(): StoredSession? {
        val data = preferences.getString("data",null) ?: return null
        val iv = preferences.getString("iv",null) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)))
            val json = JSONObject(String(cipher.doFinal(Base64.decode(data,Base64.NO_WRAP)),Charsets.UTF_8))
            StoredSession(json.getString("token"),json.getString("refresh"),json.getString("uid"),json.getLong("expiry"))
        } catch (_: Exception) { clear(); null }
    }
    override fun clear() { preferences.edit().clear().apply() }
}
