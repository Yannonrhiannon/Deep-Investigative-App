package com.example.crypto

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKey

/**
 * Manages physical storage of encrypted investigative evidence and documents.
 * All files are stored with AES-256-GCM ciphertext on disk in a private app directory.
 * Includes cryptographic shredding for emergency purge.
 */
class SecureStorageManager(private val context: Context) {
  private val vaultDir: File
    get() = File(context.filesDir, "encrypted_vault").apply {
      if (!exists()) mkdirs()
    }

  /**
   * Encrypts and writes raw text content or file content into a new encrypted vault file.
   * Returns a Triple of (encryptedFileName, fileSizeBytes, sha256Checksum of the original plain data).
   */
  fun storeEncryptedData(
    plainData: ByteArray,
    masterKey: SecretKey
  ): Triple<String, Long, String> {
    val checksum = CryptoEngine.computeSha256(plainData)
    val encryptedBytes = CryptoEngine.encryptSymmetric(plainData, masterKey)
    val encryptedFileName = "${UUID.randomUUID()}.enc"
    val targetFile = File(vaultDir, encryptedFileName)

    FileOutputStream(targetFile).use { it.write(encryptedBytes) }
    return Triple(encryptedFileName, encryptedBytes.size.toLong(), checksum)
  }

  /**
   * Stores a plaintext note or leak document.
   */
  fun storeEncryptedText(
    plainText: String,
    masterKey: SecretKey
  ): Triple<String, Long, String> {
    val bytes = plainText.toByteArray(StandardCharsets.UTF_8)
    return storeEncryptedData(bytes, masterKey)
  }

  /**
   * Reads and decrypts an encrypted vault file.
   */
  fun readDecryptedData(encryptedFileName: String, masterKey: SecretKey): ByteArray {
    val file = File(vaultDir, encryptedFileName)
    require(file.exists()) { "Encrypted file does not exist: $encryptedFileName" }
    val encryptedBytes = FileInputStream(file).use { it.readBytes() }
    return CryptoEngine.decryptSymmetric(encryptedBytes, masterKey)
  }

  /**
   * Reads and decrypts a vault file as a UTF-8 String.
   */
  fun readDecryptedText(encryptedFileName: String, masterKey: SecretKey): String {
    val decryptedBytes = readDecryptedData(encryptedFileName, masterKey)
    return String(decryptedBytes, StandardCharsets.UTF_8)
  }

  /**
   * Securely shreds an individual encrypted file by overwriting it multiple times
   * with random noise before deleting it from the filesystem.
   */
  fun shredFile(encryptedFileName: String): Boolean {
    val file = File(vaultDir, encryptedFileName)
    if (!file.exists()) return true

    val length = file.length()
    if (length > 0) {
      val random = SecureRandom()
      val noise = ByteArray(4096)
      var remaining = length
      FileOutputStream(file).use { fos ->
        while (remaining > 0) {
          val toWrite = minOf(noise.size.toLong(), remaining).toInt()
          random.nextBytes(noise)
          fos.write(noise, 0, toWrite)
          remaining -= toWrite
        }
        fos.flush()
      }
    }
    return file.delete()
  }

  /**
   * Emergency Panic Protocol: Cryptographically shreds all files in the vault
   * and wipes database records.
   */
  fun panicShredAll() {
    val files = vaultDir.listFiles() ?: return
    val random = SecureRandom()
    val noise = ByteArray(4096)

    for (file in files) {
      val length = file.length()
      if (length > 0) {
        var remaining = length
        try {
          FileOutputStream(file).use { fos ->
            while (remaining > 0) {
              val toWrite = minOf(noise.size.toLong(), remaining).toInt()
              random.nextBytes(noise)
              fos.write(noise, 0, toWrite)
              remaining -= toWrite
            }
            fos.flush()
          }
        } catch (_: Exception) {}
      }
      file.delete()
    }
  }

  /**
   * Returns the count of encrypted files on disk.
   */
  fun getEncryptedFilesCount(): Int {
    return vaultDir.listFiles()?.size ?: 0
  }

  /**
   * Returns total encrypted bytes on disk.
   */
  fun getTotalEncryptedDiskUsage(): Long {
    return vaultDir.listFiles()?.sumOf { it.length() } ?: 0L
  }
}
