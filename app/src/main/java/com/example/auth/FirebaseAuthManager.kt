package com.example.auth

import android.content.Context
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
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
  data class VerificationSent(val email: String) : AuthResultState()
  data class Error(val message: String) : AuthResultState()
}

object FirebaseAuthManager {
  private const val TAG = "FirebaseAuthManager"

  /**
   * Returns the FirebaseAuth instance, or null if Firebase is not configured
   * (for example when google-services.json is missing). There is no fallback
   * project: without real configuration, sign-in must fail.
   */
  fun getAuth(context: Context): FirebaseAuth? = try {
    if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context)
    FirebaseAuth.getInstance()
  } catch (e: Exception) {
    Log.e(TAG, "Firebase is not configured: ${e.message}")
    null
  }

  suspend fun signInWithEmail(context: Context, email: String, pass: String): AuthResultState {
    val auth = getAuth(context)
      ?: return AuthResultState.Error("Sign-in is unavailable right now. Please try again later.")
    return try {
      val user = auth.signInWithEmailAndPassword(email.trim(), pass).awaitTask().user
        ?: return AuthResultState.Error("Sign-in failed. Please check your details.")

      // Email/password accounts must verify their email first (Google accounts are already verified).
      if (!user.isEmailVerified) {
        val resent = try {
          user.sendEmailVerification().awaitTask()
          true
        } catch (e: Exception) {
          Log.w(TAG, "Could not resend verification email: ${e.message}")
          false
        }
        auth.signOut()
        return AuthResultState.Error(
          if (resent) {
            "Please verify your email first. We sent you a new link (check spam too)."
          } else {
            "Please verify your email first. Check your inbox and spam folder."
          }
        )
      }

      AuthResultState.Success(user.toUserData(fallbackName = email.substringBefore("@")))
    } catch (e: Exception) {
      Log.e(TAG, "Email sign-in failed", e)
      AuthResultState.Error(friendlyMessage(e))
    }
  }

  suspend fun signUpWithEmail(
    context: Context,
    email: String,
    pass: String,
    fullName: String
  ): AuthResultState {
    val auth = getAuth(context)
      ?: return AuthResultState.Error("Sign-up is unavailable right now. Please try again later.")
    return try {
      val user = auth.createUserWithEmailAndPassword(email.trim(), pass).awaitTask().user
        ?: return AuthResultState.Error("Could not create your account. Please try again.")

      val name = fullName.trim()
      if (name.isNotBlank()) {
        try {
          val update = UserProfileChangeRequest.Builder().setDisplayName(name).build()
          user.updateProfile(update).awaitTask()
        } catch (e: Exception) {
          Log.w(TAG, "Could not save display name: ${e.message}")
        }
      }

      // Send the verification link, then sign out. The user must verify before signing in.
      try {
        user.sendEmailVerification().awaitTask()
      } catch (e: Exception) {
        // Not fatal: signing in later will resend the link automatically.
        Log.w(TAG, "Could not send verification email: ${e.message}")
      }
      auth.signOut()

      AuthResultState.VerificationSent(user.email ?: email.trim())
    } catch (e: Exception) {
      Log.e(TAG, "Email sign-up failed", e)
      AuthResultState.Error(friendlyMessage(e, signUp = true))
    }
  }

  /**
   * Signs in to Firebase with the ID token from Credential Manager.
   *
   * allowCreate = true  -> Sign Up tab: a brand-new Google account may be created.
   * allowCreate = false -> Sign In tab: Google accounts that never registered are rejected.
   *
   * Firebase always auto-creates the account on signInWithCredential, so when a new
   * user shows up on the Sign In tab we delete that account and sign out again.
   */
  suspend fun signInWithGoogleIdToken(
    context: Context,
    idToken: String,
    allowCreate: Boolean
  ): AuthResultState {
    val auth = getAuth(context)
      ?: return AuthResultState.Error("Sign-in is unavailable right now. Please try again later.")
    return try {
      val credential = GoogleAuthProvider.getCredential(idToken, null)
      val result = auth.signInWithCredential(credential).awaitTask()
      val user = result.user
        ?: return AuthResultState.Error("Google sign-in failed. Please try again.")

      val isNewUser = result.additionalUserInfo?.isNewUser == true

      if (isNewUser && !allowCreate) {
        try {
          user.delete().awaitTask()
        } catch (e: Exception) {
          Log.w(TAG, "Could not delete auto-created user: ${e.message}")
        }
        auth.signOut()
        return AuthResultState.Error("No account found for this Google email. Please sign up first.")
      }

      AuthResultState.Success(user.toUserData(fallbackName = "User"))
    } catch (e: Exception) {
      Log.e(TAG, "Google sign-in failed", e)
      AuthResultState.Error(friendlyMessage(e))
    }
  }

  suspend fun sendPasswordReset(context: Context, email: String): Result<Unit> {
    val auth = getAuth(context) ?: return Result.failure(Exception("Firebase auth unavailable"))
    return try {
      auth.sendPasswordResetEmail(email.trim()).awaitTask()
      Result.success(Unit)
    } catch (e: Exception) {
      Log.e(TAG, "Password reset failed", e)
      Result.failure(e)
    }
  }

  fun getCurrentUser(context: Context): FirebaseUser? = getAuth(context)?.currentUser

  fun signOut(context: Context) {
    try {
      getAuth(context)?.signOut()
    } catch (e: Exception) {
      Log.w(TAG, "Sign out error: ${e.message}")
    }
  }

  private fun FirebaseUser.toUserData(fallbackName: String): AuthUserData = AuthUserData(
    uid = uid,
    email = email.orEmpty(),
    displayName = displayName?.takeIf { it.isNotBlank() }
      ?: email?.substringBefore("@")
      ?: fallbackName,
    photoUrl = photoUrl?.toString()
  )

  /**
   * Order matters: FirebaseAuthWeakPasswordException is a subclass of
   * FirebaseAuthInvalidCredentialsException, so it must come first.
   */
  private fun friendlyMessage(e: Exception, signUp: Boolean = false): String = when (e) {
    is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
    is FirebaseAuthUserCollisionException -> "This email is already registered. Please sign in."
    is FirebaseAuthInvalidCredentialsException ->
      if (signUp) "Invalid email address." else "Incorrect email or password."
    is FirebaseAuthInvalidUserException -> "Incorrect email or password."
    is FirebaseNetworkException -> "Network error. Check your internet connection."
    else -> "Something went wrong. Please try again."
  }
}

/** Suspending wrapper for Google Tasks without extra dependencies. */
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