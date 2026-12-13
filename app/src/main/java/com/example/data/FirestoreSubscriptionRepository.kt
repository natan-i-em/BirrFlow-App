package com.example.data

import android.util.Log
import com.example.model.AdminFirestoreMetrics
import com.example.model.PendingPaymentSubmission
import com.example.model.SubscriptionPlanState
import com.example.model.TrialStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object FirestoreSubscriptionRepository {

  private const val TAG = "FirestoreSub"
  private const val USERS = "Users"

  private const val STATUS_PENDING = "pending_approval"
  private const val STATUS_APPROVED = "approved"
  private const val STATUS_REJECTED = "rejected"

  private const val TRIAL_DAYS = 14
  private const val PRICE_MONTHLY_ETB = 300.0
  private const val PRICE_YEARLY_ETB = 3000.0
  private const val DAY_MS = 24L * 60 * 60 * 1000

  private val firestore by lazy { FirebaseFirestore.getInstance() }

  private fun isYearly(plan: String) =
    plan.contains("yearly", ignoreCase = true) || plan.contains("annual", ignoreCase = true)

  private suspend fun resolveUserDocumentRef(uid: String, email: String) = withContext(Dispatchers.IO) {
    val authUid = try { FirebaseAuth.getInstance().currentUser?.uid } catch (_: Exception) { null }
    if (!authUid.isNullOrBlank()) {
      return@withContext firestore.collection(USERS).document(authUid)
    }

    if (uid.isNotBlank() && !uid.contains("@")) {
      return@withContext firestore.collection(USERS).document(uid)
    }

    if (email.isNotBlank()) {
      try {
        val query = firestore.collection(USERS).whereEqualTo("email", email).get().await()
        if (!query.isEmpty) {
          return@withContext query.documents.first().reference
        }
      } catch (_: Exception) {}
    }

    val fallbackKey = if (uid.isNotBlank() && !uid.contains("@")) uid else email.replace(".", "_")
    firestore.collection(USERS).document(fallbackKey)
  }

  suspend fun syncUserProfileInFirestore(
    uid: String,
    email: String,
    name: String,
    role: String = "user"
  ): com.example.model.UserCloudRestoreData = withContext(Dispatchers.IO) {
    if (uid.isBlank() && email.isBlank()) {
      return@withContext com.example.model.UserCloudRestoreData()
    }
    return@withContext try {
      val isAdmin = email.equals("natnaelworkneh34@gmail.com", ignoreCase = true) ||
              email.equals("admin@pecuno.com", ignoreCase = true) ||
              role.equals("admin", ignoreCase = true)

      val userDocRef = resolveUserDocumentRef(uid, email)
      val snap = userDocRef.get().await()
      val exists = snap.exists()

      val now = System.currentTimeMillis()
      val updates = mutableMapOf<String, Any>(
        "uid" to uid,
        "email" to email,
        "name" to name.ifBlank { "Pecuno User" },
        "role" to if (isAdmin) "admin" else "user",
        "lastActive" to now
      )

      var isPro = isAdmin
      var receiptStatus = "none"
      var planType = "monthly"

      if (!exists) {
        updates["createdAt"] = now
        updates["membershipStatus"] = if (isAdmin) "pro" else "trial"
        updates["planType"] = "monthly"
        updates["receiptStatus"] = "none"
        updates["trialStart"] = now
      } else {
        val memStatus = snap.getString("membershipStatus") ?: "trial"
        receiptStatus = snap.getString("receiptStatus") ?: "none"
        planType = snap.getString("planType") ?: "monthly"
        isPro = isAdmin || memStatus.equals("pro", ignoreCase = true) || receiptStatus.equals("approved", ignoreCase = true)
        if (isAdmin) {
          updates["membershipStatus"] = "pro"
        }
      }

      userDocRef.set(updates, SetOptions.merge()).await()
      Log.d(TAG, "Successfully synced user profile to ${userDocRef.path}")
      com.example.model.UserCloudRestoreData(
        isExistingUser = exists,
        isPro = isPro,
        receiptStatus = receiptStatus,
        planType = planType
      )
    } catch (e: Exception) {
      Log.e(TAG, "Error syncing user profile to Firestore: ${e.message}", e)
      com.example.model.UserCloudRestoreData()
    }
  }

  suspend fun submitPaymentReceiptInFirestore(
    uid: String,
    email: String,
    name: String,
    receiptUri: String,
    planType: String
  ): Boolean {
    if (uid.isBlank() && email.isBlank()) return false
    return try {
      val userDocRef = resolveUserDocumentRef(uid, email)
      val updates = mapOf<String, Any>(
        "receiptUrl" to receiptUri,
        "receiptUri" to FieldValue.delete(),
        "receiptStatus" to STATUS_PENDING,
        "planType" to planType,
        "submittedAt" to System.currentTimeMillis(),
        "email" to email,
        "name" to name
      )
      userDocRef.set(updates, SetOptions.merge()).await()
      Log.d(TAG, "Successfully submitted payment receipt to ${userDocRef.path}")
      true
    } catch (e: Exception) {
      Log.e(TAG, "Error submitting payment receipt to Firestore: ${e.message}", e)
      false
    }
  }

  suspend fun approveUserSubscriptionInFirestore(uid: String, planType: String? = null): Boolean {
    if (uid.isBlank()) return false
    return try {
      val userDocRef = firestore.collection(USERS).document(uid)
      val plan = planType ?: userDocRef.get().await().getString("planType") ?: "monthly"
      val now = System.currentTimeMillis()
      val durationMillis = if (isYearly(plan)) 365L * DAY_MS else 30L * DAY_MS
      val updates = mapOf<String, Any>(
        "membershipStatus" to "pro",
        "isPro" to true,
        "receiptStatus" to STATUS_APPROVED,
        "planType" to plan,
        "proApprovedAt" to now,
        "proExpirationDate" to (now + durationMillis)
      )
      userDocRef.set(updates, SetOptions.merge()).await()
      true
    } catch (e: Exception) {
      Log.e(TAG, "Approve failed for $uid: ${e.message}", e)
      false
    }
  }

  suspend fun rejectUserSubscriptionInFirestore(uid: String): Boolean {
    if (uid.isBlank()) return false
    return try {
      firestore.collection(USERS).document(uid).set(
        mapOf<String, Any>(
          "receiptStatus" to STATUS_REJECTED,
          "rejectedAt" to System.currentTimeMillis()
        ),
        SetOptions.merge()
      ).await()
      true
    } catch (e: Exception) {
      Log.e(TAG, "Reject failed for $uid: ${e.message}", e)
      false
    }
  }

  fun observeAdminMetrics(
    onError: (String) -> Unit = {}
  ): Flow<AdminFirestoreMetrics> = callbackFlow {
    val listener = firestore.collection(USERS)
      .addSnapshotListener { snapshot, error ->
        if (error != null || snapshot == null) {
          val authUser = FirebaseAuth.getInstance().currentUser
          val authInfo = if (authUser == null) "Auth: NULL (not signed into Firebase)" else "Auth: ${authUser.email}"
          val msg = error?.message ?: "Unknown Firestore error"
          Log.e(TAG, "observeAdminMetrics failed: $msg | $authInfo", error)
          onError("$authInfo\n$msg")
          trySend(AdminFirestoreMetrics())
          return@addSnapshotListener
        }
        val now = System.currentTimeMillis()
        var totalUsers = 0
        var proCount = 0
        var trialCount = 0
        var revenue = 0.0

        for (doc in snapshot.documents) {
          if (doc.getString("role").equals("admin", ignoreCase = true)) continue
          totalUsers++

          val memStatus = doc.getString("membershipStatus") ?: "trial"
          val plan = doc.getString("planType") ?: "monthly"
          val receiptStatus = doc.getString("receiptStatus") ?: ""

          val isPro = memStatus.equals("pro", ignoreCase = true) ||
                  receiptStatus.equals(STATUS_APPROVED, ignoreCase = true)
          if (isPro) {
            proCount++
            revenue += if (isYearly(plan)) PRICE_YEARLY_ETB else PRICE_MONTHLY_ETB
          } else {
            val trialStart = doc.getLong("trialStart") ?: doc.getLong("createdAt") ?: 0L
            if (trialStart + TRIAL_DAYS * DAY_MS > now) trialCount++
          }
        }

        trySend(
          AdminFirestoreMetrics(
            totalUsersCount = totalUsers,
            proSubscribersCount = proCount,
            trialistsCount = trialCount,
            totalRevenueEtb = revenue
          )
        )
      }
    awaitClose { listener.remove() }
  }

  fun observePendingPaymentApprovals(
    onError: (String) -> Unit = {}
  ): Flow<List<PendingPaymentSubmission>> = callbackFlow {
    val listener = firestore.collection(USERS)
      .whereEqualTo("receiptStatus", STATUS_PENDING)
      .addSnapshotListener { snapshot, error ->
        if (error != null || snapshot == null) {
          val authUser = FirebaseAuth.getInstance().currentUser
          val authInfo = if (authUser == null) "Auth: NULL (not signed into Firebase)" else "Auth: ${authUser.email}"
          val msg = error?.message ?: "Unknown Firestore error"
          Log.e(TAG, "observePendingPaymentApprovals failed: $msg | $authInfo", error)
          onError("$authInfo\n$msg")
          trySend(emptyList())
          return@addSnapshotListener
        }
        val list = snapshot.documents.map { doc ->
          val plan = doc.getString("planType") ?: "monthly"
          val yearly = isYearly(plan)
          PendingPaymentSubmission(
            userId = doc.id,
            userName = doc.getString("name") ?: doc.getString("displayName") ?: "BirrFlow User",
            userEmail = doc.getString("email") ?: "",
            planType = if (yearly) "Yearly (ETB 3,000)" else "Monthly (ETB 300)",
            amountEth = if (yearly) PRICE_YEARLY_ETB else PRICE_MONTHLY_ETB,
            receiptUri = doc.getString("receiptUrl") ?: doc.getString("receiptUri") ?: "",
            submittedAt = doc.getLong("submittedAt") ?: doc.getLong("createdAt") ?: 0L
          )
        }.sortedByDescending { it.submittedAt }
        trySend(list)
      }
    awaitClose { listener.remove() }
  }

  fun observeUserSubscriptionState(uid: String): Flow<TrialStatus?> = callbackFlow {
    if (uid.isBlank()) {
      trySend(null)
      close()
      return@callbackFlow
    }
    val listener = firestore.collection(USERS).document(uid)
      .addSnapshotListener { snapshot, error ->
        if (error != null || snapshot == null || !snapshot.exists()) {
          trySend(null)
          return@addSnapshotListener
        }
        val memStatus = snapshot.getString("membershipStatus") ?: "trial"
        val receiptStatus = snapshot.getString("receiptStatus") ?: "none"
        val receiptUri = snapshot.getString("receiptUrl") ?: snapshot.getString("receiptUri")
        val plan = snapshot.getString("planType") ?: "monthly"
        val trialStart = snapshot.getLong("trialStart") ?: System.currentTimeMillis()

        val isPro = memStatus.equals("pro", ignoreCase = true)
        val now = System.currentTimeMillis()
        val daysElapsed = ((now - trialStart) / DAY_MS).toInt()
        val daysRemaining = (TRIAL_DAYS - daysElapsed).coerceAtLeast(0)

        val proApprovedAt = snapshot.getLong("proApprovedAt")
        val isYearlyPlan = plan.contains("yearly", ignoreCase = true) || plan.contains("annual", ignoreCase = true)
        val defaultDurationMs = if (isYearlyPlan) 365L * 24 * 60 * 60 * 1000L else 30L * 24 * 60 * 60 * 1000L
        val proExpirationDate = snapshot.getLong("proExpirationDate") ?: ((proApprovedAt ?: now) + defaultDurationMs)

        val state = when {
          isPro -> SubscriptionPlanState.PRO_ACTIVE
          daysRemaining > 0 -> SubscriptionPlanState.TRIAL_ACTIVE
          else -> SubscriptionPlanState.TRIAL_EXPIRED
        }

        trySend(
          TrialStatus(
            state = state,
            daysRemaining = daysRemaining,
            isPro = isPro,
            receiptStatus = receiptStatus,
            receiptUri = receiptUri,
            selectedPlan = plan,
            proExpirationDate = proExpirationDate,
            proApprovedAt = proApprovedAt
          )
        )
      }
    awaitClose { listener.remove() }
  }
}