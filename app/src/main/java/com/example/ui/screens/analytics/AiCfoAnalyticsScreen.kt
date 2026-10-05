package com.example.ui.screens.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AnalyticsTimeFilter
import com.example.ai.BudgetRuleBuffer
import com.example.ai.CfoMetrics
import com.example.ai.PersonalCfoEngine
import com.example.ai.SafeToSpend
import com.example.ai.SafeToSpendHealth
import com.example.ai.VelocityForecast
import com.example.data.TransactionEntity
import com.example.model.EthiopianBank
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.Marigold
import com.example.ui.theme.OutflowRed
import kotlin.math.max

enum class AnalyticsSegment(val label: String, val shortDesc: String, val icon: ImageVector) {
  SAFE_TO_SPEND("Safe to Spend", "Liquidity", Icons.Filled.Security),
  BUDGET_BUFFER("50/30/20 Buffer", "Rule Alignment", Icons.Filled.Percent),
  PLAIN_TEXT_QUANT("Plain-Text Quant", "Forecasts", Icons.Filled.Speed)
}

enum class SafeToSpendPace(val label: String) {
  DAILY("Day to Day"),
  WEEKLY("Week by Week"),
  MONTHLY("Month by Month")
}

@Composable
fun AiCfoAnalyticsScreen(
  cfoMetrics: CfoMetrics,
  transactions: List<TransactionEntity>,
  selectedBank: EthiopianBank,
  geminiReport: String?,
  isAuditLoading: Boolean,
  onGenerateAudit: () -> Unit
) {
  var selectedSegment by remember { mutableStateOf(AnalyticsSegment.SAFE_TO_SPEND) }
  var selectedFilter by remember { mutableStateOf(AnalyticsTimeFilter.MONTH) }
  var selectedPace by remember { mutableStateOf(SafeToSpendPace.DAILY) }

  // Filter transactions according to selected time window (3 Days, Week, Monthly, Yearly, All Time)
  val periodTransactions = remember(transactions, selectedFilter) {
    PersonalCfoEngine.filterTransactionsByPeriod(transactions, selectedFilter)
  }

  // Calculate period financial metrics
  var periodInflow = 0.0
  var periodOutflow = 0.0
  var periodFees = 0.0
  val categoryMap = mutableMapOf<TransactionCategory, Double>()
  val payeeMap = mutableMapOf<String, Pair<Double, Int>>()

  for (tx in periodTransactions) {
    if (tx.transactionType == TransactionType.CREDIT) {
      periodInflow += tx.amount
    } else {
      periodOutflow += tx.totalDeduction
      periodFees += tx.totalFees
      categoryMap[tx.transactionCategory] = (categoryMap[tx.transactionCategory] ?: 0.0) + tx.totalDeduction
      val payee = tx.recipientName ?: "Direct Payment"
      val existing = payeeMap[payee] ?: Pair(0.0, 0)
      payeeMap[payee] = Pair(existing.first + tx.amount, existing.second + 1)
    }
  }

  val periodNet = periodInflow - periodOutflow
  val periodSavingsRate = if (periodInflow > 0.0) ((periodNet / periodInflow) * 100.0) else 0.0

  // 7-day trailing spend for weekly safe-to-spend progress
  val trailing7DaysSpend = remember(transactions) {
    val weekAgo = System.currentTimeMillis() - (7L * 24L * 60L * 60L * 1000L)
    transactions.filter { (it.date >= weekAgo || it.timestamp >= weekAgo) && it.transactionType != TransactionType.CREDIT }
      .sumOf { it.totalDeduction }
  }

  val safeToSpend = cfoMetrics.safeToSpend

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // 1. Header with Screen Title & Live Bank Sync Status
    item {
      AnalyticsHeader(bankName = selectedBank.displayName)
    }

    // 2. Filtration Bar: 3 Days, Week, Monthly, Yearly, All Time
    item {
      TimeFilterSegmentBar(
        selectedFilter = selectedFilter,
        onFilterSelected = { selectedFilter = it }
      )
    }

    // 3. Segmented Delivery: Page 1 (Safe-to-Spend), Page 2 (50/30/20 Buffer), Page 3 (Plain-Text Quant)
    item {
      SegmentSelectorBar(
        selectedSegment = selectedSegment,
        onSegmentSelected = { selectedSegment = it }
      )
    }

    // Segment 1: Safe-to-Spend Status (Immediate Liquidity Only)
    if (selectedSegment == AnalyticsSegment.SAFE_TO_SPEND) {
      item {
        SafeToSpendCard(
          safeToSpend = safeToSpend,
          selectedPace = selectedPace,
          onPaceSelected = { selectedPace = it },
          trailing7DaysSpend = trailing7DaysSpend,
          currentBalance = cfoMetrics.currentBalance
        )
      }

      item {
        AffordabilitySimulator(
          currentBalance = cfoMetrics.currentBalance,
          dailySafe = safeToSpend.dailySafe,
          weeklySafe = safeToSpend.weeklySafe
        )
      }

      item {
        RunwayMetricCard(
          runwayDays = cfoMetrics.runwayDays,
          dailyBurnRate = cfoMetrics.dailyBurnRate,
          currentBalance = cfoMetrics.currentBalance
        )
      }
    }

    // Segment 2: 50/30/20 Buffer Status (Budget Rule Alignment Only)
    if (selectedSegment == AnalyticsSegment.BUDGET_BUFFER) {
      item {
        BudgetBufferSection(budgetBuffer = cfoMetrics.budgetBuffer)
      }

      item {
        AutomaticReceiptCategorizationCard()
      }
    }

    // Segment 3: Plain-Text Analytics (Deep Dives, Trends, Velocity & Quantitative Forecasts)
    if (selectedSegment == AnalyticsSegment.PLAIN_TEXT_QUANT) {
      // Quantitative Forecasting Preservation Alert
      item {
        PreservationAlertCard(velocityForecast = cfoMetrics.velocityForecast)
      }

      // Period Performance KPIs (Inflow, Outflow, Net, Fee Leakage)
      item {
        PeriodPerformanceGrid(
          periodInflow = periodInflow,
          periodOutflow = periodOutflow,
          periodNet = periodNet,
          periodSavingsRate = periodSavingsRate,
          periodFees = periodFees,
          filterLabel = selectedFilter.label,
          txCount = periodTransactions.size
        )
      }

      // Spending by Category (Conversational M3 breakdown)
      if (categoryMap.isNotEmpty()) {
        item {
          CategoryBreakdownSection(
            categoryMap = categoryMap,
            totalOutflow = periodOutflow
          )
        }
      }

      // Top Payees
      if (payeeMap.isNotEmpty()) {
        item {
          TopPayeesSection(payeeMap = payeeMap)
        }
      }

      // AI CFO Strategic Audit Report
      item {
        AiCfoAuditSection(
          report = geminiReport,
          isLoading = isAuditLoading,
          onGenerate = onGenerateAudit
        )
      }
    }

    item {
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

// ─────────────────────────────────────────────────────────────
// Components & Subsections
// ─────────────────────────────────────────────────────────────

@Composable
private fun AnalyticsHeader(bankName: String) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "Financial Analytics",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = "Safe-to-Spend & cashflow metrics from $bankName",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(InflowGreen.copy(alpha = 0.12f))
          .padding(horizontal = 10.dp, vertical = 5.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(7.dp)
              .clip(CircleShape)
              .background(InflowGreen)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Live Ledger",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = InflowGreen
          )
        }
      }
    }
  }
}

