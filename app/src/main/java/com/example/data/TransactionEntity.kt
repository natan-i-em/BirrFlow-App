package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.TransactionCategory
import com.example.model.TransactionType

/**
 * Room Database Schema for banking transaction records.
 * Contains fields for date, amount, bank provider, category, and fee details.
 */
@Entity(tableName = "transactions")
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,
  val date: Long = System.currentTimeMillis(), // date of transaction
  val amount: Double,
  val bankProvider: String, // bank provider (e.g. CBE, Telebirr, Awash, BOA, M-Pesa)
  val bankId: String,
  val bankName: String,
  val accountNumber: String,
  val recipientAccount: String? = null,
  val recipientName: String? = null,
  val senderName: String? = null,
  val type: String, // CREDIT or DEBIT
  val currency: String = "ETB",
  val serviceFee: Double = 0.0,
  val vatFee: Double = 0.0,
  val disasterRecoveryFee: Double = 0.0,
  val totalDeduction: Double,
  val balanceAfter: Double,
  val receiptUrl: String? = null,
  val receiptRef: String? = null,
  val receiptReason: String? = null,
  val isReceiptVerified: Boolean = false,
  val category: String = TransactionCategory.SHOPPING.name,
  val rawSms: String,
  val timestamp: Long = date
) {
  val transactionType: TransactionType
    get() = if (type.equals("CREDIT", ignoreCase = true)) TransactionType.CREDIT else TransactionType.DEBIT

  val transactionCategory: TransactionCategory
    get() = TransactionCategory.fromName(category)

  val totalFees: Double
    get() = serviceFee + vatFee + disasterRecoveryFee
}
