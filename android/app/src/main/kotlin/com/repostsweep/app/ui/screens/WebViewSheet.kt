package com.repostsweep.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.theme.OledBlack
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusAmberSoft
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.SurfaceElevated
import com.repostsweep.app.ui.theme.TextMuted
import com.repostsweep.app.ui.theme.TextOffWhite
import com.repostsweep.app.ui.theme.VioletGlow

/**
 * Sleek OLED Dark WebView chrome matching the clean `🔒 tiktok.com` +
 * "RepostSweep never sees your password" header from the reference flow.
 */
@Composable
fun WebViewChromeHeader(
  state: SweepUiState,
  onReload: () -> Unit,
  onClose: () -> Unit,
  onVerifyLoginNow: () -> Unit,
  onResumeAfterCaptcha: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(OledBlack)
      .statusBarsPadding()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      // Circular Dark Close Button
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(SurfaceElevated)
          .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Tutup",
          tint = TextOffWhite,
          modifier = Modifier.size(19.dp)
        )
      }

      // Centered Lock + tiktok.com + Privacy Subtitle
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = StatusGreen,
            modifier = Modifier.size(13.dp)
          )
          Spacer(Modifier.width(5.dp))
          Text(
            text = "tiktok.com",
            color = TextOffWhite,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.5.sp
          )
        }
        Text(
          text = "RepostSweep never sees your password",
          color = TextMuted,
          fontSize = 11.sp
        )
      }

      // Right Action: Check Login or Reload
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (state.authState == AuthState.LOGGING_IN) {
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(VioletGlow)
              .clickable(onClick = onVerifyLoginNow)
              .padding(horizontal = 10.dp, vertical = 7.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(3.dp))
              Text("Done", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
          }
        } else {
          IconButton(onClick = onReload) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Reload",
              tint = TextOffWhite,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    }

    if (state.webViewLoading) {
      LinearProgressIndicator(
        modifier = Modifier
          .fillMaxWidth()
          .height(2.5.dp),
        color = VioletGlow,
        trackColor = Color.Transparent
      )
    }

    if (state.mode == EngineMode.CAPTCHA_PAUSED) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(StatusAmberSoft)
          .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Selesaikan verifikasi di bawah lalu klik Lanjutkan.",
            color = Color(0xFFFDE68A),
            fontSize = 11.5.sp
          )
        }
        Spacer(Modifier.width(8.dp))
        Button(
          onClick = onResumeAfterCaptcha,
          shape = RoundedCornerShape(99.dp),
          colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = OledBlack),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Lanjutkan", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }
    }
  }
}
