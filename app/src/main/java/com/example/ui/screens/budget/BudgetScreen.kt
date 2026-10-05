package com.example.ui.screens.budget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.CfoMetrics
import com.example.ai.SafeToSpendHealth
import com.example.data.TransactionEntity
import com.example.model.EthiopianBank
import com.example.model.FinancialSituationProfile
import com.example.model.TransactionType
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.Marigold
import com.example.ui.theme.OutflowRed
import java.util.Locale

// Safe number formatting helper ensuring zero crashes across all device locales
private fun fmt(amount: Double): String {
  return try {
    val safeVal = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    String.format(Locale.US, "%,.0f", safeVal)
  } catch (_: Exception) {
    "0"
  }
}

@Composable
fun BudgetScreen(
  monthlyBudget: Double,
  cfoMetrics: CfoMetrics,
  transactions: List<TransactionEntity>,
  financialProfile: FinancialSituationProfile,
  selectedBank: EthiopianBank,
  accountNumber: String?,
  onUpdateBudget: (Double) -> Unit,
  onNavigateToSettings: () -> Unit = {}
) {
  var showEditBudgetDialog by remember { mutableStateOf(false) }

  val safeBudget = if (monthlyBudget.isNaN() || monthlyBudget <= 0) 25000.0 else monthlyBudget
  val totalSpent = if (cfoMetrics.monthlyOutflow.isNaN() || cfoMetrics.monthlyOutflow < 0) 0.0 else cfoMetrics.monthlyOutflow
  val remainingBudget = (safeBudget - totalSpent).coerceAtLeast(0.0)
  val spentPercentage = if (safeBudget > 0) ((totalSpent / safeBudget) * 100.0).coerceIn(0.0, 100.0) else 0.0

  val statusColor = when {
    totalSpent > safeBudget -> OutflowRed
    spentPercentage >= 80.0 -> Marigold
    else -> InflowGreen
  }

  val statusText = when {
    totalSpent > safeBudget -> "Budget Exceeded"
    spentPercentage >= 80.0 -> "Approaching Limit"
    else -> "On Track"
  }

  // Safe category breakdown
  val categorySpending = remember(transactions) {
    try {
      val debits = transactions.filter { it.transactionType == TransactionType.DEBIT }
      debits.groupBy { it.category.ifBlank { "Other" } }
        .mapValues { entry -> entry.value.sumOf { (it.amount + it.totalFees).let { a -> if (a.isNaN()) 0.0 else a } } }
        .toList()
        .sortedByDescending { it.second }
    } catch (_: Exception) {
      emptyList()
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

      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "Smart Budget & Runway",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "${selectedBank.shortName} • Acc: ${if (!accountNumber.isNullOrBlank()) accountNumber else "Not linked"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        OutlinedButton(
          onClick = { showEditBudgetDialog = true },
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = InflowGreen),
          border = androidx.compose.foundation.BorderStroke(1.dp, InflowGreen.copy(alpha = 0.5f)),
          modifier = Modifier.testTag("adjust_budget_button")
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Adjust", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }
    }

    // 1. HERO BUDGET OVERVIEW CARD
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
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
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(InflowGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
              }
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Monthly Spending Budget",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.15f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
              Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = statusColor
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Big Numbers Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column {
              Text("Total Budget", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "ETB ${fmt(safeBudget)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Column(horizontalAlignment = Alignment.End) {
              Text("Remaining Runway", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                text = "ETB ${fmt(remainingBudget)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (remainingBudget > 0) InflowGreen else OutflowRed
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Safe non-overshooting Progress Bar
          val animatedProgress by animateFloatAsState(
            targetValue = (spentPercentage / 100.0).toFloat().coerceIn(0f, 1f),
            animationSpec = tween(400),
            label = "budget_progress"
          )

          LinearProgressIndicator(
            progress = { animatedProgress.coerceIn(0f, 1f) },
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(CircleShape),
            color = statusColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
          )

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Spent: ETB ${fmt(totalSpent)} (${String.format(Locale.US, "%.1f", spentPercentage)}%)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = if (totalSpent > safeBudget) "Deficit: ETB ${fmt(totalSpent - safeBudget)}" else "Surplus buffer safe",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (totalSpent > safeBudget) OutflowRed else InflowGreen
            )
          }
        }
      }
    }

    // 2. SAFE-TO-SPEND PACING CARD (Real Algorithm)
    item {
      val safe = cfoMetrics.safeToSpend
      val healthColor = when (safe.health) {
        SafeToSpendHealth.EXCELLENT -> InflowGreen
        SafeToSpendHealth.MODERATE -> Marigold
        SafeToSpendHealth.TIGHT -> OutflowRed
      }

      val dailySafe = if (safe.dailySafe.isNaN() || safe.dailySafe < 0) 0.0 else safe.dailySafe
      val weeklySafe = if (safe.weeklySafe.isNaN() || safe.weeklySafe < 0) 0.0 else safe.weeklySafe
      val pool = if (safe.discretionaryPool.isNaN() || safe.discretionaryPool < 0) 0.0 else safe.discretionaryPool
      val reserve = if (safe.protectedReserve.isNaN() || safe.protectedReserve < 0) 0.0 else safe.protectedReserve

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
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
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(InflowGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Filled.Speed, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Safe-to-Spend Pacing",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Dynamic burn limit with 20% reserve lock",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(healthColor.copy(alpha = 0.15f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
              Text(
                text = safe.health.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = healthColor
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // 3-Col metric grid: Daily, Weekly, Discretionary
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            PacingMetricBox(
              title = "Daily Limit",
              amount = "ETB ${fmt(dailySafe)}",
              subtitle = "Allowed/day",
              tint = InflowGreen,
              modifier = Modifier.weight(1f)
            )

            PacingMetricBox(
              title = "Weekly Limit",
              amount = "ETB ${fmt(weeklySafe)}",
              subtitle = "7-day pace",
              tint = InflowGreen,
              modifier = Modifier.weight(1f)
            )

            PacingMetricBox(
              title = "Pool",
              amount = "ETB ${fmt(pool)}",
              subtitle = "Remaining",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f)
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // 20% Reserve Protection Banner
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(12.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Shield, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "20% Emergency Reserve Locked: ETB ${fmt(reserve)}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Protected from spending calculations to prevent bank overdraft and cash crunches.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 11.sp
                )
              }
            }
          }

          if (safe.tip.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "💡 CFO Insight: ${safe.tip}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              lineHeight = 16.sp
            )
          }
        }
      }
    }

    // 3. 50 / 30 / 20 RULE BUFFER BREAKDOWN
    item {
      val buffer = cfoMetrics.budgetBuffer
      val needsSpent = if (buffer.needsSpent.isNaN()) 0.0 else buffer.needsSpent
      val needsTarget = if (buffer.needsTarget.isNaN()) 0.0 else buffer.needsTarget
      val wantsSpent = if (buffer.wantsSpent.isNaN()) 0.0 else buffer.wantsSpent
      val wantsTarget = if (buffer.wantsTarget.isNaN()) 0.0 else buffer.wantsTarget
      val savingsSpent = if (buffer.savingsEqubSpent.isNaN()) 0.0 else buffer.savingsEqubSpent
      val savingsTarget = if (buffer.savingsTarget.isNaN()) 0.0 else buffer.savingsTarget

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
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
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(InflowGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Filled.PieChart, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "50 / 30 / 20 Budget Rule",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Needs vs. Wants vs. Savings & Equb",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // 1. Needs Row (50%)
          BudgetRuleBar(
            categoryLabel = "Essential Needs (50%)",
            spent = needsSpent,
            target = needsTarget,
            actualPct = buffer.needsPercentage,
            color = InflowGreen
          )

          Spacer(modifier = Modifier.height(12.dp))

          // 2. Wants Row (30%)
          BudgetRuleBar(
            categoryLabel = "Discretionary Wants (30%)",
            spent = wantsSpent,
            target = wantsTarget,
            actualPct = buffer.wantsPercentage,
            color = Marigold
          )

          Spacer(modifier = Modifier.height(12.dp))

          // 3. Savings / Equb Row (20%)
          BudgetRuleBar(
            categoryLabel = "Savings & Equb (20%)",
            spent = savingsSpent,
            target = savingsTarget,
            actualPct = buffer.savingsPercentage,
            color = Color(0xFF64B5F6)
          )

          Spacer(modifier = Modifier.height(14.dp))

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(10.dp)
          ) {
            Text(
              text = buffer.plainTextStatus,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              lineHeight = 16.sp
            )
          }
        }
      }
    }

    // 4. DECLARED RECURRING MONTHLY LIABILITIES CARD
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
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
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(InflowGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Filled.DateRange, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Declared Recurring Bills",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Total: ETB ${fmt(financialProfile.totalDeclaredBills)} / mo reserved",
                  style = MaterialTheme.typography.bodySmall,
                  color = InflowGreen,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }

            TextButton(onClick = onNavigateToSettings) {
              Text("Edit", color = InflowGreen, fontWeight = FontWeight.Bold)
              Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(12.dp))
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // List of declared recurring bills
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RecurringBillItemRow(
              icon = Icons.Filled.Home,
              name = "House Rent",
              amount = financialProfile.rentAmount,
              dueDay = financialProfile.rentDueDay
            )

            RecurringBillItemRow(
              icon = Icons.Filled.WaterDrop,
              name = "Water Payment",
              amount = financialProfile.waterAmount,
              dueDay = financialProfile.waterDueDay
            )

            RecurringBillItemRow(
              icon = Icons.Filled.ElectricBolt,
              name = "Electricity Bill",
              amount = financialProfile.electricAmount,
              dueDay = financialProfile.electricDueDay
            )

            RecurringBillItemRow(
              icon = Icons.Filled.Wifi,
              name = "Internet & Telecom",
              amount = financialProfile.internetAmount,
              dueDay = financialProfile.internetDueDay
            )

            RecurringBillItemRow(
              icon = Icons.Filled.Subscriptions,
              name = "Digital Subscriptions",
              amount = financialProfile.subscriptionAmount,
              dueDay = financialProfile.subscriptionDueDay
            )
          }
        }
      }
    }

    // 5. SPENDING BY CATEGORY BREAKDOWN
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
          .padding(20.dp)
      ) {
        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Category Spending vs. Budget",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "${categorySpending.size} Active",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (categorySpending.isEmpty()) {
            Text(
              text = "No debit transactions recorded this month yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              categorySpending.forEach { (catName, amount) ->
                val catPct = if (totalSpent > 0) ((amount / totalSpent) * 100.0) else 0.0
                val safeCatPct = if (catPct.isNaN() || catPct < 0) 0.0 else catPct
                val icon = getCategoryIcon(catName)

                Column {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(icon, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = catName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                    }

                    Text(
                      text = "ETB ${fmt(amount)} (${String.format(Locale.US, "%.1f", safeCatPct)}%)",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                  }

                  Spacer(modifier = Modifier.height(4.dp))

                  LinearProgressIndicator(
                    progress = { (safeCatPct / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(CircleShape),
                    color = InflowGreen,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(30.dp))
    }
  }

  // Edit Budget Dialog
  if (showEditBudgetDialog) {
    AdjustBudgetDialog(
      currentBudget = safeBudget,
      onDismiss = { showEditBudgetDialog = false },
      onSave = { newBudget ->
        onUpdateBudget(newBudget)
        showEditBudgetDialog = false
      }
    )
  }
}

@Composable
private fun PacingMetricBox(
  title: String,
  amount: String,
  subtitle: String,
  tint: Color,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .padding(10.dp)
  ) {
    Column {
      Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
      Spacer(modifier = Modifier.height(4.dp))
      Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = tint, fontSize = 14.sp)
      Spacer(modifier = Modifier.height(2.dp))
      Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
  }
}

@Composable
private fun BudgetRuleBar(
  categoryLabel: String,
  spent: Double,
  target: Double,
  actualPct: Double,
  color: Color
) {
  val safeSpent = if (spent.isNaN() || spent < 0) 0.0 else spent
  val safeTarget = if (target.isNaN() || target <= 0) 1.0 else target
  val safePct = if (actualPct.isNaN() || actualPct < 0) 0.0 else actualPct
  val progress = (safeSpent / safeTarget).toFloat().coerceIn(0f, 1f)

  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = categoryLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = "ETB ${fmt(safeSpent)} / ${fmt(safeTarget)} (${String.format(Locale.US, "%.1f", safePct)}%)",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color
      )
    }

    Spacer(modifier = Modifier.height(4.dp))

    LinearProgressIndicator(
      progress = { progress },
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(CircleShape),
      color = color,
      trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
  }
}

