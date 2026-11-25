package xyz.maralex.linkpilot.core.data.connection

import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeyStoreCredentialVaultTest {
    @Test
    fun encryptsAndDecryptsApiKeyWithoutPersistingPlaintext() {
        val vault = AndroidKeyStoreCredentialVault()
        val apiKey = "linkpilot-test-api-key"

        val encrypted = vault.encrypt(apiKey)

        assertNotEquals(apiKey, encrypted)
        assertEquals(apiKey, vault.decrypt(encrypted))
    }

    @Test
    fun rejectsTamperedCiphertext() {
        val vault = AndroidKeyStoreCredentialVault()
        val encrypted = vault.encrypt("linkpilot-test-api-key")
        val payload = Base64.decode(encrypted, Base64.NO_WRAP)
        payload[payload.lastIndex] = (payload.last().toInt() xor 0x01).toByte()
        val tampered = Base64.encodeToString(payload, Base64.NO_WRAP)

        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(tampered)
        }
    }
}
