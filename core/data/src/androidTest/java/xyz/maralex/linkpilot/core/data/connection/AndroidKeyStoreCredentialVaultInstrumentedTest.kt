package xyz.maralex.linkpilot.core.data.connection

import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import xyz.maralex.linkpilot.domain.connection.CredentialUnavailableException

@RunWith(AndroidJUnit4::class)
class AndroidKeyStoreCredentialVaultInstrumentedTest {
    private val vault = AndroidKeyStoreCredentialVault(TEST_KEY_ALIAS)

    @Before
    @After
    fun removeTestKey() {
        val keyStore = java.security.KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(TEST_KEY_ALIAS)) keyStore.deleteEntry(TEST_KEY_ALIAS)
    }

    @Test
    fun encryptDecryptRoundTripUsesAndroidKeyStore() {
        val encrypted = vault.encrypt(PROFILE_A, TEST_SECRET)

        assertTrue(encrypted.isNotBlank())
        org.junit.Assert.assertEquals(TEST_SECRET, vault.decrypt(PROFILE_A, encrypted))
    }

    @Test
    fun eachEncryptionUsesFreshRandomizedIv() {
        val first = vault.encrypt(PROFILE_A, TEST_SECRET)
        val second = vault.encrypt(PROFILE_A, TEST_SECRET)

        assertNotEquals(first, second)
    }

    @Test
    fun ciphertextCannotBeDecryptedForAnotherProfile() {
        val encrypted = vault.encrypt(PROFILE_A, TEST_SECRET)

        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(PROFILE_B, encrypted)
        }
    }

    @Test
    fun modifiedCiphertextFailsAuthentication() {
        val encrypted = vault.encrypt(PROFILE_A, TEST_SECRET)
        val payload = Base64.decode(encrypted, Base64.NO_WRAP)
        payload[payload.lastIndex] = (payload.last().toInt() xor 0x01).toByte()
        val modified = Base64.encodeToString(payload, Base64.NO_WRAP)

        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(PROFILE_A, modified)
        }
    }

    @Test
    fun truncatedPayloadIsRejected() {
        val ivOnly = ByteArray(12) { it.toByte() }
        val truncated = Base64.encodeToString(ivOnly, Base64.NO_WRAP)

        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(PROFILE_A, truncated)
        }
    }

    @Test
    fun missingKeyDoesNotGetSilentlyRecreatedDuringDecryption() {
        val encrypted = vault.encrypt(PROFILE_A, TEST_SECRET)
        deleteKey()

        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(PROFILE_A, encrypted)
        }
        assertTrue(!containsKey())
    }

    @Test
    fun lostKeyInvalidatesOldCiphertextButAllowsNewEncryption() {
        val oldCiphertext = vault.encrypt(PROFILE_A, TEST_SECRET)
        deleteKey()

        assertThrows(CredentialUnavailableException::class.java) {
            vault.decrypt(PROFILE_A, oldCiphertext)
        }

        val newCiphertext = vault.encrypt(PROFILE_A, TEST_SECRET)
        org.junit.Assert.assertEquals(TEST_SECRET, vault.decrypt(PROFILE_A, newCiphertext))
    }

    private fun deleteKey() {
        val keyStore = java.security.KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
    }

    private fun containsKey(): Boolean =
        java.security.KeyStore.getInstance(ANDROID_KEYSTORE).run {
            load(null)
            containsAlias(KEY_ALIAS)
        }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TEST_KEY_ALIAS = "xyz.maralex.linkpilot.connection-credentials.instrumented-test"
        private const val PROFILE_A = "instrumented-profile-a"
        private const val PROFILE_B = "instrumented-profile-b"
        private const val TEST_SECRET = "linkpilot-instrumentation-test-secret"
    }
}
