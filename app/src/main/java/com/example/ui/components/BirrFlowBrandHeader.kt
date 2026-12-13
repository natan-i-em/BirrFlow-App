package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrandCharcoal
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandIvory
import com.example.ui.theme.BrandLightGray

@Composable
fun BirrFlowBrandLogo(
  modifier: Modifier = Modifier,
  showTagline: Boolean = true
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
  ) {
    // Luxury Gold "BF" Squircle Monogram Badge (Matching App Icon)
    Box(
      modifier = Modifier
        .size(42.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(BrandCharcoal)
        .border(1.5.dp, BrandGold, RoundedCornerShape(10.dp))
        .padding(6.dp),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        painter = painterResource(id = R.drawable.ic_birrflow_monogram),
        contentDescription = "BirrFlow Monogram Logo",
        tint = BrandGold,
        modifier = Modifier.fillMaxSize()
      )
    }

    Spacer(modifier = Modifier.width(10.dp))

    Column {
      Text(
        text = "Pecuno",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Serif,
        color = BrandIvory,
        letterSpacing = 0.5.sp
      )
      if (showTagline) {
        Text(
          text = "YOUR MONEY • YOUR FLOW",
          style = MaterialTheme.typography.labelSmall,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp,
          color = BrandGold
        )
      }
    }
  }
}

@Composable
fun BirrFlowLoadingComponent(
  modifier: Modifier = Modifier,
  loadingText: String = "Syncing Financial Intelligence..."
) {
  val infiniteTransition = rememberInfiniteTransition(label = "pulse_loading")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.92f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "scale"
  )
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.6f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "alpha"
  )

  Column(
    modifier = modifier.padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .size(72.dp)
        .scale(pulseScale)
        .alpha(pulseAlpha)
        .clip(RoundedCornerShape(18.dp))
        .background(BrandCharcoal)
        .border(2.dp, BrandGold, RoundedCornerShape(18.dp))
        .padding(12.dp),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        painter = painterResource(id = R.drawable.ic_birrflow_monogram),
        contentDescription = "BirrFlow Loading Monogram",
        tint = BrandGold,
        modifier = Modifier.fillMaxSize()
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Text(
      text = loadingText,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = BrandLightGray
    )
  }
}
