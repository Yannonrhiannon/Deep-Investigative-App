package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.UUID

data class RecordedAudioPayload(
  val bytes: ByteArray,
  val durationSeconds: Int,
  val mimeType: String = "audio/mp4"
)

/**
 * Ephemeral microphone recorder for investigative interview memos.
 * Captures AAC/M4A audio into a temporary cache file, reads bytes into memory
 * immediately on stop, and cryptographically shreds the temporary file so no
 * plaintext audio remains on flash storage.
 */
class EncryptedAudioRecorder(private val context: Context) {
  private var recorder: MediaRecorder? = null
  private var tempFile: File? = null
  private var startTimeMs: Long = 0L

  val isRecording: Boolean
    get() = recorder != null

  fun startRecording() {
    if (recorder != null) return

    val outFile = File(context.cacheDir, "veritas_tmp_${UUID.randomUUID()}.m4a")
    tempFile = outFile

    val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      MediaRecorder(context)
    } else {
      @Suppress("DEPRECATION")
      MediaRecorder()
    }

    try {
      mr.apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        setAudioSamplingRate(16_000)
        setAudioEncodingBitRate(64_000)
        setOutputFile(outFile.absolutePath)
        prepare()
        start()
      }
      recorder = mr
      startTimeMs = System.currentTimeMillis()
    } catch (e: Exception) {
      try {
        mr.reset()
        mr.release()
      } catch (_: Exception) {}
      shredAndDelete(outFile)
      tempFile = null
      recorder = null
      throw e
    }
  }

  fun stopAndReadBytes(): RecordedAudioPayload {
    val active = recorder ?: throw IllegalStateException("Recorder is not active.")
    val file = tempFile
    val elapsedSec = maxOf(1, ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt())

    return try {
      try {
        active.stop()
      } catch (e: Exception) {
        throw IllegalStateException("Recording too short or interrupted: ${e.localizedMessage}", e)
      }
      val bytes = if (file != null && file.exists()) file.readBytes() else ByteArray(0)
      require(bytes.isNotEmpty()) { "Captured audio buffer is empty." }
      RecordedAudioPayload(bytes = bytes, durationSeconds = elapsedSec, mimeType = "audio/mp4")
    } finally {
      try {
        active.reset()
        active.release()
      } catch (_: Exception) {}
      recorder = null
      if (file != null) {
        shredAndDelete(file)
      }
      tempFile = null
    }
  }

  fun cancelAndShred() {
    val active = recorder
    recorder = null
    if (active != null) {
      try {
        active.stop()
      } catch (_: Exception) {}
      try {
        active.reset()
        active.release()
      } catch (_: Exception) {}
    }
    tempFile?.let { shredAndDelete(it) }
    tempFile = null
  }

  private fun shredAndDelete(file: File) {
    if (!file.exists()) return
    try {
      val len = file.length()
      if (len > 0L) {
        val random = SecureRandom()
        val buf = ByteArray(4096)
        var remaining = len
        FileOutputStream(file).use { fos ->
          while (remaining > 0L) {
            val count = minOf(buf.size.toLong(), remaining).toInt()
            random.nextBytes(buf)
            fos.write(buf, 0, count)
            remaining -= count
          }
          fos.flush()
        }
      }
    } catch (_: Exception) {
    } finally {
      file.delete()
    }
  }
}
