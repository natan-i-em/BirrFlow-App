package com.example.parser

import com.example.data.TransactionEntity
import com.example.model.EthiopianBank
import com.example.model.TransactionCategory
import com.example.model.TransactionType
import java.util.Locale
import java.util.regex.Pattern

/**
 * Parses Ethiopian bank / wallet SMS into [TransactionEntity].
 *
 * Supported: CBE, Telebirr (127), Awash, Enat, NIB (+ BOA / M-PESA / generic fallback).
 *
 * REQUIRES: EthiopianBank.ENAT and EthiopianBank.NIB entries in your enum.
 */
object EthiopianSmsParser {

  // ---------- Shared building blocks ----------
  private val URL_REGEX = Pattern.compile("""https?://[\w\.-]+(:\d+)?(/[\w\.&=-]*)*(\?[\w\.&=-]*)?""")
  private val WS = Regex("\\s+")
  private const val AMT = """([\d,]+(?:\.\d+)?)"""

  private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

  private fun String.toAmount(): Double? = replace(",", "").trimEnd('.').toDoubleOrNull()

  private val GREETING = rx(
    """Dear\s+(?:(?:Mr|Mrs|Ms)\.?\s+)?([A-Za-z][A-Za-z ]*?)(?:\s+A debit|\s+You have|\s+your Account|,|\.)"""
  )

  // Balance wording differs per bank:
  //  "Current Balance is ETB 7304.74" | "balance now is ETB 1390.57" | "balance is now ETB 1,060.57"
  //  "Current Balance 8227.70" | "E-Money Account balance is ETB 200.14" | "balance is 4,702.57 ETB"
  private val BALANCE = rx("""(?:balance|\bbal\b)\s*(?:now\s+)?(?:is\s+)?(?:now\s+)?:?\s*(?:ETB\s*)?$AMT""")

  private val OTP_OR_PROMO = rx("""verification code|one[- ]time|\botp\s*(?:is|code|:)""")
  private val ENAT_WORD = Regex("""\benat\b""")

  // ---------- CBE regexes ----------
  private val CBE_CREDIT_AMOUNT = rx("""(?:received|credited with|credited)\s*(?:ETB\s*)?$AMT""")
  // "from account 1**7527 (Biruk H/gebireal W/tsadik)"
  private val CBE_FROM_SENDER = rx("""from\s+(?:account\s+)?([\d*]+)\s*(?:\(([^)]+)\))?""")
  private val CBE_TO_MY_ACCOUNT = rx("""to\s+(?:your\s+)?account\s+([\d*]+)""")
  private val CBE_ANY_ACCOUNT = rx("""account\s+([\d*]+)""")
  // "Account 1****2219 has been debited for A.A. WATER SEWARAGE AUTHORIT with ETB 396.15"
  private val CBE_MERCHANT_DEBIT = rx(
    """(?:account\s+([\d*]+)\s+)?has been debited for\s+(.+?)\s+with\s+(?:ETB\s*)?$AMT"""
  )
  private val CBE_DEBIT_AMOUNT = rx("""(?:transferred|debit transaction of|debited with|debited|paid)\s*(?:ETB\s*)?$AMT""")
  private val CBE_FROM_ACCOUNT = rx("""(?:from\s+(?:account\s+)?|on\s+your\s+account\s+|account\s+)([\d*]+)""")
  private val CBE_TO_ACCOUNT = rx("""to\s+(?:account\s+)?([\d*]+)\s*(?:\(([^)]+)\))?""")
  private val CBE_SERVICE_CHARGE = rx("""Service charge of\s*(?:ETB\s*)?$AMT""")
  private val CBE_VAT = rx("""VAT\s*\(\d+%\)\s*of\s*(?:ETB\s*)?$AMT""")
  private val CBE_DISASTER = rx("""Disaster Recovery\s*\(\d+%\)\s*of\s*(?:ETB\s*)?$AMT""")
  private val CBE_TOTAL = rx("""total of\s*(?:ETB\s*)?$AMT""")

