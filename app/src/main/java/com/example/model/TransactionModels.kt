package com.example.model

import com.example.data.TransactionEntity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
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
  HOUSING("Housing", Icons.Filled.Home, Color(0xFF3B82F6)),
  UTILITIES("Utilities", Icons.Filled.Lightbulb, Color(0xFFEAB308)),
  FOOD_DINING("Food and Dining", Icons.Filled.Restaurant, Color(0xFFF97316)),
  GROCERIES("Groceries", Icons.Filled.ShoppingCart, Color(0xFF10B981)),
  TRANSPORTATION("Transportation", Icons.Filled.DirectionsCar, Color(0xFF06B6D4)),
  HEALTHCARE("HealthCare", Icons.Filled.LocalHospital, Color(0xFF14B8A6)),
  ENTERTAINMENT("Entertainment", Icons.Filled.Movie, Color(0xFF8B5CF6)),
  SHOPPING("Shopping", Icons.Filled.ShoppingBag, Color(0xFFEC4899)),
  DEBT("Debt", Icons.Filled.CreditCard, Color(0xFFEF4444)),
  SALARY("Salary", Icons.Filled.Payments, Color(0xFF22C55E)),
  SIDE_INCOME("Side Income", Icons.Filled.Work, Color(0xFF10B981)),
  INVESTMENT("Investment", Icons.Filled.TrendingUp, Color(0xFF6366F1)),
  SAVING("Saving", Icons.Filled.Savings, Color(0xFFD4AF37)),
  EMERGENCY_FUND("Emergency Fund", Icons.Filled.Shield, Color(0xFF059669));

  companion object {
    fun fromName(name: String?): TransactionCategory {
      if (name == null) return SHOPPING
      return entries.find {
        it.name.equals(name, ignoreCase = true) ||
          it.displayName.equals(name, ignoreCase = true) ||
          (name.contains("BILLS", true) && it == UTILITIES) ||
          (name.contains("HEALTH", true) && it == HEALTHCARE) ||
          (name.contains("INCOME", true) && it == SALARY) ||
          (name.contains("TRANSFER", true) && it == SAVING) ||
          (name.contains("BUSINESS", true) && it == SHOPPING) ||
          (name.contains("FEES", true) && it == DEBT) ||
          (name.contains("OTHER", true) && it == SHOPPING)
      } ?: SHOPPING
    }

    fun fromDisplayName(displayName: String?): TransactionCategory {
      if (displayName.isNullOrBlank()) return SHOPPING
      return entries.find {
        it.displayName.equals(displayName, ignoreCase = true) ||
          it.name.equals(displayName, ignoreCase = true)
      } ?: SHOPPING
    }

    val expenseCategories: List<TransactionCategory>
      get() = listOf(HOUSING, UTILITIES, FOOD_DINING, GROCERIES, TRANSPORTATION, HEALTHCARE, ENTERTAINMENT, SHOPPING, DEBT)

    val incomeCategories: List<TransactionCategory>
      get() = listOf(SALARY, SIDE_INCOME, INVESTMENT, SAVING, EMERGENCY_FUND)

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

      // 1. Credit / Income Categorization
      if (type == TransactionType.CREDIT) {
        return when {
          combined.contains("salary") || combined.contains("payroll") || combined.contains("wage") || combined.contains("stipend") -> SALARY
          combined.contains("freelance") || combined.contains("side") || combined.contains("hustle") || combined.contains("bonus") || combined.contains("commission") || combined.contains("gig") -> SIDE_INCOME
          combined.contains("dividend") || combined.contains("yield") || combined.contains("shares") || combined.contains("crypto") || combined.contains("stock") || combined.contains("invest") -> INVESTMENT
          combined.contains("saving") || combined.contains("equb") || combined.contains("deposit") -> SAVING
          combined.contains("emergency") || combined.contains("buffer") || combined.contains("reserve") -> EMERGENCY_FUND
          else -> SALARY
        }
      }

      // 2. Debit / Outflow Categorization
      return when {
        // Housing
        combined.contains("rent") || combined.contains("lease") || combined.contains("apartment") || combined.contains("condo") || combined.contains("house") || combined.contains("mortgage") || combined.contains("landlord") || combined.contains("housing") -> HOUSING

        // Utilities
        combined.contains("electric") || combined.contains("water") || combined.contains("sewar") || combined.contains("wifi") || combined.contains("internet") || combined.contains("ethio telecom") || combined.contains("telecom") || combined.contains("airtime") || combined.contains("dstv") || combined.contains("canalsat") || combined.contains("aawsa") || combined.contains("eeu") || combined.contains("utility") || combined.contains("bill") -> UTILITIES

        // Food and Dining
        combined.contains("restaurant") || combined.contains("cafe") || combined.contains("macchiato") || combined.contains("coffee") || combined.contains("buna") || combined.contains("selima") || combined.contains("dining") || combined.contains("hotel") || combined.contains("burger") || combined.contains("pizza") || combined.contains("tibs") || combined.contains("injera") || combined.contains("bakery") || combined.contains("pastry") || combined.contains("lunch") || combined.contains("dinner") -> FOOD_DINING

        // Groceries
        combined.contains("supermarket") || combined.contains("groceries") || combined.contains("fresh corner") || combined.contains("market") || combined.contains("bazaar") || combined.contains("vegetable") || combined.contains("fruit") || combined.contains("mart") -> GROCERIES

        // Transportation
        combined.contains("transport") || combined.contains("ride") || combined.contains("faras") || combined.contains("feres") || combined.contains("guzo") || combined.contains("fuel") || combined.contains("gas") || combined.contains("total") || combined.contains("oilibya") || combined.contains("noc") || combined.contains("taxi") || combined.contains("bus") || combined.contains("airline") || combined.contains("ethiopian") || combined.contains("ticket") -> TRANSPORTATION

        // HealthCare
        combined.contains("pharmacy") || combined.contains("hospital") || combined.contains("clinic") || combined.contains("doctor") || combined.contains("medicine") || combined.contains("meds") || combined.contains("health") || combined.contains("dental") || combined.contains("lab") || combined.contains("bole pharmacy") -> HEALTHCARE

        // Entertainment
        combined.contains("cinema") || combined.contains("movie") || combined.contains("entertainment") || combined.contains("recreation") || combined.contains("leisure") || combined.contains("game") || combined.contains("resort") || combined.contains("park") || combined.contains("event") -> ENTERTAINMENT

        // Shopping
        combined.contains("shopping") || combined.contains("retail") || combined.contains("clothes") || combined.contains("fashion") || combined.contains("boutique") || combined.contains("electronics") || combined.contains("shoes") || combined.contains("mall") || combined.contains("garment") || combined.contains("store") -> SHOPPING

        // Debt
        combined.contains("loan") || combined.contains("debt") || combined.contains("repayment") || combined.contains("credit card") || combined.contains("bank loan") || combined.contains("interest") || combined.contains("equb obligation") || combined.contains("borrow") || combined.contains("fee") || combined.contains("tax") || combined.contains("vat") || combined.contains("service charge") -> DEBT

        // Investment
        combined.contains("shares") || combined.contains("bonds") || combined.contains("investment") || combined.contains("stock") || combined.contains("equity") || combined.contains("mutual fund") -> INVESTMENT

        // Saving
        combined.contains("savings") || combined.contains("equb") || combined.contains("deposit") || combined.contains("fixed deposit") || combined.contains("thrift") || combined.contains("piggybank") -> SAVING

        // Emergency Fund
        combined.contains("emergency") || combined.contains("buffer") || combined.contains("reserve") || combined.contains("contingency") -> EMERGENCY_FUND

        else -> SHOPPING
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

        // Needs (50%): housing, utilities, groceries, transportation, healthcare, debt
        combined.contains("wifi") || combined.contains("airtime") || combined.contains("debt") ||
          combined.contains("loan") || combined.contains("rent") || combined.contains("electric") ||
          combined.contains("water") || combined.contains("bill") || combined.contains("utility") ||
          combined.contains("groceries") || combined.contains("hospital") || combined.contains("medical") ||
          combined.contains("pharmacy") || combined.contains("transport") || combined.contains("fuel") ||
          combined.contains("faras") || combined.contains("ride") || combined.contains("tietechnologies") ||
          combined.contains("mb transfer") || category == TransactionCategory.HOUSING ||
          category == TransactionCategory.UTILITIES || category == TransactionCategory.GROCERIES ||
          category == TransactionCategory.TRANSPORTATION || category == TransactionCategory.HEALTHCARE ||
          category == TransactionCategory.DEBT -> NEEDS

        else -> NEEDS
      }
    }
  }
}

