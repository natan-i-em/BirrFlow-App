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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ai.AnalyticsTimeFilter
import com.example.ai.CfoMetrics
import com.example.ai.PeriodPatternAnalysis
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

// ─────────────────────────────────────────────────────────────
// Type scale (one place, so every screen section reads the same)
//
//   Screen title   headlineMedium · Bold
//   Hero number    displaySmall   · Bold
//   Section title  titleMedium    · SemiBold
//   Row label      bodyMedium     · Normal
//   Row value      bodyMedium     · SemiBold
//   Explanation    bodySmall      · muted
//   Caption        labelMedium    · muted
// ─────────────────────────────────────────────────────────────

private val CardShape = RoundedCornerShape(20.dp)
private val InnerShape = RoundedCornerShape(12.dp)

enum class AnalyticsSegment(val label: String, val shortDesc: String) {
  SAFE_TO_SPEND("Safe to spend", "What you can spend"),
  PLAIN_TEXT_QUANT("Insights", "Where your money goes")
}

enum class SafeToSpendPace(val label: String) {
  DAILY("Today"),
  WEEKLY("This week"),
  MONTHLY("This month")
}

private data class PeriodSummary(
  val inflow: Double,
  val outflow: Double,
  val fees: Double,
  val categories: Map<TransactionCategory, Double>,
  val payees: Map<String, Pair<Double, Int>>
) {
  val net: Double get() = inflow - outflow
  val savingsRate: Double get() = if (inflow > 0.0) net / inflow * 100.0 else 0.0
}

private fun summarize(transactions: List<TransactionEntity>): PeriodSummary {
  var inflow = 0.0
  var outflow = 0.0
  var fees = 0.0
  val categories = mutableMapOf<TransactionCategory, Double>()
  val payees = mutableMapOf<String, Pair<Double, Int>>()
  for (tx in transactions) {
    if (PersonalCfoEngine.isSelfTransfer(tx)) continue
    if (tx.transactionType == TransactionType.CREDIT) {
      inflow += tx.amount
    } else {
      outflow += tx.totalDeduction
      fees += tx.totalFees
      categories[tx.transactionCategory] = (categories[tx.transactionCategory] ?: 0.0) + tx.totalDeduction
      val payee = tx.recipientName ?: tx.senderName ?: "Direct payment"
      val existing = payees[payee] ?: Pair(0.0, 0)
      payees[payee] = Pair(existing.first + tx.amount, existing.second + 1)
    }
  }
  return PeriodSummary(inflow, outflow, fees, categories, payees)
}

