package com.example.parser

import com.example.data.TransactionEntity
import com.example.model.EthiopianBank
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import java.util.regex.Pattern

object EthiopianSmsParser {

  // ---------- Shared regexes ----------
  private val URL_REGEX = Pattern.compile("https?://[\\w\\.-]+(:\\d+)?(/[\\w\\.&=-]*)*(\\?[\\w\\.&=-]*)?")
  private val WS = Regex("\\s+")

  private const val AMT = "([\\d,]+(?:\\.\\d+)?)"

  // ---------- CBE regexes ----------
  private val CBE_GREETING = Regex(
    "Dear\\s+(?:(?:Mr|Mrs|Ms)\\.?\\s+)?([A-Za-z ]+?)(?:\\s+A debit|\\s+You have|\\s+your Account|,|\\.)",
    RegexOption.IGNORE_CASE
  )
  private val CBE_CREDIT_AMOUNT = Regex(
    "(?:received|credited with|credited)\\s*(?:ETB\\s*)?$AMT",
    RegexOption.IGNORE_CASE
  )
  // "from account 1**7527 (Biruk H/gebireal W/tsadik)"
  private val CBE_FROM_SENDER = Regex(
    "from\\s+(?:account\\s+)?([\\d*]+)\\s*(?:\\(([^)]+)\\))?",
    RegexOption.IGNORE_CASE
  )
  private val CBE_TO_MY_ACCOUNT = Regex("to\\s+(?:your\\s+)?account\\s+([\\d*]+)", RegexOption.IGNORE_CASE)
  private val CBE_ANY_ACCOUNT = Regex("account\\s+([\\d*]+)", RegexOption.IGNORE_CASE)

  // "Account 1****2219 has been debited for A.A. WATER SEWARAGE AUTHORIT with ETB 396.15"
  private val CBE_MERCHANT_DEBIT = Regex(
    "(?:account\\s+([\\d*]+)\\s+)?has been debited for\\s+(.+?)\\s+with\\s+(?:ETB\\s*)?$AMT",
    RegexOption.IGNORE_CASE
  )

  private val CBE_DEBIT_AMOUNT = Regex(
    "(?:transferred|debit transaction of|debited with|debited|paid)\\s*(?:ETB\\s*)?$AMT",
    RegexOption.IGNORE_CASE
  )
  private val CBE_FROM_ACCOUNT = Regex(
    "(?:from\\s+(?:account\\s+)?|on\\s+your\\s+account\\s+|account\\s+)([\\d*]+)",
    RegexOption.IGNORE_CASE
  )
  private val CBE_TO_ACCOUNT = Regex(
    "to\\s+(?:account\\s+)?([\\d*]+)\\s*(?:\\(([^)]+)\\))?",
    RegexOption.IGNORE_CASE
  )
  private val CBE_SERVICE_CHARGE = Regex("Service charge of\\s*(?:ETB\\s*)?$AMT", RegexOption.IGNORE_CASE)
  private val CBE_VAT = Regex("VAT\\s*\\(\\d+%\\)\\s*of\\s*(?:ETB\\s*)?$AMT", RegexOption.IGNORE_CASE)
  private val CBE_DISASTER = Regex("Disaster Recovery\\s*\\(\\d+%\\)\\s*of\\s*(?:ETB\\s*)?$AMT", RegexOption.IGNORE_CASE)
  private val CBE_TOTAL = Regex("total of\\s*(?:ETB\\s*)?$AMT", RegexOption.IGNORE_CASE)

  // Known billers: keyword (lowercase) -> clean display name
  private val KNOWN_BILLERS = mapOf(
    "water" to "Addis Ababa Water & Sewerage Authority",
    "sewar" to "Addis Ababa Water & Sewerage Authority",
    "electric" to "Ethiopian Electric Utility",
    "ethio telecom" to "Ethio Telecom",
    "ethiotelecom" to "Ethio Telecom"
  )

