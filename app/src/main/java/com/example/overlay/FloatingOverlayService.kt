package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.ClawLabApp
import com.example.MainActivity
import com.example.R
import com.example.data.recording.RecordingStatus
import com.example.ui.components.formatDurationShort
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lightweight, account-safe system Floating Control Panel service using
 * SYSTEM_ALERT_WINDOW only (NO Accessibility API, NO touch injection, NO game reading).
 *
 * Exposes exactly the 5 required controls when expanded:
 * START, STOP, SAVE ANALYSIS, MINIMIZE, CLOSE.
 *
 * Security note: Android does NOT allow TYPE_APPLICATION_OVERLAY windows to inspect
 * raw X/Y coordinates of touches passing through to another foreground app (such as BGMI).
 * Pressing START activates the live session timer & opens the safe in-app Practice & Capture
 * canvas when the user taps to record exact coordinates, while keeping this lightweight
 * floating companion hovering safely over other apps.
 */
class FloatingOverlayService : Service() {

    companion object {
        const val ACTION_SHOW = "com.example.overlay.SHOW"
        const val ACTION_CLOSE = "com.example.overlay.CLOSE"
        const val EXTRA_OPEN_CAPTURE_LAYOUT_ID = "open_capture_layout_id"
        const val EXTRA_OPEN_ANALYSIS_SESSION_ID = "open_analysis_session_id"
        private const val CHANNEL_ID = "clawlab_overlay_channel"
        private const val NOTIFICATION_ID = 4102

        fun canDrawOverlays(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else true

        fun start(context: Context) {
            val intent = Intent(context, FloatingOverlayService::class.java).apply {
                action = ACTION_SHOW
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingOverlayService::class.java))
        }
    }

    private lateinit var windowManager: WindowManager
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpanded = false
    private var confirmDiscardVisible = false

    private var iconContainer: View? = null
    private var panelContainer: View? = null
    private var statusText: TextView? = null
    private var subText: TextView? = null
    private var confirmBox: View? = null
    private var buttonRowContainer: View? = null
    private var btnStart: Button? = null
    private var btnStop: Button? = null
    private var btnSave: Button? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val recordingManager by lazy {
        (application as ClawLabApp).container.recordingManager
    }

