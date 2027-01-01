package com.repostsweep.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.ui.theme.AccentRose
import com.repostsweep.app.ui.theme.AccentRoseSoft
import com.repostsweep.app.ui.theme.AccentSky
import com.repostsweep.app.ui.theme.AccentSkySoft
import com.repostsweep.app.ui.theme.AccentViolet
import com.repostsweep.app.ui.theme.AccentVioletSoft
import com.repostsweep.app.ui.theme.BorderCard
import com.repostsweep.app.ui.theme.BrandBlue
import com.repostsweep.app.ui.theme.BrandBlueDark
import com.repostsweep.app.ui.theme.BrandBlueLight
import com.repostsweep.app.ui.theme.BrandBlueSoft
import com.repostsweep.app.ui.theme.CardWhite
import com.repostsweep.app.ui.theme.DividerLight
import com.repostsweep.app.ui.theme.InkMuted
import com.repostsweep.app.ui.theme.InkPrimary
import com.repostsweep.app.ui.theme.InkSecondary
import com.repostsweep.app.ui.theme.InputSurface
import com.repostsweep.app.ui.theme.PageCanvas
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusAmberSoft
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.StatusGreenSoft

@Composable
fun LoginScreen(
  onSelectLoginMethod: (LoginMethod) -> Unit,
  onEnterDemoMode: () -> Unit
) {
  var activeSegment by remember { mutableIntStateOf(0) } // 0 = Login TikTok, 1 = Mode Demo

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(PageCanvas)
      .verticalScroll(rememberScrollState())
  ) {
    // 1. Vibrant Curved Royal Blue Hero Banner
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(238.dp)
        .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
        .background(
          Brush.linearGradient(
            colors = listOf(BrandBlueDark, BrandBlue, BrandBlueLight)
          )
        )
    ) {
      // Soft decorative abstract background shapes
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.08f),
          radius = size.width * 0.42f,
          center = Offset(size.width * 0.88f, size.height * 0.16f)
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.06f),
          radius = size.width * 0.28f,
          center = Offset(size.width * 0.12f, size.height * 0.85f)
        )
        drawCircle(
          color = AccentSky.copy(alpha = 0.22f),
          radius = size.width * 0.22f,
          center = Offset(size.width * 0.72f, size.height * 0.78f)
        )
      }

      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .padding(horizontal = 22.dp, vertical = 18.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
                .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = "RepostSweep",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
              )
            }
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = "Selamat datang!",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = "RepostSweep",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }
          }

          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.18f))
              .padding(horizontal = 10.dp, vertical = 5.dp)
          ) {
            Text(
              text = "v2.1",
              color = Color.White,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        Spacer(Modifier.height(16.dp))

        Text(
          text = "Bersihkan semua repost TikTok kamu secara otomatis, aman & cepat.",
          color = Color.White.copy(alpha = 0.94f),
          fontSize = 14.sp,
          lineHeight = 20.sp,
          fontWeight = FontWeight.Medium
        )
      }
    }

    // 2. Overlapping Floating Pure White Login Card (like modern travel/fintech UI)
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .offset(y = (-42).dp),
      shape = RoundedCornerShape(26.dp),
      color = CardWhite,
      shadowElevation = 10.dp,
      border = BorderStroke(1.dp, BorderCard)
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        // Segmented Pill Toggle (Login TikTok | Mode Demo)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(InputSurface)
            .padding(4.dp)
        ) {
          SegmentPill(
            label = "Login TikTok",
            selected = activeSegment == 0,
            onClick = { activeSegment = 0 },
            modifier = Modifier.weight(1f)
          )
          SegmentPill(
            label = "Mode Demo",
            selected = activeSegment == 1,
            onClick = { activeSegment = 1 },
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(Modifier.height(18.dp))

        if (activeSegment == 0) {
          // Featured QR Login Row
          LoginMethodRow(
            icon = Icons.Rounded.QrCode2,
            iconBg = BrandBlueSoft,
            iconTint = BrandBlue,
            title = LoginMethod.QR_CODE.title,
            subtitle = "Scan QR langsung dari aplikasi TikTok",
            badgeText = "Tercepat",
            highlighted = true,
            onClick = { onSelectLoginMethod(LoginMethod.QR_CODE) }
          )

          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = DividerLight)
          Spacer(Modifier.height(10.dp))

          // Phone / Email / Username
          LoginMethodRow(
            icon = Icons.Rounded.PhoneIphone,
            iconBg = AccentRoseSoft,
            iconTint = AccentRose,
            title = LoginMethod.PHONE_OR_EMAIL.title,
            subtitle = "Masuk memakai akun & kode verifikasi",
            badgeText = null,
            highlighted = false,
            onClick = { onSelectLoginMethod(LoginMethod.PHONE_OR_EMAIL) }
          )

          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = DividerLight)
          Spacer(Modifier.height(10.dp))

          // Google / Facebook / All Options
          LoginMethodRow(
            icon = Icons.Rounded.Public,
            iconBg = AccentVioletSoft,
            iconTint = AccentViolet,
            title = LoginMethod.ALL_OPTIONS.title,
            subtitle = "Semua pilihan login resmi TikTok",
            badgeText = null,
            highlighted = false,
            onClick = { onSelectLoginMethod(LoginMethod.ALL_OPTIONS) }
          )

          Spacer(Modifier.height(18.dp))

          // Big Primary Royal Blue Pill Button
          Button(
            onClick = { onSelectLoginMethod(LoginMethod.QR_CODE) },
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = BrandBlue,
              contentColor = Color.White
            )
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = null,
              modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Scan Kode QR TikTok",
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp
            )
          }
        } else {
          // Mode Demo Tab Content
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(BrandBlueSoft)
              .padding(16.dp)
          ) {
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardWhite),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(22.dp)
                  )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = "Simulasi 1.000 Repost → 0",
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                  )
                  Text(
                    text = "Coba seluruh UI tanpa perlu login dulu",
                    color = InkSecondary,
                    fontSize = 12.sp
                  )
                }
              }
              Spacer(Modifier.height(12.dp))
              Text(
                text = "Lihat langsung animasi Scan, angka live countdown dari 1.000 ke 0, fitur Jeda/Stop, Export CSV & JSON, serta Log Out.",
                color = InkSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
              )
            }
          }

          Spacer(Modifier.height(16.dp))

          Button(
            onClick = onEnterDemoMode,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = BrandBlue,
              contentColor = Color.White
            )
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Mulai Mode Demo Sekarang", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
          }
        }
      }
    }

    // 3. Featured Horizontal Highlight Cards (inspired by modern showcase cards)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .offset(y = (-24).dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "Fitur Unggulan",
            color = InkPrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp
          )
          Text(
            text = "Dirancang aman, cepat, dan 100% lokal",
            color = InkSecondary,
            fontSize = 12.sp
          )
        }
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(StatusGreenSoft)
            .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text("100% Lokal", color = StatusGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(Modifier.height(12.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        FeatureShowcaseCard(
          accentBg = AccentSkySoft,
          accentColor = BrandBlue,
          icon = Icons.Rounded.Radar,
          tag = "Auto Scan",
          title = "Hitung Total Repost",
          subtitle = "Pindai semua video repost hingga 1.000+ sekaligus."
        )
        FeatureShowcaseCard(
          accentBg = StatusAmberSoft,
          accentColor = StatusAmber,
          icon = Icons.Rounded.Timer,
          tag = "1.000 → 0",
          title = "Live Countdown",
          subtitle = "Pantau angka turun real-time lengkap dengan ETA."
        )
        FeatureShowcaseCard(
          accentBg = StatusGreenSoft,
          accentColor = StatusGreen,
          icon = Icons.Rounded.Shield,
          tag = "Anti-Limit",
          title = "Aman & Export",
          subtitle = "Jeda acak manusiawi, auto-pause CAPTCHA & CSV."
        )
      }

      Spacer(Modifier.height(16.dp))

      Text(
        text = "Kredensial TikTok hanya berjalan langsung di halaman resmi TikTok. Kamu bisa Log Out kapan saja untuk menghapus semua sesi.",
        color = InkMuted,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(horizontal = 24.dp)
      )
      Spacer(Modifier.height(20.dp))
    }
  }
}

