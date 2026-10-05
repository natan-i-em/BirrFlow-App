package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class TransactionType(val label: String, val sign: String, val color: Color) {
  CREDIT("Inflow", "+", Color(0xFF10B981)),
  DEBIT("Outflow", "-", Color(0xFFEF4444));

  val isCredit: Boolean get() = this == CREDIT
  val isDebit: Boolean get() = this == DEBIT
}

enum class TransactionCategory(
  val displayName: String,
  val icon: ImageVector,
  val color: Color
) {
  INCOME("Salary & Income", Icons.Filled.AttachMoney, Color(0xFF10B981)),
  TRANSFER("Transfers", Icons.AutoMirrored.Filled.CompareArrows, Color(0xFF3B82F6)),
  FOOD_DINING("Food & Dining", Icons.Filled.Fastfood, Color(0xFFF97316)),
  BILLS_UTILITIES("Bills & Utilities", Icons.Filled.Lightbulb, Color(0xFFEAB308)),
  SHOPPING("Shopping & Retail", Icons.Filled.ShoppingBag, Color(0xFF8B5CF6)),
  FEES_TAXES("Bank Fees & Taxes", Icons.Filled.Receipt, Color(0xFFEC4899)),
  BUSINESS("Business & Trade", Icons.Filled.Work, Color(0xFF06B6D4)),
  HEALTH_CARE("Healthcare & Med", Icons.Filled.LocalHospital, Color(0xFF14B8A6)),
  OTHER("General / Other", Icons.Filled.AccountBalance, Color(0xFF64748B));

  companion object {
    fun fromName(name: String?): TransactionCategory {
      if (name == null) return OTHER
      return entries.find { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }

    fun inferCategory(
      text: String,
      recipient: String?,
      type: TransactionType,
      receiptReason: String?
    ): TransactionCategory {
      val reasonLower = receiptReason?.lowercase().orEmpty()
      val recipientLower = recipient?.lowercase().orEmpty()
      val textLower = text.lowercase()
      val combined = "$textLower $recipientLower $reasonLower"

      if (type == TransactionType.CREDIT) {
        return INCOME
      }

      // 1. Highest Priority: Explicit Scraped or User-Entered Receipt Reason
      if (reasonLower.isNotBlank()) {
        when {
          reasonLower.contains("lunch") || reasonLower.contains("dinner") || reasonLower.contains("breakfast") ||
            reasonLower.contains("food") || reasonLower.contains("dining") || reasonLower.contains("cafe") ||
            reasonLower.contains("restaurant") || reasonLower.contains("coffee") || reasonLower.contains("buna") ||
            reasonLower.contains("burger") || reasonLower.contains("pizza") || reasonLower.contains("tibs") ||
            reasonLower.contains("injera") || reasonLower.contains("bakery") || reasonLower.contains("pastry") -> return FOOD_DINING

          reasonLower.contains("rent") || reasonLower.contains("house") || reasonLower.contains("apartment") ||
            reasonLower.contains("condo") || reasonLower.contains("repair") || reasonLower.contains("home") -> return BILLS_UTILITIES

          reasonLower.contains("ride") || reasonLower.contains("taxi") || reasonLower.contains("faras") ||
            reasonLower.contains("fuel") || reasonLower.contains("gas") || reasonLower.contains("petrol") ||
            reasonLower.contains("transport") || reasonLower.contains("bus") -> return BILLS_UTILITIES

          reasonLower.contains("mart") || reasonLower.contains("supermarket") || reasonLower.contains("market") ||
            reasonLower.contains("groceries") || reasonLower.contains("clothes") || reasonLower.contains("shoes") ||
            reasonLower.contains("shopping") || reasonLower.contains("boutique") || reasonLower.contains("electronics") -> return SHOPPING

          reasonLower.contains("telecom") || reasonLower.contains("internet") || reasonLower.contains("wifi") ||
            reasonLower.contains("dstv") || reasonLower.contains("electric") || reasonLower.contains("water") ||
            reasonLower.contains("utility") || reasonLower.contains("bill") -> return BILLS_UTILITIES

          reasonLower.contains("clinic") || reasonLower.contains("hospital") || reasonLower.contains("pharmacy") ||
            reasonLower.contains("medicine") || reasonLower.contains("med") || reasonLower.contains("doctor") ||
            reasonLower.contains("health") -> return HEALTH_CARE

          reasonLower.contains("invoice") || reasonLower.contains("trade") || reasonLower.contains("supplier") ||
            reasonLower.contains("cargo") || reasonLower.contains("business") || reasonLower.contains("wholesale") -> return BUSINESS

          reasonLower.contains("fee") || reasonLower.contains("tax") || reasonLower.contains("vat") ||
            reasonLower.contains("service charge") -> return FEES_TAXES
        }
      }

      // 2. Secondary Priority: Counterparty recipient / Merchant identification
      if (recipientLower.isNotBlank()) {
        when {
          recipientLower.contains("cafe") || recipientLower.contains("restaurant") || recipientLower.contains("buna") ||
            recipientLower.contains("burger") || recipientLower.contains("pastry") || recipientLower.contains("bakery") -> return FOOD_DINING

          recipientLower.contains("supermarket") || recipientLower.contains("mart") || recipientLower.contains("mall") ||
            recipientLower.contains("store") || recipientLower.contains("boutique") -> return SHOPPING

          recipientLower.contains("telecom") || recipientLower.contains("ethio telecom") || recipientLower.contains("dstv") ||
            recipientLower.contains("water") || recipientLower.contains("sewarage") || recipientLower.contains("sewerage") ||
            recipientLower.contains("authorit") || recipientLower.contains("electric") || recipientLower.contains("power") ||
            recipientLower.contains("utility") -> return BILLS_UTILITIES

          recipientLower.contains("pharmacy") || recipientLower.contains("clinic") || recipientLower.contains("hospital") -> return HEALTH_CARE

          recipientLower.contains("supplier") || recipientLower.contains("trading") || recipientLower.contains("cargo") -> return BUSINESS
        }
      }

      // 3. Fallback based on SMS text or default Transfer
      return when {
        combined.contains("service charge") && !combined.contains("transferred") -> FEES_TAXES
        combined.contains("cafe") || combined.contains("restaurant") || combined.contains("food") -> FOOD_DINING
        combined.contains("telecom") || combined.contains("dstv") -> BILLS_UTILITIES
        combined.contains("mart") || combined.contains("market") -> SHOPPING
        combined.contains("transfer") || combined.contains("transferred") || !recipient.isNullOrBlank() -> TRANSFER
        else -> OTHER
      }
    }
  }
}

data class ScrapedReceiptData(
  val receiptUrl: String,
  val referenceId: String,
  val isVerified: Boolean,
  val narrativeReason: String,
  val counterpartyDetails: String,
  val senderFullName: String? = null,
  val receiverFullName: String? = null,
  val rawPayloadSnippet: String? = null,
  val amount: Double? = null,
  val transactionDate: String? = null,
  val status: String? = null,
  val verificationMethod: String = "unverified"
)

enum class BudgetRuleCategory(
  val displayName: String,
  val targetPercentage: Double, // 50.0 for Needs, 30.0 for Wants, 20.0 for Savings
  val description: String,
  val color: Color
) {
  NEEDS("Needs", 50.0, "Essential living expenses, utilities, wifi, airtime, rent, and debt", Color(0xFF0F766E)),
  WANTS("Wants", 30.0, "Discretionary spending, dining out, coffee/macchiato, shopping, and leisure", Color(0xFFF59E0B)),
  SAVINGS_EQUB("Savings & Equb", 20.0, "Equb contributions, savings deposits, debt reduction, and emergency buffer", Color(0xFF10B981));

  companion object {
    fun categorize(
      reason: String?,
      recipient: String?,
      category: TransactionCategory
    ): BudgetRuleCategory {
      val combined = "${reason.orEmpty()} ${recipient.orEmpty()}".lowercase()
      return when {
        // Savings & Equb (20%)
        combined.contains("equb") || combined.contains("ikub") || combined.contains("saving") ||
          combined.contains("deposit") || combined.contains("invest") || combined.contains("reserve") ||
          combined.contains("pension") || combined.contains("shares") -> SAVINGS_EQUB

        // Wants (30%): macchiato, food, cafe, dining, shopping, leisure
        combined.contains("macchiato") || combined.contains("coffee") || combined.contains("buna") ||
          combined.contains("cafe") || combined.contains("restaurant") || combined.contains("dining") ||
          combined.contains("burger") || combined.contains("pizza") || combined.contains("cinema") ||
          combined.contains("movie") || combined.contains("leisure") || combined.contains("shopping") ||
          combined.contains("clothes") || combined.contains("fashion") || combined.contains("boutique") ||
          category == TransactionCategory.FOOD_DINING || category == TransactionCategory.SHOPPING -> WANTS

        // Needs (50%): wifi, airtime, debt, rent, groceries, utilities, tech/bills, transport
        combined.contains("wifi") || combined.contains("airtime") || combined.contains("debt") ||
          combined.contains("loan") || combined.contains("rent") || combined.contains("electric") ||
          combined.contains("water") || combined.contains("bill") || combined.contains("utility") ||
          combined.contains("groceries") || combined.contains("hospital") || combined.contains("medical") ||
          combined.contains("pharmacy") || combined.contains("transport") || combined.contains("fuel") ||
          combined.contains("faras") || combined.contains("ride") || combined.contains("tietechnologies") ||
          combined.contains("mb transfer") || category == TransactionCategory.BILLS_UTILITIES ||
          category == TransactionCategory.HEALTH_CARE || category == TransactionCategory.FEES_TAXES -> NEEDS

        else -> NEEDS
      }
    }
  }
}

data class FinancialSituationProfile(
  val workStatus: String = "Employee", // "Employee", "Freelancer", "Business Owner", "Student", "Other"
  val monthlyIncome: Double = 35000.0,
  val hasSideHustle: Boolean = false,
  val sideHustleIncome: Double = 0.0,
  val hasDebt: Boolean = false,
  val debtTotalAmount: Double = 0.0,
  val debtClassification: String = "Personal Loan", // "Personal Loan", "Bank Loan", "Equb Obligation", "Informal/Family", "Credit Card"
  val debtUrgency: String = "Medium", // "High (Urgent)", "Medium", "Low (Flexible)"
  val rentAmount: Double = 0.0,
  val rentDueDay: Int = 1,
  val waterAmount: Double = 0.0,
  val waterDueDay: Int = 10,
  val electricAmount: Double = 0.0,
  val electricDueDay: Int = 15,
  val internetAmount: Double = 0.0,
  val internetDueDay: Int = 20,
  val subscriptionAmount: Double = 0.0,
  val subscriptionDueDay: Int = 25,
  val primaryExpectation: String = "Automate Daily Safe-to-Spend Budgeting",
  val customGoalsNotes: String = ""
) {
  val totalDeclaredBills: Double
    get() = rentAmount + waterAmount + electricAmount + internetAmount + subscriptionAmount

  val totalIncome: Double
    get() = monthlyIncome + if (hasSideHustle) sideHustleIncome else 0.0

  fun toJson(): String {
    val obj = org.json.JSONObject().apply {
      put("workStatus", workStatus)
      put("monthlyIncome", monthlyIncome)
      put("hasSideHustle", hasSideHustle)
      put("sideHustleIncome", sideHustleIncome)
      put("hasDebt", hasDebt)
      put("debtTotalAmount", debtTotalAmount)
      put("debtClassification", debtClassification)
      put("debtUrgency", debtUrgency)
      put("rentAmount", rentAmount)
      put("rentDueDay", rentDueDay)
      put("waterAmount", waterAmount)
      put("waterDueDay", waterDueDay)
      put("electricAmount", electricAmount)
      put("electricDueDay", electricDueDay)
      put("internetAmount", internetAmount)
      put("internetDueDay", internetDueDay)
      put("subscriptionAmount", subscriptionAmount)
      put("subscriptionDueDay", subscriptionDueDay)
      put("primaryExpectation", primaryExpectation)
      put("customGoalsNotes", customGoalsNotes)
    }
    return obj.toString()
  }

  companion object {
    fun fromJson(jsonStr: String?): FinancialSituationProfile {
      if (jsonStr.isNullOrBlank()) return FinancialSituationProfile()
      return try {
        val obj = org.json.JSONObject(jsonStr)
        FinancialSituationProfile(
          workStatus = obj.optString("workStatus", "Employee"),
          monthlyIncome = obj.optDouble("monthlyIncome", 35000.0),
          hasSideHustle = obj.optBoolean("hasSideHustle", false),
          sideHustleIncome = obj.optDouble("sideHustleIncome", 0.0),
          hasDebt = obj.optBoolean("hasDebt", false),
          debtTotalAmount = obj.optDouble("debtTotalAmount", 0.0),
          debtClassification = obj.optString("debtClassification", "Personal Loan"),
          debtUrgency = obj.optString("debtUrgency", "Medium"),
          rentAmount = obj.optDouble("rentAmount", 0.0),
          rentDueDay = obj.optInt("rentDueDay", 1),
          waterAmount = obj.optDouble("waterAmount", 0.0),
          waterDueDay = obj.optInt("waterDueDay", 10),
          electricAmount = obj.optDouble("electricAmount", 0.0),
          electricDueDay = obj.optInt("electricDueDay", 15),
          internetAmount = obj.optDouble("internetAmount", 0.0),
          internetDueDay = obj.optInt("internetDueDay", 20),
          subscriptionAmount = obj.optDouble("subscriptionAmount", 0.0),
          subscriptionDueDay = obj.optInt("subscriptionDueDay", 25),
          primaryExpectation = obj.optString("primaryExpectation", "Automate Daily Safe-to-Spend Budgeting"),
          customGoalsNotes = obj.optString("customGoalsNotes", "")
        )
      } catch (_: Exception) {
        FinancialSituationProfile()
      }
    }
  }
}
