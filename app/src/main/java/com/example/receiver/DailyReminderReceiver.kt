package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.BirrFlowApplication
import com.example.domain.totalBalanceOf
import com.example.notification.BirrFlowNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val appContext = context.applicationContext
    val pending = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repository = BirrFlowApplication.instance.repository
        val remindersEnabled = repository.notifDailyReminderFlow.first()

        when (intent.action) {
          BirrFlowNotificationManager.ACTION_MORNING_BRIEFING -> {
            if (remindersEnabled) {
              val totalBalance = totalBalanceOf(repository.allTransactions.first())
              val safeToSpend = loadSafeToSpendToday()
              BirrFlowNotificationManager.showMorningBriefingNotification(
                appContext, totalBalance, safeToSpend
              )
            } else {
              BirrFlowNotificationManager.scheduleMorningBriefing(appContext)
            }
          }

          BirrFlowNotificationManager.ACTION_QUOTE_11AM ->
            if (remindersEnabled) BirrFlowNotificationManager.showQuote11AmNotification(appContext)
            else BirrFlowNotificationManager.scheduleQuote11Am(appContext)

          BirrFlowNotificationManager.ACTION_QUOTE_5PM ->
            if (remindersEnabled) BirrFlowNotificationManager.showQuote5PmNotification(appContext)
            else BirrFlowNotificationManager.scheduleQuote5Pm(appContext)

          BirrFlowNotificationManager.ACTION_DAILY_REPORT ->
            if (remindersEnabled) {
              val reportText = buildDynamic8PmReport()
              BirrFlowNotificationManager.showDailyCheckInNotification(appContext, reportText)
            } else BirrFlowNotificationManager.scheduleDailyReminder(appContext)

          BirrFlowNotificationManager.ACTION_GOAL_REMINDER_5MIN -> {
            val goalTitle = intent.getStringExtra("goalTitle") ?: "Savings Goal"
            val suggestedAmount = intent.getDoubleExtra("suggestedAmount", 0.0)
            BirrFlowNotificationManager.postIncomeGoalSuggestionNotification(
              context = appContext,
              incomeAmount = 0.0,
              suggestedAllocation = suggestedAmount,
              goalTitle = goalTitle,
              goalId = "reminder_5min"
            )
          }

          BirrFlowNotificationManager.ACTION_DISMISS_GOAL_REMINDER -> {
            BirrFlowNotificationManager.cancelGoal5MinReminder(appContext)
            val notificationManager = appContext.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            notificationManager?.cancel(9009)
          }

          else -> BirrFlowNotificationManager.scheduleAll(appContext) // boot or old alarms
        }
      } finally {
        pending.finish()
      }
    }
  }

  private suspend fun buildDynamic8PmReport(): String {
    return try {
      val repository = BirrFlowApplication.instance.repository
      val transactions = repository.allTransactions.first()

      val now = System.currentTimeMillis()
      val cal = java.util.Calendar.getInstance().apply {
        timeInMillis = now
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }
      val startOfDay = cal.timeInMillis

      var todayInflow = 0.0
      var todayOutflow = 0.0

      for (tx in transactions) {
        val t = if (tx.date > 0) tx.date else tx.timestamp
        if (t >= startOfDay) {
          if (tx.transactionType == com.example.model.TransactionType.CREDIT) {
            todayInflow += tx.amount
          } else if (tx.transactionType == com.example.model.TransactionType.DEBIT) {
            todayOutflow += tx.totalDeduction
          }
        }
      }

      val netDaily = todayInflow - todayOutflow
      val netSign = if (netDaily >= 0) "+" else ""

      buildString {
        appendLine("Good evening! Here is your 8:00 PM AI CFO Daily Report:")
        appendLine("• Spent Today (Outflow): ETB ${String.format(java.util.Locale.US, "%,.2f", todayOutflow)}")
        appendLine("• Received Today (Inflow): +ETB ${String.format(java.util.Locale.US, "%,.2f", todayInflow)}")
        appendLine("• Net Daily Flow: $netSign ETB ${String.format(java.util.Locale.US, "%,.2f", netDaily)}")
        if (todayOutflow > 0 || todayInflow > 0) {
          appendLine("CFO Insight: You logged activity today! Open BirrFlow to review your daily transactions & analytics.")
        } else {
          appendLine("CFO Insight: Excellent discipline! Zero discretionary spend recorded today.")
        }
      }
    } catch (_: Exception) {
      "Good evening! Open BirrFlow to review your 8:00 PM AI CFO daily financial summary."
    }
  }

  /** Returns today's actual calculated safe-to-spend limit. */
  private suspend fun loadSafeToSpendToday(): Double {
    return try {
      val repository = BirrFlowApplication.instance.repository
      val transactions = repository.allTransactions.first()
      val monthlyBudget = repository.monthlyBudgetFlow.first()
      val profile = repository.financialProfileFlow.first()
      val metrics = com.example.ai.PersonalCfoEngine.computeMetrics(
        transactions = transactions,
        monthlyBudget = monthlyBudget,
        declaredLiabilities = profile.totalDeclaredBills
      )
      metrics.safeToSpend.todaysAllowanceLeft.coerceAtLeast(metrics.safeToSpend.dailySafe)
    } catch (_: Exception) {
      0.0
    }
  }
}