  private fun normalizeBiller(raw: String): String {
    val lower = raw.lowercase()
    return KNOWN_BILLERS.entries.firstOrNull { lower.contains(it.key) }?.value ?: raw
  }

  private fun String.toAmount(): Double? = replace(",", "").trimEnd('.').toDoubleOrNull()

  // ---------- Entry point ----------
  fun parse(
    rawMessage: String,
    senderAddress: String = "",
    timestamp: Long = System.currentTimeMillis()
  ): TransactionEntity? {
    // Normalize whitespace once: SMS often contain double spaces / line breaks
    val clean = rawMessage.replace(WS, " ").trim()
    if (clean.isBlank()) return null

    val bank = EthiopianBank.matchesSender(senderAddress)
      ?: EthiopianBank.matchesSender(clean)
      ?: EthiopianBank.CBE

    return when (bank) {
      EthiopianBank.CBE -> parseCbeSms(clean, timestamp) ?: parseGenericBankSms(clean, bank, timestamp)
      EthiopianBank.TELEBIRR -> parseTelebirrSms(clean, timestamp) ?: parseGenericBankSms(clean, bank, timestamp)
      EthiopianBank.AWASH -> parseAwashSms(clean, timestamp) ?: parseGenericBankSms(clean, bank, timestamp)
      EthiopianBank.BOA -> parseBoaSms(clean, timestamp) ?: parseGenericBankSms(clean, bank, timestamp)
      EthiopianBank.MPESA -> parseMpesaSms(clean, timestamp) ?: parseGenericBankSms(clean, bank, timestamp)
      else -> parseGenericBankSms(clean, bank, timestamp)
    }
  }

  /**
   * Commercial Bank of Ethiopia (CBE). Handles:
   * 1. Received:  "You have received ETB 9,000.00 from account 1**7527 (Name) to your account 1**2219..."
   * 2. Credited:  "your Account 1****2219 has been credited with ETB 5000.00..."
   * 3. Bill/merchant debit: "Account 1****2219 has been debited for A.A. WATER SEWARAGE AUTHORIT with ETB 396.15..."
   * 4. Transfer out: "You have successfully transferred ETB50.00 from account ... to account ... (Name)..."
   * 5. Plain debit: "A debit transaction of ETB 20.0. has occurred on your account ..."
   */
  private fun parseCbeSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()

    val receiptUrl = extractBankingReceiptUrl(message)
    val refCode = extractRefCodeFromUrlOrText(receiptUrl, message)
    val userName = CBE_GREETING.find(message)?.groupValues?.get(1)?.trim()?.replace(WS, " ")
    val balance = extractBalance(message)

    // CASE 1: Incoming money
    if (lower.contains("received") || lower.contains("credited") || (lower.contains("credit") && !lower.contains("debit"))) {
      val amount = CBE_CREDIT_AMOUNT.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0

      val fromMatch = CBE_FROM_SENDER.find(message)
      val senderAccount = fromMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
      val senderName = fromMatch?.groupValues?.get(2)?.trim()?.replace(WS, " ")?.takeIf { it.isNotBlank() }

      val myAccount = CBE_TO_MY_ACCOUNT.find(message)?.groupValues?.get(1)
        ?: CBE_ANY_ACCOUNT.find(message)?.groupValues?.get(1)
        ?: ""

      val displaySender = senderName ?: "CBE Branch Deposit"
      val reason = if (senderName != null) "Transfer from $senderName" else "Bank Account Credit / Deposit"

      return TransactionEntity(
        date = timestamp,
        amount = amount,
        bankProvider = EthiopianBank.CBE.displayName,
        bankId = EthiopianBank.CBE.id,
        bankName = EthiopianBank.CBE.displayName,
        accountNumber = myAccount,
        recipientAccount = senderAccount,
        recipientName = displaySender,
        senderName = displaySender,
        type = "CREDIT",
        currency = "ETB",
        serviceFee = 0.0,
        vatFee = 0.0,
        disasterRecoveryFee = 0.0,
        totalDeduction = amount,
        balanceAfter = balance,
        receiptUrl = receiptUrl,
        receiptRef = refCode,
        receiptReason = reason,
        isReceiptVerified = receiptUrl != null,
        category = TransactionCategory.INCOME.name,
        rawSms = message,
        timestamp = timestamp
      )
    }