    private val shizukuManager by lazy {
        (application as ClawLabApp).container.shizukuManager
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForegroundSafely()
        if (!canDrawOverlays(this)) {
            stopSelf()
            return
        }
        buildAndAttachOverlay()
        recordingManager.setOverlayRunning(true)

        serviceScope.launch {
            recordingManager.state.collectLatest { state ->
                updatePanelUi(
                    status = state.status,
                    layoutName = state.layout?.name,
                    taps = state.totalTaps,
                    elapsedMs = state.elapsedMs
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CLOSE) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        shizukuManager.stopListening()
        serviceScope.cancel()
        recordingManager.setOverlayRunning(false)
        rootView?.let {
            runCatching { windowManager.removeView(it) }
        }
        rootView = null
    }

    private fun startForegroundSafely() {
        val notif = buildNotification(getString(R.string.overlay_notification_idle))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun roundedBg(fill: Int, stroke: Int = Color.TRANSPARENT, strokePx: Int = 0, radiusDp: Int = 12): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(fill)
            if (strokePx > 0) setStroke(strokePx, stroke)
        }
    }

    private fun buildAndAttachOverlay() {
        val container = FrameLayout(this)

        // 1. Collapsed Floating Icon
        val bubble = TextView(this).apply {
            text = "CL"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E5252F"))
                setStroke(dp(2), Color.parseColor("#FFFFFF"))
            }
            contentDescription = "ClawLab Floating Panel"
            elevation = dp(8).toFloat()
        }
        val bubbleParams = FrameLayout.LayoutParams(dp(50), dp(50))
        container.addView(bubble, bubbleParams)
        iconContainer = bubble

        // 2. Expanded Compact Panel (5 exact controls: START, STOP, SAVE ANALYSIS, MINIMIZE, CLOSE)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(
                fill = Color.parseColor("#E60D0D11"),
                stroke = Color.parseColor("#E5252F"),
                strokePx = dp(1),
                radiusDp = 14
            )
            setPadding(dp(12), dp(10), dp(12), dp(10))
            visibility = View.GONE
            elevation = dp(10).toFloat()
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleTv = TextView(this).apply {
            text = "CLAWLAB PANEL"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val stateTv = TextView(this).apply {
            text = "IDLE"
            setTextColor(Color.parseColor("#FF3D47"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
        }
        statusText = stateTv
        headerRow.addView(titleTv)
        headerRow.addView(stateTv)
        panel.addView(headerRow)

        val detailTv = TextView(this).apply {
            text = "Android blocks raw BGMI touches beneath overlays."
            setTextColor(Color.parseColor("#A5A5B4"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setPadding(0, dp(2), 0, dp(8))
        }
        subText = detailTv
        panel.addView(detailTv)

        val buttonsCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val startBtn = makeControlButton("START", "#E5252F", "#FFFFFF") {
            val activeLayout = recordingManager.state.value.layout
            if (activeLayout != null) {
                recordingManager.start(activeLayout)
                val startedShizuku = shizukuManager.startListening()
                if (startedShizuku) {
                    subText?.text = "Shizuku Live ON • playing ${activeLayout.name}"
                } else {
                    subText?.text = "Timer ON • Link Shizuku in Settings for BGMI taps"
                }
            } else {
                openAppHome()
                setExpanded(false)
            }
        }
        val stopBtn = makeControlButton("STOP", "#282833", "#FFFFFF") {
            shizukuManager.stopListening()
            recordingManager.stop()
        }
        btnStart = startBtn
        btnStop = stopBtn
        row1.addView(startBtn, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(4) })
        row1.addView(stopBtn, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(4) })
        buttonsCol.addView(row1)

        val saveBtn = makeControlButton("SAVE ANALYSIS", "#1D1D25", "#22E58B", strokeHex = "#22E58B") {
            val current = recordingManager.state.value
            val layout = current.layout
            shizukuManager.stopListening()
            recordingManager.stop()
            if (current.totalTaps > 0 && layout != null) {
                val metrics = resources.displayMetrics
                val w = maxOf(metrics.widthPixels, metrics.heightPixels)
                val h = minOf(metrics.widthPixels, metrics.heightPixels)
                serviceScope.launch {
                    val saved = recordingManager.saveSession(
                        sessionName = "${layout.name} BGMI Match",
                        screenWidthPx = w,
                        screenHeightPx = h
                    )
                    if (saved != null) {
                        openAppAnalysis(saved.id)
                        setExpanded(false)
                    }
                }
            } else {
                subText?.text = "0 real taps captured. Connect Shizuku in Settings or use Practice Canvas."
            }
        }
        btnSave = saveBtn
        buttonsCol.addView(
            saveBtn,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40)).apply {
                topMargin = dp(6)
            }
        )

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
        }
        val minBtn = makeControlButton("MINIMIZE", "#1D1D25", "#FFFFFF") {
            setExpanded(false)
        }
        val closeBtn = makeControlButton("CLOSE", "#3B0C11", "#FF3D47") {
            if (recordingManager.state.value.hasUnsavedData) {
                showDiscardConfirm(true)
            } else {
                shizukuManager.stopListening()
                recordingManager.discardAndReset()
                stopSelf()
            }
        }
        row2.addView(minBtn, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(4) })
        row2.addView(closeBtn, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(4) })
        buttonsCol.addView(row2)

        val practiceLink = TextView(this).apply {
            text = "Open Practice Canvas for real X/Y taps →"
            setTextColor(Color.parseColor("#4FD8FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(2))
            setOnClickListener {
                val layoutId = recordingManager.state.value.layout?.id
                if (layoutId != null) openAppCapture(layoutId) else openAppHome()
                setExpanded(false)
            }
        }
        buttonsCol.addView(practiceLink)

        buttonRowContainer = buttonsCol
        panel.addView(buttonsCol)

        // Inline Discard Confirmation
        val confirmLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(4), 0, 0)
        }
        val warnTv = TextView(this).apply {
            text = "Discard unsaved click session?"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, 0, 0, dp(8))
        }
        val confirmRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val discardBtn = makeControlButton("DISCARD", "#E5252F", "#FFFFFF") {
            recordingManager.discardAndReset()
            stopSelf()
        }
        val cancelBtn = makeControlButton("CANCEL", "#282833", "#FFFFFF") {
            showDiscardConfirm(false)
        }
        confirmRow.addView(discardBtn, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(4) })
        confirmRow.addView(cancelBtn, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(4) })
        confirmLayout.addView(warnTv)
        confirmLayout.addView(confirmRow)
        confirmBox = confirmLayout
        panel.addView(confirmLayout)

        container.addView(panel, FrameLayout.LayoutParams(dp(236), FrameLayout.LayoutParams.WRAP_CONTENT))
        panelContainer = panel

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(20)
            y = dp(120)
        }

        attachDragBehavior(bubble, params, onTap = { setExpanded(true) })
        attachDragBehavior(headerRow, params, onTap = null)

        rootView = container
        layoutParams = params
        windowManager.addView(container, params)
    }

    private fun makeControlButton(
        label: String,
        bgHex: String,
        textHex: String,
        strokeHex: String? = null,
        onClick: () -> Unit
    ): Button = Button(this).apply {
        text = label
        setTextColor(Color.parseColor(textHex))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.DEFAULT_BOLD
        isAllCaps = true
        background = roundedBg(
            fill = Color.parseColor(bgHex),
            stroke = strokeHex?.let { Color.parseColor(it) } ?: Color.TRANSPARENT,
            strokePx = if (strokeHex != null) dp(1) else 0,
            radiusDp = 8
        )
        setPadding(dp(8), 0, dp(8), 0)
        setOnClickListener { onClick() }
    }

    private fun attachDragBehavior(target: View, params: WindowManager.LayoutParams, onTap: (() -> Unit)?) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        target.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > dp(4) || abs(dy) > dp(4)) moved = true
                    params.x = (initialX + dx).coerceAtLeast(0)
                    params.y = (initialY + dy).coerceAtLeast(0)
                    rootView?.let { runCatching { windowManager.updateViewLayout(it, params) } }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onTap?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    private fun setExpanded(expanded: Boolean) {
        isExpanded = expanded
        recordingManager.setOverlayExpanded(expanded)
        iconContainer?.visibility = if (expanded) View.GONE else View.VISIBLE
        panelContainer?.visibility = if (expanded) View.VISIBLE else View.GONE
        if (!expanded) showDiscardConfirm(false)
    }

    private fun showDiscardConfirm(show: Boolean) {
        confirmDiscardVisible = show
        buttonRowContainer?.visibility = if (show) View.GONE else View.VISIBLE
        confirmBox?.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun updatePanelUi(status: RecordingStatus, layoutName: String?, taps: Int, elapsedMs: Long) {
        statusText?.text = when (status) {
            RecordingStatus.IDLE -> "IDLE"
            RecordingStatus.RECORDING -> "REC ${formatDurationShort(elapsedMs)}"
            RecordingStatus.STOPPED -> "STOPPED"
        }
        val targetName = layoutName ?: "No layout selected"
        val shizukuLive = shizukuManager.state.value.isReadyOrListening
        subText?.text = when {
            status == RecordingStatus.RECORDING && shizukuLive ->
                "Shizuku Live • $taps real taps on $targetName"
            status == RecordingStatus.RECORDING && taps == 0 ->
                "$targetName • Link Shizuku in Settings for live taps"
            shizukuLive ->
                "Shizuku READY • $targetName ($taps taps)"
            else ->
                "$targetName • $taps real taps recorded"
        }
        btnStart?.isEnabled = status != RecordingStatus.RECORDING
        btnStart?.alpha = if (status == RecordingStatus.RECORDING) 0.45f else 1f
        btnStop?.isEnabled = status == RecordingStatus.RECORDING
        btnStop?.alpha = if (status == RecordingStatus.RECORDING) 1f else 0.45f
        btnSave?.isEnabled = taps > 0 || status == RecordingStatus.RECORDING || status == RecordingStatus.STOPPED
        btnSave?.alpha = if (taps > 0) 1f else 0.72f

        val nm = getSystemService(NotificationManager::class.java)
        val body = if (status == RecordingStatus.RECORDING) {
            getString(R.string.overlay_notification_recording, taps)
        } else {
            getString(R.string.overlay_notification_idle)
        }
        nm.notify(NOTIFICATION_ID, buildNotification(body))
    }

    private fun openAppCapture(layoutId: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_CAPTURE_LAYOUT_ID, layoutId)
        }
        startActivity(intent)
    }

    private fun openAppAnalysis(sessionId: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ANALYSIS_SESSION_ID, sessionId)
        }
        startActivity(intent)
    }

    private fun openAppHome() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
    }
}
