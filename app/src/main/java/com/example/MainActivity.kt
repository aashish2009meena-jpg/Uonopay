package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MarketOrder
import com.example.data.PendingSettlement
import com.example.data.PulsePayRepository
import com.example.ui.AppTab
import com.example.ui.PulsePayViewModel
import com.example.ui.auth.MobileAuthHelper
import com.example.ui.components.BalanceLedgerSheet
import com.example.ui.components.DepositWithdrawDialog
import com.example.ui.components.IntegralDialog
import com.example.ui.components.MessagesDialog
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.PulsePayBottomBar
import com.example.ui.components.SupportTutorialDialog
import com.example.ui.components.TasksSheet
import com.example.ui.components.UsdtConverterSheet
import com.example.ui.components.formatNumber
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BankAccountOption
import com.example.ui.screens.ChooseAddWalletProviderScreen
import com.example.ui.screens.ChooseWalletScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockedOrderScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.screens.MyAssetScreen
import com.example.ui.screens.PaymentBeneficiaryConfig
import com.example.ui.screens.PaymentTasksScreen
import com.example.ui.screens.PaymentToolScreen
import com.example.ui.screens.PaymentWalletOption
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.WalletMobileNumberScreen
import com.example.ui.screens.WalletNameUpiScreen
import com.example.ui.screens.WalletPinGateScreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NeutralBg
import com.example.ui.theme.PulsePayTheme
import com.example.ui.theme.ScreenBgTopMint
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            PulsePayTheme {
                PulsePayRoot(
                    onStatusBarDarkIcons = { useDarkIcons ->
                        try {
                            WindowCompat.getInsetsController(window, window.decorView)
                                .isAppearanceLightStatusBars = useDarkIcons
                        } catch (_: Exception) {
                            // Ignore on unsupported ROMs
                        }
                    },
                )
            }
        }
    }
}

private enum class ActiveModal {
    NONE,
    DEPOSIT,
    WITHDRAW,
    LEDGER,
    TASKS,
    USDT,
    WALLET_REQUIRED,
    INTEGRAL,
    MESSAGES,
    PIN,
    SUPPORT,
    TUTORIAL,
    LOGOUT,
}

private enum class OrderFlowStep {
    NONE,
    CHOOSE_WALLET,
    PAYMENT_TASK,
    LOCKED_ORDER,
}

private enum class AddWalletStep {
    NONE,
    CHOOSE_PROVIDER,
    WALLET_PIN,
    MOBILE_NUMBER,
    NAME_UPI,
}

private data class FirebaseInitResult(
    val auth: FirebaseAuth? = null,
    val database: FirebaseDatabase? = null,
    val errorMessage: String? = null,
)

private fun initFirebaseSafely(context: Context): FirebaseInitResult {
    return try {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            val googleAppIdRes = appContext.resources.getIdentifier(
                "google_app_id",
                "string",
                appContext.packageName,
            )
            val initialized = FirebaseApp.initializeApp(appContext)
            if (initialized == null && FirebaseApp.getApps(appContext).isEmpty()) {
                val options = com.google.firebase.FirebaseOptions.fromResource(appContext)
                if (options != null) {
                    FirebaseApp.initializeApp(appContext, options)
                } else {
                    return FirebaseInitResult(
                        errorMessage = if (googleAppIdRes == 0) {
                            "google-services.json was not included when this APK was built. Add app/google-services.json on GitHub and rebuild the APK."
                        } else {
                            "Firebase configuration (google-services.json) is invalid in this APK build."
                        },
                    )
                }
            }
        }
        val auth = Firebase.auth
        val rtdbUrl = appContext.getString(R.string.firebase_rtdb_url).trim()
        val rtdb = if (rtdbUrl.startsWith("https://")) {
            try {
                FirebaseDatabase.getInstance(rtdbUrl)
            } catch (_: Exception) {
                FirebaseDatabase.getInstance()
            }
        } else {
            FirebaseDatabase.getInstance()
        }
        FirebaseInitResult(auth = auth, database = rtdb)
    } catch (e: Exception) {
        FirebaseInitResult(
            errorMessage = e.message ?: "Unable to initialize Firebase services.",
        )
    }
}