@Composable
private fun TimeFilterSegmentBar(
  selectedFilter: AnalyticsTimeFilter,
  onFilterSelected: (AnalyticsTimeFilter) -> Unit
) {
  LazyRow(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    items(AnalyticsTimeFilter.entries) { filter ->
      val isSelected = filter == selectedFilter
      val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200)
      )
      val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(200)
      )

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(20.dp))
          .background(bgColor)
          .border(
            width = 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(20.dp)
          )
          .clickable { onFilterSelected(filter) }
          .padding(horizontal = 16.dp, vertical = 9.dp)
          .testTag("filter_${filter.name.lowercase()}"),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = filter.label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
          color = textColor
        )
      }
    }
  }
}

@Composable
private fun SegmentSelectorBar(
  selectedSegment: AnalyticsSegment,
  onSegmentSelected: (AnalyticsSegment) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .padding(4.dp),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    AnalyticsSegment.entries.forEach { segment ->
      val isSelected = segment == selectedSegment
      val bgColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = tween(200)
      )
      val textColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200)
      )

      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .background(bgColor)
          .border(
            width = if (isSelected) 1.dp else 0.dp,
            color = if (isSelected) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
            shape = RoundedCornerShape(10.dp)
          )
          .clickable { onSegmentSelected(segment) }
          .padding(vertical = 10.dp)
          .testTag("segment_${segment.name.lowercase()}"),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = segment.icon,
            contentDescription = null,
            tint = if (isSelected) InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = segment.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            fontSize = 11.sp
          )
        }
      }
    }
  }
}

