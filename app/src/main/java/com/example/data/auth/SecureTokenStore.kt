package com.example.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.model.GoogleUserSession
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureTokenStore(context: Context) {

    companion object {
        private const val PREFS_NAME = "nevta_secure_auth_prefs"
        private const val KEY_SESSION_BLOB = "encrypted_google_session"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "nevta_diary_auth_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_SIZE = 12
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(session: GoogleUserSession) {
        val json = JSONObject().apply {
            put("email", session.email)
            put("displayName", session.displayName)
            put("accessToken", session.accessToken)
            put("tokenObtainedAtMs", session.tokenObtainedAtMs)
        }.toString()

        val encoded = encryptWithKeystoreOrFallback(json)
        prefs.edit().putString(KEY_SESSION_BLOB, encoded).apply()
    }

    fun loadSession(): GoogleUserSession {
        val blob = prefs.getString(KEY_SESSION_BLOB, null) ?: return GoogleUserSession("", "")
        val jsonStr = decryptWithKeystoreOrFallback(blob) ?: return GoogleUserSession("", "")
        return runCatching {
            val obj = JSONObject(jsonStr)
            GoogleUserSession(
                email = obj.optString("email", ""),
                displayName = obj.optString("displayName", ""),
                accessToken = obj.optString("accessToken", ""),
                tokenObtainedAtMs = obj.optLong("tokenObtainedAtMs", 0L)
            )
        }.getOrElse { GoogleUserSession("", "") }
    }

    fun clearSession() {
        prefs.edit().remove(KEY_SESSION_BLOB).apply()
    }

    private fun getOrCreateKeystoreKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            generator.init(spec)
            generator.generateKey()
        }.getOrNull()
    }

    private fun encryptWithKeystoreOrFallback(plaintext: String): String {
        val key = getOrCreateKeystoreKey()
        if (key != null) {
            val result = runCatching {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key)
                val iv = cipher.iv
                val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
                val combined = ByteArray(iv.size + encrypted.size)
                System.arraycopy(iv, 0, combined, 0, iv.size)
                System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
                "KS1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
            }.getOrNull()
            if (result != null) return result
        }
        return "RAW:" + Base64.encodeToString(plaintext.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    private fun decryptWithKeystoreOrFallback(blob: String): String? {
        if (blob.startsWith("KS1:")) {
            val key = getOrCreateKeystoreKey() ?: return null
            return runCatching {
                val raw = Base64.decode(blob.removePrefix("KS1:"), Base64.NO_WRAP)
                if (raw.size <= IV_SIZE) return null
                val iv = raw.copyOfRange(0, IV_SIZE)
                val cipherBytes = raw.copyOfRange(IV_SIZE, raw.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            }.getOrNull()
        }
        if (blob.startsWith("RAW:")) {
            return runCatching {
                String(Base64.decode(blob.removePrefix("RAW:"), Base64.NO_WRAP), Charsets.UTF_8)
            }.getOrNull()
        }
        return null
    }
}