@Composable
fun PulsePayRoot(
    onStatusBarDarkIcons: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    var initAttempt by remember { mutableIntStateOf(0) }
    val firebaseInit = remember(context.applicationContext, initAttempt) {
        initFirebaseSafely(context)
    }

    val auth = firebaseInit.auth
    val rtdb = firebaseInit.database
    if (auth == null || rtdb == null) {
        LaunchedEffect(Unit) { onStatusBarDarkIcons(true) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScreenBgTopMint)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.widthIn(max = 420.dp),
            ) {
                Text(
                    text = "UONO PAY Setup Error",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldPrimary,
                )
                Text(
                    text = firebaseInit.errorMessage
                        ?: "Firebase could not be initialized on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = { initAttempt += 1 },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                ) {
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val isResettingPassword by MobileAuthHelper.isPasswordResetInProgress.collectAsStateWithLifecycle()
    var currentUser by remember(auth) { mutableStateOf(auth.currentUser) }
    var pendingMobileHint by remember { mutableStateOf("") }
    var pendingReferralCode by remember { mutableStateOf("") }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (!MobileAuthHelper.isPasswordResetInProgress.value) {
                currentUser = firebaseAuth.currentUser
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = if (isResettingPassword) null else currentUser
    if (user == null) {
        LaunchedEffect(Unit) { onStatusBarDarkIcons(true) }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ScreenBgTopMint,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ScreenBgTopMint)
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                AuthScreen(
                    auth = auth,
                    database = rtdb,
                    onAuthSuccess = { mobile, referral ->
                        pendingMobileHint = mobile
                        pendingReferralCode = referral
                        currentUser = auth.currentUser
                    },
                )
            }
        }
    } else {
        key(user.uid) {
            val vm: PulsePayViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        PulsePayViewModel(
                            repository = PulsePayRepository(db = rtdb, auth = auth),
                            currentUserId = user.uid,
                            initialMobileHint = pendingMobileHint,
                            initialReferralCode = pendingReferralCode,
                        )
                    }
                },
            )
            PulsePaySignedInApp(
                vm = vm,
                onSignOut = {
                    pendingMobileHint = ""
                    pendingReferralCode = ""
                    MobileAuthHelper.signOut(auth)
                },
                onStatusBarDarkIcons = onStatusBarDarkIcons,
            )
        }
    }
}

