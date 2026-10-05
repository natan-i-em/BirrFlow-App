package com.example.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.TransactionEntity
import com.example.receiver.DailyReminderReceiver
import java.util.Calendar
import java.util.Locale

object BirrFlowNotificationManager {

  const val CHANNEL_TRANSACTIONS = "cbe_transactions"
  const val CHANNEL_REMINDERS = "daily_cfo_reminder"
  private const val NOTIFICATION_ID_REMINDER = 9001

  fun initChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

      // Channel 1: High priority transactions heads-up alert
      val txChannel = NotificationChannel(
        CHANNEL_TRANSACTIONS,
        "Banking & Transaction Alerts",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Instant push alerts for incoming bank debits, transfers, and credits"
        enableLights(true)
        enableVibration(true)
      }

      // Channel 2: 24h check-in reminder
      val reminderChannel = NotificationChannel(
        CHANNEL_REMINDERS,
        "Daily 24h CFO Insights & Check-in",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "Daily 24h reminders to review cashflow and bank fees"
      }

      notificationManager.createNotificationChannel(txChannel)
      notificationManager.createNotificationChannel(reminderChannel)
    }
  }

  fun postTransactionAlert(context: Context, transaction: TransactionEntity) {
    initChannels(context)

    // Check runtime permission on Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        return
      }
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra("EXTRA_TRANSACTION_ID", transaction.id)
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      transaction.id.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val isCredit = transaction.type.equals("CREDIT", ignoreCase = true)
    val title = if (isCredit) {
      "💰 Inflow: +ETB ${String.format(Locale.US, "%.2f", transaction.amount)}"
    } else {
      "💸 Debit Alert: -ETB ${String.format(Locale.US, "%.2f", transaction.amount)}"
    }

    val feeSummary = if (transaction.totalFees > 0) {
      " • Fees: ETB ${String.format(Locale.US, "%.2f", transaction.totalFees)}"
    } else ""

    val shortBody = "Account: ${transaction.accountNumber} • Balance: ETB ${String.format(Locale.US, "%.2f", transaction.balanceAfter)}$feeSummary"

    val bigText = buildString {
      appendLine("Bank: ${transaction.bankProvider}")
      appendLine("Account: ${transaction.accountNumber}")
      if (!transaction.recipientName.isNullOrBlank()) {
        appendLine("Beneficiary: ${transaction.recipientName}")
      }
      if (transaction.serviceFee > 0 || transaction.vatFee > 0 || transaction.disasterRecoveryFee > 0) {
        appendLine("Fee: ETB ${String.format(Locale.US, "%.2f", transaction.serviceFee)} | VAT(15%): ETB ${String.format(Locale.US, "%.2f", transaction.vatFee)} | Disaster(5%): ETB ${String.format(Locale.US, "%.2f", transaction.disasterRecoveryFee)}")
      }
      appendLine("Remaining Balance: ETB ${String.format(Locale.US, "%.2f", transaction.balanceAfter)}")
      if (!transaction.receiptReason.isNullOrBlank()) {
        appendLine("Purpose: ${transaction.receiptReason}")
      }
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle(title)
      .setContentText(shortBody)
      .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    try {
      NotificationManagerCompat.from(context).notify(transaction.id.toInt().coerceAtLeast(1), notification)
    } catch (_: SecurityException) {
    }
  }

  fun scheduleDailyReminder(context: Context) {
    initChannels(context)

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, DailyReminderReceiver::class.java).apply {
      action = "com.example.ACTION_DAILY_CFO_REMINDER"
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      NOTIFICATION_ID_REMINDER,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Schedule for 24h later during active hours (~19:00 PM)
    val calendar = Calendar.getInstance().apply {
      add(Calendar.DAY_OF_YEAR, 1)
      set(Calendar.HOUR_OF_DAY, 19)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
    }

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          calendar.timeInMillis,
          pendingIntent
        )
      } else {
        alarmManager.set(
          AlarmManager.RTC_WAKEUP,
          calendar.timeInMillis,
          pendingIntent
        )
      }
    } catch (_: Exception) {
    }
  }

  fun showDailyCheckInNotification(context: Context) {
    initChannels(context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        return
      }
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      NOTIFICATION_ID_REMINDER,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle("⏰ Daily 24h CFO Check-in")
      .setContentText("Review your daily ETB cashflow, CBE transactions, and fee leaks.")
      .setStyle(
        NotificationCompat.BigTextStyle()
          .bigText("Good evening! It's time for your daily 24h financial check-in. Open BirrFlow to see today's inflows, outflows, and AI CFO strategic recommendations.")
      )
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    try {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REMINDER, notification)
    } catch (_: SecurityException) {
    }

    // Schedule the next 24h invitation
    scheduleDailyReminder(context)
  }

  fun showDemoNotification(context: Context) {
    initChannels(context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        return
      }
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      9002,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle("🔔 BirrFlow Live Notification Active")
      .setContentText("Your smart banking alerts & daily Safe-to-Spend pacing are working!")
      .setStyle(
        NotificationCompat.BigTextStyle()
          .bigText("✅ Test successful! BirrFlow is actively listening for banking SMS from your selected institution, protecting your 20% reserve, and monitoring daily velocity in real-time.")
      )
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    try {
      NotificationManagerCompat.from(context).notify(9002, notification)
    } catch (_: SecurityException) {
    }
  }
}
