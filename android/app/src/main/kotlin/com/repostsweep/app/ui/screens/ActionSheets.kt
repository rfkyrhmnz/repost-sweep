package com.repostsweep.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.ui.components.DarkGlassPillButton
import com.repostsweep.app.ui.components.UnreelLogoMark
import com.repostsweep.app.ui.components.formatCountDisplay
import com.repostsweep.app.ui.theme.GlassBorder
import com.repostsweep.app.ui.theme.GlassCardSolid
import com.repostsweep.app.ui.theme.GlassElevated
import com.repostsweep.app.ui.theme.GlassTopSpecular
import com.repostsweep.app.ui.theme.GlassVioletRim
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPure
import com.repostsweep.app.ui.theme.InkSoft
import com.repostsweep.app.ui.theme.MagentaSpark
import com.repostsweep.app.ui.theme.NeonMint
import com.repostsweep.app.ui.theme.NeonMintSoft
import com.repostsweep.app.ui.theme.ObsidianBlack
import com.repostsweep.app.ui.theme.OrchidGlow
import com.repostsweep.app.ui.theme.PlusJakartaSans
import com.repostsweep.app.ui.theme.RoseDanger
import com.repostsweep.app.ui.theme.RoseDangerSoft
import com.repostsweep.app.ui.theme.VioletBright
import com.repostsweep.app.ui.theme.VioletPrimary
import com.repostsweep.app.ui.theme.VioletSoft

/**
 * Refined Obsidian-Violet Connect TikTok Bottom Sheet (QR Code, All Options, Phone/Email, Demo).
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
    containerColor = Color(0xFF100D1D),
    contentColor = InkPure,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 12.dp, bottom = 14.dp)
          .width(40.dp)
          .height(4.dp)
          .clip(CircleShape)
          .background(Color(0x38FFFFFF))
      )
    }
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 30.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        UnreelLogoMark(size = 40.dp, showBadgeBg = true)
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Hubungkan Akun TikTok",
            color = InkPure,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            letterSpacing = (-0.4).sp
          )
          Text(
            text = "Pilih metode masuk langsung di halaman resmi tiktok.com",
            color = InkSoft,
            fontFamily = PlusJakartaSans,
            fontSize = 12.sp
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      LoginOptionItem(
        icon = Icons.Rounded.QrCode2,
        title = LoginMethod.QR_CODE.title,
        subtitle = "Scan QR dari aplikasi TikTok (paling cepat & praktis)",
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

      Spacer(Modifier.height(2.dp))
      HorizontalDivider(color = GlassBorder)
      Spacer(Modifier.height(2.dp))

      DarkGlassPillButton(
        text = "Coba Mode Simulasi (1,000 → 0)",
        onClick = {
          onDismiss()
          onEnterDemoMode()
        },
        leadingIcon = {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = OrchidGlow, modifier = Modifier.size(18.dp))
        }
      )

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = InkMuted, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(5.dp))
        Text(
          text = "Password tidak pernah disimpan atau dikirim ke server luar",
          color = InkMuted,
          fontFamily = PlusJakartaSans,
          fontSize = 11.sp
        )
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
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.98f else 1f, tween(90), label = "optScale")
  val shape = RoundedCornerShape(18.dp)

  Row(
    modifier = Modifier
      .scale(scale)
      .fillMaxWidth()
      .clip(shape)
      .background(if (highlighted) VioletSoft else GlassElevated)
      .border(
        width = 1.dp,
        brush = if (highlighted) {
          Brush.verticalGradient(listOf(OrchidGlow.copy(alpha = 0.72f), GlassVioletRim.copy(alpha = 0.30f)))
        } else {
          Brush.verticalGradient(listOf(GlassTopSpecular, Color(0x10FFFFFF)))
        },
        shape = shape
      )
      .clickable(interactionSource = interaction, indication = null, onClick = onClick)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(RoundedCornerShape(13.dp))
        .background(
          if (highlighted) Brush.linearGradient(listOf(VioletPrimary, MagentaSpark))
          else Brush.linearGradient(listOf(GlassCardSolid, GlassCardSolid))
        )
        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(13.dp)),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (highlighted) Color.White else OrchidGlow,
        modifier = Modifier.size(22.dp)
      )
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = title,
          color = InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
        if (badge != null) {
          Spacer(Modifier.width(7.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(Brush.horizontalGradient(listOf(VioletPrimary, VioletBright)))
              .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(
              text = badge,
              color = Color.White,
              fontFamily = PlusJakartaSans,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }
      }
      Text(
        text = subtitle,
        color = InkSoft,
        fontFamily = PlusJakartaSans,
        fontSize = 12.sp
      )
    }
    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkSoft)
  }
}

/**
 * Celebratory Bespoke Obsidian Glass Modal shown ONLY when TikTok's server confirms 0 reposts remain!
 */