data class FinancialSituationProfile(
  val workStatus: String = "Employee", // "Employee", "Freelancer", "Business Owner", "Student", "Other"
  val incomeType: String = "Regular", // "Regular", "Irregular / Freelance"
  val monthlyIncome: Double = 35000.0,
  val hasSideHustle: Boolean = false,
  val sideHustleIncome: Double = 0.0,
  val hasDebt: Boolean = false,
  val debtTotalAmount: Double = 0.0,
  val debtMonthlyPayment: Double = 0.0,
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
  val daysUntilNextIncome: Int = 30,
  val primaryExpectation: String = "Automate Daily Safe-to-Spend Budgeting",
  val customGoalsNotes: String = ""
) {
  val isIrregularIncome: Boolean
    get() = incomeType.contains("Irregular", ignoreCase = true) || workStatus.equals("Freelancer", ignoreCase = true)

  val totalDeclaredBills: Double
    get() = rentAmount + waterAmount + electricAmount + internetAmount + subscriptionAmount + debtMonthlyPayment

  val totalIncome: Double
    get() = monthlyIncome + if (hasSideHustle) sideHustleIncome else 0.0

  fun toJson(): String {
    val obj = org.json.JSONObject().apply {
      put("workStatus", workStatus)
      put("incomeType", incomeType)
      put("monthlyIncome", monthlyIncome)
      put("hasSideHustle", hasSideHustle)
      put("sideHustleIncome", sideHustleIncome)
      put("hasDebt", hasDebt)
      put("debtTotalAmount", debtTotalAmount)
      put("debtMonthlyPayment", debtMonthlyPayment)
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
      put("daysUntilNextIncome", daysUntilNextIncome)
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
          incomeType = obj.optString("incomeType", "Regular"),
          monthlyIncome = obj.optDouble("monthlyIncome", 35000.0),
          hasSideHustle = obj.optBoolean("hasSideHustle", false),
          sideHustleIncome = obj.optDouble("sideHustleIncome", 0.0),
          hasDebt = obj.optBoolean("hasDebt", false),
          debtTotalAmount = obj.optDouble("debtTotalAmount", 0.0),
          debtMonthlyPayment = obj.optDouble("debtMonthlyPayment", 0.0),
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
          daysUntilNextIncome = obj.optInt("daysUntilNextIncome", 30),
          primaryExpectation = obj.optString("primaryExpectation", "Automate Daily Safe-to-Spend Budgeting"),
          customGoalsNotes = obj.optString("customGoalsNotes", "")
        )
      } catch (_: Exception) {
        FinancialSituationProfile()
      }
    }
  }
}

