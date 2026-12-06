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
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val activity = context as? Activity
    if (activity == null) {
        onAuthError("Unable to launch sign-in from current context.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}

fun sendPhoneOtp(
    context: Context,
    e164PhoneNumber: String,
    resendToken: PhoneAuthProvider.ForceResendingToken?,
    displayNameForSignup: String?,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context as? Activity
    if (activity == null) {
        onError("Unable to start phone verification from current context.")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                signInWithPhoneCredential(
                    credential = credential,
                    displayNameForSignup = displayNameForSignup,
                    onSuccess = onAutoVerified,
                    onError = onError
                )
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("Auth", "Phone OTP verification failed", e)
            val code = (e as? FirebaseAuthException)?.errorCode
            val friendly = when {
                code == "ERROR_OPERATION_NOT_ALLOWED" ||
                    e.message?.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) == true ||
                    e.message?.contains("not enabled", ignoreCase = true) == true ->
                    "Phone OTP sign-in is not yet enabled on your Firebase project. Enable Authentication -> Sign-in method -> Phone in the Firebase Console, or sign in with Google below."
                code == "ERROR_INVALID_PHONE_NUMBER" ->
                    "Please enter a valid phone number including area code."
                code == "ERROR_TOO_MANY_REQUESTS" ||
                    e.message?.contains("quota", ignoreCase = true) == true ->
                    "Too many OTP attempts. Please wait a moment or use a Firebase Console test phone number."
                else -> e.localizedMessage ?: "Could not send verification SMS. Ensure Phone Auth is enabled in Firebase Console."
            }
            onError(friendly)
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(e164PhoneNumber)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

fun verifyPhoneOtp(
    verificationId: String,
    otpCode: String,
    displayNameForSignup: String?,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, otpCode)
            signInWithPhoneCredential(
                credential = credential,
                displayNameForSignup = displayNameForSignup,
                onSuccess = onSuccess,
                onError = onError
            )
        } catch (e: Exception) {
            Log.e("Auth", "OTP verification error", e)
            onError(e.localizedMessage ?: "Invalid verification code.")
        }
    }
}

private suspend fun signInWithPhoneCredential(
    credential: PhoneAuthCredential,
    displayNameForSignup: String?,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    try {
        val result = Firebase.auth.signInWithCredential(credential).await()
        val cleanName = displayNameForSignup?.trim().orEmpty()
        if (cleanName.isNotEmpty() && result.user?.displayName.isNullOrBlank()) {
            try {
                result.user?.updateProfile(
                    userProfileChangeRequest { displayName = cleanName }
                )?.await()
            } catch (e: Exception) {
                Log.w("Auth", "Profile display name update skipped: ${e.message}")
            }
        }
        onSuccess()
    } catch (e: Exception) {
        Log.e("Auth", "Phone credential sign-in failed", e)
        val code = (e as? FirebaseAuthException)?.errorCode
        val msg = when (code) {
            "ERROR_INVALID_VERIFICATION_CODE" -> "Incorrect 6-digit OTP code. Please double-check and try again."
            "ERROR_SESSION_EXPIRED" -> "OTP expired. Tap Resend OTP to receive a new code."
            else -> e.localizedMessage ?: "Verification failed. Please try again."
        }
        onError(msg)
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
