package com.example

import com.example.crypto.CryptoEngine
import com.example.data.notes.DecryptedResearchNote
import com.example.data.notes.RoomEncryptionTransformer
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun testPbkdf2MasterKeyDerivationAndSymmetricEncryption() {
    val passphrase = "InvestigativeMasterPassphrase2026!"
    val salt = CryptoEngine.generateSalt(16)
    val masterKey = CryptoEngine.deriveMasterKey(passphrase.toCharArray(), salt)

    assertEquals("AES", masterKey.algorithm)
    assertEquals(32, masterKey.encoded.size) // 256 bits

    val plainSecret = "TOP SECRET: Offshore banking ledger #99421-BVI with $2.45M kickback."
    val encrypted = CryptoEngine.encryptSymmetric(plainSecret.toByteArray(StandardCharsets.UTF_8), masterKey)

    assertTrue(encrypted.size > plainSecret.length)

    val decryptedBytes = CryptoEngine.decryptSymmetric(encrypted, masterKey)
    val decryptedText = String(decryptedBytes, StandardCharsets.UTF_8)
    assertEquals(plainSecret, decryptedText)
  }

  @Test(expected = Exception::class)
  fun testTamperedCiphertextThrowsAuthenticationException() {
    val masterKey = CryptoEngine.deriveMasterKey("securepass".toCharArray(), CryptoEngine.generateSalt())
    val plain = "Unredacted laboratory report #8819."
    val encrypted = CryptoEngine.encryptSymmetric(plain.toByteArray(StandardCharsets.UTF_8), masterKey)

    // Flip a bit in the ciphertext to simulate tampering
    val tampered = encrypted.clone()
    tampered[tampered.size - 5] = (tampered[tampered.size - 5].toInt() xor 0xFF).toByte()

    // Must fail authentication tag validation
    CryptoEngine.decryptSymmetric(tampered, masterKey)
  }

  @Test
  fun testSha256ChecksumAndFingerprinting() {
    val sampleData = "Corroborated soil test sample #4".toByteArray(StandardCharsets.UTF_8)
    val checksum = CryptoEngine.computeSha256(sampleData)

    assertEquals(64, checksum.length) // 256 bits hex
    val fingerprint = CryptoEngine.formatFingerprint(checksum)
    assertTrue(fingerprint.contains(":"))
    assertEquals(8, fingerprint.split(":").size)
  }

  @Test
  fun testRsaArmorExportAndHybridDispatch() {
    val keyPair = CryptoEngine.generateRsaKeyPair()
    val armoredPublic = CryptoEngine.exportPublicKeyArmor(keyPair.public)
    assertTrue(armoredPublic.contains("BEGIN VERITAS PUBLIC KEY BLOCK"))
    assertTrue(armoredPublic.contains("END VERITAS PUBLIC KEY BLOCK"))

    val reimportedPublic = CryptoEngine.importPublicKey(armoredPublic)
    assertNotNull(reimportedPublic)

    val testMessage = "Whistleblower drop location: Locker 42, Harbor Terminal."
    val fingerprint = "4F9B:8812:CC00:9941"
    val armoredDispatch = CryptoEngine.encryptDispatch(testMessage, keyPair.public, fingerprint)

    assertTrue(armoredDispatch.contains("BEGIN VERITAS ENCRYPTED TRANSMISSION"))
    assertTrue(armoredDispatch.contains("Recipient-Fingerprint: $fingerprint"))

    val decryptedDispatch = CryptoEngine.decryptDispatch(armoredDispatch, keyPair.private)
    assertEquals(testMessage, decryptedDispatch)
  }

  @Test
  fun testRoomEncryptionTransformerAtRest() {
    val salt = CryptoEngine.generateSalt(16)
    val masterKey = CryptoEngine.deriveMasterKey("JournalistVaultMaster2026!".toCharArray(), salt)

    val plainNote = DecryptedResearchNote(
      id = "note-test-01",
      projectId = "probe-offshore",
      title = "Confidential Banking Ledger",
      content = "Mayor Vance received 2.45M in shell company transfer.",
      tags = listOf("Corruption", "Kickback", "Bank")
    )

    // Encrypt for Room SQLite storage
    val storedEntity = RoomEncryptionTransformer.encryptForStorage(plainNote, masterKey)

    // Verify stored entity has ciphertext and zero plaintext exposure
    assertTrue(storedEntity.isEncrypted)
    assertNotEquals("Confidential Banking Ledger", storedEntity.title)
    assertNotEquals("Mayor Vance received 2.45M in shell company transfer.", storedEntity.content)

    // Decrypt back using master key
    val restoredNote = RoomEncryptionTransformer.decryptFromStorage(storedEntity, masterKey)
    assertEquals(plainNote.title, restoredNote.title)
    assertEquals(plainNote.content, restoredNote.content)
    assertEquals(plainNote.tags, restoredNote.tags)
    assertTrue(restoredNote.sha256Checksum.isNotBlank())
  }
}
