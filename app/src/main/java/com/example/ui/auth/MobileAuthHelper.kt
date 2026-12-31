package com.example.ui.auth

import android.content.Context
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Holds the active session's identifier + password in memory only so setting or
 * verifying the 4-digit Wallet PIN can bind AES-GCM encrypted PIN recovery.
 */
object SessionCredentialCache {
    @Volatile
    private var cachedIdentifier: String = ""

    @Volatile
    private var cachedPassword: String = ""

    fun set(identifier: String, password: String) {
        val clean = identifier.trim().lowercase()
        if (clean.isNotBlank() && password.length >= 6) {
            cachedIdentifier = clean
            cachedPassword = password
        }
    }

    fun get(): Pair<String, String>? {
        val id = cachedIdentifier
        val p = cachedPassword
        return if (id.isNotBlank() && p.length >= 6) id to p else null
    }

    fun hasPassword(): Boolean = get() != null

    fun clear() {
        cachedIdentifier = ""
        cachedPassword = ""
    }
}

/**
 * Derives an AES-256-GCM cipher from the user's identifier + 4-digit Wallet PIN
 * and hashes the exact pair as a non-enumerable RTDB lookup key.
 */
object PinRecoveryCrypto {
    private const val ITERATIONS = 65_536
    private const val KEY_BITS = 256
    private const val IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val GCM_TAG_BITS = 128

    data class EncryptedPayload(
        val token: String,
        val salt: String,
        val iv: String,
        val ct: String,
    )

    fun lookupToken(identifier: String, pin: String): String {
        val cleanId = identifier.trim().lowercase()
        val cleanPin = pin.filter(Char::isDigit)
        val input = "uonopay_recovery_v1:$cleanId:$cleanPin"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun deriveKey(identifier: String, pin: String, salt: ByteArray): SecretKeySpec {
        val cleanId = identifier.trim().lowercase()
        val cleanPin = pin.filter(Char::isDigit)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        val spec = PBEKeySpec("$cleanPin:$cleanId".toCharArray(), salt, ITERATIONS, KEY_BITS)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encrypt(identifier: String, pin: String, password: String): EncryptedPayload {
        val rnd = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rnd.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rnd.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(identifier, pin, salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            token = lookupToken(identifier, pin),
            salt = Base64.encodeToString(salt, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP),
            ct = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
        )
    }

    fun decrypt(identifier: String, pin: String, saltB64: String, ivB64: String, ctB64: String): String {
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val ct = Base64.decode(ctB64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(identifier, pin, salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }
}

/**
 * Gmail-only (@gmail.com) authentication backed by Firebase Auth:
 * 1) Direct Google Sign-In via Jetpack Credential Manager + GoogleAuthProvider
 * 2) Gmail + Password login/register with real Firebase email verification & password reset links
 */
object MobileAuthHelper {
    private val GMAIL_REGEX = Regex("^[a-z0-9._%+\\-]+@gmail\\.com$")

    private val _isPasswordResetInProgress = MutableStateFlow(false)
    val isPasswordResetInProgress: StateFlow<Boolean> = _isPasswordResetInProgress.asStateFlow()

    fun normalizeGmail(email: String): String = email.trim().lowercase()

    fun isValidGmail(email: String): Boolean {
        val clean = normalizeGmail(email)
        return clean.endsWith("@gmail.com") && GMAIL_REGEX.matches(clean)
    }

    fun resolveGoogleWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        return if (resId != 0) context.getString(resId).trim() else ""
    }

    suspend fun loginWithGmail(
        email: String,
        password: String,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<String> {
        val cleanEmail = normalizeGmail(email)
        if (!isValidGmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid Gmail address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        return try {
            val res = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val uid = res.user?.uid ?: return Result.failure(IllegalStateException("Login failed. Try again."))
            SessionCredentialCache.set(cleanEmail, password)
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    suspend fun registerWithGmail(
        email: String,
        password: String,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<String> {
        val cleanEmail = normalizeGmail(email)
        if (!isValidGmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid Gmail address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        return try {
            val res = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = res.user ?: return Result.failure(IllegalStateException("Registration failed. Try again."))
            try {
                user.sendEmailVerification().await()
            } catch (_: Exception) {
                // Verification email is best-effort; account is already created
            }
            SessionCredentialCache.set(cleanEmail, password)
            Result.success(user.uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    suspend fun sendGmailResetLink(
        email: String,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<Unit> {
        val cleanEmail = normalizeGmail(email)
        if (!isValidGmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid Gmail address."))
        }
        return try {
            auth.sendPasswordResetEmail(cleanEmail).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    suspend fun signInWithGoogleCredential(
        context: Context,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<Pair<String, String>> {
        val webClientId = resolveGoogleWebClientId(context)
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Google Sign-In is not ready yet. Please try again after setup.")
            )
        }

        return try {
            val credentialManager = CredentialManager.create(context)
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = context,
            )

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
                val email = normalizeGmail(googleIdToken.id)
                if (!isValidGmail(email)) {
                    return Result.failure(
                        IllegalArgumentException("Please choose a Gmail account.")
                    )
                }
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val uid = authResult.user?.uid
                    ?: return Result.failure(IllegalStateException("Google sign-in failed. Try again."))
                Result.success(uid to email)
            } else {
                Result.failure(IllegalStateException("Sign-in failed. Try again."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in cancelled."))
        } catch (_: NoCredentialException) {
            Result.failure(IllegalStateException("No Google account found on this device."))
        } catch (e: GetCredentialException) {
            Result.failure(
                IllegalStateException(
                    e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Google Sign-In failed. Try again."
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    suspend fun verifyCurrentAccountPassword(
        password: String,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<Unit> {
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your account login password."))
        }
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please login again to verify your password."))
        val email = user.email
            ?: return Result.failure(IllegalStateException("Account email not found for password verification."))
        val hasPasswordProvider = user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
        if (!hasPasswordProvider) {
            return Result.failure(
                IllegalStateException("This account uses Google Sign-In without a password. Please change your Wallet PIN using your old PIN.")
            )
        }
        return try {
            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()
            SessionCredentialCache.set(email, password)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            Result.failure(IllegalStateException("Incorrect account password. Please try again."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    fun signOut(auth: FirebaseAuth = Firebase.auth) {
        SessionCredentialCache.clear()
        try {
            auth.signOut()
        } catch (_: Exception) {
            // Non-fatal
        }
    }

    private fun friendlyAuthError(e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException -> "This Gmail is already registered. Please Login."
        is FirebaseAuthInvalidUserException -> "No account found with this Gmail. Please Register."
        is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect Gmail or password."
        else -> {
            val msg = e.localizedMessage ?: "Authentication failed"
            if (msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true)
            ) {
                "Sign-in method is currently disabled."
            } else {
                msg
            }
        }
    }
}
