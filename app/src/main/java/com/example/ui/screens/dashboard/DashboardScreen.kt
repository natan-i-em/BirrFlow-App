package com.example.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.example.model.EthiopianBank
import com.example.model.TransactionType
import com.example.ui.components.MonthlyComparisonBarChart
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.OutflowRed
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteMidnight
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
  userName: String,
  selectedBank: EthiopianBank,
  accountNumber: String?,
  cfoMetrics: CfoMetrics,
  transactions: List<TransactionEntity>,
  isSyncing: Boolean,
  syncStatusMessage: String?,
  onSyncSms: () -> Unit,
  onTransactionClick: (TransactionEntity) -> Unit,
  onViewAllTransactions: () -> Unit
) {
  // Current calendar month label & stats
  val currentMonthLabel = remember {
    SimpleDateFormat("MMMM yyyy", Locale.US).format(Date())
  }
  val currentMonthKey = remember {
    SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
  }

  val currentMonthStats = remember(transactions, currentMonthKey, cfoMetrics) {
    val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
    var inFlow = 0.0
    var outFlow = 0.0
    var foundAny = false
    transactions.forEach { tx ->
      if (fmt.format(Date(tx.date)) == currentMonthKey) {
        foundAny = true
        if (tx.transactionType == TransactionType.CREDIT) {
          inFlow += tx.amount
        } else {
          outFlow += tx.totalDeduction
        }
      }
    }
    if (foundAny) {
      Triple(inFlow, outFlow, inFlow - outFlow)
    } else {
      Triple(cfoMetrics.monthlyInflow, cfoMetrics.monthlyOutflow, cfoMetrics.netCashflow)
    }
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
      // User Greeting Header with Google account name & Brand Crest
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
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

        // App Brand Logo Crest
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Filled.Speed, contentDescription = "CFO", tint = InflowGreen, modifier = Modifier.size(20.dp))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text("BirrFlow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Bank Header Bar: Only current selected bank
      BankHeaderBar(
        selectedBank = selectedBank,
        accountNumber = accountNumber
      )
    }

    item {
      // Hero Personal CFO Financial Card - Current Month Only
      HeroCfoFinancialCard(
        metrics = cfoMetrics,
        monthLabel = currentMonthLabel,
        inflow = currentMonthStats.first,
        outflow = currentMonthStats.second,
        netFlow = currentMonthStats.third
      )
    }

    item {
      // SMS Sync & Live Listener Status Banner with Sep 11, 2025 start date tag
      SmsSyncStatusBanner(
        isSyncing = isSyncing,
        statusMessage = syncStatusMessage,
        onSyncSms = onSyncSms
      )
    }

    item {
      // Recent Transactions Header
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

@Composable
private fun BankHeaderBar(
  selectedBank: EthiopianBank,
  accountNumber: String?
) {
  // Current Selected Bank Badge
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
      .padding(horizontal = 14.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(CircleShape)
          .background(selectedBank.primaryColor),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = selectedBank.shortName.take(3),
          color = Color.White,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 11.sp
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = selectedBank.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.width(6.dp))
          // Active sync green dot
          Box(
            modifier = Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(InflowGreen)
          )
        }
        Text(
          text = if (!accountNumber.isNullOrBlank()) "Acc: $accountNumber • Connected" else "Acc: Not linked • Auto-syncing SMS",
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
        text = selectedBank.shortName,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = selectedBank.primaryColor
      )
    }
  }
}

@Composable
private fun HeroCfoFinancialCard(
  metrics: CfoMetrics,
  monthLabel: String,
  inflow: Double,
  outflow: Double,
  netFlow: Double
) {
  var isExpanded by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, PaletteSteelBlue.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
      .clickable { isExpanded = !isExpanded }
      .padding(20.dp)
  ) {
    Column {
      // Top Row: Balance Header & Current Month Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "AVAILABLE BALANCE",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.sp,
            color = PalettePeriwinkle,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "ETB ${"%,.2f".format(metrics.currentBalance)}",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }

        // Current Month Tag (No filter dropdown)
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(InflowGreen.copy(alpha = 0.15f))
            .border(1.dp, InflowGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Filled.CalendarMonth,
              contentDescription = null,
              tint = InflowGreen,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = monthLabel,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = InflowGreen
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Inflow & Outflow Stat Cards for Current Month
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Inflow Pill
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
            text = "+ETB ${"%,.2f".format(inflow)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }

        // Outflow Pill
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
            text = "-ETB ${"%,.2f".format(outflow)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Net Cashflow & Runway footer
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Net Flow: ${if (netFlow >= 0) "+" else ""}ETB ${"%,.2f".format(netFlow)}",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          color = if (netFlow >= 0) InflowGreen else OutflowRed
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Runway: ~${metrics.runwayDays} days",
            style = MaterialTheme.typography.bodySmall,
            color = PalettePeriwinkle
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (isExpanded) "▲" else "▼",
            fontSize = 10.sp,
            color = InflowGreen
          )
        }
      }

      // Interactive Expandable Financial Insights Drawer
      androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PaletteMidnight.copy(alpha = 0.7f))
            .border(1.dp, PaletteSteelBlue.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(14.dp)
        ) {
          Text(
            text = "💡 Real-Time Financial Intelligence",
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = PaletteWarmCream
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "• Statutory Fee Leakage: ETB ${"%,.2f".format(metrics.totalFeeLeakage)} deducted by CBE (15% VAT & 5% Disaster Recovery).",
            fontSize = 11.sp,
            color = PalettePeriwinkle
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "• Average Daily Burn: ETB ${"%,.2f".format(metrics.dailyBurnRate)} / day.",
            fontSize = 11.sp,
            color = PalettePeriwinkle
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "• Liquidity Status: ${if (metrics.runwayDays > 60) "Safe & Healthy Reserve (Hedging recommended)" else "Tight Cashflow (Batching transfers recommended)"}.",
            fontSize = 11.sp,
            color = InflowGreen,
            fontWeight = FontWeight.Medium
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
            Text(
              text = "Live SMS Sync",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = InflowGreen
            )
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

      IconButton(
        onClick = onSyncSms,
        modifier = Modifier.size(36.dp).testTag("dashboard_sync_sms_button")
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = "Sync", tint = InflowGreen, modifier = Modifier.size(20.dp))
      }
    }
  }
}

@Composable
fun TransactionItemRow(
  transaction: TransactionEntity,
  onClick: () -> Unit
) {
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
