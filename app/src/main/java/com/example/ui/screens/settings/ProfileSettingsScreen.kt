package com.example.ui.screens.settings

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SettingKeys
import com.example.model.EthiopianBank
import com.example.model.FinancialSituationProfile
import com.example.notification.BirrFlowNotificationManager
import com.example.ui.theme.BrandCharcoal
import com.example.ui.theme.BrandGold
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.Marigold
import com.example.ui.theme.OutflowRed
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue

@Composable
fun ProfileSettingsScreen(
  userName: String,
  userPhone: String,
  userEmail: String = "",
  accountNumber: String?,
  selectedBank: EthiopianBank,
  appLanguage: String = "en",
  trialStatus: com.example.model.TrialStatus = com.example.model.TrialStatus(state = com.example.model.SubscriptionPlanState.TRIAL_ACTIVE, daysRemaining = 14, isPro = false),
  isSyncing: Boolean,
  onUpdateProfileDetails: (name: String, phone: String, account: String) -> Unit,
  onSelectLanguage: (String) -> Unit = {},
  onOpenPaywall: () -> Unit = {},
  onSyncSms: () -> Unit,
  onClearTransactions: () -> Unit,
  onResetAllData: () -> Unit,
  onSignOut: () -> Unit = {}
) {
  val context = LocalContext.current

  var showEditProfileModal by remember { mutableStateOf(false) }
  var showLegalModal by remember { mutableStateOf<LegalDocumentType?>(null) }
  var showClearConfirmDialog by remember { mutableStateOf(false) }
  var showResetConfirmDialog by remember { mutableStateOf(false) }
  var showLogoutConfirmDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "Profile & Settings",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = "Manage your financial situation, bank telemetry & preferences",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    // 1. User Profile Card
    item {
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
                  .size(54.dp)
                  .clip(CircleShape)
                  .background(selectedBank.primaryColor.copy(alpha = 0.2f))
                  .border(2.dp, selectedBank.primaryColor, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = userName.firstOrNull()?.toString()?.uppercase() ?: "U",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = selectedBank.primaryColor
                )
              }

              Spacer(modifier = Modifier.width(14.dp))

              Column {
                Text(
                  text = userName.ifBlank { "BirrFlow User" },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Filled.Phone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = userPhone.ifBlank { "Not provided (Tap edit)" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                  text = userEmail.ifBlank { "Connected Account" },
                  style = MaterialTheme.typography.labelSmall,
                  color = InflowGreen,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }

            IconButton(
              onClick = { showEditProfileModal = true },
              modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .testTag("edit_profile_button")
            ) {
              Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = InflowGreen, modifier = Modifier.size(18.dp))
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Account & Subscription status badges
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (trialStatus.isPro) InflowGreen.copy(alpha = 0.15f) else BrandGold.copy(alpha = 0.2f))
                .border(1.dp, if (trialStatus.isPro) InflowGreen else BrandGold, RoundedCornerShape(8.dp))
                .clickable { onOpenPaywall() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = if (trialStatus.isPro) "BirrFlow Pro Active" else "Free Trial: ${trialStatus.daysRemaining} days remaining",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (trialStatus.isPro) InflowGreen else BrandGold
              )
            }

            if (!trialStatus.isPro) {
              TextButton(onClick = onOpenPaywall) {
                Text("Upgrade to Pro", fontWeight = FontWeight.Bold, color = BrandGold, fontSize = 12.sp)
              }
            }
          }
        }
      }
    }

    // Language Selection Card (የቋንቋ መረጣ)
    item {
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
            Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (appLanguage == "am") "የመተግበሪያው ቋንቋ (App Language)" else "App Language Selection",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (appLanguage == "am") "የእርስዎን ተመራጭ ቋንቋ ይምረጡ" else "Select your preferred language across the app",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (appLanguage == "en") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, if (appLanguage == "en") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                .clickable { onSelectLanguage("en") }
                .padding(14.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("English", fontWeight = FontWeight.Bold, color = if (appLanguage == "en") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                Text("English (US)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (appLanguage == "am") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, if (appLanguage == "am") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                .clickable { onSelectLanguage("am") }
                .padding(14.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("አማርኛ", fontWeight = FontWeight.Bold, color = if (appLanguage == "am") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                Text("Amharic", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }

    // Test Income Goal Alarm Card
    item {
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
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Goal Alarm Tester",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Simulate receiving new income and test the 5-minute repeating goal deposit wake alarm live",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = {
              com.example.notification.BirrFlowNotificationManager.postIncomeGoalSuggestionNotification(
                context = context,
                incomeAmount = 25000.0,
                suggestedAllocation = 2500.0,
                goalTitle = "Buy Car (10% Target)",
                goalId = "test_goal_id"
              )
              Toast.makeText(context, "Test Income Goal Alarm sent! 5-Min repeating wake alarm scheduled.", Toast.LENGTH_LONG).show()
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Test Income Goal Alarm (Test 5-Min Loop)", fontWeight = FontWeight.Bold, color = Color.White)
          }
        }
      }
    }

    // 6. Privacy Policy and Terms of Use Card
    item {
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
            Icon(Icons.Filled.Security, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Legal & Data Protection",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Review how BirrFlow secures your financial telemetry and banking data",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedButton(
              onClick = { showLegalModal = LegalDocumentType.PRIVACY_POLICY },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Privacy Policy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
              onClick = { showLegalModal = LegalDocumentType.TERMS_OF_USE },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Terms of Use", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // 7. SMS Sync & Ledger Health Card
    item {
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
            Icon(Icons.Filled.Sms, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "SMS Telemetry Sync",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Re-scan device inbox for ${selectedBank.shortName} debit and credit messages since Sep 11, 2025",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = onSyncSms,
            enabled = !isSyncing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
          ) {
            if (isSyncing) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Syncing SMS...", fontWeight = FontWeight.Bold)
            } else {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Force Resync ${selectedBank.shortName} SMS", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // 8. Data & Session Management Card
    item {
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
            Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = OutflowRed, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Storage & Database Reset",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Clear cached transactions or restart onboarding from scratch",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            OutlinedButton(
              onClick = { showClearConfirmDialog = true },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = OutflowRed)
            ) {
              Text("Clear Txns", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
              onClick = { showResetConfirmDialog = true },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) {
              Text("Reset All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // 9. Account Session & Sign Out Card
    item {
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
              Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Account Session",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(InflowGreen.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(InflowGreen))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Active Session", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InflowGreen)
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "Signed in as ${userEmail.ifBlank { "Firebase User" }}. Logging out terminates your session on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(16.dp))

          OutlinedButton(
            onClick = { showLogoutConfirmDialog = true },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("logout_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = OutflowRed),
            border = androidx.compose.foundation.BorderStroke(1.dp, OutflowRed.copy(alpha = 0.5f))
          ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Log Out of BirrFlow", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  // ───────────── MODALS & DIALOGS ─────────────

  // 1. Professional Profile Edit Modal
  if (showEditProfileModal) {
    ProfileEditModal(
      currentName = userName,
      currentPhone = userPhone,
      currentEmail = userEmail,
      currentAccount = accountNumber,
      selectedBank = selectedBank,
      onDismiss = { showEditProfileModal = false },
      onSave = { name, phone, account ->
        onUpdateProfileDetails(name, phone, account)
        Toast.makeText(context, "Profile details updated successfully", Toast.LENGTH_SHORT).show()
      }
    )
  }

  // 2. Legal Documents Modal (Privacy Policy / Terms of Use)
  showLegalModal?.let { docType ->
    LegalTermsModal(
      documentType = docType,
      onDismiss = { showLegalModal = null }
    )
  }

  // 3. Confirm Clear Transactions Dialog
  if (showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showClearConfirmDialog = false },
      icon = { Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = OutflowRed) },
      title = { Text("Clear All Transactions?") },
      text = { Text("This will permanently delete all parsed transactions. Your balance will be recalculated.") },
      confirmButton = {
        TextButton(
          onClick = {
            onClearTransactions()
            showClearConfirmDialog = false
          }
        ) {
          Text("Delete All", color = OutflowRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirmDialog = false }) { Text("Cancel") }
      }
    )
  }

  // 6. Confirm Reset All Data Dialog
  if (showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      icon = { Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = OutflowRed) },
      title = { Text("Reset Entire App?") },
      text = { Text("This will clear all transactions, reset preferences, and restart onboarding.") },
      confirmButton = {
        TextButton(
          onClick = {
            onResetAllData()
            showResetConfirmDialog = false
          }
        ) {
          Text("Reset", color = OutflowRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirmDialog = false }) { Text("Cancel") }
      }
    )
  }

  // 7. Confirm Log Out Dialog
  if (showLogoutConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showLogoutConfirmDialog = false },
      icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = OutflowRed) },
      title = { Text("Log Out of BirrFlow?", fontWeight = FontWeight.Bold) },
      text = { Text("Are you sure you want to log out? Your session will safely terminate on this device.") },
      confirmButton = {
        TextButton(
          onClick = {
            showLogoutConfirmDialog = false
            onSignOut()
          }
        ) {
          Text("Log Out", color = OutflowRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLogoutConfirmDialog = false }) { Text("Cancel") }
      }
    )
  }
}
