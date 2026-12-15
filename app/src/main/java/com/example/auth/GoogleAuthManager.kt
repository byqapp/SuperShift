package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class AuthenticatedUser(
  val uid: String,
  val email: String,
  val displayName: String,
  val photoUrl: String = "",
  val emailVerified: Boolean = false,
  val authTimeSec: Long = 0L,
)

sealed class GoogleSignInResult {
  data class Success(val user: AuthenticatedUser) : GoogleSignInResult()
  data object Cancelled : GoogleSignInResult()
  data object NoCredential : GoogleSignInResult()
  data class Failure(val message: String) : GoogleSignInResult()
}

class GoogleAuthManager(
  private val appContext: Context,
) {
  companion object {
    private const val TAG = "GoogleAuthManager"
    private const val GMS_PACKAGE = "com.google.android.gms"
    private const val SILENT_SIGN_IN_TIMEOUT_MS = 2_500L
  }

  private val firebaseAuth: FirebaseAuth
    get() = Firebase.auth

  fun currentUser(): AuthenticatedUser? = firebaseAuth.currentUser?.toAuthenticatedUser()

  fun authStateFlow(): Flow<AuthenticatedUser?> = callbackFlow {
    val listener =
      FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser?.toAuthenticatedUser())
      }
    firebaseAuth.addAuthStateListener(listener)
    trySend(firebaseAuth.currentUser?.toAuthenticatedUser())
    awaitClose {
      firebaseAuth.removeAuthStateListener(listener)
    }
  }

  private fun isPlayServicesAvailable(context: Context): Boolean {
    return runCatching {
      @Suppress("DEPRECATION")
      context.packageManager.getPackageInfo(GMS_PACKAGE, 0)
      true
    }.getOrDefault(false)
  }

  /**
   * Silent / authorized-accounts check at startup using GetGoogleIdOption in its own
   * Credential Manager request (separate from interactive GetSignInWithGoogleOption).
   */
  suspend fun trySilentSignIn(activityContext: Context): GoogleSignInResult {
    firebaseAuth.currentUser?.let { existing ->
      return GoogleSignInResult.Success(existing.toAuthenticatedUser())
    }
    if (!isPlayServicesAvailable(activityContext)) {
      return GoogleSignInResult.NoCredential
    }
    return try {
      val serverClientId = activityContext.getString(R.string.default_web_client_id)
      val googleIdOption =
        GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(serverClientId)
          .setAutoSelectEnabled(true)
          .build()
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
      val credentialManager = CredentialManager.create(activityContext)
      val response =
        withTimeoutOrNull(SILENT_SIGN_IN_TIMEOUT_MS) {
          credentialManager.getCredential(activityContext, request)
        } ?: return GoogleSignInResult.NoCredential
      handleCredentialResponse(response.credential)
    } catch (_: NoCredentialException) {
      GoogleSignInResult.NoCredential
    } catch (_: GetCredentialCancellationException) {
      GoogleSignInResult.Cancelled
    } catch (e: Exception) {
      Log.w(TAG, "Silent Google Sign-In unavailable: ${e.message}")
      GoogleSignInResult.NoCredential
    }
  }

  /**
   * Explicit interactive Google Sign-In via GetSignInWithGoogleOption.
   * Each request carries exactly one credential option for responsive API 36 UX.
   */
  suspend fun signInWithGoogle(activityContext: Context): GoogleSignInResult {
    return try {
      val serverClientId = activityContext.getString(R.string.default_web_client_id)
      val signInOption =
        GetSignInWithGoogleOption.Builder(serverClientId)
          .build()
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
      val credentialManager = CredentialManager.create(activityContext)
      val response = credentialManager.getCredential(activityContext, request)
      handleCredentialResponse(response.credential)
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled (check SHA-1/SHA-256 or user cancel): ${e.message}")
      GoogleSignInResult.Cancelled
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google account available on device: ${e.message}")
      GoogleSignInResult.Failure("Tidak ada akun Google tersedia di perangkat ini.")
    } catch (e: Exception) {
      Log.e(TAG, "Google Sign-In failed", e)
      GoogleSignInResult.Failure(
        e.localizedMessage?.takeIf { it.isNotBlank() }
          ?: "Masuk dengan Google gagal. Silakan coba lagi."
      )
    }
  }

  private suspend fun handleCredentialResponse(credential: androidx.credentials.Credential): GoogleSignInResult {
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
      val authCredential = GoogleAuthProvider.getCredential(googleCred.idToken, null)
      val authResult = firebaseAuth.signInWithCredential(authCredential).await()
      val firebaseUser =
        authResult.user
          ?: return GoogleSignInResult.Failure("Akun Firebase tidak ditemukan setelah login Google.")
      val tokenResult = runCatching { firebaseUser.getIdToken(false).await() }.getOrNull()
      val authTimeSec = tokenResult?.authTimestamp ?: (System.currentTimeMillis() / 1000L)
      return GoogleSignInResult.Success(firebaseUser.toAuthenticatedUser(authTimeSec))
    }
    return GoogleSignInResult.Failure("Tipe kredensial Google tidak dikenali.")
  }

  suspend fun fetchAuthTimeSec(): Long {
    val user = firebaseAuth.currentUser ?: return 0L
    return runCatching {
      val res = user.getIdToken(false).await()
      res.authTimestamp
    }.getOrElse { System.currentTimeMillis() / 1000L }
  }

  suspend fun signOut() {
    withContext(NonCancellable) {
      runCatching {
        CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
      }.onFailure { e ->
        Log.w(TAG, "clearCredentialState error during signOut: ${e.message}")
      }
      firebaseAuth.signOut()
    }
  }

  private fun FirebaseUser.toAuthenticatedUser(authTimeOverrideSec: Long = 0L): AuthenticatedUser {
    val safeName =
      displayName?.trim().orEmpty().ifBlank {
        email?.substringBefore("@").orEmpty().ifBlank { "Pekerja SuperShift" }
      }
    return AuthenticatedUser(
      uid = uid,
      email = email.orEmpty().trim(),
      displayName = safeName,
      photoUrl = photoUrl?.toString().orEmpty(),
      emailVerified = isEmailVerified,
      authTimeSec = authTimeOverrideSec.takeIf { it > 0L } ?: (System.currentTimeMillis() / 1000L),
    )
  }
}
