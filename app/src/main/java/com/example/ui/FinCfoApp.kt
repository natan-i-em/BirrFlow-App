package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.EthiopianBank
import com.example.ui.components.ReceiptDetailDialog
import com.example.ui.screens.analytics.AiCfoAnalyticsScreen
import com.example.ui.screens.budget.BudgetScreen
import com.example.ui.screens.chat.CfoChatScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.settings.ProfileSettingsScreen
import com.example.ui.screens.transactions.TransactionsScreen
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.OutflowRed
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
  val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
  val userName by viewModel.userName.collectAsStateWithLifecycle()
  val userPhone by viewModel.userPhone.collectAsStateWithLifecycle()
  val monthlyBudget by viewModel.monthlyBudget.collectAsStateWithLifecycle()
  val financialProfile by viewModel.financialProfile.collectAsStateWithLifecycle()
  val notifTransactions by viewModel.notifTransactions.collectAsStateWithLifecycle()
  val notifDailyReminder by viewModel.notifDailyReminder.collectAsStateWithLifecycle()
  val notifPreservation by viewModel.notifPreservation.collectAsStateWithLifecycle()
  val allNotifications by viewModel.allNotifications.collectAsStateWithLifecycle()
  val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
  val isBalanceVisible by viewModel.isBalanceVisible.collectAsStateWithLifecycle()
  val customBudgets by viewModel.customBudgets.collectAsStateWithLifecycle()
  val customGoals by viewModel.customGoals.collectAsStateWithLifecycle()
  val trialStatus by viewModel.trialStatus.collectAsStateWithLifecycle()

  var showPaywallModal by remember { mutableStateOf(false) }
  var showAdminPanelModal by remember { mutableStateOf(false) }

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
        Text("Pecuno", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PaletteWarmCream)
        Spacer(modifier = Modifier.height(8.dp))
        androidx.compose.material3.CircularProgressIndicator(color = InflowGreen, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
      }
    }
  } else if (!isAuthenticated!!) {
    // 2. Auth Flow: Google Sign-in / Login / Sign-up with Firebase
    com.example.ui.screens.auth.AuthScreen(
      onAuthSuccess = { email, name, avatar ->
        viewModel.authenticateUser(email, name, avatar)
      }
    )
  } else if (userEmail.equals("natnaelworkneh34@gmail.com", ignoreCase = true) || userEmail.equals("admin@pecuno.com", ignoreCase = true)) {
    // 3B. Dedicated Admin Portal for natnaelworkneh34@gmail.com
    com.example.ui.screens.admin.AdminPanelRoute(
      onBack = { viewModel.signOut(context) }
    )
  } else if (!isOnboarded!!) {
    // 3. First-run Onboarding
    OnboardingScreen(
      onComplete = { syncRealData ->
        viewModel.completeOnboarding(EthiopianBank.CBE, syncRealData)
      }
    )
  } else {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
      drawerState = drawerState,
      drawerContent = {
        ModalDrawerSheet(
          modifier = Modifier.width(300.dp),
          drawerContainerColor = MaterialTheme.colorScheme.surface,
          drawerContentColor = MaterialTheme.colorScheme.onSurface
        ) {
          BirrFlowDrawerContent(
            userName = userName,
            userPhone = userPhone,
            userEmail = userEmail,
            onNavigate = { tab ->
              scope.launch { drawerState.close() }
              viewModel.setNavTab(tab)
            },
            onSignOut = {
              scope.launch { drawerState.close() }
              viewModel.signOut(context)
            }
          )
        }
      }
    ) {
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
              selected = activeTab == FinNavTab.NOTIFICATIONS,
              onClick = { viewModel.setNavTab(FinNavTab.NOTIFICATIONS) },
              icon = {
                if (unreadNotificationCount > 0) {
                  androidx.compose.material3.BadgedBox(
                    badge = {
                      androidx.compose.material3.Badge {
                        Text(if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString())
                      }
                    }
                  ) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Alerts")
                  }
                } else {
                  Icon(Icons.Filled.Notifications, contentDescription = "Alerts")
                }
              },
              label = { Text("Alerts", fontSize = 10.sp, maxLines = 1) },
              colors = navItemColors,
              modifier = Modifier.testTag("nav_tab_notifications")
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
          }
        }
      ) { innerPadding ->
        val mainSwipeableTabs = remember {
          listOf(
            FinNavTab.DASHBOARD,
            FinNavTab.NOTIFICATIONS,
            FinNavTab.BUDGET,
            FinNavTab.AI_CFO,
            FinNavTab.ASK_CFO
          )
        }
        val pagerState = rememberPagerState(pageCount = { mainSwipeableTabs.size })

        LaunchedEffect(activeTab) {
          val targetIdx = mainSwipeableTabs.indexOf(activeTab)
          if (targetIdx >= 0 && pagerState.currentPage != targetIdx) {
            pagerState.animateScrollToPage(targetIdx)
          }
        }

        LaunchedEffect(pagerState.currentPage) {
          val newTab = mainSwipeableTabs[pagerState.currentPage]
          if (newTab != activeTab && mainSwipeableTabs.contains(activeTab)) {
            viewModel.setNavTab(newTab)
          }
        }

        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(innerPadding)
        ) {
          if (mainSwipeableTabs.contains(activeTab)) {
            HorizontalPager(
              state = pagerState,
              modifier = Modifier.fillMaxSize()
            ) { page ->
              when (mainSwipeableTabs[page]) {
                FinNavTab.DASHBOARD -> DashboardScreen(
                  userName = userName,
                  selectedBank = selectedBank,
                  accountNumber = accountNumber,
                  cfoMetrics = cfoMetrics,
                  transactions = allTransactions,
                  isSyncing = isSyncing,
                  syncStatusMessage = syncStatusMessage,
                  trialStatus = trialStatus,
                  isBalanceVisible = isBalanceVisible,
                  onToggleBalanceVisibility = { viewModel.toggleBalanceVisibility() },
                  onSyncSms = { viewModel.syncDeviceSms() },
                  onTransactionClick = { viewModel.selectTransaction(it) },
                  onViewAllTransactions = {
                    viewModel.setNavTab(FinNavTab.TRANSACTIONS)
                  },
                  onOpenSettings = {
                    scope.launch { drawerState.open() }
                  },
                  onOpenPaywall = { showPaywallModal = true }
                )

                FinNavTab.NOTIFICATIONS -> NotificationsScreen(
                  notifications = allNotifications,
                  unreadCount = unreadNotificationCount,
                  onMarkAsRead = { viewModel.markNotificationAsRead(it) },
                  onMarkAllAsRead = { viewModel.markAllNotificationsAsRead() },
                  onClearAll = { viewModel.clearAllNotifications() }
                )

                FinNavTab.BUDGET -> BudgetScreen(
                  monthlyBudget = monthlyBudget,
                  cfoMetrics = cfoMetrics,
                  transactions = allTransactions,
                  customBudgets = customBudgets,
                  customGoals = customGoals,
                  onAddBudgetItem = { viewModel.addBudgetItem(it) },
                  onUpdateBudgetItem = { viewModel.updateBudgetItem(it) },
                  onDeleteBudgetItem = { viewModel.deleteBudgetItem(it) },
                  onAddGoalItem = { viewModel.addGoalItem(it) },
                  onDeleteGoalItem = { viewModel.deleteGoalItem(it) }
                )

                FinNavTab.AI_CFO -> AiCfoAnalyticsScreen(
                  cfoMetrics = cfoMetrics,
                  transactions = allTransactions,
                  selectedBank = selectedBank,
                  geminiReport = geminiAuditReport,
                  isAuditLoading = isAuditLoading,
                  customBudgets = customBudgets,
                  customGoals = customGoals,
                  onGenerateAudit = { viewModel.generateGeminiCfoAudit() }
                )

                FinNavTab.ASK_CFO -> CfoChatScreen(
                  chatMessages = chatMessages,
                  isSending = isChatSending,
                  cfoMetrics = cfoMetrics,
                  selectedBank = selectedBank,
                  onSendMessage = { viewModel.sendChatMessage(it) }
                )

                else -> {}
              }
            }
          } else {
            when (activeTab) {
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

              FinNavTab.SETTINGS -> ProfileSettingsScreen(
                userName = userName,
                userPhone = userPhone,
                userEmail = userEmail,
                accountNumber = accountNumber,
                selectedBank = selectedBank,
                appLanguage = appLanguage,
                trialStatus = trialStatus,
                isSyncing = isSyncing,
                onUpdateProfileDetails = { name, phone, account ->
                  viewModel.updateProfileDetails(name, phone, account)
                },
                onSelectLanguage = { viewModel.setAppLanguage(it) },
                onOpenPaywall = { showPaywallModal = true },
                onSyncSms = { viewModel.syncDeviceSms() },
                onClearTransactions = { viewModel.clearAllTransactions() },
                onResetAllData = { viewModel.resetAllData() },
                onSignOut = { viewModel.signOut(context) }
              )

              else -> {}
            }
          }

          // Paywall Modal
          if (showPaywallModal) {
            com.example.ui.components.BirrFlowPaywallModal(
              trialStatus = trialStatus,
              onDismiss = { showPaywallModal = false },
              onSubmitReceipt = { uri, plan -> viewModel.submitPaymentReceipt(uri, plan) }
            )
          }

          // Admin Panel Screen Modal
          if (showAdminPanelModal) {
            com.example.ui.screens.admin.AdminPanelRoute(
              onBack = { showAdminPanelModal = false }
            )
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
}

@Composable
private fun BirrFlowDrawerContent(
  userName: String,
  userPhone: String,
  userEmail: String,
  onNavigate: (FinNavTab) -> Unit,
  onSignOut: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface)
  ) {
    // Drawer Header Box (Harmonized Theme Background)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(20.dp)
    ) {
      Column {
        com.example.ui.components.BirrFlowBrandLogo(showTagline = true)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = userName.ifBlank { "Account Holder" },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = userPhone.ifBlank { userEmail.ifBlank { "+251 931 418 513" } },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Premium • Simple • In Control",
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Navigation Menu Items
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      DrawerMenuItem(
        icon = Icons.Filled.QueryStats,
        label = "Financial Analytics",
        onClick = { onNavigate(FinNavTab.AI_CFO) }
      )
      DrawerMenuItem(
        icon = Icons.AutoMirrored.Filled.Chat,
        label = "Ask AI CFO",
        onClick = { onNavigate(FinNavTab.ASK_CFO) }
      )
      DrawerMenuItem(
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        label = "Transaction History",
        onClick = { onNavigate(FinNavTab.TRANSACTIONS) }
      )
      DrawerMenuItem(
        icon = Icons.Filled.Notifications,
        label = "Alerts & Notifications",
        onClick = { onNavigate(FinNavTab.NOTIFICATIONS) }
      )
      DrawerMenuItem(
        icon = Icons.Filled.Settings,
        label = "Settings & Preferences",
        onClick = { onNavigate(FinNavTab.SETTINGS) }
      )

      androidx.compose.material3.HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant
      )

      DrawerMenuItem(
        icon = Icons.Filled.Logout,
        label = "Log Out",
        tint = OutflowRed,
        onClick = onSignOut
      )
    }
  }
}

@Composable
private fun DrawerMenuItem(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    Spacer(modifier = Modifier.width(16.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = tint
    )
  }
}