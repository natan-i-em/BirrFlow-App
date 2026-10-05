package com.example.ui.screens.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.DayPnl
import com.example.data.TransactionEntity
import com.example.model.TransactionType
import com.example.ui.screens.dashboard.TransactionItemRow
import com.example.ui.screens.heatmap.HeatmapCalendarScreen
import com.example.ui.screens.heatmap.HeatmapModal
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteMidnight
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionsScreen(
  transactions: List<TransactionEntity>,
  searchQuery: String,
  filterType: String,
  dailyPnlMap: Map<String, DayPnl> = emptyMap(),
  selectedHeatmapDayKey: String? = null,
  onSearchChange: (String) -> Unit,
  onFilterChange: (String) -> Unit,
  onTransactionClick: (TransactionEntity) -> Unit,
  onSelectHeatmapDay: (String?) -> Unit = {}
) {
  var showHeatmapModal by remember { mutableStateOf(false) }
  var viewMode by remember { mutableStateOf("LIST") } // "LIST" vs "HEATMAP"

  val filteredTransactions = remember(transactions, searchQuery, filterType) {
    transactions.filter { tx ->
      val matchesSearch = searchQuery.isBlank() ||
        tx.recipientName?.contains(searchQuery, ignoreCase = true) == true ||
        tx.senderName?.contains(searchQuery, ignoreCase = true) == true ||
        tx.category.contains(searchQuery, ignoreCase = true) ||
        tx.receiptRef?.contains(searchQuery, ignoreCase = true) == true ||
        tx.receiptReason?.contains(searchQuery, ignoreCase = true) == true ||
        tx.amount.toString().contains(searchQuery)

      val matchesFilter = when (filterType) {
        "CREDIT" -> tx.transactionType == TransactionType.CREDIT
        "DEBIT" -> tx.transactionType == TransactionType.DEBIT
        "FEES" -> tx.totalFees > 0.0
        "VERIFIED" -> tx.isReceiptVerified
        else -> true
      }

      matchesSearch && matchesFilter
    }
  }

  // Group by day string
  val grouped = remember(filteredTransactions) {
    val fmt = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
    filteredTransactions.groupBy { fmt.format(Date(it.date)) }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 20.dp)
  ) {
    Spacer(modifier = Modifier.height(12.dp))

    // Top Header with Heatmap Button & View Mode Toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (viewMode == "HEATMAP") "Cashflow Heatmap" else "All Transactions",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = if (viewMode == "HEATMAP") "Daily Net Profit / Loss Calendar" else "${filteredTransactions.size} records found",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        // Button to Open Heatmap as Modal
        OutlinedButton(
          onClick = { showHeatmapModal = true },
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = InflowGreen),
          border = BorderStroke(1.dp, InflowGreen.copy(alpha = 0.6f)),
          modifier = Modifier.testTag("open_heatmap_modal_button")
        ) {
          Icon(Icons.Filled.CalendarMonth, contentDescription = "Open Heatmap", modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Heatmap", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.width(6.dp))

        // View State Toggle Button: Switch between List and Inline Heatmap
        IconButton(
          onClick = { viewMode = if (viewMode == "LIST") "HEATMAP" else "LIST" },
          modifier = Modifier.testTag("toggle_view_mode_button")
        ) {
          Icon(
            if (viewMode == "LIST") Icons.Filled.CalendarMonth else Icons.Filled.ViewList,
            contentDescription = "Toggle View Mode",
            tint = InflowGreen,
            modifier = Modifier.size(22.dp)
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (viewMode == "HEATMAP") {
      // INLINE HEATMAP VIEW STATE
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        HeatmapCalendarScreen(
          dailyPnlMap = dailyPnlMap,
          selectedDayKey = selectedHeatmapDayKey,
          onSelectDay = onSelectHeatmapDay,
          onTransactionClick = onTransactionClick
        )
      }
    } else {
      // REGULAR LIST VIEW
      // Search Box
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("transactions_search_input"),
        placeholder = { Text("Search by recipient, sender, ref, or amount...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailingIcon = {
          if (searchQuery.isNotBlank()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          focusedBorderColor = InflowGreen,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          focusedTextColor = MaterialTheme.colorScheme.onSurface,
          unfocusedTextColor = MaterialTheme.colorScheme.onSurface
        )
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Filter Chips
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        val filters = listOf(
          Pair("ALL", "All (${transactions.size})"),
          Pair("CREDIT", "Inflows (+)"),
          Pair("DEBIT", "Outflows (-)"),
          Pair("VERIFIED", "Verified Receipts"),
          Pair("FEES", "With Bank Fees")
        )

        items(filters) { (key, label) ->
          val isSelected = filterType == key
          FilterChip(
            selected = isSelected,
            onClick = { onFilterChange(key) },
            label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = InflowGreen,
              selectedLabelColor = Color.White,
              containerColor = MaterialTheme.colorScheme.surface,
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

      Spacer(modifier = Modifier.height(12.dp))

      if (filteredTransactions.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              Icons.Filled.FilterList,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text("No matching transactions", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
            Text(
              "Try changing your search terms or filters.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          grouped.forEach { (dateHeader, txList) ->
            item {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = dateHeader,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                  text = "${txList.size} txns",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            items(txList) { tx ->
              TransactionItemRow(
                transaction = tx,
                onClick = { onTransactionClick(tx) }
              )
            }
          }

          item {
            Spacer(modifier = Modifier.height(24.dp))
          }
        }
      }
    }
  }

  // Heatmap Calendar Modal Dialog
  if (showHeatmapModal) {
    HeatmapModal(
      dailyPnlMap = dailyPnlMap,
      selectedDayKey = selectedHeatmapDayKey,
      onSelectDay = onSelectHeatmapDay,
      onTransactionClick = onTransactionClick,
      onDismiss = { showHeatmapModal = false }
    )
  }
}

