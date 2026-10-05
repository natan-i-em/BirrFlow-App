package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for full CRUD operations on transactions.
 */
@Dao
interface TransactionDao {

  // --- CREATE ---
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(transaction: TransactionEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(transactions: List<TransactionEntity>)

  // --- READ ---
  @Query("SELECT * FROM transactions ORDER BY date DESC")
  fun getAllTransactions(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE bankId = :bankId OR bankProvider = :bankId ORDER BY date DESC")
  fun getTransactionsByBank(bankId: String): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE date BETWEEN :startTime AND :endTime ORDER BY date DESC")
  fun getTransactionsBetween(startTime: Long, endTime: Long): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions ORDER BY date DESC LIMIT 1")
  fun getLatestTransaction(): Flow<TransactionEntity?>

  @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
  suspend fun getTransactionById(id: Long): TransactionEntity?

  @Query("SELECT * FROM transactions WHERE rawSms = :rawSms LIMIT 1")
  suspend fun findByRawSms(rawSms: String): TransactionEntity?

  // --- UPDATE ---
  @Update
  suspend fun update(transaction: TransactionEntity)

  @Query("UPDATE transactions SET isReceiptVerified = :verified, receiptRef = :ref, receiptReason = :reason, category = :category, senderName = COALESCE(:senderName, senderName), recipientName = COALESCE(:receiverName, recipientName) WHERE id = :id")
  suspend fun updateReceiptDetails(
    id: Long,
    verified: Boolean,
    ref: String?,
    reason: String?,
    category: String,
    senderName: String? = null,
    receiverName: String? = null
  )

  @Query("UPDATE transactions SET category = :category WHERE id = :id")
  suspend fun updateCategory(id: Long, category: String)

  // --- DELETE ---
  @Delete
  suspend fun delete(transaction: TransactionEntity)

  @Query("DELETE FROM transactions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM transactions")
  suspend fun clearAll()
}

@Dao
interface UserSettingDao {
  @Query("SELECT value FROM user_settings WHERE `key` = :key LIMIT 1")
  suspend fun getSetting(key: String): String?

  @Query("SELECT value FROM user_settings WHERE `key` = :key LIMIT 1")
  fun getSettingFlow(key: String): Flow<String?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun setSetting(setting: UserSettingEntity)

  @Query("DELETE FROM user_settings WHERE `key` = :key")
  suspend fun deleteSetting(key: String)
}
