package com.example.ui.auth

import android.util.Base64
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Holds the active session's mobile + password in memory only so setting or
 * verifying the 4-digit Wallet PIN can bind AES-GCM encrypted PIN recovery.
 */
object SessionCredentialCache {
    @Volatile
    private var cachedMobile: String = ""

    @Volatile
    private var cachedPassword: String = ""

    fun set(mobile: String, password: String) {
        val digits = mobile.filter(Char::isDigit).takeLast(10)
        if (digits.length == 10 && password.length >= 6) {
            cachedMobile = digits
            cachedPassword = password
        }
    }

    fun get(): Pair<String, String>? {
        val m = cachedMobile
        val p = cachedPassword
        return if (m.length == 10 && p.length >= 6) m to p else null
    }

    fun hasPassword(): Boolean = get() != null

    fun clear() {
        cachedMobile = ""
        cachedPassword = ""
    }
}

/**
 * Derives an AES-256-GCM cipher from the user's 10-digit mobile + 4-digit Wallet PIN
 * and hashes the exact (mobile, pin) pair as a non-enumerable RTDB lookup key.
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

    fun lookupToken(mobile: String, pin: String): String {
        val digits = mobile.filter(Char::isDigit).takeLast(10)
        val cleanPin = pin.filter(Char::isDigit)
        val input = "uonopay_recovery_v1:$digits:$cleanPin"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun deriveKey(mobile: String, pin: String, salt: ByteArray): SecretKeySpec {
        val digits = mobile.filter(Char::isDigit).takeLast(10)
        val cleanPin = pin.filter(Char::isDigit)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        val spec = PBEKeySpec("$cleanPin:$digits".toCharArray(), salt, ITERATIONS, KEY_BITS)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encrypt(mobile: String, pin: String, password: String): EncryptedPayload {
        val rnd = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rnd.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rnd.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(mobile, pin, salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            token = lookupToken(mobile, pin),
            salt = Base64.encodeToString(salt, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP),
            ct = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
        )
    }

    fun decrypt(mobile: String, pin: String, saltB64: String, ivB64: String, ctB64: String): String {
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val ct = Base64.decode(ctB64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(mobile, pin, salt), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }
}

/**
 * Pure Mobile Number + Password authentication backed by Firebase Auth
 * (Email/Password provider using synthetic domain <10digit>@uonopay.app).
 * Zero Google Sign-In dependencies.
 */
object MobileAuthHelper {
    private const val EMAIL_DOMAIN = "uonopay.app"

    private val _isPasswordResetInProgress = MutableStateFlow(false)
    val isPasswordResetInProgress: StateFlow<Boolean> = _isPasswordResetInProgress.asStateFlow()

    fun mobileToAuthEmail(mobile: String): String {
        val digits = mobile.filter(Char::isDigit).takeLast(10)
        return "$digits@$EMAIL_DOMAIN"
    }

    fun isValidMobile(mobile: String): Boolean {
        val digits = mobile.filter(Char::isDigit)
        return digits.length == 10
    }

    suspend fun login(
        mobile: String,
        password: String,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<String> {
        val digits = mobile.filter(Char::isDigit)
        if (digits.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        return try {
            val res = auth.signInWithEmailAndPassword(mobileToAuthEmail(digits), password).await()
            val uid = res.user?.uid ?: return Result.failure(IllegalStateException("Login failed. Try again."))
            SessionCredentialCache.set(digits, password)
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    suspend fun register(
        mobile: String,
        password: String,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<String> {
        val digits = mobile.filter(Char::isDigit)
        if (digits.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        return try {
            val res = auth.createUserWithEmailAndPassword(mobileToAuthEmail(digits), password).await()
            val uid = res.user?.uid ?: return Result.failure(IllegalStateException("Registration failed. Try again."))
            SessionCredentialCache.set(digits, password)
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    suspend fun resetPasswordWithWalletPin(
        mobile: String,
        walletPin: String,
        newPassword: String,
        auth: FirebaseAuth = Firebase.auth,
        database: FirebaseDatabase = FirebaseDatabase.getInstance(),
    ): Result<Unit> {
        val digits = mobile.filter(Char::isDigit)
        if (digits.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number."))
        }
        val cleanPin = walletPin.filter(Char::isDigit)
        if (cleanPin.length != 4) {
            return Result.failure(IllegalArgumentException("Enter your 4-digit Wallet PIN."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }

        return try {
            val token = PinRecoveryCrypto.lookupToken(digits, cleanPin)
            val recoveryRef = database.reference.child("pinRecovery").child(token)
            val snap = recoveryRef.get().await()
            if (!snap.exists()) {
                return Result.failure(
                    IllegalStateException(
                        "Incorrect mobile number or Wallet PIN, or Wallet PIN reset is not linked yet. Set or verify your Wallet PIN after logging in once."
                    )
                )
            }
            val salt = snap.child("salt").getValue(String::class.java).orEmpty()
            val iv = snap.child("iv").getValue(String::class.java).orEmpty()
            val ct = snap.child("ct").getValue(String::class.java).orEmpty()
            if (salt.isBlank() || iv.isBlank() || ct.isBlank()) {
                return Result.failure(IllegalStateException("Recovery record is incomplete for this account."))
            }

            val currentPassword = try {
                withContext(Dispatchers.Default) {
                    PinRecoveryCrypto.decrypt(digits, cleanPin, salt, iv, ct)
                }
            } catch (_: Exception) {
                return Result.failure(IllegalStateException("Wallet PIN verification failed."))
            }

            _isPasswordResetInProgress.value = true
            try {
                val signIn = auth.signInWithEmailAndPassword(mobileToAuthEmail(digits), currentPassword).await()
                val user = signIn.user
                    ?: return Result.failure(IllegalStateException("Could not sign in to update password."))
                user.updatePassword(newPassword).await()

                val reEncrypted = withContext(Dispatchers.Default) {
                    PinRecoveryCrypto.encrypt(digits, cleanPin, newPassword)
                }
                recoveryRef.updateChildren(
                    mapOf(
                        "salt" to reEncrypted.salt,
                        "iv" to reEncrypted.iv,
                        "ct" to reEncrypted.ct,
                        "updatedAtMillis" to System.currentTimeMillis(),
                    ),
                ).await()
                Result.success(Unit)
            } finally {
                try {
                    auth.signOut()
                } catch (_: Exception) {
                    // Non-fatal
                }
                SessionCredentialCache.clear()
                _isPasswordResetInProgress.value = false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            val friendly = when {
                msg.contains("Permission denied", ignoreCase = true) ->
                    "Update database.rules.json in Firebase Console → Realtime Database → Rules to enable Wallet PIN password reset."
                else -> friendlyAuthError(e)
            }
            Result.failure(IllegalStateException(friendly))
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
        return try {
            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()
            val mobile = email.substringBefore("@").filter(Char::isDigit).takeLast(10)
            if (mobile.length == 10) {
                SessionCredentialCache.set(mobile, password)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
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
        is FirebaseAuthUserCollisionException -> "This mobile number is already registered. Please Login."
        is FirebaseAuthInvalidUserException -> "No account found with this mobile number. Please Register."
        is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect mobile number or password."
        else -> {
            val msg = e.localizedMessage ?: "Authentication failed"
            if (msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true)
            ) {
                "Enable Email/Password sign-in in Firebase Console → Authentication → Sign-in method."
            } else {
                msg
            }
        }
    }
}