    // CASE 2: Bill / merchant debit (e.g. A.A. Water & Sewerage)
    val merchantMatch = CBE_MERCHANT_DEBIT.find(message)
    if (merchantMatch != null) {
      val myAccount = merchantMatch.groupValues[1].takeIf { it.isNotBlank() }
        ?: CBE_ANY_ACCOUNT.find(message)?.groupValues?.get(1)
        ?: ""
      val rawMerchant = merchantMatch.groupValues[2].trim()
      val merchant = normalizeBiller(rawMerchant)
      val amount = merchantMatch.groupValues[3].toAmount() ?: 0.0
      val category = TransactionCategory.inferCategory(message, merchant, TransactionType.DEBIT, "Bill payment for $merchant")

      return TransactionEntity(
        date = timestamp,
        amount = amount,
        bankProvider = EthiopianBank.CBE.displayName,
        bankId = EthiopianBank.CBE.id,
        bankName = EthiopianBank.CBE.displayName,
        accountNumber = myAccount,
        recipientAccount = null,
        recipientName = merchant,
        senderName = userName ?: "",
        type = "DEBIT",
        currency = "ETB",
        serviceFee = 0.0,
        vatFee = 0.0,
        disasterRecoveryFee = 0.0,
        totalDeduction = amount,
        balanceAfter = balance,
        receiptUrl = receiptUrl,
        receiptRef = refCode,
        receiptReason = "Bill payment: $merchant",
        isReceiptVerified = receiptUrl != null,
        category = category.name,
        rawSms = message,
        timestamp = timestamp
      )
    }

    // CASE 3: Transfer out or standard debit
    if (lower.contains("transferred") || lower.contains("debited") || lower.contains("debit transaction") ||
      lower.contains("a debit") || lower.contains("paid")
    ) {
      val amount = CBE_DEBIT_AMOUNT.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
      val fromAccount = CBE_FROM_ACCOUNT.find(message)?.groupValues?.get(1) ?: ""

      val toMatch = CBE_TO_ACCOUNT.find(message)
      val toAccount = toMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
      val recipientName = toMatch?.groupValues?.get(2)?.trim()?.replace(WS, " ")?.takeIf { it.isNotBlank() }

      val serviceCharge = CBE_SERVICE_CHARGE.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
      val vatFee = CBE_VAT.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
      val disasterFee = CBE_DISASTER.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
      val totalDeduction = CBE_TOTAL.find(message)?.groupValues?.get(1)?.toAmount()
        ?: (amount + serviceCharge + vatFee + disasterFee)

      val initialCategory = TransactionCategory.inferCategory(message, recipientName, TransactionType.DEBIT, null)

      return TransactionEntity(
        date = timestamp,
        amount = if (amount > 0.0) amount else totalDeduction,
        bankProvider = EthiopianBank.CBE.displayName,
        bankId = EthiopianBank.CBE.id,
        bankName = EthiopianBank.CBE.displayName,
        accountNumber = fromAccount,
        recipientAccount = toAccount,
        recipientName = recipientName ?: "CBE Digital Payment / Settlement",
        senderName = userName ?: "",
        type = "DEBIT",
        currency = "ETB",
        serviceFee = serviceCharge,
        vatFee = vatFee,
        disasterRecoveryFee = disasterFee,
        totalDeduction = totalDeduction,
        balanceAfter = balance,
        receiptUrl = receiptUrl,
        receiptRef = refCode,
        receiptReason = if (recipientName != null) "Transfer to $recipientName" else "CBE Debit Transaction",
        isReceiptVerified = receiptUrl != null,
        category = initialCategory.name,
        rawSms = message,
        timestamp = timestamp
      )
    }

