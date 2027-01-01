package com.repostsweep.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.ui.theme.BorderStrong
import com.repostsweep.app.ui.theme.BorderSubtle
import com.repostsweep.app.ui.theme.ElectricViolet
import com.repostsweep.app.ui.theme.ObsidianBg
import com.repostsweep.app.ui.theme.SurfaceDark
import com.repostsweep.app.ui.theme.SurfaceElevated
import com.repostsweep.app.ui.theme.TextMuted
import com.repostsweep.app.ui.theme.TextPrimary
import com.repostsweep.app.ui.theme.TextSecondary
import com.repostsweep.app.ui.theme.TikTokCyan
import com.repostsweep.app.ui.theme.TikTokCyanSoft
import com.repostsweep.app.ui.theme.TikTokRose
import com.repostsweep.app.ui.theme.TikTokRoseSoft

@Composable
fun LoginScreen(
  onSelectLoginMethod: (LoginMethod) -> Unit,
  onEnterDemoMode: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
  ) {
    // Subtle ambient top radial glow
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(260.dp)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              TikTokCyan.copy(alpha = 0.09f),
              TikTokRose.copy(alpha = 0.05f),
              Color.Transparent
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Spacer(Modifier.height(10.dp))

      // Brand Emblem
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(RoundedCornerShape(20.dp))
          .background(
            Brush.linearGradient(listOf(TikTokCyan, ElectricViolet, TikTokRose))
          )
          .padding(2.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(SurfaceDark),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteSweep,
          contentDescription = "RepostSweep",
          tint = TikTokCyan,
          modifier = Modifier.size(34.dp)
        )
      }

      Spacer(Modifier.height(16.dp))

      Text(
        text = "RepostSweep",
        color = TextPrimary,
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Scan seluruh video repost TikTok kamu dan bersihkan otomatis dengan progress live.",
        color = TextSecondary,
        fontSize = 13.5.sp,
        textAlign = TextAlign.Center,
        lineHeight = 20.sp,
        modifier = Modifier.padding(horizontal = 8.dp)
      )

      Spacer(Modifier.height(18.dp))

      // Trust Highlights
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        TrustPill(Icons.Rounded.Lock, "100% Lokal", Modifier.weight(1f))
        TrustPill(Icons.Rounded.Shield, "Anti-Limit", Modifier.weight(1f))
        TrustPill(Icons.Rounded.Speed, "Live Counter", Modifier.weight(1f))
      }

      Spacer(Modifier.height(26.dp))

      // Section Title
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Masuk ke Akun TikTok",
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp
        )
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Pilih cara login resmi TikTok. Kredensial kamu hanya diproses langsung di halaman resmi TikTok.",
        color = TextMuted,
        fontSize = 12.sp,
        modifier = Modifier.fillMaxWidth()
      )

      Spacer(Modifier.height(14.dp))

      // 1. Featured QR Code Login Option
      LoginOptionCard(
        icon = Icons.Rounded.QrCode2,
        title = LoginMethod.QR_CODE.title,
        subtitle = LoginMethod.QR_CODE.subtitle,
        badge = LoginMethod.QR_CODE.badge,
        highlighted = true,
        accentColor = TikTokCyan,
        onClick = { onSelectLoginMethod(LoginMethod.QR_CODE) }
      )

      Spacer(Modifier.height(10.dp))

      // 2. Phone / Email / Username Login
      LoginOptionCard(
        icon = Icons.Rounded.PhoneIphone,
        title = LoginMethod.PHONE_OR_EMAIL.title,
        subtitle = LoginMethod.PHONE_OR_EMAIL.subtitle,
        badge = null,
        highlighted = false,
        accentColor = TikTokRose,
        onClick = { onSelectLoginMethod(LoginMethod.PHONE_OR_EMAIL) }
      )

      Spacer(Modifier.height(10.dp))

      // 3. Google / Facebook / All TikTok Login Providers
      LoginOptionCard(
        icon = Icons.Rounded.Public,
        title = LoginMethod.ALL_OPTIONS.title,
        subtitle = LoginMethod.ALL_OPTIONS.subtitle,
        badge = null,
        highlighted = false,
        accentColor = ElectricViolet,
        onClick = { onSelectLoginMethod(LoginMethod.ALL_OPTIONS) }
      )

      Spacer(Modifier.height(22.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderSubtle)
        Text(
          text = "  atau coba dulu  ",
          color = TextMuted,
          fontSize = 11.5.sp
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = BorderSubtle)
      }

      Spacer(Modifier.height(14.dp))

      OutlinedButton(
        onClick = onEnterDemoMode,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderStrong)
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = TikTokCyan,
          modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Mode Demo (Simulasi 1.000 Repost → 0)",
          color = TextPrimary,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )
      }

      Spacer(Modifier.height(18.dp))

      Text(
        text = "RepostSweep tidak menyimpan password TikTok kamu. Kamu bisa Log Out kapan saja untuk menghapus semua sesi cookie dari perangkat.",
        color = TextMuted,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        lineHeight = 16.sp
      )
    }
  }
}

@Composable
private fun TrustPill(
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(SurfaceDark)
      .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
      .padding(vertical = 8.dp, horizontal = 6.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = TikTokCyan,
      modifier = Modifier.size(14.dp)
    )
    Spacer(Modifier.width(5.dp))
    Text(
      text = label,
      color = TextSecondary,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold
    )
  }
}

@Composable
private fun LoginOptionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  badge: String?,
  highlighted: Boolean,
  accentColor: Color,
  onClick: () -> Unit
) {
  val borderColor = if (highlighted) TikTokCyan.copy(alpha = 0.55f) else BorderSubtle
  val bgColor = if (highlighted) SurfaceElevated else SurfaceDark

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(bgColor)
      .border(1.dp, borderColor, RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(accentColor.copy(alpha = 0.15f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accentColor,
        modifier = Modifier.size(24.dp)
      )
    }

    Spacer(Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = title,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
        if (badge != null) {
          Spacer(Modifier.width(7.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(TikTokCyanSoft)
              .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(
              text = badge,
              color = TikTokCyan,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        color = TextSecondary,
        fontSize = 12.sp
      )
    }

    Icon(
      imageVector = Icons.Rounded.ChevronRight,
      contentDescription = null,
      tint = if (highlighted) TikTokCyan else TextMuted,
      modifier = Modifier.size(22.dp)
    )
  }
}
