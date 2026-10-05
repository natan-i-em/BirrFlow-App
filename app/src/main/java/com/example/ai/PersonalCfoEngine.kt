package com.example.ai

import com.example.data.TransactionEntity
import com.example.model.BudgetRuleCategory
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// ───────────────────────── Data models ─────────────────────────

data class PayeeSummary(
  val name: String,
  val totalAmount: Double,
  val count: Int
)

data class CfoInsightItem(
  val title: String,
  val description: String,
  val impact: String, // POSITIVE, WARNING, TIP
  val metricValue: String? = null
)

data class DayPnl(
  val dateString: String, // "YYYY-MM-DD"
  val dayOfMonth: Int,
  val dayOfWeek: String,
  val inflow: Double,
  val outflow: Double,
  val netPnl: Double,
  val transactions: List<TransactionEntity>
)

enum class AnalyticsTimeFilter(val label: String, val days: Int) {
  THREE_DAYS("3 Days", 3),
  WEEK("Week", 7),
  MONTH("Monthly", 30),
  YEAR("Yearly", 365),
  ALL("All Time", Int.MAX_VALUE)
}

enum class SafeToSpendHealth(val label: String) {
  EXCELLENT("Safe & Strong"),
  MODERATE("Balanced Pace"),
  TIGHT("Tight Buffer")
}

data class SafeToSpend(
  val dailySafe: Double,
  val weeklySafe: Double,
  val monthlySafe: Double,
  val protectedReserve: Double, // Reserve held back (rate adapts to income stability)
  val upcomingLiabilities: Double, // Detected recurring payments due in the next 30 days
  val discretionaryPool: Double, // Safe_to_Spend amount
  val health: SafeToSpendHealth,
  val tip: String,
  val reserveRate: Double = 0.20
)

data class BudgetRuleBuffer(
  val needsSpent: Double,
  val wantsSpent: Double,
  val savingsEqubSpent: Double,
  val totalOutflow: Double,
  val needsTarget: Double,
  val wantsTarget: Double,
  val savingsTarget: Double,
  val needsPercentage: Double,
  val wantsPercentage: Double,
  val savingsPercentage: Double,
  val plainTextStatus: String
)

data class VelocityForecast(
  val categoryName: String,
  val velocityIncreasePercent: Double,
  val projectedShortfall: Double,
  val shortfallDayOfMonth: Int, // 0 = no shortfall projected this month
  val isPreservationAlertActive: Boolean,
  val alertText: String
)

/** A payment that repeats on a steady schedule (rent, Equb, subscription, utility...). */
data class RecurringPayment(
  val name: String,
  val averageAmount: Double,
  val intervalDays: Int,
  val lastPaid: LocalDate,
  val nextDue: LocalDate,
  val occurrences: Int
)

data class AnomalyItem(
  val transaction: TransactionEntity,
  val reason: String,
  val severity: String // WARNING, TIP
)

/** Month-to-date vs the same number of days last month (apples to apples). */
data class MonthComparison(
  val daysCompared: Int,
  val inflow: Double,
  val outflow: Double,
  val prevInflow: Double,
  val prevOutflow: Double,
  val inflowChangePercent: Double?,
  val outflowChangePercent: Double?
)

/** Matters most for freelancers: how predictable is the income? */
data class IncomeStability(
  val label: String, // STABLE, VARIABLE, VOLATILE, UNKNOWN
  val monthsAnalyzed: Int,
  val averageMonthlyIncome: Double,
  val variationPercent: Double,
  val topSourceName: String?,
  val topSourceShare: Double, // 0..1
  val note: String
)

data class CfoMetrics(
  val currentBalance: Double,
  val monthlyInflow: Double,
  val monthlyOutflow: Double,
  val netCashflow: Double,
  val savingsRate: Double,
  val totalFeeLeakage: Double,
  val dailyBurnRate: Double,
  val runwayDays: Int,
  val categorySpendMap: Map<TransactionCategory, Double>,
  val topPayees: List<PayeeSummary>,
  val insights: List<CfoInsightItem>,
  val dailyPnlMap: Map<String, DayPnl>,
  val safeToSpend: SafeToSpend = SafeToSpend(
    dailySafe = 0.0,
    weeklySafe = 0.0,
    monthlySafe = 0.0,
    protectedReserve = 0.0,
    upcomingLiabilities = 0.0,
    discretionaryPool = 0.0,
    health = SafeToSpendHealth.MODERATE,
    tip = "Calculating safe-to-spend..."
  ),
  val budgetBuffer: BudgetRuleBuffer = BudgetRuleBuffer(
    needsSpent = 0.0,
    wantsSpent = 0.0,
    savingsEqubSpent = 0.0,
    totalOutflow = 0.0,
    needsTarget = 0.0,
    wantsTarget = 0.0,
    savingsTarget = 0.0,
    needsPercentage = 0.0,
    wantsPercentage = 0.0,
    savingsPercentage = 0.0,
    plainTextStatus = "Calculating 50/30/20 buffer alignment..."
  ),
  val velocityForecast: VelocityForecast = VelocityForecast(
    categoryName = "",
    velocityIncreasePercent = 0.0,
    projectedShortfall = 0.0,
    shortfallDayOfMonth = 0,
    isPreservationAlertActive = false,
    alertText = "Calculating spending velocity..."
  ),
  // ── New (all defaulted so existing UI code keeps compiling) ──
  val balanceKnown: Boolean = true,
  val periodDays: Int = 0,
  val spendingOutflow: Double = 0.0, // outflow excluding savings/Equb transfers
  val recurringPayments: List<RecurringPayment> = emptyList(),
  val anomalies: List<AnomalyItem> = emptyList(),
  val monthComparison: MonthComparison? = null,
  val incomeStability: IncomeStability = IncomeStability(
    label = "UNKNOWN",
    monthsAnalyzed = 0,
    averageMonthlyIncome = 0.0,
    variationPercent = 0.0,
    topSourceName = null,
    topSourceShare = 0.0,
    note = "Not enough history to judge income stability."
  )
)