@Composable
private fun PulsePaySignedInApp(
    vm: PulsePayViewModel,
    onSignOut: () -> Unit,
    onStatusBarDarkIcons: (Boolean) -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var activeModal by remember { mutableStateOf(ActiveModal.NONE) }
    var showTeamScreen by remember { mutableStateOf(false) }

    // 4-step Add Wallet Flow state (Choose Provider -> PIN Set/Verify -> Mobile -> Name & UPI)
    var addWalletStep by remember { mutableStateOf(AddWalletStep.NONE) }
    var newWalletProvider by remember { mutableStateOf<PaymentWalletOption?>(null) }
    var newWalletMobile by remember { mutableStateOf("") }
    var newWalletName by remember { mutableStateOf("") }
    var newWalletUpi by remember { mutableStateOf("") }

    // 3-step Order Payment Flow state
    var orderFlowStep by remember { mutableStateOf(OrderFlowStep.NONE) }
    var activeFlowOrder by remember { mutableStateOf<MarketOrder?>(null) }
    var activeHistoryOrderId by remember { mutableStateOf("") }
    var activeOrderRefId by remember { mutableStateOf("") }
    var activeBeneficiaryName by remember { mutableStateOf(PaymentBeneficiaryConfig.beneficiaryNameForOrder(0)) }
    var activeBankIndex by remember { mutableIntStateOf(0) }
    var activeBankAccount by remember { mutableStateOf(PaymentBeneficiaryConfig.accountForOrder(0)) }
    var orderCursor by remember { mutableIntStateOf(Random.nextInt(0, 1000)) }
    var lastOrderSuffix by remember { mutableIntStateOf(-1) }
    var chosenWallet by remember { mutableStateOf<PaymentWalletOption?>(null) }
    var pendingLockAfterWallet by remember { mutableStateOf(false) }
    var countdownSeconds by remember { mutableIntStateOf(300) }
    var systemCheckActive by remember { mutableStateOf(false) }
    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var utrInput by remember { mutableStateOf("") }

    val resetAddWalletFlow: () -> Unit = {
        addWalletStep = AddWalletStep.NONE
        newWalletProvider = null
        newWalletMobile = ""
        newWalletName = ""
        newWalletUpi = ""
        vm.clearPinGateError()
    }

    val startAddWalletFlow: () -> Unit = {
        if (state.paymentTools.size >= PulsePayRepository.MAX_WALLETS) {
            scope.launch {
                snackbarHostState.showSnackbar("Maximum ${PulsePayRepository.MAX_WALLETS} wallets allowed")
            }
        } else {
            newWalletProvider = null
            newWalletMobile = ""
            newWalletName = ""
            newWalletUpi = ""
            vm.clearPinGateError()
            addWalletStep = AddWalletStep.CHOOSE_PROVIDER
        }
    }

    val resetOrderFlow: () -> Unit = {
        orderFlowStep = OrderFlowStep.NONE
        activeFlowOrder = null
        activeHistoryOrderId = ""
        activeBankIndex = 0
        pendingLockAfterWallet = false
        systemCheckActive = false
        receiptUri = null
        utrInput = ""
        countdownSeconds = 300
    }

    val openOrderFlow: (MarketOrder) -> Unit = { order ->
        if (state.paymentTools.isEmpty()) {
            activeModal = ActiveModal.WALLET_REQUIRED
        } else {
            orderCursor += 1
            activeFlowOrder = order
            var suffix = Random.nextInt(1000, 10000)
            while (suffix == lastOrderSuffix) {
                suffix = Random.nextInt(1000, 10000)
            }
            lastOrderSuffix = suffix
            val refId = "PP${order.level}${System.currentTimeMillis().toString().takeLast(4)}$suffix"
            val benName = PaymentBeneficiaryConfig.beneficiaryNameForOrder(orderCursor)
            val bankIdx = ((orderCursor % PaymentBeneficiaryConfig.BANK_ACCOUNTS.size) + PaymentBeneficiaryConfig.BANK_ACCOUNTS.size) % PaymentBeneficiaryConfig.BANK_ACCOUNTS.size
            activeOrderRefId = refId
            activeBeneficiaryName = benName
            activeBankIndex = bankIdx
            activeBankAccount = PaymentBeneficiaryConfig.accountForOrder(bankIdx)
            chosenWallet = null
            pendingLockAfterWallet = false
            countdownSeconds = 300
            systemCheckActive = false
            receiptUri = null
            utrInput = ""
            activeHistoryOrderId = vm.createPendingOrder(
                order = order,
                orderRefId = refId,
                beneficiaryName = benName,
                bankIndex = bankIdx,
            )
            orderFlowStep = OrderFlowStep.CHOOSE_WALLET
        }
    }

    val addedProviders = remember(state.paymentTools) {
        state.paymentTools.map { it.provider }.toSet()
    }

    val reopenHistoryOrder: (PendingSettlement, Boolean) -> Unit = { item, targetLock ->
        if (state.paymentTools.isEmpty()) {
            activeModal = ActiveModal.WALLET_REQUIRED
        } else {
            val reconstructed = MarketOrder(
                id = item.createdAtMillis,
                level = item.orderLevel.ifBlank { "L1" },
                type = item.orderType.ifBlank { "BUY" },
                amount = item.amount,
                quantity = 1,
                reward = item.reward,
            )
            val benName = item.beneficiaryName.ifBlank { PaymentBeneficiaryConfig.beneficiaryNameForOrder(item.bankIndex) }
            activeHistoryOrderId = item.id
            activeFlowOrder = reconstructed
            activeOrderRefId = item.orderRefId
            activeBeneficiaryName = benName
            activeBankIndex = item.bankIndex
            activeBankAccount = PaymentBeneficiaryConfig.accountForOrder(item.bankIndex)
            val matchedWallet = PaymentWalletOption.entries.firstOrNull { opt ->
                opt.displayName.equals(item.walletProvider, ignoreCase = true) &&
                    addedProviders.any { added -> added.equals(opt.displayName, ignoreCase = true) }
            }
            chosenWallet = matchedWallet
            val remSec = ((item.unlockAtMillis - System.currentTimeMillis()) / 1000L).toInt()
            countdownSeconds = if (remSec > 0) remSec.coerceAtMost(300) else 300
            receiptUri = null
            utrInput = ""

            if (matchedWallet == null) {
                pendingLockAfterWallet = targetLock || item.stage == "LOCKED"
                systemCheckActive = false
                orderFlowStep = OrderFlowStep.CHOOSE_WALLET
            } else if (targetLock || item.stage == "LOCKED") {
                pendingLockAfterWallet = false
                systemCheckActive = true
                vm.updatePendingOrderStage(
                    orderId = item.id,
                    walletProvider = matchedWallet.displayName,
                    stage = "LOCKED",
                )
                orderFlowStep = OrderFlowStep.LOCKED_ORDER
            } else {
                pendingLockAfterWallet = false
                systemCheckActive = false
                orderFlowStep = OrderFlowStep.PAYMENT_TASK
            }
        }
    }

    val copyToClipboard: (String, String) -> Unit = { label, text ->
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
            scope.launch {
                snackbarHostState.showSnackbar("$label copied!")
            }
        } catch (_: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar("Could not copy $label")
            }
        }
    }

    val shareReferralCode: (String) -> Unit = { code ->
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Join UONO PAY with my referral code $code and get ₹51.00 welcome bonus! Level A earns 1.0% and Level B earns 0.5%.",
            )
        }
        try {
            context.startActivity(Intent.createChooser(sendIntent, "Share Referral Code"))
        } catch (_: Exception) {
            copyToClipboard("Referral code", code)
        }
    }

    val openTelegramSupport: () -> Unit = {
        val handle = context.getString(R.string.support_telegram_handle)
        val webUrl = context.getString(R.string.support_telegram_url)
        val username = handle.removePrefix("@")
        val tgDeepLink = Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$username")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webLink = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(tgDeepLink)
        } catch (_: Exception) {
            try {
                context.startActivity(webLink)
            } catch (_: Exception) {
                copyToClipboard("Support ID", handle)
                activeModal = ActiveModal.SUPPORT
            }
        }
    }

    val launchSelectedWalletWithDetails: (PaymentWalletOption, MarketOrder, String, String, BankAccountOption) -> Unit = { wallet, order, orderRefId, holderName, bank ->
        val details = buildString {
            appendLine("Name: $holderName")
            appendLine("Bank: ${bank.bankName}")
            appendLine("Account: ${bank.accountNumber}")
            appendLine("IFSC: ${bank.ifscCode}")
            append("Amount: ₹${formatNumber(order.amount, 2)}")
        }
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Payment Details", details))
        } catch (_: Exception) {
            // Non-fatal
        }

        // Standard NPCI UPI bank-account deep link (account@ifsc.ifsc.npci) to open payment screen directly
        val upiVpa = "${bank.accountNumber}@${bank.ifscCode}.ifsc.npci"
        val formattedAmount = String.format(java.util.Locale.US, "%.2f", order.amount)
        val upiUri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiVpa)
            .appendQueryParameter("pn", holderName)
            .appendQueryParameter("am", formattedAmount)
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", "Order $orderRefId")
            .build()

        val targetedUpiIntent = Intent(Intent.ACTION_VIEW, upiUri).apply {
            setPackage(wallet.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val pm = context.packageManager
        val openedDirect = try {
            if (targetedUpiIntent.resolveActivity(pm) != null) {
                context.startActivity(targetedUpiIntent)
                scope.launch {
                    snackbarHostState.showSnackbar("Opening ${wallet.displayName} payment screen • Details copied")
                }
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }

        if (!openedDirect) {
            val genericUpiIntent = Intent(Intent.ACTION_VIEW, upiUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedChooser = try {
                if (genericUpiIntent.resolveActivity(pm) != null) {
                    val chooser = Intent.createChooser(genericUpiIntent, "Pay ₹$formattedAmount via UPI").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    scope.launch {
                        snackbarHostState.showSnackbar("Select UPI app to pay • Full ${bank.bankName} details copied")
                    }
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }

            if (!openedChooser) {
                try {
                    val launchIntent = pm.getLaunchIntentForPackage(wallet.packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                        scope.launch {
                            snackbarHostState.showSnackbar("Full ${bank.bankName} details copied • Paste in ${wallet.displayName} Bank Transfer")
                        }
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Full ${bank.bankName} details copied! (${wallet.displayName} not installed)")
                        }
                    }
                } catch (_: Exception) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Full ${bank.bankName} details copied to clipboard")
                    }
                }
            }
        }
    }

    LaunchedEffect(orderFlowStep, activeFlowOrder?.id) {
        if (orderFlowStep == OrderFlowStep.PAYMENT_TASK || orderFlowStep == OrderFlowStep.LOCKED_ORDER) {
            while (countdownSeconds > 0) {
                delay(1000L)
                countdownSeconds -= 1
            }
        }
    }

    val activeTaskCount = remember(state.tasks) {
        state.tasks.count { !it.isClaimed }
    }

    val nextSettlementSeconds = remember(state.pendingSettlements, state.nowMillis) {
        val next = state.pendingSettlements.firstOrNull() ?: return@remember 0
        ((next.unlockAtMillis - state.nowMillis) / 1000L).toInt().coerceAtLeast(0)
    }

    val inFullScreenFlow = showTeamScreen || addWalletStep != AddWalletStep.NONE || orderFlowStep != OrderFlowStep.NONE

    LaunchedEffect(state.isLoaded, state.currentTab, inFullScreenFlow) {
        val useDarkIcons = when {
            !state.isLoaded -> true
            inFullScreenFlow -> true
            state.currentTab == AppTab.MARKET -> false
            else -> true
        }
        onStatusBarDarkIcons(useDarkIcons)
    }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(state.errorMessage) {
        val err = state.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            vm.clearGlobalError()
        }
    }

    if (!state.isLoaded) {
        val errText = state.loadError
        var showSlowOptions by remember { mutableStateOf(false) }
        LaunchedEffect(errText) {
            if (errText == null) {
                delay(5000L)
                showSlowOptions = true
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScreenBgTopMint)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.widthIn(max = 420.dp),
            ) {
                if (errText != null) {
                    Text(
                        text = "Could Not Open Home",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldPrimary,
                    )
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { vm.retryLoad() },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onSignOut) {
                        Text("Back to Login")
                    }
                } else {
                    CircularProgressIndicator(color = EmeraldPrimary)
                    Text(
                        text = "Opening your UONO PAY Home...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldPrimary,
                    )
                    if (showSlowOptions) {
                        Text(
                            text = "Taking longer than usual. Check your internet connection or database rules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = { vm.retryLoad() }) {
                            Text("Retry Connection")
                        }
                        TextButton(onClick = onSignOut) {
                            Text("Back to Login")
                        }
                    }
                }
            }
        }
        return
    }

    when {
        showTeamScreen -> BackHandler { showTeamScreen = false }
        addWalletStep == AddWalletStep.NAME_UPI -> BackHandler { addWalletStep = AddWalletStep.MOBILE_NUMBER }
        addWalletStep == AddWalletStep.MOBILE_NUMBER -> BackHandler { addWalletStep = AddWalletStep.WALLET_PIN }
        addWalletStep == AddWalletStep.WALLET_PIN -> BackHandler { addWalletStep = AddWalletStep.CHOOSE_PROVIDER }
        addWalletStep == AddWalletStep.CHOOSE_PROVIDER -> BackHandler { resetAddWalletFlow() }
        orderFlowStep == OrderFlowStep.LOCKED_ORDER -> BackHandler { orderFlowStep = OrderFlowStep.PAYMENT_TASK }
        orderFlowStep == OrderFlowStep.PAYMENT_TASK -> BackHandler { orderFlowStep = OrderFlowStep.CHOOSE_WALLET }
        orderFlowStep == OrderFlowStep.CHOOSE_WALLET -> BackHandler { resetOrderFlow() }
        state.currentTab != AppTab.HOME -> BackHandler { vm.selectTab(AppTab.HOME) }
    }

    val topBarBg: Color = when {
        inFullScreenFlow -> ScreenBgTopMint
        state.currentTab == AppTab.MARKET -> EmeraldPrimary
        else -> ScreenBgTopMint
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = NeutralBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!inFullScreenFlow) {
                PulsePayBottomBar(
                    selectedTab = state.currentTab,
                    onSelectTab = vm::selectTab,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(topBarBg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .background(NeutralBg),
            ) {
                when {
                    showTeamScreen -> TeamScreen(
                        userCode = state.profile.userCode,
                        members = state.teamMembers,
                        onCopyCode = { code -> copyToClipboard("Referral code", code) },
                        onShareCode = shareReferralCode,
                        onBack = { showTeamScreen = false },
                    )

                    addWalletStep != AddWalletStep.NONE -> {
                        AnimatedContent(
                            targetState = addWalletStep,
                            transitionSpec = {
                                (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(200)))
                                    .togetherWith(slideOutHorizontally(tween(190)) { -it / 6 } + fadeOut(tween(160)))
                            },
                            label = "add_wallet_step_transition",
                        ) { wStep ->
                            val selectedProvider = newWalletProvider ?: PaymentWalletOption.PHONEPE
                            when (wStep) {
                                AddWalletStep.CHOOSE_PROVIDER -> ChooseAddWalletProviderScreen(
                                    selectedProvider = newWalletProvider,
                                    onSelectProvider = { newWalletProvider = it },
                                    onBack = resetAddWalletFlow,
                                    onConfirm = {
                                        if (newWalletProvider != null) {
                                            vm.clearPinGateError()
                                            addWalletStep = AddWalletStep.WALLET_PIN
                                        }
                                    },
                                )

                                AddWalletStep.WALLET_PIN -> WalletPinGateScreen(
                                    provider = selectedProvider,
                                    isPinAlreadySet = state.profile.securityPinSet,
                                    errorMessage = state.pinGateError,
                                    onBack = { addWalletStep = AddWalletStep.CHOOSE_PROVIDER },
                                    onSetPin = { pin ->
                                        vm.setWalletPinAndContinue(pin) {
                                            addWalletStep = AddWalletStep.MOBILE_NUMBER
                                        }
                                    },
                                    onVerifyPin = { pin ->
                                        vm.verifyWalletPinAndContinue(pin) {
                                            addWalletStep = AddWalletStep.MOBILE_NUMBER
                                        }
                                    },
                                    onResetPinWithPassword = { password, newPin, onSuccess, onError ->
                                        vm.resetSecurityPinWithPassword(password, newPin, onSuccess, onError)
                                    },
                                    onClearError = vm::clearPinGateError,
                                )

                                AddWalletStep.MOBILE_NUMBER -> WalletMobileNumberScreen(
                                    provider = selectedProvider,
                                    mobileNumber = newWalletMobile,
                                    onMobileChange = { newWalletMobile = it },
                                    onBack = { addWalletStep = AddWalletStep.WALLET_PIN },
                                    onNext = { addWalletStep = AddWalletStep.NAME_UPI },
                                )

                                AddWalletStep.NAME_UPI -> WalletNameUpiScreen(
                                    provider = selectedProvider,
                                    mobileNumber = newWalletMobile,
                                    holderName = newWalletName,
                                    upiHandle = newWalletUpi,
                                    onNameChange = { newWalletName = it },
                                    onUpiChange = { newWalletUpi = it },
                                    onBack = { addWalletStep = AddWalletStep.MOBILE_NUMBER },
                                    onConfirm = {
                                        vm.addPaymentTool(
                                            provider = selectedProvider.displayName,
                                            mobileNumber = newWalletMobile,
                                            holderName = newWalletName,
                                            upiHandle = newWalletUpi,
                                        )
                                        resetAddWalletFlow()
                                        vm.selectTab(AppTab.PAYMENT)
                                    },
                                )

                                AddWalletStep.NONE -> Unit
                            }
                        }
                    }

                    orderFlowStep != OrderFlowStep.NONE && activeFlowOrder != null -> {
                        val currentOrder = activeFlowOrder
                        if (currentOrder != null) {
                        AnimatedContent(
                            targetState = orderFlowStep,
                            transitionSpec = {
                                (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(200)))
                                    .togetherWith(slideOutHorizontally(tween(190)) { -it / 6 } + fadeOut(tween(160)))
                            },
                            label = "order_flow_transition",
                        ) { step ->
                            when (step) {
                                OrderFlowStep.CHOOSE_WALLET -> ChooseWalletScreen(
                                    selectedWallet = chosenWallet,
                                    addedProviders = addedProviders,
                                    onSelectWallet = { chosenWallet = it },
                                    onBack = resetOrderFlow,
                                    onConfirm = {
                                        val picked = chosenWallet
                                        if (picked != null) {
                                            val goLocked = pendingLockAfterWallet
                                            pendingLockAfterWallet = false
                                            vm.updatePendingOrderStage(
                                                orderId = activeHistoryOrderId,
                                                walletProvider = picked.displayName,
                                                stage = if (goLocked) "LOCKED" else "PENDING",
                                            )
                                            if (goLocked) {
                                                systemCheckActive = true
                                                orderFlowStep = OrderFlowStep.LOCKED_ORDER
                                            } else {
                                                orderFlowStep = OrderFlowStep.PAYMENT_TASK
                                            }
                                        }
                                    },
                                )

                                OrderFlowStep.PAYMENT_TASK -> PaymentTasksScreen(
                                    order = currentOrder,
                                    orderReferenceId = activeOrderRefId,
                                    beneficiaryName = activeBeneficiaryName,
                                    bankAccount = activeBankAccount,
                                    wallet = chosenWallet ?: PaymentWalletOption.PHONEPE,
                                    countdownSeconds = countdownSeconds,
                                    systemCheckActive = systemCheckActive,
                                    onBack = { orderFlowStep = OrderFlowStep.CHOOSE_WALLET },
                                    onGoToPayment = {
                                        launchSelectedWalletWithDetails(
                                            chosenWallet ?: PaymentWalletOption.PHONEPE,
                                            currentOrder,
                                            activeOrderRefId,
                                            activeBeneficiaryName,
                                            activeBankAccount,
                                        )
                                    },
                                    onAfterPaymentClick = {
                                        systemCheckActive = true
                                        vm.updatePendingOrderStage(
                                            orderId = activeHistoryOrderId,
                                            walletProvider = (chosenWallet ?: PaymentWalletOption.PHONEPE).displayName,
                                            stage = "LOCKED",
                                        )
                                        orderFlowStep = OrderFlowStep.LOCKED_ORDER
                                    },
                                    onCancelOrder = {
                                        vm.cancelOrderToHistory(
                                            order = currentOrder,
                                            orderRefId = activeOrderRefId,
                                            beneficiaryName = activeBeneficiaryName,
                                            walletProvider = (chosenWallet ?: PaymentWalletOption.PHONEPE).displayName,
                                            existingOrderId = activeHistoryOrderId,
                                            bankIndex = activeBankIndex,
                                        )
                                        resetOrderFlow()
                                    },
                                    onLockOrder = {
                                        vm.updatePendingOrderStage(
                                            orderId = activeHistoryOrderId,
                                            walletProvider = (chosenWallet ?: PaymentWalletOption.PHONEPE).displayName,
                                            stage = "LOCKED",
                                        )
                                        orderFlowStep = OrderFlowStep.LOCKED_ORDER
                                    },
                                    onCopyField = { label, value ->
                                        copyToClipboard(label, value)
                                    },
                                )

                                OrderFlowStep.LOCKED_ORDER -> LockedOrderScreen(
                                    order = currentOrder,
                                    orderReferenceId = activeOrderRefId,
                                    beneficiaryName = activeBeneficiaryName,
                                    bankAccount = activeBankAccount,
                                    wallet = chosenWallet ?: PaymentWalletOption.PHONEPE,
                                    countdownSeconds = countdownSeconds,
                                    receiptUri = receiptUri,
                                    utrNumber = utrInput,
                                    onBack = { orderFlowStep = OrderFlowStep.PAYMENT_TASK },
                                    onReceiptPicked = { receiptUri = it },
                                    onUtrChange = { utrInput = it },
                                    onSubmit = {
                                        vm.submitOrderWith2MinCredit(
                                            order = currentOrder,
                                            orderRefId = activeOrderRefId,
                                            beneficiaryName = activeBeneficiaryName,
                                            walletProvider = (chosenWallet ?: PaymentWalletOption.PHONEPE).displayName,
                                            utrNumber = utrInput,
                                            existingOrderId = activeHistoryOrderId,
                                            bankIndex = activeBankIndex,
                                        )
                                        resetOrderFlow()
                                    },
                                    onCancelOrder = {
                                        vm.cancelOrderToHistory(
                                            order = currentOrder,
                                            orderRefId = activeOrderRefId,
                                            beneficiaryName = activeBeneficiaryName,
                                            walletProvider = (chosenWallet ?: PaymentWalletOption.PHONEPE).displayName,
                                            existingOrderId = activeHistoryOrderId,
                                            bankIndex = activeBankIndex,
                                        )
                                        resetOrderFlow()
                                    },
                                    onCopyField = { label, value ->
                                        copyToClipboard(label, value)
                                    },
                                )

                                OrderFlowStep.NONE -> Unit
                            }
                        }
                        }
                    }

                    else -> {
                        Crossfade(
                            targetState = state.currentTab,
                            animationSpec = tween(220),
                            label = "tab_crossfade",
                        ) { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    profile = state.profile,
                                    activeTaskCount = activeTaskCount,
                                    onCopyId = { id -> copyToClipboard("User ID", id) },
                                    onNotificationsClick = { activeModal = ActiveModal.MESSAGES },
                                    onBalanceDetailClick = { activeModal = ActiveModal.LEDGER },
                                    onDepositClick = { activeModal = ActiveModal.DEPOSIT },
                                    onWithdrawClick = { activeModal = ActiveModal.WITHDRAW },
                                    onUsdtClick = { activeModal = ActiveModal.USDT },
                                    onTasksClick = { activeModal = ActiveModal.TASKS },
                                    onTeamClick = { showTeamScreen = true },
                                    onOrderClick = vm::openOrderHistory,
                                    onSupportClick = openTelegramSupport,
                                )

                                AppTab.PAYMENT -> PaymentToolScreen(
                                    tools = state.paymentTools,
                                    checkingIds = state.checkingToolIds,
                                    onAddClick = startAddWalletFlow,
                                    onRiskCheck = vm::runRiskCheck,
                                    onDeleteTool = vm::deletePaymentTool,
                                    onSupportClick = openTelegramSupport,
                                )

                                AppTab.MARKET -> MarketScreen(
                                    orders = state.marketOrders,
                                    selectedLevel = state.selectedMarketLevel,
                                    selectedType = state.selectedOrderType,
                                    selectedSort = state.selectedSort,
                                    searchQuery = state.marketSearchQuery,
                                    isRefreshing = state.isRefreshingMarket,
                                    orderHistory = state.orderHistory,
                                    nowMillis = state.nowMillis,
                                    pendingCount = state.pendingSettlements.size,
                                    nextSettlementSeconds = nextSettlementSeconds,
                                    onSelectLevel = vm::selectMarketLevel,
                                    onSelectType = vm::selectOrderType,
                                    onSelectSort = vm::selectOrderSort,
                                    onSearchChange = vm::updateMarketSearch,
                                    onRefresh = vm::refreshMarket,
                                    onClaimOrder = openOrderFlow,
                                    onOpenHistoryOrder = { item -> reopenHistoryOrder(item, false) },
                                    onLockHistoryOrder = { item -> reopenHistoryOrder(item, true) },
                                    onCancelHistoryOrder = { item ->
                                        vm.cancelOrderToHistory(
                                            order = MarketOrder(
                                                id = item.createdAtMillis,
                                                level = item.orderLevel,
                                                type = item.orderType,
                                                amount = item.amount,
                                                quantity = 1,
                                                reward = item.reward,
                                            ),
                                            orderRefId = item.orderRefId,
                                            beneficiaryName = item.beneficiaryName,
                                            walletProvider = item.walletProvider,
                                            existingOrderId = item.id,
                                            bankIndex = item.bankIndex,
                                        )
                                    },
                                    onSupportClick = openTelegramSupport,
                                )

                                AppTab.STATISTICS -> StatisticsScreen(
                                    profile = state.profile,
                                    onRefreshRate = vm::refreshUsdtRate,
                                    onToggleSelling = vm::toggleSellingActive,
                                    onSupportClick = openTelegramSupport,
                                )

                                AppTab.MY -> MyAssetScreen(
                                    profile = state.profile,
                                    onWalletClick = { activeModal = ActiveModal.LEDGER },
                                    onIntegralClick = { activeModal = ActiveModal.INTEGRAL },
                                    onServiceClick = openTelegramSupport,
                                    onMessageClick = { activeModal = ActiveModal.MESSAGES },
                                    onPinClick = { activeModal = ActiveModal.PIN },
                                    onTutorialClick = { activeModal = ActiveModal.TUTORIAL },
                                    onLogoutClick = { activeModal = ActiveModal.LOGOUT },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (activeModal) {
        ActiveModal.NONE -> Unit
        ActiveModal.DEPOSIT -> DepositWithdrawDialog(
            isDeposit = true,
            availableBalance = state.profile.balance,
            onDismiss = { activeModal = ActiveModal.NONE },
            onConfirm = vm::performDeposit,
        )
        ActiveModal.WITHDRAW -> DepositWithdrawDialog(
            isDeposit = false,
            availableBalance = state.profile.balance,
            onDismiss = { activeModal = ActiveModal.NONE },
            onConfirm = vm::performWithdraw,
        )
        ActiveModal.LEDGER -> BalanceLedgerSheet(
            balance = state.profile.balance,
            transactions = state.transactions,
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.TASKS -> TasksSheet(
            tasks = state.tasks,
            onClaim = vm::claimTask,
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.USDT -> UsdtConverterSheet(
            rate = state.profile.usdtRate,
            onRefreshRate = vm::refreshUsdtRate,
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.WALLET_REQUIRED -> AlertDialog(
            onDismissRequest = { activeModal = ActiveModal.NONE },
            title = { Text("Add Wallet First", fontWeight = FontWeight.Bold) },
            text = {
                Text("Please add at least 1 wallet (PhonePe, MobiKwik, Paytm, Navi, Google Pay, or Paytm Business — max ${PulsePayRepository.MAX_WALLETS}) before taking an order.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeModal = ActiveModal.NONE
                        startAddWalletFlow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                ) {
                    Text("Add Wallet")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeModal = ActiveModal.NONE }) { Text("Cancel") }
            },
        )
        ActiveModal.INTEGRAL -> IntegralDialog(
            points = state.profile.integralPoints,
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.MESSAGES -> MessagesDialog(
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.PIN -> PinSetupDialog(
            isAlreadySet = state.profile.securityPinSet,
            onSave = vm::setSecurityPin,
            onChangeWithOldPin = { oldPin, newPin, onSuccess, onError ->
                vm.changeSecurityPinWithOldPin(oldPin, newPin, onSuccess, onError)
            },
            onResetWithPassword = { password, newPin, onSuccess, onError ->
                vm.resetSecurityPinWithPassword(password, newPin, onSuccess, onError)
            },
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.SUPPORT -> SupportTutorialDialog(
            isTutorial = false,
            onOpenSupportLink = {
                val url = context.getString(R.string.support_telegram_url)
                val handle = context.getString(R.string.support_telegram_handle)
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    copyToClipboard("Support ID", handle)
                }
            },
            onCopySupportHandle = {
                copyToClipboard("Support ID", context.getString(R.string.support_telegram_handle))
            },
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.TUTORIAL -> SupportTutorialDialog(
            isTutorial = true,
            onDismiss = { activeModal = ActiveModal.NONE },
        )
        ActiveModal.LOGOUT -> AlertDialog(
            onDismissRequest = { activeModal = ActiveModal.NONE },
            title = { Text("Logout?", fontWeight = FontWeight.Bold) },
            text = {
                Text("You can log back in anytime with your mobile number and password.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeModal = ActiveModal.NONE
                        showTeamScreen = false
                        resetOrderFlow()
                        resetAddWalletFlow()
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeModal = ActiveModal.NONE }) { Text("Cancel") }
            },
        )
    }
}
