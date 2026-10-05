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
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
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
  themeMode: String,
  isSyncing: Boolean,
  monthlyBudget: Double = 25000.0,
  financialProfile: FinancialSituationProfile,
  notifTransactions: Boolean,
  notifDailyReminder: Boolean,
  notifPreservation: Boolean,
  onUpdateProfileDetails: (name: String, phone: String, account: String, budget: Double) -> Unit,
  onSelectBank: (EthiopianBank) -> Unit,
  onSelectThemeMode: (String) -> Unit,
  onSaveFinancialProfile: (FinancialSituationProfile) -> Unit,
  onSetNotifSetting: (key: String, enabled: Boolean) -> Unit,
  onSyncSms: () -> Unit,
  onClearTransactions: () -> Unit,
  onResetAllData: () -> Unit,
  onSignOut: () -> Unit = {}
) {
  val context = LocalContext.current

  var showEditProfileModal by remember { mutableStateOf(false) }
  var showFinancialSituationModal by remember { mutableStateOf(false) }
  var showLegalModal by remember { mutableStateOf<LegalDocumentType?>(null) }
  var showBankPickerModal by remember { mutableStateOf(false) }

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

          // Account & Budget snippet badges
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
              Text(
                text = if (!accountNumber.isNullOrBlank()) "Acc: $accountNumber" else "Acc: Not configured (Tap edit)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
              Text(
                text = "Budget: ETB %,.0f".format(monthlyBudget),
                style = MaterialTheme.typography.labelSmall,
                color = InflowGreen,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }

    // 2. FEATURED: Current Financial Situation Questionnaire Card
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.5.dp, InflowGreen.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
          .clickable { showFinancialSituationModal = true }
          .padding(20.dp)
          .testTag("financial_situation_card")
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
                  .size(42.dp)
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
                  text = "Work, side-hustle, debt, bills & goals",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(InflowGreen.copy(alpha = 0.15f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = if (financialProfile.monthlyIncome > 0) "Configured" else "Start Assessment",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = InflowGreen
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Summary details of user's financial profile
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(12.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Employment Status:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(financialProfile.workStatus, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Total Income:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("ETB %,.0f / mo".format(financialProfile.totalIncome), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InflowGreen)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Declared Monthly Bills:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("ETB %,.0f (Reserved)".format(financialProfile.totalDeclaredBills), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
              }

              if (financialProfile.hasDebt) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Active Debt (${financialProfile.debtClassification}):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text("ETB %,.0f [${financialProfile.debtUrgency}]".format(financialProfile.debtTotalAmount), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = OutflowRed)
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Tap to update questions & recurring payments",
              style = MaterialTheme.typography.labelSmall,
              color = InflowGreen,
              fontWeight = FontWeight.SemiBold
            )
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(12.dp))
          }
        }
      }
    }

    // 3. Monitored Ethiopian Bank (ONLY SELECTED BANK DISPLAYED)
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
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(selectedBank.primaryColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  Icons.Filled.AccountBalance,
                  contentDescription = null,
                  tint = selectedBank.primaryColor,
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Monitored Bank Provider",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Active SMS transaction feed",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(InflowGreen.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(InflowGreen))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Monitored", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InflowGreen)
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Branded Active Card for Selected Bank Only
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(selectedBank.primaryColor.copy(alpha = 0.12f))
              .border(1.5.dp, selectedBank.primaryColor.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
              .padding(16.dp)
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
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(selectedBank.primaryColor)
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Text(
                    text = selectedBank.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }

                Text(
                  text = selectedBank.shortName,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = selectedBank.primaryColor
                )
              }

              Spacer(modifier = Modifier.height(8.dp))

              Text(
                text = "BirrFlow is actively parsing ${selectedBank.shortName} mobile banking and teller debit/credit notifications. Other bank feeds are suppressed to preserve accuracy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
              )

              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Sender ID: ${selectedBank.shortName}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface
                )

                TextButton(
                  onClick = { showBankPickerModal = true }
                ) {
                  Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = InflowGreen)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Change Bank", color = InflowGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
              }
            }
          }
        }
      }
    }

    // 4. Notifications & Live Demo Setting Card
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
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(InflowGreen.copy(alpha = 0.15f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Notifications & Real-Time Alerts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "Configure push alerts & test device notification",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Toggle 1: Transaction Alerts
          NotificationToggleRow(
            title = "Bank Transaction Alerts",
            subtitle = "Immediate heads-up notification when a debit or credit is parsed",
            checked = notifTransactions,
            onCheckedChange = { onSetNotifSetting(SettingKeys.NOTIF_TRANSACTIONS, it) }
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Toggle 2: Daily 24h Reminder
          NotificationToggleRow(
            title = "Daily 24h CFO Check-in",
            subtitle = "Evening summary notification to review cashflow and fees",
            checked = notifDailyReminder,
            onCheckedChange = { onSetNotifSetting(SettingKeys.NOTIF_DAILY_REMINDER, it) }
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Toggle 3: Preservation & Deficit Alerts
          NotificationToggleRow(
            title = "Cash Flow Preservation Alerts",
            subtitle = "High-priority notifications if spending velocity threatens the 20% reserve",
            checked = notifPreservation,
            onCheckedChange = { onSetNotifSetting(SettingKeys.NOTIF_PRESERVATION, it) }
          )

          Spacer(modifier = Modifier.height(16.dp))

          // DEMO BUTTON to show notifications actually work!
          Button(
            onClick = {
              BirrFlowNotificationManager.showDemoNotification(context)
              Toast.makeText(context, "🔔 Test notification sent! Check your notification shade.", Toast.LENGTH_LONG).show()
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("demo_notification_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
          ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Send Demo Notification (Test Live)", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // 5. Day & Night Theme Selection Card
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
            Icon(Icons.Filled.SettingsBrightness, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Theme & Appearance",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Select Day or Night mode to adjust colors across the app",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            ThemeOptionCard(
              title = "Day",
              icon = Icons.Filled.LightMode,
              isSelected = themeMode.equals("LIGHT", ignoreCase = true),
              onClick = { onSelectThemeMode("LIGHT") },
              modifier = Modifier.weight(1f)
            )

            ThemeOptionCard(
              title = "Night",
              icon = Icons.Filled.DarkMode,
              isSelected = themeMode.equals("DARK", ignoreCase = true),
              onClick = { onSelectThemeMode("DARK") },
              modifier = Modifier.weight(1f)
            )

            ThemeOptionCard(
              title = "System",
              icon = Icons.Filled.SettingsBrightness,
              isSelected = themeMode.equals("SYSTEM", ignoreCase = true),
              onClick = { onSelectThemeMode("SYSTEM") },
              modifier = Modifier.weight(1f)
            )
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
      currentBudget = monthlyBudget,
      selectedBank = selectedBank,
      onDismiss = { showEditProfileModal = false },
      onSave = { name, phone, account, budget ->
        onUpdateProfileDetails(name, phone, account, budget)
        Toast.makeText(context, "Profile details updated successfully", Toast.LENGTH_SHORT).show()
      }
    )
  }

  // 2. Financial Situation Questionnaire Modal
  if (showFinancialSituationModal) {
    FinancialSituationModal(
      initialProfile = financialProfile,
      onDismiss = { showFinancialSituationModal = false },
      onSaveProfile = { profile ->
        onSaveFinancialProfile(profile)
        Toast.makeText(context, "Financial situation updated! Safe-to-Spend adjusted.", Toast.LENGTH_SHORT).show()
      }
    )
  }

  // 3. Legal Documents Modal (Privacy Policy / Terms of Use)
  showLegalModal?.let { docType ->
    LegalTermsModal(
      documentType = docType,
      onDismiss = { showLegalModal = null }
    )
  }

  // 4. Change Bank Modal Dialog
  if (showBankPickerModal) {
    AlertDialog(
      onDismissRequest = { showBankPickerModal = false },
      title = { Text("Select Monitored Bank", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          EthiopianBank.entries.forEach { bank ->
            val isCurrent = bank == selectedBank
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (isCurrent) bank.primaryColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                  onSelectBank(bank)
                  showBankPickerModal = false
                }
                .padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(bank.primaryColor))
                Spacer(modifier = Modifier.width(10.dp))
                Text(bank.displayName, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal)
              }
              if (isCurrent) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showBankPickerModal = false }) { Text("Close") }
      }
    )
  }

  // 5. Confirm Clear Transactions Dialog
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

@Composable
private fun NotificationToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(modifier = Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = InflowGreen)
    )
  }
}

@Composable
private fun ThemeOptionCard(
  title: String,
  icon: ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(if (isSelected) InflowGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant)
      .border(
        width = 1.dp,
        color = if (isSelected) InflowGreen else Color.Transparent,
        shape = RoundedCornerShape(12.dp)
      )
      .clickable { onClick() }
      .padding(vertical = 12.dp, horizontal = 8.dp)
      .testTag("theme_option_${title.lowercase()}"),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (isSelected) InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        color = if (isSelected) InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
