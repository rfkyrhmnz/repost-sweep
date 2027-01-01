package com.repostsweep.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.repostsweep.app.model.AuthState
import com.repostsweep.app.model.DelayPreset
import com.repostsweep.app.model.LogEntry
import com.repostsweep.app.model.LogLevel
import com.repostsweep.app.model.LoginMethod
import com.repostsweep.app.model.RepostRecord
import com.repostsweep.app.model.RepostStatus
import com.repostsweep.app.model.SweepUiState
import com.repostsweep.app.ui.components.formatCountDisplay
import com.repostsweep.app.ui.theme.AccentRose
import com.repostsweep.app.ui.theme.AccentRoseSoft
import com.repostsweep.app.ui.theme.BorderHairline
import com.repostsweep.app.ui.theme.MosaicBurgundy
import com.repostsweep.app.ui.theme.OledBlack
import com.repostsweep.app.ui.theme.StatusAmber
import com.repostsweep.app.ui.theme.StatusAmberSoft
import com.repostsweep.app.ui.theme.StatusGreen
import com.repostsweep.app.ui.theme.StatusGreenSoft
import com.repostsweep.app.ui.theme.SurfaceCard
import com.repostsweep.app.ui.theme.SurfaceElevated
import com.repostsweep.app.ui.theme.TextMuted
import com.repostsweep.app.ui.theme.TextOffWhite
import com.repostsweep.app.ui.theme.TextSecondary
import com.repostsweep.app.ui.theme.VioletGlow
import com.repostsweep.app.ui.theme.VioletSoft
import kotlin.math.roundToInt

