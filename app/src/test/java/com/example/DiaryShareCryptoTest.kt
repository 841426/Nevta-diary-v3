package com.example

import com.example.data.crypto.DiaryShareCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryShareCryptoTest {

    @Test
    fun randomPinIsFourDigitsInRange() {
        repeat(25) {
            val pin = DiaryShareCrypto.generateRandomPin()
            assertEquals(4, pin.length)
            val num = pin.toInt()
            assertTrue(num in 1000..9999)
        }
    }

    @Test
    fun encryptAndDecryptRoundTripWithSamePinSucceeds() {
        val sampleFileId = "1aBcD_efGhI-jKlMnOpQrStUvWxYz012345"
        val pin = "4829"
        val payload = DiaryShareCrypto.encryptFileId(sampleFileId, pin)

        assertTrue(payload.startsWith(DiaryShareCrypto.PAYLOAD_PREFIX))
        assertFalse(payload.contains("drive.google.com"))
        assertFalse(payload.contains(sampleFileId))

        val decrypted = DiaryShareCrypto.decryptFileId(payload, pin)
        assertTrue(decrypted.isSuccess)
        assertEquals(sampleFileId, decrypted.getOrNull())
    }

    @Test
    fun extractsInviteCodeFromWhatsAppMessageText() {
        val sampleFileId = "1xYz9876543210_AbCdEfGhIjKlMnOpQr"
        val pin = "7349"
        val code = DiaryShareCrypto.encryptFileId(sampleFileId, pin)
        val whatsAppMessage = "Join \"Sharma Family Wedding\" on Nevta Diary!\nInvite Code:\n$code\nAsk host for PIN."

        val decrypted = DiaryShareCrypto.decryptFileId(whatsAppMessage, pin)
        assertTrue(decrypted.isSuccess)
        assertEquals(sampleFileId, decrypted.getOrNull())
    }

    @Test
    fun wrongPinFailsDecryptionCleanly() {
        val sampleFileId = "1xYz9876543210_AbCdEfGhIjKlMnOpQr"
        val payload = DiaryShareCrypto.encryptFileId(sampleFileId, "1234")

        val decrypted = DiaryShareCrypto.decryptFileId(payload, "9999")
        assertTrue(decrypted.isFailure)
    }

    @Test
    fun tamperedOrMalformedPayloadFailsDecryptionCleanly() {
        val sampleFileId = "1xYz9876543210_AbCdEfGhIjKlMnOpQr"
        val payload = DiaryShareCrypto.encryptFileId(sampleFileId, "5678")
        val tampered = payload.dropLast(4) + "AAAA"

        assertTrue(DiaryShareCrypto.decryptFileId(tampered, "5678").isFailure)
        assertTrue(DiaryShareCrypto.decryptFileId("INVALID:abc", "5678").isFailure)
        assertTrue(DiaryShareCrypto.decryptFileId(payload, "12").isFailure)
    }
}
