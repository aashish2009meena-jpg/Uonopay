package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val scope = rememberCoroutineScope()
    var isRegisterMode by remember { mutableStateOf(false) }
    var isForgotMode by remember { mutableStateOf(false) }
    var mobile by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }
    var walletPin by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var newPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    if (isForgotMode) {
        BackHandler(enabled = !isLoading) {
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
                .padding(horizontal = 18.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            GeometricEmeraldCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                cornerRadius = 24,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "UONO PAY logo",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "UONO PAY",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp,
                            ),
                            color = Color.White,
                        )
                        Text(
                            text = "Login with mobile number & password to enter Home",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.85f)),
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
                                text = "Forgot Password",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary,
                            )
                            Text(
                                text = "Verify your 4-digit Wallet PIN to set a new login password.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        OutlinedTextField(
                            value = mobile,
                            onValueChange = {
                                if (it.length <= 10) mobile = it.filter(Char::isDigit)
                                errorMessage = null
                            },
                            label = { Text("Registered Mobile Number") },
                            placeholder = { Text("10-digit mobile number") },
                            prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.PhoneAndroid,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_mobile_input"),
                        )

                        OutlinedTextField(
                            value = walletPin,
                            onValueChange = {
                                if (it.length <= 4) walletPin = it.filter(Char::isDigit)
                                errorMessage = null
                            },
                            label = { Text("4-digit Wallet PIN") },
                            placeholder = { Text("Enter your Wallet PIN") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_pin_input"),
                        )

                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                newPassword = it.take(32)
                                errorMessage = null
                            },
                            label = { Text("New Password") },
                            placeholder = { Text("Minimum 6 characters") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                                    Icon(
                                        imageVector = if (newPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (newPasswordVisible) "Hide password" else "Show password",
                                        tint = EmeraldPrimary,
                                    )
                                }
                            },
                            visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_new_password_input"),
                        )

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it.take(32)
                                errorMessage = null
                            },
                            label = { Text("Confirm New Password") },
                            placeholder = { Text("Re-enter new password") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                )
                            },
                            visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_confirm_password_input"),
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

                        Button(
                            onClick = {
                                if (!MobileAuthHelper.isValidMobile(mobile)) {
                                    errorMessage = "Enter a valid 10-digit mobile number."
                                    return@Button
                                }
                                if (walletPin.length != 4) {
                                    errorMessage = "Enter your 4-digit Wallet PIN."
                                    return@Button
                                }
                                if (newPassword.length < 6) {
                                    errorMessage = "New password must be at least 6 characters."
                                    return@Button
                                }
                                if (newPassword != confirmPassword) {
                                    errorMessage = "Passwords do not match."
                                    return@Button
                                }
                                errorMessage = null
                                successMessage = null
                                isLoading = true
                                scope.launch {
                                    val result = try {
                                        when {
                                            auth != null && database != null ->
                                                MobileAuthHelper.resetPasswordWithWalletPin(
                                                    mobile = mobile,
                                                    walletPin = walletPin,
                                                    newPassword = newPassword,
                                                    auth = auth,
                                                    database = database,
                                                )
                                            auth != null ->
                                                MobileAuthHelper.resetPasswordWithWalletPin(
                                                    mobile = mobile,
                                                    walletPin = walletPin,
                                                    newPassword = newPassword,
                                                    auth = auth,
                                                )
                                            else ->
                                                MobileAuthHelper.resetPasswordWithWalletPin(
                                                    mobile = mobile,
                                                    walletPin = walletPin,
                                                    newPassword = newPassword,
                                                )
                                        }
                                    } catch (e: Exception) {
                                        Result.failure(e)
                                    }
                                    isLoading = false
                                    result.onSuccess {
                                        password = ""
                                        walletPin = ""
                                        newPassword = ""
                                        confirmPassword = ""
                                        isForgotMode = false
                                        isRegisterMode = false
                                        successMessage = "Password reset successful! Login with your new password."
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Could not reset password."
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("forgot_submit_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Updating password...", fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    text = "Set New Password",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                    ),
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                if (!isLoading) {
                                    isForgotMode = false
                                    errorMessage = null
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
                            value = mobile,
                            onValueChange = {
                                if (it.length <= 10) mobile = it.filter(Char::isDigit)
                                errorMessage = null
                                successMessage = null
                            },
                            label = { Text("Mobile Number") },
                            placeholder = { Text("10-digit mobile number") },
                            prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.PhoneAndroid,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = EmeraldBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_mobile_input"),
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
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        tint = EmeraldPrimary,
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
                                        walletPin = ""
                                        newPassword = ""
                                        confirmPassword = ""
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
                                if (!MobileAuthHelper.isValidMobile(mobile)) {
                                    errorMessage = "Enter a valid 10-digit mobile number."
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
                                                MobileAuthHelper.register(mobile, password, auth)
                                            } else {
                                                MobileAuthHelper.register(mobile, password)
                                            }
                                        } else {
                                            if (auth != null) {
                                                MobileAuthHelper.login(mobile, password, auth)
                                            } else {
                                                MobileAuthHelper.login(mobile, password)
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Result.failure(e)
                                    }
                                    isLoading = false
                                    result.onSuccess {
                                        onAuthSuccess(mobile, if (isRegisterMode) referralCode else "")
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Authentication failed"
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("auth_submit_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isRegisterMode) "Creating account..." else "Signing in...",
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Create Account" else "Login to UONO PAY",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                    ),
                                )
                            }
                        }

                        Text(
                            text = if (isRegisterMode) {
                                "Unique UID (user_<uid>) is generated automatically."
                            } else {
                                "Your balance, wallets, orders, and team sync live with Firebase."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
