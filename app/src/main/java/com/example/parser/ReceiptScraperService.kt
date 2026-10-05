package com.example.parser

import android.content.Context
import com.example.model.ScrapedReceiptData
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.IOException
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.X509TrustManager

/**
 * Opens a bank receipt URL, downloads the receipt (HTML or PDF), parses the fields and
 * decides whether the receipt is genuine.
 *
 * Gradle deps needed:
 *   implementation("org.jsoup:jsoup:1.17.2")
 *   implementation("com.tom-roush:pdfbox-android:2.0.27.0")
 *   implementation("com.squareup.okhttp3:okhttp:4.12.0")
 */
class ReceiptScraperService(
  context: Context? = null,
  /** CBE's apps.cbe.com.et:100 often has a broken cert chain. When true, we retry with a
   *  lenient TLS client, but ONLY for hosts in TRUSTED_HOSTS. */
  private val allowLenientTlsForBankHosts: Boolean = true
) {

  init {
    context?.let {
      try {
        PDFBoxResourceLoader.init(it.applicationContext)
      } catch (_: Exception) {
      }
    }
  }

  companion object {
    private val TRUSTED_HOSTS = listOf(
      "cbe.com.et",
      "ethiotelecom.et",
      "telebirr.com",
      "awashbank.com"
    )
    private const val MAX_BYTES = 5L * 1024 * 1024
    private const val USER_AGENT =
      "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"

    private val REF_LABELS = listOf(
      "Reference No. (VAT Invoice No)", "Reference No", "Transaction Ref", "FT Number",
      "Txn ID", "Transaction ID", "Transaction number", "Invoice No", "Reference"
    )
    private val REASON_LABELS = listOf(
      "Reason / Type of service", "Payment Reason", "Reason", "Purpose", "Narrative",
      "Remarks", "Remark", "Description", "Payment For", "Narration"
    )
    private val RECEIVER_LABELS = listOf(
      "Beneficiary Name", "Credited Party name", "Recipient Name", "Receiver Name",
      "Beneficiary", "Credited To", "Receiver", "To Account"
    )
    private val PAYER_LABELS = listOf(
      "Sender Name", "Payer Name", "Debited From", "Payer", "Sender", "From Account"
    )
    private val AMOUNT_LABELS = listOf(
      "Transferred Amount", "Settled Amount", "Transaction Amount", "Amount"
    )
    private val DATE_LABELS = listOf(
      "Payment Date & Time", "Transaction Date", "Payment Date", "Date"
    )
    private val STATUS_LABELS = listOf("Transaction Status", "Status")
  }

  private val strictClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

  private val lenientClient: OkHttpClient by lazy {
    val trustAll = object : X509TrustManager {
      override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
      override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
      override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }
    val ctx = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustAll), SecureRandom()) }
    strictClient.newBuilder()
      .sslSocketFactory(ctx.socketFactory, trustAll)
      .hostnameVerifier { host, _ -> isTrustedHost(host) } // never lenient for other hosts
      .build()
  }

  // ---------------------------------------------------------------------------------------------

  suspend fun verifyAndScrape(
    receiptUrl: String,
    recipientName: String? = null,
    type: TransactionType = TransactionType.DEBIT,
    senderName: String? = null
  ): ScrapedReceiptData = withContext(Dispatchers.IO) {
    val parsedUrl = receiptUrl.toHttpUrlOrNull()
    val urlTrusted = parsedUrl != null && isTrustedHost(parsedUrl.host)

    var refCode = extractRef(receiptUrl, parsedUrl)
    var reason = ""
    var counterparty = recipientName ?: "Bank Direct"
    var sender = senderName ?: "Unknown"
    var amount: Double? = null
    var date: String? = null
    var status: String? = null
    var verified = false
    var method = "unverified"

    val fetched = if (urlTrusted) fetchWithRetry(parsedUrl!!) else null

    if (fetched != null) {
      val doc = parseReceipt(fetched)
      if (doc != null) {
        doc.find(REF_LABELS)?.let { refCode = cleanRef(it) }
        doc.find(REASON_LABELS)?.let { reason = it }
        doc.find(RECEIVER_LABELS)?.let { counterparty = it }
        doc.find(PAYER_LABELS)?.let { sender = it }
        amount = doc.find(AMOUNT_LABELS)?.let(::parseAmount)
        date = doc.find(DATE_LABELS)
        status = doc.find(STATUS_LABELS)

        val looksLikeReceipt = amount != null || doc.find(RECEIVER_LABELS) != null ||
          doc.find(REF_LABELS) != null
        val failed = status?.lowercase()?.let {
          it.contains("fail") || it.contains("reject") || it.contains("revers")
        } == true

        // Verified only if the content itself is a real receipt, served from a trusted host
        // (including after redirects), and not marked failed.
        verified = looksLikeReceipt && !failed && isTrustedHost(fetched.finalHost)
        method = if (verified) "content" else "unverified"
      }
    }

    // Fallback: server unreachable (foreign IP blocks, geo-fence, SPA page) -> trust the domain only.
    if (!verified && fetched == null && urlTrusted) {
      verified = true
      method = "domain-only"
    }

    // Query-string fallbacks
    if (reason.isBlank()) reason = parsedUrl?.firstParam("reason", "purpose", "narrative", "remark", "desc").orEmpty()

    if (reason.isBlank()) {
      reason = when {
        counterparty.isNotBlank() && counterparty != "Bank Direct" -> inferReasonFromRecipient(counterparty)
        receiptUrl.contains("BranchReceipt") -> "CBE Branch Deposit / Clearance"
        receiptUrl.contains("mbreciept") -> "CBE Mobile Banking Transfer"
        else -> "Verified Bank Digital Settlement"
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

  // ------------------------------------------------------------------ networking

  private class Fetched(val bytes: ByteArray, val contentType: String, val finalHost: String)

  private fun fetchWithRetry(url: HttpUrl): Fetched? {
    repeat(2) { attempt ->
      try {
        return fetch(strictClient, url)
      } catch (e: SSLException) {
        if (!allowLenientTlsForBankHosts) return null
        return try { fetch(lenientClient, url) } catch (_: Exception) { null }
      } catch (_: IOException) {
        if (attempt == 1) return null
      }
    }
    return null
  }

  private fun fetch(client: OkHttpClient, url: HttpUrl): Fetched? {
    val request = Request.Builder()
      .url(url)
      .header("User-Agent", USER_AGENT)
      .header("Accept", "text/html,application/pdf,application/xhtml+xml;q=0.9,*/*;q=0.8")
      .build()

    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return null
      val body = response.body ?: return null
      val declared = body.contentLength()
      if (declared > MAX_BYTES) return null
      val source = body.source()
      source.request(MAX_BYTES + 1)
      if (source.buffer.size > MAX_BYTES) return null
      return Fetched(
        bytes = source.readByteArray(),
        contentType = response.header("Content-Type").orEmpty().lowercase(),
        finalHost = response.request.url.host
      )
    }
  }

  // ------------------------------------------------------------------ parsing

  /** Normalised view of a receipt: label->value pairs plus ordered text lines. */
  private class ReceiptDoc(val pairs: Map<String, String>, val lines: List<String>) {

    fun find(labels: List<String>): String? {
      // 1. exact label from structured pairs (table rows / dt-dd)
      for (label in labels) {
        pairs[norm(label)]?.takeIf { it.isNotBlank() }?.let { return it }
      }
      // 2. "Label: value" or "Label value" on one line, or value on the next line
      for (label in labels) {
        val l = label.lowercase()
        for ((i, line) in lines.withIndex()) {
          if (!line.lowercase().startsWith(l)) continue
          val rest = line.substring(label.length).trimStart(':', '-', ' ', '\t', '|').trim()
          if (rest.isNotBlank()) return rest.take(80)
          lines.getOrNull(i + 1)?.takeIf { it.isNotBlank() }?.let { return it.take(80) }
        }
      }
      return null
    }
  }

  private fun parseReceipt(f: Fetched): ReceiptDoc? {
    val isPdf = f.contentType.contains("pdf") ||
      (f.bytes.size > 4 && String(f.bytes, 0, 4, Charsets.ISO_8859_1) == "%PDF")
    return if (isPdf) parsePdf(f.bytes) else parseHtml(String(f.bytes, Charsets.UTF_8))
  }

  private fun parsePdf(bytes: ByteArray): ReceiptDoc? = try {
    val text = PDDocument.load(bytes).use { pdf ->
      PDFTextStripper().apply { sortByPosition = true }.getText(pdf)
    }
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    ReceiptDoc(emptyMap(), lines)
  } catch (_: Exception) {
    null
  }

  private fun parseHtml(html: String): ReceiptDoc? = try {
    val d = Jsoup.parse(html)
    val pairs = linkedMapOf<String, String>()

    // table rows: [label, value, label, value ...]
    d.select("tr").forEach { tr ->
      val cells = tr.children().map { it.text().trim() }.filter { it.isNotEmpty() }
      var i = 0
      while (i + 1 < cells.size) {
        pairs.putIfAbsent(norm(cells[i].trimEnd(':')), cells[i + 1])
        i += 2
      }
    }
    // definition lists
    d.select("dt").forEach { dt ->
      dt.nextElementSibling()?.takeIf { it.tagName() == "dd" }?.let {
        pairs.putIfAbsent(norm(dt.text().trimEnd(':')), it.text().trim())
      }
    }
    // leaf elements as ordered lines (handles label/value in neighbouring spans/divs)
    val lines = d.select("p, div, span, td, th, li, label, h1, h2, h3, h4")
      .filter { it.children().isEmpty() }
      .map { it.text().trim() }
      .filter { it.isNotEmpty() }

    if (pairs.isEmpty() && lines.isEmpty()) null else ReceiptDoc(pairs, lines)
  } catch (_: Exception) {
    null
  }

  // ------------------------------------------------------------------ helpers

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

    return "REF-" + Math.abs(url.hashCode()).toString().take(8)
  }

  private fun cleanRef(raw: String): String =
    Regex("[A-Za-z0-9_-]{6,}").find(raw)?.value ?: raw.trim()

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

private fun norm(s: String): String = s.lowercase().replace(Regex("[^a-z0-9]"), "")