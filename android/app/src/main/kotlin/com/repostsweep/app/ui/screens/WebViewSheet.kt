package com.repostsweep.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.theme.BrandBlue
import com.repostsweep.app.ui.theme.BrandBlueSoft
import com.repostsweep.app.ui.theme.CardWhite
import com.repostsweep.app.ui.theme.DividerLight
import com.repostsweep.app.ui.theme.InkPrimary
import com.repostsweep.app.ui.theme.InkSecondary
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusAmberSoft

/**
 * Clean light-mode header chrome rendered above the embedded TikTok WebView
 * during QR Code Login, Phone/Email/Google Login, CAPTCHA verification, or Live Browser inspection.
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
      .background(CardWhite)
      .statusBarsPadding()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(onClick = onClose) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Tutup",
          tint = InkPrimary
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = state.webViewTitle,
          color = InkPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 14.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = if (state.authState == AuthState.LOGGING_IN) {
            "Otomatis masuk ke Dashboard setelah login selesai"
          } else {
            state.webViewUrl.ifEmpty { "https://www.tiktok.com" }
          },
          color = InkSecondary,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      if (state.authState == AuthState.LOGGING_IN) {
        Button(
          onClick = onVerifyLoginNow,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(4.dp))
          Text("Lanjut", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }

      IconButton(onClick = onReload) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "Muat ulang",
          tint = BrandBlue
        )
      }
    }

    if (state.webViewLoading) {
      LinearProgressIndicator(
        modifier = Modifier
          .fillMaxWidth()
          .height(2.5.dp),
        color = BrandBlue,
        trackColor = BrandBlueSoft
      )
    }

    // Contextual QR login guide
    if (state.authState == AuthState.LOGGING_IN && state.activeLoginMethod == LoginMethod.QR_CODE) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(BrandBlueSoft)
          .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Rounded.QrCodeScanner,
          contentDescription = null,
          tint = BrandBlue,
          modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = "Scan QR dari TikTok (Profil → ☰ → Kode QR saya → ikon Scan). Jika TikTok meminta verifikasi 1x untuk perangkat baru, selesaikan dulu lalu otomatis masuk ke Scan Repost.",
          color = InkPrimary,
          fontSize = 11.5.sp,
          lineHeight = 16.sp
        )
      }
    }

    // Contextual CAPTCHA verification banner
    if (state.mode == EngineMode.CAPTCHA_PAUSED) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(StatusAmberSoft)
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = StatusAmber,
            modifier = Modifier.size(18.dp)
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Selesaikan puzzle verifikasi TikTok di bawah, lalu tekan Lanjutkan.",
            color = InkPrimary,
            fontSize = 11.5.sp
          )
        }
        Spacer(Modifier.width(8.dp))
        Button(
          onClick = onResumeAfterCaptcha,
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.buttonColors(containerColor = StatusAmber, contentColor = Color.White),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Text("Lanjutkan", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
      }
    }

    HorizontalDivider(color = DividerLight)
  }
}
