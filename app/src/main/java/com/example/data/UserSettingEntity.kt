package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingEntity(
  @PrimaryKey
  val key: String,
  val value: String
)

object SettingKeys {
  const val SELECTED_BANK_ID = "selected_bank_id"
  const val ACCOUNT_NUMBER = "account_number"
  const val MONTHLY_BUDGET = "monthly_budget"
  const val IS_ONBOARDED = "is_onboarded"
  const val LAST_SYNC_TIME = "last_sync_time"
  const val THEME_MODE = "theme_mode" // "DARK", "LIGHT", "SYSTEM"
  const val USER_NAME = "user_name"
  const val USER_PHONE = "user_phone"
  const val IS_AUTHENTICATED = "is_authenticated"
  const val USER_EMAIL = "user_email"
  const val USER_AVATAR = "user_avatar"
  const val FINANCIAL_SITUATION_PROFILE = "financial_situation_profile"
  const val NOTIF_TRANSACTIONS = "notif_transactions"
  const val NOTIF_DAILY_REMINDER = "notif_daily_reminder"
  const val NOTIF_PRESERVATION = "notif_preservation"
  const val BUDGET_ITEMS_JSON = "budget_items_json"
  const val GOAL_ITEMS_JSON = "goal_items_json"
  const val APP_LANGUAGE = "app_language" // "en", "am"
  const val FIRST_LAUNCH_TIMESTAMP = "first_launch_timestamp"
  const val IS_PRO_SUBSCRIBED = "is_pro_subscribed"
  const val PRO_EXPIRATION_TIMESTAMP = "pro_expiration_timestamp"
  const val PAYMENT_RECEIPT_STATUS = "payment_receipt_status"
  const val PAYMENT_RECEIPT_URI = "payment_receipt_uri"
  const val SELECTED_PRO_PLAN = "selected_pro_plan"
}
