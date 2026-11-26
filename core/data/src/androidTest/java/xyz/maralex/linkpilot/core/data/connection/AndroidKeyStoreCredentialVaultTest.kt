package xyz.maralex.linkpilot.core.data.connection

import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import xyz.maralex.linkpilot.domain.connection.CredentialUnavailableException

@RunWith(AndroidJUnit4::class)
class AndroidKeyStoreCredentialVaultTest {
    private val vault = AndroidKeyStoreCredentialVault()

    @Test fun encryptAndDecryptRoundTrip() {
        val profileId = UUID.randomUUID().toString()
        val apiKey = "linkpilot-test-" + UUID.randomUUID()
        val encrypted = vault.encrypt(profileId, apiKey)
        assertEquals(apiKey, vault.decrypt(profileId, encrypted))
        assertFalse(encrypted.contains(apiKey))
    }

    @Test fun rejectsInvalidBase64Payload() {
        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(UUID.randomUUID().toString(), "%%%")
        }
    }

    @Test fun rejectsPayloadWithoutCiphertextAndAuthenticationTag() {
        val tooShort = Base64.encodeToString(ByteArray(12), Base64.NO_WRAP)
        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(UUID.randomUUID().toString(), tooShort)
        }
    }

    @Test fun rejectsCiphertextBoundToAnotherProfile() {
        val encrypted = vault.encrypt("profile-a", "private-api-key")
        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt("profile-b", encrypted)
        }
    }

    @Test fun rejectsModifiedCiphertext() {
        val profileId = UUID.randomUUID().toString()
        val encrypted = vault.encrypt(profileId, "private-api-key")
        val bytes = Base64.decode(encrypted, Base64.NO_WRAP)
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0x01).toByte()
        val modified = Base64.encodeToString(bytes, Base64.NO_WRAP)
        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(profileId, modified)
        }
    }
}
