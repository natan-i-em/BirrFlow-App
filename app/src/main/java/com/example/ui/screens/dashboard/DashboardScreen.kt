package com.example.ui.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.CfoMetrics
import com.example.data.TransactionEntity
import com.example.domain.buildBankSnapshots
import com.example.model.EthiopianBank
import com.example.model.TransactionType
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.OutflowRed
import com.example.ui.theme.PaletteMidnight
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Data class to hold calculated metrics for each swipeable card
data class CarouselCardData(
  val title: String,
  val subtitle: String,
  val accentColor: Color,
  val balance: Double,
  val inflow: Double,
  val outflow: Double,
  val netFlow: Double,
  val isTotal: Boolean,
  val isEstimate: Boolean = false
)

@Composable
fun DashboardScreen(
  userName: String,
  selectedBank: EthiopianBank, // Kept for signature compatibility, but UI is now Universal
  accountNumber: String?,
  cfoMetrics: CfoMetrics,
  transactions: List<TransactionEntity>,
  isSyncing: Boolean,
  syncStatusMessage: String?,
  trialStatus: com.example.model.TrialStatus = com.example.model.TrialStatus(state = com.example.model.SubscriptionPlanState.TRIAL_ACTIVE, daysRemaining = 14, isPro = false),
  isBalanceVisible: Boolean = false,
  onToggleBalanceVisibility: () -> Unit = {},
  syncProgressPercentage: Float = 0f,
  onSyncSms: () -> Unit,
  onTransactionClick: (TransactionEntity) -> Unit,
  onViewAllTransactions: () -> Unit,
  onOpenSettings: () -> Unit = {},
  onOpenPaywall: () -> Unit = {}
) {
  val currentMonthLabel = remember {
    SimpleDateFormat("MMMM yyyy", Locale.US).format(Date())
  }
  val currentMonthKey = remember {
    SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
  }

  val linkedBanks = remember(transactions) {
    buildBankSnapshots(transactions).map { it.bank }
  }

  // Total card + one independent card per connected bank
  val carouselCards = remember(transactions, currentMonthKey, cfoMetrics) {
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    fun inCurrentMonth(tx: TransactionEntity) = monthFmt.format(Date(tx.date)) == currentMonthKey

    val snapshots = buildBankSnapshots(transactions)
    val cards = mutableListOf<CarouselCardData>()

    // ---- Card 1: total across every connected bank ----
    var totalIn = 0.0
    var totalOut = 0.0
    transactions.filter(::inCurrentMonth).forEach { tx ->
      if (tx.transactionType == TransactionType.CREDIT) totalIn += tx.amount
      else totalOut += tx.totalDeduction
    }

    val bankWord = if (snapshots.size == 1) "bank" else "banks"
    cards.add(
      CarouselCardData(
        title = "TOTAL AVAILABLE BALANCE",
        subtitle = if (snapshots.isEmpty()) "No banks connected yet"
        else "${snapshots.size} $bankWord connected · ${snapshots.joinToString(" · ") { it.bank.shortName }}",
        accentColor = InflowGreen,
        balance = if (snapshots.isEmpty()) cfoMetrics.currentBalance else snapshots.sumOf { it.balance },
        inflow = totalIn,
        outflow = totalOut,
        netFlow = totalIn - totalOut,
        isTotal = true,
        isEstimate = snapshots.any { it.isEstimate }
      )
    )

    // ---- One card per bank ----
    snapshots.forEach { snap ->
      var monthIn = 0.0
      var monthOut = 0.0
      transactions.filter { it.bankId == snap.bank.id && inCurrentMonth(it) }.forEach { tx ->
        if (tx.transactionType == TransactionType.CREDIT) monthIn += tx.amount
        else monthOut += tx.totalDeduction
      }
      cards.add(
        CarouselCardData(
          title = "${snap.bank.shortName} BALANCE",
          subtitle = "${snap.bank.displayName} · ${snap.txCount} txns",
          accentColor = snap.bank.primaryColor,
          balance = snap.balance,
          inflow = monthIn,
          outflow = monthOut,
          netFlow = monthIn - monthOut,
          isTotal = false,
          isEstimate = snap.isEstimate
        )
      )
    }
    cards
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onOpenSettings) {
            Icon(
              imageVector = Icons.Filled.Menu,
              contentDescription = "Open Settings Menu",
              tint = MaterialTheme.colorScheme.onBackground
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Column {
            Text(
              text = "Welcome back,",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = userName.ifBlank { "Account Holder" },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          com.example.ui.components.BirrFlowBrandLogo(showTagline = true)
        }
      }
    }

    if (!trialStatus.isPro) {
      item {
        FreeTrialCountdownBanner(
          trialStatus = trialStatus,
          onOpenPaywall = onOpenPaywall
        )
      }
    }

    item {
      // Swipeable Carousel
      HeroCfoFinancialCarousel(
        metrics = cfoMetrics,
        monthLabel = currentMonthLabel,
        cards = carouselCards,
        isBalanceVisible = isBalanceVisible,
        onToggleBalanceVisibility = onToggleBalanceVisibility
      )
    }

    item {
      SmsSyncStatusBanner(
        isSyncing = isSyncing,
        statusMessage = syncStatusMessage,
        syncProgressPercentage = syncProgressPercentage,
        onSyncSms = onSyncSms
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Recent Banking Transactions",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
          )
          Spacer(modifier = Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(PaletteSteelBlue)
              .padding(horizontal = 8.dp, vertical = 2.dp)
          ) {
            Text(
              text = "${transactions.size}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = PaletteWarmCream
            )
          }
        }

        TextButton(
          onClick = onViewAllTransactions,
          modifier = Modifier.testTag("dashboard_view_all_transactions_button")
        ) {
          Text("View All", color = InflowGreen, fontWeight = FontWeight.Bold)
        }
      }
    }

    if (transactions.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, PaletteSteelBlue.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(28.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              Icons.Filled.AccountBalance,
              contentDescription = null,
              tint = PalettePeriwinkle,
              modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("No transactions found.", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(
              "Tap 'Sync SMS' to scan device messages since Sep 11, 2025.",
              style = MaterialTheme.typography.bodySmall,
              color = PalettePeriwinkle
            )
          }
        }
      }
    } else {
      items(transactions.take(8)) { tx ->
        TransactionItemRow(
          transaction = tx,
          onClick = { onTransactionClick(tx) }
        )
      }
    }

    item {
      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UniversalBankHeaderBar(banks: List<EthiopianBank>) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
      .padding(horizontal = 14.dp, vertical = 10.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(InflowGreen.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(16.dp))
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "Universal Auto-Sync",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(InflowGreen))
          }
          Text(
            text = "Detecting transactions across all banks",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(horizontal = 8.dp, vertical = 4.dp)
      ) {
        Text(
          text = "${banks.size} Linked",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = InflowGreen
        )
      }
    }

    if (banks.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        banks.forEach { bank ->
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(bank.primaryColor.copy(alpha = 0.15f))
              .border(1.dp, bank.primaryColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
              .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(bank.primaryColor))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = bank.shortName,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = bank.primaryColor
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroCfoFinancialCarousel(
  metrics: CfoMetrics,
  monthLabel: String,
  cards: List<CarouselCardData>,
  isBalanceVisible: Boolean = true,
  onToggleBalanceVisibility: () -> Unit = {}
) {
  val pagerState = rememberPagerState(pageCount = { cards.size })

  Column(modifier = Modifier.fillMaxWidth()) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxWidth(),
      pageSpacing = 16.dp
    ) { page ->
      val card = cards[page]

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(
            width = 1.dp,
            color = if (card.isTotal) PaletteSteelBlue.copy(alpha = 0.5f) else card.accentColor.copy(alpha = 0.5f),
            shape = RoundedCornerShape(24.dp)
          )
          .padding(20.dp)
      ) {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = card.title,
                  style = MaterialTheme.typography.labelSmall,
                  letterSpacing = 1.sp,
                  color = if (card.isTotal) PalettePeriwinkle else card.accentColor,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                  onClick = onToggleBalanceVisibility,
                  modifier = Modifier.size(24.dp)
                ) {
                  Icon(
                    imageVector = if (isBalanceVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = "Toggle Balance Privacy",
                    tint = PalettePeriwinkle,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (isBalanceVisible) "${if (card.isEstimate) "~" else ""}ETB ${"%,.2f".format(card.balance)}" else "ETB ••••••",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(card.accentColor.copy(alpha = 0.15f))
                .border(1.dp, card.accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = card.accentColor, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = monthLabel,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = card.accentColor
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, InflowGreen.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(14.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = "Inflow", tint = InflowGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Income", style = MaterialTheme.typography.labelSmall, color = InflowGreen, fontWeight = FontWeight.Bold)
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (isBalanceVisible) "+ETB ${"%,.2f".format(card.inflow)}" else "+ETB ••••••",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, OutflowRed.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(14.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = "Outflow", tint = OutflowRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Expenses", style = MaterialTheme.typography.labelSmall, color = OutflowRed, fontWeight = FontWeight.Bold)
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (isBalanceVisible) "-ETB ${"%,.2f".format(card.outflow)}" else "-ETB ••••••",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (isBalanceVisible) "Net Flow: ${if (card.netFlow >= 0) "+" else ""}ETB ${"%,.2f".format(card.netFlow)}" else "Net Flow: ETB ••••••",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = if (card.netFlow >= 0) InflowGreen else OutflowRed
            )

            if (card.isTotal) {
              Text(
                text = "Runway: ~${metrics.runwayDays} days",
                style = MaterialTheme.typography.bodySmall,
                color = PalettePeriwinkle
              )
            } else {
              Text(
                text = card.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = card.accentColor,
                maxLines = 1
              )
            }
          }

          // Total card: which banks are connected
          if (card.isTotal) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = card.subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = PalettePeriwinkle,
              maxLines = 2
            )
          }
        }
      }
    }

    // Animated Swipe Indicators (Only show if there are multiple cards)
    if (cards.size > 1) {
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
      ) {
        repeat(cards.size) { iteration ->
          val isSelected = pagerState.currentPage == iteration
          val color = if (isSelected) cards[iteration].accentColor else PaletteSteelBlue.copy(alpha = 0.4f)
          val width = if (isSelected) 18.dp else 6.dp

          Box(
            modifier = Modifier
              .padding(horizontal = 3.dp)
              .height(6.dp)
              .width(width)
              .clip(RoundedCornerShape(3.dp))
              .background(color)
          )
        }
      }
    }
  }
}

