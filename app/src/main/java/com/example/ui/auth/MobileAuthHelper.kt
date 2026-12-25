package com.example.ui.auth

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Pure Mobile Number + Password authentication backed by Firebase Auth
 * (Email/Password provider using synthetic domain <10digit>@uonopay.app).
 * Zero Google Sign-In dependencies.
 */
object MobileAuthHelper {
    private const val EMAIL_DOMAIN = "uonopay.app"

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
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyAuthError(e)))
        }
    }

    fun signOut(auth: FirebaseAuth = Firebase.auth) {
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
