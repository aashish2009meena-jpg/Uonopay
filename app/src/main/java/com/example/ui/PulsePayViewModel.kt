package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyTask
import com.example.data.MarketOrder
import com.example.data.PaymentTool
import com.example.data.PendingSettlement
import com.example.data.PulsePayRepository
import com.example.data.TeamMember
import com.example.data.WalletProfile
import com.example.data.WalletTransaction
import com.google.firebase.database.DatabaseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppTab {
    HOME,
    PAYMENT,
    MARKET,
    STATISTICS,
    MY,
}

enum class OrderSort(val label: String) {
    RECOMMENDED("Recommended"),
    LOW_TO_HIGH("From low to high"),
    HIGH_TO_LOW("From high to low"),
    HIGHEST_REWARD("Highest reward"),
}

data class PulsePayUiState(
    val profile: WalletProfile = WalletProfile(
        username = "Member",
        userCode = "",
        balance = PulsePayRepository.WELCOME_BONUS_AMOUNT,
        welcomeBonusClaimed = true,
        commissionRatePercent = PulsePayRepository.COMMISSION_RATE_PERCENT,
    ),
    val paymentTools: List<PaymentTool> = emptyList(),
    val marketOrders: List<MarketOrder> = emptyList(),
    val transactions: List<WalletTransaction> = emptyList(),
    val tasks: List<DailyTask> = emptyList(),
    val pendingSettlements: List<PendingSettlement> = emptyList(),
    val orderHistory: List<PendingSettlement> = emptyList(),
    val teamMembers: List<TeamMember> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis(),
    val currentTab: AppTab = AppTab.HOME,
    val selectedMarketLevel: String = "L1",
    val selectedOrderType: String = "BUY", // "BUY" or "HISTORY"
    val selectedSort: OrderSort = OrderSort.RECOMMENDED,
    val marketSearchQuery: String = "",
    val isRefreshingMarket: Boolean = false,
    val checkingToolIds: Set<String> = emptySet(),
    val onboardingError: String? = null,
    val isSubmittingOnboarding: Boolean = false,
    val pinGateError: String? = null,
    val errorMessage: String? = null,
    val loadError: String? = null,
    val isLoaded: Boolean = false,
)

