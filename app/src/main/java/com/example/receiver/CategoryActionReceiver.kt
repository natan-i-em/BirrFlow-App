package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CategoryActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val txId = intent.getLongExtra("EXTRA_TX_ID", -1L)
    val category = intent.getStringExtra("EXTRA_CATEGORY") ?: return
    val notifId = intent.getIntExtra("EXTRA_NOTIF_ID", -1)

    if (txId > 0) {
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          val dao = AppDatabase.getDatabase(context).transactionDao()
          dao.updateCategory(txId, category)
        } catch (_: Exception) {
        } finally {
          pendingResult.finish()
        }
      }
    }

    if (notifId > 0) {
      try {
        NotificationManagerCompat.from(context).cancel(notifId)
      } catch (_: Exception) {
      }
    }
  }
}
