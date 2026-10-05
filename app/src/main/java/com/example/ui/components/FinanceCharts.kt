package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransactionEntity
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.OutflowRed
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MonthVolume(
  val monthKey: String, // e.g. "2026-09"
  val monthLabel: String, // e.g. "Sep"
  val inflow: Double,
  val outflow: Double
)

/**
 * Monthly Inflow vs Outflow Comparison Bar Chart
 */
@Composable
fun MonthlyComparisonBarChart(
  transactions: List<TransactionEntity>,
  modifier: Modifier = Modifier
) {
  val monthlyData = remember(transactions) {
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val labelFmt = SimpleDateFormat("MMM", Locale.US)
    val map = mutableMapOf<String, Pair<Double, Double>>() // monthKey -> Pair(inflow, outflow)

    // Build last 6 months list
    val cal = Calendar.getInstance()
    val last6Months = mutableListOf<String>()
    for (i in 5 downTo 0) {
      val c = cal.clone() as Calendar
      c.add(Calendar.MONTH, -i)
      val key = monthFmt.format(c.time)
      last6Months.add(key)
      map[key] = Pair(0.0, 0.0)
    }

    for (tx in transactions) {
      val key = monthFmt.format(Date(tx.date))
      if (map.containsKey(key)) {
        val curr = map[key]!!
        if (tx.transactionType == TransactionType.CREDIT) {
          map[key] = Pair(curr.first + tx.amount, curr.second)
        } else {
          map[key] = Pair(curr.first, curr.second + tx.totalDeduction)
        }
      }
    }

    last6Months.map { key ->
      val (inflow, outflow) = map[key] ?: Pair(0.0, 0.0)
      val date = monthFmt.parse(key) ?: Date()
      MonthVolume(key, labelFmt.format(date), inflow, outflow)
    }
  }

  val maxVal = remember(monthlyData) {
    val peak = monthlyData.maxOfOrNull { maxOf(it.inflow, it.outflow) } ?: 1000.0
    if (peak <= 0.0) 1000.0 else peak
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(PaletteDeepNavy)
      .border(1.dp, PaletteSteelBlue, RoundedCornerShape(20.dp))
      .padding(18.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text("Monthly Cashflow Volume", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PaletteWarmCream)
          Text("Inflow vs Outflow over time", style = MaterialTheme.typography.bodySmall, color = PalettePeriwinkle)
        }

        // Legend
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(InflowGreen))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Inflow", fontSize = 11.sp, color = PaletteWarmCream)
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(OutflowRed))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Outflow", fontSize = 11.sp, color = PaletteWarmCream)
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Bar Chart Canvas
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
      ) {
        val totalBars = monthlyData.size
        if (totalBars == 0) return@Canvas

        val groupWidth = size.width / totalBars
        val barWidth = groupWidth * 0.28f
        val chartHeight = size.height - 24.dp.toPx()

        // Draw horizontal grid line
        drawLine(
          color = Color(0x33767FB3),
          start = Offset(0f, chartHeight),
          end = Offset(size.width, chartHeight),
          strokeWidth = 1.dp.toPx()
        )

        monthlyData.forEachIndexed { index, item ->
          val groupCenterX = index * groupWidth + (groupWidth / 2f)

          // Inflow bar
          val inflowHeight = ((item.inflow / maxVal) * chartHeight).toFloat().coerceIn(4f, chartHeight)
          val inflowX = groupCenterX - barWidth - 2.dp.toPx()
          val inflowY = chartHeight - inflowHeight

          drawRoundRect(
            color = InflowGreen,
            topLeft = Offset(inflowX, inflowY),
            size = Size(barWidth, inflowHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
          )

          // Outflow bar
          val outflowHeight = ((item.outflow / maxVal) * chartHeight).toFloat().coerceIn(4f, chartHeight)
          val outflowX = groupCenterX + 2.dp.toPx()
          val outflowY = chartHeight - outflowHeight

          drawRoundRect(
            color = OutflowRed,
            topLeft = Offset(outflowX, outflowY),
            size = Size(barWidth, outflowHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
          )
        }
      }

      // X-Axis Month Labels
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
      ) {
        monthlyData.forEach { item ->
          Text(
            text = item.monthLabel,
            style = MaterialTheme.typography.labelSmall,
            color = PalettePeriwinkle,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }
  }
}

/**
 * Balance Trajectory Area Trend Chart
 */
@Composable
fun BalanceTrendLineChart(
  transactions: List<TransactionEntity>,
  modifier: Modifier = Modifier
) {
  val sortedAsc = remember(transactions) {
    transactions.sortedBy { it.date }.takeLast(20)
  }

  val balances = remember(sortedAsc) {
    sortedAsc.map { it.balanceAfter }
  }

  val minVal = remember(balances) { balances.minOrNull() ?: 0.0 }
  val maxVal = remember(balances) { (balances.maxOrNull() ?: 1000.0).coerceAtLeast(minVal + 1.0) }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(PaletteDeepNavy)
      .border(1.dp, PaletteSteelBlue, RoundedCornerShape(20.dp))
      .padding(18.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text("Balance Trajectory", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PaletteWarmCream)
          Text("Account liquidity curve", style = MaterialTheme.typography.bodySmall, color = PalettePeriwinkle)
        }

        if (balances.isNotEmpty()) {
          Text(
            text = "ETB ${"%,.2f".format(balances.last())}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = PaletteWarmCream
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(110.dp)
      ) {
        if (balances.size < 2) return@Canvas

        val range = (maxVal - minVal).toFloat().coerceAtLeast(1f)
        val stepX = size.width / (balances.size - 1)

        val path = Path()
        val fillPath = Path()

        balances.forEachIndexed { i, bal ->
          val x = i * stepX
          val norm = ((bal - minVal) / range).toFloat()
          val y = size.height - (norm * (size.height - 16.dp.toPx())) - 8.dp.toPx()

          if (i == 0) {
            path.moveTo(x, y)
            fillPath.moveTo(x, size.height)
            fillPath.lineTo(x, y)
          } else {
            path.lineTo(x, y)
            fillPath.lineTo(x, y)
          }

          if (i == balances.size - 1) {
            fillPath.lineTo(x, size.height)
            fillPath.close()
          }
        }

        // Gradient fill
        drawPath(
          path = fillPath,
          brush = Brush.verticalGradient(
            colors = listOf(PaletteSteelBlue.copy(alpha = 0.5f), Color.Transparent),
            startY = 0f,
            endY = size.height
          )
        )

        // Line
        drawPath(
          path = path,
          color = PalettePeriwinkle,
          style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
      }
    }
  }
}
