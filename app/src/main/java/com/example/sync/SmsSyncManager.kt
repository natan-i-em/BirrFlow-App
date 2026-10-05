package com.example.sync

import android.content.Context
import android.provider.Telephony
import com.example.data.TransactionEntity
import com.example.data.TransactionRepository
import com.example.model.EthiopianBank
import com.example.parser.EthiopianSmsParser
import com.example.parser.ReceiptScraperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsSyncManager(
  private val context: Context,
  private val repository: TransactionRepository,
  private val scraperService: ReceiptScraperService
) {

  /**
   * Scans device SMS inbox for messages related to the selected bank
   */
  suspend fun scanDeviceSmsInbox(selectedBank: EthiopianBank): Int = withContext(Dispatchers.IO) {
    var importedCount = 0
    try {
      // Start fetching SMS transactions starting since September 11, 2025 (Ethiopian New Year 2018 E.C.) till now
      val startCalendar = java.util.Calendar.getInstance().apply {
        set(2025, java.util.Calendar.SEPTEMBER, 11, 0, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }
      val startFetchTimestamp = startCalendar.timeInMillis

      val uri = Telephony.Sms.Inbox.CONTENT_URI
      val projection = arrayOf(
        Telephony.Sms.Inbox.BODY,
        Telephony.Sms.Inbox.ADDRESS,
        Telephony.Sms.Inbox.DATE
      )
      val selection = "${Telephony.Sms.Inbox.DATE} >= ?"
      val selectionArgs = arrayOf(startFetchTimestamp.toString())

      val cursor = context.contentResolver.query(
        uri,
        projection,
        selection,
        selectionArgs,
        "${Telephony.Sms.Inbox.DATE} DESC"
      )

      cursor?.use {
        val bodyIndex = it.getColumnIndex(Telephony.Sms.Inbox.BODY)
        val addressIndex = it.getColumnIndex(Telephony.Sms.Inbox.ADDRESS)
        val dateIndex = it.getColumnIndex(Telephony.Sms.Inbox.DATE)

        while (it.moveToNext()) {
          val body = if (bodyIndex >= 0) it.getString(bodyIndex) ?: "" else ""
          val address = if (addressIndex >= 0) it.getString(addressIndex) ?: "" else ""
          val date = if (dateIndex >= 0) it.getLong(dateIndex) else System.currentTimeMillis()

          // Check if SMS matches selected bank keywords
          val matched = EthiopianBank.matchesSender(address) ?: EthiopianBank.matchesSender(body)
          if (matched == selectedBank || (matched == null && body.lowercase().contains(selectedBank.id))) {
            val transaction = EthiopianSmsParser.parse(body, address, date)
            if (transaction != null) {
              val id = repository.insertTransaction(transaction)
              importedCount++

              // Scrape receipt if available
              if (!transaction.receiptUrl.isNullOrBlank()) {
                val scraped = scraperService.verifyAndScrape(
                  transaction.receiptUrl,
                  transaction.recipientName,
                  transaction.transactionType
                )
                val cat = scraperService.determineCategoryFromScrape(scraped, transaction.transactionType)
                repository.updateReceiptDetails(
                  id = id,
                  isVerified = scraped.isVerified,
                  ref = scraped.referenceId,
                  reason = scraped.narrativeReason,
                  category = cat.name
                )
              }
            }
          }
        }
      }
      repository.setLastSyncTime(System.currentTimeMillis())
    } catch (_: Exception) {
      // Permission not granted or query error
    }
    importedCount
  }

  /**
   * Simulates or ingests a raw SMS string
   */
  suspend fun ingestSms(rawSms: String, sender: String = "CBE"): TransactionEntity? = withContext(Dispatchers.IO) {
    val transaction = EthiopianSmsParser.parse(rawSms, sender, System.currentTimeMillis()) ?: return@withContext null
    val id = repository.insertTransaction(transaction)

    var finalTx = transaction.copy(id = id)

    if (!transaction.receiptUrl.isNullOrBlank()) {
      val scraped = scraperService.verifyAndScrape(
        transaction.receiptUrl,
        transaction.recipientName,
        transaction.transactionType
      )
      val cat = scraperService.determineCategoryFromScrape(scraped, transaction.transactionType)
      repository.updateReceiptDetails(
        id = id,
        isVerified = scraped.isVerified,
        ref = scraped.referenceId,
        reason = scraped.narrativeReason,
        category = cat.name
      )
      finalTx = finalTx.copy(
        isReceiptVerified = scraped.isVerified,
        receiptRef = scraped.referenceId,
        receiptReason = scraped.narrativeReason,
        category = cat.name
      )
    }

    repository.setLastSyncTime(System.currentTimeMillis())
    finalTx
  }

  /**
   * Pre-populates the database with realistic transactions including user's CBE messages
   */
  suspend fun loadSampleEthiopianData(bank: EthiopianBank = EthiopianBank.CBE) = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val dayMillis = 24L * 60 * 60 * 1000

    val sampleSmsList = listOf(
      // Exactly from user prompt:
      SampleSmsItem(
        body = "Dear Mr Natnael your Account 1****2219 has been credited with ETB 5000.00. Your Current Balance is ETB 38763.77. Thank you for Banking with CBE! for Reciept https://apps.cbe.com.et:100/BranchReceipt/FT26269J7LC6&04012219",
        timestamp = now - (dayMillis * 1),
        sender = "CBE"
      ),
      SampleSmsItem(
        body = "Dear  Natnael Workneh Beyene You have successfully transferred ETB50.00 from account 1**2219 to account 1**0779 (Selima Delil Mifta). Service charge of ETB 0.50 and VAT(15%) of ETB0.08 and Disaster Recovery(5%) of 0.03 with total of ETB50.61 .Your current balance is ETB5,105.58. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHaq8K6CNHe0vEjP  for feedback: https://forms.gle/kGNGQpG3mQCCk3iD6",
        timestamp = now - (dayMillis * 2),
        sender = "CBE"
      ),
      SampleSmsItem(
        body = "Dear  Natnael Workneh Beyene You have successfully transferred ETB1250.00 from account 1**2219 to account 1**1458 (Addis Alemu Kerga). Service charge of ETB 1.00 and VAT(15%) of ETB0.15 and Disaster Recovery(5%) of 0.05 with total of ETB1251.20 .Your current balance is ETB3,854.38. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHasLpj7YBWkbkIg  for feedback: https://forms.gle/kGNGQpG3mQCCk3iD6",
        timestamp = now - (dayMillis * 4),
        sender = "CBE"
      ),
      // Additional realistic banking SMS for rich heatmap & CFO insights:
      SampleSmsItem(
        body = "Dear Mr Natnael your Account 1****2219 has been credited with ETB 28000.00. Your Current Balance is ETB 43763.77. Thank you for Banking with CBE! (Monthly Salary Deposit). for Reciept https://apps.cbe.com.et:100/BranchReceipt/FT26245A19Q1&04012219",
        timestamp = now - (dayMillis * 10),
        sender = "CBE"
      ),
      SampleSmsItem(
        body = "Dear Natnael Workneh Beyene You have successfully transferred ETB480.00 from account 1**2219 to account 1**9821 (Tomoca Coffee Cafe). Service charge of ETB 0.50 and VAT(15%) of ETB0.08 and Disaster Recovery(5%) of 0.03 with total of ETB480.61 .Your current balance is ETB43,283.16. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHasP91LqK1",
        timestamp = now - (dayMillis * 3),
        sender = "CBE"
      ),
      SampleSmsItem(
        body = "Dear Natnael Workneh Beyene You have successfully transferred ETB1200.00 from account 1**2219 to account 1**3390 (Ethio Telecom Internet Bill). Service charge of ETB 1.00 and VAT(15%) of ETB0.15 and Disaster Recovery(5%) of 0.05 with total of ETB1201.20 .Your current balance is ETB42,081.96. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHasB71XzM9",
        timestamp = now - (dayMillis * 6),
        sender = "CBE"
      ),
      SampleSmsItem(
        body = "Dear Natnael Workneh Beyene You have successfully transferred ETB2400.00 from account 1**2219 to account 1**8801 (Fresh Corner Supermarket). Service charge of ETB 2.00 and VAT(15%) of ETB0.30 and Disaster Recovery(5%) of 0.10 with total of ETB2402.40 .Your current balance is ETB39,679.56. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHasM29LmN4",
        timestamp = now - (dayMillis * 8),
        sender = "CBE"
      ),
      SampleSmsItem(
        body = "Dear Mr Natnael your Account 1****2219 has been credited with ETB 3500.00. Your Current Balance is ETB 33763.77. Thank you for Banking with CBE! for Reciept https://apps.cbe.com.et:100/BranchReceipt/FT26210K8BB2&04012219",
        timestamp = now - (dayMillis * 14),
        sender = "CBE"
      ),
      SampleSmsItem(
        body = "Dear Natnael Workneh Beyene You have successfully transferred ETB350.00 from account 1**2219 to account 1**5512 (Bole Pharmacy Meds). Service charge of ETB 0.50 and VAT(15%) of ETB0.08 and Disaster Recovery(5%) of 0.03 with total of ETB350.61 .Your current balance is ETB33,413.16. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHasR10QpT8",
        timestamp = now - (dayMillis * 12),
        sender = "CBE"
      )
    )

    var detectedAccount: String? = null
    for (item in sampleSmsList) {
      val tx = EthiopianSmsParser.parse(item.body, item.sender, item.timestamp)
      if (tx != null) {
        val id = repository.insertTransaction(tx)
        if (detectedAccount == null && !tx.accountNumber.isNullOrBlank()) {
          detectedAccount = tx.accountNumber
        }
        if (!tx.receiptUrl.isNullOrBlank()) {
          val scraped = scraperService.verifyAndScrape(tx.receiptUrl, tx.recipientName, tx.transactionType)
          val cat = scraperService.determineCategoryFromScrape(scraped, tx.transactionType)
          repository.updateReceiptDetails(
            id = id,
            isVerified = scraped.isVerified,
            ref = scraped.referenceId,
            reason = scraped.narrativeReason,
            category = cat.name
          )
        }
      }
    }

    if (detectedAccount != null) {
      repository.setAccountNumber(detectedAccount)
    }
    repository.setLastSyncTime(System.currentTimeMillis())
  }

  private data class SampleSmsItem(val body: String, val timestamp: Long, val sender: String)
}
