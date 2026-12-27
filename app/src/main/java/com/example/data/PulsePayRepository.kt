package com.example.data

import com.example.ui.auth.PinRecoveryCrypto
import com.example.ui.auth.SessionCredentialCache
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.max
import kotlin.math.round
import kotlin.random.Random

class PulsePayRepository(
    private val db: FirebaseDatabase,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    companion object {
        const val MAX_WALLETS = 6
        const val WELCOME_BONUS_AMOUNT = 51.0
        const val COMMISSION_RATE_PERCENT = 5.20
        const val REFERRAL_LEVEL_A_PERCENT = 1.0
        const val REFERRAL_LEVEL_B_PERCENT = 0.5
        const val SETTLEMENT_DELAY_MILLIS = 120_000L // 2 minutes
    }

    private fun userRoot(uid: String): DatabaseReference =
        db.reference.child("users").child(uid)

    private fun profileRef(uid: String): DatabaseReference =
        userRoot(uid).child("profile")

    private fun walletsRef(uid: String): DatabaseReference =
        userRoot(uid).child("wallets")

    private fun ordersRef(uid: String): DatabaseReference =
        userRoot(uid).child("orders")

    private fun transactionsRef(uid: String): DatabaseReference =
        userRoot(uid).child("transactions")

    private fun tasksRef(uid: String): DatabaseReference =
        userRoot(uid).child("tasks")

    private fun teamRef(uid: String): DatabaseReference =
        userRoot(uid).child("teamMembers")

    private fun referralCodeRef(code: String): DatabaseReference =
        db.reference.child("referralCodes").child(code)

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please login with mobile number and password.")

    // --- Real-time streams via ValueEventListener ---

    fun observeProfile(userId: String): Flow<WalletProfile?> = callbackFlow {
        val ref = profileRef(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val parsed = try {
                    if (snapshot.exists()) snapshot.toWalletProfile(userId) else null
                } catch (_: Exception) {
                    null
                }
                trySend(parsed)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observePaymentTools(userId: String): Flow<List<PaymentTool>> = callbackFlow {
        val ref = walletsRef(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = try {
                    snapshot.children.mapNotNull {
                        try { it.toPaymentTool() } catch (_: Exception) { null }
                    }.sortedBy { it.id }
                } catch (_: Exception) {
                    emptyList()
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeOrderHistory(userId: String): Flow<List<PendingSettlement>> = callbackFlow {
        val ref = ordersRef(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = try {
                    snapshot.children.mapNotNull {
                        try { it.toPendingSettlement() } catch (_: Exception) { null }
                    }.sortedByDescending { it.createdAtMillis }
                } catch (_: Exception) {
                    emptyList()
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = callbackFlow {
        val ref = transactionsRef(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = try {
                    snapshot.children.mapNotNull {
                        try { it.toWalletTransaction() } catch (_: Exception) { null }
                    }.sortedByDescending { it.timestampMillis }
                } catch (_: Exception) {
                    emptyList()
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeTasks(userId: String): Flow<List<DailyTask>> = callbackFlow {
        val ref = tasksRef(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = try {
                    snapshot.children.mapNotNull {
                        try { it.toDailyTask() } catch (_: Exception) { null }
                    }.sortedBy { it.id }
                } catch (_: Exception) {
                    emptyList()
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeTeamMembers(userId: String): Flow<List<TeamMember>> = callbackFlow {
        val ref = teamRef(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = try {
                    snapshot.children.mapNotNull {
                        try { it.toTeamMember() } catch (_: Exception) { null }
                    }.sortedByDescending { it.joinedAtMillis }
                } catch (_: Exception) {
                    emptyList()
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    // --- Account provisioning (₹51 welcome bonus + user_<uid> + optional referral linking) ---

    suspend fun ensureUserProvisioned(
        userId: String,
        mobileHint: String = "",
        referralCodeInput: String = "",
    ): Result<WalletProfile> = runCatchingSafe {
        val uid = requireUserId().ifBlank { userId }
        val existingSnap = profileRef(uid).get().await()
        if (existingSnap.exists()) {
            val existing = existingSnap.toWalletProfile(uid)
            if (!existing.welcomeBonusClaimed) {
                // Keep existing account intact
                return@runCatchingSafe existing
            }
            return@runCatchingSafe existing
        }

        val emailPrefix = auth.currentUser?.email?.substringBefore("@").orEmpty()
        val phone = mobileHint.filter(Char::isDigit).takeLast(10)
            .ifBlank { emailPrefix.filter(Char::isDigit).takeLast(10) }

        val userCode = generateUniqueCode()
        val username = "user_$userCode"
        val now = System.currentTimeMillis()

        // Optional referral linking (Level A = direct referrer)
        val cleanRef = normalizeReferralCode(referralCodeInput)
        var referrerAuthUid = ""
        if (cleanRef.isNotBlank() && cleanRef != userCode) {
            val refSnap = try {
                referralCodeRef(cleanRef).get().await()
            } catch (_: Exception) {
                null
            }
            val foundUid = refSnap?.child("authUid")?.getValue(String::class.java).orEmpty()
            if (foundUid.isNotBlank() && foundUid != uid) {
                referrerAuthUid = foundUid
            }
        }

        val profileMap = hashMapOf<String, Any>(
            "uid" to userCode,
            "username" to username,
            "phoneNumber" to phone,
            "referredByUid" to referrerAuthUid,
            "profileCompleted" to true,
            "balance" to WELCOME_BONUS_AMOUNT,
            "welcomeBonusClaimed" to true,
            "totalDeposit" to 0.0,
            "totalWithdrawal" to 0.0,
            "totalCommission" to 0.0,
            "todaySell" to 0.0,
            "todayDeposit" to 0.0,
            "todayCommission" to 0.0,
            "usdtRate" to 111.0,
            "commissionRatePercent" to COMMISSION_RATE_PERCENT,
            "inProcessAmount" to 0.0,
            "inProcessOrders" to 0,
            "integralPoints" to 0,
            "sellingActive" to false,
            "securityPinSet" to false,
            "pinHash" to "",
            "createdAtMillis" to now,
        )
        profileRef(uid).setValue(profileMap).await()

        // Register immutable referral code lookup
        try {
            referralCodeRef(userCode).setValue(
                mapOf(
                    "authUid" to uid,
                    "username" to username,
                    "userCode" to userCode,
                    "createdAtMillis" to now,
                ),
            ).await()
        } catch (_: Exception) {
            // Non-fatal if code already existed
        }

        // Write welcome bonus ledger entry
        val bonusTxRef = transactionsRef(uid).push()
        bonusTxRef.setValue(
            mapOf(
                "title" to "Welcome Bonus",
                "subtitle" to "New account bonus • $username",
                "amount" to WELCOME_BONUS_AMOUNT,
                "credit" to true,
                "category" to "BONUS",
                "timestampMillis" to now,
            ),
        ).await()

        // Seed starter daily tasks
        seedDefaultTasks(uid)

        // Link into referrer's team (Level A 1.0%)
        if (referrerAuthUid.isNotBlank()) {
            try {
                teamRef(referrerAuthUid).child(uid).setValue(
                    mapOf(
                        "ownerUid" to referrerAuthUid,
                        "memberUid" to userCode,
                        "memberUsername" to username,
                        "tier" to "A",
                        "commissionEarned" to 0.0,
                        "joinedAtMillis" to now,
                    ),
                ).await()
            } catch (_: Exception) {
                // Keep provisioning non-blocking if RTDB rule blocks cross-write
            }
        }

        WalletProfile(
            id = uid,
            username = username,
            userCode = userCode,
            phoneNumber = phone,
            referredByUid = referrerAuthUid,
            profileCompleted = true,
            balance = WELCOME_BONUS_AMOUNT,
            welcomeBonusClaimed = true,
            commissionRatePercent = COMMISSION_RATE_PERCENT,
        )
    }

    suspend fun completeOnboarding(
        userId: String,
        current: WalletProfile,
        phone: String,
        referralCodeInput: String,
    ): Result<Unit> = runCatchingSafe {
        val cleanPhone = phone.filter(Char::isDigit).takeLast(10)
        val cleanRef = normalizeReferralCode(referralCodeInput)
        var referrerUid = current.referredByUid
        if (referrerUid.isBlank() && cleanRef.isNotBlank() && cleanRef != current.userCode) {
            val snap = referralCodeRef(cleanRef).get().await()
            val candidate = snap.child("authUid").getValue(String::class.java).orEmpty()
            if (candidate.isNotBlank() && candidate != userId) {
                referrerUid = candidate
                teamRef(referrerUid).child(userId).setValue(
                    mapOf(
                        "ownerUid" to referrerUid,
                        "memberUid" to current.userCode,
                        "memberUsername" to current.username,
                        "tier" to "A",
                        "commissionEarned" to 0.0,
                        "joinedAtMillis" to System.currentTimeMillis(),
                    ),
                ).await()
            }
        }
        profileRef(userId).updateChildren(
            mapOf(
                "phoneNumber" to cleanPhone,
                "referredByUid" to referrerUid,
                "profileCompleted" to true,
            ),
        ).await()
    }

    // --- Wallet & balance operations ---

    suspend fun recordDeposit(
        userId: String,
        profile: WalletProfile,
        amount: Double,
        source: String,
    ): Result<Unit> = runCatchingSafe {
        val rounded = round2(amount)
        require(rounded > 0.0) { "Amount must be greater than zero." }
        val now = System.currentTimeMillis()
        profileRef(userId).updateChildren(
            mapOf(
                "balance" to round2(profile.balance + rounded),
                "totalDeposit" to round2(profile.totalDeposit + rounded),
                "todayDeposit" to round2(profile.todayDeposit + rounded),
                "integralPoints" to (profile.integralPoints + (rounded / 25).toInt()),
            ),
        ).await()
        transactionsRef(userId).push().setValue(
            mapOf(
                "title" to "Deposit",
                "subtitle" to source,
                "amount" to rounded,
                "credit" to true,
                "category" to "DEPOSIT",
                "timestampMillis" to now,
            ),
        ).await()
    }

    suspend fun recordWithdraw(
        userId: String,
        profile: WalletProfile,
        amount: Double,
        destination: String,
    ): Result<Unit> = runCatchingSafe {
        val rounded = round2(amount)
        require(rounded > 0.0) { "Amount must be greater than zero." }
        if (rounded > profile.balance) {
            throw IllegalStateException("Insufficient balance")
        }
        val now = System.currentTimeMillis()
        profileRef(userId).updateChildren(
            mapOf(
                "balance" to round2(profile.balance - rounded),
                "totalWithdrawal" to round2(profile.totalWithdrawal + rounded),
            ),
        ).await()
        transactionsRef(userId).push().setValue(
            mapOf(
                "title" to "Withdrawal",
                "subtitle" to destination,
                "amount" to rounded,
                "credit" to false,
                "category" to "WITHDRAW",
                "timestampMillis" to now,
            ),
        ).await()
    }

    // --- PIN Gate ---

    suspend fun setSecurityPin(userId: String, pin: String): Result<Unit> = runCatchingSafe {
        require(pin.length == 4 && pin.all(Char::isDigit)) { "PIN must be 4 digits." }
        profileRef(userId).updateChildren(
            mapOf(
                "securityPinSet" to true,
                "pinHash" to sha256(pin),
            ),
        ).await()
        syncPinRecoveryIfAvailable(userId, pin)
    }

    suspend fun changeSecurityPinWithOldPin(
        userId: String,
        profile: WalletProfile,
        oldPin: String,
        newPin: String,
    ): Result<Unit> = runCatchingSafe {
        if (profile.securityPinSet && !verifySecurityPin(profile, oldPin)) {
            throw IllegalArgumentException("Incorrect current Wallet PIN.")
        }
        require(newPin.length == 4 && newPin.all(Char::isDigit)) { "New PIN must be 4 digits." }
        profileRef(userId).updateChildren(
            mapOf(
                "securityPinSet" to true,
                "pinHash" to sha256(newPin),
            ),
        ).await()
        syncPinRecoveryIfAvailable(userId, newPin)
    }

    fun verifySecurityPin(profile: WalletProfile, pin: String): Boolean {
        if (!profile.securityPinSet || profile.pinHash.isBlank()) return false
        return profile.pinHash == sha256(pin)
    }

    suspend fun syncPinRecoveryIfAvailable(userId: String, pin: String) {
        val creds = SessionCredentialCache.get() ?: return
        val (mobile, password) = creds
        try {
            val payload = withContext(Dispatchers.Default) {
                PinRecoveryCrypto.encrypt(mobile, pin, password)
            }
            db.reference.child("pinRecovery").child(payload.token).setValue(
                mapOf(
                    "authUid" to userId,
                    "salt" to payload.salt,
                    "iv" to payload.iv,
                    "ct" to payload.ct,
                    "updatedAtMillis" to System.currentTimeMillis(),
                ),
            ).await()
        } catch (_: Exception) {
            // Non-blocking if recovery rule isn't published yet
        }
    }

    // --- Payment tools (PhonePe, MobiKwik, Paytm, Navi, Google Pay, Paytm Business; max 6) ---

    suspend fun addPaymentTool(
        userId: String,
        provider: String,
        mobileNumber: String,
        holderName: String,
        handle: String,
        currentCount: Int,
    ): Result<Unit> = runCatchingSafe {
        if (currentCount >= MAX_WALLETS) {
            throw IllegalStateException("Maximum $MAX_WALLETS wallets allowed.")
        }
        require(
            provider in setOf("PhonePe", "MobiKwik", "Paytm", "Navi", "Google Pay", "Paytm Business"),
        ) { "Unsupported wallet provider." }
        val ref = walletsRef(userId).push()
        ref.setValue(
            mapOf(
                "provider" to provider,
                "mobileNumber" to mobileNumber.filter(Char::isDigit).takeLast(10),
                "holderName" to holderName.trim(),
                "upiHandle" to handle.trim(),
                "minLimit" to 10.0,
                "maxLimit" to 100000.0,
                "status" to "ACTIVE",
                "enabled" to true,
                "createdAtMillis" to System.currentTimeMillis(),
            ),
        ).await()
    }

    suspend fun updateToolStatus(userId: String, toolId: String, status: String): Result<Unit> = runCatchingSafe {
        walletsRef(userId).child(toolId).child("status").setValue(status).await()
    }

    suspend fun deleteTool(userId: String, toolId: String): Result<Unit> = runCatchingSafe {
        walletsRef(userId).child(toolId).removeValue().await()
    }

    // --- Order history & 2-minute auto-credit ---

    fun newOrderKey(userId: String): String =
        ordersRef(userId).push().key
            ?: "ord_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}"

    suspend fun createPendingOrder(
        userId: String,
        orderId: String,
        profile: WalletProfile,
        order: MarketOrder,
        orderRefId: String,
        beneficiaryName: String,
        bankIndex: Int,
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        ordersRef(userId).child(orderId).setValue(
            mapOf(
                "ownerUid" to profile.userCode,
                "orderRefId" to orderRefId,
                "orderLevel" to order.level,
                "orderType" to "BUY",
                "beneficiaryName" to beneficiaryName,
                "amount" to round2(order.amount),
                "reward" to round2(order.reward),
                "walletProvider" to "",
                "utrNumber" to "",
                "unlockAtMillis" to (now + 300_000L),
                "status" to "SETTLING",
                "stage" to "PENDING",
                "bankIndex" to bankIndex,
                "credited" to false,
                "createdAtMillis" to now,
            ),
        ).await()
    }

    suspend fun updateOrderStage(
        userId: String,
        orderId: String,
        walletProvider: String? = null,
        stage: String? = null,
    ): Result<Unit> = runCatchingSafe {
        if (orderId.isBlank()) return@runCatchingSafe
        val updates = mutableMapOf<String, Any>()
        if (walletProvider != null) {
            updates["walletProvider"] = walletProvider
        }
        if (stage != null) {
            updates["stage"] = stage
        }
        if (updates.isNotEmpty()) {
            ordersRef(userId).child(orderId).updateChildren(updates).await()
        }
    }

    suspend fun submitOrderForSettlement(
        userId: String,
        profile: WalletProfile,
        order: MarketOrder,
        orderRefId: String,
        beneficiaryName: String,
        walletProvider: String,
        utrNumber: String,
        existingOrderId: String = "",
        bankIndex: Int = 0,
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        if (existingOrderId.isNotBlank()) {
            ordersRef(userId).child(existingOrderId).updateChildren(
                mapOf(
                    "walletProvider" to walletProvider,
                    "utrNumber" to utrNumber.trim(),
                    "unlockAtMillis" to (now + SETTLEMENT_DELAY_MILLIS),
                    "status" to "SETTLING",
                    "stage" to "SUBMITTED",
                    "credited" to false,
                ),
            ).await()
        } else {
            val ref = ordersRef(userId).push()
            ref.setValue(
                mapOf(
                    "ownerUid" to profile.userCode,
                    "orderRefId" to orderRefId,
                    "orderLevel" to order.level,
                    "orderType" to "BUY",
                    "beneficiaryName" to beneficiaryName,
                    "amount" to round2(order.amount),
                    "reward" to round2(order.reward),
                    "walletProvider" to walletProvider,
                    "utrNumber" to utrNumber.trim(),
                    "unlockAtMillis" to (now + SETTLEMENT_DELAY_MILLIS),
                    "status" to "SETTLING",
                    "stage" to "SUBMITTED",
                    "bankIndex" to bankIndex,
                    "credited" to false,
                    "createdAtMillis" to now,
                ),
            ).await()
        }
        profileRef(userId).updateChildren(
            mapOf(
                "inProcessAmount" to round2(profile.inProcessAmount + order.amount),
                "inProcessOrders" to (profile.inProcessOrders + 1),
            ),
        ).await()
    }

    suspend fun recordCancelledOrder(
        userId: String,
        profile: WalletProfile,
        order: MarketOrder,
        orderRefId: String,
        beneficiaryName: String,
        walletProvider: String,
        existingOrderId: String = "",
        bankIndex: Int = 0,
    ): Result<Unit> = runCatchingSafe {
        val now = System.currentTimeMillis()
        if (existingOrderId.isNotBlank()) {
            val updates = mutableMapOf<String, Any>(
                "status" to "CANCELLED",
                "stage" to "CANCELLED",
                "unlockAtMillis" to now,
            )
            if (walletProvider.isNotBlank()) {
                updates["walletProvider"] = walletProvider
            }
            ordersRef(userId).child(existingOrderId).updateChildren(updates).await()
        } else {
            ordersRef(userId).push().setValue(
                mapOf(
                    "ownerUid" to profile.userCode,
                    "orderRefId" to orderRefId,
                    "orderLevel" to order.level,
                    "orderType" to "BUY",
                    "beneficiaryName" to beneficiaryName,
                    "amount" to round2(order.amount),
                    "reward" to round2(order.reward),
                    "walletProvider" to walletProvider,
                    "utrNumber" to "",
                    "unlockAtMillis" to now,
                    "status" to "CANCELLED",
                    "stage" to "CANCELLED",
                    "bankIndex" to bankIndex,
                    "credited" to false,
                    "createdAtMillis" to now,
                ),
            ).await()
        }
    }

    suspend fun processDueSettlements(
        userId: String,
        profile: WalletProfile,
        dueOrders: List<PendingSettlement>,
    ): Result<List<PendingSettlement>> = runCatchingSafe {
        if (dueOrders.isEmpty()) return@runCatchingSafe emptyList()
        var balance = profile.balance
        var totalComm = profile.totalCommission
        var todayComm = profile.todayCommission
        var todaySell = profile.todaySell
        var inProcessAmt = profile.inProcessAmount
        var inProcessOrd = profile.inProcessOrders
        var points = profile.integralPoints
        val credited = mutableListOf<PendingSettlement>()
        val now = System.currentTimeMillis()

        for (item in dueOrders) {
            val totalAdd = round2(item.amount + item.reward)
            balance = round2(balance + totalAdd)
            totalComm = round2(totalComm + item.reward)
            todayComm = round2(todayComm + item.reward)
            todaySell = round2(todaySell + item.amount)
            inProcessAmt = max(0.0, round2(inProcessAmt - item.amount))
            inProcessOrd = max(0, inProcessOrd - 1)
            points += (item.amount / 25).toInt()

            ordersRef(userId).child(item.id).updateChildren(
                mapOf(
                    "status" to "COMPLETED",
                    "stage" to "COMPLETED",
                    "credited" to true,
                ),
            ).await()

            transactionsRef(userId).push().setValue(
                mapOf(
                    "title" to "${item.orderLevel} Order Credited",
                    "subtitle" to "${item.walletProvider} • UTR ${item.utrNumber.ifBlank { "Verified" }}",
                    "amount" to totalAdd,
                    "credit" to true,
                    "category" to "ORDER",
                    "timestampMillis" to now,
                ),
            ).await()

            // Credit Level A (1.0%) referrer team record
            if (profile.referredByUid.isNotBlank()) {
                val levelABonus = round2(item.amount * (REFERRAL_LEVEL_A_PERCENT / 100.0))
                if (levelABonus > 0.0) {
                    incrementReferrerTeamCommission(
                        referrerUid = profile.referredByUid,
                        memberAuthUid = userId,
                        memberCode = profile.userCode,
                        memberName = profile.username,
                        tier = "A",
                        addAmount = levelABonus,
                    )
                }
            }

            credited.add(item)
        }

        profileRef(userId).updateChildren(
            mapOf(
                "balance" to balance,
                "totalCommission" to totalComm,
                "todayCommission" to todayComm,
                "todaySell" to todaySell,
                "inProcessAmount" to inProcessAmt,
                "inProcessOrders" to inProcessOrd,
                "integralPoints" to points,
            ),
        ).await()

        credited
    }

    private suspend fun incrementReferrerTeamCommission(
        referrerUid: String,
        memberAuthUid: String,
        memberCode: String,
        memberName: String,
        tier: String,
        addAmount: Double,
    ) {
        try {
            val memberRef = teamRef(referrerUid).child(memberAuthUid)
            val snap = memberRef.get().await()
            val prev = snap.child("commissionEarned").doubleVal(0.0)
            memberRef.setValue(
                mapOf(
                    "ownerUid" to referrerUid,
                    "memberUid" to memberCode,
                    "memberUsername" to memberName,
                    "tier" to tier,
                    "commissionEarned" to round2(prev + addAmount),
                    "joinedAtMillis" to (snap.child("joinedAtMillis").longVal(System.currentTimeMillis())),
                ),
            ).await()
        } catch (_: Exception) {
            // Non-blocking
        }
    }

    // --- Settings, Rates, Tasks ---

    suspend fun toggleSellingActive(userId: String, current: Boolean): Result<Boolean> = runCatchingSafe {
        val next = !current
        profileRef(userId).child("sellingActive").setValue(next).await()
        next
    }

    suspend fun refreshUsdtRate(userId: String, nextRate: Double): Result<Unit> = runCatchingSafe {
        profileRef(userId).child("usdtRate").setValue(round2(nextRate)).await()
    }

    suspend fun progressTask(userId: String, task: DailyTask, newProgress: Int): Result<Unit> = runCatchingSafe {
        tasksRef(userId).child(task.id).child("progress").setValue(newProgress.coerceAtMost(task.target)).await()
    }

    suspend fun claimTaskReward(
        userId: String,
        profile: WalletProfile,
        task: DailyTask,
    ): Result<Unit> = runCatchingSafe {
        if (task.isClaimed || task.progress < task.target) {
            throw IllegalStateException("Task not ready to claim.")
        }
        val now = System.currentTimeMillis()
        tasksRef(userId).child(task.id).child("claimed").setValue(true).await()
        profileRef(userId).updateChildren(
            mapOf(
                "balance" to round2(profile.balance + task.rewardAmount),
                "totalCommission" to round2(profile.totalCommission + task.rewardAmount),
                "todayCommission" to round2(profile.todayCommission + task.rewardAmount),
                "integralPoints" to (profile.integralPoints + 40),
            ),
        ).await()
        transactionsRef(userId).push().setValue(
            mapOf(
                "title" to "Task Reward",
                "subtitle" to task.title,
                "amount" to task.rewardAmount,
                "credit" to true,
                "category" to "TASK",
                "timestampMillis" to now,
            ),
        ).await()
    }

    // --- Dynamic BUY-only order generator (5.2% reward on every order) ---

    fun generateShuffledMarketOrders(): List<MarketOrder> {
        val tiers = listOf(
            "L1" to listOf(
                250.0, 275.0, 281.0, 300.0, 350.0, 394.0, 400.0,
                450.0, 455.0, 470.0, 473.0, 475.0, 485.0, 485.0,
                500.0, 500.0,
            ),
            "L2" to listOf(
                500.0, 600.0, 700.0, 750.0, 755.0, 800.0,
                845.0, 850.0, 950.0, 985.0, 987.0, 994.0, 1000.0,
            ),
            "L3" to listOf(
                1000.0, 1080.0, 1150.0, 1200.0, 1350.0,
                1450.0, 1500.0, 1650.0, 1800.0, 2000.0,
            ),
            "L4" to listOf(2000.0, 2250.0, 2400.0, 2500.0, 2750.0, 2800.0, 3000.0),
            "L5" to listOf(3000.0, 3250.0, 3500.0, 3850.0, 4000.0, 4500.0, 5000.0),
            "L6" to listOf(5000.0, 5500.0, 5800.0, 6500.0, 7200.0, 7600.0, 8000.0),
            "L7" to listOf(8000.0, 8800.0, 9000.0, 10000.0, 10800.0, 11000.0, 12000.0),
        )
        var nextId = 1L
        val orders = mutableListOf<MarketOrder>()
        val topFocus = listOf(485.0, 500.0, 475.0, 470.0, 455.0).random()

        for ((level, amounts) in tiers) {
            val shuffled = amounts.shuffled(Random(System.nanoTime())).toMutableList()
            if (level == "L1") {
                val idx = shuffled.indexOfFirst { it == topFocus }
                if (idx > 0) {
                    val item = shuffled.removeAt(idx)
                    shuffled.add(0, item)
                }
            }
            shuffled.forEachIndexed { i, amt ->
                val reward = round2(amt * (COMMISSION_RATE_PERCENT / 100.0))
                orders.add(
                    MarketOrder(
                        id = nextId++,
                        level = level,
                        type = "BUY",
                        amount = amt,
                        quantity = Random.nextInt(4, 24),
                        reward = reward,
                        sortOrder = i,
                    ),
                )
            }
        }
        return orders
    }

    // --- Helpers ---

    private suspend fun seedDefaultTasks(uid: String) {
        val starters = mapOf(
            "task_wallet" to mapOf(
                "title" to "Add First Wallet",
                "description" to "Link PhonePe, MobiKwik, Paytm, Navi, Google Pay, or Paytm Business in Payment Tool.",
                "progress" to 0,
                "target" to 1,
                "rewardAmount" to 15.0,
                "claimed" to false,
            ),
            "task_risk" to mapOf(
                "title" to "Verify Payment Tool",
                "description" to "Run a Risk Check on your linked wallet.",
                "progress" to 0,
                "target" to 1,
                "rewardAmount" to 10.0,
                "claimed" to false,
            ),
            "task_order" to mapOf(
                "title" to "Receive RP Order",
                "description" to "Complete 1 Buy RP order with screenshot & UTR.",
                "progress" to 0,
                "target" to 1,
                "rewardAmount" to 25.0,
                "claimed" to false,
            ),
            "task_sell" to mapOf(
                "title" to "Enable Selling Mode",
                "description" to "Turn on Selling Mode inside Statistics.",
                "progress" to 0,
                "target" to 1,
                "rewardAmount" to 10.0,
                "claimed" to false,
            ),
        )
        starters.forEach { (taskId, data) ->
            try {
                tasksRef(uid).child(taskId).setValue(data).await()
            } catch (_: Exception) {
                // Non-fatal
            }
        }
    }

    private fun generateUniqueCode(): String {
        val rnd = SecureRandom()
        return (100000 + rnd.nextInt(900000)).toString()
    }

    private fun normalizeReferralCode(raw: String): String =
        raw.trim().uppercase().removePrefix("PP-").filter(Char::isLetterOrDigit)

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0

    private suspend fun <T> runCatchingSafe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- DataSnapshot decoders ---

    private fun DataSnapshot.toWalletProfile(authUid: String): WalletProfile {
        val code = child("uid").strVal("")
        return WalletProfile(
            id = authUid,
            username = child("username").strVal("user_$code"),
            userCode = code,
            phoneNumber = child("phoneNumber").strVal(""),
            referredByUid = child("referredByUid").strVal(""),
            profileCompleted = child("profileCompleted").boolVal(true),
            balance = child("balance").doubleVal(WELCOME_BONUS_AMOUNT),
            welcomeBonusClaimed = child("welcomeBonusClaimed").boolVal(true),
            totalDeposit = child("totalDeposit").doubleVal(0.0),
            totalWithdrawal = child("totalWithdrawal").doubleVal(0.0),
            totalCommission = child("totalCommission").doubleVal(0.0),
            todaySell = child("todaySell").doubleVal(0.0),
            todayDeposit = child("todayDeposit").doubleVal(0.0),
            todayCommission = child("todayCommission").doubleVal(0.0),
            usdtRate = child("usdtRate").doubleVal(111.0),
            commissionRatePercent = child("commissionRatePercent").doubleVal(COMMISSION_RATE_PERCENT),
            inProcessAmount = child("inProcessAmount").doubleVal(0.0),
            inProcessOrders = child("inProcessOrders").intVal(0),
            integralPoints = child("integralPoints").intVal(0),
            isSellingActive = child("sellingActive").boolVal(false),
            securityPinSet = child("securityPinSet").boolVal(false),
            pinHash = child("pinHash").strVal(""),
        )
    }

    private fun DataSnapshot.toPaymentTool(): PaymentTool? {
        val id = key ?: return null
        return PaymentTool(
            id = id,
            provider = child("provider").strVal("PhonePe"),
            mobileNumber = child("mobileNumber").strVal(""),
            holderName = child("holderName").strVal(""),
            upiHandle = child("upiHandle").strVal(""),
            minLimit = child("minLimit").doubleVal(10.0),
            maxLimit = child("maxLimit").doubleVal(100000.0),
            status = child("status").strVal("ACTIVE"),
            isEnabled = child("enabled").boolVal(true),
        )
    }

    private fun DataSnapshot.toPendingSettlement(): PendingSettlement? {
        val id = key ?: return null
        val status = child("status").strVal("SETTLING")
        val utr = child("utrNumber").strVal("")
        val rawStage = child("stage").strVal("")
        val resolvedStage = when {
            status == "COMPLETED" -> "COMPLETED"
            status == "CANCELLED" -> "CANCELLED"
            rawStage.isNotBlank() -> rawStage
            utr.isNotBlank() -> "SUBMITTED"
            else -> "PENDING"
        }
        return PendingSettlement(
            id = id,
            ownerUid = child("ownerUid").strVal(""),
            orderRefId = child("orderRefId").strVal(""),
            orderLevel = child("orderLevel").strVal("L1"),
            orderType = child("orderType").strVal("BUY"),
            beneficiaryName = child("beneficiaryName").strVal(""),
            amount = child("amount").doubleVal(0.0),
            reward = child("reward").doubleVal(0.0),
            walletProvider = child("walletProvider").strVal(""),
            utrNumber = utr,
            unlockAtMillis = child("unlockAtMillis").longVal(0L),
            status = status,
            stage = resolvedStage,
            bankIndex = child("bankIndex").intVal(0),
            isCredited = child("credited").boolVal(false),
            createdAtMillis = child("createdAtMillis").longVal(System.currentTimeMillis()),
        )
    }

    private fun DataSnapshot.toWalletTransaction(): WalletTransaction? {
        val id = key ?: return null
        return WalletTransaction(
            id = id,
            title = child("title").strVal(""),
            subtitle = child("subtitle").strVal(""),
            amount = child("amount").doubleVal(0.0),
            isCredit = child("credit").boolVal(true),
            category = child("category").strVal("ORDER"),
            timestampMillis = child("timestampMillis").longVal(System.currentTimeMillis()),
        )
    }

    private fun DataSnapshot.toDailyTask(): DailyTask? {
        val id = key ?: return null
        return DailyTask(
            id = id,
            title = child("title").strVal(""),
            description = child("description").strVal(""),
            progress = child("progress").intVal(0),
            target = child("target").intVal(1),
            rewardAmount = child("rewardAmount").doubleVal(0.0),
            isClaimed = child("claimed").boolVal(false),
        )
    }

    private fun DataSnapshot.toTeamMember(): TeamMember? {
        val id = key ?: return null
        return TeamMember(
            id = id,
            ownerUid = child("ownerUid").strVal(""),
            memberUid = child("memberUid").strVal(""),
            memberUsername = child("memberUsername").strVal(""),
            tier = child("tier").strVal("A"),
            commissionEarned = child("commissionEarned").doubleVal(0.0),
            joinedAtMillis = child("joinedAtMillis").longVal(System.currentTimeMillis()),
        )
    }

    private fun DataSnapshot.strVal(fallback: String): String =
        (value as? String) ?: fallback

    private fun DataSnapshot.doubleVal(fallback: Double): Double = when (val v = value) {
        is Double -> v
        is Long -> v.toDouble()
        is Int -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: fallback
        else -> fallback
    }

    private fun DataSnapshot.longVal(fallback: Long): Long = when (val v = value) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is String -> v.toLongOrNull() ?: fallback
        else -> fallback
    }

    private fun DataSnapshot.intVal(fallback: Int): Int = when (val v = value) {
        is Long -> v.toInt()
        is Int -> v
        is Double -> v.toInt()
        is String -> v.toIntOrNull() ?: fallback
        else -> fallback
    }

    private fun DataSnapshot.boolVal(fallback: Boolean): Boolean =
        (value as? Boolean) ?: fallback
}