data class BudgetItem(
  val id: String = java.util.UUID.randomUUID().toString(),
  val categoryName: String,
  val targetAmount: Double,
  val frequency: String = "Monthly", // "Weekly", "Bi-weekly", "Monthly"
  val dedicatedBankId: String = "ALL", // "cbe", "telebirr", "awash", "boa", "ALL"
  val isRolloverEnabled: Boolean = false,
  val rolloverDestination: String = "NEXT_BUDGET", // "NEXT_BUDGET" or "SAVINGS_GOAL"
  val rolledOverAmount: Double = 0.0,
  val alertPercentile: Int = 80, // 50, 75, 80, 90, 100
  val isIncome: Boolean = false,
  val monthKey: String = "2025-10"
) {
  fun matchesTransaction(tx: TransactionEntity, targetMonthKey: String? = null): Boolean {
    val isTypeMatch = if (isIncome) tx.transactionType == TransactionType.CREDIT else tx.transactionType == TransactionType.DEBIT
    if (!isTypeMatch) return false

    val bankMatches = dedicatedBankId.equals("ALL", true) ||
            tx.bankId.equals(dedicatedBankId, true) ||
            tx.bankProvider.equals(dedicatedBankId, true)
    if (!bankMatches) return false

    val categoryMatches = if (categoryName.equals("All Expenses", true) || categoryName.equals("All Income", true) || categoryName.isBlank()) {
      true
    } else {
      val txCat = tx.transactionCategory
      val targetCat = TransactionCategory.fromDisplayName(categoryName)
      txCat == targetCat ||
              tx.category.equals(categoryName, true) ||
              txCat.name.equals(categoryName, true) ||
              txCat.displayName.equals(categoryName, true)
    }
    if (!categoryMatches) return false

    if (!targetMonthKey.isNullOrBlank()) {
      val txDateMs = if (tx.date > 0) tx.date else tx.timestamp
      val txMonthKey = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date(txDateMs))
      return txMonthKey == targetMonthKey
    }

    return true
  }

  fun toJson(): String {
    val obj = org.json.JSONObject().apply {
      put("id", id)
      put("categoryName", categoryName)
      put("targetAmount", targetAmount)
      put("frequency", frequency)
      put("dedicatedBankId", dedicatedBankId)
      put("isRolloverEnabled", isRolloverEnabled)
      put("rolloverDestination", rolloverDestination)
      put("rolledOverAmount", rolledOverAmount)
      put("alertPercentile", alertPercentile)
      put("isIncome", isIncome)
      put("monthKey", monthKey)
    }
    return obj.toString()
  }

  companion object {
    fun fromJson(jsonStr: String): BudgetItem? {
      return try {
        val obj = org.json.JSONObject(jsonStr)
        BudgetItem(
          id = obj.optString("id", java.util.UUID.randomUUID().toString()),
          categoryName = obj.optString("categoryName", "General"),
          targetAmount = obj.optDouble("targetAmount", 5000.0),
          frequency = obj.optString("frequency", "Monthly"),
          dedicatedBankId = obj.optString("dedicatedBankId", "ALL"),
          isRolloverEnabled = obj.optBoolean("isRolloverEnabled", false),
          rolloverDestination = obj.optString("rolloverDestination", "NEXT_BUDGET"),
          rolledOverAmount = obj.optDouble("rolledOverAmount", 0.0),
          alertPercentile = obj.optInt("alertPercentile", 80),
          isIncome = obj.optBoolean("isIncome", false),
          monthKey = obj.optString("monthKey", "2025-10")
        )
      } catch (_: Exception) {
        null
      }
    }
  }
}

