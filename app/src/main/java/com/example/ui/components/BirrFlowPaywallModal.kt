package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.model.TrialStatus
import com.example.ui.theme.BrandCharcoal
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandGoldTint
import com.example.ui.theme.BrandIvory
import com.example.ui.theme.BrandLightGray
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.BrandNavySurface
import com.example.ui.theme.InflowGreen

@Composable
fun BirrFlowPaywallModal(
  trialStatus: TrialStatus,
  onDismiss: () -> Unit,
  onSubmitReceipt: (uri: String, planType: String) -> Unit
) {
  val context = LocalContext.current
  var selectedPlan by remember { mutableStateOf("yearly") } // "monthly" vs "yearly"
  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri: Uri? ->
    if (uri != null) {
      selectedImageUri = uri
      onSubmitReceipt(uri.toString(), selectedPlan)
      Toast.makeText(context, "Receipt screenshot selected! Submitting for approval.", Toast.LENGTH_LONG).show()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .clip(RoundedCornerShape(24.dp))
        .border(1.5.dp, BrandGold, RoundedCornerShape(24.dp)),
      color = com.example.ui.theme.LightSurface
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp)
      ) {
        // Header Logo & Pro Title
        BirrFlowBrandLogo(showTagline = true)
        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = if (trialStatus.isPro) "BirrFlow Pro Active" else "Unlock BirrFlow Pro",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = com.example.ui.theme.LightTextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Get unlimited live bank SMS sync, automated Links.et web scraper, unlimited AI CFO chatbot, and fee leakage audits.",
          style = MaterialTheme.typography.bodySmall,
          color = com.example.ui.theme.LightTextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (trialStatus.isPro) {
          // ── Pro Active Membership Card ──
          val planTitle = if (trialStatus.selectedPlan.contains("yearly", true) || trialStatus.selectedPlan.contains("annual", true)) {
            "Annual Pro Subscription (ETB 3,000 / year)"
          } else {
            "Monthly Pro Subscription (ETB 300 / month)"
          }

          val nextPaymentDateStr = remember(trialStatus.proExpirationDate) {
            val expMs = trialStatus.proExpirationDate ?: (System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000L)
            SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date(expMs))
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(InflowGreen.copy(alpha = 0.12f))
              .border(1.5.dp, InflowGreen, RoundedCornerShape(18.dp))
              .padding(18.dp)
          ) {
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text("Pro Plan Active", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = com.example.ui.theme.LightTextPrimary)
                  Text(planTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = InflowGreen)
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text("Subscription Status", style = MaterialTheme.typography.labelSmall, color = com.example.ui.theme.LightTextSecondary)
                  Text("Active & Unlimited", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = InflowGreen)
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text("Next Payment Due", style = MaterialTheme.typography.labelSmall, color = com.example.ui.theme.LightTextSecondary)
                  Text(nextPaymentDateStr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = BrandGold)
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Pro Included Benefits List
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(com.example.ui.theme.LightSurfaceVariant)
              .padding(14.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Included Pro Benefits:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = com.example.ui.theme.LightTextPrimary)
              Text("• Unlimited Live Bank SMS Sync across all banks", style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = com.example.ui.theme.LightTextSecondary)
              Text("• Automated Links.et Web Receipt Verification & Scraper", style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = com.example.ui.theme.LightTextSecondary)
              Text("• Unlimited Multi-Turn AI CFO Chatbot (Ask CFO)", style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = com.example.ui.theme.LightTextSecondary)
              Text("• Automated Income Goal Allocation & Leftover Rollover", style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, color = com.example.ui.theme.LightTextSecondary)
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
        } else {
          // Subscription Plan Options (Monthly ETB 300 vs Yearly ETB 3,000)
          Text("Select Plan Option", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BrandGold)
          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            // Yearly Card (Recommended)
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selectedPlan == "yearly") BrandGoldTint else com.example.ui.theme.LightSurfaceVariant)
                .border(1.5.dp, if (selectedPlan == "yearly") BrandGold else Color.Transparent, RoundedCornerShape(14.dp))
                .clickable { selectedPlan = "yearly" }
                .padding(12.dp)
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(BrandGold)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text("SAVE ETB 600", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = BrandCharcoal)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Annual Pro", fontWeight = FontWeight.Bold, color = com.example.ui.theme.LightTextPrimary, fontSize = 13.sp)
                Text("ETB 3,000 / year", fontWeight = FontWeight.ExtraBold, color = BrandGold, fontSize = 14.sp)
                Text("ETB 250/mo billed annually", fontSize = 10.sp, color = com.example.ui.theme.LightTextSecondary)
              }
            }

            // Monthly Card
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selectedPlan == "monthly") BrandGoldTint else com.example.ui.theme.LightSurfaceVariant)
                .border(1.5.dp, if (selectedPlan == "monthly") BrandGold else Color.Transparent, RoundedCornerShape(14.dp))
                .clickable { selectedPlan = "monthly" }
                .padding(12.dp)
            ) {
              Column {
                Spacer(modifier = Modifier.height(18.dp))
                Text("Monthly Pro", fontWeight = FontWeight.Bold, color = com.example.ui.theme.LightTextPrimary, fontSize = 13.sp)
                Text("ETB 300 / month", fontWeight = FontWeight.ExtraBold, color = BrandGold, fontSize = 14.sp)
                Text("Billed month to month", fontSize = 10.sp, color = com.example.ui.theme.LightTextSecondary)
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // CBE Payment Details Box
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(com.example.ui.theme.LightSurfaceVariant)
              .border(1.dp, BrandGold.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
              .padding(16.dp)
          ) {
            Column {
              Text("Commercial Bank of Ethiopia (CBE) Transfer", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandGold)
              Spacer(modifier = Modifier.height(8.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text("CBE Account Number", style = MaterialTheme.typography.labelSmall, color = com.example.ui.theme.LightTextSecondary)
                  Text("1000404012219", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = com.example.ui.theme.LightTextPrimary)
                }

                OutlinedButton(
                  onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("CBE Account Number", "1000404012219")
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "Account 1000404012219 copied to clipboard!", Toast.LENGTH_SHORT).show()
                  },
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Copy", fontSize = 11.sp)
                }
              }

              Spacer(modifier = Modifier.height(6.dp))
              Text("Account Holder: Natnael Workneh Beyene", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = com.example.ui.theme.LightTextPrimary)

              Spacer(modifier = Modifier.height(8.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(BrandGoldTint.copy(alpha = 0.5f))
                  .padding(8.dp)
              ) {
                Text(
                  text = "IMPORTANT: When making the transfer, enter '${if (selectedPlan == "yearly") "Yearly Subscription" else "Monthly Subscription"}' in the Reason/Remark field.",
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = com.example.ui.theme.LightTextPrimary
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Receipt Upload / Status
          if (trialStatus.receiptStatus == "pending_approval" || selectedImageUri != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(InflowGreen.copy(alpha = 0.15f))
                .border(1.dp, InflowGreen, RoundedCornerShape(12.dp))
                .padding(12.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text("Receipt Screenshot Submitted", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InflowGreen)
                  Text("Pending approval by Natnael Workneh Beyene", style = MaterialTheme.typography.labelSmall, color = BrandIvory)
                }
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
          }

          // Action Buttons
          Button(
            onClick = { photoPickerLauncher.launch("image/*") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandGold)
          ) {
            Icon(Icons.Filled.Image, contentDescription = null, tint = BrandCharcoal, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Upload Transfer Screenshot", fontWeight = FontWeight.Bold, color = BrandCharcoal)
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
          Text("Close", color = BrandLightGray)
        }
      }
    }
  }
}