// ───────────────────────── Engine ─────────────────────────

object PersonalCfoEngine {

  // java.time formatters are immutable and thread-safe (unlike SimpleDateFormat).
  private val isoDate: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
  private val dayOfWeekFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
  private val prettyDate: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US)

  private const val DUPLICATE_WINDOW_MS = 10L * 60L * 1000L
  private const val SMALL_TRANSFER_LIMIT = 500.0

  private data class SpendTx(
    val tx: TransactionEntity,
    val rule: BudgetRuleCategory,
    val date: LocalDate
  )

  private fun Long.toDate(zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

  private fun fmt(v: Double): String = String.format(Locale.US, "%,.2f", v)
  private fun fmt0(v: Double): String = String.format(Locale.US, "%,.0f", v)
  private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)

  private fun median(values: List<Double>): Double {
    if (values.isEmpty()) return 0.0
    val s = values.sorted()
    val n = s.size
    return if (n % 2 == 1) s[n / 2] else (s[n / 2 - 1] + s[n / 2]) / 2.0
  }

  private fun payeeKey(tx: TransactionEntity): String =
    (tx.recipientName ?: tx.receiptReason ?: "").lowercase(Locale.US).trim().replace(Regex("\\s+"), " ")

  private fun toSpendTx(tx: TransactionEntity, zone: ZoneId) = SpendTx(
    tx = tx,
    rule = BudgetRuleCategory.categorize(
      reason = tx.receiptReason,
      recipient = tx.recipientName,
      category = tx.transactionCategory
    ),
    date = tx.timestamp.toDate(zone)
  )

  // ───────────── Main entry point ─────────────

  fun computeMetrics(
    transactions: List<TransactionEntity>,
    monthlyBudget: Double = 25000.0,
    declaredLiabilities: Double = 0.0,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
  ): CfoMetrics {
    if (transactions.isEmpty()) {
      return CfoMetrics(
        currentBalance = 0.0,
        monthlyInflow = 0.0,
        monthlyOutflow = 0.0,
        netCashflow = 0.0,
        savingsRate = 0.0,
        totalFeeLeakage = 0.0,
        dailyBurnRate = 0.0,
        runwayDays = 0,
        categorySpendMap = emptyMap(),
        topPayees = emptyList(),
        insights = listOf(
          CfoInsightItem(
            title = "Awaiting Transactions",
            description = "Import SMS from your bank or sync data to unlock full AI CFO analytics.",
            impact = "TIP"
          )
        ),
        dailyPnlMap = emptyMap(),
        balanceKnown = false
      )
    }

    val today = now.toDate(zone)
    val sorted = transactions.sortedBy { it.timestamp }

    // Balance: newest transaction that actually carries a balance. Never invent one.
    val balanceTx = sorted.lastOrNull { it.balanceAfter > 0.0 }
    val balanceKnown = balanceTx != null
    val balance = balanceTx?.balanceAfter ?: 0.0

    // Real time span of the data (first transaction → today, or last transaction if later)
    val firstDate = sorted.first().timestamp.toDate(zone)
    val lastDate = sorted.last().timestamp.toDate(zone)
    val endDate = if (lastDate.isAfter(today)) lastDate else today
    val periodDays = (ChronoUnit.DAYS.between(firstDate, endDate) + 1).toInt().coerceAtLeast(1)

    var totalInflow = 0.0
    var totalOutflow = 0.0
    var totalFeeLeakage = 0.0
    val categoryMap = mutableMapOf<TransactionCategory, Double>()
    val payeeMap = mutableMapOf<String, Pair<Double, Int>>()
    val dayMap = mutableMapOf<LocalDate, MutableList<TransactionEntity>>()
    val credits = mutableListOf<TransactionEntity>()

    for (tx in sorted) {
      if (tx.transactionType == TransactionType.CREDIT) {
        totalInflow += tx.amount
        credits += tx
      } else {
        totalOutflow += tx.totalDeduction
        totalFeeLeakage += tx.totalFees
        val cat = tx.transactionCategory
        categoryMap[cat] = (categoryMap[cat] ?: 0.0) + tx.totalDeduction
        val payeeName = tx.recipientName ?: "Direct Payment"
        val existing = payeeMap[payeeName] ?: Pair(0.0, 0)
        payeeMap[payeeName] = Pair(existing.first + tx.amount, existing.second + 1)
      }
      dayMap.getOrPut(tx.timestamp.toDate(zone)) { mutableListOf() }.add(tx)
    }

    val debits = sorted.filter { it.transactionType != TransactionType.CREDIT }.map { toSpendTx(it, zone) }
    // Transfers into savings/Equb are not "spending"; keep them out of burn rate.
    val spend = debits.filter { it.rule != BudgetRuleCategory.SAVINGS_EQUB }
    val spendingOutflow = spend.sumOf { it.tx.totalDeduction }

    val netCashflow = totalInflow - totalOutflow
    val savingsRate = if (totalInflow > 0.0) (netCashflow / totalInflow) * 100.0 else 0.0

    // Burn rate: trailing window (max 30 days) divided by the days actually covered.
    val windowDays = min(30, periodDays)
    val windowStart = today.minusDays(windowDays - 1L)
    val recentSpend = spend.filter { !it.date.isBefore(windowStart) }.sumOf { it.tx.totalDeduction }
    val dailyBurnRate = (recentSpend / windowDays).coerceAtLeast(0.0)
    val runwayDays = when {
      !balanceKnown -> 0
      dailyBurnRate < 1.0 -> 999
      else -> (balance / dailyBurnRate).roundToInt().coerceIn(0, 999)
    }

    val topPayees = payeeMap.map { (name, pair) ->
      PayeeSummary(name = name, totalAmount = pair.first, count = pair.second)
    }.sortedByDescending { it.totalAmount }.take(5)

    val dailyPnlMap = mutableMapOf<String, DayPnl>()
    for ((date, txList) in dayMap) {
      var dIn = 0.0
      var dOut = 0.0
      for (t in txList) {
        if (t.transactionType == TransactionType.CREDIT) dIn += t.amount else dOut += t.totalDeduction
      }
      val key = date.format(isoDate)
      dailyPnlMap[key] = DayPnl(
        dateString = key,
        dayOfMonth = date.dayOfMonth,
        dayOfWeek = date.format(dayOfWeekFmt),
        inflow = dIn,
        outflow = dOut,
        netPnl = dIn - dOut,
        transactions = txList.sortedByDescending { it.timestamp }
      )
    }

    // Smarter signals
    val recurring = detectRecurringPayments(debits.map { it.tx }, today, zone)
    val detectedUpcoming = upcomingTotal(recurring, today, 30)
    val upcomingLiabilities = max(detectedUpcoming, declaredLiabilities)
    val incomeStability = computeIncomeStability(credits, today, zone)
    val reserveRate = when (incomeStability.label) {
      "VOLATILE" -> 0.30
      "VARIABLE" -> 0.25
      else -> 0.20
    }
    val anomalies = detectAnomalies(debits.map { it.tx }, today, zone)
    val monthComparison = computeMonthComparison(spend, credits, today, zone)

    val safeToSpend = if (balanceKnown) {
      computeSafeToSpend(balance, dailyBurnRate, upcomingLiabilities, reserveRate)
    } else {
      SafeToSpend(
        dailySafe = 0.0, weeklySafe = 0.0, monthlySafe = 0.0,
        protectedReserve = 0.0, upcomingLiabilities = upcomingLiabilities,
        discretionaryPool = 0.0, health = SafeToSpendHealth.MODERATE,
        tip = "Balance unavailable. Import a bank SMS that includes your balance to unlock safe-to-spend.",
        reserveRate = reserveRate
      )
    }
    val budgetBuffer = computeBudgetRuleBuffer(transactions, monthlyBudget)
    val velocityForecast = computeVelocityForecast(transactions, balance, reserveRate, now, zone)

    // ───── Insights ─────
    val insights = mutableListOf<CfoInsightItem>()

    if (netCashflow >= 0) {
      insights.add(
        CfoInsightItem(
          title = "Positive Cashflow Retention",
          description = "You kept ETB ${fmt(netCashflow)} (${fmt1(savingsRate)}% of income) over the last $periodDays days.",
          impact = "POSITIVE",
          metricValue = "+${fmt0(savingsRate)}%"
        )
      )
    } else {
      insights.add(
        CfoInsightItem(
          title = "Deficit Spending Alert",
          description = "Outflow exceeded inflow by ETB ${fmt(-netCashflow)} over the last $periodDays days. Consider tightening discretionary categories.",
          impact = "WARNING",
          metricValue = "-ETB ${fmt0(-netCashflow)}"
        )
      )
    }

    if (totalFeeLeakage > 0) {
      val feePct = if (totalOutflow > 0) totalFeeLeakage / totalOutflow * 100.0 else 0.0
      val small = debits.map { it.tx }.filter { it.totalFees > 0 && it.amount < SMALL_TRANSFER_LIMIT }
      val smallFees = small.sumOf { it.totalFees }
      val smallNote = if (small.size >= 3) {
        " ${small.size} small transfers (under ETB ${fmt0(SMALL_TRANSFER_LIMIT)}) paid ETB ${fmt(smallFees)} of that. Batching them into fewer, larger transfers cuts fees."
      } else ""
      insights.add(
        CfoInsightItem(
          title = "Bank Fee & VAT Leakage",
          description = "Fees, VAT and levies took ETB ${fmt(totalFeeLeakage)} (${fmt1(feePct)}% of outflow).$smallNote",
          impact = "WARNING",
          metricValue = "ETB ${fmt(totalFeeLeakage)}"
        )
      )
    }

    insights.add(
      if (!balanceKnown) {
        CfoInsightItem(
          title = "Runway Unavailable",
          description = "None of your transactions include a balance, so runway can't be estimated yet.",
          impact = "TIP"
        )
      } else {
        CfoInsightItem(
          title = "Financial Runway Estimation",
          description = if (runwayDays >= 999) {
            "Your recent spending is near zero, so your balance isn't being drawn down."
          } else {
            "At ETB ${fmt0(dailyBurnRate)}/day (last $windowDays days, savings transfers excluded), your balance covers ~$runwayDays days."
          },
          impact = if (runwayDays > 60) "POSITIVE" else "TIP",
          metricValue = if (runwayDays >= 999) "60+ Days" else "$runwayDays Days"
        )
      }
    )

    if (topPayees.isNotEmpty()) {
      val top = topPayees.first()
      insights.add(
        CfoInsightItem(
          title = "Primary Outflow Recipient",
          description = "Largest counterparty is ${top.name} with ETB ${fmt(top.totalAmount)} across ${top.count} transactions.",
          impact = "TIP",
          metricValue = top.name
        )
      )
    }

    if (recurring.isNotEmpty()) {
      val names = recurring.sortedByDescending { it.averageAmount }.take(3).joinToString { it.name }
      insights.add(
        CfoInsightItem(
          title = "Recurring Payments Detected",
          description = "${recurring.size} repeating payments found (e.g. $names). ETB ${fmt(upcomingLiabilities)} is expected in the next 30 days and is already deducted from safe-to-spend.",
          impact = "TIP",
          metricValue = "ETB ${fmt0(upcomingLiabilities)}"
        )
      )
    }

    monthComparison?.outflowChangePercent?.let { pct ->
      val up = pct > 0
      insights.add(
        CfoInsightItem(
          title = "Month-over-Month Spending",
          description = "Day-for-day, you've spent ETB ${fmt(monthComparison.outflow)} vs ETB ${fmt(monthComparison.prevOutflow)} at this point last month (${if (up) "+" else ""}${fmt1(pct)}%).",
          impact = if (pct > 15) "WARNING" else if (pct < -5) "POSITIVE" else "TIP",
          metricValue = "${if (up) "+" else ""}${fmt0(pct)}%"
        )
      )
    }

    if (incomeStability.label != "UNKNOWN") {
      insights.add(
        CfoInsightItem(
          title = "Income Stability: ${incomeStability.label.lowercase(Locale.US).replaceFirstChar { it.uppercase() }}",
          description = incomeStability.note,
          impact = when (incomeStability.label) {
            "STABLE" -> "POSITIVE"
            "VOLATILE" -> "WARNING"
            else -> "TIP"
          },
          metricValue = "±${fmt0(incomeStability.variationPercent)}%"
        )
      )
    }

    anomalies.firstOrNull()?.let { a ->
      insights.add(
        CfoInsightItem(
          title = "Unusual Transaction",
          description = a.reason,
          impact = a.severity,
          metricValue = "ETB ${fmt0(a.transaction.amount)}"
        )
      )
    }

    return CfoMetrics(
      currentBalance = balance,
      monthlyInflow = totalInflow,
      monthlyOutflow = totalOutflow,
      netCashflow = netCashflow,
      savingsRate = savingsRate,
      totalFeeLeakage = totalFeeLeakage,
      dailyBurnRate = dailyBurnRate,
      runwayDays = runwayDays,
      categorySpendMap = categoryMap,
      topPayees = topPayees,
      insights = insights,
      dailyPnlMap = dailyPnlMap,
      safeToSpend = safeToSpend,
      budgetBuffer = budgetBuffer,
      velocityForecast = velocityForecast,
      balanceKnown = balanceKnown,
      periodDays = periodDays,
      spendingOutflow = spendingOutflow,
      recurringPayments = recurring,
      anomalies = anomalies,
      monthComparison = monthComparison,
      incomeStability = incomeStability
    )
  }

  // ───────────── Safe to spend ─────────────

  fun computeSafeToSpend(
    balance: Double,
    dailyBurnRate: Double,
    upcomingBills: Double = 0.0, // pass detected recurring total; no invented default
    reserveRate: Double = 0.20
  ): SafeToSpend {
    val protectedReserve = (balance * reserveRate).coerceAtLeast(0.0)
    // Safe_to_Spend = Balance - Upcoming Recurring Liabilities - Reserve
    val pool = (balance - upcomingBills - protectedReserve).coerceAtLeast(0.0)
    val dailySafe = pool / 30.0
    val weeklySafe = pool / 4.3

    val health = when {
      dailyBurnRate <= 0.0 -> SafeToSpendHealth.EXCELLENT
      dailySafe >= dailyBurnRate * 1.15 -> SafeToSpendHealth.EXCELLENT
      dailySafe >= dailyBurnRate * 0.65 -> SafeToSpendHealth.MODERATE
      else -> SafeToSpendHealth.TIGHT
    }

    val pct = fmt0(reserveRate * 100)
    val tip = when (health) {
      SafeToSpendHealth.EXCELLENT -> "You have a healthy cushion after bills and your $pct% reserve. Spending pace is well protected."
      SafeToSpendHealth.MODERATE -> "Comfortable liquidity. Keep daily discretionary spending around ETB ${fmt0(dailySafe)}."
      SafeToSpendHealth.TIGHT -> "You're spending faster than your safe pace (ETB ${fmt0(dailySafe)}/day). Protect your $pct% reserve and cut non-essentials."
    }

    return SafeToSpend(
      dailySafe = dailySafe,
      weeklySafe = weeklySafe,
      monthlySafe = pool,
      protectedReserve = protectedReserve,
      upcomingLiabilities = upcomingBills,
      discretionaryPool = pool,
      health = health,
      tip = tip,
      reserveRate = reserveRate
    )
  }

  // ───────────── 50/30/20 ─────────────

  fun computeBudgetRuleBuffer(
    transactions: List<TransactionEntity>,
    monthlyBudget: Double
  ): BudgetRuleBuffer {
    var needs = 0.0
    var wants = 0.0
    var savings = 0.0

    for (tx in transactions) {
      if (tx.transactionType == TransactionType.CREDIT) continue
      when (
        BudgetRuleCategory.categorize(
          reason = tx.receiptReason,
          recipient = tx.recipientName,
          category = tx.transactionCategory
        )
      ) {
        BudgetRuleCategory.NEEDS -> needs += tx.totalDeduction
        BudgetRuleCategory.WANTS -> wants += tx.totalDeduction
        BudgetRuleCategory.SAVINGS_EQUB -> savings += tx.totalDeduction
      }
    }

    val total = (needs + wants + savings).coerceAtLeast(1.0)
    val needsPct = needs / total * 100.0
    val wantsPct = wants / total * 100.0
    val savingsPct = savings / total * 100.0

    val base = if (monthlyBudget > 0) monthlyBudget else total
    val needsTarget = base * 0.50
    val wantsTarget = base * 0.30
    val savingsTarget = base * 0.20

    val status = when {
      wantsPct > 35.0 -> "Your Wants are at ${fmt1(wantsPct)}% (target 30%). Shift about ETB ${fmt0((wants - wantsTarget).coerceAtLeast(0.0))} toward savings/Equb to rebalance."
      needsPct > 55.0 -> "Essential Needs take ${fmt1(needsPct)}% of outflow. Review recurring bills and transfer charges to reclaim room."
      savingsPct < 10.0 && total > 1.0 -> "Savings/Equb is only ${fmt1(savingsPct)}% of outflow (target 20%). Automating a transfer on payday is the easiest fix."
      else -> "Your spending is well balanced across the 50/30/20 guideline."
    }

    return BudgetRuleBuffer(
      needsSpent = needs,
      wantsSpent = wants,
      savingsEqubSpent = savings,
      totalOutflow = total,
      needsTarget = needsTarget,
      wantsTarget = wantsTarget,
      savingsTarget = savingsTarget,
      needsPercentage = needsPct,
      wantsPercentage = wantsPct,
      savingsPercentage = savingsPct,
      plainTextStatus = status
    )
  }

  // ───────────── Velocity forecast (real, data-driven) ─────────────

  fun computeVelocityForecast(
    transactions: List<TransactionEntity>,
    balance: Double,
    reserveRate: Double = 0.20,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
  ): VelocityForecast {
    fun inactive(text: String) = VelocityForecast("", 0.0, 0.0, 0, false, text)

    val today = now.toDate(zone)
    val all = transactions.sortedBy { it.timestamp }
    if (all.isEmpty()) return inactive("No transactions yet.")
    if (balance <= 0.0) return inactive("Balance unavailable, so a shortfall can't be projected.")

    val spend = all
      .filter { it.transactionType != TransactionType.CREDIT }
      .map { toSpendTx(it, zone) }
      .filter { it.rule != BudgetRuleCategory.SAVINGS_EQUB }

    val spanDays = ChronoUnit.DAYS.between(all.first().timestamp.toDate(zone), today) + 1
    if (spanDays < 14 || spend.isEmpty()) {
      return inactive("Need at least 14 days of history to forecast spending velocity.")
    }

    // 1) Which category is accelerating? Last 7 days vs the prior (up to) 28 days.
    val recentStart = today.minusDays(6)
    val baseStart = today.minusDays(34)
    val baseDays = min(28L, spanDays - 7).coerceAtLeast(1L).toDouble()
    var bestName = ""
    var bestPct = 0.0
    var bestExtra = 0.0
    if (spanDays >= 14) {
      for ((cat, list) in spend.groupBy { it.tx.transactionCategory }) {
        val recentDaily = list.filter { !it.date.isBefore(recentStart) }.sumOf { it.tx.totalDeduction } / 7.0
        val baseDaily = list.filter { it.date.isBefore(recentStart) && !it.date.isBefore(baseStart) }
          .sumOf { it.tx.totalDeduction } / baseDays
        if (baseDaily > 0 && recentDaily > baseDaily) {
          val pct = (recentDaily - baseDaily) / baseDaily * 100.0
          val extra = recentDaily - baseDaily
          if (pct >= 10.0 && extra > bestExtra) {
            bestExtra = extra
            bestPct = pct
            bestName = cat.displayName
          }
        }
      }
    }

    // 2) Will the balance hold until month end at the recent pace? (assumes no new income)
    val pace = spend.filter { !it.date.isBefore(today.minusDays(13)) }.sumOf { it.tx.totalDeduction } / 14.0
    val remainingDays = today.lengthOfMonth() - today.dayOfMonth
    val floor = balance * reserveRate
    val projectedEnd = balance - pace * remainingDays
    val shortfall = (floor - projectedEnd).coerceAtLeast(0.0)

    var shortfallDay = 0
    if (shortfall > 0 && pace > 0) {
      val daysToFloor = ceil((balance - floor) / pace).toLong().coerceAtLeast(0)
      if (daysToFloor <= remainingDays) shortfallDay = today.plusDays(daysToFloor).dayOfMonth
    }

    val categoryAlert = bestPct >= 20.0
    val active = shortfall > 0 || categoryAlert

    val parts = mutableListOf<String>()
    if (bestName.isNotEmpty() && bestPct >= 10.0) {
      parts += "Your '$bestName' spending is running ${fmt0(bestPct)}% above your recent norm."
    }
    if (shortfall > 0) {
      val whenText = if (shortfallDay > 0) " around the ${ordinal(shortfallDay)}" else " before month end"
      parts += "At the current pace of ETB ${fmt0(pace)}/day, and with no new income, you'd dip ETB ${fmt0(shortfall)} below your reserve$whenText."
    } else {
      parts += "At ETB ${fmt0(pace)}/day you're on track to finish the month above your reserve."
    }
    if (active) parts += "Preserve your safe-to-spend balance for upcoming recurring expenses."

    return VelocityForecast(
      categoryName = bestName.ifEmpty { "Overall spending" },
      velocityIncreasePercent = bestPct,
      projectedShortfall = shortfall,
      shortfallDayOfMonth = shortfallDay,
      isPreservationAlertActive = active,
      alertText = parts.joinToString(" ")
    )
  }

  private fun ordinal(n: Int): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) {
      1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th"
    }
    return "$n$suffix"
  }

  // ───────────── Recurring payment detection ─────────────

  fun detectRecurringPayments(
    debits: List<TransactionEntity>,
    today: LocalDate,
    zone: ZoneId
  ): List<RecurringPayment> {
    val result = mutableListOf<RecurringPayment>()
    val groups = debits.filter { it.transactionType != TransactionType.CREDIT }
      .groupBy { payeeKey(it) }
      .filterKeys { it.isNotBlank() }

    for ((key, list) in groups) {
      val byDay = list.groupBy { it.timestamp.toDate(zone) }.toSortedMap()
      if (byDay.size < 3) continue
      val dates = byDay.keys.toList()
      val intervals = dates.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toDouble() }
      val medInterval = median(intervals)
      if (medInterval < 5 || medInterval > 35) continue // weekly .. monthly only

      val tolerance = max(3.0, medInterval * 0.2)
      val steady = intervals.count { abs(it - medInterval) <= tolerance }
      if (steady.toDouble() / intervals.size < 0.7) continue

      val amounts = byDay.values.map { day -> day.sumOf { it.totalDeduction } }
      val mean = amounts.average()
      if (mean <= 0.0) continue
      val sd = sqrt(amounts.sumOf { (it - mean) * (it - mean) } / amounts.size)
      if (sd / mean > 0.25) continue // amounts too erratic to be a bill

      val interval = medInterval.roundToInt().coerceAtLeast(1)
      val last = dates.last()
      if (ChronoUnit.DAYS.between(last, today) > interval * 2L) continue // probably cancelled

      var next = last.plusDays(interval.toLong())
      while (next.isBefore(today) && next.isBefore(last.plusDays(interval * 3L))) {
        next = next.plusDays(interval.toLong())
      }
      if (next.isBefore(today)) next = today

      val display = list.first().recipientName ?: list.first().receiptReason ?: key
      result += RecurringPayment(
        name = display,
        averageAmount = mean,
        intervalDays = interval,
        lastPaid = last,
        nextDue = next,
        occurrences = dates.size
      )
    }
    return result.sortedBy { it.nextDue }
  }

  fun upcomingTotal(recurring: List<RecurringPayment>, today: LocalDate, horizonDays: Int = 30): Double {
    val end = today.plusDays(horizonDays.toLong())
    var total = 0.0
    for (r in recurring) {
      var d = r.nextDue
      while (!d.isAfter(end)) {
        total += r.averageAmount
        d = d.plusDays(r.intervalDays.toLong())
      }
    }
    return total
  }

  // ───────────── Anomaly detection ─────────────

  fun detectAnomalies(
    debits: List<TransactionEntity>,
    today: LocalDate,
    zone: ZoneId
  ): List<AnomalyItem> {
    val out = mutableListOf<AnomalyItem>()
    val recentCutoff = today.minusDays(30)
    val real = debits.filter { it.transactionType != TransactionType.CREDIT }

    // 1) Amount outliers within a category (robust: median + MAD)
    for ((cat, list) in real.groupBy { it.transactionCategory }) {
      if (list.size < 6) continue
      val amounts = list.map { it.amount }
      val med = median(amounts)
      val mad = median(amounts.map { abs(it - med) })
      if (med <= 0.0) continue
      for (tx in list) {
        if (tx.timestamp.toDate(zone).isBefore(recentCutoff)) continue
        val ratio = tx.amount / med
        val outlier = if (mad > 0.0) 0.6745 * (tx.amount - med) / mad > 3.5 && ratio > 1.5 else ratio >= 3.0
        if (outlier) {
          out += AnomalyItem(
            transaction = tx,
            reason = "ETB ${fmt0(tx.amount)} to ${tx.recipientName ?: "an unknown recipient"} is ${fmt1(ratio)}x your typical ${cat.displayName} payment (ETB ${fmt0(med)}).",
            severity = "WARNING"
          )
        }
      }
    }

    // 2) Possible duplicate charges (same payee + amount within 10 minutes)
    val byTime = real.sortedBy { it.timestamp }
    for (i in byTime.indices) {
      val a = byTime[i]
      var j = i + 1
      while (j < byTime.size && byTime[j].timestamp - a.timestamp <= DUPLICATE_WINDOW_MS) {
        val b = byTime[j]
        if (a.amount == b.amount && payeeKey(a) == payeeKey(b) &&
          !b.timestamp.toDate(zone).isBefore(recentCutoff)
        ) {
          out += AnomalyItem(
            transaction = b,
            reason = "Possible duplicate: ETB ${fmt(b.amount)} to ${b.recipientName ?: "the same recipient"} was sent twice within 10 minutes.",
            severity = "WARNING"
          )
        }
        j++
      }
    }

    return out.sortedByDescending { it.transaction.amount }.take(5)
  }

  // ───────────── Month over month ─────────────

  private fun computeMonthComparison(
    spend: List<SpendTx>,
    credits: List<TransactionEntity>,
    today: LocalDate,
    zone: ZoneId
  ): MonthComparison? {
    val curStart = today.withDayOfMonth(1)
    val prevStart = curStart.minusMonths(1)
    val days = today.dayOfMonth
    val prevEnd = prevStart.plusDays(min(days, prevStart.lengthOfMonth()) - 1L)

    val prevSpend = spend.filter { it.date in prevStart..prevEnd }.sumOf { it.tx.totalDeduction }
    val prevIn = credits.filter { it.timestamp.toDate(zone) in prevStart..prevEnd }.sumOf { it.amount }
    if (prevSpend <= 0.0 && prevIn <= 0.0) return null

    val curSpend = spend.filter { !it.date.isBefore(curStart) }.sumOf { it.tx.totalDeduction }
    val curIn = credits.filter { !it.timestamp.toDate(zone).isBefore(curStart) }.sumOf { it.amount }

    fun pct(cur: Double, prev: Double) = if (prev > 0) (cur - prev) / prev * 100.0 else null

    return MonthComparison(
      daysCompared = days,
      inflow = curIn,
      outflow = curSpend,
      prevInflow = prevIn,
      prevOutflow = prevSpend,
      inflowChangePercent = pct(curIn, prevIn),
      outflowChangePercent = pct(curSpend, prevSpend)
    )
  }

  // ───────────── Income stability (freelancer-focused) ─────────────

  fun computeIncomeStability(
    credits: List<TransactionEntity>,
    today: LocalDate,
    zone: ZoneId
  ): IncomeStability {
    val unknown = IncomeStability(
      "UNKNOWN", 0, 0.0, 0.0, null, 0.0,
      "Need at least 3 full months of income history to judge stability."
    )
    if (credits.isEmpty()) return unknown

    val dated = credits.map { it.timestamp.toDate(zone) to it }
    val firstDate = dated.minOf { it.first }
    val currentMonth = YearMonth.from(today)
    val firstMonth = YearMonth.from(firstDate)

    // Skip the current (partial) month, and the first month if data started late in it.
    val monthly = dated.groupBy({ YearMonth.from(it.first) }, { it.second.amount })
      .mapValues { it.value.sum() }
      .filterKeys { m ->
        m != currentMonth && (m != firstMonth || firstDate.dayOfMonth <= 5)
      }
    if (monthly.size < 3) return unknown

    val values = monthly.values.toList()
    val mean = values.average()
    if (mean <= 0.0) return unknown
    val sd = sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size)
    val cv = sd / mean

    val bySource = credits.groupBy { it.recipientName?.takeIf { n -> n.isNotBlank() } ?: "Unknown sender" }
      .mapValues { e -> e.value.sumOf { it.amount } }
    val total = bySource.values.sum()
    val top = bySource.maxByOrNull { it.value }
    val topShare = if (total > 0 && top != null) top.value / total else 0.0

    val label = when {
      cv < 0.25 -> "STABLE"
      cv < 0.50 -> "VARIABLE"
      else -> "VOLATILE"
    }
    val concentration = if (topShare >= 0.6 && top != null) {
      " ${fmt0(topShare * 100)}% of income comes from ${top.key}, so losing that source would hurt."
    } else ""
    val note = when (label) {
      "STABLE" -> "Income varies only ±${fmt0(cv * 100)}% month to month (avg ETB ${fmt0(mean)}).$concentration"
      "VARIABLE" -> "Income swings ±${fmt0(cv * 100)}% month to month (avg ETB ${fmt0(mean)}). A 25% reserve is applied to smooth lean months.$concentration"
      else -> "Income is highly irregular (±${fmt0(cv * 100)}%, avg ETB ${fmt0(mean)}). A 30% reserve is applied; consider a buffer of 2-3 months of expenses.$concentration"
    }

    return IncomeStability(label, monthly.size, mean, cv * 100.0, top?.key, topShare, note)
  }

  // ───────────── Period filter ─────────────

  fun filterTransactionsByPeriod(
    transactions: List<TransactionEntity>,
    filter: AnalyticsTimeFilter,
    now: Long = System.currentTimeMillis()
  ): List<TransactionEntity> {
    if (filter == AnalyticsTimeFilter.ALL) return transactions
    val cutoff = now - filter.days.toLong() * 24L * 60L * 60L * 1000L
    return transactions.filter { it.date >= cutoff || it.timestamp >= cutoff }
  }

  // ───────────── LLM summary ─────────────

  fun formatSummaryForGemini(
    metrics: CfoMetrics,
    bankName: String,
    transactions: List<TransactionEntity> = emptyList(),
    zone: ZoneId = ZoneId.systemDefault()
  ): String {
    val topPayeesStr = metrics.topPayees.joinToString("\n") {
      "• ${it.name}: ETB ${fmt(it.totalAmount)} (${it.count} txns)"
    }
    val categoriesStr = metrics.categorySpendMap.entries
      .sortedByDescending { it.value }
      .joinToString("\n") { "• ${it.key.displayName}: ETB ${fmt(it.value)}" }

    val recentTxListStr = if (transactions.isNotEmpty()) {
      transactions.sortedByDescending { it.timestamp }.take(20).joinToString("\n") { tx ->
        val dateStr = Instant.ofEpochMilli(if (tx.date > 0) tx.date else tx.timestamp)
          .atZone(zone).toLocalDate().format(prettyDate)
        val sign = if (tx.transactionType == TransactionType.CREDIT) "+" else "-"
        val fees = if (tx.totalFees > 0) " (Fees: ETB ${fmt(tx.totalFees)})" else ""
        val counterparty = tx.recipientName ?: tx.accountNumber
        val reasonStr = if (!tx.receiptReason.isNullOrBlank()) " [Reason: ${tx.receiptReason}]" else ""
        val bal = if (tx.balanceAfter > 0) " | Bal: ETB ${fmt(tx.balanceAfter)}" else ""
        "• $dateStr | ${tx.transactionType.label} $sign${fmt(tx.amount)} ETB | $counterparty$reasonStr$fees$bal"
      }
    } else {
      "No individual transactions recorded yet."
    }

    val recurringStr = if (metrics.recurringPayments.isEmpty()) "None detected yet." else
      metrics.recurringPayments.joinToString("\n") {
        "• ${it.name}: ~ETB ${fmt(it.averageAmount)} every ${it.intervalDays} days, next due ${it.nextDue.format(prettyDate)}"
      }

    val anomalyStr = if (metrics.anomalies.isEmpty()) "None flagged." else
      metrics.anomalies.joinToString("\n") { "• ${it.reason}" }

    val momStr = metrics.monthComparison?.let {
      "Spending: ETB ${fmt(it.outflow)} vs ETB ${fmt(it.prevOutflow)} last month (first ${it.daysCompared} days)" +
        (it.outflowChangePercent?.let { p -> ", ${fmt1(p)}% change" } ?: "") +
        "\n      Income: ETB ${fmt(it.inflow)} vs ETB ${fmt(it.prevInflow)}"
    } ?: "Not enough history."

    val balanceLine = if (metrics.balanceKnown) "ETB ${fmt(metrics.currentBalance)}" else "Unknown (no balance in imported messages)"
    val s = metrics.safeToSpend
    val inc = metrics.incomeStability

    return """
      Primary Bank: $bankName
      Data Span: ${metrics.periodDays} days
      Current Available Balance: $balanceLine
      Total Inflow: ETB ${fmt(metrics.monthlyInflow)}
      Total Outflow: ETB ${fmt(metrics.monthlyOutflow)} (spending excl. savings/Equb: ETB ${fmt(metrics.spendingOutflow)})
      Net Cashflow: ETB ${fmt(metrics.netCashflow)}
      Savings Rate: ${fmt1(metrics.savingsRate)}%
      Daily Burn Rate (last 30 days, excl. savings): ETB ${fmt(metrics.dailyBurnRate)}/day
      Runway: ${if (metrics.runwayDays >= 999) "60+ days (negligible burn)" else "${metrics.runwayDays} days"}
      Total Bank Fee Leakage (service charge + VAT + levies): ETB ${fmt(metrics.totalFeeLeakage)}

      Income Stability: ${inc.label} (${inc.monthsAnalyzed} months analyzed, avg ETB ${fmt(inc.averageMonthlyIncome)}/month, variation ${fmt1(inc.variationPercent)}%)
      ${inc.note}

      Safe-to-Spend Status (${fmt0(s.reserveRate * 100)}% reserve, adapted to income stability):
      • Formula: Balance - Upcoming Recurring Liabilities (ETB ${fmt(s.upcomingLiabilities)}) - Reserve (ETB ${fmt(s.protectedReserve)})
      • Monthly Safe-to-Spend: ETB ${fmt(s.monthlySafe)}
      • Weekly Safe-to-Spend: ETB ${fmt(s.weeklySafe)} / week
      • Daily Safe-to-Spend: ETB ${fmt(s.dailySafe)} / day
      • Liquidity Health: ${s.health.label}

      50/30/20 Buffer Status:
      • Needs (Target 50%): ETB ${fmt(metrics.budgetBuffer.needsSpent)} (${fmt1(metrics.budgetBuffer.needsPercentage)}%)
      • Wants (Target 30%): ETB ${fmt(metrics.budgetBuffer.wantsSpent)} (${fmt1(metrics.budgetBuffer.wantsPercentage)}%)
      • Savings & Equb (Target 20%): ETB ${fmt(metrics.budgetBuffer.savingsEqubSpent)} (${fmt1(metrics.budgetBuffer.savingsPercentage)}%)
      • Status: ${metrics.budgetBuffer.plainTextStatus}

      Velocity Forecasting:
      • Active Alert: ${if (metrics.velocityForecast.isPreservationAlertActive) "YES" else "NO"}
      • Detail: ${metrics.velocityForecast.alertText}

      Month-over-Month:
      $momStr

      Recurring Payments:
      $recurringStr

      Unusual Transactions:
      $anomalyStr

      Spending by Category:
      $categoriesStr

      Top Counterparties:
      $topPayeesStr

      Recent Banking Transactions Ledger (From SMS & Receipts):
      $recentTxListStr
    """.trimIndent()
  }
}