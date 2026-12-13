package com.example.model

enum class SubscriptionPlanState {
  TRIAL_ACTIVE,
  TRIAL_EXPIRED,
  PRO_ACTIVE
}

data class TrialStatus(
  val state: SubscriptionPlanState,
  val daysRemaining: Int,
  val isPro: Boolean,
  val receiptStatus: String = "none", // "none", "pending_approval", "approved", "rejected"
  val receiptUri: String? = null,
  val selectedPlan: String = "monthly", // "monthly", "yearly"
  val proExpirationDate: Long? = null,
  val proApprovedAt: Long? = null
)

data class PendingPaymentSubmission(
  val userId: String,
  val userName: String,
  val userEmail: String,
  val planType: String, // "monthly", "yearly"
  val amountEth: Double,
  val receiptUri: String,
  val submittedAt: Long
)

data class AdminFirestoreMetrics(
  val totalUsersCount: Int = 0,
  val proSubscribersCount: Int = 0,
  val trialistsCount: Int = 0,
  val totalRevenueEtb: Double = 0.0
)

data class UserCloudRestoreData(
  val isExistingUser: Boolean = false,
  val isPro: Boolean = false,
  val receiptStatus: String = "none",
  val planType: String = "monthly"
)
