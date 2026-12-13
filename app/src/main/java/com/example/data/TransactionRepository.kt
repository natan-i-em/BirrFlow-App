package com.example.data

import com.example.model.EthiopianBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class TransactionRepository(
  private val transactionDao: TransactionDao,
  private val userSettingDao: UserSettingDao,
  private val notificationDao: AppNotificationDao
) {

  val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()

  val allNotifications: Flow<List<AppNotificationEntity>> = notificationDao.observeAllNotifications()

  val unreadNotificationCount: Flow<Int> = notificationDao.observeUnreadCount()

  suspend fun markNotificationAsRead(id: Long) = notificationDao.markAsRead(id)

  suspend fun markAllNotificationsAsRead() = notificationDao.markAllAsRead()

  suspend fun clearAllNotifications() = notificationDao.clearAll()

  val latestTransaction: Flow<TransactionEntity?> = transactionDao.getLatestTransaction()

  fun getTransactionsByBank(bankId: String): Flow<List<TransactionEntity>> =
    transactionDao.getTransactionsByBank(bankId)

  fun getTransactionsBetween(start: Long, end: Long): Flow<List<TransactionEntity>> =
    transactionDao.getTransactionsBetween(start, end)

  suspend fun getTransactionById(id: Long): TransactionEntity? =
    transactionDao.getTransactionById(id)

  suspend fun insertTransaction(transaction: TransactionEntity): Long {
    // Avoid exact duplicate raw SMS insertion
    val existing = transactionDao.findByRawSms(transaction.rawSms)
    return if (existing != null) {
      existing.id
    } else {
      transactionDao.insert(transaction)
    }
  }

  suspend fun insertTransactions(transactions: List<TransactionEntity>) {
    transactions.forEach { insertTransaction(it) }
  }

  suspend fun updateTransaction(transaction: TransactionEntity) =
    transactionDao.update(transaction)

  suspend fun updateCategory(id: Long, category: String) =
    transactionDao.updateCategory(id, category)

  suspend fun updateReceiptDetails(
    id: Long,
    isVerified: Boolean,
    ref: String?,
    reason: String?,
    category: String,
    senderName: String? = null,
    receiverName: String? = null
  ) = transactionDao.updateReceiptDetails(
    id = id,
    verified = isVerified,
    ref = ref,
    reason = reason,
    category = category,
    senderName = senderName,
    receiverName = receiverName
  )

  suspend fun deleteTransaction(id: Long) =
    transactionDao.deleteById(id)

  suspend fun clearAll() =
    transactionDao.clearAll()

  // User Settings & Auth
  val selectedBankFlow: Flow<EthiopianBank> = userSettingDao.getSettingFlow(SettingKeys.SELECTED_BANK_ID)
    .map { bankId -> EthiopianBank.fromId(bankId ?: EthiopianBank.CBE.id) }

  val accountNumberFlow: Flow<String?> = userSettingDao.getSettingFlow(SettingKeys.ACCOUNT_NUMBER)

  val isOnboardedFlow: Flow<Boolean> = userSettingDao.getSettingFlow(SettingKeys.IS_ONBOARDED)
    .map { it == "true" }

  val isAuthenticatedFlow: Flow<Boolean> = userSettingDao.getSettingFlow(SettingKeys.IS_AUTHENTICATED)
    .map { it == "true" }

  val userEmailFlow: Flow<String> = userSettingDao.getSettingFlow(SettingKeys.USER_EMAIL)
    .map { it ?: "" }

  val userAvatarFlow: Flow<String?> = userSettingDao.getSettingFlow(SettingKeys.USER_AVATAR)

  val monthlyBudgetFlow: Flow<Double> = userSettingDao.getSettingFlow(SettingKeys.MONTHLY_BUDGET)
    .map { it?.toDoubleOrNull() ?: 20000.0 }

  val themeModeFlow: Flow<String> = userSettingDao.getSettingFlow(SettingKeys.THEME_MODE)
    .map { it ?: "LIGHT" }

  val appLanguageFlow: Flow<String> = userSettingDao.getSettingFlow(SettingKeys.APP_LANGUAGE)
    .map { it ?: "en" }

  val userNameFlow: Flow<String> = userSettingDao.getSettingFlow(SettingKeys.USER_NAME)
    .map { it ?: "" }

  val userPhoneFlow: Flow<String> = userSettingDao.getSettingFlow(SettingKeys.USER_PHONE)
    .map { it ?: "" }

  val financialProfileFlow: Flow<com.example.model.FinancialSituationProfile> =
    userSettingDao.getSettingFlow(SettingKeys.FINANCIAL_SITUATION_PROFILE)
      .map { com.example.model.FinancialSituationProfile.fromJson(it) }

  val trialStatusFlow: Flow<com.example.model.TrialStatus> = combine(
    userSettingDao.getSettingFlow(SettingKeys.FIRST_LAUNCH_TIMESTAMP),
    userSettingDao.getSettingFlow(SettingKeys.IS_PRO_SUBSCRIBED),
    userSettingDao.getSettingFlow(SettingKeys.PAYMENT_RECEIPT_STATUS),
    userSettingDao.getSettingFlow(SettingKeys.PAYMENT_RECEIPT_URI),
    userSettingDao.getSettingFlow(SettingKeys.SELECTED_PRO_PLAN)
  ) { launchTimeStr, isProStr, receiptStatusStr, receiptUriStr, selectedPlanStr ->
    val now = System.currentTimeMillis()
    val launchTime = launchTimeStr?.toLongOrNull() ?: now

    val isPro = isProStr == "true"
    val daysElapsed = ((now - launchTime) / (1000L * 60 * 60 * 24)).toInt()
    val daysRemaining = (14 - daysElapsed).coerceAtLeast(0)

    val state = when {
      isPro -> com.example.model.SubscriptionPlanState.PRO_ACTIVE
      daysRemaining > 0 -> com.example.model.SubscriptionPlanState.TRIAL_ACTIVE
      else -> com.example.model.SubscriptionPlanState.TRIAL_EXPIRED
    }

    val plan = selectedPlanStr ?: "monthly"
    val isYearly = plan.contains("yearly", true) || plan.contains("annual", true)
    val durationMs = if (isYearly) 365L * 24 * 60 * 60 * 1000L else 30L * 24 * 60 * 60 * 1000L

    com.example.model.TrialStatus(
      state = state,
      daysRemaining = daysRemaining,
      isPro = isPro,
      receiptStatus = receiptStatusStr ?: "none",
      receiptUri = receiptUriStr,
      selectedPlan = plan,
      proExpirationDate = now + durationMs,
      proApprovedAt = now
    )
  }

  val notifTransactionsFlow: Flow<Boolean> =
    userSettingDao.getSettingFlow(SettingKeys.NOTIF_TRANSACTIONS)
      .map { it != "false" }

  val notifDailyReminderFlow: Flow<Boolean> =
    userSettingDao.getSettingFlow(SettingKeys.NOTIF_DAILY_REMINDER)
      .map { it != "false" }

  val notifPreservationFlow: Flow<Boolean> =
    userSettingDao.getSettingFlow(SettingKeys.NOTIF_PRESERVATION)
      .map { it != "false" }

  val customBudgetsFlow: Flow<List<com.example.model.BudgetItem>> =
    userSettingDao.getSettingFlow(SettingKeys.BUDGET_ITEMS_JSON)
      .map { jsonStr ->
        if (jsonStr.isNullOrBlank()) emptyList()
        else try {
          val arr = org.json.JSONArray(jsonStr)
          val list = mutableListOf<com.example.model.BudgetItem>()
          for (i in 0 until arr.length()) {
            com.example.model.BudgetItem.fromJson(arr.getString(i))?.let { list.add(it) }
          }
          list
        } catch (_: Exception) { emptyList() }
      }

  val customGoalsFlow: Flow<List<com.example.model.GoalItem>> =
    userSettingDao.getSettingFlow(SettingKeys.GOAL_ITEMS_JSON)
      .map { jsonStr ->
        if (jsonStr.isNullOrBlank()) emptyList()
        else try {
          val arr = org.json.JSONArray(jsonStr)
          val list = mutableListOf<com.example.model.GoalItem>()
          for (i in 0 until arr.length()) {
            com.example.model.GoalItem.fromJson(arr.getString(i))?.let { list.add(it) }
          }
          list
        } catch (_: Exception) { emptyList() }
      }

  suspend fun saveCustomBudgets(budgets: List<com.example.model.BudgetItem>) {
    val arr = org.json.JSONArray()
    budgets.forEach { arr.put(it.toJson()) }
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.BUDGET_ITEMS_JSON, arr.toString()))
  }

  suspend fun saveCustomGoals(goals: List<com.example.model.GoalItem>) {
    val arr = org.json.JSONArray()
    goals.forEach { arr.put(it.toJson()) }
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.GOAL_ITEMS_JSON, arr.toString()))
  }

  suspend fun saveFinancialProfile(profile: com.example.model.FinancialSituationProfile) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.FINANCIAL_SITUATION_PROFILE, profile.toJson()))
  }

  suspend fun setNotifSetting(key: String, enabled: Boolean) {
    userSettingDao.setSetting(UserSettingEntity(key, enabled.toString()))
  }

  suspend fun setAppLanguage(lang: String) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.APP_LANGUAGE, lang))
  }

  suspend fun submitPaymentReceipt(uri: String, planType: String) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.PAYMENT_RECEIPT_URI, uri))
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.PAYMENT_RECEIPT_STATUS, "pending_approval"))
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.SELECTED_PRO_PLAN, planType))
  }

  suspend fun activateProSubscription() {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.IS_PRO_SUBSCRIBED, "true"))
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.PAYMENT_RECEIPT_STATUS, "approved"))
  }

  suspend fun setAuthenticated(
    authenticated: Boolean,
    email: String = "",
    name: String = "",
    avatar: String? = null
  ) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.IS_AUTHENTICATED, authenticated.toString()))
    if (email.isNotBlank()) {
      userSettingDao.setSetting(UserSettingEntity(SettingKeys.USER_EMAIL, email))
    }
    if (name.isNotBlank()) {
      userSettingDao.setSetting(UserSettingEntity(SettingKeys.USER_NAME, name))
    }
    if (avatar != null) {
      userSettingDao.setSetting(UserSettingEntity(SettingKeys.USER_AVATAR, avatar))
    }
  }

  suspend fun signOut() {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.IS_AUTHENTICATED, "false"))
    userSettingDao.deleteSetting(SettingKeys.USER_EMAIL)
    userSettingDao.deleteSetting(SettingKeys.USER_NAME)
    userSettingDao.deleteSetting(SettingKeys.USER_AVATAR)
  }

  suspend fun setSelectedBank(bank: EthiopianBank) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.SELECTED_BANK_ID, bank.id))
  }

  suspend fun setAccountNumber(accountNumber: String) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.ACCOUNT_NUMBER, accountNumber))
  }

  suspend fun setOnboarded(onboarded: Boolean) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.IS_ONBOARDED, onboarded.toString()))
  }

  suspend fun setMonthlyBudget(budget: Double) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.MONTHLY_BUDGET, budget.toString()))
  }

  suspend fun setThemeMode(mode: String) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.THEME_MODE, mode))
  }

  suspend fun setUserName(name: String) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.USER_NAME, name))
  }

  suspend fun setUserPhone(phone: String) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.USER_PHONE, phone))
  }

  suspend fun setLastSyncTime(timestamp: Long) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.LAST_SYNC_TIME, timestamp.toString()))
  }

  suspend fun clearAllTransactions() {
    transactionDao.clearAll()
  }

  suspend fun resetAllData() {
    transactionDao.clearAll()
    userSettingDao.deleteSetting(SettingKeys.SELECTED_BANK_ID)
    userSettingDao.deleteSetting(SettingKeys.ACCOUNT_NUMBER)
    userSettingDao.deleteSetting(SettingKeys.IS_ONBOARDED)
    userSettingDao.deleteSetting(SettingKeys.LAST_SYNC_TIME)
  }

  suspend fun getSelectedBank(): EthiopianBank {
    val id = userSettingDao.getSetting(SettingKeys.SELECTED_BANK_ID)
    return EthiopianBank.fromId(id ?: EthiopianBank.CBE.id)
  }
}
