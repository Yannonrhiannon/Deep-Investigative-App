package com.example.crypto

/**
 * Pure Kotlin Base64 implementation ensuring 100% deterministic encoding/decoding
 * on all Android API levels, local JVM unit tests, and host environments without
 * reliance on android.util.Base64 stubs.
 */
object Base64Util {
  private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

  fun encode(data: ByteArray): String {
    val sb = StringBuilder((data.size * 4 + 2) / 3)
    var i = 0
    while (i < data.size) {
      val b0 = data[i++].toInt() and 0xFF
      val b1 = if (i < data.size) data[i++].toInt() and 0xFF else -1
      val b2 = if (i < data.size) data[i++].toInt() and 0xFF else -1

      val d0 = b0 ushr 2
      val d1 = ((b0 and 0x03) shl 4) or (if (b1 >= 0) (b1 ushr 4) else 0)
      val d2 = if (b1 >= 0) (((b1 and 0x0F) shl 2) or (if (b2 >= 0) (b2 ushr 6) else 0)) else -1
      val d3 = if (b2 >= 0) (b2 and 0x3F) else -1

      sb.append(ALPHABET[d0])
      sb.append(ALPHABET[d1])
      sb.append(if (d2 >= 0) ALPHABET[d2] else '=')
      sb.append(if (d3 >= 0) ALPHABET[d3] else '=')
    }
    return sb.toString()
  }

  fun decode(encoded: String): ByteArray {
    val clean = encoded.filter { !it.isWhitespace() }
    if (clean.isEmpty()) return ByteArray(0)

    val padding = clean.count { it == '=' }
    val outLen = (clean.length * 3) / 4 - padding
    val out = ByteArray(outLen)

    var inIdx = 0
    var outIdx = 0

    while (inIdx < clean.length) {
      val c0 = clean[inIdx++]
      val c1 = if (inIdx < clean.length) clean[inIdx++] else '='
      val c2 = if (inIdx < clean.length) clean[inIdx++] else '='
      val c3 = if (inIdx < clean.length) clean[inIdx++] else '='

      val v0 = ALPHABET.indexOf(c0)
      val v1 = ALPHABET.indexOf(c1)
      val v2 = if (c2 == '=') 0 else ALPHABET.indexOf(c2)
      val v3 = if (c3 == '=') 0 else ALPHABET.indexOf(c3)

      if (v0 < 0 || v1 < 0 || (c2 != '=' && v2 < 0) || (c3 != '=' && v3 < 0)) {
        throw IllegalArgumentException("Invalid Base64 character in input")
      }

      val triple = (v0 shl 18) or (v1 shl 12) or (v2 shl 6) or v3

      if (outIdx < outLen) out[outIdx++] = (triple ushr 16).toByte()
      if (c2 != '=' && outIdx < outLen) out[outIdx++] = (triple ushr 8).toByte()
      if (c3 != '=' && outIdx < outLen) out[outIdx++] = triple.toByte()
    }

    return out
  }
}
