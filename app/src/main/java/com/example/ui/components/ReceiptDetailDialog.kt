package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TransactionEntity
import com.example.model.EthiopianBank
import com.example.model.TransactionCategory
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.OutflowRed
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteMidnight
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceiptDetailDialog(
  transaction: TransactionEntity,
  onDismiss: () -> Unit,
  onVerifyScrape: (TransactionEntity) -> Unit,
  onChangeCategory: (Long, String) -> Unit,
  isScrapingInProgress: Boolean = false
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var showRawSms by remember { mutableStateOf(false) }
  val bank = EthiopianBank.fromId(transaction.bankId)
  val isCredit = transaction.transactionType.isCredit

  val formattedDate = remember(transaction.date) {
    SimpleDateFormat("EEEE, MMM d, yyyy • h:mm a", Locale.US).format(Date(transaction.date))
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .clip(RoundedCornerShape(26.dp))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp)),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 8.dp
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(22.dp)
          .verticalScroll(rememberScrollState())
      ) {
        // Header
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
                .background(bank.primaryColor),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = bank.shortName.take(3),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = bank.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "Account: ${transaction.accountNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Big Amount Banner
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
              1.dp,
              if (isCredit) InflowGreen.copy(alpha = 0.4f) else OutflowRed.copy(alpha = 0.4f),
              RoundedCornerShape(20.dp)
            )
            .padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = if (isCredit) "Funds Received (Income)" else "Funds Transferred (Expense)",
            style = MaterialTheme.typography.labelMedium,
            color = if (isCredit) InflowGreen else OutflowRed,
            fontWeight = FontWeight.SemiBold
          )

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = "${if (isCredit) "+" else "-"} ETB ${"%,.2f".format(transaction.amount)}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
          )

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = formattedDate,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Verified Bank Receipt Card
        if (!transaction.receiptUrl.isNullOrBlank()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .border(
                1.dp,
                if (transaction.isReceiptVerified) InflowGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
              )
              .padding(16.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = if (transaction.isReceiptVerified) Icons.Filled.CheckCircle else Icons.Filled.Shield,
                  contentDescription = "Receipt Status",
                  tint = if (transaction.isReceiptVerified) InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (transaction.isReceiptVerified) "Verified Official Bank Receipt" else "Receipt Linked",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (transaction.isReceiptVerified) InflowGreen else MaterialTheme.colorScheme.onSurface
                )
              }

              if (!transaction.receiptRef.isNullOrBlank()) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = transaction.receiptRef,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!transaction.senderName.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Sender Full Name:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = transaction.senderName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            if (!transaction.recipientName.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Receiver / Counterparty:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = transaction.recipientName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            if (!transaction.receiptReason.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Scraped Reason / Purpose:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = transaction.receiptReason,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = {
                  val intent = Intent(Intent.ACTION_VIEW, Uri.parse(transaction.receiptUrl))
                  context.startActivity(intent)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
              ) {
                Icon(Icons.Filled.ArrowOutward, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("View Receipt", fontSize = 12.sp)
              }

              ElevatedButton(
                onClick = { onVerifyScrape(transaction) },
                enabled = !isScrapingInProgress,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.elevatedButtonColors(
                  containerColor = InflowGreen,
                  contentColor = Color.White
                )
              ) {
                if (isScrapingInProgress) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Re-Scrape", fontSize = 12.sp)
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
        }

        // Details Breakdown List
        Text(
          text = "Transaction Details & Fees",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          DetailRow("Counterparty / Name", transaction.recipientName ?: "CBE Direct Service")
          if (!transaction.recipientAccount.isNullOrBlank()) {
            DetailRow("Beneficiary Account", transaction.recipientAccount)
          }

          DetailRow("Principal Amount", "ETB ${"%,.2f".format(transaction.amount)}")

          if (transaction.serviceFee > 0.0) {
            DetailRow("CBE Service Charge", "ETB ${"%,.2f".format(transaction.serviceFee)}")
          }
          if (transaction.vatFee > 0.0) {
            DetailRow("VAT (15%)", "ETB ${"%,.2f".format(transaction.vatFee)}")
          }
          if (transaction.disasterRecoveryFee > 0.0) {
            DetailRow("Disaster Recovery (5%)", "ETB ${"%,.2f".format(transaction.disasterRecoveryFee)}")
          }
          if (transaction.totalFees > 0.0) {
            DetailRow(
              label = "Total Fees & Taxes",
              value = "ETB ${"%,.2f".format(transaction.totalFees)}",
              valueColor = PaletteWarmCream,
              isBold = true
            )
          }

          DetailRow(
            label = "Total Debited from Account",
            value = "ETB ${"%,.2f".format(transaction.totalDeduction)}",
            isBold = true
          )

          DetailRow(
            label = "Current Balance After",
            value = "ETB ${"%,.2f".format(transaction.balanceAfter)}",
            valueColor = InflowGreen,
            isBold = true
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Category Tag & Selector
        Text(
          text = "Category (Auto-assigned by CFO)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = PaletteWarmCream
        )

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          TransactionCategory.entries.forEach { category ->
            val isSelected = transaction.category == category.name
            FilterChip(
              selected = isSelected,
              onClick = { onChangeCategory(transaction.id, category.name) },
              label = { Text(category.displayName, fontSize = 11.sp) },
              leadingIcon = {
                Icon(
                  category.icon,
                  contentDescription = null,
                  modifier = Modifier.size(14.dp),
                  tint = if (isSelected) Color.White else category.color
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = InflowGreen,
                selectedLabelColor = Color.White,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = MaterialTheme.colorScheme.onSurface
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSelected,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                selectedBorderColor = InflowGreen
              )
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Raw SMS Expander
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { showRawSms = !showRawSms }
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Original Banking SMS", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
          }
          Icon(
            imageVector = if (showRawSms) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        AnimatedVisibility(visible = showRawSms) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
              .padding(12.dp)
          ) {
            Text(
              text = transaction.rawSms,
              style = MaterialTheme.typography.bodySmall,
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable {
                  clipboardManager.setText(AnnotatedString(transaction.rawSms))
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = InflowGreen, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Copy text", fontSize = 11.sp, color = InflowGreen)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DetailRow(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
  isBold: Boolean = false
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = valueColor,
      fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
    )
  }
}