  // ---------- Telebirr regexes ----------
  private val TB_DEBIT_WORDS = listOf("you have transferred", "you have paid", "you have withdrawn", "you have sent")
  private val TB_AMOUNT = rx("""(?:received|transferred|paid|withdrawn|sent)\s*(?:ETB\s*)?$AMT""")
  private val TB_FEE = rx("""service fee is\s*(?:ETB\s*)?$AMT""")
  private val TB_VAT = rx("""VAT on the service fee is\s*(?:ETB\s*)?$AMT""")
  private val TB_REF = rx("""transaction number\s+(?:is\s+)?([A-Za-z0-9]+)""")
  // "...from Commercial Bank of Ethiopia to your telebirr Account ..."
  private val TB_FROM_BANK = rx("""from\s+(.+?)\s+to your telebirr""")
  // "from WORKNEH BEYENE(2519****9546)"  /  "to Darik Telahun (2519****9044)"
  private val TB_PERSON = rx("""\b(?:from|to)\s+([A-Za-z][A-Za-z .'\-]*?)\s*\(([\d*+]+)\)""")
  // "for package Daily unlimited Internet purchase made for 931418513"
  private val TB_PURCHASE = rx("""for\s+(?:package\s+)?(.+?)\s+purchase made for\s+(\d+)""")

  // ---------- Awash regexes ----------
  private val AWASH_CREDIT_WITH = rx("""credited with\s*(?:ETB\s*)?$AMT""")
  private val AWASH_CREDIT_TO = rx("""ETB\s*$AMT\s+has been credited""")
  private val AWASH_CREDIT_BY = rx("""\bby\s+(.+?)\s+via\s+(?:IPS\s+)?(.+?)\.(?:\s|$)""")
  private val AWASH_CREDIT_FROM = rx("""\bfrom\s+(.+?)\s+on\s*:""")
  private val AWASH_AMT_SENT = rx("""(?:transferred(?:\s+to\s+other\s+bank)?|sent)\s*(?:ETB\s*)?$AMT""")
  private val AWASH_AMT_PAYMENT = rx("""payment of\s*$AMT\s*(?:ETB)?""")
  private val AWASH_AMT_AIRTIME = rx("""airtime worth\s*(?:ETB\s*)?$AMT""")
  private val AWASH_AMT_DEBITED = rx("""debited with\s*(?:ETB\s*)?-?\s*$AMT""")
  // "To 1000668638604 (NAME) In Commercial Bank of Ethiopia VAT: 0.32"
  private val AWASH_TO_A = rx("""\bTo\s+(\d[\dxX*]*)\s*\(([^)]+)\)""")
  private val AWASH_IN_BANK = rx("""\bIn\s+(?:bank\s+)?(.+?)(?=\s+VAT|\s+by\b|\.)""")
  // "To (01320936802400) - NAME by Transaction ID: ..."
  private val AWASH_TO_B = rx("""\bTo\s+\((\d[\dxX*]*)\)\s*-\s*(.+?)\s+(?:by|charge)\b""")
  // "payment of 1,330 ETB to NAME In bank Telebirr by Reason Fee has been successful"
  private val AWASH_TO_C = rx("""ETB\s+to\s+(.+?)\s+In bank\s+(.+?)\s+by Reason\s+(.+?)\s+has been""")
  private val AWASH_VAT = rx("""\bVAT\s*[:\-]?\s*$AMT""")
  private val AWASH_CHARGE = rx("""\bcharge\s*[:\-]?\s*$AMT""")
  private val AWASH_TXN_ID = rx("""(?:Txn|Transaction)\s*ID:?\s*(\d+)""")
  private val AWASH_ACCOUNT = rx("""account\s+([\dxX*]{6,})""")
  private val AWASH_PHONE = rx("""\bfor\s+(\d{9,13})""")

  // ---------- Enat regexes ----------
  private val ENAT_ACCOUNT = rx("""account\s+([\d*xX]+)""")
  private val ENAT_CREDIT = rx("""credited with\s*(?:ETB\s*)?$AMT""")
  private val ENAT_VIA = rx("""through\s+(.+?)\.""")
  private val ENAT_RECHARGE = rx("""recharge of amount\s*(?:ETB\s*)?$AMT""")
  private val ENAT_NUMBER = rx("""number\s+(\d+)""")
  private val ENAT_TRANSFER = rx("""transferred\s*(?:ETB\s*)?$AMT""")
  private val ENAT_FROM_ACC = rx("""from\s+(?:your\s+)?account\s+([\d*xX]+)""")
  private val ENAT_TO_ACC = rx("""\bto\s+account\s+([\d*xX]+)""")
  // "Ref. No is: 072ATAS..." and "Recharge Ref : 5336850"
  private val ENAT_REF = rx("""\bRef\b\.?\s*(?:No\.?\s*)?(?:is)?\s*:?\s*([A-Za-z0-9]{5,})""")

  // ---------- NIB regexes ----------
  // "Credited with ETB 200.00" / "Debited with ETB -110.00"
  private val NIB_AMOUNT = rx("""(?:credited|debited)\s+with\s+(?:ETB\s*)?-?\s*$AMT""")
  private val NIB_REF = rx("""\bRef:?\s*([A-Za-z0-9]+)""")
  private val NIB_ACCOUNT = rx("""account\s+([\d*xX]+)""")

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

