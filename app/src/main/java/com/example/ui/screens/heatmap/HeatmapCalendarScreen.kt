package com.example.ui.screens.heatmap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.DayPnl
import com.example.data.TransactionEntity
import com.example.ui.screens.dashboard.TransactionItemRow
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.OutflowRed
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PaletteMidnight
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HeatmapCalendarScreen(
  dailyPnlMap: Map<String, DayPnl>,
  selectedDayKey: String?,
  onSelectDay: (String?) -> Unit,
  onTransactionClick: (TransactionEntity) -> Unit,
  onClose: (() -> Unit)? = null
) {
  var monthOffset by remember { mutableIntStateOf(0) }

  // Calendar calculations for selected month
  val calendar = remember(monthOffset) {
    Calendar.getInstance().apply {
      add(Calendar.MONTH, monthOffset)
      set(Calendar.DAY_OF_MONTH, 1)
    }
  }

  val monthName = remember(calendar) {
    SimpleDateFormat("MMMM yyyy", Locale.US).format(calendar.time)
  }

  val daysInMonth = remember(calendar) {
    calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  // 1 = Sunday, 2 = Monday, ..., 7 = Saturday
  val firstDayOfWeek = remember(calendar) {
    val day = calendar.get(Calendar.DAY_OF_WEEK)
    // Shift to Mon=0, Sun=6
    (day + 5) % 7
  }

  val year = remember(calendar) { calendar.get(Calendar.YEAR) }
  val month = remember(calendar) { calendar.get(Calendar.MONTH) + 1 }

  // Monthly summary stats
  val monthlyPnlStats = remember(dailyPnlMap, year, month) {
    val prefix = String.format(Locale.US, "%04d-%02d", year, month)
    val monthEntries = dailyPnlMap.filterKeys { it.startsWith(prefix) }
    var inFlow = 0.0
    var outFlow = 0.0
    for ((_, pnl) in monthEntries) {
      inFlow += pnl.inflow
      outFlow += pnl.outflow
    }
    Triple(inFlow, outFlow, inFlow - outFlow)
  }

  val activeDayPnl = remember(selectedDayKey, dailyPnlMap) {
    if (selectedDayKey != null) dailyPnlMap[selectedDayKey] else null
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Spacer(modifier = Modifier.height(10.dp))

      // Header & Month Navigator
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "Daily Cashflow Heatmap",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "Daily Net Profit / Loss (PnL) Calendar",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = { monthOffset-- }) {
            Icon(Icons.Filled.ArrowBackIosNew, contentDescription = "Previous Month", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(16.dp))
          }
          Text(text = monthName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
          IconButton(onClick = { monthOffset++ }) {
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = "Next Month", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(16.dp))
          }
          if (onClose != null) {
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onClose) {
              Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
            }
          }
        }
      }
    }

    item {
      // Monthly PnL Stat Card
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
          .padding(16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceAround
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Inflow", style = MaterialTheme.typography.labelSmall, color = InflowGreen, fontWeight = FontWeight.Bold)
            Text("+ETB ${"%,.0f".format(monthlyPnlStats.first)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
          }

          Box(modifier = Modifier.width(1.dp).height(30.dp).background(MaterialTheme.colorScheme.outlineVariant))

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Outflow", style = MaterialTheme.typography.labelSmall, color = OutflowRed, fontWeight = FontWeight.Bold)
            Text("-ETB ${"%,.0f".format(monthlyPnlStats.second)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
          }

          Box(modifier = Modifier.width(1.dp).height(30.dp).background(MaterialTheme.colorScheme.outlineVariant))

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Net PnL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = "${if (monthlyPnlStats.third >= 0) "+" else ""}ETB ${"%,.0f".format(monthlyPnlStats.third)}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = if (monthlyPnlStats.third >= 0) InflowGreen else OutflowRed
            )
          }
        }
      }
    }

    item {
      // Heatmap Calendar Grid Card - Swipeable between months
      var dragOffset by remember { mutableFloatStateOf(0f) }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(MaterialTheme.colorScheme.surface)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
          .pointerInput(monthOffset) {
            detectHorizontalDragGestures(
              onHorizontalDrag = { _, dragAmount ->
                dragOffset += dragAmount
              },
              onDragEnd = {
                if (dragOffset > 70f) {
                  // Swiped right -> previous month
                  monthOffset--
                } else if (dragOffset < -70f) {
                  // Swiped left -> next month
                  monthOffset++
                }
                dragOffset = 0f
              },
              onDragCancel = {
                dragOffset = 0f
              }
            )
          }
          .padding(16.dp)
      ) {
        Column {
          // Swipe Hint
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = monthName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "← Swipe to change month →",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Weekday Headers
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
          ) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { dayLabel ->
              Text(
                text = dayLabel,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Calendar Days Grid (Up to 6 rows)
          val totalCells = firstDayOfWeek + daysInMonth
          val rows = (totalCells + 6) / 7

          for (rowIndex in 0 until rows) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
              horizontalArrangement = Arrangement.SpaceAround
            ) {
              for (colIndex in 0 until 7) {
                val cellIndex = rowIndex * 7 + colIndex
                val dayNumber = cellIndex - firstDayOfWeek + 1

                if (dayNumber in 1..daysInMonth) {
                  val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNumber)
                  val pnl = dailyPnlMap[dateKey]
                  val isSelected = selectedDayKey == dateKey

                  HeatmapDayCell(
                    dayNumber = dayNumber,
                    pnl = pnl,
                    isSelected = isSelected,
                    modifier = Modifier
                      .weight(1f)
                      .aspectRatio(1f)
                      .padding(2.dp)
                      .clickable {
                        onSelectDay(if (isSelected) null else dateKey)
                      }
                  )
                } else {
                  Spacer(modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp))
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Heatmap Legend
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Outflow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFDC2626)))
              Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFF87171)))
              Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
              Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF34D399)))
              Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF059669)))
            }
            Text("Inflow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }

    // Selected Day Breakdown Section
    if (activeDayPnl != null) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, InflowGreen.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(16.dp)
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = InflowGreen, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "${activeDayPnl.dayOfWeek}, ${activeDayPnl.dateString}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Text(
                text = "${if (activeDayPnl.netPnl >= 0) "+" else ""}ETB ${"%,.2f".format(activeDayPnl.netPnl)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (activeDayPnl.netPnl >= 0) InflowGreen else OutflowRed
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              Text(
                text = "Inflow: +ETB ${"%,.2f".format(activeDayPnl.inflow)}",
                style = MaterialTheme.typography.bodySmall,
                color = InflowGreen,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = "Outflow: -ETB ${"%,.2f".format(activeDayPnl.outflow)}",
                style = MaterialTheme.typography.bodySmall,
                color = OutflowRed,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }

      item {
        Text(
          text = "Transactions on ${activeDayPnl.dateString} (${activeDayPnl.transactions.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground
        )
      }

      items(activeDayPnl.transactions) { tx ->
        TransactionItemRow(
          transaction = tx,
          onClick = { onTransactionClick(tx) }
        )
      }
    } else {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(20.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "Tap any day on the calendar to view its transactions & PnL.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun HeatmapDayCell(
  dayNumber: Int,
  pnl: DayPnl?,
  isSelected: Boolean,
  modifier: Modifier = Modifier
) {
  val defaultEmpty = MaterialTheme.colorScheme.surfaceVariant
  val cellColor = when {
    pnl == null || (pnl.inflow == 0.0 && pnl.outflow == 0.0) -> defaultEmpty
    pnl.netPnl > 2000.0 -> Color(0xFF059669) // Deep Green
    pnl.netPnl > 0.0 -> Color(0xFF34D399) // Mint Green
    pnl.netPnl > -500.0 -> Color(0xFFF87171) // Light Red/Pink
    else -> Color(0xFFDC2626) // Deep Crimson
  }

  val hasTxns = pnl != null && pnl.transactions.isNotEmpty()

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(cellColor)
      .border(
        width = if (isSelected) 2.dp else if (hasTxns) 1.dp else 0.dp,
        color = if (isSelected) InflowGreen else MaterialTheme.colorScheme.outlineVariant,
        shape = RoundedCornerShape(10.dp)
      ),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "$dayNumber",
        fontSize = 12.sp,
        fontWeight = if (hasTxns || isSelected) FontWeight.Bold else FontWeight.Normal,
        color = if (hasTxns && Math.abs(pnl?.netPnl ?: 0.0) > 0.0) Color.White else MaterialTheme.colorScheme.onSurface
      )
      if (hasTxns) {
        Box(
          modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(if ((pnl?.netPnl ?: 0.0) >= 0) InflowGreen else OutflowRed)
        )
      }
    }
  }
}

@Composable
fun HeatmapModal(
  dailyPnlMap: Map<String, DayPnl>,
  selectedDayKey: String?,
  onSelectDay: (String?) -> Unit,
  onTransactionClick: (TransactionEntity) -> Unit,
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.96f)
        .fillMaxHeight(0.94f)
        .clip(RoundedCornerShape(24.dp))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
      color = MaterialTheme.colorScheme.background,
      tonalElevation = 6.dp
    ) {
      HeatmapCalendarScreen(
        dailyPnlMap = dailyPnlMap,
        selectedDayKey = selectedDayKey,
        onSelectDay = onSelectDay,
        onTransactionClick = onTransactionClick,
        onClose = onDismiss
      )
    }
  }
}
