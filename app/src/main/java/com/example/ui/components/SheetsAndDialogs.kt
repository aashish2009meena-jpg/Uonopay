package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DailyTask
import com.example.data.WalletProfile
import com.example.data.WalletTransaction
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.EmeraldTintCard
import com.example.ui.theme.GoldAction
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.OnGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DepositWithdrawDialog(
    isDeposit: Boolean,
    availableBalance: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit,
) {
    var amountText by remember { mutableStateOf("500") }
    var channelText by remember { mutableStateOf(if (isDeposit) "UPI Transfer" else "Bank Account") }
    val presets = listOf(100, 500, 1000, 2000)
    val parsed = amountText.toDoubleOrNull() ?: 0.0
    val isValid = parsed > 0.0 && (isDeposit || parsed <= availableBalance)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isDeposit) "Deposit Funds" else "Withdraw Funds",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isDeposit) {
                        "Record a deposit into your UONO PAY wallet ledger."
                    } else {
                        "Available balance: ${formatInr(availableBalance, 2)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (INR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("amount_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = parsed == preset.toDouble(),
                            onClick = { amountText = preset.toString() },
                            label = { Text("₹$preset", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                OutlinedTextField(
                    value = channelText,
                    onValueChange = { channelText = it },
                    label = { Text(if (isDeposit) "Source label" else "Destination label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isDeposit && parsed > availableBalance) {
                    Text(
                        text = "Amount exceeds available balance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralAlert,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(parsed, channelText.ifBlank { if (isDeposit) "UPI Transfer" else "Bank Account" })
                    onDismiss()
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("confirm_dw_button"),
            ) {
                Text(if (isDeposit) "Add Funds" else "Record Withdraw")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun AddPaymentToolDialog(
    onDismiss: () -> Unit,
    onAdd: (provider: String, mobileNumber: String, holderName: String, upiHandle: String) -> Unit,
) {
    val providers = listOf("Paytm", "PhonePe", "MobiKwik", "Navi", "Google Pay", "Paytm Business")
    var selectedProvider by remember { mutableStateOf(providers.first()) }
    var mobileNumber by remember { mutableStateOf("") }
    var holderName by remember { mutableStateOf("") }
    var upiHandle by remember { mutableStateOf("") }

    val canConfirm = mobileNumber.length == 10 &&
        holderName.trim().length >= 2 &&
        upiHandle.contains("@") &&
        upiHandle.trim().length >= 5

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Wallet",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "1. Choose wallet",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                providers.chunked(3).forEach { rowProviders ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowProviders.forEach { p ->
                            val isSelected = selectedProvider == p
                            Surface(
                                onClick = { selectedProvider = p },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) EmeraldSoftBg else Color(0xFFF6F8F7),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) EmeraldPrimary else Color(0xFFDCE4E0),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_provider_chip_$p"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    WalletProviderLogo(provider = p, size = 34.dp)
                                    Text(
                                        text = p,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { if (it.length <= 10) mobileNumber = it.filter(Char::isDigit) },
                    label = { Text("2. Mobile Number") },
                    placeholder = { Text("10-digit number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_wallet_mobile_input"),
                )
                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    label = { Text("3. Account Holder Name") },
                    placeholder = { Text("Full name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_wallet_name_input"),
                )
                OutlinedTextField(
                    value = upiHandle,
                    onValueChange = { upiHandle = it },
                    label = { Text("4. UPI ID") },
                    placeholder = {
                        Text(
                            when (selectedProvider) {
                                "Paytm" -> "name@paytm"
                                "PhonePe" -> "name@ybl"
                                "Navi" -> "name@naviaxis"
                                "Google Pay" -> "name@okaxis"
                                "Paytm Business" -> "merchant@paytm"
                                else -> "name@ikwik"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_upi_handle_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        selectedProvider,
                        mobileNumber,
                        holderName.trim(),
                        upiHandle.trim(),
                    )
                    onDismiss()
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("confirm_add_tool_button"),
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceLedgerSheet(
    balance: Double,
    transactions: List<WalletTransaction>,
    onDismiss: () -> Unit,
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Wallet Ledger", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = formatInr(balance, 2),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldPrimary,
                )
            }
            if (transactions.isEmpty()) {
                Text("No transactions recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (tx.isCredit) EmeraldSoftBg else CoralSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (tx.isCredit) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = if (tx.isCredit) EmeraldPrimary else CoralAlert,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(
                                    text = "${tx.subtitle} • ${dateFmt.format(Date(tx.timestampMillis))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                text = (if (tx.isCredit) "+" else "-") + formatInr(tx.amount, 2),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tx.isCredit) EmeraldPrimary else CoralAlert,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksSheet(
    tasks: List<DailyTask>,
    onClaim: (DailyTask) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Newcomer & Daily Tasks",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Complete actions across the app to claim bonus rewards.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            tasks.forEach { task ->
                val canClaim = !task.isClaimed && task.progress >= task.target
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = task.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LinearProgressIndicator(
                                progress = { (task.progress.toFloat() / task.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = EmeraldPrimary,
                                trackColor = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            Text(
                                text = "${task.progress}/${task.target} • Reward: ${formatInr(task.rewardAmount, 0)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary,
                            )
                        }

                        if (task.isClaimed) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Claimed",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(28.dp),
                            )
                        } else {
                            Button(
                                onClick = { onClaim(task) },
                                enabled = canClaim,
                                shape = RoundedCornerShape(50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAction,
                                    contentColor = OnGold,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("claim_task_${task.id}"),
                            ) {
                                Text(if (canClaim) "Claim" else "Locked", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsdtConverterSheet(
    rate: Double,
    onRefreshRate: () -> Unit,
    onDismiss: () -> Unit,
) {
    var usdtInput by remember { mutableStateOf("10") }
    val usdtVal = usdtInput.toDoubleOrNull() ?: 0.0
    val inrValue = usdtVal * rate

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = EmeraldPrimary)
                    Text("USDT / INR Converter", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                IconButton(onClick = onRefreshRate) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh rate", tint = EmeraldPrimary)
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldSoftBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Live Rate", color = EmeraldPrimary, fontWeight = FontWeight.Medium)
                    Text("1 USDT = ₹${formatNumber(rate, 2)}", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedTextField(
                value = usdtInput,
                onValueChange = { usdtInput = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Enter USDT amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldSoft,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Estimated Value", style = MaterialTheme.typography.bodySmall, color = OnGold.copy(alpha = 0.7f))
                    Text(
                        text = formatInr(inrValue, 2),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = OnGold,
                    )
                }
            }
        }
    }
}

@Composable
fun TeamDialog(
    userCode: String,
    commissionEarned: Double,
    onCopyCode: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Referral Team", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Share your referral code to earn Level A (1.0%) and Level B (0.5%) commission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoftBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Invite Code", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            Text("PP-$userCode", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                        }
                        IconButton(onClick = onCopyCode) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy invite code", tint = EmeraldPrimary)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Total Bonus", style = MaterialTheme.typography.labelSmall)
                            Text(formatInr(commissionEarned, 2), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) { Text("Done") } },
    )
}

@Composable
fun IntegralDialog(
    points: Int,
    onDismiss: () -> Unit,
) {
    val tierTarget = 1000
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Integral Points", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$points pts",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldPrimary,
                )
                LinearProgressIndicator(
                    progress = { (points.toFloat() / tierTarget).coerceIn(0f, 1f) },
                    color = GoldAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
                Text(
                    text = "${(tierTarget - points).coerceAtLeast(0)} pts remaining to reach Gold Tier.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) { Text("OK") } },
    )
}

@Composable
fun MessagesDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Messages", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MessageEntry("Welcome to UONO PAY", "Your ₹51.00 welcome bonus has been credited. Explore Home, Payment Tools, Orders, and Team.")
                HorizontalDivider()
                MessageEntry("Referral Rewards", "Earn 1.0% on Level A and 0.5% on Level B completed orders from your invited team.")
                HorizontalDivider()
                MessageEntry("Newcomer Task Available", "Complete a Risk Check or claim an L1 order to earn extra rewards.")
            }
        },
        confirmButton = { Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) { Text("Close") } },
    )
}

@Composable
private fun MessageEntry(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PinSetupDialog(
    isAlreadySet: Boolean,
    onSave: (String) -> Unit,
    onChangeWithOldPin: (oldPin: String, newPin: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit = { _, newPin, onSuccess, _ ->
        onSave(newPin)
        onSuccess()
    },
    onResetWithPassword: (accountPassword: String, newPin: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit = { _, _, _, onError ->
        onError("Account password verification is unavailable.")
    },
    onDismiss: () -> Unit,
) {
    var forgotMode by remember { mutableStateOf(false) }
    var oldPin by remember { mutableStateOf("") }
    var accountPassword by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val canSubmit = !isSubmitting && when {
        !isAlreadySet -> newPin.length == 4 && confirmPin.length == 4
        forgotMode -> accountPassword.length >= 6 && newPin.length == 4 && confirmPin.length == 4
        else -> oldPin.length == 4 && newPin.length == 4 && confirmPin.length == 4
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        icon = { Icon(Icons.Rounded.Shield, contentDescription = null, tint = EmeraldPrimary) },
        title = {
            Text(
                text = when {
                    !isAlreadySet -> "Set Wallet PIN"
                    forgotMode -> "Reset Wallet PIN"
                    else -> "Change Wallet PIN"
                },
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        !isAlreadySet -> "Set a 4-digit PIN required whenever you add a wallet. Once set, changing it requires your old PIN or account password."
                        forgotMode -> "Enter your account login password to reset your Wallet PIN."
                        else -> "Enter your current Wallet PIN to set a new one."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isAlreadySet && !forgotMode) {
                    OutlinedTextField(
                        value = oldPin,
                        onValueChange = {
                            if (it.length <= 4) oldPin = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text("Current (Old) 4-digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("old_pin_input"),
                    )
                }

                if (isAlreadySet && forgotMode) {
                    OutlinedTextField(
                        value = accountPassword,
                        onValueChange = {
                            accountPassword = it
                            errorMsg = null
                        },
                        label = { Text("Account Login Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pin_reset_password_input"),
                    )
                }

                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        if (it.length <= 4) newPin = it.filter(Char::isDigit)
                        errorMsg = null
                    },
                    label = { Text(if (isAlreadySet) "New 4-digit PIN" else "4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pin_input"),
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 4) confirmPin = it.filter(Char::isDigit)
                        errorMsg = null
                    },
                    label = { Text(if (isAlreadySet) "Confirm New PIN" else "Confirm 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("confirm_pin_input"),
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = CoralAlert,
                    )
                }

                if (isAlreadySet) {
                    TextButton(
                        onClick = {
                            forgotMode = !forgotMode
                            errorMsg = null
                            oldPin = ""
                            accountPassword = ""
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag(if (forgotMode) "use_old_pin_button" else "forgot_wallet_pin_button"),
                    ) {
                        Text(
                            text = if (forgotMode) "Use old PIN instead" else "Forgot PIN? Reset with password",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPin != confirmPin) {
                        errorMsg = "New PIN and confirm PIN do not match."
                        return@Button
                    }
                    errorMsg = null
                    when {
                        !isAlreadySet -> {
                            onSave(newPin)
                            onDismiss()
                        }
                        forgotMode -> {
                            isSubmitting = true
                            onResetWithPassword(
                                accountPassword,
                                newPin,
                                {
                                    isSubmitting = false
                                    onDismiss()
                                },
                                { err ->
                                    isSubmitting = false
                                    errorMsg = err
                                },
                            )
                        }
                        else -> {
                            isSubmitting = true
                            onChangeWithOldPin(
                                oldPin,
                                newPin,
                                {
                                    isSubmitting = false
                                    onDismiss()
                                },
                                { err ->
                                    isSubmitting = false
                                    errorMsg = err
                                },
                            )
                        }
                    }
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("save_pin_button"),
            ) {
                Text(
                    when {
                        isSubmitting -> "Verifying..."
                        !isAlreadySet -> "Set PIN"
                        forgotMode -> "Reset PIN"
                        else -> "Update PIN"
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Cancel") }
        },
    )
}

@Composable
fun SupportTutorialDialog(
    isTutorial: Boolean,
    onOpenSupportLink: () -> Unit = {},
    onCopySupportHandle: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val supportHandle = stringResource(R.string.support_telegram_handle)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isTutorial) Icons.Rounded.Info else Icons.Outlined.HeadsetMic,
                contentDescription = null,
                tint = if (isTutorial) AzureBlue else EmeraldPrimary,
            )
        },
        title = {
            Text(
                text = if (isTutorial) "Quick Tutorial" else "Customer Support",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isTutorial) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldTintCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Official Telegram Support",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = supportHandle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = EmeraldPrimary,
                                modifier = Modifier.testTag("support_telegram_handle"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onOpenSupportLink,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_support_telegram_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open",
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCopySupportHandle,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldPrimary),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("copy_support_handle_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Copy ID",
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.app_disclaimer),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (isTutorial) {
                    Text("• Home: View balance (₹51 bonus included), open Team referrals, Order History, Tasks & USDT converter.", style = MaterialTheme.typography.bodySmall)
                    Text("• Payment: Add up to 6 UPI wallets (PhonePe, MobiKwik, Paytm, Navi, Google Pay, Paytm Business) protected by your Wallet PIN.", style = MaterialTheme.typography.bodySmall)
                    Text("• Orders (Center button): Browse L1–L7 Buy RP orders, upload receipt + UTR, and track or manage Pending/Cancelled/Success orders in History.", style = MaterialTheme.typography.bodySmall)
                    Text("• Statistics: Track today's totals, exchange rate, and toggle Selling Mode.", style = MaterialTheme.typography.bodySmall)
                    Text("• Support: Reach $supportHandle on Telegram for help.", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                } else {
                    Text(
                        text = "Need help with an order? Keep your Order ID and UTR ready from History and message $supportHandle on Telegram.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPrimary,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
            ) { Text("Got it") }
        },
    )
}

@Composable
fun ConfirmResetDialog(
    onConfirmReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign Out?", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "You can sign back in anytime with your mobile number and password and all synced data will return.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmReset()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("confirm_reset_button"),
            ) { Text("Sign Out") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