/**
 * Connect TikTok Bottom Sheet (QR Code, Phone/Email, Google/Facebook/All, or Demo Mode).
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
    containerColor = SurfaceCard,
    contentColor = TextOffWhite
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = "Connect TikTok Account",
        color = TextOffWhite,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp
      )
      Text(
        text = "Sign in langsung di halaman resmi TikTok. Password kamu tidak pernah dilihat atau disimpan.",
        color = TextSecondary,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
      )

      Spacer(Modifier.height(4.dp))

      LoginOptionItem(
        icon = Icons.Rounded.QrCode2,
        title = LoginMethod.QR_CODE.title,
        subtitle = "Scan QR dari aplikasi TikTok di HP lain",
        badge = "Fastest",
        highlighted = true,
        onClick = {
          onDismiss()
          onSelectMethod(LoginMethod.QR_CODE)
        }
      )

      LoginOptionItem(
        icon = Icons.Rounded.Public,
        title = LoginMethod.ALL_OPTIONS.title,
        subtitle = "Google, Facebook, LINE, Apple, atau QR di TikTok",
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
      HorizontalDivider(color = BorderHairline)
      Spacer(Modifier.height(2.dp))

      OutlinedButton(
        onClick = {
          onDismiss()
          onEnterDemoMode()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp),
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, BorderHairline)
      ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletGlow, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Try Demo Mode (1,000 Reposts → 0)", color = TextOffWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
      .clip(RoundedCornerShape(16.dp))
      .background(if (highlighted) VioletSoft else SurfaceElevated)
      .border(1.dp, if (highlighted) VioletGlow.copy(alpha = 0.6f) else BorderHairline, RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(42.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(if (highlighted) VioletGlow else SurfaceCard),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (highlighted) Color.White else VioletGlow,
        modifier = Modifier.size(22.dp)
      )
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = TextOffWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        if (badge != null) {
          Spacer(Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(VioletGlow)
              .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(badge, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
      Text(subtitle, color = TextSecondary, fontSize = 12.sp)
    }
    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
  }
}

/**
 * Cleaned History & Export CSV/JSON Bottom Sheet (opened by tapping `✓ X cleaned >`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryExportSheet(
  state: SweepUiState,
  onDismiss: () -> Unit,
  onExportCsv: (deletedOnly: Boolean) -> Unit,
  onExportJson: (deletedOnly: Boolean) -> Unit
) {
  var query by remember { mutableStateOf("") }
  var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Cleaned, 2=Remaining

  val filtered = remember(state.items, query, filterTab) {
    val byStatus = when (filterTab) {
      1 -> state.items.filter { it.status == RepostStatus.DELETED || it.status == RepostStatus.DRY_RUN }
      2 -> state.items.filter { it.status == RepostStatus.QUEUED }
      else -> state.items
    }
    val q = query.trim().lowercase()
    if (q.isEmpty()) byStatus else byStatus.filter {
      it.author.lowercase().contains(q) || it.description.lowercase().contains(q)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = SurfaceCard,
    contentColor = TextOffWhite
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Reposts (${formatCountDisplay(state.items.size)})",
          color = TextOffWhite,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SheetMiniButton("CSV") { onExportCsv(filterTab == 1) }
          SheetMiniButton("JSON") { onExportJson(filterTab == 1) }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetFilterChip("All", filterTab == 0) { filterTab = 0 }
        SheetFilterChip("Cleaned", filterTab == 1) { filterTab = 1 }
        SheetFilterChip("Left", filterTab == 2) { filterTab = 2 }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted) },
        placeholder = { Text("Search @creator or caption...", color = TextMuted, fontSize = 13.sp) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = VioletGlow,
          unfocusedBorderColor = BorderHairline,
          focusedContainerColor = SurfaceElevated,
          unfocusedContainerColor = SurfaceElevated,
          focusedTextColor = TextOffWhite,
          unfocusedTextColor = TextOffWhite
        )
      )

      if (filtered.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
          contentAlignment = Alignment.Center
        ) {
          Text("Belum ada data repost di kategori ini.", color = TextMuted, fontSize = 13.sp)
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(filtered, key = { it.id }) { item ->
            CompactVideoHistoryRow(item)
          }
        }
      }
    }
  }
}

/**
 * Settings, Anti-Limit Controls, Live Logs & Log Out Bottom Sheet (opened by gear icon `⚙`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
  state: SweepUiState,
  onDismiss: () -> Unit,
  onSelectPreset: (DelayPreset) -> Unit,
  onMinDelayChange: (Float) -> Unit,
  onMaxDelayChange: (Float) -> Unit,
  onMaxSessionChange: (Int) -> Unit,
  onToggleCooldown: (Boolean) -> Unit,
  onToggleDryRun: (Boolean) -> Unit,
  onClearLogs: () -> Unit,
  onOpenBrowser: () -> Unit,
  onRequestLogout: () -> Unit
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = SurfaceCard,
    contentColor = TextOffWhite
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text("Settings", color = TextOffWhite, fontWeight = FontWeight.Bold, fontSize = 20.sp)

      // Account & Log Out Section
      if (state.authState == AuthState.LOGGED_IN || state.authState == AuthState.DEMO_MODE) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceElevated)
            .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(StatusGreen)
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "@${state.account?.username ?: "tiktok_user"}",
              color = TextOffWhite,
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp
            )
          }

          if (state.authState == AuthState.LOGGED_IN) {
            OutlinedButton(
              onClick = {
                onDismiss()
                onOpenBrowser()
              },
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(99.dp),
              border = BorderStroke(1.dp, BorderHairline)
            ) {
              Icon(Icons.Rounded.Language, contentDescription = null, tint = VioletGlow, modifier = Modifier.size(17.dp))
              Spacer(Modifier.width(8.dp))
              Text("Open TikTok Browser", color = TextOffWhite, fontWeight = FontWeight.SemiBold)
            }
          }

          Button(
            onClick = {
              onDismiss()
              onRequestLogout()
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(99.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentRoseSoft, contentColor = AccentRose)
          ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Log Out", fontWeight = FontWeight.Bold)
          }
        }
      }

      // Anti-Limit Delay Presets
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(SurfaceElevated)
          .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Anti-Limit Pacing", color = TextOffWhite, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
          Text(
            text = "${String.format("%.1f", state.settings.minDelaySec)}–${String.format("%.1f", state.settings.maxDelaySec)}s",
            color = VioletGlow,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp
          )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          DelayPreset.entries.forEach { preset ->
            val active = state.settings.minDelaySec == preset.minSec &&
              state.settings.maxDelaySec == preset.maxSec
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(if (active) VioletGlow else SurfaceCard)
                .clickable { onSelectPreset(preset) }
                .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = preset.label.substringBefore(" "),
                color = if (active) Color.White else TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))
        Text("Min delay: ${String.format("%.1f", state.settings.minDelaySec)}s", color = TextSecondary, fontSize = 12.sp)
        Slider(
          value = state.settings.minDelaySec,
          onValueChange = { onMinDelayChange((it * 2f).roundToInt() / 2f) },
          valueRange = 1.0f..10.0f,
          colors = SliderDefaults.colors(thumbColor = VioletGlow, activeTrackColor = VioletGlow)
        )

        Text("Max delay: ${String.format("%.1f", state.settings.maxDelaySec)}s", color = TextSecondary, fontSize = 12.sp)
        Slider(
          value = state.settings.maxDelaySec,
          onValueChange = { onMaxDelayChange((it * 2f).roundToInt() / 2f) },
          valueRange = state.settings.minDelaySec..15.0f,
          colors = SliderDefaults.colors(thumbColor = VioletGlow, activeTrackColor = VioletGlow)
        )

        Text("Session limit", color = TextSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(0 to "All", 50 to "50", 100 to "100", 250 to "250").forEach { (lim, lbl) ->
            val active = state.settings.maxPerSession == lim
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(if (active) VioletGlow else SurfaceCard)
                .clickable { onMaxSessionChange(lim) }
                .padding(vertical = 7.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(lbl, color = if (active) Color.White else TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = BorderHairline)
        Spacer(Modifier.height(10.dp))

        OledSwitchRow(
          title = "Auto Cooldown",
          subtitle = "Extra ${state.settings.cooldownSec}s pause every ${state.settings.cooldownEvery} removals",
          checked = state.settings.cooldownEnabled,
          onCheckedChange = onToggleCooldown
        )
        Spacer(Modifier.height(8.dp))
        OledSwitchRow(
          title = "Dry Run (Simulation)",
          subtitle = "Test flow without deleting actual reposts",
          checked = state.settings.dryRun,
          onCheckedChange = onToggleDryRun
        )
      }

      // Live Logs Card
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(SurfaceElevated)
          .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Activity Log (${state.logs.size})", color = TextOffWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
          TextButton(onClick = onClearLogs, contentPadding = PaddingValues(horizontal = 6.dp)) {
            Text("Clear", color = TextSecondary, fontSize = 12.sp)
          }
        }
        if (state.logs.isEmpty()) {
          Text("No logs yet.", color = TextMuted, fontSize = 12.sp)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            state.logs.takeLast(8).asReversed().forEach { entry ->
              OledLogLine(entry)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SheetMiniButton(label: String, onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .clip(CircleShape)
      .background(VioletSoft)
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(Icons.Rounded.Download, contentDescription = null, tint = VioletGlow, modifier = Modifier.size(13.dp))
    Spacer(Modifier.width(4.dp))
    Text(label, color = VioletGlow, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
  }
}

@Composable
private fun SheetFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
  Box(
    modifier = Modifier
      .clip(CircleShape)
      .background(if (selected) VioletGlow else SurfaceElevated)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 7.dp)
  ) {
    Text(label, color = if (selected) Color.White else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun CompactVideoHistoryRow(item: RepostRecord) {
  val isDone = item.status == RepostStatus.DELETED || item.status == RepostStatus.DRY_RUN
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(SurfaceElevated)
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(MosaicBurgundy),
      contentAlignment = Alignment.Center
    ) {
      if (item.thumbnailUrl.startsWith("http")) {
        AsyncImage(
          model = item.thumbnailUrl,
          contentDescription = item.author,
          contentScale = ContentScale.Crop,
          modifier = Modifier.matchParentSize()
        )
      } else {
        Text(
          text = item.author.removePrefix("@").take(2).uppercase().ifEmpty { "TT" },
          color = TextOffWhite,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp
        )
      }
    }
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = item.author.removePrefix("@").ifEmpty { item.id },
        color = TextOffWhite,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = item.description.ifEmpty { "TikTok Repost" },
        color = TextSecondary,
        fontSize = 11.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
    Spacer(Modifier.width(8.dp))
    if (isDone) {
      Box(
        modifier = Modifier
          .size(24.dp)
          .clip(CircleShape)
          .background(VioletGlow),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
      }
    } else {
      val (bg, fg) = if (item.status == RepostStatus.FAILED) AccentRoseSoft to AccentRose else SurfaceCard to TextSecondary
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(bg)
          .padding(horizontal = 8.dp, vertical = 3.dp)
      ) {
        Text(item.status.label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun OledSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = TextOffWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
      Text(subtitle, color = TextSecondary, fontSize = 11.5.sp)
    }
    Spacer(Modifier.width(10.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VioletGlow)
    )
  }
}

@Composable
private fun OledLogLine(entry: LogEntry) {
  val accent = when (entry.level) {
    LogLevel.INFO -> TextMuted
    LogLevel.SCAN -> VioletGlow
    LogLevel.SUCCESS -> StatusGreen
    LogLevel.WAIT -> VioletGlow
    LogLevel.WARN -> StatusAmber
    LogLevel.ERROR -> AccentRose
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(OledBlack)
      .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.Top
  ) {
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(16.dp)
        .clip(CircleShape)
        .background(accent)
    )
    Spacer(Modifier.width(7.dp))
    Text(entry.timestamp, color = TextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
    Spacer(Modifier.width(7.dp))
    Text(entry.message, color = TextOffWhite, fontSize = 11.sp, modifier = Modifier.weight(1f))
  }
}
