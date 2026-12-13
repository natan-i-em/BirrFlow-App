package com.example.ui.screens.admin

import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.FirestoreSubscriptionRepository
import com.example.model.AdminFirestoreMetrics
import com.example.model.PendingPaymentSubmission
import com.example.ui.theme.BrandCharcoal
import com.example.ui.theme.BrandGold
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightHairline
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceVariant
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.OutflowRed
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class AdminViewModel : ViewModel() {

  private val _pending = MutableStateFlow<List<PendingPaymentSubmission>>(emptyList())
  val pending: StateFlow<List<PendingPaymentSubmission>> = _pending.asStateFlow()

  private val _metrics = MutableStateFlow(AdminFirestoreMetrics())
  val metrics: StateFlow<AdminFirestoreMetrics> = _metrics.asStateFlow()

  private val _error = MutableStateFlow<String?>(null)
  val error: StateFlow<String?> = _error.asStateFlow()

  private var metricsJob: Job? = null
  private var pendingJob: Job? = null

  fun startListening() {
    metricsJob?.cancel()
    pendingJob?.cancel()
    _error.value = null

    metricsJob = viewModelScope.launch {
      FirestoreSubscriptionRepository.observeAdminMetrics(
        onError = { _error.value = it }
      ).collect {
        _error.value = null
        _metrics.value = it
      }
    }

    pendingJob = viewModelScope.launch {
      FirestoreSubscriptionRepository.observePendingPaymentApprovals(
        onError = { _error.value = it }
      ).collect {
        _pending.value = it
      }
    }
  }

  fun approve(userId: String) {
    viewModelScope.launch {
      val ok = FirestoreSubscriptionRepository.approveUserSubscriptionInFirestore(userId)
      if (!ok) _error.value = "Failed to approve subscription for $userId"
    }
  }

  fun reject(userId: String) {
    viewModelScope.launch {
      val ok = FirestoreSubscriptionRepository.rejectUserSubscriptionInFirestore(userId)
      if (!ok) _error.value = "Failed to reject subscription for $userId"
    }
  }
}

@Composable
fun AdminPanelRoute(
  onBack: () -> Unit,
  vm: AdminViewModel = viewModel()
) {
  LaunchedEffect(Unit) {
    vm.startListening()
  }

  val pending by vm.pending.collectAsState()
  val metrics by vm.metrics.collectAsState()
  val error by vm.error.collectAsState()

  AdminPanelScreen(
    pendingPaymentApprovals = pending,
    adminMetrics = metrics,
    errorMessage = error,
    onBack = onBack,
    onApproveSubscription = vm::approve,
    onRejectSubscription = vm::reject
  )
}

@Composable
fun AdminPanelScreen(
  adminEmail: String = "natnaelworkneh34@gmail.com",
  pendingPaymentApprovals: List<PendingPaymentSubmission> = emptyList(),
  adminMetrics: AdminFirestoreMetrics = AdminFirestoreMetrics(),
  errorMessage: String? = null,
  onBack: () -> Unit,
  onApproveSubscription: (userId: String) -> Unit = {},
  onRejectSubscription: (userId: String) -> Unit = {}
) {
  val context = LocalContext.current

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(LightBackground)
      .padding(20.dp)
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LightTextPrimary)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text("Admin Panel", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = LightTextPrimary)
      }

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(BrandGold)
          .padding(horizontal = 8.dp, vertical = 4.dp)
      ) {
        Text("Natnael Workneh (Admin)", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = BrandCharcoal)
      }
    }

    if (!errorMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(10.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(OutflowRed.copy(alpha = 0.12f))
          .border(1.dp, OutflowRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
          .padding(12.dp)
      ) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = OutflowRed,
          fontWeight = FontWeight.SemiBold
        )
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // App Overall Activity Metrics Card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(LightSurface)
        .border(1.dp, LightHairline, RoundedCornerShape(20.dp))
        .padding(18.dp)
    ) {
      Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = BrandGold, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("App Overall Activity Analytics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = LightTextPrimary)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text("Total Registered Users", style = MaterialTheme.typography.labelSmall, color = LightTextSecondary)
            Text("${adminMetrics.totalUsersCount} Users", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = LightTextPrimary)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Pro Subscribed", style = MaterialTheme.typography.labelSmall, color = LightTextSecondary)
            Text("${adminMetrics.proSubscribersCount} Pro Members", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = InflowGreen)
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text("14-Day Free Trialists", style = MaterialTheme.typography.labelSmall, color = LightTextSecondary)
            Text("${adminMetrics.trialistsCount} Active Trialists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BrandGold)
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Total Pro Revenue", style = MaterialTheme.typography.labelSmall, color = LightTextSecondary)
            Text("ETB ${String.format(Locale.US, "%,.0f", adminMetrics.totalRevenueEtb)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = BrandGold)
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Pending Payments Approval List Title
    Text(
      text = "Pending CBE Subscription Approvals (${pendingPaymentApprovals.size})",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = LightTextPrimary
    )

    Spacer(modifier = Modifier.height(10.dp))

    if (pendingPaymentApprovals.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(LightSurface)
          .border(1.dp, LightHairline, RoundedCornerShape(16.dp))
          .padding(24.dp),
        contentAlignment = Alignment.Center
      ) {
        Text("No pending subscription payments to approve.", style = MaterialTheme.typography.bodyMedium, color = LightTextSecondary)
      }
    } else {
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(pendingPaymentApprovals, key = { it.userId }) { item ->
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(LightSurface)
              .border(1.dp, LightHairline, RoundedCornerShape(18.dp))
              .padding(16.dp)
          ) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(item.userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = LightTextPrimary)
                  Text(item.userEmail, style = MaterialTheme.typography.labelSmall, color = LightTextSecondary)
                }

                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BrandGold.copy(alpha = 0.2f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(item.planType, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandGold)
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              if (item.receiptUri.isNotBlank()) {
                val imageModel = remember(item.receiptUri) {
                  if (item.receiptUri.startsWith("data:image")) {
                    val base64Part = item.receiptUri.substringAfter("base64,", "")
                    runCatching { Base64.decode(base64Part, Base64.DEFAULT) }.getOrNull()
                  } else {
                    item.receiptUri
                  }
                }

                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LightSurfaceVariant),
                  contentAlignment = Alignment.Center
                ) {
                  AsyncImage(
                    model = imageModel,
                    contentDescription = "Payment Screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
              }

              Spacer(modifier = Modifier.height(12.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                OutlinedButton(
                  onClick = {
                    onRejectSubscription(item.userId)
                    Toast.makeText(context, "Subscription request rejected for ${item.userName}", Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = OutflowRed)
                ) {
                  Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Reject", fontSize = 12.sp)
                }

                Button(
                  onClick = {
                    onApproveSubscription(item.userId)
                    Toast.makeText(context, "Approved! BirrFlow Pro activated for ${item.userName}!", Toast.LENGTH_LONG).show()
                  },
                  modifier = Modifier.weight(1.5f),
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = InflowGreen)
                ) {
                  Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Approve & Activate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}