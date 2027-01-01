package com.repostsweep.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.repostsweep.app.MainActivity
import com.repostsweep.app.data.SweepSessionStore
import com.repostsweep.app.model.EngineMode
import com.repostsweep.app.model.SweepUiState
import kotlin.math.abs

/**
 * Draggable Floating Overlay Control Panel rendered directly over the TikTok Android app
 * via TYPE_ACCESSIBILITY_OVERLAY (requires no extra Draw-Over-Apps permission).
 */
class FloatingOverlayController(
  private val context: Context
) {

  private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private var rootView: LinearLayout? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private var isExpanded = true
  private var awaitingDeleteConfirm = false
  private var isAttached = false

  // UI references for fast reactive updates
  private var pillContainer: LinearLayout? = null
  private var pillText: TextView? = null
  private var pillDot: View? = null

  private var cardContainer: LinearLayout? = null
  private var statusDot: View? = null
  private var statusText: TextView? = null
  private var statsText: TextView? = null
  private var actionText: TextView? = null
  private var alertBanner: TextView? = null

  private var idleRow: LinearLayout? = null
  private var btnScan: TextView? = null
  private var btnDelete: TextView? = null
  private var btnGoReposts: TextView? = null

  private var confirmRow: LinearLayout? = null
  private var btnConfirmYes: TextView? = null
  private var btnConfirmNo: TextView? = null

  private var activeRow: LinearLayout? = null
  private var btnPauseResume: TextView? = null
  private var btnStop: TextView? = null

  fun show(expanded: Boolean = true) {
    isExpanded = expanded
    if (isAttached) {
      applyExpandedState()
      render(SweepSessionStore.state.value)
      return
    }

    val dm = context.resources.displayMetrics
    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP or Gravity.START
      x = dp(12)
      y = (dm.heightPixels * 0.14f).toInt()
    }

    val container = buildOverlayView(params)
    layoutParams = params
    rootView = container

    try {
      windowManager.addView(container, params)
      isAttached = true
      SweepSessionStore.updateOverlayVisible(true)
      applyExpandedState()
      render(SweepSessionStore.state.value)
    } catch (_: Exception) {
      isAttached = false
      SweepSessionStore.updateOverlayVisible(false)
    }
  }

  fun hide() {
    if (!isAttached) return
    try {
      rootView?.let { windowManager.removeView(it) }
    } catch (_: Exception) {
      // Ignore detach errors
    } finally {
      rootView = null
      layoutParams = null
      isAttached = false
      awaitingDeleteConfirm = false
      SweepSessionStore.updateOverlayVisible(false)
    }
  }

  fun isShowing(): Boolean = isAttached

  fun render(state: SweepUiState) {
    if (!isAttached) return

    val doneCount = if (state.settings.dryRun) state.stats.dryRunCount else state.stats.deleted
    val doneLabel = if (state.settings.dryRun) "Sim" else "Hapus"

    val (badgeLabel, badgeColor) = when (state.mode) {
      EngineMode.IDLE -> "Siap" to Color.parseColor("#22C55E")
      EngineMode.SCANNING -> "Scanning..." to Color.parseColor("#25F4EE")
      EngineMode.DELETING -> (if (state.settings.dryRun) "Simulasi..." else "Menghapus...") to Color.parseColor("#FE2C55")
      EngineMode.PAUSED -> "Dijeda" to Color.parseColor("#F59E0B")
      EngineMode.CAPTCHA_PAUSED -> "Verifikasi!" to Color.parseColor("#F59E0B")
    }

    // Update minimized pill
    pillDot?.background = circleDrawable(badgeColor)
    pillText?.text = if (state.stats.totalScanned > 0) {
      "RS • $doneCount/${state.stats.totalScanned}"
    } else {
      "RS • $badgeLabel"
    }

    // Update expanded card
    statusDot?.background = circleDrawable(badgeColor)
    statusText?.text = badgeLabel

    statsText?.text = "Scan: ${state.stats.totalScanned}  •  $doneLabel: $doneCount  •  Gagal: ${state.stats.failed}"

    val delaySuffix = if (state.stats.currentDelayMs > 0 && state.mode == EngineMode.DELETING) {
      val sec = String.format("%.1f", state.stats.currentDelayMs / 1000.0)
      if (state.stats.cooldownActive) " (Cooldown ${sec}d)" else " (Jeda ${sec}d)"
    } else {
      ""
    }
    actionText?.text = "${state.stats.currentAction}$delaySuffix"

    // Safety alert banner (auto-expand overlay if CAPTCHA or rate-limit triggers!)
    if (state.mode == EngineMode.CAPTCHA_PAUSED && state.safetyAlert != null) {
      if (!isExpanded) {
        isExpanded = true
        applyExpandedState()
      }
      alertBanner?.visibility = View.VISIBLE
      alertBanner?.text = state.safetyAlert.message
    } else {
      alertBanner?.visibility = View.GONE
    }

    // Controls visibility
    val isIdle = state.mode == EngineMode.IDLE
    if (!isIdle) awaitingDeleteConfirm = false

    idleRow?.visibility = if (isIdle && !awaitingDeleteConfirm) View.VISIBLE else View.GONE
    btnGoReposts?.visibility = if (isIdle && !awaitingDeleteConfirm) View.VISIBLE else View.GONE
    confirmRow?.visibility = if (isIdle && awaitingDeleteConfirm) View.VISIBLE else View.GONE
    activeRow?.visibility = if (!isIdle) View.VISIBLE else View.GONE

    if (!isIdle) {
      if (state.mode == EngineMode.SCANNING) {
        btnPauseResume?.visibility = View.GONE
        btnStop?.text = "Stop Scan"
      } else {
        btnPauseResume?.visibility = View.VISIBLE
        val isPaused = state.mode == EngineMode.PAUSED || state.mode == EngineMode.CAPTCHA_PAUSED
        btnPauseResume?.text = if (isPaused) "Lanjutkan" else "Jeda"
        btnStop?.text = "Stop"
      }
    }
  }

  private fun applyExpandedState() {
    pillContainer?.visibility = if (isExpanded) View.GONE else View.VISIBLE
    cardContainer?.visibility = if (isExpanded) View.VISIBLE else View.GONE
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun buildOverlayView(params: WindowManager.LayoutParams): LinearLayout {
    val wrapper = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
    }

    // 1. Minimized Draggable Pill
    val pill = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(dp(12), dp(8), dp(12), dp(8))
      background = roundedDrawable(
        fillColor = Color.parseColor("#EE12141C"),
        strokeColor = Color.parseColor("#5525F4EE"),
        radiusDp = 22f
      )
      elevation = dp(6).toFloat()
    }

    val pDot = View(context).apply {
      layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
        marginEnd = dp(7)
      }
      background = circleDrawable(Color.parseColor("#22C55E"))
    }
    val pText = TextView(context).apply {
      text = "RepostSweep"
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
      typeface = Typeface.DEFAULT_BOLD
    }
    pill.addView(pDot)
    pill.addView(pText)
    attachDragAndTap(pill, params) {
      isExpanded = true
      applyExpandedState()
    }
    pillContainer = pill
    pillDot = pDot
    pillText = pText

    // 2. Expanded Control Card
    val card = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dp(12), dp(10), dp(12), dp(10))
      layoutParams = LinearLayout.LayoutParams(dp(258), LinearLayout.LayoutParams.WRAP_CONTENT)
      background = roundedDrawable(
        fillColor = Color.parseColor("#F211131B"),
        strokeColor = Color.parseColor("#33FFFFFF"),
        radiusDp = 14f
      )
      elevation = dp(8).toFloat()
    }

    // Header row (draggable)
    val header = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }
    val sDot = View(context).apply {
      layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
        marginEnd = dp(6)
      }
      background = circleDrawable(Color.parseColor("#22C55E"))
    }
    val title = TextView(context).apply {
      text = "RepostSweep"
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      typeface = Typeface.DEFAULT_BOLD
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val sText = TextView(context).apply {
      text = "Siap"
      setTextColor(Color.parseColor("#25F4EE"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      typeface = Typeface.DEFAULT_BOLD
      setPadding(0, 0, dp(8), 0)
    }
    val btnMinimize = TextView(context).apply {
      text = "—"
      setTextColor(Color.parseColor("#9AA3B2"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      typeface = Typeface.DEFAULT_BOLD
      setPadding(dp(8), dp(2), dp(6), dp(2))
      setOnClickListener {
        isExpanded = false
        awaitingDeleteConfirm = false
        applyExpandedState()
      }
    }
    header.addView(sDot)
    header.addView(title)
    header.addView(sText)
    header.addView(btnMinimize)
    attachDragAndTap(header, params, onTap = null)

    statusDot = sDot
    statusText = sText

    // Stats line
    val stLine = TextView(context).apply {
      text = "Scan: 0  •  Hapus: 0  •  Gagal: 0"
      setTextColor(Color.parseColor("#E2E8F0"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
      typeface = Typeface.MONOSPACE
      setPadding(0, dp(6), 0, dp(2))
    }
    statsText = stLine

    // Current action line
    val actLine = TextView(context).apply {
      text = "Buka Profil → Tab Repost lalu klik Scan"
      setTextColor(Color.parseColor("#9AA3B2"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      maxLines = 2
      setPadding(0, 0, 0, dp(8))
    }
    actionText = actLine

    // Alert banner (hidden by default)
    val alert = TextView(context).apply {
      visibility = View.GONE
      setTextColor(Color.parseColor("#FDE68A"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      setPadding(dp(8), dp(6), dp(8), dp(6))
      background = roundedDrawable(
        fillColor = Color.parseColor("#33F59E0B"),
        strokeColor = Color.parseColor("#99F59E0B"),
        radiusDp = 8f
      )
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
      ).apply {
        bottomMargin = dp(8)
      }
    }
    alertBanner = alert

    // Go to Repost Tab shortcut button
    val goRepostBtn = makeActionButton(
      label = "Buka Tab Repost Otomatis",
      bgColor = Color.parseColor("#24FFFFFF"),
      textColor = Color.parseColor("#E2E8F0"),
      strokeColor = Color.parseColor("#33FFFFFF")
    ).apply {
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
      ).apply {
        bottomMargin = dp(6)
      }
      setOnClickListener {
        SweepSessionStore.onRequestGoToReposts?.invoke()
      }
    }
    btnGoReposts = goRepostBtn

    // Idle Row: Scan + Delete All
    val idle = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
    }
    val scanButton = makeActionButton(
      label = "Scan Repost",
      bgColor = Color.parseColor("#2625F4EE"),
      textColor = Color.parseColor("#25F4EE"),
      strokeColor = Color.parseColor("#7725F4EE")
    ).apply {
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(6)
      }
      setOnClickListener {
        SweepSessionStore.onRequestStartScan?.invoke()
      }
    }
    val deleteButton = makeActionButton(
      label = "Hapus Semua",
      bgColor = Color.parseColor("#FE2C55"),
      textColor = Color.WHITE,
      strokeColor = Color.TRANSPARENT
    ).apply {
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
      setOnClickListener {
        awaitingDeleteConfirm = true
        render(SweepSessionStore.state.value)
      }
    }
    idle.addView(scanButton)
    idle.addView(deleteButton)
    idleRow = idle
    btnScan = scanButton
    btnDelete = deleteButton

    // Confirm Row (prevents accidental tap)
    val confirm = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      visibility = View.GONE
    }
    val confirmNo = makeActionButton(
      label = "Batal",
      bgColor = Color.parseColor("#22FFFFFF"),
      textColor = Color.parseColor("#CBD5E1"),
      strokeColor = Color.parseColor("#44FFFFFF")
    ).apply {
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(6)
      }
      setOnClickListener {
        awaitingDeleteConfirm = false
        render(SweepSessionStore.state.value)
      }
    }
    val confirmYes = makeActionButton(
      label = "Ya, Mulai!",
      bgColor = Color.parseColor("#FE2C55"),
      textColor = Color.WHITE,
      strokeColor = Color.TRANSPARENT
    ).apply {
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
      setOnClickListener {
        awaitingDeleteConfirm = false
        SweepSessionStore.onRequestStartDelete?.invoke()
      }
    }
    confirm.addView(confirmNo)
    confirm.addView(confirmYes)
    confirmRow = confirm
    btnConfirmNo = confirmNo
    btnConfirmYes = confirmYes

    // Active Row: Pause/Resume + Stop
    val active = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      visibility = View.GONE
    }
    val pauseResumeButton = makeActionButton(
      label = "Jeda",
      bgColor = Color.parseColor("#33F59E0B"),
      textColor = Color.parseColor("#FBBF24"),
      strokeColor = Color.parseColor("#88F59E0B")
    ).apply {
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = dp(6)
      }
      setOnClickListener {
        val m = SweepSessionStore.state.value.mode
        if (m == EngineMode.PAUSED || m == EngineMode.CAPTCHA_PAUSED) {
          SweepSessionStore.onRequestResumeDelete?.invoke()
        } else {
          SweepSessionStore.onRequestPauseDelete?.invoke()
        }
      }
    }
    val stopButton = makeActionButton(
      label = "Stop",
      bgColor = Color.parseColor("#33EF4444"),
      textColor = Color.parseColor("#F87171"),
      strokeColor = Color.parseColor("#88EF4444")
    ).apply {
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
      setOnClickListener {
        if (SweepSessionStore.state.value.mode == EngineMode.SCANNING) {
          SweepSessionStore.onRequestStopScan?.invoke()
        } else {
          SweepSessionStore.onRequestStopDelete?.invoke()
        }
      }
    }
    active.addView(pauseResumeButton)
    active.addView(stopButton)
    activeRow = active
    btnPauseResume = pauseResumeButton
    btnStop = stopButton

    // Footer link back to Dashboard & Export
    val footerRow = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(0, dp(7), 0, 0)
    }
    val dashboardLink = TextView(context).apply {
      text = "Buka Dashboard & Export ↗"
      setTextColor(Color.parseColor("#9AA3B2"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
      setOnClickListener {
        val intent = Intent(context, MainActivity::class.java).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        context.startActivity(intent)
      }
    }
    val hideLink = TextView(context).apply {
      text = "Tutup"
      setTextColor(Color.parseColor("#6F7787"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      setPadding(dp(8), dp(2), 0, dp(2))
      setOnClickListener {
        hide()
      }
    }
    footerRow.addView(dashboardLink)
    footerRow.addView(hideLink)

    card.addView(header)
    card.addView(stLine)
    card.addView(actLine)
    card.addView(alert)
    card.addView(goRepostBtn)
    card.addView(idle)
    card.addView(confirm)
    card.addView(active)
    card.addView(footerRow)
    cardContainer = card

    wrapper.addView(pill)
    wrapper.addView(card)
    return wrapper
  }

  private fun makeActionButton(
    label: String,
    bgColor: Int,
    textColor: Int,
    strokeColor: Int
  ): TextView = TextView(context).apply {
    text = label
    gravity = Gravity.CENTER
    setTextColor(textColor)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
    typeface = Typeface.DEFAULT_BOLD
    setPadding(dp(8), dp(8), dp(8), dp(8))
    background = roundedDrawable(bgColor, strokeColor, radiusDp = 8f)
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachDragAndTap(
    target: View,
    params: WindowManager.LayoutParams,
    onTap: (() -> Unit)?
  ) {
    var startX = 0
    var startY = 0
    var touchX = 0f
    var touchY = 0f
    var moved = false

    target.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          startX = params.x
          startY = params.y
          touchX = event.rawX
          touchY = event.rawY
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - touchX).toInt()
          val dy = (event.rawY - touchY).toInt()
          if (abs(dx) > dp(4) || abs(dy) > dp(4)) {
            moved = true
            params.x = startX + dx
            params.y = startY + dy
            try {
              rootView?.let { windowManager.updateViewLayout(it, params) }
            } catch (_: Exception) {
            }
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!moved) {
            onTap?.invoke()
          }
          true
        }
        else -> false
      }
    }
  }

  private fun roundedDrawable(fillColor: Int, strokeColor: Int, radiusDp: Float): GradientDrawable =
    GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = dp(radiusDp.toInt()).toFloat()
      setColor(fillColor)
      if (strokeColor != Color.TRANSPARENT) {
        setStroke(dp(1), strokeColor)
      }
    }

  private fun circleDrawable(fillColor: Int): GradientDrawable =
    GradientDrawable().apply {
      shape = GradientDrawable.OVAL
      setColor(fillColor)
    }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      value.toFloat(),
      context.resources.displayMetrics
    ).toInt()
}
