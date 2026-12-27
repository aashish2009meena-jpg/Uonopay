package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.WalletProviderLogo
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.NeutralBg

/**
 * Step 1: Full-screen "Choose a wallet" offering PhonePe, MobiKwik, Paytm,
 * Navi, Google Pay, and Paytm Business with brand logos.
 */
@Composable
fun ChooseAddWalletProviderScreen(
    selectedProvider: PaymentWalletOption?,
    onSelectProvider: (PaymentWalletOption) -> Unit,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val orderedProviders = remember {
        listOf(
            PaymentWalletOption.PHONEPE,
            PaymentWalletOption.MOBIKWIK,
            PaymentWalletOption.PAYTM,
            PaymentWalletOption.NAVI,
            PaymentWalletOption.GOOGLE_PAY,
            PaymentWalletOption.PAYTM_BUSINESS,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        FlowTopBar(
            title = "Choose a wallet",
            onBack = onBack,
            trailingAction = {
                TextButton(
                    onClick = onConfirm,
                    enabled = selectedProvider != null,
                    modifier = Modifier.testTag("add_wallet_choose_confirm"),
                ) {
                    Text(
                        text = "Confirm",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        ),
                        color = if (selectedProvider != null) EmeraldPrimary else EmeraldPrimary.copy(alpha = 0.4f),
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.8f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                orderedProviders.forEachIndexed { index, wallet ->
                    val isSelected = selectedProvider == wallet
                    val rowBg by animateColorAsState(
                        targetValue = if (isSelected) EmeraldSoftBg.copy(alpha = 0.65f) else Color.White,
                        label = "add_wallet_row_bg",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable { onSelectProvider(wallet) }
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                            .testTag("add_wallet_provider_${wallet.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WalletProviderLogo(provider = wallet.displayName, size = 48.dp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = wallet.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 18.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = if (isSelected) EmeraldPrimary else Color(0xFFD0D9D5),
                                    shape = CircleShape,
                                )
                                .background(if (isSelected) EmeraldPrimary else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    if (index < orderedProviders.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * Step 2: Mandatory Wallet PIN screen.
 * First time: user sets a 4-digit PIN (and confirms it).
 * Every subsequent time: user must enter the exact same PIN to add a wallet.
 */
@Composable
fun WalletPinGateScreen(
    provider: PaymentWalletOption,
    isPinAlreadySet: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onVerifyPin: (String) -> Unit,
    onResetPinWithPassword: (accountPassword: String, newPin: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit = { _, _, _, onError ->
        onError("Account password verification is unavailable.")
    },
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var forgotMode by remember { mutableStateOf(false) }
    var accountPassword by remember { mutableStateOf("") }
    var isResetting by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    val displayError = localError ?: errorMessage

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        FlowTopBar(
            title = when {
                !isPinAlreadySet -> "Set Wallet PIN"
                forgotMode -> "Reset Wallet PIN"
                else -> "Enter Wallet PIN"
            },
            onBack = {
                if (forgotMode) {
                    forgotMode = false
                    localError = null
                    accountPassword = ""
                    pin = ""
                    confirmPin = ""
                    onClearError()
                } else {
                    onBack()
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.8f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(EmeraldSoftBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WalletProviderLogo(provider = provider.displayName, size = 28.dp)
                        Text(
                            text = "Adding ${provider.displayName}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    Text(
                        text = when {
                            !isPinAlreadySet -> "Create a 4-digit Wallet PIN. You will need this PIN every time you add a new wallet."
                            forgotMode -> "Enter your account login password to reset your Wallet PIN."
                            else -> "Enter your 4-digit Wallet PIN to continue adding a new wallet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    if (isPinAlreadySet && forgotMode) {
                        OutlinedTextField(
                            value = accountPassword,
                            onValueChange = {
                                accountPassword = it
                                localError = null
                                onClearError()
                            },
                            label = { Text("Account Login Password") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = EmeraldPrimary) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = Color(0xFFD5E1DC),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_gate_reset_password_input"),
                        )
                    }

                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= 4) pin = it.filter(Char::isDigit)
                            localError = null
                            onClearError()
                        },
                        label = {
                            Text(
                                when {
                                    !isPinAlreadySet || forgotMode -> "New 4-digit PIN"
                                    else -> "Wallet PIN"
                                },
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = EmeraldPrimary) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0xFFD5E1DC),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_gate_pin_input"),
                    )

                    if (!isPinAlreadySet || forgotMode) {
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = {
                                if (it.length <= 4) confirmPin = it.filter(Char::isDigit)
                                localError = null
                                onClearError()
                            },
                            label = { Text("Confirm 4-digit PIN") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = EmeraldPrimary) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = Color(0xFFD5E1DC),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_gate_pin_confirm_input"),
                        )
                    }

                    if (!displayError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CoralSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = displayError,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = CoralAlert,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (pin.length != 4) {
                                localError = "Enter a 4-digit numeric PIN"
                                return@Button
                            }
                            when {
                                !isPinAlreadySet -> {
                                    if (pin != confirmPin) {
                                        localError = "PINs do not match"
                                        return@Button
                                    }
                                    onSetPin(pin)
                                }
                                forgotMode -> {
                                    if (accountPassword.length < 6) {
                                        localError = "Enter your account login password"
                                        return@Button
                                    }
                                    if (pin != confirmPin) {
                                        localError = "PINs do not match"
                                        return@Button
                                    }
                                    isResetting = true
                                    onResetPinWithPassword(
                                        accountPassword,
                                        pin,
                                        {
                                            isResetting = false
                                            forgotMode = false
                                            accountPassword = ""
                                            confirmPin = ""
                                            onVerifyPin(pin)
                                        },
                                        { err ->
                                            isResetting = false
                                            localError = err
                                        },
                                    )
                                }
                                else -> onVerifyPin(pin)
                            }
                        },
                        enabled = !isResetting,
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("wallet_gate_pin_continue"),
                    ) {
                        Text(
                            text = when {
                                isResetting -> "Verifying..."
                                !isPinAlreadySet -> "Set PIN & Continue"
                                forgotMode -> "Reset PIN & Continue"
                                else -> "Verify & Continue"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    if (isPinAlreadySet) {
                        TextButton(
                            onClick = {
                                forgotMode = !forgotMode
                                localError = null
                                accountPassword = ""
                                pin = ""
                                confirmPin = ""
                                onClearError()
                            },
                            enabled = !isResetting,
                            modifier = Modifier.testTag("wallet_gate_forgot_pin_button"),
                        ) {
                            Text(
                                text = if (forgotMode) "Back to enter PIN" else "Forgot Wallet PIN? Reset with password",
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Step 3: Mobile Number entry page.
 */
@Composable
fun WalletMobileNumberScreen(
    provider: PaymentWalletOption,
    mobileNumber: String,
    onMobileChange: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isValid = mobileNumber.length == 10

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        FlowTopBar(title = "Mobile Number", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.8f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WalletProviderLogo(provider = provider.displayName, size = 44.dp)
                        Column {
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Step 1 of 2 • Linked Mobile Number",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { if (it.length <= 10) onMobileChange(it.filter(Char::isDigit)) },
                        label = { Text("Mobile Number") },
                        placeholder = { Text("10-digit mobile number") },
                        prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = EmeraldPrimary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0xFFD5E1DC),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_wallet_mobile_input"),
                    )

                    Button(
                        onClick = onNext,
                        enabled = isValid,
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("add_wallet_mobile_next"),
                    ) {
                        Text(
                            text = "Next",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Step 4: Name & UPI ID confirmation page.
 */
@Composable
fun WalletNameUpiScreen(
    provider: PaymentWalletOption,
    mobileNumber: String,
    holderName: String,
    upiHandle: String,
    onNameChange: (String) -> Unit,
    onUpiChange: (String) -> Unit,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canConfirm = holderName.trim().length >= 2 && upiHandle.contains("@") && upiHandle.trim().length >= 5
    val placeholderHint = when (provider) {
        PaymentWalletOption.PHONEPE -> "name@ybl"
        PaymentWalletOption.MOBIKWIK -> "name@ikwik"
        PaymentWalletOption.PAYTM -> "name@paytm"
        PaymentWalletOption.NAVI -> "name@naviaxis"
        PaymentWalletOption.GOOGLE_PAY -> "name@okaxis"
        PaymentWalletOption.PAYTM_BUSINESS -> "merchant@paytm"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        FlowTopBar(title = "Wallet Details", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.8f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WalletProviderLogo(provider = provider.displayName, size = 44.dp)
                        Column {
                            Text(
                                text = "${provider.displayName} • +91 $mobileNumber",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Step 2 of 2 • Account Name & UPI ID",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = holderName,
                        onValueChange = onNameChange,
                        label = { Text("Account Holder Name") },
                        placeholder = { Text("Enter full name") },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = EmeraldPrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0xFFD5E1DC),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_wallet_name_input"),
                    )

                    OutlinedTextField(
                        value = upiHandle,
                        onValueChange = onUpiChange,
                        label = { Text("UPI ID") },
                        placeholder = { Text(placeholderHint) },
                        leadingIcon = { Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = EmeraldPrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color(0xFFD5E1DC),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_wallet_upi_input"),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onConfirm,
                        enabled = canConfirm,
                        shape = RoundedCornerShape(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("add_wallet_final_confirm"),
                    ) {
                        Text(
                            text = "Confirm & Add Wallet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null,
) {
    Surface(
        color = Color.Transparent,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 4.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(30.dp),
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                ),
                color = EmeraldPrimary,
                modifier = Modifier.align(Alignment.Center),
            )

            if (trailingAction != null) {
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    trailingAction()
                }
            }
        }
    }
}
