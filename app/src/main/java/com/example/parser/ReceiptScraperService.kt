package com.example.parser

import android.content.Context
import com.example.model.ScrapedReceiptData
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import com.example.network.DinarBackendClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject

/**s
 * Sends trusted bank receipt links to the authenticated backend, which calls Links.et
 * without exposing provider credentials in the Android application.
 */
class ReceiptScraperService(
  @Suppress("UNUSED_PARAMETER") context: Context? = null
) {

  companion object {
    private val TRUSTED_HOSTS = listOf(
      "cbe.com.et",
      "ethiotelecom.et",
      "telebirr.com",
      "awashbank.com"
    )
  }

  // ---------------------------------------------------------------------------------------------

  suspend fun verifyAndScrape(
    receiptUrl: String,
    recipientName: String? = null,
    type: TransactionType = TransactionType.DEBIT,
    senderName: String? = null
  ): ScrapedReceiptData = withContext(Dispatchers.IO) {
    val parsedUrl = receiptUrl.toHttpUrlOrNull()

    var refCode = extractRef(receiptUrl, parsedUrl)
    var reason = ""
    var counterparty = recipientName ?: "Bank Direct"
    var sender = senderName ?: "Unknown"
    var amount: Double? = null
    var date: String? = null
    var status: String? = null
    var verified = false
    var method = "unverified"

    // Enforce strict host validation for trusted receipt domains
    val isTrustedHost = parsedUrl != null && TRUSTED_HOSTS.any { trusted ->
      parsedUrl.host.equals(trusted, ignoreCase = true) || parsedUrl.host.endsWith(".$trusted", ignoreCase = true)
    }

    if (parsedUrl != null && parsedUrl.isHttps && isTrustedHost) {
      try {
        val data = DinarBackendClient.post(
          "/v1/receipt/verify",
          JSONObject().put("url", receiptUrl)
        )

        data.stringValue("referenceId")?.let { refCode = it }
        data.stringValue("narrativeReason")?.let { reason = it }
        data.stringValue("senderFullName")?.let { sender = it }
        data.stringValue("receiverFullName")?.let { counterparty = it }
        amount = if (data.isNull("amount")) null else data.optDouble("amount")
          .takeIf(Double::isFinite)
        date = data.stringValue("transactionDate")
        status = data.stringValue("status")
        verified = data.optBoolean("isVerified", false)
        method = data.stringValue("verificationMethod")
          ?: if (verified) "links_et_api" else "links_et_unverified"
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        method = "links_et_error"
      }
    }

    // The host check is informational only. It never makes a receipt "verified".
    if (!verified && method == "unverified" && parsedUrl != null && isTrustedHost(parsedUrl.host)) {
      method = "domain-only"
    }

    // Fallbacks for the reason when the API gave none
    if (reason.isBlank()) {
      reason = parsedUrl?.firstParam("reason", "purpose", "narrative", "remark", "desc").orEmpty()
    }
    if (reason.isBlank()) {
      reason = when {
        counterparty.isNotBlank() && counterparty != "Bank Direct" -> inferReasonFromRecipient(counterparty)
        receiptUrl.contains("BranchReceipt") -> "CBE Branch Deposit / Clearance"
        receiptUrl.contains("mbreciept") -> "CBE Mobile Banking Transfer"
        else -> "Bank Digital Settlement"
      }
    }

    ScrapedReceiptData(
      receiptUrl = receiptUrl,
      referenceId = refCode,
      isVerified = verified,
      narrativeReason = reason,
      counterpartyDetails = counterparty,
      senderFullName = sender,
      receiverFullName = counterparty,
      amount = amount,
      transactionDate = date,
      status = status,
      verificationMethod = method
    )
  }

  fun determineCategoryFromScrape(scrapedData: ScrapedReceiptData, type: TransactionType): TransactionCategory {
    return TransactionCategory.inferCategory(
      text = scrapedData.narrativeReason,
      recipient = scrapedData.counterpartyDetails,
      type = type,
      receiptReason = scrapedData.narrativeReason
    )
  }

  // ------------------------------------------------------------------ helpers

  private fun JSONObject.stringValue(key: String): String? =
    optString(key).trim().takeIf { it.isNotEmpty() && it != "null" }

  private fun isTrustedHost(host: String): Boolean =
    TRUSTED_HOSTS.any { host == it || host.endsWith(".$it") }

  private fun HttpUrl.firstParam(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { queryParameter(it)?.takeIf(String::isNotBlank) }

  private fun extractRef(url: String, parsed: HttpUrl?): String {
    parsed?.firstParam("id", "ref", "reference")?.let { return cleanRef(it) }

    Regex("BranchReceipt/([A-Za-z0-9]+)").find(url)?.let { return it.groupValues[1] }
    Regex("mbreciept\\.cbe\\.com\\.et/([A-Za-z0-9_-]+)").find(url)?.let { return it.groupValues[1] }
    // telebirr: .../receipt/<id>
    Regex("/receipt/([A-Za-z0-9]+)").find(url)?.let { return it.groupValues[1] }

    return "REF-" + (url.hashCode().toLong() and 0xFFFFFFFFL).toString().take(8)
  }

  private fun cleanRef(raw: String): String =
    Regex("[A-Za-z0-9_-]{6,}").find(raw)?.value ?: raw.trim()

  /** Handles "100 Birr", "1,250.50 Birr", "100", 100.0 */
  private fun parseAmount(raw: String): Double? =
    Regex("[0-9][0-9,]*\\.?[0-9]*").find(raw)?.value?.replace(",", "")?.toDoubleOrNull()

  private fun inferReasonFromRecipient(recipient: String): String {
    val lower = recipient.lowercase()
    return when {
      lower.contains("selima") -> "Dinner & Food Payment (Selima)"
      lower.contains("addis alemu") -> "Family & Living Allowance (Addis Alemu)"
      lower.contains("cafe") || lower.contains("restaurant") -> "Dining & Refreshments"
      lower.contains("market") || lower.contains("supermarket") -> "Groceries & Household"
      lower.contains("telecom") -> "Ethio Telecom Mobile & Data Topup"
      else -> "Peer-to-Peer Transfer to $recipient"
    }
  }
}