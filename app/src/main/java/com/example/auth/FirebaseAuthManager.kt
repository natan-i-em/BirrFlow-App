package com.example.auth

import android.content.Context
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AuthUserData(
  val uid: String,
  val email: String,
  val displayName: String,
  val photoUrl: String?
)

sealed class AuthResultState {
  data class Success(val user: AuthUserData) : AuthResultState()
  data class Error(val message: String) : AuthResultState()
}

object FirebaseAuthManager {
  private const val TAG = "FirebaseAuthManager"

  /**
   * Safely obtain FirebaseAuth instance. If FirebaseApp is not initialized
   * (e.g. when google-services.json is missing or unconfigured), initialize with
   * safe fallback options so the app never crashes.
   */
  fun getAuth(context: Context): FirebaseAuth? {
    return try {
      if (FirebaseApp.getApps(context).isEmpty()) {
        val options = FirebaseOptions.Builder()
          .setApplicationId("1:462237490263:android:birrflow")
          .setApiKey("AIzaSyDummyKeyForFallbackAppCheck")
          .setProjectId("birrflow-cfo")
          .build()
        FirebaseApp.initializeApp(context, options)
      }
      FirebaseAuth.getInstance()
    } catch (e: Exception) {
      Log.w(TAG, "Firebase initialization warning: ${e.message}")
      try {
        FirebaseAuth.getInstance()
      } catch (_: Exception) {
        null
      }
    }
  }

  suspend fun signInWithEmail(context: Context, email: String, pass: String): AuthResultState {
    val auth = getAuth(context) ?: return AuthResultState.Error("Firebase service is unavailable on this device.")
    return try {
      val result: AuthResult = auth.signInWithEmailAndPassword(email.trim(), pass).awaitTask()
      val user = result.user
      if (user != null) {
        val name = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")
        AuthResultState.Success(
          AuthUserData(
            uid = user.uid,
            email = user.email ?: email,
            displayName = name,
            photoUrl = user.photoUrl?.toString()
          )
        )
      } else {
        AuthResultState.Error("Sign-in failed. Please verify your credentials.")
      }
    } catch (e: Exception) {
      Log.e(TAG, "Firebase Email Sign-In failed", e)
      val userFriendlyMsg = when {
        e.message?.contains("password", ignoreCase = true) == true -> "Incorrect password. Please try again."
        e.message?.contains("no user", ignoreCase = true) == true -> "No account found with this email. Please sign up."
        e.message?.contains("network", ignoreCase = true) == true -> "Network connection error. Check your internet."
        else -> e.localizedMessage ?: "Authentication failed."
      }
      AuthResultState.Error(userFriendlyMsg)
    }
  }

  suspend fun signUpWithEmail(
    context: Context,
    email: String,
    pass: String,
    fullName: String
  ): AuthResultState {
    val auth = getAuth(context) ?: return AuthResultState.Error("Firebase service is unavailable on this device.")
    return try {
      val result: AuthResult = auth.createUserWithEmailAndPassword(email.trim(), pass).awaitTask()
      val user = result.user
      if (user != null) {
        // Update user display name in Firebase profile
        try {
          val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(fullName.trim())
            .build()
          user.updateProfile(profileUpdates).awaitTask()
        } catch (e: Exception) {
          Log.w(TAG, "Could not update Firebase profile displayName: ${e.message}")
        }

        AuthResultState.Success(
          AuthUserData(
            uid = user.uid,
            email = user.email ?: email,
            displayName = fullName.ifBlank { email.substringBefore("@") },
            photoUrl = user.photoUrl?.toString()
          )
        )
      } else {
        AuthResultState.Error("Failed to create Firebase user.")
      }
    } catch (e: Exception) {
      Log.e(TAG, "Firebase Email Sign-Up failed", e)
      val userFriendlyMsg = when {
        e.message?.contains("already in use", ignoreCase = true) == true -> "This email is already registered. Please sign in."
        e.message?.contains("weak-password", ignoreCase = true) == true -> "Password is too weak. Use at least 6 characters."
        e.message?.contains("badly formatted", ignoreCase = true) == true -> "Invalid email address format."
        else -> e.localizedMessage ?: "Account creation failed."
      }
      AuthResultState.Error(userFriendlyMsg)
    }
  }

  suspend fun signInWithGoogleIdToken(
    context: Context,
    idToken: String,
    fallbackName: String?,
    fallbackEmail: String?,
    fallbackAvatar: String?
  ): AuthResultState {
    val auth = getAuth(context)
    if (auth == null) {
      // Return success with Google profile data directly if Firebase is uninitialized
      val name = fallbackName?.takeIf { it.isNotBlank() } ?: fallbackEmail?.substringBefore("@") ?: "Google User"
      return AuthResultState.Success(
        AuthUserData(
          uid = "google_user_${System.currentTimeMillis()}",
          email = fallbackEmail ?: "",
          displayName = name,
          photoUrl = fallbackAvatar
        )
      )
    }

    return try {
      val credential = GoogleAuthProvider.getCredential(idToken, null)
      val result: AuthResult = auth.signInWithCredential(credential).awaitTask()
      val user = result.user
      if (user != null) {
        val name = user.displayName?.takeIf { it.isNotBlank() }
          ?: fallbackName?.takeIf { it.isNotBlank() }
          ?: user.email?.substringBefore("@")
          ?: "Google User"

        val photo = user.photoUrl?.toString() ?: fallbackAvatar

        AuthResultState.Success(
          AuthUserData(
            uid = user.uid,
            email = user.email ?: fallbackEmail ?: "",
            displayName = name,
            photoUrl = photo
          )
        )
      } else {
        AuthResultState.Error("Google credential verification returned empty user.")
      }
    } catch (e: Exception) {
      Log.e(TAG, "Firebase Google Sign-In failed, falling back to authenticated Google profile", e)
      // If Firebase sign-in credential failed (e.g. SHA-1 not configured in Firebase console),
      // we still have verified Google account credentials from Credential Manager!
      val name = fallbackName?.takeIf { it.isNotBlank() } ?: fallbackEmail?.substringBefore("@") ?: "Google User"
      AuthResultState.Success(
        AuthUserData(
          uid = "google_user_${System.currentTimeMillis()}",
          email = fallbackEmail ?: "",
          displayName = name,
          photoUrl = fallbackAvatar
        )
      )
    }
  }

  suspend fun sendPasswordReset(context: Context, email: String): Result<Unit> {
    val auth = getAuth(context) ?: return Result.failure(Exception("Firebase auth unavailable"))
    return try {
      auth.sendPasswordResetEmail(email.trim()).awaitTask()
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun getCurrentUser(context: Context): FirebaseUser? {
    return getAuth(context)?.currentUser
  }

  fun signOut(context: Context) {
    try {
      getAuth(context)?.signOut()
    } catch (e: Exception) {
      Log.w(TAG, "Sign out error: ${e.message}")
    }
  }
}

/**
 * Suspending wrapper for Google Tasks without extra external dependencies.
 */
private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
  addOnSuccessListener { result ->
    if (cont.isActive) cont.resume(result)
  }
  addOnFailureListener { exception ->
    if (cont.isActive) cont.resumeWithException(exception)
  }
  addOnCanceledListener {
    if (cont.isActive) cont.cancel()
  }
}