@Composable
fun CleanCompleteDialog(
  cleanedCount: Int,
  username: String?,
  dryRun: Boolean,
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    val shape = RoundedCornerShape(28.dp)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .shadow(
          elevation = 28.dp,
          shape = shape,
          ambientColor = NeonMint.copy(alpha = 0.25f),
          spotColor = NeonMint.copy(alpha = 0.35f)
        )
        .clip(shape)
        .background(
          Brush.verticalGradient(listOf(Color(0xFF151226), Color(0xFF0D0A18)))
        )
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(NeonMint.copy(alpha = 0.55f), Color(0x14FFFFFF))),
          shape = shape
        )
        .padding(horizontal = 24.dp, vertical = 26.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Box(
        modifier = Modifier
          .size(74.dp)
          .clip(CircleShape)
          .background(NeonMintSoft)
          .border(1.5.dp, NeonMint.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = NeonMint,
          modifier = Modifier.size(42.dp)
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = if (dryRun) "Simulasi Selesai!" else "Semua Repost Bersih!",
          color = InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 21.sp,
          letterSpacing = (-0.5).sp,
          textAlign = TextAlign.Center
        )
        val handle = username?.takeIf { it.isNotBlank() }?.let { " di @$it" } ?: ""
        Text(
          text = "${formatCountDisplay(cleanedCount)} repost berhasil dibersihkan$handle — terverifikasi 0 tersisa di server TikTok.",
          color = InkSoft,
          style = TextStyle(
            fontFamily = PlusJakartaSans,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            fontFeatureSettings = "tnum"
          )
        )
      }

      Spacer(Modifier.height(2.dp))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .clip(CircleShape)
          .background(Brush.horizontalGradient(listOf(NeonMint, Color(0xFF34D399))))
          .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "Selesai",
          color = ObsidianBlack,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 14.5.sp
        )
      }
    }
  }
}

/**
 * Sleek Custom Obsidian Glass Logout Confirmation Dialog.
 */
@Composable
fun ConfirmLogoutDialog(
  username: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    val shape = RoundedCornerShape(26.dp)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .clip(shape)
        .background(
          Brush.verticalGradient(listOf(Color(0xFF171226), Color(0xFF0E0B1A)))
        )
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(RoseDanger.copy(alpha = 0.48f), Color(0x14FFFFFF))),
          shape = shape
        )
        .padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(RoseDangerSoft)
          .border(1.dp, RoseDanger.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(26.dp))
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = "Keluar dari @$username?",
          color = InkPure,
          fontFamily = PlusJakartaSans,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 18.sp,
          textAlign = TextAlign.Center
        )
        Text(
          text = "Semua cookies sesi TikTok, cache browser, dan data lokal di Unreel akan dibersihkan secara menyeluruh.",
          color = InkSoft,
          fontFamily = PlusJakartaSans,
          fontSize = 13.sp,
          lineHeight = 19.sp,
          textAlign = TextAlign.Center
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        DarkGlassPillButton(
          text = "Batal",
          onClick = onDismiss,
          height = 46.dp,
          modifier = Modifier.weight(1f)
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .height(46.dp)
            .clip(CircleShape)
            .background(RoseDanger)
            .clickable(onClick = onConfirm),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "Log Out",
            color = Color.White,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp
          )
        }
      }
    }
  }
}
