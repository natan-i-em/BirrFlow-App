package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val body: String,
  val category: String = "ALERT", // ALERT, CFO_REPORT, TRANSFER, SYSTEM
  val timestamp: Long = System.currentTimeMillis(),
  val isRead: Boolean = false,
  val reportDataJson: String? = null
)