  // ---------- Entry point ----------
  fun parse(
    rawMessage: String,
    senderAddress: String = "",
    timestamp: Long = System.currentTimeMillis()
  ): TransactionEntity? {
    // SMS often contain double spaces / line breaks
    val clean = rawMessage.replace(WS, " ").trim()
    if (clean.isBlank()) return null

    val bank = detectBank(senderAddress, clean) ?: return null

    return when (bank) {
      EthiopianBank.CBE -> parseCbeSms(clean, timestamp)
      EthiopianBank.TELEBIRR -> parseTelebirrSms(clean, timestamp)
      EthiopianBank.AWASH -> parseAwashSms(clean, timestamp)
      EthiopianBank.ENAT -> parseEnatSms(clean, timestamp)
      EthiopianBank.NIB -> parseNibSms(clean, timestamp)
      EthiopianBank.BOA -> parseBoaSms(clean, timestamp)
      EthiopianBank.MPESA -> parseMpesaSms(clean, timestamp)
      else -> null
    } ?: parseGenericBankSms(clean, bank, timestamp)
  }

  /**
   * Sender ID first (most reliable), then the bank's signature text in the body.
   * Body order matters: Awash / Telebirr texts mention "Commercial Bank of Ethiopia" and
   * "Telebirr" as counterparties, so each bank is matched on its OWN sign-off wording.
   */
  private fun detectBank(address: String, message: String): EthiopianBank? {
    val addr = address.trim().lowercase()
    val lower = message.lowercase()

    when {
      addr == "127" || addr.contains("telebirr") -> return EthiopianBank.TELEBIRR
      addr.contains("awash") || addr == "8980" -> return EthiopianBank.AWASH
      addr == "9698" || addr == "nib" || addr.contains("nibbank") -> return EthiopianBank.NIB
      addr.contains("enat") -> return EthiopianBank.ENAT
      addr == "889" || addr.contains("cbe") || addr.contains("combank") || addr.contains("commercialbank") -> return EthiopianBank.CBE
    }

    return when {
      lower.contains("awash") -> EthiopianBank.AWASH
      lower.contains("banking with nib") || lower.contains("nibbanksc") -> EthiopianBank.NIB
      ENAT_WORD.containsMatchIn(lower) -> EthiopianBank.ENAT
      lower.contains("using telebirr") || lower.contains("e-money account") ||
              lower.contains("ethiotelecom.et") -> EthiopianBank.TELEBIRR
      lower.contains("banking with cbe") || lower.contains("cbe.com.et") || lower.contains("cbe") -> EthiopianBank.CBE
      else -> EthiopianBank.matchesSender(address) ?: EthiopianBank.matchesSender(message)
    }
  }

  // ---------- Shared entity builder ----------
  private fun buildTransaction(
    bank: EthiopianBank,
    message: String,
    timestamp: Long,
    isCredit: Boolean,
    amount: Double,
    accountNumber: String,
    counterparty: String?,
    fallbackCounterparty: String,
    reason: String,
    counterpartyAccount: String? = null,
    ownerName: String? = null,
    serviceFee: Double = 0.0,
    vatFee: Double = 0.0,
    disasterFee: Double = 0.0,
    totalDeduction: Double? = null,
    balance: Double = 0.0,
    receiptUrl: String? = null,
    receiptRef: String? = null
  ): TransactionEntity? {
    if (amount <= 0.0) return null
    val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT
    val party = counterparty?.trim()?.takeIf { it.length >= 2 } ?: fallbackCounterparty
    val total = totalDeduction ?: if (isCredit) amount else (amount + serviceFee + vatFee + disasterFee)
    val lowerMsg = message.lowercase(Locale.US)
    val lowerReason = reason.lowercase(Locale.US)
    val isSelfTransfer = lowerMsg.contains("own account") || lowerMsg.contains("moving money") || lowerMsg.contains("self transfer") || lowerMsg.contains("between accounts") || lowerMsg.contains("cbe to telebirr") || lowerMsg.contains("telebirr to cbe") || lowerReason.contains("own account") || lowerReason.contains("self transfer")
    val category = when {
      isSelfTransfer -> TransactionCategory.SAVING
      isCredit -> TransactionCategory.SALARY
      else -> TransactionCategory.inferCategory(message, party, type, reason)
    }

    return TransactionEntity(
      date = timestamp,
      amount = amount,
      bankProvider = bank.displayName,
      bankId = bank.id,
      bankName = bank.displayName,
      accountNumber = accountNumber,
      recipientAccount = counterpartyAccount,
      recipientName = party,
      senderName = if (isCredit) party else (ownerName ?: ""),
      type = type.name,
      currency = "ETB",
      serviceFee = serviceFee,
      vatFee = vatFee,
      disasterRecoveryFee = disasterFee,
      totalDeduction = total,
      balanceAfter = balance,
      receiptUrl = receiptUrl,
      receiptRef = receiptRef,
      receiptReason = reason,
      isReceiptVerified = receiptUrl != null,
      category = category.name,
      rawSms = message,
      timestamp = timestamp
    )
  }

