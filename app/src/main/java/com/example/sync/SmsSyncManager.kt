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
   * Scans the device SMS inbox for transactions from EVERY supported bank
   * (CBE, Telebirr, Awash, Enat, NIB, ...). The parser itself rejects non-bank messages.
   *
   * [selectedBank] is ignored now; it is only kept so existing callers still compile.
   */
  @Suppress("UNUSED_PARAMETER")
  suspend fun scanDeviceSmsInbox(selectedBank: EthiopianBank? = null): Int = withContext(Dispatchers.IO) {
    var importedCount = 0
    try {
      val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
        context, android.Manifest.permission.READ_SMS
      ) == android.content.pm.PackageManager.PERMISSION_GRANTED

      if (!hasPermission) {
        android.util.Log.e("SmsSyncManager", "READ_SMS permission is NOT granted by Android OS!")
        return@withContext 0
      }

      val projection = arrayOf(
        Telephony.Sms.BODY,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.DATE
      )

      val cursor = context.contentResolver.query(
        Telephony.Sms.CONTENT_URI,
        projection,
        null,
        null,
        "${Telephony.Sms.DATE} DESC"
      )

      cursor?.use {
        val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
        val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
        val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)

        var totalScanned = 0
        while (it.moveToNext()) {
          totalScanned++
          val body = if (bodyIndex >= 0) it.getString(bodyIndex) ?: "" else ""
          val address = if (addressIndex >= 0) it.getString(addressIndex) ?: "" else ""
          val date = if (dateIndex >= 0) it.getLong(dateIndex) else System.currentTimeMillis()
          if (body.isBlank()) continue

          // Returns null for anything that is not a supported bank / wallet transaction
          val transaction = EthiopianSmsParser.parse(body, address, date) ?: continue

          val id = repository.insertTransaction(transaction)
          if (id <= 0) continue
          importedCount++
        }
        android.util.Log.d("SmsSyncManager", "Scanned $totalScanned total SMS messages; imported $importedCount bank transactions.")
      }
      repository.setLastSyncTime(System.currentTimeMillis())
    } catch (e: Exception) {
      android.util.Log.e("SmsSyncManager", "Error scanning SMS inbox: ${e.message}", e)
    }
    importedCount
  }

  /**
   * Ingests a raw SMS string. Leave [sender] empty to let the parser detect the bank from the text.
   * (The old default "CBE" forced every pasted message to be treated as CBE.)
   */
  suspend fun ingestSms(rawSms: String, sender: String = ""): TransactionEntity? = withContext(Dispatchers.IO) {
    val transaction = EthiopianSmsParser.parse(rawSms, sender, System.currentTimeMillis()) ?: return@withContext null
    val id = repository.insertTransaction(transaction)
    if (id <= 0) return@withContext null

    repository.setLastSyncTime(System.currentTimeMillis())
    transaction.copy(id = id)
  }

  /**
   * Scrapes the receipt page and stores verified details.
   * Only CBE receipt pages are scraped: Telebirr / Awash receipt pages have a different layout and
   * would overwrite the correctly parsed reason / category with empty values.
   */
  private suspend fun enrichFromReceipt(id: Long, tx: TransactionEntity): TransactionEntity {
    val url = tx.receiptUrl
    if (url.isNullOrBlank() || !url.contains("cbe.com.et", ignoreCase = true)) return tx.copy(id = id)

    return try {
      val scraped = scraperService.verifyAndScrape(
        receiptUrl = url,
        recipientName = tx.recipientName,
        senderName = tx.senderName,
        type = tx.transactionType
      )
      val cat = scraperService.determineCategoryFromScrape(scraped, tx.transactionType)
      repository.updateReceiptDetails(
        id = id,
        isVerified = scraped.isVerified,
        ref = scraped.referenceId,
        reason = scraped.narrativeReason,
        category = cat.name,
        senderName = scraped.senderFullName,
        receiverName = scraped.receiverFullName
      )
      tx.copy(
        id = id,
        isReceiptVerified = scraped.isVerified,
        receiptRef = scraped.referenceId,
        receiptReason = scraped.narrativeReason,
        category = cat.name,
        senderName = scraped.senderFullName ?: tx.senderName,
        recipientName = scraped.receiverFullName ?: tx.recipientName
      )
    } catch (_: Exception) {
      tx.copy(id = id) // keep the parsed transaction if the network scrape fails
    }
  }

  /**
   * Pre-populates the database with realistic multi-bank transactions (CBE first, then
   * Telebirr, Awash, Enat, NIB) so every carousel card has data.
   */
  suspend fun loadSampleEthiopianData(bank: EthiopianBank = EthiopianBank.CBE) = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val dayMillis = 24L * 60 * 60 * 1000

    val sampleSmsList = listOf(
      // ---------------- CBE ----------------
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
      ),

      // ---------------- Telebirr ----------------
      SampleSmsItem(
        body = "Dear WORKNEH You have transferred ETB 270.00 to Darik Telahun (2519****9044) on 26/01/2026 18:55:28. Your transaction number is DAQ87UP6BE. The service fee is ETB 1.74 and 15% VAT on the service fee is ETB 0.26. Your current E-Money Account balance is ETB 331.14. To download your payment information please click this link: https://transactioninfo.ethiotelecom.et/receipt/DAQ87UP6BE. Thank you for using telebirr Ethio telecom",
        timestamp = now - (dayMillis * 5),
        sender = "127"
      ),
      SampleSmsItem(
        body = "Dear WORKNEH You have paid ETB 5.00 for package Daily Internet Package 120 MB purchase made for 931418513 on 01/02/2026 23:54:46. Your transaction number is DB10EBIRM8. Your current balance is ETB 16.14.To download your payment information please click this link: https://transactioninfo.ethiotelecom.et/receipt/DB10EBIRM8 Thank you for using telebirr Ethio telecom",
        timestamp = now - (dayMillis * 2),
        sender = "127"
      ),

      // ---------------- Awash ----------------
      SampleSmsItem(
        body = "Dear Customer, your Account 01320xxxxx3100 has been Credited with ETB 2500.00 on 2026-03-11 15:49:38 by NATNAEL WORKNEH BEYENE via IPS Commercial Bank of Ethiopia. Your balance now is ETB 2557.60. For any complaint or enquiry, please call 8980. Thank You. Awash Bank.",
        timestamp = now - (dayMillis * 9),
        sender = "AwashBank"
      ),
      SampleSmsItem(
        body = "Dear Customer , You have transferred to other bank ETB 345 To 1000668638604 (YOHANNES GEBRESTADIK TESHOME) In Commercial Bank of Ethiopia VAT: 0.32. Your available Balance is ETB 111.46. Receipt Link: https://awashpay.awashbank.com:8225/-2KCHREEAAI-4NWBQ5. Contact Center 8980.",
        timestamp = now - (dayMillis * 7),
        sender = "AwashBank"
      ),

      // ---------------- Enat ----------------
      SampleSmsItem(
        body = "Dear Customer, Your account 0721**51313001 has been credited with 4,700.00 ETB through other Bank transfer. Your current balance is 4,702.57 ETB 2025-12-08 09:03:21 Man Ende Enat!",
        timestamp = now - (dayMillis * 11),
        sender = ""
      ),
      SampleSmsItem(
        body = "Dear NATANEL WORKNEH BYE, you have transferred 170 ETB from your account 07211XXX51313001 to account 100XXXXXXXX63. Ref. No is: 072ATAS260830005 Date: 24/03/2026 11:50:41 through ENAT USSD. Current Balance 8227.70. Thank you for banking with ENAT.",
        timestamp = now - (dayMillis * 9),
        sender = ""
      ),

      // ---------------- NIB ----------------
      SampleSmsItem(
        body = "Dear Customer your Account ****5137 has been Credited with ETB 200.00 On 24 MAR 2026 Ref: FT260838XNP2. Your Current Balance is ETB 200.00. For further Info call 9698. Join our social medias using the following link https://www.nibbanksc.com/SocialMedia/. Thank you for Banking with NIB!",
        timestamp = now - (dayMillis * 6),
        sender = "9698"
      ),
      SampleSmsItem(
        body = "Dear Customer your Account ****5137 has been Debited with ETB -110.00 On 26 MAR 2026 Ref: FT260856Q6FF. Your Current Balance is ETB 90.00. For further Info call 9698. Join our social medias using the following link https://www.nibbanksc.com/SocialMedia/. Thank you for Banking with NIB!",
        timestamp = now - (dayMillis * 5),
        sender = "9698"
      )
    )

    var detectedAccount: String? = null
    for (item in sampleSmsList) {
      val tx = EthiopianSmsParser.parse(item.body, item.sender, item.timestamp) ?: continue
      val id = repository.insertTransaction(tx)
      if (id <= 0) continue

      // First parsed sample is CBE, so this stays the CBE account
      if (detectedAccount == null && !tx.accountNumber.isNullOrBlank()) {
        detectedAccount = tx.accountNumber
      }
      enrichFromReceipt(id, tx)
    }

    if (detectedAccount != null) {
      repository.setAccountNumber(detectedAccount)
    }
    repository.setLastSyncTime(System.currentTimeMillis())
  }

  private data class SampleSmsItem(val body: String, val timestamp: Long, val sender: String)
}
