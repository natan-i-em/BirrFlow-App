package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.TransactionRepository
import com.example.parser.ReceiptScraperService
import com.example.sync.SmsSyncManager

class BirrFlowApplication : Application() {

  lateinit var database: AppDatabase
    private set

  lateinit var repository: TransactionRepository
    private set

  lateinit var smsSyncManager: SmsSyncManager
    private set

  lateinit var receiptScraperService: ReceiptScraperService
    private set

  override fun onCreate() {
    super.onCreate()
    instance = this
    database = AppDatabase.getDatabase(this)
    receiptScraperService = ReceiptScraperService(this)
    repository = TransactionRepository(database.transactionDao(), database.userSettingDao())
    smsSyncManager = SmsSyncManager(this, repository, receiptScraperService)

    // Initialize notification channels & schedule 24h invitation reminder
    com.example.notification.BirrFlowNotificationManager.initChannels(this)
    com.example.notification.BirrFlowNotificationManager.scheduleDailyReminder(this)
  }

  companion object {
    lateinit var instance: BirrFlowApplication
      private set
  }
}