  // =====================================================================================
  // CBE
  //  1. Cash deposit : "Your Account 1****2219 has been credited with ETB 2900.00..."
  //  2. Transfer in  : "You have received ETB 2,000.00 from account 1**0977 (Name) to your account..."
  //  3. Bill debit   : "Account 1****2219 has been debited for <BILLER> with ETB 396.15..."
  //  4. Transfer out : "You have successfully transferred ETB500.00 from account ... to account ... (Name)"
  //  5. Plain debit  : "A debit transaction of ETB 100.0. has occurred on your account ..." (airtime etc.)
  // =====================================================================================
  private fun parseCbeSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val receiptUrl = extractBankingReceiptUrl(message)
    val refCode = extractRefFromUrlOrText(receiptUrl, message)
    val owner = extractOwnerName(message)
    val balance = extractBalance(message)

    // Incoming money
    if (lower.contains("received") || lower.contains("credited") || (lower.contains("credit") && !lower.contains("debit"))) {
      val amount = CBE_CREDIT_AMOUNT.find(message)?.groupValues?.get(1)?.toAmount() ?: return null

      val fromMatch = CBE_FROM_SENDER.find(message)
      val senderAccount = fromMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
      val senderName = fromMatch?.groupValues?.get(2)?.trim()?.replace(WS, " ")?.takeIf { it.isNotBlank() }

      val myAccount = CBE_TO_MY_ACCOUNT.find(message)?.groupValues?.get(1)
        ?: CBE_ANY_ACCOUNT.find(message)?.groupValues?.get(1)

      return buildTransaction(
        bank = EthiopianBank.CBE, message = message, timestamp = timestamp,
        isCredit = true, amount = amount,
        accountNumber = maskAccount(myAccount),
        counterparty = senderName, fallbackCounterparty = "Cash Deposit",
        counterpartyAccount = senderAccount,
        reason = if (senderName != null) "Transfer from $senderName" else "Cash deposit at CBE branch",
        balance = balance, receiptUrl = receiptUrl, receiptRef = refCode
      )
    }

    // Bill / merchant debit
    val merchantMatch = CBE_MERCHANT_DEBIT.find(message)
    if (merchantMatch != null) {
      val myAccount = merchantMatch.groupValues[1].takeIf { it.isNotBlank() }
        ?: CBE_ANY_ACCOUNT.find(message)?.groupValues?.get(1)
      val merchant = normalizeBiller(merchantMatch.groupValues[2].trim())
      val amount = merchantMatch.groupValues[3].toAmount() ?: return null

      return buildTransaction(
        bank = EthiopianBank.CBE, message = message, timestamp = timestamp,
        isCredit = false, amount = amount,
        accountNumber = maskAccount(myAccount),
        counterparty = merchant, fallbackCounterparty = "CBE Bill Payment",
        reason = "Bill payment: $merchant",
        ownerName = owner, balance = balance, receiptUrl = receiptUrl, receiptRef = refCode
      )
    }