@Composable
private fun RecurringBillItemRow(
  icon: ImageVector,
  name: String,
  amount: Double,
  dueDay: Int
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(icon, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Text("Due every ${dueDay}th of month", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
      }
    }

    Text(
      text = if (amount > 0) "ETB ${fmt(amount)}" else "Unset",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = if (amount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
fun AdjustBudgetDialog(
  currentBudget: Double,
  onDismiss: () -> Unit,
  onSave: (Double) -> Unit
) {
  var input by remember { mutableStateOf(currentBudget.toInt().toString()) }
  var isError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = InflowGreen)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Adjust Monthly Budget")
      }
    },
    text = {
      Column {
        Text(
          "Enter your target monthly spending allowance in Ethiopian Birr (ETB). BirrFlow will instantly re-calculate your daily Safe-to-Spend runway.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = input,
          onValueChange = {
            input = it.filter { ch -> ch.isDigit() }
            isError = false
          },
          label = { Text("Monthly Budget (ETB)") },
          leadingIcon = { Text("ETB", fontWeight = FontWeight.Bold, color = InflowGreen, modifier = Modifier.padding(start = 12.dp)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          isError = isError,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp)
        )

        if (isError) {
          Spacer(modifier = Modifier.height(4.dp))
          Text("Please enter a valid amount greater than zero.", color = OutflowRed, style = MaterialTheme.typography.labelSmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = input.toDoubleOrNull()
          if (parsed != null && parsed > 0.0) {
            onSave(parsed)
          } else {
            isError = true
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
      ) {
        Text("Save Budget", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}

private fun getCategoryIcon(catName: String): ImageVector {
  return when {
    catName.contains("Food", ignoreCase = true) || catName.contains("Dining", ignoreCase = true) -> Icons.Filled.Restaurant
    catName.contains("Transport", ignoreCase = true) || catName.contains("Ride", ignoreCase = true) -> Icons.Filled.DirectionsCar
    catName.contains("Utility", ignoreCase = true) || catName.contains("Bill", ignoreCase = true) -> Icons.Filled.ElectricBolt
    catName.contains("Shop", ignoreCase = true) || catName.contains("Store", ignoreCase = true) -> Icons.Filled.ShoppingCart
    catName.contains("Equb", ignoreCase = true) || catName.contains("Save", ignoreCase = true) -> Icons.Filled.Savings
    else -> Icons.Filled.Receipt
  }
}
