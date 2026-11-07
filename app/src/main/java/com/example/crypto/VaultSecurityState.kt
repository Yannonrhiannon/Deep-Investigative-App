package com.example.crypto

import android.content.Context
import android.content.SharedPreferences

import java.security.KeyPair
import java.security.PrivateKey
import java.security.PublicKey
import java.util.Arrays
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the in-memory master encryption key and security perimeter.
 * The master key is derived upon PIN entry and is never persisted to disk in cleartext.
 */
class VaultSecurityState(private val context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences("veritas_security_perimeter", Context.MODE_PRIVATE)

  private val _isUnlocked = MutableStateFlow(false)
  val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

  private val _isSetup = MutableStateFlow(prefs.contains(KEY_SALT))
  val isSetup: StateFlow<Boolean> = _isSetup.asStateFlow()

  private val _isDecoyActive = MutableStateFlow(false)
  val isDecoyActive: StateFlow<Boolean> = _isDecoyActive.asStateFlow()

  private var activeMasterKey: SecretKey? = null
  private var journalistKeyPair: KeyPair? = null

  var onPanicWipeTriggered: (() -> Unit)? = null

  companion object {
    private const val KEY_SALT = "vault_salt"
    private const val KEY_VERIFICATION_CHECK = "vault_verification_token"
    private const val KEY_JOURNALIST_PUB = "journalist_rsa_public"
    private const val KEY_JOURNALIST_PRIV_ENC = "journalist_rsa_private_enc"
    private const val VERIFICATION_SENTINEL = "VERITAS_INTEGRITY_VERIFIED_AUTHENTIC_2026"
    const val DEFAULT_AUTO_LOCK_SECONDS = 180L
  }

  fun getActiveMasterKey(): SecretKey? = activeMasterKey

  fun getJournalistKeyPair(): KeyPair? = journalistKeyPair

  fun getJournalistPublicKeyArmor(): String? {
    return journalistKeyPair?.public?.let { CryptoEngine.exportPublicKeyArmor(it) }
  }

  fun getJournalistPublicKeyFingerprint(): String {
    val pub = journalistKeyPair?.public ?: return "UNKNOWN-KEY"
    val hash = CryptoEngine.computeSha256(pub.encoded)
    return CryptoEngine.formatFingerprint(hash)
  }

  /**
   * Initializes the vault during first-launch setup with a master PIN/passphrase.
   */
  fun setupVault(passphrase: String): Boolean {
    if (passphrase.length < 4) return false

    val salt = CryptoEngine.generateSalt(16)
    val masterKey = CryptoEngine.deriveMasterKey(passphrase.toCharArray(), salt)

    // Create encrypted verification sentinel to test PIN on future unlocks
    val encryptedSentinel = CryptoEngine.encryptStringToBase64(VERIFICATION_SENTINEL, masterKey)

    // Generate persistent Journalist KeyPair for End-to-End messaging
    val rsaPair = CryptoEngine.generateRsaKeyPair()
    val pubArmored = CryptoEngine.exportPublicKeyArmor(rsaPair.public)
    val privArmored = CryptoEngine.exportPrivateKeyArmor(rsaPair.private)
    val encryptedPriv = CryptoEngine.encryptStringToBase64(privArmored, masterKey)

    prefs.edit()
      .putString(KEY_SALT, Base64Util.encode(salt))
      .putString(KEY_VERIFICATION_CHECK, encryptedSentinel)
      .putString(KEY_JOURNALIST_PUB, pubArmored)
      .putString(KEY_JOURNALIST_PRIV_ENC, encryptedPriv)
      .apply()

    activeMasterKey = masterKey
    journalistKeyPair = rsaPair
    _isSetup.value = true
    _isUnlocked.value = true
    return true
  }

  /**
   * Attempts to unlock the vault using user PIN/Passphrase.
   * Returns true on success, false if PIN is incorrect.
   */
  fun unlock(passphrase: String): Boolean {
    val saltBase64 = prefs.getString(KEY_SALT, null) ?: return false
    val encryptedSentinel = prefs.getString(KEY_VERIFICATION_CHECK, null) ?: return false

    try {
      val salt = Base64Util.decode(saltBase64)
      val testKey = CryptoEngine.deriveMasterKey(passphrase.toCharArray(), salt)

      // Test decrypting the sentinel
      val decryptedSentinel = CryptoEngine.decryptStringFromBase64(encryptedSentinel, testKey)
      if (decryptedSentinel == VERIFICATION_SENTINEL) {
        activeMasterKey = testKey
        loadJournalistKeyPair(testKey)
        _isUnlocked.value = true
        _isDecoyActive.value = false
        return true
      }
    } catch (_: Exception) {
      // Incorrect PIN causes decryption or authentication failure
    }
    return false
  }

  private fun loadJournalistKeyPair(masterKey: SecretKey) {
    try {
      val pubArmored = prefs.getString(KEY_JOURNALIST_PUB, null) ?: return
      val privEncrypted = prefs.getString(KEY_JOURNALIST_PRIV_ENC, null) ?: return

      val pubKey = CryptoEngine.importPublicKey(pubArmored)
      val privArmored = CryptoEngine.decryptStringFromBase64(privEncrypted, masterKey)
      val privKey = CryptoEngine.importPrivateKey(privArmored)

      journalistKeyPair = KeyPair(pubKey, privKey)
    } catch (_: Exception) {}
  }

  /**
   * Immediately locks the vault and purges keys from memory.
   */
  fun lockVault() {
    activeMasterKey = null
    journalistKeyPair = null
    _isUnlocked.value = false
  }

  /**
   * Toggles camouflage decoy mode.
   */
  fun enterDecoyMode() {
    lockVault()
    _isDecoyActive.value = true
  }

  fun exitDecoyMode() {
    _isDecoyActive.value = false
  }

  /**
   * Emergency Panic Wipe: Destroys all stored credentials and cryptographic keys.
   */
  fun executePanicWipe() {
    activeMasterKey = null
    journalistKeyPair = null
    _isUnlocked.value = false
    prefs.edit().clear().apply()
    _isSetup.value = false
    onPanicWipeTriggered?.invoke()
  }
}
