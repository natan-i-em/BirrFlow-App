package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.InflowGreen

enum class LegalDocumentType(val title: String, val subtitle: String) {
  PRIVACY_POLICY("Privacy Policy", "How BirrFlow protects your Ethiopian financial data"),
  TERMS_OF_USE("Terms of Use", "Rules, disclaimers and operational guidelines")
}

@Composable
fun LegalTermsModal(
  documentType: LegalDocumentType,
  onDismiss: () -> Unit
) {
  val isPrivacy = documentType == LegalDocumentType.PRIVACY_POLICY

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .fillMaxHeight(0.90f)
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
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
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
                  if (isPrivacy) Icons.Filled.Security else Icons.Filled.Gavel,
                  contentDescription = null,
                  tint = InflowGreen,
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = documentType.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = documentType.subtitle,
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

        // Legal Text Body
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          if (isPrivacy) {
            LegalSectionCard(
              title = "1. Zero-Retention On-Device SMS Processing",
              body = "Pecuno operates on a privacy-first, on-device architecture. When you grant SMS permission to synchronize your bank messages (Commercial Bank of Ethiopia, Telebirr, Awash, Bank of Abyssinia, M-Pesa), the parser operates entirely in local memory on your phone. Raw SMS messages are never uploaded to remote ad networks or sold to third parties."
            )

            LegalSectionCard(
              title = "2. Banking Credentials & PIN Protection",
              body = "Pecuno never asks for, records, intercepts, or transmits your bank passwords, ATM PINs, mobile banking passwords, or One-Time Passwords (OTPs). SMS messages containing OTPs or verification codes are explicitly filtered and discarded."
            )

            LegalSectionCard(
              title = "3. Google Gemini AI CFO Privacy",
              body = "When you request strategic financial reports or chat with your AI CFO, Pecuno transmits high-level numerical telemetry (aggregated cashflow, category breakdown percentages, and safe spending limits) to Google Gemini AI to generate insights. Your private contact list, government ID, and sensitive metadata remain confidential."
            )

            LegalSectionCard(
              title = "4. Digital Receipt Verification Security",
              body = "When you share or scan a CBE, Telebirr, or Awash web receipt URL (e.g. apps.cbe.com.et or mbreciept.cbe.com.et), Pecuno verifies the receipt URL using Links.et and official banking portals to extract the merchant narrative reason. Connections use strict TLS validation to prevent tampering."
            )

            LegalSectionCard(
              title = "5. Complete Data Ownership & Erasure",
              body = "You retain 100% ownership of your financial records. You can purge all cached transactions, reset your financial questionnaire, or wipe all app data at any moment directly from the Settings menu."
            )
          } else {
            LegalSectionCard(
              title = "1. Financial Advisory & Regulatory Disclaimer",
              body = "BirrFlow is an intelligent personal financial management and budgeting software. BirrFlow is NOT a registered commercial bank, depository financial institution, or licensed investment broker. All Safe-to-Spend algorithms, 50/30/20 buffer estimates, and velocity forecasts are intended for informational and personal budgeting guidance only."
            )

            LegalSectionCard(
              title = "2. User Obligations & Accuracy",
              body = "You are responsible for ensuring the accuracy of your declared monthly income, debts, and recurring commitments entered into the Financial Situation Questionnaire. BirrFlow's Safe-to-Spend formula strictly enforces a 20% absolute reserve based on your reported figures."
            )

            LegalSectionCard(
              title = "3. Bank Charges & Tax Rates",
              body = "BirrFlow accurately accounts for Ethiopian bank service charges, 15% Value Added Tax (VAT), and 5% Disaster Recovery fees based on current banking circulars. Commercial banks may update their fee schedules without prior notice."
            )

            LegalSectionCard(
              title = "4. Intellectual Property & Brand Usage",
              body = "All algorithms, brand elements, user interface components, and software designs of BirrFlow are the proprietary intellectual property of the developers. Bank names (CBE, Awash, Telebirr, etc.) are used solely for identification of supported transaction SMS formats."
            )

            LegalSectionCard(
              title = "5. Termination & App Reset",
              body = "You may discontinue using BirrFlow at any time by signing out or tapping 'Reset Entire App' in Settings, which permanently removes all local databases and resets the app state."
            )
          }

          Spacer(modifier = Modifier.height(8.dp))
        }

        // Close Button Bar
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(16.dp)
        ) {
          Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
          ) {
            Text("I Understand & Agree", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun LegalSectionCard(title: String, body: String) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 20.sp
      )
    }
  }
}