@Composable
private fun SmsSyncStatusBanner(
  isSyncing: Boolean,
  statusMessage: String?,
  syncProgressPercentage: Float = 0f,
  onSyncSms: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, PaletteSteelBlue.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
      .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(InflowGreen.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
          ) {
            if (isSyncing) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), color = InflowGreen, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Filled.MarkEmailRead, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(18.dp))
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("Live SMS Sync", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InflowGreen)
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(PaletteSteelBlue.copy(alpha = 0.5f))
                  .padding(horizontal = 4.dp, vertical = 1.dp)
              ) {
                Text("Since Sep 11, 2025", fontSize = 9.sp, color = PaletteWarmCream, fontWeight = FontWeight.Bold)
              }
            }
            Text(
              text = statusMessage ?: "Active • Monitoring banking transactions",
              style = MaterialTheme.typography.bodySmall,
              color = PalettePeriwinkle,
              maxLines = 1
            )
          }
        }
        IconButton(onClick = onSyncSms, modifier = Modifier.size(36.dp).testTag("dashboard_sync_sms_button")) {
          Icon(Icons.Filled.Refresh, contentDescription = "Sync", tint = InflowGreen, modifier = Modifier.size(20.dp))
        }
      }

      if (isSyncing) {
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
          progress = { if (syncProgressPercentage > 0f) syncProgressPercentage else 0.85f },
          modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape),
          color = InflowGreen,
          trackColor = PaletteSteelBlue.copy(alpha = 0.3f)
        )
      }
    }
  }
}

