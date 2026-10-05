package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.EthiopianBank
import com.example.ui.theme.InflowGreen

@Composable
fun ProfileEditModal(
  currentName: String,
  currentPhone: String,
  currentEmail: String,
  currentAccount: String?,
  currentBudget: Double,
  selectedBank: EthiopianBank,
  onDismiss: () -> Unit,
  onSave: (name: String, phone: String, account: String, budget: Double) -> Unit
) {
  var nameInput by remember { mutableStateOf(currentName) }
  var phoneInput by remember { mutableStateOf(currentPhone) }
  var accountInput by remember { mutableStateOf(currentAccount ?: "") }
  var budgetInput by remember { mutableStateOf(currentBudget.toInt().toString()) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .clip(RoundedCornerShape(24.dp))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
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
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(selectedBank.primaryColor.copy(alpha = 0.2f))
                  .border(2.dp, selectedBank.primaryColor, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = nameInput.firstOrNull()?.toString()?.uppercase() ?: "N",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = selectedBank.primaryColor
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Edit Profile & Banking",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Manage your legal identity and banking details",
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

        // Form Fields
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Full Name
          OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Full Legal Name") },
            placeholder = { Text("e.g. Abebe Bikila") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = InflowGreen) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_profile_name_input"),
            shape = RoundedCornerShape(12.dp)
          )

          // Phone Number
          OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it },
            label = { Text("Phone Number") },
            placeholder = { Text("+251 91 123 4567") },
            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = InflowGreen) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_profile_phone_input"),
            shape = RoundedCornerShape(12.dp)
          )

          // Primary Account Number
          OutlinedTextField(
            value = accountInput,
            onValueChange = { accountInput = it },
            label = { Text("Monitored Bank Account") },
            placeholder = { Text("e.g. 1000123456789 or 1****2219") },
            leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = selectedBank.primaryColor) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_profile_account_input"),
            shape = RoundedCornerShape(12.dp)
          )

          // Monthly Target Budget
          OutlinedTextField(
            value = budgetInput,
            onValueChange = { budgetInput = it.filter { ch -> ch.isDigit() } },
            label = { Text("Monthly Budget Target (ETB)") },
            placeholder = { Text("e.g. 25000") },
            leadingIcon = { Icon(Icons.Filled.Money, contentDescription = null, tint = InflowGreen) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_profile_budget_input"),
            shape = RoundedCornerShape(12.dp)
          )

          // Readonly Email Info Banner
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
              .padding(12.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Email, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "Signed in as: $currentEmail",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "Connected via Google Sign-In session",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }

        // Action Buttons
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 20.dp, vertical = 16.dp)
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
                val budget = budgetInput.toDoubleOrNull() ?: currentBudget
                onSave(nameInput.trim(), phoneInput.trim(), accountInput.trim(), budget)
                onDismiss()
              },
              modifier = Modifier.weight(1.5f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
            ) {
              Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save Profile", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}