@Composable
private fun SegmentPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(CircleShape)
      .background(if (selected) BrandBlue else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(vertical = 10.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = if (selected) Color.White else InkSecondary,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp
    )
  }
}

@Composable
private fun LoginMethodRow(
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  title: String,
  subtitle: String,
  badgeText: String?,
  highlighted: Boolean,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(if (highlighted) BrandBlueSoft.copy(alpha = 0.55f) else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(RoundedCornerShape(13.dp))
        .background(iconBg),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = iconTint,
        modifier = Modifier.size(23.dp)
      )
    }

    Spacer(Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = title,
          color = InkPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
        if (badgeText != null) {
          Spacer(Modifier.width(6.dp))
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(StatusAmberSoft)
              .padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(2.dp))
            Text(badgeText, color = StatusAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        color = InkSecondary,
        fontSize = 12.sp
      )
    }

    Icon(
      imageVector = Icons.Rounded.ChevronRight,
      contentDescription = null,
      tint = if (highlighted) BrandBlue else InkMuted,
      modifier = Modifier.size(22.dp)
    )
  }
}

@Composable
private fun FeatureShowcaseCard(
  accentBg: Color,
  accentColor: Color,
  icon: ImageVector,
  tag: String,
  title: String,
  subtitle: String
) {
  Card(
    modifier = Modifier.width(172.dp),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    border = BorderStroke(1.dp, BorderCard)
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(78.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(accentBg),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentColor,
          modifier = Modifier.size(34.dp)
        )
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .clip(CircleShape)
            .background(CardWhite)
            .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
          Text(tag, color = accentColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        }
      }
      Spacer(Modifier.height(10.dp))
      Text(title, color = InkPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
      Spacer(Modifier.height(2.dp))
      Text(subtitle, color = InkSecondary, fontSize = 11.5.sp, lineHeight = 16.sp)
    }
  }
}
