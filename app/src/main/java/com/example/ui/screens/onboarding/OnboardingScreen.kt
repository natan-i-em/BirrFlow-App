package com.example.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.example.model.EthiopianBank
import com.example.ui.permissions.SmsPermissionCard
import com.example.ui.permissions.rememberSmsPermissionsState
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteMidnight
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import com.google.accompanist.permissions.ExperimentalPermissionsApi

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun OnboardingScreen(
  onComplete: (bank: EthiopianBank, syncRealData: Boolean, customAccount: String?) -> Unit
) {
  var currentStep by remember { mutableIntStateOf(1) }
  var selectedBank by remember { mutableStateOf(EthiopianBank.CBE) }
  var enteredAccountNumber by remember { mutableStateOf("") }

  // Accompanist Permissions integration
  val smsPermissionsState = rememberSmsPermissionsState()

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = PaletteMidnight
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Step Indicator Dots
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 16.dp),
        horizontalArrangement = Arrangement.Center
      ) {
        listOf(1, 2, 3).forEach { step ->
          val isActive = currentStep == step
          val isDone = currentStep > step
          Box(
            modifier = Modifier
              .padding(horizontal = 4.dp)
              .height(6.dp)
              .width(if (isActive) 28.dp else 12.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(
                if (isActive) InflowGreen else if (isDone) PalettePeriwinkle else PaletteSteelBlue.copy(alpha = 0.4f)
              )
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      AnimatedContent(targetState = currentStep, label = "OnboardingStep") { step ->
        when (step) {
          1 -> StepWelcome(
            onNext = { currentStep = 2 }
          )
          2 -> StepSelectBank(
            selectedBank = selectedBank,
            accountNumber = enteredAccountNumber,
            onAccountNumberChange = { enteredAccountNumber = it },
            onBankSelected = { selectedBank = it },
            onNext = { currentStep = 3 }
          )
          3 -> StepSmsSetup(
            selectedBank = selectedBank,
            permissionsState = smsPermissionsState,
            onStartRealSync = {
              val customAcc = enteredAccountNumber.trim().takeIf { it.isNotBlank() }
              if (smsPermissionsState.allPermissionsGranted) {
                onComplete(selectedBank, true, customAcc)
              } else {
                smsPermissionsState.launchMultiplePermissionRequest()
                onComplete(selectedBank, true, customAcc)
              }
            },
            onSkipToDashboard = {
              val customAcc = enteredAccountNumber.trim().takeIf { it.isNotBlank() }
              onComplete(selectedBank, false, customAcc)
            }
          )
        }
      }
    }
  }
}

@Composable
private fun StepWelcome(onNext: () -> Unit) {
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.Center
    ) {
      // Hero Emblem
      Box(
        modifier = Modifier
          .size(90.dp)
          .clip(CircleShape)
          .background(PaletteDeepNavy)
          .border(2.dp, PaletteSteelBlue, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          Icons.Filled.AccountBalance,
          contentDescription = "BirrFlow Crest",
          tint = PaletteWarmCream,
          modifier = Modifier.size(46.dp)
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      Text(
        text = "BirrFlow Personal CFO",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        color = PaletteWarmCream
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Automated financial intelligence for Ethiopian Banking. Zero manual transaction entry.",
        style = MaterialTheme.typography.bodyMedium,
        color = PalettePeriwinkle,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(28.dp))

      // Feature bullet cards
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FeaturePill(
          icon = Icons.Filled.MarkEmailRead,
          title = "Real SMS Banking Ingestion",
          description = "Fetches CBE, Telebirr & bank messages starting from Sep 11, 2025."
        )
        FeaturePill(
          icon = Icons.Filled.Link,
          title = "Verified Receipt Link Scraping",
          description = "Scrapes CBE receipt URLs to verify authentic transactions and reasons."
        )
        FeaturePill(
          icon = Icons.AutoMirrored.Filled.TrendingUp,
          title = "Visual Graphs & Heatmap Calendar",
          description = "Track daily cashflow PnL and monthly inflow/outflow curves."
        )
        FeaturePill(
          icon = Icons.Filled.AutoAwesome,
          title = "Multi-Turn Gemini CFO Chatbot",
          description = "Ask questions, analyze VAT/fees, and get personalized financial advice."
        )
      }
    }

    ElevatedButton(
      onClick = onNext,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("onboarding_get_started_button"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.elevatedButtonColors(
        containerColor = PaletteSteelBlue,
        contentColor = PaletteWarmCream
      )
    ) {
      Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.Bold)
      Spacer(modifier = Modifier.width(8.dp))
      Icon(Icons.Filled.ChevronRight, contentDescription = null)
    }
  }
}

