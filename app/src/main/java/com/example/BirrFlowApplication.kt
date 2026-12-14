package com.example

import android.app.Application
import com.example.BuildConfig
import com.example.data.AppDatabase
import com.example.data.TransactionRepository
import com.example.notification.BirrFlowNotificationManager
import com.example.parser.ReceiptScraperService
import com.example.sync.SmsSyncManager
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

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
    FirebaseApp.initializeApp(this)?.let { firebaseApp ->
      val providerFactory = if (BuildConfig.DEBUG) {
        DebugAppCheckProviderFactory.getInstance()
      } else {
        PlayIntegrityAppCheckProviderFactory.getInstance()
      }
      FirebaseAppCheck.getInstance(firebaseApp).installAppCheckProviderFactory(providerFactory)
    }
    database = AppDatabase.getDatabase(this)
    receiptScraperService = ReceiptScraperService(this)
    repository = TransactionRepository(database.transactionDao(), database.userSettingDao(), database.notificationDao())
    smsSyncManager = SmsSyncManager(this, repository, receiptScraperService)

    // Create channels and schedule all daily notifications:
    // 8 AM briefing, 11 AM quote, 5 PM quote, 8 PM report.
    // Also cancels the old 5 AM and 11 PM alarms.
    BirrFlowNotificationManager.initChannels(this)
    BirrFlowNotificationManager.scheduleAll(this)
  }

  companion object {
    lateinit var instance: BirrFlowApplication
      private set
  }
}