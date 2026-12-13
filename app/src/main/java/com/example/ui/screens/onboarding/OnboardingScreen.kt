package com.example.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * Onboarding no longer asks the user to pick a bank. The SMS scan covers every
 * supported Ethiopian bank / mobile-money sender found on the device.
 *
 * onComplete(syncRealData): true = start scanning SMS, false = skip to dashboard.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun OnboardingScreen(
  onComplete: (syncRealData: Boolean) -> Unit
) {
  var currentStep by remember { mutableIntStateOf(1) }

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
          2 -> StepScanAllBanks(
            onNext = { currentStep = 3 }
          )
          3 -> StepSmsSetup(
            permissionsState = smsPermissionsState,
            onStartRealSync = {
              if (smsPermissionsState.allPermissionsGranted) {
                onComplete(true)
              } else {
                smsPermissionsState.launchMultiplePermissionRequest()
                onComplete(true)
              }
            },
            onSkipToDashboard = {
              onComplete(false)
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
          .background(MaterialTheme.colorScheme.surface)
          .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Image(
          painter = painterResource(com.example.R.drawable.dinar_coin),
          contentDescription = "Dinar coin emblem",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().padding(5.dp)
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      Text(
        text = "Dinar Personal CFO",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "A clearer view of your money, across Ethiopian banks and mobile wallets.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(28.dp))

      // Feature bullet cards
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FeaturePill(
          icon = Icons.Filled.MarkEmailRead,
          title = "All Your Banks, Automatically",
          description = "Finds messages from every Ethiopian bank and Telebirr on your phone, starting from Sep 11, 2025."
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
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = Color.White
      )
    ) {
      Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.Bold)
      Spacer(modifier = Modifier.width(8.dp))
      Icon(Icons.Filled.ChevronRight, contentDescription = null)
    }
  }
}

/** Step 2: replaces the old "Select Primary Bank" step. Nothing to choose, just explains the scan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepScanAllBanks(onNext: () -> Unit) {
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Box(
        modifier = Modifier
          .size(76.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surface)
          .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          Icons.Filled.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(38.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "We Scan All Your Banks",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "No need to choose a bank. Dinar reads your SMS inbox for transactions from supported Ethiopian banks and mobile wallets.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(20.dp))

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FeaturePill(
          icon = Icons.Filled.AccountBalance,
          title = "Every bank, one place",
          description = "All the banks that texted this phone are combined into a single picture of your money."
        )
        FeaturePill(
          icon = Icons.Filled.Security,
          title = "Financial messages only",
          description = "Bank and mobile-money messages are picked out. Chats with friends and family are not used."
        )
        FeaturePill(
          icon = Icons.Filled.MarkEmailRead,
          title = "Full history in one scan",
          description = "Everything from Sep 11, 2025 up to today is imported at once."
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "Banks we recognize",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )

      Spacer(modifier = Modifier.height(10.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        EthiopianBank.entries.forEach { bank ->
          BankChip(bank)
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }

    Spacer(modifier = Modifier.height(12.dp))

    ElevatedButton(
      onClick = onNext,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("onboarding_continue_bank_button"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.elevatedButtonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = Color.White
      )
    ) {
      Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.Bold)
      Spacer(modifier = Modifier.width(8.dp))
      Icon(Icons.Filled.ChevronRight, contentDescription = null)
    }
  }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun StepSmsSetup(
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
          .background(MaterialTheme.colorScheme.surface)
          .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          Icons.Filled.Security,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(38.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "Real SMS Synchronization",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Dinar scans this device's SMS inbox for bank and mobile-money transactions. Only messages that match supported transaction formats are imported.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = Color.White
        )
      ) {
        Icon(Icons.Filled.MarkEmailRead, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Scan All My Bank SMS", fontWeight = FontWeight.Bold)
      }

      OutlinedButton(
        onClick = onSkipToDashboard,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("skip_to_dashboard_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
      ) {
        Text("Continue to Dashboard", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun BankChip(bank: EthiopianBank) {
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(20.dp))
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(10.dp)
        .clip(CircleShape)
        .background(bank.primaryColor)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = bank.shortName,
      color = MaterialTheme.colorScheme.onSurface,
      fontWeight = FontWeight.SemiBold,
      fontSize = 12.sp
    )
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
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
      .padding(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center
    ) {
      Icon(icon, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(18.dp))
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column {
      Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
      Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}