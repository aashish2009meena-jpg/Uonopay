package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MarketOrder
import com.example.ui.components.GeometricEmeraldCard
import com.example.ui.components.WalletProviderLogo
import com.example.ui.components.formatNumber
import com.example.ui.components.softScreenMintBrush
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldTintCard
import com.example.ui.theme.NeutralBg

data class BankAccountOption(
    val bankName: String,
    val accountNumber: String,
    val ifscCode: String,
) {
    val maskedAccount: String
        get() {
            if (accountNumber.length <= 4) return "XXXX"
            return accountNumber.dropLast(4) + "XXXX"
        }

    val maskedIfsc: String
        get() {
            if (ifscCode.length <= 4) return "XXXX"
            return ifscCode.dropLast(4) + "XXXX"
        }
}

/**
 * Centralized beneficiary bank details.
 * Alternates between SBI and Punjab National Bank on every order.
 * Last 4 digits of account number & IFSC are masked as XXXX on screen; full real
 * values are copied when tapping the Copy icon or Go to payment.
 */
object PaymentBeneficiaryConfig {
    val BANK_ACCOUNTS = listOf(
        BankAccountOption(
            bankName = "SBI",
            accountNumber = "44651914563",
            ifscCode = "SBIN0031425",
        ),
        BankAccountOption(
            bankName = "PNB",
            accountNumber = "7846000100124793",
            ifscCode = "PUNB0784600",
        ),
    )

    private val INDIAN_BENEFICIARY_NAMES = listOf(
        "Aarav Sharma",
        "Rohan Verma",
        "Priya Patel",
        "Vikram Singh",
        "Ananya Gupta",
        "Arjun Mehta",
        "Kavita Joshi",
        "Siddharth Nair",
        "Neha Reddy",
        "Rahul Kulkarni",
        "Pooja Iyer",
        "Amit Chauhan",
        "Sneha Deshmukh",
        "Karan Malhotra",
        "Divya Mishra",
        "Deepak Yadav",
        "Ritu Agarwal",
        "Manish Tiwari",
        "Meera Kapoor",
        "Suresh Pandey",
        "Nikhil Bansal",
        "Swati Dubey",
        "Gaurav Sinha",
        "Anjali Bhatia",
    )

    fun accountForOrder(seed: Int): BankAccountOption {
        val index = ((seed % BANK_ACCOUNTS.size) + BANK_ACCOUNTS.size) % BANK_ACCOUNTS.size
        return BANK_ACCOUNTS[index]
    }

    fun beneficiaryNameForOrder(seed: Int): String {
        val index = ((seed % INDIAN_BENEFICIARY_NAMES.size) + INDIAN_BENEFICIARY_NAMES.size) % INDIAN_BENEFICIARY_NAMES.size
        return INDIAN_BENEFICIARY_NAMES[index]
    }
}

/**
 * Supported redirect wallets (PhonePe, Paytm, MobiKwik, Navi, Google Pay, Paytm Business).
 */
enum class PaymentWalletOption(
    val displayName: String,
    val packageName: String,
) {
    PHONEPE(
        displayName = "PhonePe",
        packageName = "com.phonepe.app",
    ),
    PAYTM(
        displayName = "Paytm",
        packageName = "net.one97.paytm",
    ),
    MOBIKWIK(
        displayName = "MobiKwik",
        packageName = "com.mobikwik_new",
    ),
    NAVI(
        displayName = "Navi",
        packageName = "com.naviapp",
    ),
    GOOGLE_PAY(
        displayName = "Google Pay",
        packageName = "com.google.android.apps.nbu.paisa.user",
    ),
    PAYTM_BUSINESS(
        displayName = "Paytm Business",
        packageName = "com.paytm.business",
    ),
}

private fun formatCountdown(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val min = safe / 60
    val sec = safe % 60
    return String.format(java.util.Locale.US, "%02d:%02d", min, sec)
}

