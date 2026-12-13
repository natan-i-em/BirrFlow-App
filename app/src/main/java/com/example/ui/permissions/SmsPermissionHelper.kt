package com.example.ui.permissions

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InflowGreen
import com.example.ui.theme.PaletteDeepNavy
import com.example.ui.theme.PalettePeriwinkle
import com.example.ui.theme.PaletteSteelBlue
import com.example.ui.theme.PaletteWarmCream
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.rememberMultiplePermissionsState

/**
 * Accompanist permission helper for monitoring banking transaction SMS and push notifications.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun rememberSmsPermissionsState(): MultiplePermissionsState {
  val permissions = remember {
    buildList {
      add(Manifest.permission.READ_SMS)
      add(Manifest.permission.RECEIVE_SMS)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }
  return rememberMultiplePermissionsState(permissions = permissions)
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SmsPermissionCard(
  permissionState: MultiplePermissionsState,
  onPermissionGranted: () -> Unit,
  modifier: Modifier = Modifier
) {
  val allGranted = permissionState.allPermissionsGranted

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(PaletteDeepNavy)
      .border(
        width = 1.dp,
        color = if (allGranted) InflowGreen.copy(alpha = 0.5f) else PaletteSteelBlue,
        shape = RoundedCornerShape(20.dp)
      )
      .padding(18.dp)
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(if (allGranted) InflowGreen.copy(alpha = 0.15f) else PaletteSteelBlue.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (allGranted) Icons.Filled.CheckCircle else Icons.Filled.Security,
              contentDescription = "Permission Status",
              tint = if (allGranted) InflowGreen else PalettePeriwinkle,
              modifier = Modifier.size(20.dp)
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Column {
            Text(
              text = if (allGranted) "SMS & Notification Active" else "SMS & Notification Permission Required",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (allGranted) InflowGreen else PaletteWarmCream
            )
            Text(
              text = "Tracking SMS and live transaction notifications",
              style = MaterialTheme.typography.bodySmall,
              color = PalettePeriwinkle
            )
          }
        }
      }

      if (!allGranted) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "BirrFlow automatically reads incoming bank messages and sends instant notifications for new transactions and budget alerts.",
          style = MaterialTheme.typography.bodySmall,
          color = PaletteWarmCream.copy(alpha = 0.85f),
          lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        ElevatedButton(
          onClick = {
            permissionState.launchMultiplePermissionRequest()
            if (permissionState.allPermissionsGranted) {
              onPermissionGranted()
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag("request_sms_permission_accompanist_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.elevatedButtonColors(
            containerColor = PaletteSteelBlue,
            contentColor = PaletteWarmCream
          )
        ) {
          Icon(Icons.Filled.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Enable Live SMS & Notifications", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
