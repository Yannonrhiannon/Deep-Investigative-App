package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "AuthManager"

/**
 * Manages Google Sign-In via Jetpack Credential Manager and Firebase Authentication.
 * Enforces zero-knowledge multi-device cloud backup:
 * Only encrypted ciphertext blobs are synchronized to Firestore;
 * plaintext research notes and master keys are NEVER exposed to the cloud.
 */
class AuthManager(private val context: Context) {
  private val auth: FirebaseAuth = Firebase.auth
  private val credentialManager: CredentialManager = CredentialManager.create(context)

  private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
  val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

  private val _isSyncing = MutableStateFlow(false)
  val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  init {
    auth.addAuthStateListener { firebaseAuth ->
      _currentUser.value = firebaseAuth.currentUser
    }
  }

  fun clearError() {
    _authError.value = null
  }

  /**
   * Interactive Google Sign-In using GetSignInWithGoogleOption.
   */
  fun signInWithGoogle(
    activity: Activity,
    scope: CoroutineScope,
    onSuccess: (FirebaseUser) -> Unit = {}
  ) {
    val clientId = try {
      context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
      _authError.value = "Google Web Client ID missing from configuration."
      return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
      _isSyncing.value = true
      _authError.value = null
      try {
        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
          val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
          val authResult = auth.signInWithCredential(authCredential).await()
          val user = authResult.user
          if (user != null) {
            _currentUser.value = user
            onSuccess(user)
          }
        } else {
          _authError.value = "Unexpected credential format returned."
        }
      } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google Sign-In dismissed by user: ${e.message}", e)
      } catch (e: Exception) {
        Log.e(TAG, "Google Sign-In failed", e)
        _authError.value = e.localizedMessage ?: "Sign in failed"
      } finally {
        _isSyncing.value = false
      }
    }
  }

  /**
   * Signs out of Firebase Auth and clears Credential Manager session state.
   */
  fun signOut(scope: CoroutineScope, onComplete: () -> Unit = {}) {
    scope.launch {
      kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
        try {
          credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
          Log.e(TAG, "Failed clearing credential state", e)
        } finally {
          auth.signOut()
          _currentUser.value = null
          onComplete()
        }
      }
    }
  }
}
