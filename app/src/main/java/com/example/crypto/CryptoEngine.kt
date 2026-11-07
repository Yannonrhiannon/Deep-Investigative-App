package com.example.crypto

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Robust zero-knowledge cryptographic engine for investigative journalism.
 * Uses AES-256-GCM for authenticated symmetric file and payload encryption,
 * PBKDF2WithHmacSHA256 for passphrase derivation, and RSA-2048 with OAEP
 * for asymmetric end-to-end communication protection and digital fingerprinting.
 */
object CryptoEngine {
  private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
  private const val PBKDF2_ITERATIONS = 65536
  private const val KEY_LENGTH_BITS = 256
  private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
  private const val GCM_IV_LENGTH_BYTES = 12
  private const val GCM_TAG_LENGTH_BITS = 128
  private const val RSA_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"

  private val secureRandom = SecureRandom()

  /**
   * Derives a 256-bit AES SecretKey from a user passphrase and salt.
   */
  fun deriveMasterKey(passphrase: CharArray, salt: ByteArray): SecretKey {
    val spec = PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
    val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
    val keyBytes = factory.generateSecret(spec).encoded
    spec.clearPassword()
    return SecretKeySpec(keyBytes, "AES")
  }

  /**
   * Generates a cryptographically random salt of given byte length.
   */
  fun generateSalt(length: Int = 16): ByteArray {
    val salt = ByteArray(length)
    secureRandom.nextBytes(salt)
    return salt
  }

  /**
   * Encrypts plaintext bytes using AES-256-GCM.
   * Format of output: [12-byte IV] + [Ciphertext with 16-byte GCM Tag]
   */
  fun encryptSymmetric(plaintext: ByteArray, secretKey: SecretKey): ByteArray {
    val iv = ByteArray(GCM_IV_LENGTH_BYTES)
    secureRandom.nextBytes(iv)

    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
    cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec)

