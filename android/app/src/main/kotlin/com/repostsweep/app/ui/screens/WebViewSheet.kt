package com.repostsweep.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassElevated
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.MagentaSpark
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.VioletPrimary
import com.repostsweep.app.ui.theme.WarmAmber
import com.repostsweep.app.ui.theme.WarmAmberSoft

/**
 * Obsidian-Violet WebView header for official TikTok Login, live check, and manual CAPTCHA resolution.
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
      .background(ObsidianBlack)
      .statusBarsPadding()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(GlassElevated)
          .border(1.dp, GlassBorder, CircleShape)
          .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = InkPure, modifier = Modifier.size(19.dp))
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 8.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonMint, modifier = Modifier.size(13.dp))
          Spacer(Modifier.width(5.dp))
          Text("tiktok.com", color = InkPure, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
        }
        Text("Unreel tidak pernah melihat password kamu", color = InkMuted, fontSize = 11.sp)
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (state.authState == AuthState.LOGGING_IN) {
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(Brush.horizontalGradient(listOf(VioletPrimary, MagentaSpark)))
              .clickable(onClick = onVerifyLoginNow)
              .padding(horizontal = 11.dp, vertical = 7.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("Selesai", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
          }
        } else {
          IconButton(onClick = onReload) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Muat Ulang", tint = InkPure, modifier = Modifier.size(20.dp))
          }
        }
      }
    }

    if (state.webViewLoading) {
      LinearProgressIndicator(
        modifier = Modifier
          .fillMaxWidth()
          .height(2.5.dp),
        color = OrchidGlow,
        trackColor = Color.Transparent
      )
    }

    if (state.mode == EngineMode.CAPTCHA_PAUSED) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(WarmAmberSoft)
          .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Selesaikan verifikasi di bawah lalu ketuk Lanjutkan.",
            color = Color(0xFFFDE68A),
            fontSize = 11.5.sp
          )
        }
        Spacer(Modifier.width(8.dp))
        Button(
          onClick = onResumeAfterCaptcha,
          shape = RoundedCornerShape(99.dp),
          colors = ButtonDefaults.buttonColors(containerColor = WarmAmber, contentColor = ObsidianBlack),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Lanjutkan", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }
    }
  }
}
