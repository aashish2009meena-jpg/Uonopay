package com.example.data

/**
 * Pure domain models hydrated in real time from Firebase Realtime Database.
 */
data class WalletProfile(
    val id: String = "",
    val username: String = "Member",
    val userCode: String = "",
    val phoneNumber: String = "",
    val referredByUid: String = "",
    val profileCompleted: Boolean = true,
    val balance: Double = 51.0,
    val welcomeBonusClaimed: Boolean = true,
    val totalDeposit: Double = 0.0,
    val totalWithdrawal: Double = 0.0,
    val totalCommission: Double = 0.0,
    val todaySell: Double = 0.0,
    val todayDeposit: Double = 0.0,
    val todayCommission: Double = 0.0,
    val usdtRate: Double = 111.0,
    val commissionRatePercent: Double = 5.20,
    val inProcessAmount: Double = 0.0,
    val inProcessOrders: Int = 0,
    val integralPoints: Int = 0,
    val isSellingActive: Boolean = false,
    val securityPinSet: Boolean = false,
    val pinHash: String = "",
)

data class TeamMember(
    val id: String = "",
    val ownerUid: String = "",
    val memberUid: String = "",
    val memberUsername: String = "",
    val tier: String = "A", // "A" (1.0%) or "B" (0.5%)
    val commissionEarned: Double = 0.0,
    val joinedAtMillis: Long = System.currentTimeMillis(),
)

data class PaymentTool(
    val id: String = "",
    val provider: String = "PhonePe", // "PhonePe", "MobiKwik", "Paytm", "Navi", "Google Pay", "Paytm Business"
    val mobileNumber: String = "",
    val holderName: String = "",
    val upiHandle: String = "",
    val minLimit: Double = 10.0,
    val maxLimit: Double = 100000.0,
    val status: String = "ACTIVE", // "ACTIVE", "FAILED", "CHECKING"
    val isEnabled: Boolean = true,
)

data class MarketOrder(
    val id: Long = 0L,
    val level: String = "L1", // "L1".."L7"
    val type: String = "BUY",
    val amount: Double = 500.0,
    val quantity: Int = 10,
    val reward: Double = 26.0,
    val sortOrder: Int = 0,
    val isClaimed: Boolean = false,
)

data class WalletTransaction(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val amount: Double = 0.0,
    val isCredit: Boolean = true,
    val category: String = "ORDER", // "BONUS", "DEPOSIT", "WITHDRAW", "COMMISSION", "ORDER", "TASK", "REFERRAL"
    val timestampMillis: Long = System.currentTimeMillis(),
)

data class DailyTask(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val progress: Int = 0,
    val target: Int = 1,
    val rewardAmount: Double = 0.0,
    val isClaimed: Boolean = false,
)

data class PendingSettlement(
    val id: String = "",
    val ownerUid: String = "",
    val orderRefId: String = "",
    val orderLevel: String = "L1",
    val orderType: String = "BUY",
    val beneficiaryName: String = "",
    val amount: Double = 0.0,
    val reward: Double = 0.0,
    val walletProvider: String = "",
    val utrNumber: String = "",
    val unlockAtMillis: Long = 0L,
    val status: String = "SETTLING", // "SETTLING" (pending/submitted in RTDB), "COMPLETED", "CANCELLED"
    val stage: String = "PENDING",   // "PENDING", "LOCKED", "SUBMITTED", "COMPLETED", "CANCELLED"
    val bankIndex: Int = 0,
    val isCredited: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
