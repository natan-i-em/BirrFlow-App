package com.example.ui.screens.settings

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.FinancialSituationProfile
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.Marigold
import com.example.ui.theme.OutflowRed
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinancialSituationModal(
  initialProfile: FinancialSituationProfile,
  onDismiss: () -> Unit,
  onSaveProfile: (FinancialSituationProfile) -> Unit
) {
  // State for all questions
  var workStatus by remember { mutableStateOf(initialProfile.workStatus) }
  var monthlyIncomeStr by remember { mutableStateOf(if (initialProfile.monthlyIncome > 0) initialProfile.monthlyIncome.toInt().toString() else "") }
  var hasSideHustle by remember { mutableStateOf(initialProfile.hasSideHustle) }
  var sideHustleIncomeStr by remember { mutableStateOf(if (initialProfile.sideHustleIncome > 0) initialProfile.sideHustleIncome.toInt().toString() else "") }
  var daysUntilNextIncomeStr by remember { mutableStateOf(initialProfile.daysUntilNextIncome.toString()) }

  var hasDebt by remember { mutableStateOf(initialProfile.hasDebt) }
  var debtTotalStr by remember { mutableStateOf(if (initialProfile.debtTotalAmount > 0) initialProfile.debtTotalAmount.toInt().toString() else "") }
  var debtMonthlyStr by remember { mutableStateOf(if (initialProfile.debtMonthlyPayment > 0) initialProfile.debtMonthlyPayment.toInt().toString() else "") }
  var debtClassification by remember { mutableStateOf(initialProfile.debtClassification) }
  var debtUrgency by remember { mutableStateOf(initialProfile.debtUrgency) }

  // Recurring payments
  var rentAmountStr by remember { mutableStateOf(if (initialProfile.rentAmount > 0) initialProfile.rentAmount.toInt().toString() else "") }
  var rentDayStr by remember { mutableStateOf(initialProfile.rentDueDay.toString()) }

  var waterAmountStr by remember { mutableStateOf(if (initialProfile.waterAmount > 0) initialProfile.waterAmount.toInt().toString() else "") }
  var waterDayStr by remember { mutableStateOf(initialProfile.waterDueDay.toString()) }

  var electricAmountStr by remember { mutableStateOf(if (initialProfile.electricAmount > 0) initialProfile.electricAmount.toInt().toString() else "") }
  var electricDayStr by remember { mutableStateOf(initialProfile.electricDueDay.toString()) }

  var internetAmountStr by remember { mutableStateOf(if (initialProfile.internetAmount > 0) initialProfile.internetAmount.toInt().toString() else "") }
  var internetDayStr by remember { mutableStateOf(initialProfile.internetDueDay.toString()) }

  var subscriptionAmountStr by remember { mutableStateOf(if (initialProfile.subscriptionAmount > 0) initialProfile.subscriptionAmount.toInt().toString() else "") }
  var subscriptionDayStr by remember { mutableStateOf(initialProfile.subscriptionDueDay.toString()) }

  var primaryExpectation by remember { mutableStateOf(initialProfile.primaryExpectation) }
  var customGoalsNotes by remember { mutableStateOf(initialProfile.customGoalsNotes) }

  val workStatusOptions = listOf("Employee", "Freelancer", "Business Owner", "Student", "Other")
  val debtClassOptions = listOf("Personal Loan", "Bank Loan", "Equb Obligation", "Informal/Family", "Overdraft/Credit")
  val urgencyOptions = listOf("High (Urgent)", "Medium (Standard)", "Low (Flexible)")
  val expectationOptions = listOf(
    "Automate Daily Safe-to-Spend Budgeting",
    "Build a 20% Emergency Reserve",
    "Accelerate Debt Payoff",
    "Eliminate Bank Fee & VAT Leaks",
    "Cashflow Velocity & Deficit Warnings"
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .fillMaxHeight(0.92f)
        .clip(RoundedCornerShape(24.dp))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Modal Header
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(horizontal = 20.dp, vertical = 16.dp)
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
                  .background(InflowGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  Icons.Filled.Assignment,
                  contentDescription = null,
                  tint = InflowGreen,
                  modifier = Modifier.size(22.dp)
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Current Financial Situation",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Income, liabilities, bills & BirrFlow expectations",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            IconButton(onClick = onDismiss) {
              Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
            }
          }
        }

        // Scrollable Questionnaire Content
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
          // SECTION 1: Work Status & Income
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              SectionHeader(
                icon = Icons.Filled.Work,
                title = "1. Employment & Income",
                subtitle = "Select your current work status and earnings"
              )
              Spacer(modifier = Modifier.height(12.dp))

              Text("Work Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                workStatusOptions.forEach { status ->
                  FilterChip(
                    selected = workStatus == status,
                    onClick = { workStatus = status },
                    label = { Text(status) },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = InflowGreen,
                      selectedLabelColor = Color.White
                    )
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))
              OutlinedTextField(
                value = monthlyIncomeStr,
                onValueChange = { monthlyIncomeStr = it.filter { ch -> ch.isDigit() } },
                label = { Text("Primary Monthly Income (ETB)") },
                placeholder = { Text("e.g. 35,000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
              )

              Spacer(modifier = Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Side Hustle / Secondary Income", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                  Text("Do you have additional income streams?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                  checked = hasSideHustle,
                  onCheckedChange = { hasSideHustle = it },
                  colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = InflowGreen)
                )
              }

              AnimatedVisibility(visible = hasSideHustle) {
                Column {
                  Spacer(modifier = Modifier.height(10.dp))
                  OutlinedTextField(
                    value = sideHustleIncomeStr,
                    onValueChange = { sideHustleIncomeStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Expected Side Hustle Income (ETB/month)") },
                    placeholder = { Text("e.g. 15,000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))
              OutlinedTextField(
                value = daysUntilNextIncomeStr,
                onValueChange = { daysUntilNextIncomeStr = it.filter { ch -> ch.isDigit() } },
                label = { Text("Days Until Next Income (Budget Horizon)") },
                placeholder = { Text("30") },
                supportingText = { Text("Irregular/Freelance? Use 30 days conservative default or enter expected days.") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
              )
            }
          }

          // SECTION 2: Debt Assessment
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              SectionHeader(
                icon = Icons.Filled.PriorityHigh,
                title = "2. Debt & Obligations",
                subtitle = "Tell us about any loans or outstanding balances"
              )
              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Active Debts or Loans?", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                  Text("Do you currently carry any debts to repay?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                  checked = hasDebt,
                  onCheckedChange = { hasDebt = it },
                  colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = OutflowRed)
                )
              }

              AnimatedVisibility(visible = hasDebt) {
                Column {
                  Spacer(modifier = Modifier.height(12.dp))
                  OutlinedTextField(
                    value = debtTotalStr,
                    onValueChange = { debtTotalStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Total Outstanding Debt (ETB)") },
                    placeholder = { Text("e.g. 50,000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                  )

                  Spacer(modifier = Modifier.height(12.dp))
                  OutlinedTextField(
                    value = debtMonthlyStr,
                    onValueChange = { debtMonthlyStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Monthly Debt/Loan Repayment (ETB)") },
                    placeholder = { Text("e.g. 5,000") },
                    supportingText = { Text("Subtracted as a priority bill before calculating safe spend") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                  )

                  Spacer(modifier = Modifier.height(12.dp))
                  Text("Classification", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                  Spacer(modifier = Modifier.height(6.dp))
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    debtClassOptions.forEach { cls ->
                      FilterChip(
                        selected = debtClassification == cls,
                        onClick = { debtClassification = cls },
                        label = { Text(cls) },
                        colors = FilterChipDefaults.filterChipColors(
                          selectedContainerColor = Marigold,
                          selectedLabelColor = Color.White
                        )
                      )
                    }
                  }

                  Spacer(modifier = Modifier.height(12.dp))
                  Text("Repayment Urgency", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                  Spacer(modifier = Modifier.height(6.dp))
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    urgencyOptions.forEach { urg ->
                      val urgColor = if (urg.startsWith("High")) OutflowRed else if (urg.startsWith("Medium")) Marigold else InflowGreen
                      FilterChip(
                        selected = debtUrgency == urg,
                        onClick = { debtUrgency = urg },
                        label = { Text(urg) },
                        colors = FilterChipDefaults.filterChipColors(
                          selectedContainerColor = urgColor,
                          selectedLabelColor = Color.White
                        )
                      )
                    }
                  }
                }
              }
            }
          }

          // SECTION 3: Monthly Recurring Payments & Bills
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              SectionHeader(
                icon = Icons.Filled.AccountBalanceWallet,
                title = "3. Recurring Bills & Due Dates",
                subtitle = "Input amounts and scheduled payment dates for monthly commitments"
              )
              Spacer(modifier = Modifier.height(14.dp))

              BillRowInput(
                icon = Icons.Filled.Home,
                label = "House Rent",
                amount = rentAmountStr,
                onAmountChange = { rentAmountStr = it },
                dueDay = rentDayStr,
                onDueDayChange = { rentDayStr = it }
              )

              Spacer(modifier = Modifier.height(10.dp))
              BillRowInput(
                icon = Icons.Filled.WaterDrop,
                label = "Water Payment",
                amount = waterAmountStr,
                onAmountChange = { waterAmountStr = it },
                dueDay = waterDayStr,
                onDueDayChange = { waterDayStr = it }
              )

              Spacer(modifier = Modifier.height(10.dp))
              BillRowInput(
                icon = Icons.Filled.ElectricBolt,
                label = "Electric Bill (EEU)",
                amount = electricAmountStr,
                onAmountChange = { electricAmountStr = it },
                dueDay = electricDayStr,
                onDueDayChange = { electricDayStr = it }
              )

              Spacer(modifier = Modifier.height(10.dp))
              BillRowInput(
                icon = Icons.Filled.Wifi,
                label = "Internet / Wifi",
                amount = internetAmountStr,
                onAmountChange = { internetAmountStr = it },
                dueDay = internetDayStr,
                onDueDayChange = { internetDayStr = it }
              )

              Spacer(modifier = Modifier.height(10.dp))
              BillRowInput(
                icon = Icons.Filled.Subscriptions,
                label = "Subscriptions / Other",
                amount = subscriptionAmountStr,
                onAmountChange = { subscriptionAmountStr = it },
                dueDay = subscriptionDayStr,
                onDueDayChange = { subscriptionDayStr = it }
              )

              val totalBills = (rentAmountStr.toDoubleOrNull() ?: 0.0) +
                (waterAmountStr.toDoubleOrNull() ?: 0.0) +
                (electricAmountStr.toDoubleOrNull() ?: 0.0) +
                (internetAmountStr.toDoubleOrNull() ?: 0.0) +
                (subscriptionAmountStr.toDoubleOrNull() ?: 0.0)

              Spacer(modifier = Modifier.height(14.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(InflowGreen.copy(alpha = 0.12f))
                  .padding(12.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Total Declared Commitments:",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "ETB %,.0f".format(Locale.US, totalBills),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InflowGreen
                  )
                }
              }
            }
          }

          // SECTION 4: What You Expect from BirrFlow
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              SectionHeader(
                icon = Icons.Filled.Info,
                title = "4. Your Goals with BirrFlow",
                subtitle = "What do you want your AI CFO to achieve for you?"
              )
              Spacer(modifier = Modifier.height(12.dp))

              Text("Primary Expectation", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                expectationOptions.forEach { exp ->
                  FilterChip(
                    selected = primaryExpectation == exp,
                    onClick = { primaryExpectation = exp },
                    label = { Text(exp) },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primary,
                      selectedLabelColor = Color.White
                    )
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))
              OutlinedTextField(
                value = customGoalsNotes,
                onValueChange = { customGoalsNotes = it },
                label = { Text("Personal Milestones or Notes (Optional)") },
                placeholder = { Text("e.g. Save 100k ETB for wedding, reduce restaurant dining...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3
              )
            }
          }
        }

        // Action Buttons Bar
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("Cancel")
            }

            Button(
              onClick = {
                val updatedProfile = FinancialSituationProfile(
                  workStatus = workStatus,
                  monthlyIncome = monthlyIncomeStr.toDoubleOrNull() ?: 0.0,
                  hasSideHustle = hasSideHustle,
                  sideHustleIncome = sideHustleIncomeStr.toDoubleOrNull() ?: 0.0,
                  hasDebt = hasDebt,
                  debtTotalAmount = debtTotalStr.toDoubleOrNull() ?: 0.0,
                  debtMonthlyPayment = debtMonthlyStr.toDoubleOrNull() ?: 0.0,
                  debtClassification = debtClassification,
                  debtUrgency = debtUrgency,
                  rentAmount = rentAmountStr.toDoubleOrNull() ?: 0.0,
                  rentDueDay = rentDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 1,
                  waterAmount = waterAmountStr.toDoubleOrNull() ?: 0.0,
                  waterDueDay = waterDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 10,
                  electricAmount = electricAmountStr.toDoubleOrNull() ?: 0.0,
                  electricDueDay = electricDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 15,
                  internetAmount = internetAmountStr.toDoubleOrNull() ?: 0.0,
                  internetDueDay = internetDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 20,
                  subscriptionAmount = subscriptionAmountStr.toDoubleOrNull() ?: 0.0,
                  subscriptionDueDay = subscriptionDayStr.toIntOrNull()?.coerceIn(1, 31) ?: 25,
                  daysUntilNextIncome = daysUntilNextIncomeStr.toIntOrNull()?.coerceIn(1, 365) ?: 30,
                  primaryExpectation = primaryExpectation,
                  customGoalsNotes = customGoalsNotes
                )
                onSaveProfile(updatedProfile)
                onDismiss()
              },
              modifier = Modifier.weight(1.5f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
            ) {
              Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Financial Profile", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SectionHeader(
  icon: ImageVector,
  title: String,
  subtitle: String
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun BillRowInput(
  icon: ImageVector,
  label: String,
  amount: String,
  onAmountChange: (String) -> Unit,
  dueDay: String,
  onDueDayChange: (String) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    OutlinedTextField(
      value = amount,
      onValueChange = { onAmountChange(it.filter { ch -> ch.isDigit() }) },
      label = { Text(label) },
      placeholder = { Text("0 ETB") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.weight(2f),
      shape = RoundedCornerShape(10.dp),
      singleLine = true
    )

    OutlinedTextField(
      value = dueDay,
      onValueChange = { onDueDayChange(it.filter { ch -> ch.isDigit() }.take(2)) },
      label = { Text("Due Day") },
      placeholder = { Text("1-31") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.weight(1f),
      shape = RoundedCornerShape(10.dp),
      singleLine = true
    )
  }
}