@Composable
fun ChooseWalletScreen(
    selectedWallet: PaymentWalletOption?,
    addedProviders: Set<String> = PaymentWalletOption.entries.map { it.displayName }.toSet(),
    onSelectWallet: (PaymentWalletOption) -> Unit,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        // Transparent top bar floating over soft mint wash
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
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("choose_wallet_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Text(
                    text = "Choose a wallet",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    ),
                    color = EmeraldPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )

                TextButton(
                    onClick = onConfirm,
                    enabled = selectedWallet != null,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp)
                        .testTag("choose_wallet_confirm"),
                ) {
                    Text(
                        text = "Confirm",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        ),
                        color = if (selectedWallet != null) EmeraldPrimary else EmeraldPrimary.copy(alpha = 0.4f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.75f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PaymentWalletOption.entries.forEachIndexed { index, wallet ->
                    val isAdded = addedProviders.any { it.equals(wallet.displayName, ignoreCase = true) }
                    val isSelected = selectedWallet == wallet
                    val rowBg by animateColorAsState(
                        targetValue = if (isSelected) EmeraldSoftBg.copy(alpha = 0.65f) else Color.White,
                        label = "wallet_row_bg",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable(enabled = isAdded) { onSelectWallet(wallet) }
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                            .testTag("wallet_option_${wallet.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WalletProviderLogo(provider = wallet.displayName, size = 46.dp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wallet.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = 17.sp,
                                ),
                                color = if (isAdded) MaterialTheme.colorScheme.onBackground else Color(0xFFA0ABA6),
                            )
                            Text(
                                text = if (isAdded) "Added & ready" else "Not added in Payment Tool",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isAdded) EmeraldPrimary else Color(0xFFABAFAF),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = if (isSelected) EmeraldPrimary else Color(0xFFCFD8D4),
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
                    if (index < PaymentWalletOption.entries.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
fun PaymentTasksScreen(
    order: MarketOrder,
    orderReferenceId: String,
    beneficiaryName: String,
    bankAccount: BankAccountOption,
    wallet: PaymentWalletOption,
    countdownSeconds: Int,
    systemCheckActive: Boolean,
    onBack: () -> Unit,
    onGoToPayment: () -> Unit,
    onAfterPaymentClick: () -> Unit,
    onCancelOrder: () -> Unit,
    onLockOrder: () -> Unit,
    onCopyField: (label: String, value: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showLockConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        PaymentTasksTopBar(onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                OrderSummaryHeaderCard(
                    orderReferenceId = orderReferenceId,
                    countdownSeconds = countdownSeconds,
                    orderAmount = order.amount,
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        PaymentStepperHeader(systemCheckActive = systemCheckActive)

                        BeneficiaryFieldRow(
                            label = "Name",
                            value = beneficiaryName,
                            copyValue = beneficiaryName,
                            copyTestTag = "copy_name_button",
                            onCopy = { onCopyField("Account Name", it) },
                        )
                        BeneficiaryFieldRow(
                            label = "Bank",
                            value = bankAccount.bankName,
                        )
                        BeneficiaryFieldRow(
                            label = "Account Number",
                            value = bankAccount.maskedAccount,
                            copyValue = bankAccount.accountNumber,
                            copyTestTag = "copy_account_button",
                            onCopy = { onCopyField("Account Number", it) },
                        )
                        BeneficiaryFieldRow(
                            label = "IFSC Code",
                            value = bankAccount.maskedIfsc,
                            copyValue = bankAccount.ifscCode,
                            copyTestTag = "copy_ifsc_button",
                            onCopy = { onCopyField("IFSC Code", it) },
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Button(
                            onClick = onGoToPayment,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("go_to_payment_button"),
                        ) {
                            Text(
                                text = "1. Go to payment",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                ),
                            )
                        }

                        OutlinedButton(
                            onClick = onAfterPaymentClick,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("after_payment_button"),
                        ) {
                            Text(
                                text = "2. Click here after payment",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                ),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            TextButton(
                                onClick = { showCancelConfirm = true },
                                modifier = Modifier.testTag("cancel_order_button"),
                            ) {
                                Text(
                                    text = "Cancel order",
                                    color = EmeraldDark,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                    ),
                                )
                            }
                            TextButton(
                                onClick = { showLockConfirm = true },
                                modifier = Modifier.testTag("lock_order_button"),
                            ) {
                                Text(
                                    text = "Lock order",
                                    color = EmeraldPrimary,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    ),
                                )
                            }
                        }

                        // Soft mint tips card cohesive with Home palette
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldTintCard,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Tips:",
                                        color = EmeraldPrimary,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                Text(
                                    text = "① Last 4 digits of Account & IFSC are shown as XXXX for safety. Tap the Copy icon next to them to copy the full real details, or tap [Go to payment].",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "② After payment, tap [Click here after payment] or [Lock order] to upload receipt & UTR.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item {
                WalletOfChoiceCard(wallet = wallet)
            }
        }
    }

    if (showCancelConfirm) {
        ConfirmOrderActionDialog(
            title = "Cancel Order?",
            message = "Are you sure you want to cancel order $orderReferenceId? It will be marked Cancelled in your History.",
            confirmLabel = "Yes, Cancel",
            dismissLabel = "Keep Order",
            onConfirm = {
                showCancelConfirm = false
                onCancelOrder()
            },
            onDismiss = { showCancelConfirm = false },
        )
    }

    if (showLockConfirm) {
        ConfirmOrderActionDialog(
            title = "Lock Order?",
            message = "Lock order $orderReferenceId and proceed to upload your payment receipt and UTR number?",
            confirmLabel = "Confirm Lock",
            dismissLabel = "Go Back",
            onConfirm = {
                showLockConfirm = false
                onLockOrder()
            },
            onDismiss = { showLockConfirm = false },
        )
    }
}

@Composable
fun LockedOrderScreen(
    order: MarketOrder,
    orderReferenceId: String,
    beneficiaryName: String,
    bankAccount: BankAccountOption,
    wallet: PaymentWalletOption,
    countdownSeconds: Int,
    receiptUri: Uri?,
    utrNumber: String,
    onBack: () -> Unit,
    onReceiptPicked: (Uri?) -> Unit,
    onUtrChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancelOrder: () -> Unit,
    onCopyField: (label: String, value: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var showCancelConfirm by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onReceiptPicked(uri)
    }

    val hasReceipt = receiptUri != null
    val hasValidUtr = utrNumber.trim().length >= 6
    val canSubmit = hasReceipt && hasValidUtr

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(softScreenMintBrush()),
    ) {
        PaymentTasksTopBar(onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                OrderSummaryHeaderCard(
                    orderReferenceId = orderReferenceId,
                    countdownSeconds = countdownSeconds,
                    orderAmount = order.amount,
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PaymentStepperHeader(systemCheckActive = canSubmit)

                        BeneficiaryFieldRow(
                            label = "Name",
                            value = beneficiaryName,
                            copyValue = beneficiaryName,
                            copyTestTag = "locked_copy_name_button",
                            onCopy = { onCopyField("Account Name", it) },
                        )
                        BeneficiaryFieldRow(
                            label = "Bank",
                            value = bankAccount.bankName,
                        )
                        BeneficiaryFieldRow(
                            label = "Account Number",
                            value = bankAccount.maskedAccount,
                            copyValue = bankAccount.accountNumber,
                            copyTestTag = "locked_copy_account_button",
                            onCopy = { onCopyField("Account Number", it) },
                        )
                        BeneficiaryFieldRow(
                            label = "IFSC Code",
                            value = bankAccount.maskedIfsc,
                            copyValue = bankAccount.ifscCode,
                            copyTestTag = "locked_copy_ifsc_button",
                            onCopy = { onCopyField("IFSC Code", it) },
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Dashed remittance receipt upload box with emerald accents
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(EmeraldTintCard)
                                .drawBehind {
                                    drawRoundRect(
                                        color = EmeraldPrimary.copy(alpha = 0.55f),
                                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                                        ),
                                    )
                                }
                                .clickable {
                                    try {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } catch (_: Exception) {
                                        // Ignore if device has no image picker available
                                    }
                                }
                                .testTag("upload_receipt_box"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (receiptUri != null) {
                                AsyncImage(
                                    model = receiptUri,
                                    contentDescription = "Remittance receipt preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Upload remittance receipt",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (hasReceipt) "Receipt attached (tap to change)" else "Upload payment screenshot (Required)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            ),
                            color = if (hasReceipt) EmeraldPrimary else MaterialTheme.colorScheme.onBackground,
                        )

                        OutlinedTextField(
                            value = utrNumber,
                            onValueChange = { onUtrChange(it.filter(Char::isLetterOrDigit).take(18)) },
                            label = { Text("UTR / Reference Number (Required)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("utr_input"),
                        )

                        if (!canSubmit) {
                            Text(
                                text = when {
                                    !hasReceipt && !hasValidUtr -> "Upload payment screenshot & enter UTR (min 6 digits) to submit."
                                    !hasReceipt -> "Payment screenshot is required to submit."
                                    else -> "Enter a valid UTR / Reference Number (min 6 digits) to submit."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Button(
                            onClick = onSubmit,
                            enabled = canSubmit,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                                disabledContainerColor = EmeraldPrimary.copy(alpha = 0.4f),
                                disabledContentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_locked_order_button"),
                        ) {
                            Text(
                                text = "Submit",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                ),
                            )
                        }

                        Text(
                            text = "₹${formatNumber(order.amount, 2)} + ₹${formatNumber(order.reward, 2)} (5.2% reward) credits automatically in 2 min.",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPrimary,
                        )

                        OutlinedButton(
                            onClick = { showCancelConfirm = true },
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("cancel_locked_order_button"),
                        ) {
                            Text(
                                text = "Cancel order",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                ),
                            )
                        }
                    }
                }
            }

            item {
                WalletOfChoiceCard(wallet = wallet)
            }
        }
    }

    if (showCancelConfirm) {
        ConfirmOrderActionDialog(
            title = "Cancel Order?",
            message = "Are you sure you want to cancel order $orderReferenceId? It will be marked Cancelled in your History.",
            confirmLabel = "Yes, Cancel",
            dismissLabel = "Keep Order",
            onConfirm = {
                showCancelConfirm = false
                onCancelOrder()
            },
            onDismiss = { showCancelConfirm = false },
        )
    }
}

@Composable
private fun ConfirmOrderActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("confirm_order_action_button"),
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_order_action_button"),
            ) {
                Text(dismissLabel)
            }
        },
    )
}

@Composable
private fun PaymentTasksTopBar(onBack: () -> Unit) {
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
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("payment_tasks_back"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = "Payment Tasks",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                ),
                color = EmeraldPrimary,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun OrderSummaryHeaderCard(
    orderReferenceId: String,
    countdownSeconds: Int,
    orderAmount: Double,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.75f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ID: $orderReferenceId...",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (countdownSeconds < 60) Color(0xFFFFECE8) else EmeraldSoftBg,
                ) {
                    Text(
                        text = "Countdown: ${formatCountdown(countdownSeconds)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (countdownSeconds < 60) Color(0xFFEB573D) else EmeraldPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Text(
                text = "Please use the selected payment method when making payment, otherwise you will not receive your reward!",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "RP:${formatNumber(orderAmount, 1)}",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Payment Amount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PaymentStepperHeader(systemCheckActive: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Payment Information",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "System Check",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (systemCheckActive) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                ),
                color = if (systemCheckActive) EmeraldPrimary else Color(0xFF7C8481),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 42.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.5.dp)
                    .background(if (systemCheckActive) EmeraldPrimary else EmeraldBorder),
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (systemCheckActive) EmeraldPrimary else EmeraldSoftBg)
                    .border(1.5.dp, if (systemCheckActive) EmeraldPrimary else EmeraldBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (systemCheckActive) Color.White else EmeraldPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun BeneficiaryFieldRow(
    label: String,
    value: String,
    copyValue: String? = null,
    copyTestTag: String? = null,
    onCopy: ((String) -> Unit)? = null,
) {
    var justCopied by remember(copyValue) { mutableStateOf(false) }

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1500L)
            justCopied = false
        }
    }

    val hasCopy = onCopy != null && !copyValue.isNullOrBlank()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EmeraldTintCard)
            .padding(
                start = 14.dp,
                end = if (hasCopy) 4.dp else 14.dp,
                top = if (hasCopy) 4.dp else 14.dp,
                bottom = if (hasCopy) 4.dp else 14.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (hasCopy) {
                IconButton(
                    onClick = {
                        onCopy?.invoke(copyValue!!)
                        justCopied = true
                    },
                    modifier = if (copyTestTag != null) {
                        Modifier.testTag(copyTestTag)
                    } else {
                        Modifier
                    },
                ) {
                    Icon(
                        imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (justCopied) "$label copied" else "Copy $label",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletOfChoiceCard(wallet: PaymentWalletOption) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Wallet of choice",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WalletProviderLogo(provider = wallet.displayName, size = 46.dp)
                Text(
                    text = wallet.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}
