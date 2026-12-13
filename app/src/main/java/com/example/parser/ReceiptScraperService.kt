package com.example.parser
import com.example.BuildConfig
import android.content.Context
import com.example.model.ScrapedReceiptData
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Sends a bank receipt link (Telebirr / CBE / any other) to Links.et, reads the parsed
 * receipt data it returns, and maps it into [ScrapedReceiptData].
 *
 * Gradle dep needed:
 *   implementation("com.squareup.okhttp3:okhttp:4.12.0")
 *
 * Usage:
 *   val scraper = ReceiptScraperService(context, apiKey = BuildConfig.LINKS_ET_API_KEY)
 *
 * NOTE: never hardcode the API key in source. Inject it from BuildConfig or, better,
 * call Links.et from your own backend and keep the key there.
 */
class ReceiptScraperService(
  @Suppress("UNUSED_PARAMETER") context: Context? = null,
  private val apiKey: String = BuildConfig.LINKS_ET_API_KEY
){

  companion object {
    private const val VERIFY_URL = "https://links.et/api/verify"
    private const val MAX_RESPONSE_BYTES = 1L * 1024 * 1024

    private val TRUSTED_HOSTS = listOf(
      "cbe.com.et",
      "ethiotelecom.et",
      "telebirr.com",
      "awashbank.com"
    )
  }

  private val client: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()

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

    if (parsedUrl != null && parsedUrl.isHttps && isTrustedHost && apiKey.isNotBlank()) {
      try {
        val payload = JSONObject().put("url", receiptUrl).toString()
        val request = Request.Builder()
          .url(VERIFY_URL)
          .header("x-api-key", apiKey)
          .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
          .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            method = "links_et_http_${response.code}"
            return@use
          }

          val source = response.body?.source()
          source?.request(MAX_RESPONSE_BYTES + 1)
          if (source == null || source.buffer.size > MAX_RESPONSE_BYTES) {
            method = "links_et_bad_body"
            return@use
          }
          val body = source.readUtf8()
          if (body.isBlank()) {
            method = "links_et_empty"
            return@use
          }

          val json = JSONObject(body)

          // Universal JSON extraction across root & nested objects ("data", "result", "receipt", "payload")
          val ref = findJsonString(json, "reference", "receiptNo", "referenceId", "ref", "ft", "txnId", "transactionId", "id")
          if (!ref.isNullOrBlank()) refCode = ref

          val reasonStr = findJsonString(json, "paymentReason", "reason", "narrativeReason", "purpose", "description", "remark", "narrative", "paymentFor", "details")
          if (!reasonStr.isNullOrBlank()) reason = reasonStr

          val senderStr = findJsonString(json, "payerName", "senderName", "senderFullName", "debitedFrom", "sender", "payer", "fromAccount")
          if (!senderStr.isNullOrBlank()) sender = senderStr

          val receiverStr = findJsonString(json, "receiverName", "creditedPartyName", "recipientName", "receiverFullName", "beneficiaryName", "recipient", "receiver", "toAccount")
          if (!receiverStr.isNullOrBlank()) counterparty = receiverStr

          val amountStr = findJsonString(json, "transferredAmount", "settledAmount", "amount", "transactionAmount", "totalAmount")
          if (!amountStr.isNullOrBlank()) {
            parseAmount(amountStr)?.let { amount = it }
          }

          val dateStr = findJsonString(json, "paymentDate", "transactionDate", "date", "paymentTime")
          if (!dateStr.isNullOrBlank()) date = dateStr

          val statusStr = findJsonString(json, "transactionStatus", "status", "state")
          if (!statusStr.isNullOrBlank()) status = statusStr

          val failed = status?.lowercase()?.let { it.contains("fail") || it.contains("reject") || it.contains("revers") } == true
          verified = !ref.isNullOrBlank() && !failed

          if (verified) {
            method = "links_et_api"
          } else {
            method = "links_et_unverified"
          }
        }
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

  /** Returns a trimmed string, or null if the key is missing, JSON null, or blank. */
  private fun JSONObject.str(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key).trim().takeIf { it.isNotEmpty() && it != "null" }
  }

  private fun findJsonString(json: JSONObject, vararg keys: String): String? {
    for (k in keys) {
      json.str(k)?.let { return it }
    }
    val nestedNames = listOf("data", "result", "receipt", "payload", "transaction", "details")
    for (n in nestedNames) {
      val nested = json.optJSONObject(n) ?: continue
      for (k in keys) {
        nested.str(k)?.let { return it }
      }
    }
    return null
  }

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