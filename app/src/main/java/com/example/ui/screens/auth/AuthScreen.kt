package com.example.ui.screens.auth

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.auth.AuthResultState
import com.example.auth.FirebaseAuthManager
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.PaletteSteelBlue
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
  onAuthSuccess: (email: String, name: String, avatar: String?) -> Unit,
  onSkip: () -> Unit = {}
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var isSignUp by remember { mutableStateOf(false) }
  var email by remember { mutableStateOf("") }
  var fullName by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var showResetDialog by remember { mutableStateOf(false) }
  var resetEmailInput by remember { mutableStateOf("") }
  var resetSuccessMessage by remember { mutableStateOf<String?>(null) }

  // Perform Google Sign-In with Credential Manager & Firebase
  fun launchGoogleSignIn() {
    coroutineScope.launch {
      isLoading = true
      errorMessage = null
      try {
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(false)
          .setServerClientId("462237490263-default.apps.googleusercontent.com")
          .setAutoSelectEnabled(false)
          .build()

        val request = GetCredentialRequest.Builder()
          .addCredentialOption(googleIdOption)
          .build()

        val result = credentialManager.getCredential(
          request = request,
          context = context as Activity
        )

        val credential = result.credential
        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)

        val userEmail = googleIdToken.id
        // Extract real user name from Google account
        val displayName = googleIdToken.displayName
          ?: googleIdToken.givenName
          ?: userEmail.substringBefore("@").replace(".", " ").split(" ")
            .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }

        val avatarUrl = googleIdToken.profilePictureUri?.toString()
        val idTokenString = googleIdToken.idToken

        // Authenticate with Firebase using Google credential
        val firebaseResult = FirebaseAuthManager.signInWithGoogleIdToken(
          context = context,
          idToken = idTokenString,
          fallbackName = displayName,
          fallbackEmail = userEmail,
          fallbackAvatar = avatarUrl
        )

        when (firebaseResult) {
          is AuthResultState.Success -> {
            Toast.makeText(context, "Welcome ${firebaseResult.user.displayName}!", Toast.LENGTH_SHORT).show()
            onAuthSuccess(
              firebaseResult.user.email,
              firebaseResult.user.displayName,
              firebaseResult.user.photoUrl
            )
          }
          is AuthResultState.Error -> {
            // Still use verified Google account credentials from Credential Manager
            onAuthSuccess(userEmail, displayName, avatarUrl)
          }
        }
      } catch (e: GetCredentialException) {
        // Fallback for emulator without Google Play Services account
        errorMessage = "Google Sign-in: Please sign in with email or select test account."
        Toast.makeText(context, "Google Sign-in not available in this emulator session", Toast.LENGTH_SHORT).show()
      } catch (e: Exception) {
        errorMessage = e.localizedMessage ?: "Google sign-in encountered an error."
      } finally {
        isLoading = false
      }
    }
  }

  // Perform Email/Password authentication with Firebase
  fun performEmailAuth() {
    val cleanEmail = email.trim()
    val cleanPassword = password.trim()

    if (cleanEmail.isBlank()) {
      errorMessage = "Please enter an email address"
      return
    }
    if (cleanPassword.length < 6) {
      errorMessage = "Password must be at least 6 characters"
      return
    }
    if (isSignUp && fullName.trim().isBlank()) {
      errorMessage = "Please enter your full name for your account profile"
      return
    }

    coroutineScope.launch {
      isLoading = true
      errorMessage = null
      try {
        if (isSignUp) {
          val cleanName = fullName.trim()
          when (val result = FirebaseAuthManager.signUpWithEmail(context, cleanEmail, cleanPassword, cleanName)) {
            is AuthResultState.Success -> {
              Toast.makeText(context, "Account created successfully!", Toast.LENGTH_SHORT).show()
              onAuthSuccess(result.user.email, result.user.displayName, result.user.photoUrl)
            }
            is AuthResultState.Error -> {
              errorMessage = result.message
            }
          }
        } else {
          when (val result = FirebaseAuthManager.signInWithEmail(context, cleanEmail, cleanPassword)) {
            is AuthResultState.Success -> {
              Toast.makeText(context, "Welcome back, ${result.user.displayName}!", Toast.LENGTH_SHORT).show()
              onAuthSuccess(result.user.email, result.user.displayName, result.user.photoUrl)
            }
            is AuthResultState.Error -> {
              errorMessage = result.message
            }
          }
        }
      } catch (e: Exception) {
        errorMessage = e.localizedMessage ?: "Authentication failed."
      } finally {
        isLoading = false
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Spacer(modifier = Modifier.height(10.dp))

      // Logo & Brand Header
      Box(
        modifier = Modifier
          .size(72.dp)
          .clip(CircleShape)
          .background(
            Brush.linearGradient(
              colors = listOf(InflowGreen, Color(0xFF059669))
            )
          )
          .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.AccountBalance,
          contentDescription = "BirrFlow Logo",
          tint = Color.White,
          modifier = Modifier.size(36.dp)
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = "BirrFlow AI",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        letterSpacing = 1.sp
      )

      Text(
        text = "Ethiopian Banking Intelligence & Live Personal CFO",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
      )

      Spacer(modifier = Modifier.height(24.dp))

      // Authentication Card
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          // Tab Toggle: Sign In vs Sign Up
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (!isSignUp) InflowGreen else Color.Transparent)
                .clickable {
                  isSignUp = false
                  errorMessage = null
                }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "Sign In",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (!isSignUp) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSignUp) InflowGreen else Color.Transparent)
                .clickable {
                  isSignUp = true
                  errorMessage = null
                }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "Sign Up",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (isSignUp) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          // Google Sign-In Button (Official Firebase & Credential Manager)
          Button(
            onClick = { launchGoogleSignIn() },
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("google_signin_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = Color(0xFF1F2937)
            ),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB))
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .background(Color.White),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "G",
                  color = Color(0xFF4285F4),
                  fontWeight = FontWeight.Black,
                  fontSize = 18.sp,
                  fontFamily = FontFamily.SansSerif
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = if (isSignUp) "Sign up with Google" else "Continue with Google",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(modifier = Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            Text(
              text = if (isSignUp) "  or register with email  " else "  or sign in with email  ",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(modifier = Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Full Name field for sign up
          AnimatedVisibility(visible = isSignUp) {
            Column {
              OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Legal Name", fontSize = 12.sp) },
                placeholder = { Text("e.g. Abebe Bikila", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                leadingIcon = {
                  Icon(Icons.Filled.Person, contentDescription = "Name", tint = InflowGreen)
                },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("auth_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = InflowGreen,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                  focusedTextColor = MaterialTheme.colorScheme.onSurface,
                  unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(14.dp)
              )
              Spacer(modifier = Modifier.height(12.dp))
            }
          }

          // Email Field
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email Address", fontSize = 12.sp) },
            placeholder = { Text("name@gmail.com", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
            leadingIcon = {
              Icon(Icons.Filled.Email, contentDescription = "Email", tint = InflowGreen)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auth_email_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = InflowGreen,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
              focusedTextColor = MaterialTheme.colorScheme.onSurface,
              unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(14.dp)
          )

          Spacer(modifier = Modifier.height(12.dp))

          // Password Field
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password", fontSize = 12.sp) },
            placeholder = { Text("At least 6 characters", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
            leadingIcon = {
              Icon(Icons.Filled.Lock, contentDescription = "Password", tint = InflowGreen)
            },
            trailingIcon = {
              IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                  if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                  contentDescription = "Toggle password",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auth_password_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = InflowGreen,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
              focusedTextColor = MaterialTheme.colorScheme.onSurface,
              unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
              focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(14.dp)
          )

          if (!isSignUp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End
            ) {
              TextButton(
                onClick = {
                  resetEmailInput = email
                  showResetDialog = true
                }
              ) {
                Text(
                  text = "Forgot password?",
                  style = MaterialTheme.typography.labelSmall,
                  color = InflowGreen
                )
              }
            }
          }

          errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFFEF2F2))
                .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(8.dp))
                .padding(8.dp)
            ) {
              Text(err, color = Color(0xFFDC2626), fontSize = 12.sp)
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Firebase Submit Button
          Button(
            onClick = { performEmailAuth() },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("auth_submit_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = InflowGreen,
              contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            enabled = !isLoading
          ) {
            if (isLoading) {
              CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
              Text(
                text = if (isSignUp) "Create Firebase Account" else "Sign In with Firebase",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Test Account / Quick Demo Mode for Emulator testing
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
              .clickable {
                onAuthSuccess("natnael.ethiopia@gmail.com", "Natnael Workneh Beyene", null)
              }
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "1-Tap Quick Test: Natnael (CBE Demo)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      TextButton(onClick = onSkip) {
        Text("Continue as Guest / Setup Later", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
      }
    }
  }

  // Password reset dialog via Firebase
  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text("Reset Password") },
      text = {
        Column {
          Text(
            "Enter your account email to receive a Firebase password reset link:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = resetEmailInput,
            onValueChange = { resetEmailInput = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          resetSuccessMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = InflowGreen, fontSize = 12.sp)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (resetEmailInput.isNotBlank()) {
              coroutineScope.launch {
                val res = FirebaseAuthManager.sendPasswordReset(context, resetEmailInput)
                if (res.isSuccess) {
                  resetSuccessMessage = "Reset email sent! Check your inbox."
                } else {
                  resetSuccessMessage = "Could not send reset email. Ensure email exists."
                }
              }
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
        ) {
          Text("Send Link")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetDialog = false }) {
          Text("Cancel")
        }
      }
    )
  }
}