data class GoalItem(
  val id: String = java.util.UUID.randomUUID().toString(),
  val title: String,
  val purposeCategory: String = "Custom", // "Home", "Car", "Vacation", "Debt", "Buffer", "Equb", "Custom"
  val targetAmount: Double,
  val currentAmount: Double = 0.0,
  val targetHorizonMonths: Int = 12,
  val dedicatedBankId: String = "ALL", // "cbe", "telebirr", "awash", "boa", "ALL"
  val incomeAllocatePercent: Double = 5.0,
  val targetDateEpoch: Long? = null
) {
  val progressFraction: Float
    get() = if (targetAmount > 0) (currentAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f

  val isAchieved: Boolean
    get() = currentAmount >= targetAmount && targetAmount > 0

  fun toJson(): String {
    val obj = org.json.JSONObject().apply {
      put("id", id)
      put("title", title)
      put("purposeCategory", purposeCategory)
      put("targetAmount", targetAmount)
      put("currentAmount", currentAmount)
      put("targetHorizonMonths", targetHorizonMonths)
      put("dedicatedBankId", dedicatedBankId)
      put("incomeAllocatePercent", incomeAllocatePercent)
      put("targetDateEpoch", targetDateEpoch ?: -1L)
    }
    return obj.toString()
  }

  companion object {
    fun fromJson(jsonStr: String): GoalItem? {
      return try {
        val obj = org.json.JSONObject(jsonStr)
        GoalItem(
          id = obj.optString("id", java.util.UUID.randomUUID().toString()),
          title = obj.optString("title", "Financial Goal"),
          purposeCategory = obj.optString("purposeCategory", "Custom"),
          targetAmount = obj.optDouble("targetAmount", 10000.0),
          currentAmount = obj.optDouble("currentAmount", 0.0),
          targetHorizonMonths = obj.optInt("targetHorizonMonths", 12),
          dedicatedBankId = obj.optString("dedicatedBankId", "ALL"),
          incomeAllocatePercent = obj.optDouble("incomeAllocatePercent", 5.0),
          targetDateEpoch = obj.optLong("targetDateEpoch", -1L).takeIf { it > 0 }
        )
      } catch (_: Exception) {
        null
      }
    }
  }
}
