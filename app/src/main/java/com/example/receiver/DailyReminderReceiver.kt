package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.notification.BirrFlowNotificationManager

class DailyReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action == "com.example.ACTION_DAILY_CFO_REMINDER" ||
        intent.action == Intent.ACTION_BOOT_COMPLETED) {
      BirrFlowNotificationManager.showDailyCheckInNotification(context)
    }
  }
}
