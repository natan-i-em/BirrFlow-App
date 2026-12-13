package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.BirrFlowApplication
import com.example.parser.EthiopianSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SmsReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

    val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
    if (messages.isNullOrEmpty()) return

    val fullMessage = StringBuilder()
    var sender = ""
    var timestamp = System.currentTimeMillis()

    // Long SMS arrive in several parts: join them into one body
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

    // goAsync keeps the process alive until we call finish(), so the insert + notification
    // are not killed when onReceive returns.
    val pending = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        // Universal: every supported bank is processed. The parser returns null for anything
        // that is not a bank / wallet transaction (OTPs, promos, chats, ...).
        val transaction = EthiopianSmsParser.parse(body, sender, timestamp) ?: return@launch

        val txId = app.repository.insertTransaction(transaction)
        // Insert ignored (duplicate) -> no second notification
        if (txId <= 0) return@launch

        var finalTx = transaction.copy(id = txId)

        // Links.et API verifies receipt URLs for all supported Ethiopian banks (CBE, Telebirr, Awash, BOA, etc.)
        val receiptUrl = transaction.receiptUrl
        if (!receiptUrl.isNullOrBlank()) {
          // Broadcast receivers get ~10s with goAsync, so cap the network call.
          val enriched = try {
            withTimeoutOrNull(6_000L) {
              val scraped = app.receiptScraperService.verifyAndScrape(
                receiptUrl = receiptUrl,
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
              finalTx.copy(
                isReceiptVerified = scraped.isVerified,
                receiptRef = scraped.referenceId,
                receiptReason = scraped.narrativeReason,
                category = newCategory.name,
                senderName = scraped.senderFullName ?: finalTx.senderName,
                recipientName = scraped.receiverFullName ?: finalTx.recipientName
              )
            }
          } catch (_: Exception) {
            null // keep the base transaction if the network scrape fails
          }
          if (enriched != null) finalTx = enriched
        }

        // Push real-time notification alert even when app is asleep
        com.example.notification.BirrFlowNotificationManager.postTransactionAlert(context, finalTx)

        if (finalTx.transactionType == com.example.model.TransactionType.CREDIT && finalTx.amount > 0) {
          val activeGoals = app.repository.customGoalsFlow.first().filter { !it.isAchieved }
          if (activeGoals.isNotEmpty()) {
            val primaryGoal = activeGoals.first()
            val rate = (primaryGoal.incomeAllocatePercent / 100.0).coerceIn(0.01, 0.50)
            val suggestedAllocation = finalTx.amount * rate
            com.example.notification.BirrFlowNotificationManager.postIncomeGoalSuggestionNotification(
              context = context,
              incomeAmount = finalTx.amount,
              suggestedAllocation = suggestedAllocation,
              goalTitle = primaryGoal.title,
              goalId = primaryGoal.id
            )
          }
        }

        // If category is unclassified / OTHER, push interactive 1-click category notification
        if (finalTx.transactionType == com.example.model.TransactionType.DEBIT && (finalTx.category.isBlank() || finalTx.category.equals("OTHER", true) || finalTx.category.equals("General", true))) {
          com.example.notification.BirrFlowNotificationManager.postCategorySelectionNotification(
            context = context,
            txId = finalTx.id,
            amount = finalTx.amount,
            recipient = finalTx.recipientName ?: "Direct Payment"
          )
        }

        com.example.notification.BirrFlowNotificationManager.scheduleDailyReminder(context)
      } finally {
        pending.finish()
      }
    }
  }
}