    // Transfer out / plain debit
    if (lower.contains("transferred") || lower.contains("debited") || lower.contains("debit transaction") ||
      lower.contains("a debit") || lower.contains("paid")
    ) {
      val serviceCharge = CBE_SERVICE_CHARGE.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
      val vatFee = CBE_VAT.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
      val disasterFee = CBE_DISASTER.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
      val declaredTotal = CBE_TOTAL.find(message)?.groupValues?.get(1)?.toAmount()

      val amount = CBE_DEBIT_AMOUNT.find(message)?.groupValues?.get(1)?.toAmount()?.takeIf { it > 0.0 }
        ?: declaredTotal
        ?: return null

      val fromAccount = CBE_FROM_ACCOUNT.find(message)?.groupValues?.get(1)
      val toMatch = CBE_TO_ACCOUNT.find(message)
      val toAccount = toMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
      val recipientName = toMatch?.groupValues?.get(2)?.trim()?.replace(WS, " ")?.takeIf { it.isNotBlank() }

      // No "to account" part => airtime / service payment (no beneficiary in the SMS)
      val isServicePayment = toAccount == null && recipientName == null

      return buildTransaction(
        bank = EthiopianBank.CBE, message = message, timestamp = timestamp,
        isCredit = false, amount = amount,
        accountNumber = maskAccount(fromAccount),
        counterparty = recipientName,
        fallbackCounterparty = if (isServicePayment) "Airtime / Service Payment" else "Account ${toAccount ?: ""}".trim(),
        counterpartyAccount = toAccount,
        reason = when {
          recipientName != null -> "Transfer to $recipientName"
          isServicePayment -> "CBE debit (airtime / service payment)"
          else -> "Transfer to account $toAccount"
        },
        ownerName = owner,
        serviceFee = serviceCharge, vatFee = vatFee, disasterFee = disasterFee,
        totalDeduction = declaredTotal,
        balance = balance, receiptUrl = receiptUrl, receiptRef = refCode
      )
    }
    return null
  }

  // =====================================================================================
  // TELEBIRR (sender "127")
  //  - received from a bank   : "received ETB 400.00 by transaction number X ... from Commercial Bank of Ethiopia to your telebirr Account ..."
  //  - received from a person : "received ETB 200.00 from NAME(2519****9546) ... Your transaction number is X"
  //  - transfer out           : "transferred ETB 270.00 to NAME (2519****9044) ... service fee is ETB 1.74 and 15% VAT ... is ETB 0.26"
  //  - package / airtime      : "paid ETB 85.00 for package <PKG> purchase made for 931418513 ..."
  // =====================================================================================
  private fun parseTelebirrSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("you have received")
    val isDebit = TB_DEBIT_WORDS.any { lower.contains(it) }
    if (!isCredit && !isDebit) return null

    val amount = TB_AMOUNT.find(message)?.groupValues?.get(1)?.toAmount() ?: return null
    val fee = TB_FEE.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
    val vat = TB_VAT.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
    val ref = TB_REF.find(message)?.groupValues?.get(1)
    val receiptUrl = extractBankingReceiptUrl(message)
    val owner = extractOwnerName(message)

    var party: String? = null
    var partyAccount: String? = null
    val reason: String

    if (isCredit) {
      val bankMatch = TB_FROM_BANK.find(message)
      if (bankMatch != null) {
        party = bankMatch.groupValues[1].trim()
        reason = "Transfer from $party to telebirr"
      } else {
        val person = TB_PERSON.find(message)
        party = person?.groupValues?.get(1)?.trim()
        partyAccount = person?.groupValues?.get(2)
        reason = if (party != null) "Received from $party" else "Telebirr received"
      }
    } else {
      val purchase = TB_PURCHASE.find(message)
      if (purchase != null) {
        val item = purchase.groupValues[1].trim()
        party = "Ethio Telecom - $item"
        partyAccount = purchase.groupValues[2]
        reason = "Telebirr purchase: $item"
      } else {
        val person = TB_PERSON.find(message)
        party = person?.groupValues?.get(1)?.trim()
        partyAccount = person?.groupValues?.get(2)
        reason = if (party != null) "Transfer to $party" else "Telebirr payment"
      }
    }

    return buildTransaction(
      bank = EthiopianBank.TELEBIRR, message = message, timestamp = timestamp,
      isCredit = isCredit, amount = amount,
      accountNumber = "Wallet",
      counterparty = party,
      fallbackCounterparty = if (isCredit) "Telebirr Deposit" else "Telebirr Payment",
      counterpartyAccount = partyAccount,
      reason = reason, ownerName = owner,
      serviceFee = fee, vatFee = vat,
      balance = extractBalance(message), receiptUrl = receiptUrl, receiptRef = ref
    )
  }

  // =====================================================================================
  // AWASH (sender "Awash"/8980)
  //  - credit via IPS   : "Account 01320xxxxx3100 has been Credited with ETB 330.00 on <date> by NAME via IPS <Bank>."
  //  - credit (Awash)   : "ETB 1,000 has been credited to your account from NAME on : <date> with Txn ID: ..."
  //  - other-bank out   : "You have transferred to other bank ETB 345 To 1000668638604 (NAME) In <Bank> VAT: 0.32."
  //  - in-bank out      : "You have sent ETB 50 To (0132...) - NAME by Transaction ID: ... charge- 1.00 VAT- 0.15"
  //  - payment          : "Your payment of 1,330 ETB to NAME In bank Telebirr by Reason Fee has been successful."
  //  - airtime          : "You have bought airtime worth ETB 170.00 for 0972041104."
  // =====================================================================================
  private fun parseAwashSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val receiptUrl = extractBankingReceiptUrl(message)
    val ref = AWASH_TXN_ID.find(message)?.groupValues?.get(1) ?: extractRefFromUrlOrText(receiptUrl, message)
    val account = maskAccount(AWASH_ACCOUNT.find(message)?.groupValues?.get(1))
    val balance = extractBalance(message)

    // ----- Credit -----
    if (lower.contains("credited")) {
      val amount = (AWASH_CREDIT_WITH.find(message) ?: AWASH_CREDIT_TO.find(message))
        ?.groupValues?.get(1)?.toAmount() ?: return null

      val by = AWASH_CREDIT_BY.find(message)
      val from = AWASH_CREDIT_FROM.find(message)
      val sender = by?.groupValues?.get(1)?.trim() ?: from?.groupValues?.get(1)?.trim()
      val viaBank = by?.groupValues?.get(2)?.trim()

      return buildTransaction(
        bank = EthiopianBank.AWASH, message = message, timestamp = timestamp,
        isCredit = true, amount = amount, accountNumber = account,
        counterparty = sender, fallbackCounterparty = "Awash Deposit",
        reason = when {
          sender == null -> "Awash account credit"
          viaBank != null -> "Transfer from $sender via $viaBank"
          else -> "Transfer from $sender"
        },
        balance = balance, receiptUrl = receiptUrl, receiptRef = ref
      )
    }

    // ----- Debit -----
    val amount = listOf(AWASH_AMT_AIRTIME, AWASH_AMT_PAYMENT, AWASH_AMT_SENT, AWASH_AMT_DEBITED)
      .firstNotNullOfOrNull { it.find(message)?.groupValues?.get(1)?.toAmount() }
      ?: return null

    val vat = AWASH_VAT.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0
    val charge = AWASH_CHARGE.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0

    var party: String? = null
    var partyAccount: String? = null
    val reason: String

    val toA = AWASH_TO_A.find(message)
    val toB = AWASH_TO_B.find(message)
    val toC = AWASH_TO_C.find(message)

    when {
      lower.contains("airtime") -> {
        val phone = AWASH_PHONE.find(message)?.groupValues?.get(1)
        party = if (phone != null) "Airtime Top-up ($phone)" else "Airtime Top-up"
        partyAccount = phone
        reason = "Airtime top-up"
      }
      toA != null -> {
        partyAccount = toA.groupValues[1]
        party = toA.groupValues[2].trim()
        val bank = AWASH_IN_BANK.find(message)?.groupValues?.get(1)?.trim()
        reason = if (bank != null) "Transfer to $party ($bank)" else "Transfer to $party"
      }
      toB != null -> {
        partyAccount = toB.groupValues[1]
        party = toB.groupValues[2].trim()
        reason = "Transfer to $party (Awash)"
      }
      toC != null -> {
        party = toC.groupValues[1].trim()
        reason = "Payment to $party via ${toC.groupValues[2].trim()} (${toC.groupValues[3].trim()})"
      }
      else -> reason = "Awash payment"
    }

    return buildTransaction(
      bank = EthiopianBank.AWASH, message = message, timestamp = timestamp,
      isCredit = false, amount = amount, accountNumber = account,
      counterparty = party, fallbackCounterparty = "Awash Payment",
      counterpartyAccount = partyAccount, reason = reason,
      serviceFee = charge, vatFee = vat,
      balance = balance, receiptUrl = receiptUrl, receiptRef = ref
    )
  }

  // =====================================================================================
  // ENAT
  //  - credit   : "Your account 0721**51313001 has been credited with 4,700.00 ETB through other Bank transfer. Your current balance is ..."
  //  - recharge : "Mobile recharge of amount 10.00 ETB is done to a number 972041104, Recharge Ref : 5336850 ..."
  //  - transfer : "you have transferred 170 ETB from your account ... to account 100XXXXXXXX63. Ref. No is: 072ATAS... through ENAT USSD. Current Balance 8227.70."
  // =====================================================================================
  private fun parseEnatSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val owner = extractOwnerName(message)
    val balance = extractBalance(message)
    val ref = ENAT_REF.find(message)?.groupValues?.get(1)

    when {
      lower.contains("credited") -> {
        val amount = ENAT_CREDIT.find(message)?.groupValues?.get(1)?.toAmount() ?: return null
        val account = maskAccount(ENAT_ACCOUNT.find(message)?.groupValues?.get(1))
        val via = ENAT_VIA.find(message)?.groupValues?.get(1)?.trim()
        val sender = via?.replaceFirstChar { it.uppercase() }
        return buildTransaction(
          bank = EthiopianBank.ENAT, message = message, timestamp = timestamp,
          isCredit = true, amount = amount, accountNumber = account,
          counterparty = sender, fallbackCounterparty = "Enat Deposit",
          reason = if (sender != null) "Credit via $sender" else "Enat account credit",
          balance = balance, receiptRef = ref
        )
      }

      lower.contains("mobile recharge") -> {
        val amount = ENAT_RECHARGE.find(message)?.groupValues?.get(1)?.toAmount() ?: return null
        val phone = ENAT_NUMBER.find(message)?.groupValues?.get(1)
        return buildTransaction(
          bank = EthiopianBank.ENAT, message = message, timestamp = timestamp,
          isCredit = false, amount = amount, accountNumber = "",
          counterparty = if (phone != null) "Airtime Top-up ($phone)" else "Airtime Top-up",
          fallbackCounterparty = "Airtime Top-up",
          counterpartyAccount = phone, reason = "Airtime top-up",
          ownerName = owner, balance = balance, receiptRef = ref
        )
      }

      lower.contains("transferred") -> {
        val amount = ENAT_TRANSFER.find(message)?.groupValues?.get(1)?.toAmount() ?: return null
        val from = ENAT_FROM_ACC.find(message)?.groupValues?.get(1)
        val to = ENAT_TO_ACC.find(message)?.groupValues?.get(1)
        return buildTransaction(
          bank = EthiopianBank.ENAT, message = message, timestamp = timestamp,
          isCredit = false, amount = amount, accountNumber = maskAccount(from),
          counterparty = to?.let { "Account $it" }, fallbackCounterparty = "Enat Transfer",
          counterpartyAccount = to,
          reason = if (to != null) "Transfer to account $to" else "Enat transfer",
          ownerName = owner, balance = balance, receiptRef = ref
        )
      }
    }
    return null
  }

  // =====================================================================================
  // NIB
  //  "Your Account ****5137 has been Credited with ETB 200.00 On 24 MAR 2026 Ref: FT260838XNP2. Your Current Balance is ETB 200.00."
  //  "Your Account ****5137 has been Debited with ETB -110.00 On 26 MAR 2026 Ref: FT260856Q6FF. ..."
  // =====================================================================================
  private fun parseNibSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("credited")
    val isDebit = lower.contains("debited")
    if (!isCredit && !isDebit) return null

    val amount = NIB_AMOUNT.find(message)?.groupValues?.get(1)?.toAmount() ?: return null
    val account = maskAccount(NIB_ACCOUNT.find(message)?.groupValues?.get(1))
    val ref = NIB_REF.find(message)?.groupValues?.get(1)

    return buildTransaction(
      bank = EthiopianBank.NIB, message = message, timestamp = timestamp,
      isCredit = isCredit, amount = amount, accountNumber = account,
      counterparty = null,
      fallbackCounterparty = if (isCredit) "NIB Deposit" else "NIB Payment",
      reason = if (isCredit) "NIB account credit" else "NIB account debit",
      ownerName = extractOwnerName(message),
      balance = extractBalance(message), receiptRef = ref
    )
  }

  /** Bank of Abyssinia (BOA) */
  private fun parseBoaSms(message: String, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    val isCredit = lower.contains("credited")

    val amount = rx("""(?:credited with|debited with|debited|transferred)\s*(?:ETB\s*)?$AMT""")
      .find(message)?.groupValues?.get(1)?.toAmount() ?: return null
    val account = rx("""(?:account|a/c)\s*([\d*]+)""").find(message)?.groupValues?.get(1)
    val recipient = rx("""to\s+([A-Za-z ]+?)(?:\.|\s{2}|$)""").find(message)?.groupValues?.get(1)?.trim()

    return buildTransaction(
      bank = EthiopianBank.BOA, message = message, timestamp = timestamp,
      isCredit = isCredit, amount = amount, accountNumber = maskAccount(account),
      counterparty = recipient, fallbackCounterparty = if (isCredit) "BOA Inflow" else "BOA Outflow",
      reason = if (isCredit) "BOA Deposit" else "BOA Payment",
      balance = extractBalance(message), receiptUrl = extractBankingReceiptUrl(message)
    )
  }

  /** M-PESA Safaricom */
  private fun parseMpesaSms(message: String, timestamp: Long): TransactionEntity? {
    val isCredit = message.lowercase().contains("received")
    val amount = rx("""ETB\s*$AMT""").find(message)?.groupValues?.get(1)?.toAmount() ?: return null

    return buildTransaction(
      bank = EthiopianBank.MPESA, message = message, timestamp = timestamp,
      isCredit = isCredit, amount = amount, accountNumber = "Wallet",
      counterparty = null, fallbackCounterparty = if (isCredit) "M-PESA Inflow" else "M-PESA Outflow",
      reason = "M-PESA Mobile Transaction",
      balance = extractBalance(message)
    )
  }

  /** Generic banking SMS fallback */
  private fun parseGenericBankSms(message: String, bank: EthiopianBank, timestamp: Long): TransactionEntity? {
    val lower = message.lowercase()
    if (OTP_OR_PROMO.containsMatchIn(lower)) return null

    val isCredit = lower.contains("credited") || lower.contains("received") || lower.contains("deposit")
    val isDebit = lower.contains("debited") || lower.contains("transferred") || lower.contains("paid") || lower.contains("withdrawn")
    if (!isCredit && !isDebit) return null

    val amount = rx("""(?:ETB\s*|Birr\s*)-?\s*$AMT""").find(message)?.groupValues?.get(1)?.toAmount() ?: return null

    return buildTransaction(
      bank = bank, message = message, timestamp = timestamp,
      isCredit = isCredit && !isDebit, amount = amount,
      accountNumber = bank.sampleAccountNumber,
      counterparty = null,
      fallbackCounterparty = if (isCredit && !isDebit) "${bank.shortName} Inflow" else "${bank.shortName} Payment",
      reason = "${bank.shortName} Transaction",
      balance = extractBalance(message), receiptUrl = extractBankingReceiptUrl(message)
    )
  }

  // ---------- Helpers ----------
  private fun extractBalance(message: String): Double =
    BALANCE.find(message)?.groupValues?.get(1)?.toAmount() ?: 0.0

  private fun extractOwnerName(message: String): String? =
    GREETING.find(message)?.groupValues?.get(1)?.trim()?.replace(WS, " ")
      ?.takeUnless { it.isBlank() || it.equals("customer", ignoreCase = true) }

  /** Uniform "****1234" so "1**2219" and "1****2219" are the same account. */
  private fun maskAccount(raw: String?): String {
    val value = raw ?: return ""
    val digits = value.filter { it.isDigit() }
    return if (digits.length >= 4) "****${digits.takeLast(4)}" else value
  }

  private val NON_RECEIPT_LINKS = listOf(
    "forms.gle", "google.com/forms", "shorturl.at", "bit.ly", "tinyurl", "nibbanksc.com/socialmedia"
  )
  private val RECEIPT_HINTS = listOf(
    "cbe.com.et", "branchreceipt", "mbreciept", "receipt", "reciept", "telebirr", "awashpay",
    "boa", "abyssinia", "dashen", "hibret", "coop", "zemen", "enat", "oromia", "links.et", "verify"
  )

  /** Only returns links that look like receipts (survey / social-media links are ignored). */
  private fun extractBankingReceiptUrl(message: String): String? {
    val matcher = URL_REGEX.matcher(message)
    val candidates = mutableListOf<String>()
    while (matcher.find()) {
      val url = matcher.group().trimEnd('.', ',', ';', ')', '!')
      val lower = url.lowercase()
      if (NON_RECEIPT_LINKS.none { lower.contains(it) }) candidates.add(url)
    }
    return candidates.firstOrNull { url -> RECEIPT_HINTS.any { url.contains(it, ignoreCase = true) } }
  }

  private fun extractRefFromUrlOrText(receiptUrl: String?, message: String): String? {
    if (receiptUrl != null) {
      // https://apps.cbe.com.et:100/BranchReceipt/TT2627441Y7P&04012219
      Regex("BranchReceipt/([A-Za-z0-9]+)", RegexOption.IGNORE_CASE).find(receiptUrl)?.let { return it.groupValues[1] }
      // https://mbreciept.cbe.com.et/v2-hfHCxHaq8K6CNHe0vEjP
      Regex("mbreciept\\.cbe\\.com\\.et/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(receiptUrl)?.let { return it.groupValues[1] }
      // https://transactioninfo.ethiotelecom.et/receipt/DAQ87UP6BE
      Regex("/receipt/([A-Za-z0-9]+)", RegexOption.IGNORE_CASE).find(receiptUrl)?.let { return it.groupValues[1] }
      // https://awashpay.awashbank.com:8225/-2KCHREEAAI-4NWBQ5
      Regex("awashpay\\.awashbank\\.com(?::\\d+)?/-?([A-Za-z0-9]+(?:-[A-Za-z0-9]+)*)", RegexOption.IGNORE_CASE)
        .find(receiptUrl)?.let { return it.groupValues[1] }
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