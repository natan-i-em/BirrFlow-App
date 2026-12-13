package com.example.model

enum class AppLanguage(val code: String, val displayName: String, val nativeName: String) {
  ENGLISH("en", "English", "English (US)"),
  AMHARIC("am", "Amharic", "አማርኛ");

  companion object {
    fun fromCode(code: String?): AppLanguage {
      return entries.find { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }

    private val translations = mapOf(
      // Navigation Tabs
      "nav_dashboard" to ("Dashboard" to "ዳሽቦርድ"),
      "nav_transactions" to ("Transactions" to "እንቅስቃሴዎች"),
      "nav_budget" to ("Budgets & Goals" to "በጀት እና ግቦች"),
      "nav_ai_cfo" to ("AI Analytics" to "ኤአይ ትንተና"),
      "nav_ask_cfo" to ("Ask CFO" to "አስክ ኤአይ"),
      "nav_settings" to ("Settings" to "ማስተካከያ"),

      // Header & Dashboard
      "app_name" to ("BirrFlow" to "ቢርፍሎው"),
      "tagline_top" to ("YOUR MONEY • YOUR FLOW" to "ገንዘብዎ • ፍሰትዎ"),
      "tagline_sub" to ("Premium • Simple • In Control" to "ምርጥ • ቀላል • በቁጥጥር ስር"),
      "total_available_balance" to ("TOTAL AVAILABLE BALANCE" to "ጠቅላላ የሚገኝ ቀሪ ሂሳብ"),
      "daily_safe_to_spend" to ("Daily Safe-to-Spend" to "በቀን ለመጠቀም አስተማማኝ መጠን"),
      "inflow" to ("Inflow" to "ገቢ"),
      "outflow" to ("Outflow" to "ወጪ"),
      "recent_transactions" to ("Recent Transactions" to "የቅርብ ጊዜ እንቅስቃሴዎች"),
      "see_all" to ("See All" to "ሁሉንም ይመልከቱ"),
      "linked_banks" to ("Linked Accounts" to "የተገናኙ ሂሳቦች"),

      // Budgets & Goals
      "expense_budgets" to ("Expense Budgets" to "የሀብት ወጪ በጀቶች"),
      "financial_goals" to ("Financial Goals" to "የቁጠባ ግቦች"),
      "create_budget" to ("+ Create Budget" to "+ በጀት ፍጠር"),
      "create_goal" to ("+ Create Goal" to "+ ግብ ፍጠር"),
      "saved" to ("Saved" to "የተቆጠበ"),
      "target" to ("Target" to "ዒላማ"),

      // Settings
      "language_selection" to ("App Language" to "የመተግበሪያው ቋንቋ"),
      "account_profile" to ("Account Profile" to "የመለያ መረጃ"),
      "save_profile" to ("Save Profile" to "መረጃ አስቀምጥ"),
      "notifications" to ("Notifications & Alerts" to "ማሳወቂያዎች እና ማንቂያዎች")
    )

    fun get(key: String, lang: AppLanguage): String {
      val pair = translations[key] ?: return key
      return if (lang == AMHARIC) pair.second else pair.first
    }
  }
}
