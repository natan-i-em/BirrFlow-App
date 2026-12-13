package com.example.ui.screens.notifications

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppNotificationEntity
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.OutflowRed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ─────────────────────────────────────────────────────────────
// Type scale
//
//   Screen title    headlineMedium · Bold
//   Group heading   titleSmall     · SemiBold, muted
//   Row title       bodyLarge      · SemiBold (unread) / Medium (read)
//   Row message     bodyMedium     · muted, 2 lines
//   Caption (time)  labelMedium    · muted
// ─────────────────────────────────────────────────────────────

private enum class NotificationFilter(val label: String) {
  ALL("All"),
  UNREAD("Unread"),
  REPORTS("Reports"),
  ALERTS("Alerts")
}

private sealed interface ListEntry {
  data class Heading(val label: String) : ListEntry
  data class Row(val notification: AppNotificationEntity) : ListEntry
}

@Composable
fun NotificationsScreen(
  notifications: List<AppNotificationEntity>,
  unreadCount: Int,
  onMarkAsRead: (Long) -> Unit,
  onMarkAllAsRead: () -> Unit,
  onClearAll: () -> Unit,
  // Developer tool: sends a sample evening report. Off by default so it never shows to users.
  showTestTools: Boolean = false
) {
  val context = LocalContext.current
  var selectedFilter by remember { mutableStateOf(NotificationFilter.ALL) }
  var selectedNotification by remember { mutableStateOf<AppNotificationEntity?>(null) }
  var confirmClear by remember { mutableStateOf(false) }

  val entries = remember(notifications, selectedFilter) {
    val filtered = when (selectedFilter) {
      NotificationFilter.UNREAD -> notifications.filter { !it.isRead }
      NotificationFilter.REPORTS -> notifications.filter { it.category == "CFO_REPORT" }
      NotificationFilter.ALERTS -> notifications.filter { it.category == "ALERT" || it.category == "INFLOW" }
      NotificationFilter.ALL -> notifications
    }
    groupByDay(filtered.sortedByDescending { it.timestamp })
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
  ) {
    item {
      Header(
        unreadCount = unreadCount,
        hasNotifications = notifications.isNotEmpty(),
        showTestTools = showTestTools,
        onMarkAllAsRead = onMarkAllAsRead,
        onClear = { confirmClear = true },
        onSendTest = {
          val reportText = buildString {
            appendLine("Here's your evening summary.")
            appendLine("Balance: ETB 76,970")
            appendLine("Safe to spend today: ETB 1,450")
            appendLine("Reserve protected: ETB 15,394")
            appendLine("You stayed within your limit today. Nice work.")
          }
          com.example.notification.BirrFlowNotificationManager.showDailyCheckInNotification(context, reportText)
          Toast.makeText(context, "Test report sent. Check your notification shade.", Toast.LENGTH_LONG).show()
        }
      )
      Spacer(modifier = Modifier.height(16.dp))
      FilterRow(selected = selectedFilter, onSelect = { selectedFilter = it })
      Spacer(modifier = Modifier.height(8.dp))
    }

    if (entries.isEmpty()) {
      item { EmptyState(filter = selectedFilter) }
    } else {
      items(
        items = entries,
        key = {
          when (it) {
            is ListEntry.Heading -> "heading_${it.label}"
            is ListEntry.Row -> "notification_${it.notification.id}"
          }
        }
      ) { entry ->
        when (entry) {
          is ListEntry.Heading -> GroupHeading(entry.label)
          is ListEntry.Row -> {
            NotificationRow(
              item = entry.notification,
              onClick = {
                if (!entry.notification.isRead) onMarkAsRead(entry.notification.id)
                selectedNotification = entry.notification
              }
            )
            HorizontalDivider(
              modifier = Modifier.padding(start = 56.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(24.dp)) }
  }

  // Detail
  selectedNotification?.let { notif ->
    val tint = getCategoryColor(notif.category)
    AlertDialog(
      onDismissRequest = { selectedNotification = null },
      shape = RoundedCornerShape(24.dp),
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CategoryBadge(category = notif.category, size = 40)
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = notif.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "${getCategoryLabel(notif.category)} · ${formatTimestamp(notif.timestamp)}",
              style = MaterialTheme.typography.labelMedium,
              color = tint
            )
          }
        }
      },
      text = {
        Text(
          text = notif.body,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Notification", "${notif.title}\n\n${notif.body}"))
            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
          },
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Copy", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { selectedNotification = null }) { Text("Close") }
      }
    )
  }

  // Confirm before wiping history
  if (confirmClear) {
    AlertDialog(
      onDismissRequest = { confirmClear = false },
      shape = RoundedCornerShape(24.dp),
      title = {
        Text(
          text = "Clear all notifications?",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold
        )
      },
      text = {
        Text(
          text = "This removes your whole notification history. You can't undo it.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      },
      confirmButton = {
        TextButton(onClick = {
          confirmClear = false
          onClearAll()
        }) {
          Text("Clear all", color = OutflowRed, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
      }
    )
  }
}

// ─────────────────────────────────────────────────────────────
// Pieces
// ─────────────────────────────────────────────────────────────

@Composable
private fun Header(
  unreadCount: Int,
  hasNotifications: Boolean,
  showTestTools: Boolean,
  onMarkAllAsRead: () -> Unit,
  onClear: () -> Unit,
  onSendTest: () -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "Notifications",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = when {
          unreadCount == 1 -> "1 unread"
          unreadCount > 1 -> "$unreadCount unread"
          else -> "You're all caught up"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = if (unreadCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      if (showTestTools) {
        IconButton(onClick = onSendTest) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = "Send test report", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      if (unreadCount > 0) {
        TextButton(onClick = onMarkAllAsRead) {
          Text("Mark all read", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
      }
      if (hasNotifications) {
        IconButton(onClick = onClear) {
          Icon(
            imageVector = Icons.Filled.DeleteSweep,
            contentDescription = "Clear all notifications",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
private fun FilterRow(selected: NotificationFilter, onSelect: (NotificationFilter) -> Unit) {
  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(NotificationFilter.entries) { filter ->
      val isSelected = filter == selected
      FilterChip(
        selected = isSelected,
        onClick = { onSelect(filter) },
        modifier = Modifier.testTag("notification_filter_${filter.name.lowercase()}"),
        shape = CircleShape,
        label = {
          Text(
            text = filter.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
          )
        },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = MaterialTheme.colorScheme.primary,
          selectedLabelColor = Color.White,
          containerColor = MaterialTheme.colorScheme.surface,
          labelColor = MaterialTheme.colorScheme.onSurface
        )
      )
    }
  }
}

@Composable
private fun GroupHeading(label: String) {
  Text(
    text = label,
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)
  )
}

@Composable
private fun NotificationRow(item: AppNotificationEntity, onClick: () -> Unit) {
  val tint = getCategoryColor(item.category)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 14.dp),
    verticalAlignment = Alignment.Top
  ) {
    CategoryBadge(category = item.category, size = 40)
    Spacer(modifier = Modifier.width(16.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = if (!item.isRead) FontWeight.SemiBold else FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = formatTimeAgo(item.timestamp),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!item.isRead) {
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = item.body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun CategoryBadge(category: String, size: Int) {
  val tint = getCategoryColor(category)
  Box(
    modifier = Modifier
      .size(size.dp)
      .clip(CircleShape)
      .background(tint.copy(alpha = 0.14f)),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = getCategoryIcon(category),
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size((size * 0.5f).dp)
    )
  }
}

@Composable
private fun EmptyState(filter: NotificationFilter) {
  val (title, message) = when (filter) {
    NotificationFilter.UNREAD -> "You're all caught up" to "New notifications will show up here."
    NotificationFilter.REPORTS -> "No reports yet" to "Your daily summary arrives each evening."
    NotificationFilter.ALERTS -> "No alerts yet" to "We'll tell you when money comes in or you're close to a limit."
    NotificationFilter.ALL -> "Nothing here yet" to "Money in and out, limit warnings, and your daily summary will appear here."
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 64.dp, horizontal = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Icon(
      imageVector = Icons.Filled.NotificationsNone,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(44.dp)
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
  }
}

// ─────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────

private fun getCategoryIcon(category: String): ImageVector = when (category) {
  "CFO_REPORT" -> Icons.Filled.AutoAwesome
  "INFLOW" -> Icons.AutoMirrored.Filled.TrendingUp
  "ALERT" -> Icons.Filled.Warning
  else -> Icons.Filled.Notifications
}

private fun getCategoryColor(category: String): Color = when (category) {
  "CFO_REPORT" -> Color(0xFFEAB308)
  "INFLOW" -> InflowGreen
  "ALERT" -> OutflowRed
  else -> Color(0xFF3B82F6)
}

private fun getCategoryLabel(category: String): String = when (category) {
  "CFO_REPORT" -> "Report"
  "INFLOW" -> "Money in"
  "ALERT" -> "Alert"
  else -> "Update"
}

private fun startOfDay(millis: Long): Long {
  val cal = Calendar.getInstance()
  cal.timeInMillis = millis
  cal.set(Calendar.HOUR_OF_DAY, 0)
  cal.set(Calendar.MINUTE, 0)
  cal.set(Calendar.SECOND, 0)
  cal.set(Calendar.MILLISECOND, 0)
  return cal.timeInMillis
}

private fun dayLabel(timestamp: Long, now: Long): String {
  val dayMs = 24L * 60L * 60L * 1000L
  val daysAgo = Math.round((startOfDay(now) - startOfDay(timestamp)).toDouble() / dayMs).toInt()
  return when {
    daysAgo <= 0 -> "Today"
    daysAgo == 1 -> "Yesterday"
    daysAgo < 7 -> "This week"
    else -> "Earlier"
  }
}

/** Expects newest first. Adds a heading each time the day group changes. */
private fun groupByDay(sorted: List<AppNotificationEntity>): List<ListEntry> {
  val now = System.currentTimeMillis()
  val result = mutableListOf<ListEntry>()
  var currentLabel: String? = null
  for (n in sorted) {
    val label = dayLabel(n.timestamp, now)
    if (label != currentLabel) {
      result += ListEntry.Heading(label)
      currentLabel = label
    }
    result += ListEntry.Row(n)
  }
  return result
}

private fun formatTimestamp(timestamp: Long): String = try {
  SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(timestamp))
} catch (_: Exception) {
  ""
}

private fun formatTimeAgo(timestamp: Long): String {
  val diff = System.currentTimeMillis() - timestamp
  val minutes = diff / (1000 * 60)
  val hours = minutes / 60
  val days = hours / 24

  return when {
    minutes < 1 -> "Just now"
    minutes < 60 -> "${minutes}m ago"
    hours < 24 -> "${hours}h ago"
    days < 7 -> "${days}d ago"
    else -> SimpleDateFormat("MMM d", Locale.US).format(Date(timestamp))
  }
}