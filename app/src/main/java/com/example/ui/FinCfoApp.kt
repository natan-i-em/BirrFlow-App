package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ReceiptDetailDialog
import com.example.ui.screens.analytics.AiCfoAnalyticsScreen
import com.example.ui.screens.budget.BudgetScreen
import com.example.ui.screens.chat.CfoChatScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.settings.ProfileSettingsScreen
import com.example.ui.screens.transactions.TransactionsScreen
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import kotlinx.coroutines.launch

@Composable
fun FinCfoApp(
  viewModel: MainViewModel
) {
  val isOnboarded by viewModel.isOnboarded.collectAsStateWithLifecycle()
  val isAuthenticated by viewModel.isAuthenticated.collectAsStateWithLifecycle()
  val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val selectedBank by viewModel.selectedBank.collectAsStateWithLifecycle()
  val accountNumber by viewModel.accountNumber.collectAsStateWithLifecycle()
  val cfoMetrics by viewModel.cfoMetrics.collectAsStateWithLifecycle()
  val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
  val selectedTransaction by viewModel.selectedTransaction.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val filterType by viewModel.filterType.collectAsStateWithLifecycle()
  val selectedHeatmapDayKey by viewModel.selectedHeatmapDayKey.collectAsStateWithLifecycle()
  val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
  val syncStatusMessage by viewModel.syncStatusMessage.collectAsStateWithLifecycle()
  val isScrapingInProgress by viewModel.isScrapingInProgress.collectAsStateWithLifecycle()
  val geminiAuditReport by viewModel.geminiAuditReport.collectAsStateWithLifecycle()
  val isAuditLoading by viewModel.isAuditLoading.collectAsStateWithLifecycle()
  val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
  val isChatSending by viewModel.isChatSending.collectAsStateWithLifecycle()
  val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
  val userName by viewModel.userName.collectAsStateWithLifecycle()
  val userPhone by viewModel.userPhone.collectAsStateWithLifecycle()
  val monthlyBudget by viewModel.monthlyBudget.collectAsStateWithLifecycle()
  val financialProfile by viewModel.financialProfile.collectAsStateWithLifecycle()
  val notifTransactions by viewModel.notifTransactions.collectAsStateWithLifecycle()
  val notifDailyReminder by viewModel.notifDailyReminder.collectAsStateWithLifecycle()
  val notifPreservation by viewModel.notifPreservation.collectAsStateWithLifecycle()

  val context = androidx.compose.ui.platform.LocalContext.current

  // Handle back button on secondary tabs to safely return to Dashboard
  BackHandler(enabled = activeTab != FinNavTab.DASHBOARD) {
    viewModel.setNavTab(FinNavTab.DASHBOARD)
  }

  // 1. Initial State Loading Guard: Prevents onboarding flash on launch
  if (isOnboarded == null || isAuthenticated == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
          modifier = Modifier
            .size(72.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(InflowGreen),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(36.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("BirrFlow", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PaletteWarmCream)
        Spacer(modifier = Modifier.height(8.dp))
        androidx.compose.material3.CircularProgressIndicator(color = InflowGreen, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
      }
    }
  } else if (!isAuthenticated!!) {
    // 2. Auth Flow: Google Sign-in / Login / Sign-up with Firebase
    com.example.ui.screens.auth.AuthScreen(
      onAuthSuccess = { email, name, avatar ->
        viewModel.authenticateUser(email, name, avatar)
      },
      onSkip = {
        viewModel.authenticateUser("guest@birrflow.et", "Guest User", null)
      }
    )
  } else if (!isOnboarded!!) {
    // 3. First-run Onboarding
    OnboardingScreen(
      onComplete = { bank, syncRealData, customAccount ->
        viewModel.completeOnboarding(bank, syncRealData, customAccount)
      }
    )
  } else {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      bottomBar = {
        val navItemColors = NavigationBarItemDefaults.colors(
          selectedIconColor = InflowGreen,
          selectedTextColor = InflowGreen,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          indicatorColor = InflowGreen.copy(alpha = 0.15f)
        )

        NavigationBar(
          containerColor = MaterialTheme.colorScheme.surface,
          tonalElevation = 6.dp
        ) {
          NavigationBarItem(
            selected = activeTab == FinNavTab.DASHBOARD,
            onClick = { viewModel.setNavTab(FinNavTab.DASHBOARD) },
            icon = { Icon(Icons.Filled.AccountBalance, contentDescription = "Home") },
            label = { Text("Home", fontSize = 10.sp, maxLines = 1) },
            colors = navItemColors,
            modifier = Modifier.testTag("nav_tab_dashboard")
          )

          NavigationBarItem(
            selected = activeTab == FinNavTab.TRANSACTIONS,
            onClick = { viewModel.setNavTab(FinNavTab.TRANSACTIONS) },
            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Txns") },
            label = { Text("Txns", fontSize = 10.sp, maxLines = 1) },
            colors = navItemColors,
            modifier = Modifier.testTag("nav_tab_transactions")
          )

          NavigationBarItem(
            selected = activeTab == FinNavTab.BUDGET,
            onClick = { viewModel.setNavTab(FinNavTab.BUDGET) },
            icon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = "Budget") },
            label = { Text("Budget", fontSize = 10.sp, maxLines = 1) },
            colors = navItemColors,
            modifier = Modifier.testTag("nav_tab_budget")
          )

          NavigationBarItem(
            selected = activeTab == FinNavTab.AI_CFO,
            onClick = { viewModel.setNavTab(FinNavTab.AI_CFO) },
            icon = { Icon(Icons.Filled.QueryStats, contentDescription = "Analytics") },
            label = { Text("Analytics", fontSize = 10.sp, maxLines = 1) },
            colors = navItemColors,
            modifier = Modifier.testTag("nav_tab_ai_cfo")
          )

          NavigationBarItem(
            selected = activeTab == FinNavTab.ASK_CFO,
            onClick = { viewModel.setNavTab(FinNavTab.ASK_CFO) },
            icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Ask CFO") },
            label = { Text("Ask CFO", fontSize = 10.sp, maxLines = 1) },
            colors = navItemColors,
            modifier = Modifier.testTag("nav_tab_ask_cfo")
          )

          NavigationBarItem(
            selected = activeTab == FinNavTab.SETTINGS,
            onClick = { viewModel.setNavTab(FinNavTab.SETTINGS) },
            icon = { Icon(Icons.Filled.Settings, contentDescription = "Settings") },
            label = { Text("Settings", fontSize = 10.sp, maxLines = 1) },
            colors = navItemColors,
            modifier = Modifier.testTag("nav_tab_settings")
          )
        }
      }
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(innerPadding)
      ) {
        // Direct, solid page switcher with smooth Crossfade
        Crossfade(
          targetState = activeTab,
          label = "main_content_crossfade",
          modifier = Modifier.fillMaxSize()
        ) { currentScreen ->
          when (currentScreen) {
            FinNavTab.DASHBOARD -> DashboardScreen(
              userName = userName,
              selectedBank = selectedBank,
              accountNumber = accountNumber,
              cfoMetrics = cfoMetrics,
              transactions = allTransactions,
              isSyncing = isSyncing,
              syncStatusMessage = syncStatusMessage,
              onSyncSms = { viewModel.syncDeviceSms() },
              onTransactionClick = { viewModel.selectTransaction(it) },
              onViewAllTransactions = {
                viewModel.setNavTab(FinNavTab.TRANSACTIONS)
              }
            )

            FinNavTab.TRANSACTIONS -> TransactionsScreen(
              transactions = allTransactions,
              searchQuery = searchQuery,
              filterType = filterType,
              dailyPnlMap = cfoMetrics.dailyPnlMap,
              selectedHeatmapDayKey = selectedHeatmapDayKey,
              onSearchChange = { viewModel.setSearchQuery(it) },
              onFilterChange = { viewModel.setFilterType(it) },
              onTransactionClick = { viewModel.selectTransaction(it) },
              onSelectHeatmapDay = { viewModel.selectHeatmapDay(it) }
            )

            FinNavTab.BUDGET -> BudgetScreen(
              monthlyBudget = monthlyBudget,
              cfoMetrics = cfoMetrics,
              transactions = allTransactions,
              financialProfile = financialProfile,
              selectedBank = selectedBank,
              accountNumber = accountNumber,
              onUpdateBudget = { viewModel.setMonthlyBudget(it) },
              onNavigateToSettings = {
                viewModel.setNavTab(FinNavTab.SETTINGS)
              }
            )

            FinNavTab.AI_CFO -> AiCfoAnalyticsScreen(
              cfoMetrics = cfoMetrics,
              transactions = allTransactions,
              selectedBank = selectedBank,
              geminiReport = geminiAuditReport,
              isAuditLoading = isAuditLoading,
              onGenerateAudit = { viewModel.generateGeminiCfoAudit() }
            )

            FinNavTab.ASK_CFO -> CfoChatScreen(
              chatMessages = chatMessages,
              isSending = isChatSending,
              cfoMetrics = cfoMetrics,
              selectedBank = selectedBank,
              onSendMessage = { viewModel.sendChatMessage(it) }
            )

            FinNavTab.SETTINGS -> ProfileSettingsScreen(
              userName = userName,
              userPhone = userPhone,
              userEmail = userEmail,
              accountNumber = accountNumber,
              selectedBank = selectedBank,
              themeMode = themeMode,
              isSyncing = isSyncing,
              monthlyBudget = monthlyBudget,
              financialProfile = financialProfile,
              notifTransactions = notifTransactions,
              notifDailyReminder = notifDailyReminder,
              notifPreservation = notifPreservation,
              onUpdateProfileDetails = { name, phone, account, budget ->
                viewModel.updateProfileDetails(name, phone, account, budget)
              },
              onSelectBank = { viewModel.selectBank(it) },
              onSelectThemeMode = { viewModel.setThemeMode(it) },
              onSaveFinancialProfile = { viewModel.saveFinancialProfile(it) },
              onSetNotifSetting = { key, enabled -> viewModel.setNotificationSetting(key, enabled) },
              onSyncSms = { viewModel.syncDeviceSms() },
              onClearTransactions = { viewModel.clearAllTransactions() },
              onResetAllData = { viewModel.resetAllData() },
              onSignOut = { viewModel.signOut(context) }
            )
          }
        }

        // Transaction Detail Modal
        if (selectedTransaction != null) {
          ReceiptDetailDialog(
            transaction = selectedTransaction!!,
            onDismiss = { viewModel.selectTransaction(null) },
            onVerifyScrape = { viewModel.verifyAndScrapeTransaction(it) },
            onChangeCategory = { id, cat -> viewModel.updateCategory(id, cat) },
            isScrapingInProgress = isScrapingInProgress
          )
        }
      }
    }
  }
}
