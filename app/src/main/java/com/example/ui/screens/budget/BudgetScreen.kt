package com.example.ui.screens.budget

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.CfoMetrics
import com.example.data.TransactionEntity
import com.example.model.BudgetItem
import com.example.model.EthiopianBank
import com.example.model.FinancialSituationProfile
import com.example.model.GoalItem
import com.example.model.TransactionType
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.Marigold
import com.example.ui.theme.OutflowRed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun fmt(amount: Double): String {
  val safeVal = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
  return String.format(Locale.US, "%,.0f", safeVal)
}

enum class BudgetSubTab(val label: String) {
  BUDGETS("BUDGETS"),
  GOALS("GOALS"),
  SUMMARY("SUMMARY")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
  monthlyBudget: Double,
  cfoMetrics: CfoMetrics,
  transactions: List<TransactionEntity>,
  customBudgets: List<BudgetItem> = emptyList(),
  customGoals: List<GoalItem> = emptyList(),
  onAddBudgetItem: (BudgetItem) -> Unit = {},
  onUpdateBudgetItem: (BudgetItem) -> Unit = {},
  onDeleteBudgetItem: (String) -> Unit = {},
  onAddGoalItem: (GoalItem) -> Unit = {},
  onDeleteGoalItem: (String) -> Unit = {}
) {
  var selectedTab by remember { mutableStateOf(BudgetSubTab.BUDGETS) }
  var isExpenseFilter by remember { mutableStateOf(true) } // Expenses vs Income
  var monthCalendar by remember { mutableStateOf(Calendar.getInstance()) }

  var showCreateBudgetModal by remember { mutableStateOf(false) }
  var budgetToEdit by remember { mutableStateOf<BudgetItem?>(null) }
  var selectedBudgetForInspector by remember { mutableStateOf<BudgetItem?>(null) }
  var showCreateGoalModal by remember { mutableStateOf(false) }
  var goalToEdit by remember { mutableStateOf<GoalItem?>(null) }
  var showHowToHelp by remember { mutableStateOf(false) }

  val monthLabel = remember(monthCalendar.timeInMillis) {
    SimpleDateFormat("MMM", Locale.US).format(monthCalendar.time)
  }
  val monthKey = remember(monthCalendar.timeInMillis) {
    SimpleDateFormat("yyyy-MM", Locale.US).format(monthCalendar.time)
  }

  val activeBudgets = remember(customBudgets, isExpenseFilter, monthKey) {
    customBudgets.filter { it.isIncome == !isExpenseFilter }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    // 1. TOP APP BAR (Hamburger Menu, Title "Budget", Filter & '+' Icon)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface)
        .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "Budget & Goals",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = {
            if (selectedTab == BudgetSubTab.BUDGETS) showCreateBudgetModal = true
            else if (selectedTab == BudgetSubTab.GOALS) showCreateGoalModal = true
          }) {
            Icon(Icons.Filled.Add, contentDescription = "Add Item", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
          }
        }
      }
    }

    // 2. SUB-NAVIGATION TAB BAR (BUDGETS | GOALS | SUMMARY)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface)
        .padding(horizontal = 20.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceAround
    ) {
      BudgetSubTab.entries.forEach { tab ->
        val isSelected = tab == selectedTab
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .clickable { selectedTab = tab }
            .padding(vertical = 8.dp)
        ) {
          Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(6.dp))
          Box(
            modifier = Modifier
              .width(32.dp)
              .height(3.dp)
              .clip(CircleShape)
              .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
          )
        }
      }
    }

    // 3. TAB CONTENT VIEWS
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
      when (selectedTab) {
        BudgetSubTab.BUDGETS -> BudgetsTabView(
          monthLabel = monthLabel,
          monthKey = monthKey,
          budgets = activeBudgets,
          transactions = transactions,
          onPrevMonth = {
            val c = monthCalendar.clone() as Calendar
            c.add(Calendar.MONTH, -1)
            monthCalendar = c
          },
          onNextMonth = {
            val c = monthCalendar.clone() as Calendar
            c.add(Calendar.MONTH, 1)
            monthCalendar = c
          },
          onCreateBudgetClick = { showCreateBudgetModal = true },
          onHowToClick = { showHowToHelp = true },
          onEditBudget = { budgetToEdit = it },
          onSelectBudget = { selectedBudgetForInspector = it },
          onDeleteBudget = onDeleteBudgetItem
        )

        BudgetSubTab.GOALS -> GoalsTabView(
          goals = customGoals,
          onCreateGoalClick = { showCreateGoalModal = true },
          onEditGoal = { goalToEdit = it },
          onDeleteGoal = onDeleteGoalItem
        )

        BudgetSubTab.SUMMARY -> SummaryTabView(
          monthlyBudget = monthlyBudget,
          cfoMetrics = cfoMetrics,
          customBudgets = customBudgets,
          customGoals = customGoals,
          transactions = transactions
        )
      }
    }
  }

  // Modals
  if (showCreateBudgetModal) {
    CreateBudgetDialog(
      transactions = transactions,
      monthKey = monthKey,
      onDismiss = { showCreateBudgetModal = false },
      onSave = { newItem ->
        onAddBudgetItem(newItem)
        showCreateBudgetModal = false
      }
    )
  }

  if (budgetToEdit != null) {
    EditBudgetDialog(
      budget = budgetToEdit!!,
      transactions = transactions,
      onDismiss = { budgetToEdit = null },
      onSave = { updatedItem ->
        onUpdateBudgetItem(updatedItem)
        budgetToEdit = null
      }
    )
  }

  if (showCreateGoalModal) {
    CreateGoalDialog(
      transactions = transactions,
      onDismiss = { showCreateGoalModal = false },
      onSave = { newItem ->
        onAddGoalItem(newItem)
        showCreateGoalModal = false
      }
    )
  }

  if (goalToEdit != null) {
    EditGoalDialog(
      goal = goalToEdit!!,
      transactions = transactions,
      onDismiss = { goalToEdit = null },
      onSave = { updatedItem ->
        onAddGoalItem(updatedItem)
        goalToEdit = null
      }
    )
  }

  if (showHowToHelp) {
    AlertDialog(
      onDismissRequest = { showHowToHelp = false },
      title = { Text("How to Create a Smart Budget") },
      text = {
        Text("1. Tap '+ Create Budget'\n2. Choose an expense category (e.g. Dining, Transport) or Total Expenses\n3. Set a monthly target limit\n4. Dinar will track imported transactions against your budget.")
      },
      confirmButton = {
        TextButton(onClick = { showHowToHelp = false }) { Text("Got It") }
      }
    )
  }

  if (selectedBudgetForInspector != null) {
    val budget = selectedBudgetForInspector!!
    val matchingTxs = remember(transactions, budget, monthKey) {
      transactions.filter { budget.matchesTransaction(it, monthKey) }
    }
    val actualSpend = matchingTxs.sumOf { it.totalDeduction }
    val totalLimit = budget.targetAmount + budget.rolledOverAmount
    val cat = com.example.model.TransactionCategory.fromDisplayName(budget.categoryName)

    ModalBottomSheet(
      onDismissRequest = { selectedBudgetForInspector = null },
      containerColor = MaterialTheme.colorScheme.surface
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(cat.color.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(cat.icon, contentDescription = null, tint = cat.color, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = budget.categoryName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "ETB ${"%,.2f".format(actualSpend)} spent of ETB ${"%,.2f".format(totalLimit)} limit (${budget.frequency})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (matchingTxs.isEmpty()) {
          Text(
            text = "No bank transactions recorded for this budget category yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp)
          )
        } else {
          Text(
            text = "Matching Transactions (${matchingTxs.size})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Spacer(modifier = Modifier.height(8.dp))

          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxHeight(0.6f)
          ) {
            items(matchingTxs, key = { it.id }) { tx ->
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .padding(12.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = tx.recipientName ?: tx.senderName ?: "Direct Payment",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                      text = "${tx.bankProvider} · ${SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(if (tx.date > 0) tx.date else tx.timestamp))}",
                      style = MaterialTheme.typography.labelSmall,
                      fontSize = 10.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Text(
                    text = "ETB ${"%,.2f".format(tx.totalDeduction)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = OutflowRed
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

// ─────────────────────────────────────────────────────────────
// Sub-Tab Views
// ─────────────────────────────────────────────────────────────

@Composable
private fun BudgetsTabView(
  monthLabel: String,
  monthKey: String,
  budgets: List<BudgetItem>,
  transactions: List<TransactionEntity>,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onCreateBudgetClick: () -> Unit,
  onHowToClick: () -> Unit,
  onEditBudget: (BudgetItem) -> Unit = {},
  onSelectBudget: (BudgetItem) -> Unit = {},
  onDeleteBudget: (String) -> Unit = {}
) {
  Column(modifier = Modifier.fillMaxSize()) {
    // Header Row: Expense Budgets Title + Month Selector (< Oct >)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Expense Budgets",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      // Month Selector (< Oct >)
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevMonth, modifier = Modifier.size(28.dp)) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        IconButton(onClick = onNextMonth, modifier = Modifier.size(28.dp)) {
          Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    if (budgets.isEmpty()) {
      // Empty State Card (Exact match to provided design screenshot)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
          .padding(24.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "Start Saving with a Smart Budget",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Create an expense budget to control your spending rather wondering where the money goes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
          )
          Spacer(modifier = Modifier.height(18.dp))
          OutlinedButton(
            onClick = onCreateBudgetClick,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
          ) {
            Text("+ Create Budget", fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "How to create my first budget?",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
          .align(Alignment.CenterHorizontally)
          .clickable(onClick = onHowToClick)
      )
    } else {
      // Active Budgets List View
      LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(budgets, key = { it.id }) { item ->
          val actualSpend = transactions.filter { item.matchesTransaction(it, monthKey) }.sumOf { it.totalDeduction }

          val totalLimit = item.targetAmount + item.rolledOverAmount
          val pct = if (totalLimit > 0) (actualSpend / totalLimit).toFloat().coerceIn(0f, 1f) else 0f
          val currentPercentInt = (pct * 100).toInt()

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectBudget(item) }
              .padding(vertical = 14.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(item.categoryName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  text = "${item.frequency} · ${item.dedicatedBankId.uppercase()}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              IconButton(onClick = { onEditBudget(item) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit ${item.categoryName} budget", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { onDeleteBudget(item.id) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${item.categoryName} budget", tint = OutflowRed, modifier = Modifier.size(18.dp))
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom
            ) {
              Text(
                text = "ETB ${fmt(actualSpend)} spent",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = "of ETB ${fmt(totalLimit)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Spacer(modifier = Modifier.height(7.dp))
            LinearProgressIndicator(
              progress = { pct },
              modifier = Modifier.fillMaxWidth().height(4.dp),
              color = if (currentPercentInt >= item.alertPercentile) OutflowRed else InflowGreen,
              trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(5.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "$currentPercentInt% used",
                style = MaterialTheme.typography.labelSmall,
                color = if (currentPercentInt >= item.alertPercentile) OutflowRed else MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = if (item.isRolloverEnabled || item.rolledOverAmount > 0) {
                  "Rollover · alert at ${item.alertPercentile}%"
                } else {
                  "Alert at ${item.alertPercentile}%"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GoalsTabView(
  goals: List<GoalItem>,
  onCreateGoalClick: () -> Unit,
  onEditGoal: (GoalItem) -> Unit = {},
  onDeleteGoal: (String) -> Unit = {}
) {
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    if (goals.isEmpty()) {
      // Empty State View (Exact match to Bullseye design screenshot)
      Spacer(modifier = Modifier.height(40.dp))
      Box(
        modifier = Modifier
          .size(120.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.TrackChanges,
          contentDescription = "Goals Target",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(72.dp)
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      Text(
        text = "Create your financial goals\nand achieve them faster.",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "Start now",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.clickable(onClick = onCreateGoalClick)
      )
    } else {
      // Active Goals List View
      LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        items(goals, key = { it.id }) { goal ->
          val goalIcon = when (goal.purposeCategory) {
            "Home" -> Icons.Filled.Home
            "Car" -> Icons.Filled.DirectionsCar
            "Vacation" -> Icons.Filled.Flight
            "Debt" -> Icons.Filled.CreditCard
            "Buffer" -> Icons.Filled.Shield
            "Equb" -> Icons.Filled.Autorenew
            else -> Icons.Filled.TrackChanges
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(MaterialTheme.colorScheme.surface)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
              .padding(16.dp)
          ) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(goalIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(onClick = { onEditGoal(goal) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit Goal", tint = InflowGreen, modifier = Modifier.size(16.dp))
                  }
                  Spacer(modifier = Modifier.width(4.dp))
                  IconButton(onClick = { onDeleteGoal(goal.id) }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete Goal", tint = OutflowRed, modifier = Modifier.size(16.dp))
                  }
                }
              }

              Spacer(modifier = Modifier.height(4.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Horizon: ${goal.targetHorizonMonths} Months",
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 10.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "Bank: ${goal.dedicatedBankId.uppercase()}",
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 10.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }

              Spacer(modifier = Modifier.height(8.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Saved: ETB ${fmt(goal.currentAmount)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InflowGreen)
                Text("Target: ETB ${fmt(goal.targetAmount)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }

              Spacer(modifier = Modifier.height(6.dp))

              LinearProgressIndicator(
                progress = { goal.progressFraction },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(CircleShape),
                color = if (goal.isAchieved) InflowGreen else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
              )

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = if (goal.isAchieved) "Goal Completed! 🎉" else "${(goal.progressFraction * 100).toInt()}% achieved · ${goal.incomeAllocatePercent.toInt()}% Auto-Income Suggested",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (goal.isAchieved) InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryTabView(
  monthlyBudget: Double,
  cfoMetrics: CfoMetrics,
  customBudgets: List<BudgetItem>,
  customGoals: List<GoalItem>,
  transactions: List<TransactionEntity>
) {
  val monthKey = remember {
    SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
  }
  val monthTransactions = remember(transactions, monthKey) {
    transactions.filter {
      SimpleDateFormat("yyyy-MM", Locale.US).format(Date(it.date)) == monthKey
    }
  }
  val spent = remember(monthTransactions) {
    monthTransactions.filter { it.transactionType == TransactionType.DEBIT }.sumOf { it.totalDeduction }
  }
  val income = remember(monthTransactions) {
    monthTransactions.filter { it.transactionType == TransactionType.CREDIT }.sumOf { it.amount }
  }
  val remaining = monthlyBudget - spent
  val progress = if (monthlyBudget > 0) (spent / monthlyBudget).toFloat().coerceIn(0f, 1f) else 0f
  val budgetRows = remember(customBudgets, transactions, monthKey) {
    customBudgets.filterNot { it.isIncome }.take(4).map { budget ->
      budget to transactions.filter { budget.matchesTransaction(it, monthKey) }.sumOf { it.totalDeduction }
    }
  }
  val goalTotal = customGoals.sumOf { it.targetAmount }
  val goalSaved = customGoals.sumOf { it.currentAmount }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(18.dp),
    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)
  ) {
    item {
      Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("MONTHLY OVERVIEW", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "ETB ${fmt(spent)}",
          style = MaterialTheme.typography.headlineLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif),
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text("spent this month", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(14.dp))
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().height(5.dp),
          color = if (remaining < 0) OutflowRed else InflowGreen,
          trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(modifier = Modifier.height(7.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            text = if (remaining >= 0) "ETB ${fmt(remaining)} remaining" else "ETB ${fmt(-remaining)} over budget",
            style = MaterialTheme.typography.labelMedium,
            color = if (remaining >= 0) InflowGreen else OutflowRed
          )
          Text("of ETB ${fmt(monthlyBudget)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("MONEY IN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("ETB ${fmt(income)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = InflowGreen)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text("ACTIVE GOALS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("${customGoals.count { !it.isAchieved }}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
      }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 14.dp)
          .height(1.dp)
          .background(MaterialTheme.colorScheme.outlineVariant)
      )
    }

    if (budgetRows.isNotEmpty()) {
      item {
        Text("Budget lines", style = MaterialTheme.typography.titleMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif), fontWeight = FontWeight.Medium)
      }
      items(budgetRows, key = { it.first.id }) { (budget, actual) ->
        val limit = budget.targetAmount + budget.rolledOverAmount
        val percent = if (limit > 0) (actual / limit).toFloat().coerceIn(0f, 1f) else 0f
        Column {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(budget.categoryName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("ETB ${fmt(actual)} / ${fmt(limit)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { percent },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = if (percent >= budget.alertPercentile / 100f) OutflowRed else InflowGreen,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
          )
        }
      }
    }

    if (customGoals.isNotEmpty()) {
      item {
        Column {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp)
              .height(1.dp)
              .background(MaterialTheme.colorScheme.outlineVariant)
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text("Savings goals", style = MaterialTheme.typography.titleMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif), fontWeight = FontWeight.Medium)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "ETB ${fmt(goalSaved)} saved of ETB ${fmt(goalTotal)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

private fun Double.ifEmpty(default: () -> Double): Double = if (this <= 0) default() else this

// ─────────────────────────────────────────────────────────────
// Dialogs
// ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateBudgetDialog(
  transactions: List<TransactionEntity>,
  monthKey: String,
  onDismiss: () -> Unit,
  onSave: (BudgetItem) -> Unit
) {
  val defaultCategory = remember {
    com.example.model.TransactionCategory.FOOD_DINING.displayName
  }
  var categoryName by remember { mutableStateOf(defaultCategory) }
  var amountStr by remember { mutableStateOf("5000") }
  var frequency by remember { mutableStateOf("Monthly") }
  var dedicatedBankId by remember { mutableStateOf("ALL") }
  var isRolloverEnabled by remember { mutableStateOf(false) }
  var rolloverDestination by remember { mutableStateOf("NEXT_BUDGET") }
  var alertPercentile by remember { mutableIntStateOf(80) }

  val categories = remember {
    listOf("All Expenses") + com.example.model.TransactionCategory.expenseCategories.map { it.displayName }
  }
  val frequencies = listOf("Weekly", "Bi-weekly", "Monthly")

  val detectedBanks = remember(transactions) {
    transactions.groupBy { it.bankId }.mapNotNull { (bId, txs) ->
      val shortName = txs.firstOrNull()?.bankProvider ?: bId.uppercase()
      bId to shortName
    }
  }
  val bankOptions = remember(detectedBanks) {
    listOf("ALL" to "All Linked Accounts") + detectedBanks
  }
  val percentiles = listOf(50, 75, 80, 90, 100)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Expense Budget") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Expense Category", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          categories.forEach { cat ->
            FilterChip(
              selected = categoryName == cat,
              onClick = { categoryName = cat },
              label = { Text(cat, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = amountStr,
          onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
          label = { Text("Budget Limit (ETB)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Recurrence Frequency", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          frequencies.forEach { freq ->
            FilterChip(
              selected = frequency == freq,
              onClick = { frequency = freq },
              label = { Text(freq, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Dedicated Bank Account", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          bankOptions.forEach { (id, label) ->
            FilterChip(
              selected = dedicatedBankId == id,
              onClick = { dedicatedBankId = id },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Enable Leftover Rollover", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text("Roll unspent funds to next period or savings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
          }
          androidx.compose.material3.Switch(
            checked = isRolloverEnabled,
            onCheckedChange = { isRolloverEnabled = it },
            colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = InflowGreen)
          )
        }

        if (isRolloverEnabled) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = rolloverDestination == "NEXT_BUDGET",
              onClick = { rolloverDestination = "NEXT_BUDGET" },
              label = { Text("Add to Next Budget", fontSize = 10.sp) }
            )
            FilterChip(
              selected = rolloverDestination == "SAVINGS_GOAL",
              onClick = { rolloverDestination = "SAVINGS_GOAL" },
              label = { Text("Move to Savings Goal", fontSize = 10.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Alert Threshold Percentile", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text("Receive push alert when spend crosses threshold", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          percentiles.forEach { p ->
            FilterChip(
              selected = alertPercentile == p,
              onClick = { alertPercentile = p },
              label = { Text("$p%", fontSize = 11.sp) }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = amountStr.toDoubleOrNull() ?: 5000.0
          onSave(
            BudgetItem(
              categoryName = categoryName,
              targetAmount = amt,
              frequency = frequency,
              dedicatedBankId = dedicatedBankId,
              isRolloverEnabled = isRolloverEnabled,
              rolloverDestination = rolloverDestination,
              alertPercentile = alertPercentile,
              isIncome = false,
              monthKey = monthKey
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
      ) { Text("Save Expense Budget") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateGoalDialog(
  transactions: List<TransactionEntity>,
  onDismiss: () -> Unit,
  onSave: (GoalItem) -> Unit
) {
  var purposeCategory by remember { mutableStateOf("Car") }
  var title by remember { mutableStateOf("Buy Car") }
  var targetStr by remember { mutableStateOf("50000") }
  var initialStr by remember { mutableStateOf("2500") }
  var horizonMonths by remember { mutableIntStateOf(12) }
  var dedicatedBankId by remember { mutableStateOf("ALL") }
  var incomeAllocatePercent by remember { mutableStateOf(5.0) }

  val purposeOptions = listOf(
    "Car" to "Buy Car",
    "Home" to "Buy Home",
    "Vacation" to "Plan Vacation",
    "Debt" to "Pay Off Debt",
    "Buffer" to "Emergency Buffer",
    "Equb" to "Equb Pool",
    "Custom" to "Custom Goal"
  )
  val horizonOptions = listOf(3 to "3 Months", 6 to "6 Months", 12 to "1 Year", 24 to "2 Years")
  val percentOptions = listOf(5.0 to "5%", 10.0 to "10%", 15.0 to "15%", 20.0 to "20%")

  val detectedBanks = remember(transactions) {
    transactions.groupBy { it.bankId }.mapNotNull { (bId, txs) ->
      val shortName = txs.firstOrNull()?.bankProvider ?: bId.uppercase()
      bId to shortName
    }
  }
  val bankOptions = remember(detectedBanks) {
    listOf("ALL" to "All Linked Accounts") + detectedBanks
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Financial Goal") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Goal Purpose", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          purposeOptions.forEach { (cat, label) ->
            FilterChip(
              selected = purposeCategory == cat,
              onClick = {
                purposeCategory = cat
                if (cat != "Custom") title = label
              },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Goal Title") },
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = targetStr,
          onValueChange = { targetStr = it.filter { ch -> ch.isDigit() } },
          label = { Text("Target Goal Amount (ETB)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Target Completion Horizon", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          horizonOptions.forEach { (m, label) ->
            FilterChip(
              selected = horizonMonths == m,
              onClick = { horizonMonths = m },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Dedicated Bank Account", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          bankOptions.forEach { (id, label) ->
            FilterChip(
              selected = dedicatedBankId == id,
              onClick = { dedicatedBankId = id },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Auto-Income Suggested Allocation", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text("CFO notification will suggest this % when new income arrives", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          percentOptions.forEach { (p, label) ->
            FilterChip(
              selected = incomeAllocatePercent == p,
              onClick = { incomeAllocatePercent = p },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = initialStr,
          onValueChange = { initialStr = it.filter { ch -> ch.isDigit() } },
          label = { Text("Initial Deposit (ETB)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank()) {
            val target = targetStr.toDoubleOrNull() ?: 10000.0
            val initial = initialStr.toDoubleOrNull() ?: 0.0
            onSave(
              GoalItem(
                title = title.trim(),
                purposeCategory = purposeCategory,
                targetAmount = target,
                currentAmount = initial,
                targetHorizonMonths = horizonMonths,
                dedicatedBankId = dedicatedBankId,
                incomeAllocatePercent = incomeAllocatePercent
              )
            )
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
      ) { Text("Create Goal") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditGoalDialog(
  goal: GoalItem,
  transactions: List<TransactionEntity>,
  onDismiss: () -> Unit,
  onSave: (GoalItem) -> Unit
) {
  var purposeCategory by remember { mutableStateOf(goal.purposeCategory) }
  var title by remember { mutableStateOf(goal.title) }
  var targetStr by remember { mutableStateOf(goal.targetAmount.toInt().toString()) }
  var currentStr by remember { mutableStateOf(goal.currentAmount.toInt().toString()) }
  var horizonMonths by remember { mutableIntStateOf(goal.targetHorizonMonths) }
  var dedicatedBankId by remember { mutableStateOf(goal.dedicatedBankId) }
  var incomeAllocatePercent by remember { mutableStateOf(goal.incomeAllocatePercent) }

  val purposeOptions = listOf(
    "Car" to "Buy Car",
    "Home" to "Buy Home",
    "Vacation" to "Plan Vacation",
    "Debt" to "Pay Off Debt",
    "Buffer" to "Emergency Buffer",
    "Equb" to "Equb Pool",
    "Custom" to "Custom Goal"
  )
  val horizonOptions = listOf(3 to "3 Months", 6 to "6 Months", 12 to "1 Year", 24 to "2 Years")
  val percentOptions = listOf(5.0 to "5%", 10.0 to "10%", 15.0 to "15%", 20.0 to "20%")

  val detectedBanks = remember(transactions) {
    transactions.groupBy { it.bankId }.mapNotNull { (bId, txs) ->
      val shortName = txs.firstOrNull()?.bankProvider ?: bId.uppercase()
      bId to shortName
    }
  }
  val bankOptions = remember(detectedBanks) {
    listOf("ALL" to "All Linked Accounts") + detectedBanks
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Financial Goal") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Goal Purpose", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          purposeOptions.forEach { (cat, label) ->
            FilterChip(
              selected = purposeCategory == cat,
              onClick = {
                purposeCategory = cat
                if (cat != "Custom" && title.isBlank()) title = label
              },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Goal Title") },
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = targetStr,
          onValueChange = { targetStr = it.filter { ch -> ch.isDigit() } },
          label = { Text("Target Goal Amount (ETB)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = currentStr,
          onValueChange = { currentStr = it.filter { ch -> ch.isDigit() } },
          label = { Text("Current Saved Amount (ETB)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Target Horizon", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          horizonOptions.forEach { (m, label) ->
            FilterChip(
              selected = horizonMonths == m,
              onClick = { horizonMonths = m },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Auto-Allocate from New Income", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text("Dinar will suggest this deposit whenever new bank income arrives", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          percentOptions.forEach { (pct, label) ->
            FilterChip(
              selected = incomeAllocatePercent == pct,
              onClick = { incomeAllocatePercent = pct },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Dedicated Bank Account", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          bankOptions.forEach { (id, label) ->
            FilterChip(
              selected = dedicatedBankId == id,
              onClick = { dedicatedBankId = id },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val targetAmt = targetStr.toDoubleOrNull() ?: goal.targetAmount
          val currAmt = currentStr.toDoubleOrNull() ?: goal.currentAmount
          onSave(
            goal.copy(
              title = title.ifBlank { "My Goal" },
              purposeCategory = purposeCategory,
              targetAmount = targetAmt,
              currentAmount = currAmt,
              targetHorizonMonths = horizonMonths,
              dedicatedBankId = dedicatedBankId,
              incomeAllocatePercent = incomeAllocatePercent
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
      ) { Text("Save Changes") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditBudgetDialog(
  budget: BudgetItem,
  transactions: List<TransactionEntity>,
  onDismiss: () -> Unit,
  onSave: (BudgetItem) -> Unit
) {
  var amountStr by remember { mutableStateOf(budget.targetAmount.toInt().toString()) }
  var frequency by remember { mutableStateOf(budget.frequency) }
  var dedicatedBankId by remember { mutableStateOf(budget.dedicatedBankId) }
  var isRolloverEnabled by remember { mutableStateOf(budget.isRolloverEnabled) }
  var rolloverDestination by remember { mutableStateOf(budget.rolloverDestination) }
  var alertPercentile by remember { mutableIntStateOf(budget.alertPercentile) }

  val frequencies = listOf("Weekly", "Bi-weekly", "Monthly")
  val detectedBanks = remember(transactions) {
    transactions.groupBy { it.bankId }.mapNotNull { (bId, txs) ->
      val shortName = txs.firstOrNull()?.bankProvider ?: bId.uppercase()
      bId to shortName
    }
  }
  val bankOptions = remember(detectedBanks) {
    listOf("ALL" to "All Linked Accounts") + detectedBanks
  }
  val percentiles = listOf(50, 75, 80, 90, 100)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit ${budget.categoryName} Budget") },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(
          value = amountStr,
          onValueChange = { amountStr = it.filter { ch -> ch.isDigit() } },
          label = { Text("Budget Limit (ETB)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Recurrence Frequency", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          frequencies.forEach { freq ->
            FilterChip(
              selected = frequency == freq,
              onClick = { frequency = freq },
              label = { Text(freq, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Dedicated Bank Account", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          bankOptions.forEach { (id, label) ->
            FilterChip(
              selected = dedicatedBankId == id,
              onClick = { dedicatedBankId = id },
              label = { Text(label, fontSize = 11.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Enable Leftover Rollover", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text("Roll unspent funds to next period or savings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
          }
          androidx.compose.material3.Switch(
            checked = isRolloverEnabled,
            onCheckedChange = { isRolloverEnabled = it },
            colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = InflowGreen)
          )
        }

        if (isRolloverEnabled) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = rolloverDestination == "NEXT_BUDGET",
              onClick = { rolloverDestination = "NEXT_BUDGET" },
              label = { Text("Add to Next Budget", fontSize = 10.sp) }
            )
            FilterChip(
              selected = rolloverDestination == "SAVINGS_GOAL",
              onClick = { rolloverDestination = "SAVINGS_GOAL" },
              label = { Text("Move to Savings Goal", fontSize = 10.sp) }
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Alert Threshold Percentile", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          percentiles.forEach { p ->
            FilterChip(
              selected = alertPercentile == p,
              onClick = { alertPercentile = p },
              label = { Text("$p%", fontSize = 11.sp) }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = amountStr.toDoubleOrNull() ?: budget.targetAmount
          onSave(
            budget.copy(
              targetAmount = amt,
              frequency = frequency,
              dedicatedBankId = dedicatedBankId,
              isRolloverEnabled = isRolloverEnabled,
              rolloverDestination = rolloverDestination,
              alertPercentile = alertPercentile
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
      ) { Text("Update Budget") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}