class PulsePayViewModel(
    private val repository: PulsePayRepository,
    private val currentUserId: String,
    private val initialMobileHint: String = "",
    private val initialReferralCode: String = "",
) : ViewModel() {

    private val currentTab = MutableStateFlow(AppTab.HOME)
    private val selectedMarketLevel = MutableStateFlow("L1")
    private val selectedOrderType = MutableStateFlow("BUY")
    private val selectedSort = MutableStateFlow(OrderSort.RECOMMENDED)
    private val marketSearchQuery = MutableStateFlow("")
    private val isRefreshingMarket = MutableStateFlow(false)
    private val checkingToolIds = MutableStateFlow<Set<String>>(emptySet())
    private val onboardingError = MutableStateFlow<String?>(null)
    private val isSubmittingOnboarding = MutableStateFlow(false)
    private val pinGateError = MutableStateFlow<String?>(null)
    private val globalError = MutableStateFlow<String?>(null)
    private val loadErrorState = MutableStateFlow<String?>(null)
    private val provisionedProfile = MutableStateFlow<WalletProfile?>(null)
    private val streamEpoch = MutableStateFlow(0)
    private val nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val marketOrders = MutableStateFlow(repository.generateShuffledMarketOrders())
    private val settlingInFlight = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    val uiState: StateFlow<PulsePayUiState>

    init {
        @OptIn(ExperimentalCoroutinesApi::class)
        val profileFlow = streamEpoch.flatMapLatest {
            repository.observeProfile(currentUserId)
                .catch { error ->
                    handleStreamError("profile", error)
                    loadErrorState.value = friendlyDatabaseError(error)
                    emit(null)
                }
        }.onStart { emit(null) }

        @OptIn(ExperimentalCoroutinesApi::class)
        val walletsFlow = streamEpoch.flatMapLatest {
            repository.observePaymentTools(currentUserId)
                .catch { error -> handleStreamError("wallets", error); emit(emptyList()) }
        }.onStart { emit(emptyList()) }

        @OptIn(ExperimentalCoroutinesApi::class)
        val ordersHistoryFlow = streamEpoch.flatMapLatest {
            repository.observeOrderHistory(currentUserId)
                .catch { error -> handleStreamError("orders", error); emit(emptyList()) }
        }.onStart { emit(emptyList()) }

        @OptIn(ExperimentalCoroutinesApi::class)
        val txFlow = streamEpoch.flatMapLatest {
            repository.observeTransactions(currentUserId)
                .catch { error -> handleStreamError("transactions", error); emit(emptyList()) }
        }.onStart { emit(emptyList()) }

        @OptIn(ExperimentalCoroutinesApi::class)
        val tasksFlow = streamEpoch.flatMapLatest {
            repository.observeTasks(currentUserId)
                .catch { error -> handleStreamError("tasks", error); emit(emptyList()) }
        }.onStart { emit(emptyList()) }

        @OptIn(ExperimentalCoroutinesApi::class)
        val teamFlow = streamEpoch.flatMapLatest {
            repository.observeTeamMembers(currentUserId)
                .catch { error -> handleStreamError("teamMembers", error); emit(emptyList()) }
        }.onStart { emit(emptyList()) }

        val effectiveProfileFlow = combine(profileFlow, provisionedProfile) { live, fallback ->
            live ?: fallback
        }

        val dataFlow = combine(
            effectiveProfileFlow,
            walletsFlow,
            marketOrders,
            txFlow,
            tasksFlow,
        ) { profile, tools, orders, txs, tasks ->
            DataSnapshot(profile, tools, orders, txs, tasks)
        }

        val navFlow = combine(
            currentTab,
            selectedMarketLevel,
            selectedOrderType,
            selectedSort,
            marketSearchQuery,
        ) { tab, level, orderType, sort, query ->
            NavSnapshot(tab, level, orderType, sort, query)
        }

        val statusFlow = combine(
            isRefreshingMarket,
            checkingToolIds,
            onboardingError,
            isSubmittingOnboarding,
            pinGateError,
        ) { refreshing, checking, oErr, oSubmitting, pErr ->
            StatusSnapshot(refreshing, checking, oErr, oSubmitting, pErr)
        }

        val historyAndTeamFlow = combine(
            ordersHistoryFlow,
            teamFlow,
            nowMillis,
            globalError,
            loadErrorState,
        ) { history, team, now, gErr, lErr ->
            HistorySnapshot(
                pending = history.filter { it.status == "SETTLING" && !it.isCredited && it.utrNumber.isNotBlank() },
                history = history,
                team = team,
                now = now,
                globalError = gErr,
                loadError = lErr,
            )
        }

        // Initialize uiState BEFORE launching any coroutine on Dispatchers.Main.immediate
        // so reading uiState.value inside init coroutines can never throw NullPointerException.
        uiState = combine(
            dataFlow,
            navFlow,
            statusFlow,
            historyAndTeamFlow,
        ) { data, nav, status, ht ->
            PulsePayUiState(
                profile = data.profile ?: PulsePayUiState().profile,
                paymentTools = data.tools,
                marketOrders = data.orders,
                transactions = data.txs,
                tasks = data.tasks,
                pendingSettlements = ht.pending,
                orderHistory = ht.history,
                teamMembers = ht.team,
                nowMillis = ht.now,
                currentTab = nav.tab,
                selectedMarketLevel = nav.level,
                selectedOrderType = nav.orderType,
                selectedSort = nav.sort,
                marketSearchQuery = nav.query,
                isRefreshingMarket = status.refreshing,
                checkingToolIds = status.checking,
                onboardingError = status.onboardingError,
                isSubmittingOnboarding = status.onboardingSubmitting,
                pinGateError = status.pinGateError,
                errorMessage = ht.globalError,
                loadError = if (data.profile == null) ht.loadError else null,
                isLoaded = data.profile != null,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PulsePayUiState(),
        )

        provisionAccount()

        // Real-time 1-second ticker that auto-credits due orders after 2 minutes
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                nowMillis.value = now
                val snapshot = uiState.value
                val due = snapshot.orderHistory.filter {
                    it.status == "SETTLING" &&
                        !it.isCredited &&
                        it.utrNumber.isNotBlank() &&
                        it.id.isNotBlank() &&
                        it.unlockAtMillis <= now &&
                        !settlingInFlight.contains(it.id)
                }
                if (due.isNotEmpty() && snapshot.isLoaded) {
                    settlingInFlight.addAll(due.map { it.id })
                    repository.processDueSettlements(currentUserId, snapshot.profile, due)
                        .onSuccess { credited ->
                            credited.forEach { s ->
                                val total = s.amount + s.reward
                                _toastMessage.emit(
                                    "${s.orderLevel} credited: ₹${formatAmount(s.amount)} + ₹${formatAmount(s.reward)} (₹${formatAmount(total)} total)"
                                )
                            }
                        }
                        .onFailure { err ->
                            Log.w(TAG, "Settlement failed", err)
                            settlingInFlight.removeAll(due.map { it.id }.toSet())
                        }
                }
            }
        }
    }

    fun retryLoad() {
        loadErrorState.value = null
        streamEpoch.value += 1
        provisionAccount()
    }

    private fun provisionAccount() {
        viewModelScope.launch {
            loadErrorState.value = null
            try {
                val res = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                    repository.ensureUserProvisioned(
                        userId = currentUserId,
                        mobileHint = initialMobileHint,
                        referralCodeInput = initialReferralCode,
                    )
                }
                if (res == null) {
                    loadErrorState.value =
                        "Firebase Realtime Database did not respond within 15s. Check your internet connection and verify Realtime Database is created in Firebase Console (yonopay-dc756)."
                    return@launch
                }
                res.onSuccess { profile ->
                    provisionedProfile.value = profile
                    loadErrorState.value = null
                }.onFailure { err ->
                    Log.w(TAG, "Provisioning failed", err)
                    val friendly = friendlyDatabaseError(err)
                    loadErrorState.value = friendly
                    globalError.value = friendly
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Provisioning exception", e)
                loadErrorState.value = friendlyDatabaseError(e)
            }
        }
    }

    private fun friendlyDatabaseError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("Permission denied", ignoreCase = true) ->
                "Firebase Realtime Database permission denied. Paste database.rules.json into Firebase Console → Realtime Database → Rules."
            msg.contains("FirebaseDatabase", ignoreCase = true) || msg.contains("database", ignoreCase = true) ->
                "Database connection failed: $msg"
            msg.isNotBlank() -> msg
            else -> "Failed to load your UONO PAY account. Please retry."
        }
    }

    private fun handleStreamError(stream: String, error: Throwable) {
        val dbError = generateSequence(error) { it.cause }
            .filterIsInstance<DatabaseException>()
            .firstOrNull()
        if (dbError == null && error is CancellationException) throw error
        val rootError = dbError ?: error
        Log.w(TAG, "Stream error on $stream", rootError)
        globalError.value = rootError.message ?: "Unable to sync $stream"
    }

    fun clearOnboardingError() {
        onboardingError.value = null
    }

    fun clearPinGateError() {
        pinGateError.value = null
    }

    fun clearGlobalError() {
        globalError.value = null
    }

    fun completeOnboarding(phone: String, referralCode: String) {
        val profile = uiState.value.profile
        if (!uiState.value.isLoaded || isSubmittingOnboarding.value) return
        viewModelScope.launch {
            isSubmittingOnboarding.value = true
            onboardingError.value = null
            repository.completeOnboarding(currentUserId, profile, phone, referralCode)
                .onSuccess {
                    currentTab.value = AppTab.HOME
                    _toastMessage.emit("Welcome ${profile.username}! ₹51.00 bonus credited.")
                }
                .onFailure { err ->
                    onboardingError.value = err.message ?: "Could not save profile"
                }
            isSubmittingOnboarding.value = false
        }
    }

    fun selectTab(tab: AppTab) {
        currentTab.value = tab
    }

    fun openOrderHistory() {
        selectedOrderType.value = "HISTORY"
        currentTab.value = AppTab.MARKET
    }

    fun selectMarketLevel(level: String) {
        selectedMarketLevel.value = level
    }

    fun selectOrderType(type: String) {
        selectedOrderType.value = type
    }

    fun selectOrderSort(sort: OrderSort) {
        selectedSort.value = sort
    }

    fun updateMarketSearch(query: String) {
        marketSearchQuery.value = query
    }

    fun performDeposit(amount: Double, source: String) {
        val profile = uiState.value.profile
        viewModelScope.launch {
            repository.recordDeposit(currentUserId, profile, amount, source)
                .onSuccess { _toastMessage.emit("Deposit of ₹${formatAmount(amount)} added") }
                .onFailure { _toastMessage.emit(it.message ?: "Deposit failed") }
        }
    }

    fun performWithdraw(amount: Double, destination: String) {
        val profile = uiState.value.profile
        viewModelScope.launch {
            repository.recordWithdraw(currentUserId, profile, amount, destination)
                .onSuccess { _toastMessage.emit("Withdrawal of ₹${formatAmount(amount)} recorded") }
                .onFailure { _toastMessage.emit(it.message ?: "Insufficient balance") }
        }
    }

    fun setWalletPinAndContinue(pin: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            pinGateError.value = null
            repository.setSecurityPin(currentUserId, pin)
                .onSuccess {
                    _toastMessage.emit("Wallet PIN set successfully")
                    onSuccess()
                }
                .onFailure { pinGateError.value = it.message ?: "Could not save PIN" }
        }
    }

    fun verifyWalletPinAndContinue(pin: String, onSuccess: () -> Unit) {
        val profile = uiState.value.profile
        pinGateError.value = null
        if (repository.verifySecurityPin(profile, pin)) {
            viewModelScope.launch {
                repository.syncPinRecoveryIfAvailable(currentUserId, pin)
            }
            onSuccess()
        } else {
            pinGateError.value = "Incorrect Wallet PIN. Please try again."
        }
    }

    fun addPaymentTool(
        provider: String,
        mobileNumber: String,
        holderName: String,
        upiHandle: String,
    ) {
        val count = uiState.value.paymentTools.size
        viewModelScope.launch {
            repository.addPaymentTool(
                userId = currentUserId,
                provider = provider,
                mobileNumber = mobileNumber,
                holderName = holderName,
                handle = upiHandle,
                currentCount = count,
            ).onSuccess {
                advanceTaskByTitle("Add First Wallet")
                _toastMessage.emit("$provider wallet added (${count + 1}/${PulsePayRepository.MAX_WALLETS})")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "Could not add wallet")
            }
        }
    }

    fun runRiskCheck(tool: PaymentTool) {
        if (checkingToolIds.value.contains(tool.id)) return
        viewModelScope.launch {
            checkingToolIds.value = checkingToolIds.value + tool.id
            repository.updateToolStatus(currentUserId, tool.id, "CHECKING")
            delay(1000L)
            val passed = tool.status != "ACTIVE" || Random.nextBoolean()
            val nextStatus = if (passed) "ACTIVE" else "FAILED"
            repository.updateToolStatus(currentUserId, tool.id, nextStatus)
            checkingToolIds.value = checkingToolIds.value - tool.id

            if (nextStatus == "ACTIVE") {
                advanceTaskByTitle("Verify Payment Tool")
                _toastMessage.emit("${tool.provider} risk check passed")
            } else {
                _toastMessage.emit("${tool.provider} flagged for retry")
            }
        }
    }

    fun deletePaymentTool(tool: PaymentTool) {
        viewModelScope.launch {
            repository.deleteTool(currentUserId, tool.id)
                .onSuccess { _toastMessage.emit("${tool.provider} wallet removed") }
                .onFailure { _toastMessage.emit(it.message ?: "Failed to remove wallet") }
        }
    }

    fun createPendingOrder(
        order: MarketOrder,
        orderRefId: String,
        beneficiaryName: String,
        bankIndex: Int,
    ): String {
        val profile = uiState.value.profile
        val orderId = repository.newOrderKey(currentUserId)
        viewModelScope.launch {
            repository.createPendingOrder(
                userId = currentUserId,
                orderId = orderId,
                profile = profile,
                order = order,
                orderRefId = orderRefId,
                beneficiaryName = beneficiaryName,
                bankIndex = bankIndex,
            ).onFailure { err ->
                Log.w(TAG, "Could not create pending order", err)
            }
        }
        return orderId
    }

    fun updatePendingOrderStage(
        orderId: String,
        walletProvider: String? = null,
        stage: String? = null,
    ) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            repository.updateOrderStage(
                userId = currentUserId,
                orderId = orderId,
                walletProvider = walletProvider,
                stage = stage,
            )
        }
    }

    fun submitOrderWith2MinCredit(
        order: MarketOrder,
        orderRefId: String,
        beneficiaryName: String,
        walletProvider: String,
        utrNumber: String,
        existingOrderId: String = "",
        bankIndex: Int = 0,
    ) {
        val profile = uiState.value.profile
        viewModelScope.launch {
            marketOrders.value = marketOrders.value.map {
                if (it.id == order.id) it.copy(quantity = (it.quantity - 1).coerceAtLeast(0), isClaimed = true) else it
            }
            repository.submitOrderForSettlement(
                userId = currentUserId,
                profile = profile,
                order = order,
                orderRefId = orderRefId,
                beneficiaryName = beneficiaryName,
                walletProvider = walletProvider,
                utrNumber = utrNumber,
                existingOrderId = existingOrderId,
                bankIndex = bankIndex,
            ).onSuccess {
                advanceTaskByTitle("Receive RP Order")
                _toastMessage.emit(
                    "Submitted! ₹${formatAmount(order.amount)} + ₹${formatAmount(order.reward)} will credit in 2 min."
                )
            }.onFailure {
                _toastMessage.emit(it.message ?: "Could not submit order")
            }
        }
    }

    fun cancelOrderToHistory(
        order: MarketOrder,
        orderRefId: String,
        beneficiaryName: String,
        walletProvider: String,
        existingOrderId: String = "",
        bankIndex: Int = 0,
    ) {
        val profile = uiState.value.profile
        viewModelScope.launch {
            repository.recordCancelledOrder(
                userId = currentUserId,
                profile = profile,
                order = order,
                orderRefId = orderRefId,
                beneficiaryName = beneficiaryName,
                walletProvider = walletProvider,
                existingOrderId = existingOrderId,
                bankIndex = bankIndex,
            ).onSuccess {
                _toastMessage.emit("Order cancelled & saved in History")
            }.onFailure {
                _toastMessage.emit(it.message ?: "Could not save cancellation")
            }
        }
    }

    fun refreshMarket() {
        if (isRefreshingMarket.value) return
        viewModelScope.launch {
            isRefreshingMarket.value = true
            delay(450L)
            selectedSort.value = OrderSort.RECOMMENDED
            marketOrders.value = repository.generateShuffledMarketOrders()
            isRefreshingMarket.value = false
            _toastMessage.emit("Orders refreshed")
        }
    }

    fun toggleSellingActive() {
        val current = uiState.value.profile.isSellingActive
        viewModelScope.launch {
            repository.toggleSellingActive(currentUserId, current)
                .onSuccess { active ->
                    if (active) {
                        advanceTaskByTitle("Enable Selling Mode")
                        _toastMessage.emit("Selling mode enabled")
                    } else {
                        _toastMessage.emit("Selling mode closed")
                    }
                }
                .onFailure { _toastMessage.emit(it.message ?: "Failed to update mode") }
        }
    }

    fun refreshUsdtRate() {
        val current = uiState.value.profile.usdtRate
        val drift = listOf(-0.5, 0.0, 0.5, 1.0, -0.25).random()
        val next = (current + drift).coerceIn(106.0, 118.0)
        viewModelScope.launch {
            repository.refreshUsdtRate(currentUserId, next)
                .onSuccess { _toastMessage.emit("Exchange rate updated: ₹${formatAmount(next)}/USDT") }
                .onFailure { _toastMessage.emit(it.message ?: "Rate update failed") }
        }
    }

    fun claimTask(task: DailyTask) {
        val profile = uiState.value.profile
        viewModelScope.launch {
            repository.claimTaskReward(currentUserId, profile, task)
                .onSuccess { _toastMessage.emit("Claimed ₹${formatAmount(task.rewardAmount)} reward!") }
                .onFailure { _toastMessage.emit(it.message ?: "Could not claim reward") }
        }
    }

    fun setSecurityPin(pin: String) {
        val profile = uiState.value.profile
        if (profile.securityPinSet) {
            viewModelScope.launch {
                _toastMessage.emit("Enter your current Wallet PIN or use Forgot PIN to change it.")
            }
            return
        }
        viewModelScope.launch {
            repository.setSecurityPin(currentUserId, pin)
                .onSuccess { _toastMessage.emit("Wallet PIN set successfully") }
                .onFailure { _toastMessage.emit(it.message ?: "PIN setup failed") }
        }
    }

    fun changeSecurityPinWithOldPin(
        oldPin: String,
        newPin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val profile = uiState.value.profile
        if (!profile.securityPinSet) {
            viewModelScope.launch {
                repository.setSecurityPin(currentUserId, newPin)
                    .onSuccess {
                        _toastMessage.emit("Wallet PIN set successfully")
                        onSuccess()
                    }
                    .onFailure { onError(it.message ?: "PIN setup failed") }
            }
            return
        }
        viewModelScope.launch {
            repository.changeSecurityPinWithOldPin(currentUserId, profile, oldPin, newPin)
                .onSuccess {
                    _toastMessage.emit("Wallet PIN updated successfully")
                    onSuccess()
                }
                .onFailure { onError(it.message ?: "Incorrect current Wallet PIN.") }
        }
    }

    fun resetSecurityPinWithPassword(
        accountPassword: String,
        newPin: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val verifyRes = com.example.ui.auth.MobileAuthHelper.verifyCurrentAccountPassword(accountPassword)
            verifyRes.onFailure {
                onError(it.message ?: "Incorrect account password.")
                return@launch
            }
            repository.setSecurityPin(currentUserId, newPin)
                .onSuccess {
                    _toastMessage.emit("Wallet PIN reset successfully")
                    onSuccess()
                }
                .onFailure { onError(it.message ?: "Could not reset Wallet PIN.") }
        }
    }

    private suspend fun advanceTaskByTitle(title: String) {
        val match = uiState.value.tasks.firstOrNull { it.title == title && !it.isClaimed }
        if (match != null && match.progress < match.target) {
            repository.progressTask(currentUserId, match, match.progress + 1)
        }
    }

    private fun formatAmount(value: Double): String =
        String.format(java.util.Locale.US, "%.2f", value)

    private data class DataSnapshot(
        val profile: WalletProfile?,
        val tools: List<PaymentTool>,
        val orders: List<MarketOrder>,
        val txs: List<WalletTransaction>,
        val tasks: List<DailyTask>,
    )

    private data class NavSnapshot(
        val tab: AppTab,
        val level: String,
        val orderType: String,
        val sort: OrderSort,
        val query: String,
    )

    private data class StatusSnapshot(
        val refreshing: Boolean,
        val checking: Set<String>,
        val onboardingError: String?,
        val onboardingSubmitting: Boolean,
        val pinGateError: String?,
    )

    private data class HistorySnapshot(
        val pending: List<PendingSettlement>,
        val history: List<PendingSettlement>,
        val team: List<TeamMember>,
        val now: Long,
        val globalError: String?,
        val loadError: String?,
    )

    private companion object {
        const val TAG = "PulsePayVM"
    }
}
