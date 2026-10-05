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
}
