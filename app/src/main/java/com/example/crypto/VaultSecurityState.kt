package com.example.crypto

import android.content.Context
import android.content.SharedPreferences
import java.security.KeyPair
import java.security.PrivateKey
import java.security.PublicKey
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the in-memory master encryption key, hardware biometric unlock, and security perimeter.
 * The master key is derived upon PIN entry or unwrapped via hardware KeyStore biometric authentication,
 * and is never persisted to disk in cleartext.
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
  val activeKey: SecretKey? get() = activeMasterKey

  private var journalistKeyPair: KeyPair? = null

  var onPanicWipeTriggered: (() -> Unit)? = null

  companion object {
    private const val KEY_SALT = "vault_salt"
    private const val KEY_VERIFICATION_CHECK = "vault_verification_token"
    private const val KEY_JOURNALIST_PUB = "journalist_rsa_public"
    private const val KEY_JOURNALIST_PRIV_ENC = "journalist_rsa_private_enc"
    private const val KEY_BIO_ENC_MASTER = "vault_bio_enc_master"
    private const val KEY_BIO_IV = "vault_bio_iv"
    private const val KEY_BIO_ENABLED = "vault_bio_enabled"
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

  fun isBiometricHardwareAvailable(): Boolean {
    return BiometricAuthManager.isBiometricHardwareAvailable(context)
  }

  fun isBiometricEnrolled(): Boolean {
    return prefs.contains(KEY_BIO_ENC_MASTER) && prefs.contains(KEY_BIO_IV)
  }

  fun isBiometricEnabled(): Boolean {
    return isBiometricEnrolled() && prefs.getBoolean(KEY_BIO_ENABLED, true)
  }

  fun setBiometricEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_BIO_ENABLED, enabled).apply()
  }

  /**
   * Encrypts the derived master key with hardware-backed Android KeyStore AES-GCM
   * so it can be unwrapped on future biometric prompts.
   */
  fun enableBiometricUnlock(masterKey: SecretKey): Boolean {
    return try {
      val (encBase64, ivBase64) = BiometricAuthManager.encryptMasterKeyWithHardware(masterKey.encoded)
      prefs.edit()
        .putString(KEY_BIO_ENC_MASTER, encBase64)
        .putString(KEY_BIO_IV, ivBase64)
        .putBoolean(KEY_BIO_ENABLED, true)
        .apply()
      true
    } catch (_: Exception) {
      false
    }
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

    // If hardware biometrics are present, enroll master key automatically
    if (isBiometricHardwareAvailable()) {
      enableBiometricUnlock(masterKey)
    }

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

        // Ensure biometric key is synced if enabled
        if (isBiometricHardwareAvailable() && !isBiometricEnrolled()) {
          enableBiometricUnlock(testKey)
        }

        _isUnlocked.value = true
        _isDecoyActive.value = false
        return true
      }
    } catch (_: Exception) {
      // Incorrect PIN causes decryption or authentication failure
    }
    return false
  }

  /**
   * Unwraps the vault master key using the hardware-backed biometric cipher.
   */
  fun unlockWithBiometrics(): Boolean {
    if (!isBiometricEnabled()) return false
    val encBase64 = prefs.getString(KEY_BIO_ENC_MASTER, null) ?: return false
    val ivBase64 = prefs.getString(KEY_BIO_IV, null) ?: return false
    val encryptedSentinel = prefs.getString(KEY_VERIFICATION_CHECK, null) ?: return false

    return try {
      val rawKeyBytes = BiometricAuthManager.decryptMasterKeyWithHardware(encBase64, ivBase64) ?: return false
      val masterKey = SecretKeySpec(rawKeyBytes, "AES")

      val decryptedSentinel = CryptoEngine.decryptStringFromBase64(encryptedSentinel, masterKey)
      if (decryptedSentinel == VERIFICATION_SENTINEL) {
        activeMasterKey = masterKey
        loadJournalistKeyPair(masterKey)
        _isUnlocked.value = true
        _isDecoyActive.value = false
        true
      } else {
        false
      }
    } catch (_: Exception) {
      false
    }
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
   * Emergency Panic Wipe: Destroys all stored credentials, biometric hardware keys, and data.
   */
  fun executePanicWipe() {
    activeMasterKey = null
    journalistKeyPair = null
    _isUnlocked.value = false
    BiometricAuthManager.purgeHardwareKey()
    prefs.edit().clear().apply()
    _isSetup.value = false
    onPanicWipeTriggered?.invoke()
  }
}