    val cipherBytes = cipher.doFinal(plaintext)
    val result = ByteArray(iv.size + cipherBytes.size)
    System.arraycopy(iv, 0, result, 0, iv.size)
    System.arraycopy(cipherBytes, 0, result, iv.size, cipherBytes.size)
    return result
  }

  /**
   * Decrypts ciphertext bytes that were encrypted using encryptSymmetric.
   */
  fun decryptSymmetric(encryptedPayload: ByteArray, secretKey: SecretKey): ByteArray {
    require(encryptedPayload.size > GCM_IV_LENGTH_BYTES) { "Invalid ciphertext length" }

    val iv = ByteArray(GCM_IV_LENGTH_BYTES)
    System.arraycopy(encryptedPayload, 0, iv, 0, GCM_IV_LENGTH_BYTES)

    val cipherBytes = ByteArray(encryptedPayload.size - GCM_IV_LENGTH_BYTES)
    System.arraycopy(encryptedPayload, GCM_IV_LENGTH_BYTES, cipherBytes, 0, cipherBytes.size)

    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
    cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

    return cipher.doFinal(cipherBytes)
  }

  /**
   * Encrypts a string using AES-256-GCM and encodes as Base64.
   */
  fun encryptStringToBase64(plainText: String, secretKey: SecretKey): String {
    val encrypted = encryptSymmetric(plainText.toByteArray(StandardCharsets.UTF_8), secretKey)
    return Base64Util.encode(encrypted)
  }

  /**
   * Decrypts a Base64 encoded AES-256-GCM ciphertext to string.
   */
  fun decryptStringFromBase64(base64Cipher: String, secretKey: SecretKey): String {
    val cipherBytes = Base64Util.decode(base64Cipher)
    val plainBytes = decryptSymmetric(cipherBytes, secretKey)
    return String(plainBytes, StandardCharsets.UTF_8)
  }

  /**
   * Encrypts a file on disk directly to an encrypted destination file.
   */
  fun encryptFile(inputFile: File, outputFile: File, secretKey: SecretKey) {
    val inputBytes = FileInputStream(inputFile).use { it.readBytes() }
    val encryptedBytes = encryptSymmetric(inputBytes, secretKey)
    FileOutputStream(outputFile).use { it.write(encryptedBytes) }
  }

  /**
   * Decrypts an encrypted file on disk to a destination file.
   */
  fun decryptFile(encryptedFile: File, outputFile: File, secretKey: SecretKey) {
    val encryptedBytes = FileInputStream(encryptedFile).use { it.readBytes() }
    val decryptedBytes = decryptSymmetric(encryptedBytes, secretKey)
    FileOutputStream(outputFile).use { it.write(decryptedBytes) }
  }

  /**
   * Computes SHA-256 checksum for chain-of-custody verification.
   */
  fun computeSha256(data: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val hash = digest.digest(data)
    return hash.joinToString("") { "%02x".format(it) }
  }

  /**
   * Formats a SHA-256 hash into human-verifiable colon-delimited fingerprint.
   * e.g., 4F:9B:C1:...
   */
  fun formatFingerprint(sha256Hex: String): String {
    return sha256Hex.uppercase().chunked(4).take(8).joinToString(":")
  }

  /**
   * Generates a 2048-bit RSA KeyPair for End-to-End messaging.
   */
  fun generateRsaKeyPair(): KeyPair {
    val kpg = KeyPairGenerator.getInstance("RSA")
    kpg.initialize(2048, secureRandom)
    return kpg.generateKeyPair()
  }

  /**
   * Exports an RSA Public Key to ASCII Armored format.
   */
  fun exportPublicKeyArmor(publicKey: PublicKey): String {
    val base64 = Base64Util.encode(publicKey.encoded).chunked(64).joinToString("\n")
    return buildString {
      appendLine("-----BEGIN VERITAS PUBLIC KEY BLOCK-----")
      appendLine("Version: Veritas-Armor-2.0")
      appendLine("Type: RSA-2048 / OAEP-SHA256")
      appendLine(base64)
      append("-----END VERITAS PUBLIC KEY BLOCK-----")
    }
  }

  /**
   * Imports an RSA Public Key from ASCII Armored or raw Base64 string.
   */
  fun importPublicKey(armorString: String): PublicKey {
    val cleanBase64 = armorString
      .replace("-----BEGIN VERITAS PUBLIC KEY BLOCK-----", "")
      .replace("-----END VERITAS PUBLIC KEY BLOCK-----", "")
      .lines()
      .filterNot { it.startsWith("Version:") || it.startsWith("Type:") }
      .joinToString("")
      .trim()
    val decoded = Base64Util.decode(cleanBase64)
    val spec = X509EncodedKeySpec(decoded)
    val kf = KeyFactory.getInstance("RSA")
    return kf.generatePublic(spec)
  }

  /**
   * Exports an RSA Private Key to ASCII Armored format.
   */
  fun exportPrivateKeyArmor(privateKey: PrivateKey): String {
    val base64 = Base64Util.encode(privateKey.encoded).chunked(64).joinToString("\n")
    return buildString {
      appendLine("-----BEGIN VERITAS PRIVATE KEY BLOCK-----")
      appendLine("Classification: TOP SECRET // JOURNALIST MASTER KEY")
      appendLine(base64)
      append("-----END VERITAS PRIVATE KEY BLOCK-----")
    }
  }

  /**
   * Imports an RSA Private Key from ASCII Armored or raw Base64 string.
   */
  fun importPrivateKey(armorString: String): PrivateKey {
    val cleanBase64 = armorString
      .replace("-----BEGIN VERITAS PRIVATE KEY BLOCK-----", "")
      .replace("-----END VERITAS PRIVATE KEY BLOCK-----", "")
      .lines()
      .filterNot { it.startsWith("Classification:") }
      .joinToString("")
      .trim()
    val decoded = Base64Util.decode(cleanBase64)
    val spec = PKCS8EncodedKeySpec(decoded)
    val kf = KeyFactory.getInstance("RSA")
    return kf.generatePrivate(spec)
  }

  /**
   * Encrypts a message using recipient's RSA public key (Hybrid Envelope).
   * Generates an ephemeral AES-256 session key, encrypts the payload with AES-GCM,
   * encrypts the session key with RSA-OAEP, and outputs a formatted armored dispatch.
   */
  fun encryptDispatch(
    message: String,
    recipientPublicKey: PublicKey,
    recipientFingerprint: String
  ): String {
    // 1. Generate ephemeral 256-bit AES session key
    val sessionKeyBytes = ByteArray(32)
    secureRandom.nextBytes(sessionKeyBytes)
    val sessionKey = SecretKeySpec(sessionKeyBytes, "AES")

    // 2. Encrypt plaintext payload with AES-GCM
    val encryptedPayload = encryptSymmetric(message.toByteArray(StandardCharsets.UTF_8), sessionKey)

    // 3. Encrypt session key with RSA-OAEP
    val rsaCipher = Cipher.getInstance(RSA_TRANSFORMATION)
    rsaCipher.init(Cipher.ENCRYPT_MODE, recipientPublicKey)
    val encryptedSessionKey = rsaCipher.doFinal(sessionKeyBytes)

    // Combine: [4 bytes key length] + [encryptedSessionKey] + [encryptedPayload]
    val envelopeBytes = ByteArray(4 + encryptedSessionKey.size + encryptedPayload.size)
    val keyLength = encryptedSessionKey.size
    envelopeBytes[0] = (keyLength ushr 24).toByte()
    envelopeBytes[1] = (keyLength ushr 16).toByte()
    envelopeBytes[2] = (keyLength ushr 8).toByte()
    envelopeBytes[3] = keyLength.toByte()

    System.arraycopy(encryptedSessionKey, 0, envelopeBytes, 4, encryptedSessionKey.size)
    System.arraycopy(encryptedPayload, 0, envelopeBytes, 4 + encryptedSessionKey.size, encryptedPayload.size)

    val base64Envelope = Base64Util.encode(envelopeBytes).chunked(64).joinToString("\n")

    return buildString {
      appendLine("-----BEGIN VERITAS ENCRYPTED TRANSMISSION-----")
      appendLine("Recipient-Fingerprint: $recipientFingerprint")
      appendLine("Cipher: RSA-OAEP-2048 + AES-256-GCM")
      appendLine("Integrity: Authenticated-GCM-Tag")
      appendLine()
      appendLine(base64Envelope)
      append("-----END VERITAS ENCRYPTED TRANSMISSION-----")
    }
  }

  /**
   * Decrypts an armored transmission using the journalist's RSA private key.
   */
  fun decryptDispatch(armoredTransmission: String, privateKey: PrivateKey): String {
    val lines = armoredTransmission.lines()
    val base64Builder = StringBuilder()
    var isReadingPayload = false

    for (line in lines) {
      val trimmed = line.trim()
      if (trimmed == "-----BEGIN VERITAS ENCRYPTED TRANSMISSION-----") {
        continue
      }
      if (trimmed == "-----END VERITAS ENCRYPTED TRANSMISSION-----") {
        break
      }
      if (trimmed.isEmpty()) {
        isReadingPayload = true
        continue
      }
      if (isReadingPayload) {
        base64Builder.append(trimmed)
      }
    }

    val envelopeBytes = Base64Util.decode(base64Builder.toString())
    require(envelopeBytes.size > 4) { "Invalid transmission envelope" }

    val keyLength = ((envelopeBytes[0].toInt() and 0xFF) shl 24) or
        ((envelopeBytes[1].toInt() and 0xFF) shl 16) or
        ((envelopeBytes[2].toInt() and 0xFF) shl 8) or
        (envelopeBytes[3].toInt() and 0xFF)

    val encryptedSessionKey = ByteArray(keyLength)
    System.arraycopy(envelopeBytes, 4, encryptedSessionKey, 0, keyLength)

    val payloadLength = envelopeBytes.size - 4 - keyLength
    val encryptedPayload = ByteArray(payloadLength)
    System.arraycopy(envelopeBytes, 4 + keyLength, encryptedPayload, 0, payloadLength)

    // Decrypt session key using RSA
    val rsaCipher = Cipher.getInstance(RSA_TRANSFORMATION)
    rsaCipher.init(Cipher.DECRYPT_MODE, privateKey)
    val sessionKeyBytes = rsaCipher.doFinal(encryptedSessionKey)
    val sessionKey = SecretKeySpec(sessionKeyBytes, "AES")

    // Decrypt payload using AES-GCM
    val decryptedBytes = decryptSymmetric(encryptedPayload, sessionKey)

    // Clear session key from memory
    Arrays.fill(sessionKeyBytes, 0.toByte())

    return String(decryptedBytes, StandardCharsets.UTF_8)
  }

  /**
   * Securely overwrites a byte array with zeroes.
   */
  fun wipe(data: ByteArray) {
    Arrays.fill(data, 0.toByte())
  }
}
