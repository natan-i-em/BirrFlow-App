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
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.AppDatabase
import com.example.data.AppNotificationEntity
import com.example.data.TransactionEntity
import com.example.receiver.DailyReminderReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

object BirrFlowNotificationManager {

  const val CHANNEL_TRANSACTIONS = "cbe_transactions"
  const val CHANNEL_REMINDERS = "daily_cfo_reminder"

  // Actions handled in DailyReminderReceiver
  const val ACTION_MORNING_BRIEFING = "com.example.ACTION_MORNING_BRIEFING"   // 8:00 AM
  const val ACTION_QUOTE_11AM = "com.example.ACTION_QUOTE_11AM"               // 11:00 AM
  const val ACTION_QUOTE_5PM = "com.example.ACTION_QUOTE_5PM"                 // 5:00 PM
  const val ACTION_DAILY_REPORT = "com.example.ACTION_DAILY_CFO_REMINDER"     // 8:00 PM (same action as before)
  const val ACTION_GOAL_REMINDER_5MIN = "com.example.ACTION_GOAL_REMINDER_5MIN" // 5-min repeating alarm for goal deposit
  const val ACTION_DISMISS_GOAL_REMINDER = "com.example.ACTION_DISMISS_GOAL_REMINDER" // Dismisses the 5-min alarm loop

  // Old actions from the previous schedule (5 AM quote, 11 PM recap) - cancelled in scheduleAll()
  private const val LEGACY_ACTION_MORNING_QUOTE = "com.example.ACTION_MORNING_QUOTE"
  private const val LEGACY_ACTION_EVENING_RECAP = "com.example.ACTION_EVENING_RECAP"

  private const val NOTIFICATION_ID_REMINDER = 9001
  private const val NOTIFICATION_ID_OVERSPEND = 9003
  private const val NOTIFICATION_ID_8PM_REPORT = 9004
  private const val NOTIFICATION_ID_MORNING_BRIEFING = 9010
  private const val NOTIFICATION_ID_QUOTE_11AM = 9011
  private const val NOTIFICATION_ID_QUOTE_5PM = 9012

