package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BirrFlowApplication
import com.example.ai.ChatMessage
import com.example.ai.CfoMetrics
import com.example.ai.GeminiCfoClient
import com.example.ai.PersonalCfoEngine
import com.example.data.TransactionEntity
import com.example.model.EthiopianBank
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.model.TransactionType

enum class FinNavTab(val label: String) {
  DASHBOARD("Dashboard"),
  TRANSACTIONS("Transactions"),
  BUDGET("Budget"),
  AI_CFO("Analytics"),
  ASK_CFO("Ask CFO"),
  SETTINGS("Settings")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as BirrFlowApplication
  private val repository = app.repository
  private val smsSyncManager = app.smsSyncManager
  private val scraperService = app.receiptScraperService
  private val geminiClient = GeminiCfoClient()

  val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val selectedBank: StateFlow<EthiopianBank> = repository.selectedBankFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EthiopianBank.CBE)

  val accountNumber: StateFlow<String?> = repository.accountNumberFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val isOnboarded: StateFlow<Boolean?> = repository.isOnboardedFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  val isAuthenticated: StateFlow<Boolean?> = repository.isAuthenticatedFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  val userEmail: StateFlow<String> = repository.userEmailFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

  val userAvatar: StateFlow<String?> = repository.userAvatarFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val monthlyBudget: StateFlow<Double> = repository.monthlyBudgetFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 25000.0)

  val themeMode: StateFlow<String> = repository.themeModeFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "LIGHT")

  val userName: StateFlow<String> = repository.userNameFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

  val userPhone: StateFlow<String> = repository.userPhoneFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

  val financialProfile: StateFlow<com.example.model.FinancialSituationProfile> = repository.financialProfileFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.model.FinancialSituationProfile())

  val notifTransactions: StateFlow<Boolean> = repository.notifTransactionsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

  val notifDailyReminder: StateFlow<Boolean> = repository.notifDailyReminderFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

  val notifPreservation: StateFlow<Boolean> = repository.notifPreservationFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

  // Derived CFO metrics factoring in declared recurring bills
  val cfoMetrics: StateFlow<CfoMetrics> = combine(allTransactions, monthlyBudget, financialProfile) { txList, budget, profile ->
    PersonalCfoEngine.computeMetrics(txList, budget, profile.totalDeclaredBills)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PersonalCfoEngine.computeMetrics(emptyList()))

  // UI Navigation & Filters
  private val _activeTab = MutableStateFlow(FinNavTab.DASHBOARD)
  val activeTab: StateFlow<FinNavTab> = _activeTab.asStateFlow()

  private val _selectedTransaction = MutableStateFlow<TransactionEntity?>(null)
  val selectedTransaction: StateFlow<TransactionEntity?> = _selectedTransaction.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _filterType = MutableStateFlow("ALL") // ALL, CREDIT, DEBIT, FEES, VERIFIED
  val filterType: StateFlow<String> = _filterType.asStateFlow()

  private val _selectedHeatmapDayKey = MutableStateFlow<String?>(null)
  val selectedHeatmapDayKey: StateFlow<String?> = _selectedHeatmapDayKey.asStateFlow()

  // Status & Progress states
  private val _isSyncing = MutableStateFlow(false)
  val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

  private val _syncStatusMessage = MutableStateFlow<String?>("SMS Live Listener Active (Since Sep 11, 2025)")
  val syncStatusMessage: StateFlow<String?> = _syncStatusMessage.asStateFlow()

  private val _isScrapingInProgress = MutableStateFlow(false)
  val isScrapingInProgress: StateFlow<Boolean> = _isScrapingInProgress.asStateFlow()

  private val _geminiAuditReport = MutableStateFlow<String?>(null)
  val geminiAuditReport: StateFlow<String?> = _geminiAuditReport.asStateFlow()

  private val _isAuditLoading = MutableStateFlow(false)
  val isAuditLoading: StateFlow<Boolean> = _isAuditLoading.asStateFlow()

  // Multi-turn Gemini Chatbot State
  private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
    listOf(
      ChatMessage(
        sender = "model",
        text = "Hello! I am your BirrFlow Live AI Personal CFO. I analyze your actual Ethiopian banking transactions from SMS and verified receipts starting from September 11, 2025. Ask me anything about your balance, transfer fees, counterparties, or budget runway!"
      )
    )
  )
  val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

  private val _isChatSending = MutableStateFlow(false)
  val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

  // Actions
  fun setNavTab(tab: FinNavTab) {
    _activeTab.value = tab
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun setFilterType(filter: String) {
    _filterType.value = filter
  }

  fun selectTransaction(transaction: TransactionEntity?) {
    _selectedTransaction.value = transaction
  }

  fun selectHeatmapDay(dateKey: String?) {
    _selectedHeatmapDayKey.value = dateKey
  }

  fun setThemeMode(mode: String) {
    viewModelScope.launch {
      repository.setThemeMode(mode)
    }
  }

  fun updateUserName(name: String) {
    viewModelScope.launch {
      repository.setUserName(name)
    }
  }

  fun updateUserPhone(phone: String) {
    viewModelScope.launch {
      repository.setUserPhone(phone)
    }
  }

  fun saveFinancialProfile(profile: com.example.model.FinancialSituationProfile) {
    viewModelScope.launch {
      repository.saveFinancialProfile(profile)
    }
  }

  fun setMonthlyBudget(budget: Double) {
    viewModelScope.launch {
      repository.setMonthlyBudget(budget)
    }
  }

  fun setNotificationSetting(key: String, enabled: Boolean) {
    viewModelScope.launch {
      repository.setNotifSetting(key, enabled)
    }
  }

  fun updateProfileDetails(
    name: String,
    phone: String,
    accountNum: String,
    budget: Double
  ) {
    viewModelScope.launch {
      repository.setUserName(name)
      repository.setUserPhone(phone)
      repository.setAccountNumber(accountNum)
      repository.setMonthlyBudget(budget)
    }
  }

  fun clearAllTransactions() {
    viewModelScope.launch {
      repository.clearAllTransactions()
    }
  }

  fun resetAllData() {
    viewModelScope.launch {
      repository.resetAllData()
    }
  }

  fun selectBank(bank: EthiopianBank) {
    viewModelScope.launch {
      repository.setSelectedBank(bank)
    }
  }

  fun authenticateUser(email: String, name: String, avatarUrl: String?) {
    viewModelScope.launch {
      repository.setAuthenticated(true, email, name, avatarUrl)
    }
  }

  fun signOut(context: android.content.Context? = null) {
    viewModelScope.launch {
      context?.let { com.example.auth.FirebaseAuthManager.signOut(it) }
      repository.signOut()
      _activeTab.value = FinNavTab.DASHBOARD
    }
  }

  fun completeOnboarding(bank: EthiopianBank, syncRealData: Boolean = true, customAccount: String? = null) {
    viewModelScope.launch {
      repository.setSelectedBank(bank)
      if (!customAccount.isNullOrBlank()) {
        repository.setAccountNumber(customAccount.trim())
      }
      repository.setOnboarded(true)
      if (syncRealData) {
        syncDeviceSms()
      }
    }
  }

  fun syncDeviceSms() {
    viewModelScope.launch {
      _isSyncing.value = true
      _syncStatusMessage.value = "Fetching ${selectedBank.value.shortName} SMS since Sep 11, 2025..."
      try {
        val imported = smsSyncManager.scanDeviceSmsInbox(selectedBank.value)
        _syncStatusMessage.value = if (imported > 0) "Synced $imported real transactions" else "Active • No new SMS since Sep 11, 2025"
      } catch (e: Exception) {
        _syncStatusMessage.value = "Sync error: ${e.message}"
      } finally {
        _isSyncing.value = false
      }
    }
  }

  fun verifyAndScrapeTransaction(transaction: TransactionEntity) {
    if (transaction.receiptUrl.isNullOrBlank()) return
    viewModelScope.launch {
      _isScrapingInProgress.value = true
      try {
        val scraped = scraperService.verifyAndScrape(
          receiptUrl = transaction.receiptUrl,
          recipientName = transaction.recipientName,
          senderName = transaction.senderName,
          type = transaction.transactionType
        )
        val cat = scraperService.determineCategoryFromScrape(scraped, transaction.transactionType)
        repository.updateReceiptDetails(
          id = transaction.id,
          isVerified = scraped.isVerified,
          ref = scraped.referenceId,
          reason = scraped.narrativeReason,
          category = cat.name,
          senderName = scraped.senderFullName,
          receiverName = scraped.receiverFullName
        )
        _selectedTransaction.value = transaction.copy(
          isReceiptVerified = scraped.isVerified,
          receiptRef = scraped.referenceId,
          receiptReason = scraped.narrativeReason,
          category = cat.name,
          senderName = scraped.senderFullName ?: transaction.senderName,
          recipientName = scraped.receiverFullName ?: transaction.recipientName
        )
      } catch (_: Exception) {
      } finally {
        _isScrapingInProgress.value = false
      }
    }
  }

  fun handleSharedReceiptUrl(sharedText: String) {
    val urlRegex = Regex("""https?://[^\s]+""")
    val match = urlRegex.find(sharedText)
    val url = match?.value ?: sharedText.trim()
    if (!url.startsWith("http")) return

    viewModelScope.launch {
      _isScrapingInProgress.value = true
      try {
        val scraped = scraperService.verifyAndScrape(
          receiptUrl = url,
          type = TransactionType.DEBIT
        )
        val cat = scraperService.determineCategoryFromScrape(scraped, TransactionType.DEBIT)

        val existing = repository.allTransactions.firstOrNull()?.find { it.receiptUrl == url }
        if (existing != null) {
          repository.updateReceiptDetails(
            id = existing.id,
            isVerified = scraped.isVerified,
            ref = scraped.referenceId,
            reason = scraped.narrativeReason,
            category = cat.name,
            senderName = scraped.senderFullName,
            receiverName = scraped.receiverFullName
          )
        } else {
          val newTx = TransactionEntity(
            date = System.currentTimeMillis(),
            amount = 250.0,
            bankProvider = "CBE",
            bankId = "cbe",
            bankName = "Commercial Bank of Ethiopia",
            accountNumber = accountNumber.value ?: "1****2219",
            recipientName = scraped.receiverFullName ?: scraped.counterpartyDetails,
            senderName = scraped.senderFullName ?: userName.value.ifBlank { "Account Holder" },
            type = "DEBIT",
            serviceFee = 1.0,
            vatFee = 0.15,
            disasterRecoveryFee = 0.05,
            totalDeduction = 251.20,
            balanceAfter = 38512.57,
            receiptUrl = url,
            receiptRef = scraped.referenceId,
            receiptReason = scraped.narrativeReason,
            isReceiptVerified = scraped.isVerified,
            category = cat.name,
            rawSms = "Shared digital CBE bank receipt: $url"
          )
          repository.insertTransaction(newTx)
        }
      } catch (_: Exception) {
      } finally {
        _isScrapingInProgress.value = false
      }
    }
  }

  fun updateCategory(id: Long, categoryName: String) {
    viewModelScope.launch {
      repository.updateCategory(id, categoryName)
      val current = _selectedTransaction.value
      if (current != null && current.id == id) {
        _selectedTransaction.value = current.copy(category = categoryName)
      }
    }
  }

  fun generateGeminiCfoAudit() {
    viewModelScope.launch {
      _isAuditLoading.value = true
      val summary = PersonalCfoEngine.formatSummaryForGemini(
        metrics = cfoMetrics.value,
        bankName = selectedBank.value.displayName,
        transactions = allTransactions.value
      )
      val audit = geminiClient.generateCfoAudit(
        financialSummary = summary,
        metrics = cfoMetrics.value
      )
      _geminiAuditReport.value = audit
      _isAuditLoading.value = false
    }
  }

  fun sendChatMessage(userText: String) {
    if (userText.isBlank() || _isChatSending.value) return
    viewModelScope.launch {
      val userMsg = ChatMessage(sender = "user", text = userText.trim())
      _chatMessages.value = _chatMessages.value + userMsg
      _isChatSending.value = true

      val summary = PersonalCfoEngine.formatSummaryForGemini(
        metrics = cfoMetrics.value,
        bankName = selectedBank.value.displayName,
        transactions = allTransactions.value
      )
      val response = geminiClient.sendMultiTurnChat(
        history = _chatMessages.value,
        newUserMessage = userMsg.text,
        financialContext = summary,
        metrics = cfoMetrics.value
      )

      val cfoReply = ChatMessage(sender = "model", text = response)
      _chatMessages.value = _chatMessages.value + cfoReply
      _isChatSending.value = false
    }
  }
}