    return null
  }

  /** Telebirr (Ethio Telecom) */
  private fun parseTelebirrSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("received") || lower.contains("credited")
    val isDebit = lower.contains("transferred") || lower.contains("paid") || lower.contains("debited")

    if (!isCredit && !isDebit) return null

    val amountRegex = Regex("(?:received|transferred|paid)\\s*(?:ETB\\s*)?([\\d,]+\\.?\\d*)", RegexOption.IGNORE_CASE)
    val amount = amountRegex.find(message)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

    val feeRegex = Regex("fee\\s*(?:of\\s*)?(?:ETB\\s*)?([\\d,]+\\.?\\d*)", RegexOption.IGNORE_CASE)
    val fee = feeRegex.find(message)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

    val partyRegex = Regex("(?:to|from)\\s*([\\d\\*\\+]+)?(?:\\s*\\(([^)]+)\\))?", RegexOption.IGNORE_CASE)
    val partyMatch = partyRegex.find(message)
    val partyAcc = partyMatch?.groupValues?.get(1)
    val partyName = partyMatch?.groupValues?.getOrNull(2) ?: partyAcc

    val balance = extractBalance(message)
    val refRegex = Regex("(?:Txn ID|Transaction No|Ref|Txn):?\\s*([A-Za-z0-9]+)", RegexOption.IGNORE_CASE)
    val refCode = refRegex.find(message)?.groupValues?.get(1)

    val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT
    val category = TransactionCategory.inferCategory(message, partyName, type, null)

    return TransactionEntity(
      date = timestamp,
      amount = amount,
      bankProvider = EthiopianBank.TELEBIRR.displayName,
      bankId = EthiopianBank.TELEBIRR.id,
      bankName = EthiopianBank.TELEBIRR.displayName,
      accountNumber = "0911****88",
      recipientAccount = partyAcc,
      recipientName = partyName ?: if (isCredit) "Telebirr Deposit" else "Telebirr Transfer",
      type = type.name,
      currency = "ETB",
      serviceFee = fee,
      vatFee = 0.0,
      disasterRecoveryFee = 0.0,
      totalDeduction = if (isCredit) amount else (amount + fee),
      balanceAfter = balance,
      receiptUrl = null,
      receiptRef = refCode,
      receiptReason = if (isCredit) "Telebirr Received" else "Telebirr Payment",
      isReceiptVerified = false,
      category = category.name,
      rawSms = message,
      timestamp = timestamp
    )
  }

  /** Awash Bank */
  private fun parseAwashSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("credited")

    val amountRegex = Regex("(?:credited with|debited with|transferred)\\s*(?:ETB\\s*)?([\\d,]+\\.?\\d*)", RegexOption.IGNORE_CASE)
    val amount = amountRegex.find(message)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

    val accRegex = Regex("(?:A/C|account)\\s*([\\d\\*]+)", RegexOption.IGNORE_CASE)
    val account = accRegex.find(message)?.groupValues?.get(1) ?: "0132****49"

    val balance = extractBalance(message)
    val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT

    return TransactionEntity(
      date = timestamp,
      amount = amount,
      bankProvider = EthiopianBank.AWASH.displayName,
      bankId = EthiopianBank.AWASH.id,
      bankName = EthiopianBank.AWASH.displayName,
      accountNumber = account,
      recipientAccount = null,
      recipientName = if (isCredit) "Awash Deposit / Salary" else "Awash Outflow",
      type = type.name,
      currency = "ETB",
      serviceFee = 0.0,
      vatFee = 0.0,
      disasterRecoveryFee = 0.0,
      totalDeduction = amount,
      balanceAfter = balance,
      receiptUrl = extractBankingReceiptUrl(message),
      receiptRef = null,
      receiptReason = if (isCredit) "Awash Bank Inflow" else "Awash Payment",
      isReceiptVerified = false,
      category = if (isCredit) TransactionCategory.INCOME.name else TransactionCategory.OTHER.name,
      rawSms = message,
      timestamp = timestamp
    )
  }

  /** Bank of Abyssinia (BOA) */
  private fun parseBoaSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("credited")

    val amountRegex = Regex("(?:credited with|debited with|debited|transferred)\\s*(?:ETB\\s*)?([\\d,]+\\.?\\d*)", RegexOption.IGNORE_CASE)
    val amount = amountRegex.find(message)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

    val accRegex = Regex("(?:account|a/c)\\s*([\\d\\*]+)", RegexOption.IGNORE_CASE)
    val account = accRegex.find(message)?.groupValues?.get(1) ?: "1098****32"

    val toRegex = Regex("(?:to\\s+)([A-Za-z\\s]+)(?:\\.|\\s|$)", RegexOption.IGNORE_CASE)
    val recipient = toRegex.find(message)?.groupValues?.get(1)?.trim()

    val balance = extractBalance(message)
    val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT

    return TransactionEntity(
      date = timestamp,
      amount = amount,
      bankProvider = EthiopianBank.BOA.displayName,
      bankId = EthiopianBank.BOA.id,
      bankName = EthiopianBank.BOA.displayName,
      accountNumber = account,
      recipientAccount = null,
      recipientName = recipient ?: if (isCredit) "BOA Inflow" else "BOA Outflow",
      type = type.name,
      currency = "ETB",
      serviceFee = 0.0,
      vatFee = 0.0,
      disasterRecoveryFee = 0.0,
      totalDeduction = amount,
      balanceAfter = balance,
      receiptUrl = extractBankingReceiptUrl(message),
      receiptRef = null,
      receiptReason = if (isCredit) "BOA Deposit" else "BOA Payment",
      isReceiptVerified = false,
      category = if (isCredit) TransactionCategory.INCOME.name else TransactionCategory.TRANSFER.name,
      rawSms = message,
      timestamp = timestamp
    )
  }

  /** M-PESA Safaricom */
  private fun parseMpesaSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("received")

    val amountRegex = Regex("(?:ETB\\s*)([\\d,]+\\.?\\d*)", RegexOption.IGNORE_CASE)
    val amount = amountRegex.find(message)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0

    val balance = extractBalance(message)
    val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT

    return TransactionEntity(
      date = timestamp,
      amount = amount,
      bankProvider = EthiopianBank.MPESA.displayName,
      bankId = EthiopianBank.MPESA.id,
      bankName = EthiopianBank.MPESA.displayName,
      accountNumber = "0770****12",
      recipientAccount = null,
      recipientName = if (isCredit) "M-PESA Inflow" else "M-PESA Outflow",
      type = type.name,
      currency = "ETB",
      serviceFee = 0.0,
      vatFee = 0.0,
      disasterRecoveryFee = 0.0,
      totalDeduction = amount,
      balanceAfter = balance,
      receiptUrl = null,
      receiptRef = null,
      receiptReason = "M-PESA Mobile Transaction",
      isReceiptVerified = false,
      category = if (isCredit) TransactionCategory.INCOME.name else TransactionCategory.TRANSFER.name,
      rawSms = message,
      timestamp = timestamp
    )
  }

  /** Generic banking SMS fallback */
  private fun parseGenericBankSms(message: String, bank: EthiopianBank, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("credited") || lower.contains("received") || lower.contains("deposit")
    val isDebit = lower.contains("debited") || lower.contains("transferred") || lower.contains("paid") || lower.contains("withdrawn")

    if (!isCredit && !isDebit) return null

    val amountRegex = Regex("(?:ETB\\s*|Birr\\s*)([\\d,]+\\.?\\d*)", RegexOption.IGNORE_CASE)
    val amount = amountRegex.find(message)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
    if (amount <= 0.0) return null

    val balance = extractBalance(message)
    val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT

    return TransactionEntity(
      date = timestamp,
      amount = amount,
      bankProvider = bank.displayName,
      bankId = bank.id,
      bankName = bank.displayName,
      accountNumber = bank.sampleAccountNumber,
      recipientAccount = null,
      recipientName = if (isCredit) "${bank.shortName} Inflow" else "${bank.shortName} Payment",
      type = type.name,
      currency = "ETB",
      serviceFee = 0.0,
      vatFee = 0.0,
      disasterRecoveryFee = 0.0,
      totalDeduction = amount,
      balanceAfter = balance,
      receiptUrl = extractBankingReceiptUrl(message),
      receiptRef = null,
      receiptReason = "${bank.shortName} Transaction",
      isReceiptVerified = false,
      category = if (isCredit) TransactionCategory.INCOME.name else TransactionCategory.OTHER.name,
      rawSms = message,
      timestamp = timestamp
    )
  }

  // ---------- Helpers ----------
  private fun extractBalance(message: String): Double {
    val balanceRegex = Regex(
      "(?:current balance is|balance is|bal:?|current balance)\\s*(?:ETB\\s*)?$AMT",
      RegexOption.IGNORE_CASE
    )
    return balanceRegex.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
  }

  private fun extractBankingReceiptUrl(message: String): String? {
    val matcher = URL_REGEX.matcher(message)
    val candidates = mutableListOf<String>()
    while (matcher.find()) {
      val url = matcher.group()
      val lower = url.lowercase()
      // Skip feedback, survey, and generic short links
      if (!lower.contains("forms.gle") &&
        !lower.contains("google.com/forms") &&
        !lower.contains("shorturl.at") &&
        !lower.contains("bit.ly") &&
        !lower.contains("tinyurl")
      ) {
        candidates.add(url)
      }
    }
    return candidates.find {
      it.contains("cbe.com.et", ignoreCase = true) ||
        it.contains("branchreceipt", ignoreCase = true) ||
        it.contains("mbreciept", ignoreCase = true) ||
        it.contains("receipt", ignoreCase = true) ||
        it.contains("reciept", ignoreCase = true) ||
        it.contains("telebirr", ignoreCase = true)
    } ?: candidates.firstOrNull()
  }

  private fun extractRefCodeFromUrlOrText(receiptUrl: String?, message: String): String? {
    if (receiptUrl != null) {
      // https://apps.cbe.com.et:100/BranchReceipt/FT26269J7LC6&04012219
      Regex("BranchReceipt/([A-Za-z0-9]+)").find(receiptUrl)?.let { return it.groupValues[1] }
      // https://mbreciept.cbe.com.et/v2-hfHCxHaq8K6CNHe0vEjP
      Regex("mbreciept\\.cbe\\.com\\.et/([A-Za-z0-9_-]+)").find(receiptUrl)?.let { return it.groupValues[1] }
    }
    return Regex("(FT[A-Za-z0-9]{8,12})").find(message)?.groupValues?.get(1)
  }

  // ---------- Recurring bill detection (run on saved transactions, not on a single SMS) ----------
  /** Returns recipient names that were paid at roughly monthly intervals (25-35 days apart). */
  fun findRecurringPayees(txs: List<TransactionEntity>): Set<String> =
    txs.filter { it.type == "DEBIT" && !it.recipientName.isNullOrBlank() }
      .groupBy { it.recipientName!! }
      .filter { (_, list) ->
        list.size >= 2 && list.sortedBy { it.timestamp }
          .zipWithNext { a, b -> (b.timestamp - a.timestamp) / 86_400_000L }
          .all { it in 25..35 }
      }.keys
}