package com.example.util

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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom

data class PendingPhoneRegistration(
    val countryCode: String = "+249",
    val phoneDigits: String = "",
    val pinDigits: String = ""
)

object SecurityHashHelper {
    private val secureRandom = SecureRandom()

    fun generateSaltHex(numBytes: Int = 16): String {
        val bytes = ByteArray(numBytes)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun saltedSha256Hex(salt: String, secret: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$secret".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifySaltedPasscode(salt: String, expectedHashHex: String, candidatePasscode: String): Boolean {
        if (salt.isBlank() || expectedHashHex.length != 64 || candidatePasscode.isBlank()) return false
        val actual = saltedSha256Hex(salt, candidatePasscode)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashHex.lowercase().toByteArray(Charsets.UTF_8)
        )
    }

    fun verifyUserPin(
        pinSalt: String,
        pinHash: String,
        legacyPlainPin: String,
        candidatePin: String
    ): Boolean {
        val clean = candidatePin.trim()
        if (clean.isBlank()) return false
        if (pinSalt.isNotBlank() && pinHash.length == 64) {
            return verifySaltedPasscode(pinSalt, pinHash, clean)
        }
        return legacyPlainPin.isNotBlank() && MessageDigest.isEqual(
            legacyPlainPin.toByteArray(Charsets.UTF_8),
            clean.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256NormalizedE164(e164: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(e164.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun hashPhone(countryCode: String, rawPhone: String): String {
        val cleanDial = countryCode.trim().filter { it.isDigit() || it == '+' }.let {
            if (it.startsWith("+")) it else "+$it"
        }
        val digits = rawPhone.filter { it.isDigit() }.trimStart('0')
        if (digits.isBlank()) return ""
        return sha256NormalizedE164("$cleanDial$digits")
    }

    fun hashRawCandidateNumbers(rawPhone: String, defaultCountryCode: String): Set<String> {
        val stripped = rawPhone.trim().replace(Regex("[\\s\\-().]"), "")
        if (stripped.isBlank()) return emptySet()
        val cleanDefaultDial = defaultCountryCode.trim().filter { it.isDigit() || it == '+' }.let {
            if (it.startsWith("+")) it else "+$it"
        }.ifBlank { "+249" }

        val candidates = mutableSetOf<String>()
        when {
            stripped.startsWith("+") -> {
                val digits = stripped.drop(1).filter { it.isDigit() }
                if (digits.length >= 7) candidates.add("+$digits")
            }
            stripped.startsWith("00") -> {
                val digits = stripped.drop(2).filter { it.isDigit() }
                if (digits.length >= 7) candidates.add("+$digits")
            }
            else -> {
                val allDigits = stripped.filter { it.isDigit() }
                if (allDigits.length >= 7) {
                    val noLeadingZero = allDigits.trimStart('0')
                    if (noLeadingZero.isNotBlank()) {
                        candidates.add("$cleanDefaultDial$noLeadingZero")
                    }
                    candidates.add("+$allDigits")
                }
            }
        }
        return candidates.map { sha256NormalizedE164(it) }.toSet()
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun resolveValidWebClientId(context: Context): String? {
    return try {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return null
        val clientId = context.getString(resId).trim()
        if (clientId.isBlank() || clientId.startsWith("://") || !clientId.contains("-")) {
            null
        } else {
            clientId
        }
    } catch (_: Throwable) {
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val existingUser = try {
        Firebase.auth.currentUser
    } catch (_: Throwable) {
        null
    }
    if (existingUser != null) {
        onAuthSuccess()
        return
    }
    val manager = credentialManager ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveValidWebClientId(context) ?: run {
        Log.w("Auth", "Skipping auto sign-in: default_web_client_id missing or invalid")
        onUnauthenticated()
        return
    }
    scope.launch {
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val activityContext = (context as? Activity) ?: context
            val cred = manager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w("Auth", "Auto sign-in unavailable", t)
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val manager = credentialManager ?: run {
        onAuthError("Credential Manager is unavailable on this device")
        return
    }
    val clientId = resolveValidWebClientId(context) ?: run {
        onAuthError("Google Sign-In configuration missing or invalid: default_web_client_id")
        return
    }
    scope.launch {
        try {
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val activityContext = (context as? Activity) ?: context
            val cred = manager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.e("Auth", "Google Sign-In failed", t)
            onAuthError(t.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (t: Throwable) {
                Log.w("Auth", "Failed to clear credential state: ${t.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (t: Throwable) {
                    Log.w("Auth", "Failed to sign out FirebaseAuth: ${t.message}")
                }
                onSignOutComplete()
            }
        }
    }
}