@Composable
private fun SafeToSpendCard(
  safeToSpend: SafeToSpend,
  selectedPace: SafeToSpendPace,
  onPaceSelected: (SafeToSpendPace) -> Unit,
  trailing7DaysSpend: Double,
  currentBalance: Double
) {
  val healthColor = when (safeToSpend.health) {
    SafeToSpendHealth.EXCELLENT -> InflowGreen
    SafeToSpendHealth.MODERATE -> Marigold
    SafeToSpendHealth.TIGHT -> OutflowRed
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      // Header: Shield Icon + Health Status
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(healthColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = healthColor, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Safe-to-Spend Status",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "Strict 20% Absolute Reserve Rule",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(healthColor.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Text(
            text = safeToSpend.health.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = healthColor
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Algorithm Formula Callout Box
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(12.dp)
      ) {
        Column {
          Text(
            text = "Algorithm 1: Safe-to-Spend Formula",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = InflowGreen
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Safe_to_Spend = Balance - Upcoming Liabilities (Bills/Equb) - (Balance × 0.20)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Current Balance: ${birr(currentBalance)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            Text("20% Reserve: -${birr(safeToSpend.protectedReserve)}", style = MaterialTheme.typography.labelSmall, color = InflowGreen, fontWeight = FontWeight.Bold)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("Bills/Equb: -${birr(safeToSpend.upcomingLiabilities)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Safe Spend Pool: ${birr(safeToSpend.discretionaryPool)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Pace Selector: Day to Day | Week by Week | Month by Month
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        SafeToSpendPace.entries.forEach { pace ->
          val isSelected = pace == selectedPace
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
              .clickable { onPaceSelected(pace) }
              .padding(vertical = 8.dp)
              .testTag("pace_${pace.name.lowercase()}"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = pace.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
              color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 11.sp
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Hero Amount & Breakdown based on Selected Pace
      when (selectedPace) {
        SafeToSpendPace.DAILY -> {
          Column {
            Text(
              text = "Day-to-Day Safe Limit",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = birr(safeToSpend.dailySafe),
              style = MaterialTheme.typography.headlineLarge,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "You can spend up to this amount each day while locking your 20% emergency reserve (${birr(safeToSpend.protectedReserve)}) and bills.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        SafeToSpendPace.WEEKLY -> {
          val weekLimit = safeToSpend.weeklySafe.coerceAtLeast(1.0)
          val progress = (trailing7DaysSpend / weekLimit).toFloat().coerceIn(0f, 1f)

          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom
            ) {
              Column {
                Text(
                  text = "Week-by-Week Safe Allowance",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = birr(safeToSpend.weeklySafe),
                  style = MaterialTheme.typography.headlineLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "7-Day Outflow",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = birr(trailing7DaysSpend),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (trailing7DaysSpend > weekLimit) OutflowRed else MaterialTheme.colorScheme.onSurface
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
              color = if (trailing7DaysSpend > weekLimit) OutflowRed else InflowGreen,
              trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = if (trailing7DaysSpend <= weekLimit) {
                "Pacing well! You have ${birr(weekLimit - trailing7DaysSpend)} remaining for this 7-day sprint."
              } else {
                "Pacing hot! You exceeded this week's safe velocity by ${birr(trailing7DaysSpend - weekLimit)}."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        SafeToSpendPace.MONTHLY -> {
          Column {
            Text(
              text = "Month-by-Month Safe-to-Spend Pool",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = birr(safeToSpend.monthlySafe),
              style = MaterialTheme.typography.headlineLarge,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Locked 20% Absolute Reserve:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = birr(safeToSpend.protectedReserve),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = healthColor
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Upcoming Known Liabilities (Bills/Equb):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = birr(safeToSpend.upcomingLiabilities),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Algorithm Recommendation Tip
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(12.dp)
      ) {
        Row(verticalAlignment = Alignment.Top) {
          Icon(Icons.Filled.Info, contentDescription = null, tint = healthColor, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = safeToSpend.tip,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }
    }
  }
}

@Composable
private fun AffordabilitySimulator(
  currentBalance: Double,
  dailySafe: Double,
  weeklySafe: Double
) {
  var testAmountStr by remember { mutableStateOf("") }
  val testAmount = testAmountStr.toDoubleOrNull() ?: 0.0

  val sampleChips = listOf(250.0, 500.0, 1500.0, 5000.0)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Can I Afford This? (Simulator)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Test any expense against your Safe-to-Spend limits in real-time",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Input Field
      OutlinedTextField(
        value = testAmountStr,
        onValueChange = { testAmountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
        label = { Text("Expense Amount (ETB)") },
        placeholder = { Text("e.g. 500") },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("affordability_input"),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Quick Chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        sampleChips.forEach { amount ->
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .clickable { testAmountStr = amount.toInt().toString() }
              .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "ETB ${amount.toInt()}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      // Verdict Card if amount entered
      if (testAmount > 0.0) {
        Spacer(modifier = Modifier.height(14.dp))

        val remaining = currentBalance - testAmount
        val reserve20 = currentBalance * 0.20
        val maxSafeDiscretionary = (currentBalance - 2000.0 - reserve20).coerceAtLeast(0.0)

        val (verdictColor, verdictIcon, verdictText) = when {
          testAmount <= dailySafe -> Triple(
            InflowGreen,
            Icons.Filled.CheckCircle,
            "Safe to Spend! This easily fits into today's daily allowance of ${birr(dailySafe)} with zero impact on your 20% reserve."
          )
          testAmount <= weeklySafe -> Triple(
            Marigold,
            Icons.Filled.Info,
            "Moderate Pace: Exceeds today's single-day limit, but remains safe within your weekly budget of ${birr(weeklySafe)}."
          )
          testAmount <= maxSafeDiscretionary -> Triple(
            Marigold,
            Icons.Filled.Info,
            "Requires Planning: Consumes part of your monthly safe discretionary allowance (${birr(maxSafeDiscretionary)}), but keeps your mandatory 20% emergency reserve (${birr(reserve20)}) 100% intact."
          )
          remaining >= reserve20 -> Triple(
            OutflowRed,
            Icons.Filled.ErrorOutline,
            "Caution: Dips into funds earmarked for upcoming bills/equb, though leaves your 20% reserve intact."
          )
          else -> Triple(
            OutflowRed,
            Icons.Filled.ErrorOutline,
            "Warning / Reserve Breach: This purchase breaches your mandatory 20% emergency reserve (${birr(reserve20)}). Postpone or split into installments."
          )
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(verdictColor.copy(alpha = 0.12f))
            .border(1.dp, verdictColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(14.dp)
        ) {
          Row(verticalAlignment = Alignment.Top) {
            Icon(verdictIcon, contentDescription = null, tint = verdictColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = verdictText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Balance after purchase: ${birr(remaining)} • Locked 20% Reserve: ${birr(reserve20)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (remaining >= reserve20) InflowGreen else OutflowRed
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BudgetBufferSection(budgetBuffer: BudgetRuleBuffer) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Filled.Percent, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "50/30/20 Buffer Status",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "Budget Rule Alignment",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(InflowGreen.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Text(
            text = "Target: 50 / 30 / 20",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = InflowGreen
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // 1. Needs (50%)
      BudgetRuleCategoryCard(
        title = "Essential Needs",
        targetPct = 50.0,
        currentPct = budgetBuffer.needsPercentage,
        spentAmount = budgetBuffer.needsSpent,
        description = "Rent, groceries, utilities, wifi, airtime, transport, and bank charges",
        color = Color(0xFF0F766E)
      )

      Spacer(modifier = Modifier.height(10.dp))

      // 2. Wants (30%)
      BudgetRuleCategoryCard(
        title = "Discretionary Wants",
        targetPct = 30.0,
        currentPct = budgetBuffer.wantsPercentage,
        spentAmount = budgetBuffer.wantsSpent,
        description = "Coffee/macchiato, restaurant dining, entertainment, and retail shopping",
        color = Marigold
      )

      Spacer(modifier = Modifier.height(10.dp))

      // 3. Savings & Equb (20%)
      BudgetRuleCategoryCard(
        title = "Savings & Equb",
        targetPct = 20.0,
        currentPct = budgetBuffer.savingsPercentage,
        spentAmount = budgetBuffer.savingsEqubSpent,
        description = "Equb contributions, bank savings deposits, and absolute 20% emergency cushion",
        color = InflowGreen
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Plain-text conversational alignment verdict
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(12.dp)
      ) {
        Row(verticalAlignment = Alignment.Top) {
          Icon(Icons.Filled.Info, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = budgetBuffer.plainTextStatus,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }
    }
  }
}

@Composable
private fun BudgetRuleCategoryCard(
  title: String,
  targetPct: Double,
  currentPct: Double,
  spentAmount: Double,
  description: String,
  color: Color
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
      .padding(14.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(color)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "(Target: ${"%.0f".format(targetPct)}%)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Text(
          text = "${"%.1f".format(currentPct)}%",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = color
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      LinearProgressIndicator(
        progress = { (currentPct / 100.0).toFloat().coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(CircleShape),
        color = color,
        trackColor = MaterialTheme.colorScheme.surface
      )

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = description,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = birr(spentAmount),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }
  }
}

@Composable
private fun AutomaticReceiptCategorizationCard() {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Zero-Click Digital Receipt Ingestion",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "When you share a CBE digital receipt link via Android Intent, BirrFlow fetches the receipt text in the background, extracts the Payer, Receiver, Total Amount debited, and narrative Reason (e.g. 'wifi', 'macchiato', 'food', 'airtime', 'debt'). It automatically assigns the budget category to Needs, Wants, or Savings/Equb without requiring manual confirmation, continuously updating your 50/30/20 buffer.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 20.sp
      )
    }
  }
}

@Composable
private fun PreservationAlertCard(velocityForecast: VelocityForecast) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(OutflowRed.copy(alpha = 0.08f))
      .border(1.5.dp, OutflowRed.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(OutflowRed.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = OutflowRed, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Preservation Alert Triggered",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = OutflowRed
          )
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(OutflowRed)
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = "+${"%.0f".format(velocityForecast.velocityIncreasePercent)}% Velocity",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = velocityForecast.alertText,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Medium,
        lineHeight = 21.sp
      )
    }
  }
}

@Composable
private fun PeriodPerformanceGrid(
  periodInflow: Double,
  periodOutflow: Double,
  periodNet: Double,
  periodSavingsRate: Double,
  periodFees: Double,
  filterLabel: String,
  txCount: Int
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Period Performance ($filterLabel)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = "$txCount transactions",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Inflow Card
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
          .padding(16.dp)
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(InflowGreen.copy(alpha = 0.15f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("Inflow", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(birr(periodInflow), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InflowGreen)
        }
      }

      // Outflow Card
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
          .padding(16.dp)
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(OutflowRed.copy(alpha = 0.15f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = OutflowRed, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("Outflow", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(birr(periodOutflow), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = OutflowRed)
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Net Cashflow
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
          .padding(16.dp)
      ) {
        Column {
          Text("Net Cashflow", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = birr(periodNet),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (periodNet >= 0) InflowGreen else OutflowRed
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Savings: ${"%.0f".format(periodSavingsRate)}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // Bank Fee Leakage
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
          .padding(16.dp)
      ) {
        Column {
          Text("Fee Leakage", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = birr2(periodFees),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (periodFees > 0) Marigold else MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "VAT (15%) + Service",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
private fun RunwayMetricCard(
  runwayDays: Int,
  dailyBurnRate: Double,
  currentBalance: Double
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text("Financial Runway Buffer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "$runwayDays Days",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = if (runwayDays >= 60) InflowGreen else if (runwayDays >= 30) Marigold else OutflowRed
          )
        }

        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(
            text = "${birr(dailyBurnRate)} / day burn",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "At your current pace of ${birr(dailyBurnRate)} per day, your available balance of ${birr(currentBalance)} provides $runwayDays days of operating safety.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun CategoryBreakdownSection(
  categoryMap: Map<TransactionCategory, Double>,
  totalOutflow: Double
) {
  val safeTotal = totalOutflow.coerceAtLeast(1.0)
  val topCategories = categoryMap.entries.sortedByDescending { it.value }.take(5)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Text(
        text = "Where It Went",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(12.dp))

      topCategories.forEach { (category, amount) ->
        val pct = (amount / safeTotal * 100.0)
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(category.color)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = category.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "${"%.0f".format(pct)}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = birr(amount),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { (pct / 100f).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
              .fillMaxWidth()
              .height(5.dp)
              .clip(CircleShape),
            color = category.color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
          )
        }
      }
    }
  }
}

@Composable
private fun TopPayeesSection(
  payeeMap: Map<String, Pair<Double, Int>>
) {
  val topList = payeeMap.entries.sortedByDescending { it.value.first }.take(4)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Text(
        text = "Top Beneficiaries",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(12.dp))

      topList.forEach { entry ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = entry.key,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "${entry.value.second} transfers",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Text(
            text = birr(entry.value.first),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }
    }
  }
}

@Composable
private fun AiCfoAuditSection(
  report: String?,
  isLoading: Boolean,
  onGenerate: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(20.dp)
  ) {
    Column {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "AI CFO Strategic Audit",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Synthesized strategic review of your verified banking messages and tax leaks.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Spacer(modifier = Modifier.height(14.dp))

      when {
        isLoading -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text("Analyzing banking transactions with Gemini AI...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
          }
        }

        report == null -> {
          Button(
            onClick = onGenerate,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("generate_cfo_audit_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Generate AI CFO Audit Report", fontWeight = FontWeight.Bold)
          }
        }

        else -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(16.dp)
          ) {
            Text(
              text = report,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              lineHeight = 22.sp
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          OutlinedButton(
            onClick = onGenerate,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("regenerate_cfo_audit_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Refresh AI CFO Audit", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

// ─────────────────────────────────────────────────────────────
// Formatters
// ─────────────────────────────────────────────────────────────

private fun birr(value: Double) = "ETB " + "%,.0f".format(value)
private fun birr2(value: Double) = "ETB " + "%,.2f".format(value)
