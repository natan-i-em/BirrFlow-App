package com.example.data

import com.example.model.EthiopianBank
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TransactionRepository(
  private val transactionDao: TransactionDao,
  private val userSettingDao: UserSettingDao
) {

  val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()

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

  val userNameFlow: Flow<String> = userSettingDao.getSettingFlow(SettingKeys.USER_NAME)
    .map { it ?: "" }

  val userPhoneFlow: Flow<String> = userSettingDao.getSettingFlow(SettingKeys.USER_PHONE)
    .map { it ?: "" }

  val financialProfileFlow: Flow<com.example.model.FinancialSituationProfile> =
    userSettingDao.getSettingFlow(SettingKeys.FINANCIAL_SITUATION_PROFILE)
      .map { com.example.model.FinancialSituationProfile.fromJson(it) }

  val notifTransactionsFlow: Flow<Boolean> =
    userSettingDao.getSettingFlow(SettingKeys.NOTIF_TRANSACTIONS)
      .map { it != "false" }

  val notifDailyReminderFlow: Flow<Boolean> =
    userSettingDao.getSettingFlow(SettingKeys.NOTIF_DAILY_REMINDER)
      .map { it != "false" }

  val notifPreservationFlow: Flow<Boolean> =
    userSettingDao.getSettingFlow(SettingKeys.NOTIF_PRESERVATION)
      .map { it != "false" }

  suspend fun saveFinancialProfile(profile: com.example.model.FinancialSituationProfile) {
    userSettingDao.setSetting(UserSettingEntity(SettingKeys.FINANCIAL_SITUATION_PROFILE, profile.toJson()))
  }

  suspend fun setNotifSetting(key: String, enabled: Boolean) {
    userSettingDao.setSetting(UserSettingEntity(key, enabled.toString()))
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
