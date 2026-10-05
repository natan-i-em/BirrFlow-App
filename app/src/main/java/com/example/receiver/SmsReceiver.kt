package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.BirrFlowApplication
import com.example.model.EthiopianBank
import com.example.parser.EthiopianSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

    val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
    if (messages.isNullOrEmpty()) return

    val fullMessage = StringBuilder()
    var sender = ""
    var timestamp = System.currentTimeMillis()

    for (sms in messages) {
      if (sms != null) {
        fullMessage.append(sms.messageBody)
        sender = sms.originatingAddress ?: sender
        if (sms.timestampMillis > 0) {
          timestamp = sms.timestampMillis
        }
      }
    }

    val body = fullMessage.toString()
    val app = context.applicationContext as? BirrFlowApplication ?: return

    CoroutineScope(Dispatchers.IO).launch {
      val selectedBank = app.repository.getSelectedBank()
      val matchedBank = EthiopianBank.matchesSender(sender) ?: EthiopianBank.matchesSender(body)

      // Strictly only process and parse messages for the bank that the user has chosen
      val isForSelectedBank = (matchedBank == selectedBank) ||
          selectedBank.senderKeywords.any { keyword ->
            sender.contains(keyword, ignoreCase = true) || body.contains(keyword, ignoreCase = true)
          } ||
          body.lowercase().contains(selectedBank.id.lowercase())

      if (!isForSelectedBank) {
        // Discard SMS from other banks or non-matching senders
        return@launch
      }

      val transaction = EthiopianSmsParser.parse(body, sender, timestamp) ?: return@launch
      val txId = app.repository.insertTransaction(transaction)

      var finalTx = transaction.copy(id = txId)

      // Automatically scrape receipt link in background if provided
      if (!transaction.receiptUrl.isNullOrBlank()) {
        try {
          val scraped = app.receiptScraperService.verifyAndScrape(
            receiptUrl = transaction.receiptUrl,
            recipientName = transaction.recipientName,
            senderName = transaction.senderName,
            type = transaction.transactionType
          )
          val newCategory = app.receiptScraperService.determineCategoryFromScrape(
            scraped,
            transaction.transactionType
          )
          app.repository.updateReceiptDetails(
            id = txId,
            isVerified = scraped.isVerified,
            ref = scraped.referenceId,
            reason = scraped.narrativeReason,
            category = newCategory.name,
            senderName = scraped.senderFullName,
            receiverName = scraped.receiverFullName
          )
          finalTx = finalTx.copy(
            isReceiptVerified = scraped.isVerified,
            receiptRef = scraped.referenceId,
            receiptReason = scraped.narrativeReason,
            category = newCategory.name,
            senderName = scraped.senderFullName ?: finalTx.senderName,
            recipientName = scraped.receiverFullName ?: finalTx.recipientName
          )
        } catch (_: Exception) {
          // Keep base transaction if network scrape fails
        }
      }

      // Push real-time notification alert even when app is asleep
      com.example.notification.BirrFlowNotificationManager.postTransactionAlert(context, finalTx)
      com.example.notification.BirrFlowNotificationManager.scheduleDailyReminder(context)
    }
  }
}