// ─────────────────────────────────────────────────────────────
// Screen
// ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCfoAnalyticsScreen(
  cfoMetrics: CfoMetrics,
  transactions: List<TransactionEntity>,
  selectedBank: EthiopianBank,
  geminiReport: String?,
  isAuditLoading: Boolean,
  customBudgets: List<com.example.model.BudgetItem> = emptyList(),
  customGoals: List<com.example.model.GoalItem> = emptyList(),
  onGenerateAudit: () -> Unit
) {
  val context = LocalContext.current
  var selectedSegment by remember { mutableStateOf(AnalyticsSegment.SAFE_TO_SPEND) }
  var selectedFilter by remember { mutableStateOf(AnalyticsTimeFilter.MONTH) }
  var selectedPace by remember { mutableStateOf(SafeToSpendPace.DAILY) }
  var selectedCategoryForInspector by remember { mutableStateOf<TransactionCategory?>(null) }

  val periodTransactions = remember(transactions, selectedFilter) {
    PersonalCfoEngine.filterTransactionsByPeriod(transactions, selectedFilter)
  }
  val summary = remember(periodTransactions) { summarize(periodTransactions) }

  val priorCategoryMap = remember(transactions, selectedFilter) {
    val map = mutableMapOf<TransactionCategory, Double>()
    for (tx in PersonalCfoEngine.filterTransactionsByPriorPeriod(transactions, selectedFilter)) {
      if (tx.transactionType == TransactionType.DEBIT) {
        map[tx.transactionCategory] = (map[tx.transactionCategory] ?: 0.0) + tx.totalDeduction
      }
    }
    map
  }

  val patternAnalysis = remember(transactions, selectedFilter) {
    PersonalCfoEngine.computePeriodComparison(transactions, selectedFilter)
  }

  val trailing7DaysSpend = remember(transactions) {
    val weekAgo = System.currentTimeMillis() - (7L * 24L * 60L * 60L * 1000L)
    transactions
      .filter { (it.date >= weekAgo || it.timestamp >= weekAgo) && it.transactionType != TransactionType.CREDIT }
      .sumOf { it.totalDeduction }
  }

  val safeToSpend = cfoMetrics.safeToSpend

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp)
  ) {
    item {
      ScreenHeader(
        bankName = selectedBank.displayName,
        onShare = {
          val shareText = buildString {
            appendLine("BirrFlow summary")
            appendLine("${selectedFilter.label} · ${selectedBank.displayName}")
            appendLine()
            appendLine("Balance: ${etb(cfoMetrics.currentBalance)}")
            appendLine("Money in: ${etb(summary.inflow)}")
            appendLine("Money out: ${etb(summary.outflow)}")
            appendLine("Net: ${etb(summary.net)}")
            appendLine("Saved: ${String.format(Locale.US, "%.0f", summary.savingsRate)}% of income")
            appendLine("Your balance lasts about ${cfoMetrics.runwayDays} days at ${etb(cfoMetrics.dailyBurnRate)} a day")
          }
          val sendIntent = android.content.Intent().apply {
            action = android.content.Intent.ACTION_SEND
            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
          }
          context.startActivity(android.content.Intent.createChooser(sendIntent, "Share summary"))
        }
      )
    }

    item {
      SegmentedControl(
        options = AnalyticsSegment.entries,
        selected = selectedSegment,
        label = { it.label },
        tag = { "segment_${it.name.lowercase()}" },
        onSelect = { selectedSegment = it }
      )
    }

    // ── Safe to spend ──────────────────────────────────────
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
        RunwayCard(
          runwayDays = cfoMetrics.runwayDays,
          dailyBurnRate = cfoMetrics.dailyBurnRate,
          currentBalance = cfoMetrics.currentBalance
        )
      }
      item {
        AffordabilityCard(
          currentBalance = cfoMetrics.currentBalance,
          dailySafe = safeToSpend.dailySafe,
          weeklySafe = safeToSpend.weeklySafe
        )
      }
    }

    // ── Insights ───────────────────────────────────────────
    if (selectedSegment == AnalyticsSegment.PLAIN_TEXT_QUANT) {
      item {
        TimeFilterRow(selected = selectedFilter, onSelect = { selectedFilter = it })
      }

      if (cfoMetrics.velocityForecast.alertText.isNotBlank() &&
        cfoMetrics.velocityForecast.velocityIncreasePercent > 0.0
      ) {
        item { SpendingAlertCard(cfoMetrics.velocityForecast) }
      }

      item {
        CashflowCard(
          summary = summary,
          filterLabel = selectedFilter.label,
          txCount = periodTransactions.size
        )
      }

      item { ComparisonCard(patternAnalysis) }

      if (summary.categories.isNotEmpty()) {
        item {
          CategoriesCard(
            categoryMap = summary.categories,
            priorCategoryMap = priorCategoryMap,
            totalOutflow = summary.outflow,
            onSelectCategory = { selectedCategoryForInspector = it }
          )
        }
      }

      if (summary.payees.isNotEmpty()) {
        item { TopPayeesCard(summary.payees) }
      }

      if (customBudgets.isNotEmpty() || customGoals.isNotEmpty()) {
        item {
          BudgetsAndGoalsCard(
            customBudgets = customBudgets,
            customGoals = customGoals,
            transactions = transactions
          )
        }
      }

      item {
        ReviewCard(
          report = geminiReport,
          isLoading = isAuditLoading,
          onGenerate = onGenerateAudit
        )
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }

  // Category detail sheet
  selectedCategoryForInspector?.let { cat ->
    val matchingTxs = remember(periodTransactions, cat) {
      periodTransactions.filter { it.transactionCategory == cat }
    }
    val catSpend = matchingTxs.sumOf { it.totalDeduction }

    ModalBottomSheet(onDismissRequest = { selectedCategoryForInspector = null }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CategoryIcon(cat, size = 40)
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = cat.displayName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "${etb(catSpend)} · ${matchingTxs.size} ${if (matchingTxs.size == 1) "payment" else "payments"} · ${selectedFilter.label}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (matchingTxs.isEmpty()) {
          Text(
            text = "No payments in this category for this period.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          LazyColumn(modifier = Modifier.fillMaxHeight(0.6f)) {
            items(matchingTxs, key = { it.id }) { tx ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = tx.recipientName ?: tx.senderName ?: "Direct payment",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${tx.bankProvider} · " +
                            SimpleDateFormat("MMM d, h:mm a", Locale.US)
                              .format(Date(if (tx.date > 0) tx.date else tx.timestamp)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = etb(tx.totalDeduction),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}

// ─────────────────────────────────────────────────────────────
// Building blocks
// ─────────────────────────────────────────────────────────────

/** Standard container. Every section sits in one of these so spacing and shape never drift. */
@Composable
private fun GroupCard(
  modifier: Modifier = Modifier,
  tint: Color? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(CardShape)
      .background(tint ?: MaterialTheme.colorScheme.surface)
      .border(
        1.dp,
        (tint?.copy(alpha = 0.35f)) ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        CardShape
      )
      .padding(20.dp),
    content = content
  )
}

@Composable
private fun SectionTitle(title: String, caption: String? = null) {
  Column(modifier = Modifier.padding(bottom = 12.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface
    )
    if (caption != null) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = caption,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

/** One label on the left, one value on the right. The workhorse of the whole screen. */
@Composable
private fun InfoRow(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
  emphasized: Boolean = false
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = if (emphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
      modifier = Modifier.weight(1f)
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = valueColor
    )
  }
}

@Composable
private fun Divider() {
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

@Composable
private fun StatusPill(text: String, color: Color) {
  Box(
    modifier = Modifier
      .clip(CircleShape)
      .background(color.copy(alpha = 0.14f))
      .padding(horizontal = 12.dp, vertical = 5.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = color
    )
  }
}

/** Big amount with a smaller "ETB" so the number is what you read first. */
@Composable
private fun MoneyText(amount: Double, style: TextStyle, color: Color) {
  Text(
    text = buildAnnotatedString {
      withStyle(
        SpanStyle(
          fontSize = style.fontSize * 0.5f,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      ) { append("ETB ") }
      append(birr(amount))
    },
    style = style,
    fontWeight = FontWeight.Bold,
    color = color
  )
}

@Composable
private fun CategoryIcon(category: TransactionCategory, size: Int = 36) {
  Box(
    modifier = Modifier
      .size(size.dp)
      .clip(CircleShape)
      .background(category.color.copy(alpha = 0.16f)),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = category.icon,
      contentDescription = null,
      tint = category.color,
      modifier = Modifier.size((size * 0.5f).dp)
    )
  }
}

@Composable
private fun <T> SegmentedControl(
  options: List<T>,
  selected: T,
  label: (T) -> String,
  tag: (T) -> String,
  onSelect: (T) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(InnerShape)
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .padding(3.dp)
  ) {
    options.forEach { option ->
      val isSelected = option == selected
      val bg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = tween(200),
        label = "segmentBg"
      )
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .background(bg)
          .clickable { onSelect(option) }
          .testTag(tag(option))
          .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = label(option),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
          color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

// ─────────────────────────────────────────────────────────────
// Header & filters
// ─────────────────────────────────────────────────────────────

@Composable
private fun ScreenHeader(bankName: String, onShare: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Analytics",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = bankName,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    IconButton(onClick = onShare) {
      Icon(
        imageVector = Icons.Filled.Share,
        contentDescription = "Share summary",
        tint = MaterialTheme.colorScheme.primary
      )
    }
  }
}

@Composable
private fun TimeFilterRow(
  selected: AnalyticsTimeFilter,
  onSelect: (AnalyticsTimeFilter) -> Unit
) {
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(AnalyticsTimeFilter.entries) { filter ->
      val isSelected = filter == selected
      val bg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "filterBg"
      )
      val fg by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(200),
        label = "filterFg"
      )
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(bg)
          .border(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            CircleShape
          )
          .clickable { onSelect(filter) }
          .testTag("filter_${filter.name.lowercase()}")
          .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = filter.label,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
          color = fg
        )
      }
    }
  }
}

