package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.auth.MobileAuthHelper
import com.example.ui.components.GeometricEmeraldCard
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: (mobile: String, referralCode: String) -> Unit,
    modifier: Modifier = Modifier,
    auth: FirebaseAuth? = null,
    database: FirebaseDatabase? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRegisterMode by remember { mutableStateOf(false) }
    var isForgotMode by remember { mutableStateOf(false) }
    var gmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val busy = isLoading || isGoogleLoading

    if (isForgotMode) {
        BackHandler(enabled = !busy) {
            isForgotMode = false
            errorMessage = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GeometricEmeraldCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                cornerRadius = 24,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_fg_uonopay),
                                contentDescription = "UONO PAY logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            text = "UONO PAY",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                            ),
                            color = Color.White,
                        )
                        Text(
                            text = "Sign in to continue",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.94f),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.9f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (isForgotMode) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Reset Password",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                            )
                            Text(
                                text = "Enter your email to get a reset link.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        OutlinedTextField(
                            value = gmail,
                            onValueChange = {
                                gmail = it.trim().take(80)
                                errorMessage = null
                                successMessage = null
                            },
                            label = { Text("Email") },
                            placeholder = { Text("Enter email") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_gmail_input"),
                        )

                        val forgotError = errorMessage
                        if (!forgotError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CoralSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = forgotError,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = CoralAlert,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        val forgotSuccess = successMessage
                        if (!forgotSuccess.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldSoftBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = forgotSuccess,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (!MobileAuthHelper.isValidGmail(gmail)) {
                                    errorMessage = "Enter a valid Gmail address."
                                    return@Button
                                }
                                errorMessage = null
                                successMessage = null
                                isLoading = true
                                scope.launch {
                                    val result = try {
                                        if (auth != null) {
                                            MobileAuthHelper.sendGmailResetLink(gmail, auth)
                                        } else {
                                            MobileAuthHelper.sendGmailResetLink(gmail)
                                        }
                                    } catch (e: Exception) {
                                        Result.failure(e)
                                    }
                                    isLoading = false
                                    result.onSuccess {
                                        successMessage = "Reset link sent to $gmail."
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Could not send reset link."
                                    }
                                }
                            },
                            enabled = !busy,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("forgot_submit_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Sending link...", fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    text = "Send Reset Link",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                    ),
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                if (!busy) {
                                    isForgotMode = false
                                    errorMessage = null
                                    successMessage = null
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .height(48.dp)
                                .testTag("forgot_back_to_login_button"),
                        ) {
                            Text(
                                text = "Back to Login",
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        // Login / Register segmented pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50.dp))
                                .background(EmeraldSoftBg)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(false to "Login", true to "Register").forEach { (isReg, label) ->
                                val active = isRegisterMode == isReg
                                Surface(
                                    onClick = {
                                        isRegisterMode = isReg
                                        errorMessage = null
                                        successMessage = null
                                    },
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (active) Color.White else Color.Transparent,
                                    shadowElevation = if (active) 1.5.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag(if (isReg) "auth_tab_register" else "auth_tab_login"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = gmail,
                            onValueChange = {
                                gmail = it.trim().take(80)
                                errorMessage = null
                                successMessage = null
                            },
                            label = { Text("Email") },
                            placeholder = { Text("Enter email") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_gmail_input"),
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it.take(32)
                                errorMessage = null
                                successMessage = null
                            },
                            label = { Text("Password") },
                            placeholder = { Text("Minimum 6 characters") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input"),
                        )

                        if (!isRegisterMode) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = {
                                        isForgotMode = true
                                        errorMessage = null
                                        successMessage = null
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .height(48.dp)
                                        .testTag("auth_forgot_password_button"),
                                ) {
                                    Text(
                                        text = "Forgot Password?",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldPrimary,
                                    )
                                }
                            }
                        }

                        if (isRegisterMode) {
                            OutlinedTextField(
                                value = referralCode,
                                onValueChange = {
                                    referralCode = it.uppercase().take(12)
                                    errorMessage = null
                                    successMessage = null
                                },
                                label = { Text("Referral Code (Optional)") },
                                placeholder = { Text("e.g. PP-123456") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.GroupAdd,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = EmeraldBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_referral_input"),
                            )
                        }

                        val currentSuccess = successMessage
                        if (!currentSuccess.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldSoftBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = currentSuccess,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        val currentError = errorMessage
                        if (!currentError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CoralSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = currentError,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = CoralAlert,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (!MobileAuthHelper.isValidGmail(gmail)) {
                                    errorMessage = "Enter a valid Gmail address."
                                    return@Button
                                }
                                if (password.length < 6) {
                                    errorMessage = "Password must be at least 6 characters."
                                    return@Button
                                }
                                errorMessage = null
                                successMessage = null
                                isLoading = true
                                scope.launch {
                                    val result = try {
                                        if (isRegisterMode) {
                                            if (auth != null) {
                                                MobileAuthHelper.registerWithGmail(gmail, password, auth)
                                            } else {
                                                MobileAuthHelper.registerWithGmail(gmail, password)
                                            }
                                        } else {
                                            if (auth != null) {
                                                MobileAuthHelper.loginWithGmail(gmail, password, auth)
                                            } else {
                                                MobileAuthHelper.loginWithGmail(gmail, password)
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Result.failure(e)
                                    }
                                    isLoading = false
                                    result.onSuccess {
                                        onAuthSuccess(MobileAuthHelper.normalizeGmail(gmail), if (isRegisterMode) referralCode else "")
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Authentication failed"
                                    }
                                }
                            },
                            enabled = !busy,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_submit_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isRegisterMode) "Creating account..." else "Signing in...",
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Create Account" else "Sign In",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                    ),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = EmeraldBorder)
                            Text(
                                text = "OR",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = EmeraldBorder)
                        }

                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                successMessage = null
                                isGoogleLoading = true
                                scope.launch {
                                    val result = try {
                                        if (auth != null) {
                                            MobileAuthHelper.signInWithGoogleCredential(context, auth)
                                        } else {
                                            MobileAuthHelper.signInWithGoogleCredential(context)
                                        }
                                    } catch (e: Exception) {
                                        Result.failure(e)
                                    }
                                    isGoogleLoading = false
                                    result.onSuccess { (_, googleEmail) ->
                                        onAuthSuccess(googleEmail, if (isRegisterMode) referralCode else "")
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Google Sign-In failed."
                                    }
                                }
                            },
                            enabled = !busy,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.2.dp, EmeraldBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = MaterialTheme.colorScheme.onBackground,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_google_button"),
                        ) {
                            if (isGoogleLoading) {
                                CircularProgressIndicator(
                                    color = EmeraldPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Connecting Google...", fontWeight = FontWeight.SemiBold)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSoftBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "G",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                        ),
                                        color = EmeraldPrimary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    ),
                                )
                            }
                        }

                        // Clean footer without awkward explanatory copy
                    }
                }
            }
        }
    }
}