  private fun saveToHistory(
    context: Context,
    title: String,
    body: String,
    category: String,
    reportDataJson: String? = null
  ) {
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val dao = AppDatabase.getDatabase(context).notificationDao()
        dao.insert(
          AppNotificationEntity(
            title = title,
            body = body,
            category = category,
            timestamp = System.currentTimeMillis(),
            isRead = false,
            reportDataJson = reportDataJson
          )
        )
      } catch (_: Exception) {
      }
    }
  }

  fun initChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

      val txChannel = NotificationChannel(
        CHANNEL_TRANSACTIONS,
        "Banking & Transaction Alerts",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Instant push alerts for incoming bank debits, transfers, and credits"
        enableLights(true)
        enableVibration(true)
      }

      val reminderChannel = NotificationChannel(
        CHANNEL_REMINDERS,
        "Daily Briefing, Quotes & Reports",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "8:00 AM safe-to-spend briefing, 11:00 AM and 5:00 PM motivation, and the 8:00 PM daily report"
      }

      notificationManager.createNotificationChannel(txChannel)
      notificationManager.createNotificationChannel(reminderChannel)
    }
  }

  // ---------------------------------------------------------------------------
  // Transaction + warning alerts (unchanged)
  // ---------------------------------------------------------------------------

  fun postTransactionAlert(context: Context, transaction: TransactionEntity) {
    initChannels(context)

    val isCredit = transaction.type.equals("CREDIT", ignoreCase = true)
    val title = if (isCredit) {
      "Inflow: +ETB ${String.format(Locale.US, "%.2f", transaction.amount)}"
    } else {
      "Debit Alert: -ETB ${String.format(Locale.US, "%.2f", transaction.amount)}"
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

    saveToHistory(
      context = context,
      title = title,
      body = bigText.ifBlank { shortBody },
      category = if (isCredit) "INFLOW" else "ALERT"
    )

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

  fun postOverspendingAlert(context: Context, spentToday: Double, dailyLimit: Double) {
    initChannels(context)

    val title = "Safe-to-Spend Limit Alert"
    val body = "You've spent ETB ${String.format(Locale.US, "%,.0f", spentToday)} today, exceeding your daily limit of ETB ${String.format(Locale.US, "%,.0f", dailyLimit)}. Your 20% emergency reserve is still protected, but tomorrow's pacing will be adjusted."

    saveToHistory(
      context = context,
      title = title,
      body = body,
      category = "ALERT"
    )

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
      NOTIFICATION_ID_OVERSPEND,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
      .setSmallIcon(android.R.drawable.ic_dialog_alert)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    try {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_OVERSPEND, notification)
    } catch (_: SecurityException) {
    }
  }

  // ---------------------------------------------------------------------------
  // Scheduling: 8 AM briefing, 11 AM quote, 5 PM quote, 8 PM report
  // ---------------------------------------------------------------------------

  /** Call on app start, after boot, and after the user enables notifications. Safe to call repeatedly. */
  fun scheduleAll(context: Context) {
    initChannels(context)
    cancelLegacyAlarms(context)
    scheduleMorningBriefing(context)
    scheduleQuote11Am(context)
    scheduleQuote5Pm(context)
    scheduleDailyReminder(context)
  }

  fun scheduleMorningBriefing(context: Context) =
    scheduleDailyAlarm(context, hour = 8, requestCode = NOTIFICATION_ID_MORNING_BRIEFING, action = ACTION_MORNING_BRIEFING)

  fun scheduleQuote11Am(context: Context) =
    scheduleDailyAlarm(context, hour = 11, requestCode = NOTIFICATION_ID_QUOTE_11AM, action = ACTION_QUOTE_11AM)

  fun scheduleQuote5Pm(context: Context) =
    scheduleDailyAlarm(context, hour = 17, requestCode = NOTIFICATION_ID_QUOTE_5PM, action = ACTION_QUOTE_5PM)

  /** 8:00 PM daily report. */
  fun scheduleDailyReminder(context: Context) =
    scheduleDailyAlarm(context, hour = 20, requestCode = NOTIFICATION_ID_REMINDER, action = ACTION_DAILY_REPORT)

  private fun nextTriggerMillis(hour: Int): Long {
    val now = System.currentTimeMillis()
    val calendar = Calendar.getInstance().apply {
      timeInMillis = now
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (calendar.timeInMillis <= now) {
      calendar.add(Calendar.DAY_OF_YEAR, 1)
    }
    return calendar.timeInMillis
  }

  private fun scheduleDailyAlarm(context: Context, hour: Int, requestCode: Int, action: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, DailyReminderReceiver::class.java).apply { this.action = action }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val triggerAt = nextTriggerMillis(hour)

    try {
      val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
      when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && canUseExact ->
          alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
          alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        else ->
          alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      }
    } catch (_: SecurityException) {
      try {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
      } catch (_: Exception) {
      }
    } catch (_: Exception) {
    }
  }

  private fun cancelLegacyAlarms(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    listOf(
      LEGACY_ACTION_MORNING_QUOTE to 9005,
      LEGACY_ACTION_EVENING_RECAP to 9006
    ).forEach { (legacyAction, code) ->
      val intent = Intent(context, DailyReminderReceiver::class.java).apply { action = legacyAction }
      val pendingIntent = PendingIntent.getBroadcast(
        context, code, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      try { alarmManager.cancel(pendingIntent) } catch (_: Exception) {}
    }
  }

  // ---------------------------------------------------------------------------
  // 8:00 AM - how much you have + how much you can safely spend today
  // ---------------------------------------------------------------------------

  fun showMorningBriefingNotification(
    context: Context,
    totalBalance: Double,
    safeToSpendToday: Double
  ) {
    initChannels(context)

    val title = "Good morning! Your plan for today"
    val body = "You have ETB ${String.format(Locale.US, "%,.0f", totalBalance)} across your accounts. " +
            "You can safely spend ETB ${String.format(Locale.US, "%,.0f", safeToSpendToday)} today and stay on track."

    saveToHistory(context, title, body, "CFO_REMINDER")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        scheduleMorningBriefing(context)
        return
      }
    }

    postScheduledNotification(
      context = context,
      notificationId = NOTIFICATION_ID_MORNING_BRIEFING,
      title = title,
      shortText = "ETB ${String.format(Locale.US, "%,.0f", safeToSpendToday)} safe to spend today",
      body = body
    )
    scheduleMorningBriefing(context)
  }

  // ---------------------------------------------------------------------------
  // 11:00 AM and 5:00 PM - motivational quotes
  // ---------------------------------------------------------------------------

  private val FINANCIAL_QUOTES = listOf(
    "\"Do not save what is left after spending, but spend what is left after saving.\" – Warren Buffett",
    "\"Beware of little expenses. A small leak will sink a great ship.\" – Benjamin Franklin",
    "\"Financial peace isn't the acquisition of stuff. It's learning to live on less than you make.\" – Dave Ramsey",
    "\"A budget is telling your money where to go instead of wondering where it went.\" – John C. Maxwell",
    "\"Small daily savings compound into massive financial independence over time.\" – BirrFlow"
  )

  fun showQuote11AmNotification(context: Context) {
    postQuote(
      context = context,
      notificationId = NOTIFICATION_ID_QUOTE_11AM,
      title = "11:00 AM Money Motivation",
      closing = "Check your safe-to-spend before your next purchase."
    )
    scheduleQuote11Am(context)
  }

  fun showQuote5PmNotification(context: Context) {
    postQuote(
      context = context,
      notificationId = NOTIFICATION_ID_QUOTE_5PM,
      title = "5:00 PM Money Motivation",
      closing = "Finish the day strong - keep your spending inside today's limit."
    )
    scheduleQuote5Pm(context)
  }

  private fun postQuote(context: Context, notificationId: Int, title: String, closing: String) {
    initChannels(context)

    val quote = FINANCIAL_QUOTES.random()
    val body = "$quote\n\n$closing"

    saveToHistory(context, title, body, "CFO_REMINDER")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    }

    postScheduledNotification(
      context = context,
      notificationId = notificationId,
      title = title,
      shortText = quote,
      body = body
    )
  }

  private fun postScheduledNotification(
    context: Context,
    notificationId: Int,
    title: String,
    shortText: String,
    body: String
  ) {
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context, notificationId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle(title)
      .setContentText(shortText)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    try { NotificationManagerCompat.from(context).notify(notificationId, notification) } catch (_: SecurityException) {}
  }

  // ---------------------------------------------------------------------------
  // 8:00 PM - daily report
  // ---------------------------------------------------------------------------

  fun showDailyCheckInNotification(context: Context, reportText: String? = null) {
    initChannels(context)

    val title = "8:00 PM Daily AI CFO Summary Report"
    val body = reportText ?: "Good evening! Here is your 8:00 PM financial check-in. Pecuno reviewed your total multi-bank balance, daily safe-to-spend pace, and bank fee leakage."

    saveToHistory(
      context = context,
      title = title,
      body = body,
      category = "CFO_REPORT",
      reportDataJson = reportText
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        scheduleDailyReminder(context)
        return
      }
    }

    postScheduledNotification(
      context = context,
      notificationId = NOTIFICATION_ID_8PM_REPORT,
      title = title,
      shortText = "Your evening CFO summary report is ready. Tap to view.",
      body = body
    )

    // Only re-schedule itself now; the other slots re-schedule themselves.
    scheduleDailyReminder(context)
  }

  // ---------------------------------------------------------------------------
  // Everything below is unchanged
  // ---------------------------------------------------------------------------

  fun postBudgetPercentileAlert(
    context: Context,
    categoryName: String,
    currentPercent: Int,
    targetAmount: Double,
    currentSpend: Double
  ) {
    initChannels(context)
    val title = "Budget Alert: $categoryName ($currentPercent%)"
    val body = "Your $categoryName spending has reached $currentPercent% of your set limit (ETB ${String.format(Locale.US, "%,.0f", currentSpend)} spent out of ETB ${String.format(Locale.US, "%,.0f", targetAmount)})."

    saveToHistory(context, title, body, "ALERT")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context, 9007, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
      .setSmallIcon(android.R.drawable.ic_dialog_alert)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    try { NotificationManagerCompat.from(context).notify(9007, notification) } catch (_: SecurityException) {}
  }

  fun postRolloverLeftoverAlert(
    context: Context,
    categoryName: String,
    leftoverAmount: Double,
    destination: String
  ) {
    initChannels(context)
    val targetText = if (destination == "SAVINGS_GOAL") "transferred to your Savings Goal" else "rolled over to boost your next budget"
    val title = "Leftover Budget Rolled Over"
    val body = "Congratulations! You have ETB ${String.format(Locale.US, "%,.0f", leftoverAmount)} unspent leftover from '$categoryName'. It has been $targetText."

    saveToHistory(context, title, body, "CFO_REPORT")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context, 9008, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    try { NotificationManagerCompat.from(context).notify(9008, notification) } catch (_: SecurityException) {}
  }

  fun postCategorySelectionNotification(
    context: Context,
    txId: Long,
    amount: Double,
    recipient: String
  ) {
    initChannels(context)

    val title = "Categorize Expense: ETB ${String.format(Locale.US, "%,.0f", amount)}"
    val body = "Transaction with '$recipient' needs a category. Tap below to set it instantly:"

    val notifId = (txId.toInt() % 10000) + 10000

    fun createAction(label: String, categoryName: String): NotificationCompat.Action {
      val intent = Intent(context, com.example.receiver.CategoryActionReceiver::class.java).apply {
        putExtra("EXTRA_TX_ID", txId)
        putExtra("EXTRA_CATEGORY", categoryName)
        putExtra("EXTRA_NOTIF_ID", notifId)
      }
      val pendingIntent = PendingIntent.getBroadcast(
        context,
        (txId * 10 + categoryName.hashCode()).toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      return NotificationCompat.Action.Builder(0, label, pendingIntent).build()
    }

    saveToHistory(context, title, body, "ALERT")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra("EXTRA_TRANSACTION_ID", txId)
    }
    val pendingIntent = PendingIntent.getActivity(
      context, notifId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setContentIntent(pendingIntent)
      .addAction(createAction("Food", com.example.model.TransactionCategory.FOOD_DINING.displayName))
      .addAction(createAction("Utilities", com.example.model.TransactionCategory.UTILITIES.displayName))
      .addAction(createAction("Shopping", com.example.model.TransactionCategory.SHOPPING.displayName))
      .addAction(createAction("Housing", com.example.model.TransactionCategory.HOUSING.displayName))
      .setAutoCancel(true)
      .build()

    try { NotificationManagerCompat.from(context).notify(notifId, notification) } catch (_: SecurityException) {}
  }

  fun postIncomeGoalSuggestionNotification(
    context: Context,
    incomeAmount: Double,
    suggestedAllocation: Double,
    goalTitle: String,
    goalId: String
  ) {
    initChannels(context)

    val title = "🎯 Pecuno Goal Auto-Allocation: Save for $goalTitle"
    val body = "New income received (+ETB ${String.format(Locale.US, "%,.0f", incomeAmount)}). Suggested deposit: ETB ${String.format(Locale.US, "%,.0f", suggestedAllocation)} for your '$goalTitle' goal. Tap to open Pecuno and deposit!"

    saveToHistory(context, title, body, "CFO_REMINDER")

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context, 9009, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val dismissIntent = Intent(context, DailyReminderReceiver::class.java).apply {
      action = ACTION_DISMISS_GOAL_REMINDER
    }
    val dismissPendingIntent = PendingIntent.getBroadcast(
      context, 9016, dismissIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setDefaults(NotificationCompat.DEFAULT_ALL)
      .setContentIntent(pendingIntent)
      .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss Alarm", dismissPendingIntent)
      .setAutoCancel(true)
      .build()

    try { NotificationManagerCompat.from(context).notify(9009, notification) } catch (_: SecurityException) {}

    // Schedule 5-minute repeating reminder loop until user completes or dismisses!
    scheduleGoal5MinReminder(context, goalTitle, suggestedAllocation)
  }

  fun scheduleGoal5MinReminder(
    context: Context,
    goalTitle: String,
    suggestedAmount: Double
  ) {
    try {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      val intent = Intent(context, com.example.receiver.DailyReminderReceiver::class.java).apply {
        action = ACTION_GOAL_REMINDER_5MIN
        putExtra("goalTitle", goalTitle)
        putExtra("suggestedAmount", suggestedAmount)
      }
      val pendingIntent = PendingIntent.getBroadcast(
        context, 9015, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      val triggerAtMs = System.currentTimeMillis() + (5L * 60 * 1000L)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (!alarmManager.canScheduleExactAlarms()) {
          checkAndRequestExactAlarmPermission(context)
        }
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
      } else {
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
      }
      Log.d("NotificationMgr", "Scheduled exact 5-min goal reminder loop for $goalTitle (ETB $suggestedAmount)")
    } catch (e: Exception) {
      Log.e("NotificationMgr", "Error setting exact alarm: ${e.message}", e)
    }
  }

  fun checkAndRequestExactAlarmPermission(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      if (!alarmManager.canScheduleExactAlarms()) {
        try {
          val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
          }
          context.startActivity(intent)
        } catch (_: Exception) {}
      }
    }
  }

  fun cancelGoal5MinReminder(context: Context) {
    try {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
      val intent = Intent(context, com.example.receiver.DailyReminderReceiver::class.java).apply {
        action = ACTION_GOAL_REMINDER_5MIN
      }
      val pendingIntent = PendingIntent.getBroadcast(
        context, 9015, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      alarmManager.cancel(pendingIntent)
    } catch (_: Exception) {}
  }
}