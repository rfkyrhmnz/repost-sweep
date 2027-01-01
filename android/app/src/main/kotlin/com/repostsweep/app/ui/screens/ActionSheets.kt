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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.ui.components.UnreelLogoMark
import com.repostsweep.app.ui.components.formatCountDisplay
import com.repostsweep.app.ui.theme.AuroraBorder
import com.repostsweep.app.ui.theme.AuroraElevated
import com.repostsweep.app.ui.theme.AuroraMidnight
import com.repostsweep.app.ui.theme.AuroraMint
import com.repostsweep.app.ui.theme.AuroraMintSoft
import com.repostsweep.app.ui.theme.AuroraSurface
import com.repostsweep.app.ui.theme.InkPrimary
import com.repostsweep.app.ui.theme.InkSecondary
import com.repostsweep.app.ui.theme.UnreelCobalt
import com.repostsweep.app.ui.theme.UnreelCobaltSoft
import com.repostsweep.app.ui.theme.UnreelCoral
import com.repostsweep.app.ui.theme.UnreelCyan

/**
 * Connect TikTok Bottom Sheet (QR Code, Google/Facebook/All, Phone/Email, or 1,000 -> 0 Demo Mode).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectTikTokSheet(
  onDismiss: () -> Unit,
  onSelectMethod: (LoginMethod) -> Unit,
  onEnterDemoMode: () -> Unit
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = AuroraSurface,
    contentColor = InkPrimary
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        UnreelLogoMark(size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column {
          Text(
            text = "Hubungkan Akun TikTok",
            color = InkPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
          )
          Text(
            text = "Login aman langsung di halaman resmi tiktok.com",
            color = InkSecondary,
            fontSize = 12.sp
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      LoginOptionItem(
        icon = Icons.Rounded.QrCode2,
        title = LoginMethod.QR_CODE.title,
        subtitle = "Scan QR dari aplikasi TikTok (tercepat & praktis)",
        badge = "Tercepat",
        highlighted = true,
        onClick = {
          onDismiss()
          onSelectMethod(LoginMethod.QR_CODE)
        }
      )

      LoginOptionItem(
        icon = Icons.Rounded.Public,
        title = LoginMethod.ALL_OPTIONS.title,
        subtitle = "Masuk via Google, Facebook, LINE, Apple, atau QR",
        badge = null,
        highlighted = false,
        onClick = {
          onDismiss()
          onSelectMethod(LoginMethod.ALL_OPTIONS)
        }
      )

      LoginOptionItem(
        icon = Icons.Rounded.PhoneIphone,
        title = LoginMethod.PHONE_OR_EMAIL.title,
        subtitle = "Masuk memakai email, nomor HP, atau username",
        badge = null,
        highlighted = false,
        onClick = {
          onDismiss()
          onSelectMethod(LoginMethod.PHONE_OR_EMAIL)
        }
      )

      Spacer(Modifier.height(4.dp))
      HorizontalDivider(color = AuroraBorder)
      Spacer(Modifier.height(2.dp))

      OutlinedButton(
        onClick = {
          onDismiss()
          onEnterDemoMode()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AuroraBorder)
      ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = UnreelCyan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Coba Mode Demo (Animasi 1,000 → 0)", color = InkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
      }
    }
  }
}

@Composable
private fun LoginOptionItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  badge: String?,
  highlighted: Boolean,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(if (highlighted) UnreelCobaltSoft else AuroraElevated)
      .border(
        width = 1.dp,
        color = if (highlighted) UnreelCyan.copy(alpha = 0.55f) else AuroraBorder,
        shape = RoundedCornerShape(18.dp)
      )
      .clickable(onClick = onClick)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(RoundedCornerShape(13.dp))
        .background(
          if (highlighted) Brush.linearGradient(listOf(UnreelCobalt, UnreelCyan))
          else Brush.linearGradient(listOf(AuroraSurface, AuroraSurface))
        ),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (highlighted) AuroraMidnight else UnreelCyan,
        modifier = Modifier.size(22.dp)
      )
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        if (badge != null) {
          Spacer(Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(UnreelCyan)
              .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(badge, color = AuroraMidnight, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
          }
        }
      }
      Spacer(Modifier.height(2.dp))
      Text(subtitle, color = InkSecondary, fontSize = 12.sp)
    }
    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkSecondary)
  }
}

@Composable
fun ConfirmDeleteAllDialog(
  count: Int,
  dryRun: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = AuroraSurface,
    titleContentColor = InkPrimary,
    textContentColor = InkSecondary,
    title = {
      Text(
        text = if (dryRun) "Mulai Simulasi Delete All?" else "Hapus ${formatCountDisplay(count)} Repost?",
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
      )
    },
    text = {
      Text(
        text = if (dryRun) {
          "Mode Simulasi aktif. Unreel akan menampilkan animasi hitung mundur ${formatCountDisplay(count)} → 0 tanpa benar-benar menghapus repost di akunmu."
        } else {
          "Unreel akan menghapus ${formatCountDisplay(count)} repost secara otomatis dengan jeda anti-limit dan hitung mundur langsung hingga 0. Kamu bisa Jeda atau Berhenti kapan saja."
        },
        fontSize = 13.5.sp,
        lineHeight = 20.sp
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (dryRun) UnreelCobalt else UnreelCoral)
      ) {
        Text(
          text = if (dryRun) "Mulai Simulasi" else "Ya, Hapus Semua",
          color = Color.White,
          fontWeight = FontWeight.Bold
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Batal", color = InkSecondary)
      }
    }
  )
}

@Composable
fun CleanCompleteDialog(
  cleanedCount: Int,
  username: String?,
  dryRun: Boolean,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = AuroraSurface,
    titleContentColor = InkPrimary,
    textContentColor = InkSecondary,
    icon = {
      Box(
        modifier = Modifier
          .size(62.dp)
          .clip(CircleShape)
          .background(AuroraMintSoft),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = AuroraMint,
          modifier = Modifier.size(38.dp)
        )
      }
    },
    title = {
      Text(
        text = if (dryRun) "Simulasi Selesai — 0 Tersisa!" else "Semua Repost Sudah Bersih!",
        fontWeight = FontWeight.ExtraBold,
        fontSize = 19.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
      )
    },
    text = {
      val handle = username?.takeIf { it.isNotBlank() }?.let { " pada akun @$it" } ?: ""
      Text(
        text = "${formatCountDisplay(cleanedCount)} video repost berhasil dibersihkan$handle tanpa sisa (0 tersisa).",
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
      )
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AuroraMint, contentColor = AuroraMidnight)
      ) {
        Text("Oke, Mantap!", fontWeight = FontWeight.ExtraBold)
      }
    }
  )
}

@Composable
fun ConfirmLogoutDialog(
  username: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = AuroraSurface,
    titleContentColor = InkPrimary,
    textContentColor = InkSecondary,
    title = { Text("Keluar dari @$username?", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
    text = {
      Text(
        text = "Semua cookies sesi TikTok, cache WebView, dan data lokal di Unreel akan dibersihkan secara menyeluruh.",
        fontSize = 13.5.sp,
        lineHeight = 20.sp
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = UnreelCoral)
      ) {
        Text("Log Out", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Batal", color = InkSecondary)
      }
    }
  )
}