// ─────────────────────────────────────────────────────────────
// Safe to spend
// ─────────────────────────────────────────────────────────────

private data class HeroNumbers(
  val amount: Double,
  val caption: String,
  val detail: String,
  val isOver: Boolean
)

@Composable
private fun SafeToSpendCard(
  safeToSpend: SafeToSpend,
  selectedPace: SafeToSpendPace,
  onPaceSelected: (SafeToSpendPace) -> Unit,
  trailing7DaysSpend: Double,
  currentBalance: Double
) {
  var showMath by remember { mutableStateOf(false) }

  val healthColor = when (safeToSpend.health) {
    SafeToSpendHealth.EXCELLENT -> InflowGreen
    SafeToSpendHealth.MODERATE -> Marigold
    SafeToSpendHealth.TIGHT -> OutflowRed
    SafeToSpendHealth.SHORTFALL -> OutflowRed
  }
  val reservePct = (safeToSpend.reserveRate * 100).toInt()

  val hero = when (selectedPace) {
    SafeToSpendPace.DAILY -> {
      val left = safeToSpend.todaysAllowanceLeft
      HeroNumbers(
        amount = kotlin.math.abs(left),
        caption = if (left < 0) "over today's limit" else "left to spend today",
        detail = "You've spent ${etb(safeToSpend.spentToday)} of your ${etb(safeToSpend.startingDailyAllowance)} daily limit. The limit resets overnight.",
        isOver = left < 0
      )
    }
    SafeToSpendPace.WEEKLY -> {
      val left = safeToSpend.weeklySafe - trailing7DaysSpend
      HeroNumbers(
        amount = kotlin.math.abs(left),
        caption = if (left < 0) "over this week's limit" else "left to spend this week",
        detail = "You've spent ${etb(trailing7DaysSpend)} in the last 7 days. Your weekly limit is ${etb(safeToSpend.weeklySafe)}.",
        isOver = left < 0
      )
    }
    SafeToSpendPace.MONTHLY -> HeroNumbers(
      amount = safeToSpend.monthlySafe,
      caption = "available this month",
      detail = "This is what's left after your $reservePct% reserve and upcoming bills.",
      isOver = false
    )
  }
  val heroColor = if (hero.isOver) OutflowRed else MaterialTheme.colorScheme.onSurface

  GroupCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Safe to spend",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = "Next income in ${pluralDays(safeToSpend.daysUntilNextIncome)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      StatusPill(text = safeToSpend.health.label, color = healthColor)
    }

    Spacer(modifier = Modifier.height(16.dp))

    SegmentedControl(
      options = SafeToSpendPace.entries,
      selected = selectedPace,
      label = { it.label },
      tag = { "pace_${it.name.lowercase()}" },
      onSelect = onPaceSelected
    )

    Spacer(modifier = Modifier.height(24.dp))

    MoneyText(amount = hero.amount, style = MaterialTheme.typography.displaySmall, color = heroColor)
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = hero.caption,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Medium,
      color = if (hero.isOver) OutflowRed else MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = hero.detail,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (safeToSpend.hasLiquidityShortfall) {
      Spacer(modifier = Modifier.height(16.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(InnerShape)
          .background(OutflowRed.copy(alpha = 0.10f))
          .padding(14.dp),
        verticalAlignment = Alignment.Top
      ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = OutflowRed, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "Your balance doesn't cover your bills",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "You have ${etb(currentBalance)} but ${etb(safeToSpend.upcomingLiabilities)} in bills due over the next ${pluralDays(safeToSpend.daysUntilNextIncome)}. Hold off on anything non-essential.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    if (safeToSpend.tip.isNotBlank()) {
      Spacer(modifier = Modifier.height(16.dp))
      Row(verticalAlignment = Alignment.Top) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = healthColor, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = safeToSpend.tip,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    TextButton(onClick = { showMath = !showMath }) {
      Text(
        text = if (showMath) "Hide how this is worked out" else "How is this worked out?",
        style = MaterialTheme.typography.labelLarge
      )
    }

    AnimatedVisibility(visible = showMath) {
      Column {
        Divider()
        InfoRow("Current balance", etb(currentBalance))
        Divider()
        InfoRow("Upcoming bills", "− ${etb(safeToSpend.upcomingLiabilities)}")
        Divider()
        InfoRow("Protected reserve ($reservePct%)", "− ${etb(safeToSpend.protectedReserve)}")
        Divider()
        InfoRow("Safe to spend", etb(safeToSpend.discretionaryPool), emphasized = true)
      }
    }
  }
}

@Composable
private fun RunwayCard(runwayDays: Int, dailyBurnRate: Double, currentBalance: Double) {
  val color = when {
    runwayDays >= 60 -> InflowGreen
    runwayDays >= 30 -> Marigold
    else -> OutflowRed
  }
  GroupCard {
    SectionTitle("How long your money lasts")
    Text(
      text = "$runwayDays days",
      style = MaterialTheme.typography.displaySmall,
      fontWeight = FontWeight.Bold,
      color = color
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "You spend about ${etb(dailyBurnRate)} a day. At that pace, ${etb(currentBalance)} lasts about $runwayDays days.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
private fun AffordabilityCard(currentBalance: Double, dailySafe: Double, weeklySafe: Double) {
  var amountText by remember { mutableStateOf("") }
  val amount = amountText.toDoubleOrNull() ?: 0.0
  val quickAmounts = listOf(250, 500, 1500, 5000)

  GroupCard {
    SectionTitle(
      title = "Can I afford this?",
      caption = "Type a price to see how it fits your limits."
    )

    OutlinedTextField(
      value = amountText,
      onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
      label = { Text("Amount (ETB)") },
      placeholder = { Text("500") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("affordability_input"),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      shape = InnerShape,
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
      )
    )

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      quickAmounts.forEach { quick ->
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { amountText = quick.toString() }
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "%,d".format(quick),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }
    }

    if (amount > 0.0) {
      val remaining = currentBalance - amount
      val reserve = currentBalance * 0.20
      val monthlyRoom = (currentBalance - 2000.0 - reserve).coerceAtLeast(0.0)

      val (color, icon, headline, explanation) = when {
        amount <= dailySafe -> Verdict(
          InflowGreen, Icons.Filled.CheckCircle, "Yes, go ahead",
          "It fits within today's limit of ${etb(dailySafe)}."
        )
        amount <= weeklySafe -> Verdict(
          Marigold, Icons.Filled.Info, "Yes, but it uses up today's limit",
          "It's more than today's limit, but still fits within this week's ${etb(weeklySafe)}."
        )
        amount <= monthlyRoom -> Verdict(
          Marigold, Icons.Filled.Info, "Possible, with some planning",
          "It takes a big share of what's safe to spend this month (${etb(monthlyRoom)}), but your reserve stays untouched."
        )
        remaining >= reserve -> Verdict(
          OutflowRed, Icons.Filled.ErrorOutline, "Not recommended",
          "It would eat into money set aside for upcoming bills. Your reserve would stay intact."
        )
        else -> Verdict(
          OutflowRed, Icons.Filled.ErrorOutline, "No, wait on this one",
          "It would dip into your ${etb(reserve)} emergency reserve. Consider waiting or splitting it up."
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(InnerShape)
          .background(color.copy(alpha = 0.10f))
          .padding(14.dp),
        verticalAlignment = Alignment.Top
      ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = headline,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = explanation,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Balance afterwards: ${etb(remaining)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (remaining >= reserve) InflowGreen else OutflowRed
          )
        }
      }
    }
  }
}

private data class Verdict(
  val color: Color,
  val icon: ImageVector,
  val headline: String,
  val explanation: String
)

// ─────────────────────────────────────────────────────────────
// Insights
// ─────────────────────────────────────────────────────────────

@Composable
private fun SpendingAlertCard(forecast: VelocityForecast) {
  GroupCard(tint = OutflowRed.copy(alpha = 0.08f)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "You're spending faster than usual",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f)
      )
      Spacer(modifier = Modifier.width(12.dp))
      StatusPill(text = "+${"%.0f".format(forecast.velocityIncreasePercent)}%", color = OutflowRed)
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = forecast.alertText,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun CashflowCard(summary: PeriodSummary, filterLabel: String, txCount: Int) {
  GroupCard {
    SectionTitle(
      title = "Money in and out",
      caption = "$filterLabel · $txCount ${if (txCount == 1) "transaction" else "transactions"}"
    )

    Text(
      text = "Net",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    MoneyText(
      amount = summary.net,
      style = MaterialTheme.typography.headlineLarge,
      color = if (summary.net >= 0) InflowGreen else OutflowRed
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = if (summary.inflow > 0.0) {
        if (summary.net >= 0) "You kept ${String.format(Locale.US, "%.0f", summary.savingsRate)}% of what came in."
        else "You spent more than you earned this period."
      } else {
        "No income recorded in this period."
      },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(12.dp))
    Divider()
    InfoRow("Money in", etb(summary.inflow), InflowGreen)
    Divider()
    InfoRow("Money out", etb(summary.outflow), OutflowRed)
    Divider()
    InfoRow(
      label = "Bank fees and VAT",
      value = etb2(summary.fees),
      valueColor = if (summary.fees > 0) Marigold else MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun ComparisonCard(analysis: PeriodPatternAnalysis) {
  val change = if (analysis.previousOutflow > 0.0) {
    ((analysis.currentOutflow - analysis.previousOutflow) / analysis.previousOutflow * 100.0).toInt()
  } else null

  val timeframeLabel = analysis.timeFilter.label

  GroupCard {
    SectionTitle("Pattern Insight ($timeframeLabel)")

    if (change != null) {
      val (text, color) = when {
        change > 0 -> "Spending is up $change% vs prior $timeframeLabel" to OutflowRed
        change < 0 -> "Spending is down ${-change}% vs prior $timeframeLabel" to InflowGreen
        else -> "Spending is unchanged vs prior $timeframeLabel" to MaterialTheme.colorScheme.onSurface
      }
      Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = color
      )
      Spacer(modifier = Modifier.height(8.dp))
    }

    Text(
      text = analysis.patternInsightText,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(12.dp))
    Divider()
    InfoRow("Current $timeframeLabel Outflow", etb(analysis.currentOutflow), emphasized = true)
    Divider()
    InfoRow("Previous $timeframeLabel Outflow", etb(analysis.previousOutflow))
  }
}

@Composable
private fun CategoriesCard(
  categoryMap: Map<TransactionCategory, Double>,
  priorCategoryMap: Map<TransactionCategory, Double>,
  totalOutflow: Double,
  onSelectCategory: (TransactionCategory) -> Unit
) {
  var showAll by remember { mutableStateOf(false) }
  val safeTotal = totalOutflow.coerceAtLeast(1.0)
  val sorted = categoryMap.entries.sortedByDescending { it.value }
  val visible = if (showAll) sorted else sorted.take(5)

  GroupCard {
    SectionTitle(title = "Where your money went", caption = "Tap a category to see each payment.")

    visible.forEachIndexed { index, (category, amount) ->
      val share = (amount / safeTotal * 100.0).toInt()
      val prior = priorCategoryMap[category] ?: 0.0
      val change = if (prior > 0.0) ((amount - prior) / prior * 100.0).toInt() else null

      if (index > 0) Divider()
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(InnerShape)
          .clickable { onSelectCategory(category) }
          .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        CategoryIcon(category)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = category.displayName,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          val sub = buildString {
            append("$share% of spending")
            if (change != null && change != 0) {
              append(if (change > 0) " · up $change%" else " · down ${-change}%")
            }
          }
          Text(
            text = sub,
            style = MaterialTheme.typography.labelMedium,
            color = when {
              change == null || change == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
              change > 0 -> OutflowRed
              else -> InflowGreen
            }
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = etb(amount),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }

    if (sorted.size > 5) {
      TextButton(onClick = { showAll = !showAll }) {
        Text(
          text = if (showAll) "Show fewer" else "Show all ${sorted.size} categories",
          style = MaterialTheme.typography.labelLarge
        )
      }
    }
  }
}

@Composable
private fun TopPayeesCard(payeeMap: Map<String, Pair<Double, Int>>) {
  val topList = payeeMap.entries.sortedByDescending { it.value.first }.take(4)

  GroupCard {
    SectionTitle("Who you paid most")
    topList.forEachIndexed { index, entry ->
      if (index > 0) Divider()
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.key,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${entry.value.second} ${if (entry.value.second == 1) "payment" else "payments"}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = etb(entry.value.first),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }
    }
  }
}

@Composable
private fun BudgetsAndGoalsCard(
  customBudgets: List<com.example.model.BudgetItem>,
  customGoals: List<com.example.model.GoalItem>,
  transactions: List<TransactionEntity>
) {
  val totalBudgeted = customBudgets.sumOf { it.targetAmount + it.rolledOverAmount }
  val totalSpentBudgets = customBudgets.sumOf { b ->
    transactions.filter {
      it.transactionType == TransactionType.DEBIT &&
              (b.dedicatedBankId == "ALL" || it.bankId.equals(b.dedicatedBankId, true)) &&
              (b.categoryName.equals("All Expenses", true) || it.category.equals(b.categoryName, true))
    }.sumOf { it.totalDeduction }
  }
  val totalSaved = customGoals.sumOf { it.currentAmount }
  val totalTarget = customGoals.sumOf { it.targetAmount }
  val goalPct = if (totalTarget > 0) (totalSaved / totalTarget * 100).toInt() else 0

  GroupCard {
    SectionTitle("Budgets and goals")

    if (customBudgets.isNotEmpty()) {
      InfoRow(
        label = "Budgets (${customBudgets.size})",
        value = "${etb(totalSpentBudgets)} of ${etb(totalBudgeted)}",
        valueColor = if (totalSpentBudgets > totalBudgeted) OutflowRed else MaterialTheme.colorScheme.onSurface
      )
    }
    if (customBudgets.isNotEmpty() && customGoals.isNotEmpty()) Divider()
    if (customGoals.isNotEmpty()) {
      InfoRow(
        label = "Savings goals (${customGoals.size})",
        value = "${etb(totalSaved)} · $goalPct%",
        valueColor = InflowGreen
      )
    }
  }
}

@Composable
private fun ReviewCard(report: String?, isLoading: Boolean, onGenerate: () -> Unit) {
  GroupCard {
    SectionTitle(
      title = "Your monthly review",
      caption = "A plain-language summary of your spending, bank fees, and what to change."
    )

    when {
      isLoading -> {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Reading your transactions…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      report == null -> {
        Button(
          onClick = onGenerate,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("generate_cfo_audit_button"),
          shape = InnerShape,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Text("Write my review", fontWeight = FontWeight.SemiBold)
        }
      }

      else -> {
        Text(
          text = report,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
          onClick = onGenerate,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("regenerate_cfo_audit_button"),
          shape = InnerShape
        ) {
          Text("Update review", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

// ─────────────────────────────────────────────────────────────
// Formatters
// ─────────────────────────────────────────────────────────────

/** "1,234" with no currency prefix. */
private fun birr(value: Double) = String.format(Locale.US, "%,.0f", value)

/** "ETB 1,234" */
private fun etb(value: Double) = "ETB " + birr(value)

/** "ETB 1,234.50" for small amounts like fees. */
private fun etb2(value: Double) = "ETB " + String.format(Locale.US, "%,.2f", value)

private fun pluralDays(n: Int) = if (n == 1) "1 day" else "$n days"