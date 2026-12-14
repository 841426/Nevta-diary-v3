package com.example.data.crypto

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object DiaryShareCrypto {

    const val PAYLOAD_PREFIX = "NEVTA1:"
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_BITS = 256
    private val FILE_ID_REGEX = Regex("^[a-zA-Z0-9_-]{10,128}$")
    private val CODE_EXTRACT_REGEX = Regex("NEVTA1:[A-Za-z0-9_-]+")

    fun generateRandomPin(): String {
        val number = SecureRandom().nextInt(9000) + 1000
        return number.toString()
    }

    fun encryptFileId(fileId: String, pin: String): String {
        val cleanId = fileId.trim()
        val cleanPin = pin.filter { it.isDigit() }
        require(cleanId.isNotEmpty()) { "File ID cannot be empty" }
        require(cleanPin.length == 4) { "PIN must be 4 digits" }

        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }

        val key = deriveAesKey(cleanPin, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(cleanId.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(1 + SALT_BYTES + IV_BYTES + ciphertext.size)
        combined[0] = FORMAT_VERSION
        System.arraycopy(salt, 0, combined, 1, SALT_BYTES)
        System.arraycopy(iv, 0, combined, 1 + SALT_BYTES, IV_BYTES)
        System.arraycopy(ciphertext, 0, combined, 1 + SALT_BYTES + IV_BYTES, ciphertext.size)

        return PAYLOAD_PREFIX + encodeUrlSafeNoPadding(combined)
    }

    fun extractInviteCode(rawInput: String): String {
        val trimmed = rawInput.trim()
        return CODE_EXTRACT_REGEX.find(trimmed)?.value ?: trimmed
    }

    fun decryptFileId(rawPayload: String, pin: String): Result<String> {
        val extracted = extractInviteCode(rawPayload)
        val cleanPin = pin.filter { it.isDigit() }
        if (!extracted.startsWith(PAYLOAD_PREFIX) || cleanPin.length != 4) {
            return Result.failure(IllegalArgumentException("Invalid PIN or QR Code"))
        }

        val encoded = extracted.removePrefix(PAYLOAD_PREFIX)
        return runCatching {
            val combined = decodeUrlSafeNoPadding(encoded)
            val minSize = 1 + SALT_BYTES + IV_BYTES + 16 + 1
            if (combined.size < minSize || combined[0] != FORMAT_VERSION) {
                throw IllegalArgumentException("Invalid payload")
            }

            val salt = combined.copyOfRange(1, 1 + SALT_BYTES)
            val iv = combined.copyOfRange(1 + SALT_BYTES, 1 + SALT_BYTES + IV_BYTES)
            val ciphertext = combined.copyOfRange(1 + SALT_BYTES + IV_BYTES, combined.size)

            val key = deriveAesKey(cleanPin, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            val fileId = String(plainBytes, Charsets.UTF_8).trim()
            if (!FILE_ID_REGEX.matches(fileId)) {
                throw IllegalArgumentException("Invalid decrypted file ID")
            }
            fileId
        }
    }

    private fun deriveAesKey(pin: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val secret = factory.generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }

    // Pure-Kotlin RFC 4648 URL-safe Base64 (no padding) so minSdk 24 & JVM unit tests both work identically.
    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private fun encodeUrlSafeNoPadding(data: ByteArray): String {
        val out = StringBuilder(((data.size * 4) + 2) / 3)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val hasB1 = i + 1 < data.size
            val hasB2 = i + 2 < data.size
            val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0

            out.append(B64_ALPHABET[b0 ushr 2])
            out.append(B64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) {
                out.append(B64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (hasB2) {
                out.append(B64_ALPHABET[b2 and 0x3F])
            }
            i += 3
        }
        return out.toString()
    }

    private fun decodeUrlSafeNoPadding(input: String): ByteArray {
        val clean = input.trim().trimEnd('=')
        if (clean.isEmpty()) return ByteArray(0)
        val out = ByteArray((clean.length * 3) / 4)
        var outIdx = 0
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            val val6 = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '-', '+' -> 62
                '_', '/' -> 63
                else -> throw IllegalArgumentException("Invalid base64 char")
            }
            buffer = (buffer shl 6) or val6
            bitsLeft += 6
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                if (outIdx < out.size) {
                    out[outIdx++] = ((buffer shr bitsLeft) and 0xFF).toByte()
                }
            }
        }
        return if (outIdx == out.size) out else out.copyOf(outIdx)
    }
}