@Composable
private fun StepSelectBank(
  selectedBank: EthiopianBank,
  accountNumber: String,
  onAccountNumberChange: (String) -> Unit,
  onBankSelected: (EthiopianBank) -> Unit,
  onNext: () -> Unit
) {
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(
      text = "Select Primary Bank",
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      color = PaletteWarmCream
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = "BirrFlow will filter and backup transactions for your selected financial provider.",
      style = MaterialTheme.typography.bodyMedium,
      color = PalettePeriwinkle,
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(14.dp))

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      items(EthiopianBank.entries) { bank ->
        val isSelected = selectedBank == bank
        BankCard(
          bank = bank,
          isSelected = isSelected,
          onSelect = { onBankSelected(bank) }
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    OutlinedTextField(
      value = accountNumber,
      onValueChange = onAccountNumberChange,
      label = { Text("Bank Account Number (Optional)", color = PaletteWarmCream, fontSize = 12.sp) },
      placeholder = { Text("e.g. 1000123456789 (or auto-detect from SMS)", fontSize = 12.sp, color = PalettePeriwinkle.copy(alpha = 0.6f)) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = InflowGreen,
        unfocusedBorderColor = PaletteSteelBlue.copy(alpha = 0.6f),
        focusedTextColor = PaletteWarmCream,
        unfocusedTextColor = PaletteWarmCream,
        focusedContainerColor = PaletteDeepNavy.copy(alpha = 0.5f),
        unfocusedContainerColor = PaletteDeepNavy.copy(alpha = 0.5f)
      ),
      shape = RoundedCornerShape(12.dp)
    )

    Spacer(modifier = Modifier.height(12.dp))

    ElevatedButton(
      onClick = onNext,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("onboarding_continue_bank_button"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.elevatedButtonColors(
        containerColor = PaletteSteelBlue,
        contentColor = PaletteWarmCream
      )
    ) {
      Text("Continue with ${selectedBank.shortName}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
      Spacer(modifier = Modifier.width(8.dp))
      Icon(Icons.Filled.ChevronRight, contentDescription = null)
    }
  }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun StepSmsSetup(
  selectedBank: EthiopianBank,
  permissionsState: com.google.accompanist.permissions.MultiplePermissionsState,
  onStartRealSync: () -> Unit,
  onSkipToDashboard: () -> Unit
) {
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.Center
    ) {
      Box(
        modifier = Modifier
          .size(76.dp)
          .clip(CircleShape)
          .background(PaletteDeepNavy)
          .border(2.dp, PaletteSteelBlue, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          Icons.Filled.Security,
          contentDescription = null,
          tint = PaletteWarmCream,
          modifier = Modifier.size(38.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "Real SMS Synchronization",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = PaletteWarmCream
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "BirrFlow will scan your device SMS inbox for ${selectedBank.displayName} records from September 11, 2025 up to the present date.",
        style = MaterialTheme.typography.bodyMedium,
        color = PalettePeriwinkle,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(20.dp))

      // Accompanist Permissions card
      SmsPermissionCard(
        permissionState = permissionsState,
        onPermissionGranted = onStartRealSync
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      ElevatedButton(
        onClick = onStartRealSync,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("grant_sms_permission_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.elevatedButtonColors(
          containerColor = PaletteSteelBlue,
          contentColor = PaletteWarmCream
        )
      ) {
        Icon(Icons.Filled.MarkEmailRead, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Start SMS Sync (From Sep 11, 2025)", fontWeight = FontWeight.Bold)
      }

      OutlinedButton(
        onClick = onSkipToDashboard,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("skip_to_dashboard_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
          contentColor = PalettePeriwinkle
        )
      ) {
        Text("Continue to Dashboard", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun BankCard(
  bank: EthiopianBank,
  isSelected: Boolean,
  onSelect: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(if (isSelected) PaletteDeepNavy else PaletteMidnight)
      .border(
        width = if (isSelected) 2.dp else 1.dp,
        color = if (isSelected) InflowGreen else PaletteSteelBlue,
        shape = RoundedCornerShape(16.dp)
      )
      .clickable(onClick = onSelect)
      .padding(14.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(bank.primaryColor),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = bank.shortName.take(3),
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
          Text(
            text = bank.displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PaletteWarmCream
          )
          Text(
            text = bank.description,
            style = MaterialTheme.typography.bodySmall,
            color = PalettePeriwinkle
          )
        }
      }

      if (isSelected) {
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(InflowGreen),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Filled.Check, contentDescription = "Selected", tint = PaletteMidnight, modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@Composable
private fun FeaturePill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  description: String
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(PaletteDeepNavy)
      .border(1.dp, PaletteSteelBlue.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
      .padding(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(CircleShape)
        .background(PaletteSteelBlue.copy(alpha = 0.5f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(icon, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(18.dp))
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column {
      Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PaletteWarmCream)
      Text(text = description, style = MaterialTheme.typography.bodySmall, color = PalettePeriwinkle)
    }
  }
}
