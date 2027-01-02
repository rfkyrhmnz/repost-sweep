package com.repostsweep.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassCard
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.ObsidianSurface
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.PlusJakartaSans
import com.repostsweep.app.ui.theme.VioletBright
import com.repostsweep.app.ui.theme.VioletPrimary
import com.repostsweep.app.ui.theme.WarmAmber
import com.repostsweep.app.ui.theme.WarmAmberSoft

/**
 * Refined Obsidian-Violet Browser Chrome Header for TikTok Login, live view, and CAPTCHA resolution.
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
      .background(ObsidianSurface)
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
          .background(GlassCard)
          .border(1.dp, GlassBorder, CircleShape)
          .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = InkPure, modifier = Modifier.size(18.dp))
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonMint, modifier = Modifier.size(12.dp))
          Spacer(Modifier.width(5.dp))
          Text(
            text = "tiktok.com",
            color = InkPure,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
          )
        }
        val subtitle = when {
          state.authState == AuthState.LOGGING_IN && state.activeLoginMethod == LoginMethod.QR_CODE ->
            "Scan QR dari aplikasi TikTok di perangkat lain"
          state.authState == AuthState.LOGGING_IN ->
            "Login aman — Unreel tidak melihat password-mu"
          else -> "Browser sesi TikTok langsung"
        }
        Text(
          text = subtitle,
          color = InkMuted,
          fontFamily = PlusJakartaSans,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (state.authState == AuthState.LOGGING_IN) {
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(Brush.horizontalGradient(listOf(VioletPrimary, VioletBright)))
              .border(1.dp, Color(0x40FFFFFF), CircleShape)
              .clickable(onClick = onVerifyLoginNow)
              .padding(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text(
                text = "Selesai",
                color = Color.White,
                fontFamily = PlusJakartaSans,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        } else {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(GlassCard)
              .border(1.dp, GlassBorder, CircleShape)
              .clickable(onClick = onReload),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Muat Ulang", tint = InkPure, modifier = Modifier.size(18.dp))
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
    } else {
      HorizontalDivider(color = GlassBorder)
    }

    if (state.mode == EngineMode.CAPTCHA_PAUSED) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(WarmAmberSoft)
          .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Selesaikan verifikasi di bawah lalu ketuk Lanjutkan.",
            color = Color(0xFFFDE68A),
            fontFamily = PlusJakartaSans,
            fontSize = 11.5.sp
          )
        }
        Spacer(Modifier.width(8.dp))
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(WarmAmber)
            .clickable(onClick = onResumeAfterCaptcha)
            .padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
          Text(
            text = "Lanjutkan",
            color = ObsidianBlack,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp
          )
        }
      }
    }
  }
}
