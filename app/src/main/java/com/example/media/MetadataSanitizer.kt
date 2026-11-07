package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.crypto.CryptoEngine
import com.example.crypto.SecureStorageManager
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.crypto.SecretKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SanitizedImportResult(
  val originalFileName: String,
  val sanitizedFileName: String,
  val encryptedFileName: String,
  val sha256Checksum: String,
  val fileSizeBytes: Long,
  val strippedMetadataFields: List<String>
)

/**
 * Zero-Trace Document & Photo Metadata Sanitizer.
 * Strips all EXIF, GPS location coordinates, camera hardware serials,
 * timestamps, and lens fingerprints from imported media before encrypting to AES-256-GCM vault.
 */
object MetadataSanitizer {

  private val strippedFieldsList = listOf(
    "GPS Latitude / Longitude / Altitude",
    "Camera Model & Hardware Serial Number",
    "Capture Timestamp & Subsecond Clock",
    "Owner & Copyright EXIF Headers",
    "Lens Focal Length & Firmware Profile"
  )

  /**
   * Sanitizes an imported media image Uri from the zero-permission Android Photo Picker.
   * Strips all metadata by re-encoding clean pixel buffers, hashes the sanitized payload,
   * and saves the AES-256-GCM ciphertext directly into internal storage.
   */
  suspend fun sanitizeAndEncryptImage(
    context: Context,
    imageUri: Uri,
    suggestedTitle: String,
    storageManager: SecureStorageManager,
    masterKey: SecretKey
  ): SanitizedImportResult = withContext(Dispatchers.IO) {
    val inputStream = context.contentResolver.openInputStream(imageUri)
      ?: throw IllegalArgumentException("Cannot open stream for selected image URI")

    // Decode raw bitmap into memory
    val bitmap = BitmapFactory.decodeStream(inputStream)
      ?: throw IllegalArgumentException("Unsupported image format")
    inputStream.close()

    // Re-encode into clean pristine JPEG stream without any EXIF headers
    val cleanOutputStream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, cleanOutputStream)
    val sanitizedBytes = cleanOutputStream.toByteArray()
    bitmap.recycle()

    // Calculate chain-of-custody checksum on pristine sanitized bytes
    val checksum = CryptoEngine.computeSha256(sanitizedBytes)

    // Store directly into encrypted vault
    val (encryptedFileName, fileSize, _) = storageManager.storeEncryptedData(sanitizedBytes, masterKey)
    val sanitizedFileName = "sanitized_${UUID.randomUUID().toString().take(8)}.jpg"

    return@withContext SanitizedImportResult(
      originalFileName = suggestedTitle.ifBlank { "leaked_photo.jpg" },
      sanitizedFileName = sanitizedFileName,
      encryptedFileName = encryptedFileName,
      sha256Checksum = checksum,
      fileSizeBytes = fileSize,
      strippedMetadataFields = strippedFieldsList
    )
  }
}