@Composable
fun TransactionItemRow(transaction: TransactionEntity, onClick: () -> Unit) {
  val isCredit = transaction.transactionType == TransactionType.CREDIT
  val bank = EthiopianBank.fromId(transaction.bankId)
  val category = transaction.transactionCategory

  val displayName = if (isCredit) {
    transaction.senderName?.takeIf { it.isNotBlank() && !it.contains("Branch Deposit", ignoreCase = true) }
      ?: transaction.recipientName
      ?: "Inflow Deposit"
  } else {
    transaction.recipientName ?: "Payment"
  }

  val dateStr = remember(transaction.date) {
    SimpleDateFormat("MMM d • h:mm a", Locale.US).format(Date(transaction.date))
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .padding(14.dp)
      .testTag("transaction_item_${transaction.id}")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(category.color.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = displayName,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1
            )
            if (transaction.isReceiptVerified) {
              Spacer(modifier = Modifier.width(4.dp))
              Icon(Icons.Filled.CheckCircle, contentDescription = "Verified", tint = InflowGreen, modifier = Modifier.size(14.dp))
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = bank.shortName,
              style = MaterialTheme.typography.labelSmall,
              color = bank.primaryColor,
              fontWeight = FontWeight.Bold
            )
            Text(text = " • $dateStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (transaction.totalFees > 0.0) {
            Text(
              text = "Fee: ETB ${"%,.2f".format(transaction.totalFees)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 10.sp
            )
          }
        }
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "${if (isCredit) "+" else "-"} ETB ${"%,.2f".format(transaction.amount)}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (isCredit) InflowGreen else MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = category.displayName,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun FreeTrialCountdownBanner(
  trialStatus: com.example.model.TrialStatus,
  onOpenPaywall: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(com.example.ui.theme.BrandNavy)
      .border(1.dp, com.example.ui.theme.BrandGold, RoundedCornerShape(16.dp))
      .clickable(onClick = onOpenPaywall)
      .padding(14.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(com.example.ui.theme.BrandGold.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Filled.Star, contentDescription = null, tint = com.example.ui.theme.BrandGold, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = if (trialStatus.daysRemaining > 0) "Free Trial: ${trialStatus.daysRemaining} days remaining" else "Free Trial Expired",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = com.example.ui.theme.BrandIvory
          )
          Text(
            text = "Tap to view BirrFlow Pro plans & CBE transfer details",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = com.example.ui.theme.BrandLightGray
          )
        }
      }

      Button(
        onClick = onOpenPaywall,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.BrandGold),
        modifier = Modifier.height(32.dp)
      ) {
        Text("Upgrade", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = com.example.ui.theme.BrandCharcoal)
      }
    }
  }
}