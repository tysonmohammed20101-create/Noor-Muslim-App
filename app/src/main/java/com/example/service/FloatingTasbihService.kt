package com.example.service

import android.annotation.SuppressLint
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
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.NoorApplication
import com.example.R
import com.example.data.local.AdhkarRepository
import com.example.domain.prayer.PrayerTimeEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * User-initiated floating Tasbih overlay service compatible with Android 8+ and
 * Android 14+ foreground service restrictions (`specialUse`).
 * Persists count, selected dhikr, circle size, and screen position in SettingsDataStore.
 */
class FloatingTasbihService : Service() {

    companion object {
        const val CHANNEL_ID = "noor_floating_tasbih_channel"
        const val NOTIFICATION_ID = 4301
        const val ACTION_START = "com.example.ACTION_START_FLOATING_TASBIH"
        const val ACTION_STOP = "com.example.ACTION_STOP_FLOATING_TASBIH"

        private const val MIN_SCALE = 0.65f
        private const val MAX_SCALE = 1.50f
        private const val BASE_CIRCLE_DP = 104f

        private val _isRunning = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingTasbihService::class.java).apply {
                action = ACTION_START
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingTasbihService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var circleView: LinearLayout? = null
    private var countTextView: TextView? = null
    private var phraseTextView: TextView? = null
    private var controlsContainer: LinearLayout? = null
    private var minimizeBtn: TextView? = null
    private var sizeSeekBar: SeekBar? = null
    private var dhikrChipsContainer: LinearLayout? = null

    private var currentCount = 0
    private var currentTarget = 33
    private var currentPhraseIndex = 0
    private var currentScale = 1.0f
    private var currentX = 40
    private var currentY = 260
    private var isMinimized = false
    private var useEasternDigits = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            removeOverlayAndStop()
            return START_NOT_STICKY
        }

        startForegroundCompat(buildNotification())
        _isRunning.value = true

        if (rootView == null) {
            scope.launch {
                val app = application as NoorApplication
                val (count, target, phraseIdx) = app.container.settings.snapshotTasbihState()
                val (scale, x, y) = app.container.settings.snapshotTasbihOverlayPrefs()
                val calc = app.container.settings.snapshotCalcConfig()

                currentCount = count
                currentTarget = target
                currentPhraseIndex = phraseIdx.coerceIn(0, AdhkarRepository.tasbihPhrases.lastIndex)
                currentScale = scale.coerceIn(MIN_SCALE, MAX_SCALE)
                currentX = x
                currentY = y
                useEasternDigits = calc.useEasternDigits

                createAndAttachOverlay()
                observeSharedTasbihState()
            }
        }
        return START_STICKY
    }

    private fun observeSharedTasbihState() {
        val app = application as NoorApplication
        scope.launch {
            app.container.settings.tasbihStateFlow.collect { (count, target, phraseIdx) ->
                currentCount = count
                currentTarget = target
                currentPhraseIndex = phraseIdx.coerceIn(0, AdhkarRepository.tasbihPhrases.lastIndex)
                updateTextsAndNotification()
            }
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            }.onFailure {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun createAndAttachOverlay() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        // Main draggable emerald circle with warm Ramadan gold ring
        val circle = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = createCircleBackground()
            elevation = dp(6f).toFloat()
        }
        val phraseTv = TextView(this).apply {
            setTextColor(Color.parseColor("#E3F1EA"))
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            maxLines = 1
            typeface = Typeface.DEFAULT_BOLD
        }
        val countTv = TextView(this).apply {
            setTextColor(Color.WHITE)
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        circle.addView(phraseTv)
        circle.addView(countTv)
        container.addView(circle)

        // Compact control panel underneath the circle (hidden when minimized)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = createPanelBackground()
            val padH = dp(10f)
            val padV = dp(8f)
            setPadding(padH, padV, padH, padV)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8f)
            }
            layoutParams = lp
        }

        // Action row: Reset, Minimize, Close
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val resetBtn = createPillButton(getString(R.string.tasbih_reset)) {
            currentCount = 0
            persistTasbihState()
            vibrateGentle()
            updateTextsAndNotification()
        }
        val minBtn = createPillButton(getString(R.string.floating_tasbih_minimize)) {
            isMinimized = !isMinimized
            applyMinimizedState()
        }
        val closeBtn = createPillButton(getString(R.string.close)) {
            removeOverlayAndStop()
        }
        actionRow.addView(resetBtn)
        actionRow.addView(minBtn)
        actionRow.addView(closeBtn)
        panel.addView(actionRow)

        // Dhikr phrase chips row
        val dhikrRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6f) }
            layoutParams = lp
        }
        val shortLabels = listOf(
            "سبحان الله",
            "الحمد لله",
            "الله أكبر",
            "لا إله إلا الله",
            "أستغفر الله"
        )
        shortLabels.forEachIndexed { idx, label ->
            val chip = createDhikrChip(label, idx == currentPhraseIndex) {
                currentPhraseIndex = idx
                currentCount = 0
                persistTasbihState()
                updateTextsAndNotification()
                refreshDhikrChipHighlights()
            }
            dhikrRow.addView(chip)
        }
        panel.addView(dhikrRow)

        // Size slider row (صغير — متوسط — كبير)
        val sliderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(
                dp(210f),
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6f) }
            layoutParams = lp
        }
        val smallLabel = TextView(this).apply {
            text = getString(R.string.floating_tasbih_size_small)
            setTextColor(Color.parseColor("#E3F1EA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val seek = SeekBar(this).apply {
            max = 100
            progress = scaleToProgress(currentScale)
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6f)
                marginEnd = dp(6f)
            }
            layoutParams = lp
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        currentScale = progressToScale(progress)
                        applyCircleScale()
                    }
                }

                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    persistOverlayPrefs()
                }
            })
        }
        val largeLabel = TextView(this).apply {
            text = getString(R.string.floating_tasbih_size_large)
            setTextColor(Color.parseColor("#E3F1EA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
        }
        sliderRow.addView(smallLabel)
        sliderRow.addView(seek)
        sliderRow.addView(largeLabel)
        panel.addView(sliderRow)

        container.addView(panel)

        circleView = circle
        countTextView = countTv
        phraseTextView = phraseTv
        controlsContainer = panel
        minimizeBtn = minBtn
        sizeSeekBar = seek
        dhikrChipsContainer = dhikrRow

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = currentX
            y = currentY
        }

        layoutParams = params
        rootView = container

        attachDragAndPinchHandlers(circle, params)
        applyCircleScale()
        updateTextsAndNotification()

        runCatching {
            windowManager.addView(container, params)
        }.onFailure {
            removeOverlayAndStop()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragAndPinchHandlers(
        touchTarget: View,
        params: WindowManager.LayoutParams
    ) {
        val scaleDetector = ScaleGestureDetector(
            this,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    currentScale = (currentScale * detector.scaleFactor).coerceIn(MIN_SCALE, MAX_SCALE)
                    sizeSeekBar?.progress = scaleToProgress(currentScale)
                    applyCircleScale()
                    return true
                }

                override fun onScaleEnd(detector: ScaleGestureDetector) {
                    persistOverlayPrefs()
                }
            }
        )

        var startX = 0
        var startY = 0
        var downRawX = 0f
        var downRawY = 0f
        var moved = false
        var multiTouch = false
        val longPressRunnable = Runnable {
            if (!moved && !multiTouch && isMinimized) {
                isMinimized = false
                applyMinimizedState()
                vibrateGentle()
            }
        }
        val touchSlop = dp(8f)

        touchTarget.setOnTouchListener { v, event ->
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    moved = false
                    multiTouch = false
                    v.postDelayed(longPressRunnable, 480L)
                    true
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    multiTouch = true
                    v.removeCallbacks(longPressRunnable)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!multiTouch && !scaleDetector.isInProgress) {
                        val dx = (event.rawX - downRawX).toInt()
                        val dy = (event.rawY - downRawY).toInt()
                        if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                            moved = true
                            v.removeCallbacks(longPressRunnable)
                            params.x = startX + dx
                            params.y = startY + dy
                            currentX = params.x
                            currentY = params.y
                            runCatching { windowManager.updateViewLayout(rootView, params) }
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.removeCallbacks(longPressRunnable)
                    if (moved) {
                        persistOverlayPrefs()
                    } else if (!multiTouch && !scaleDetector.isInProgress) {
                        currentCount += 1
                        persistTasbihState()
                        vibrateGentle()
                        updateTextsAndNotification()
                        v.animate().cancel()
                        v.scaleX = 0.90f
                        v.scaleY = 0.90f
                        v.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.removeCallbacks(longPressRunnable)
                    true
                }
                else -> false
            }
        }
    }

    private fun applyCircleScale() {
        val effectiveScale = if (isMinimized) (currentScale * 0.62f).coerceIn(0.46f, 0.78f) else currentScale
        val sizePx = dp(BASE_CIRCLE_DP * effectiveScale)
        circleView?.let { c ->
            c.layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
            val pad = dp(8f * effectiveScale)
            c.setPadding(pad, pad, pad, pad)
        }
        phraseTextView?.apply {
            visibility = if (isMinimized) View.GONE else View.VISIBLE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (11f * effectiveScale).coerceIn(9f, 15f))
        }
        countTextView?.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            (28f * effectiveScale).coerceIn(18f, 44f)
        )
    }

    private fun applyMinimizedState() {
        controlsContainer?.visibility = if (isMinimized) View.GONE else View.VISIBLE
        minimizeBtn?.text = getString(
            if (isMinimized) R.string.floating_tasbih_expand else R.string.floating_tasbih_minimize
        )
        applyCircleScale()
    }

    private fun updateTextsAndNotification() {
        val phrase = AdhkarRepository.tasbihPhrases
            .getOrElse(currentPhraseIndex) { AdhkarRepository.tasbihPhrases.first() }
            .second
        val formattedCount = PrayerTimeEngine.formatNumber(currentCount, useEasternDigits)
        phraseTextView?.text = phrase
        countTextView?.text = formattedCount
        refreshDhikrChipHighlights()
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun refreshDhikrChipHighlights() {
        val row = dhikrChipsContainer ?: return
        for (i in 0 until row.childCount) {
            val chip = row.getChildAt(i) as? TextView ?: continue
            val selected = i == currentPhraseIndex
            chip.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12f).toFloat()
                setColor(Color.parseColor(if (selected) "#238260" else "#0F3D33"))
                setStroke(dp(if (selected) 1.5f else 0.8f), Color.parseColor(if (selected) "#ECC562" else "#526AB07A"))
            }
            chip.setTextColor(Color.WHITE)
        }
    }

    private fun createCircleBackground(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#238260"), Color.parseColor("#155046"))
    ).apply {
        shape = GradientDrawable.OVAL
        setStroke(dp(2.5f), Color.parseColor("#ECC562"))
    }

    private fun createPanelBackground(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(Color.parseColor("#EE1E6B55"), Color.parseColor("#EE0A2B25"))
    ).apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(16f).toFloat()
        setStroke(dp(1.2f), Color.parseColor("#99ECC562"))
    }

    private fun createPillButton(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14f).toFloat()
            setColor(Color.parseColor("#2E8B68"))
            setStroke(dp(1f), Color.parseColor("#88ECC562"))
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = dp(4f)
            marginEnd = dp(4f)
        }
        layoutParams = lp
        setOnClickListener { onClick() }
    }

    private fun createDhikrChip(label: String, selected: Boolean, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(6f), dp(4f), dp(6f), dp(4f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12f).toFloat()
                setColor(Color.parseColor(if (selected) "#238260" else "#0F3D33"))
                setStroke(dp(1f), Color.parseColor(if (selected) "#ECC562" else "#526AB07A"))
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(2f)
                marginEnd = dp(2f)
            }
            layoutParams = lp
            setOnClickListener { onClick() }
        }

    private fun scaleToProgress(scale: Float): Int =
        (((scale - MIN_SCALE) / (MAX_SCALE - MIN_SCALE)) * 100f).toInt().coerceIn(0, 100)

    private fun progressToScale(progress: Int): Float =
        MIN_SCALE + (progress / 100f) * (MAX_SCALE - MIN_SCALE)

    private fun persistTasbihState() {
        val app = application as NoorApplication
        val c = currentCount
        val t = currentTarget
        val p = currentPhraseIndex
        scope.launch(Dispatchers.IO) {
            app.container.settings.saveTasbihState(c, t, p)
        }
    }

    private fun persistOverlayPrefs() {
        val app = application as NoorApplication
        val s = currentScale
        val x = currentX
        val y = currentY
        scope.launch(Dispatchers.IO) {
            app.container.settings.saveTasbihOverlayPrefs(s, x, y)
        }
    }

    private fun vibrateGentle() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return@runCatching
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(22L, 95))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(22L)
            }
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingTasbihService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val phrase = AdhkarRepository.tasbihPhrases
            .getOrElse(currentPhraseIndex) { AdhkarRepository.tasbihPhrases.first() }
            .second
        val formattedCount = PrayerTimeEngine.formatNumber(currentCount, useEasternDigits)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setContentTitle(getString(R.string.floating_tasbih_notif_title))
            .setContentText("$phrase — $formattedCount")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.close), stopIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.floating_tasbih_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.floating_tasbih_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun removeOverlayAndStop() {
        rootView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        rootView = null
        _isRunning.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        rootView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        rootView = null
        _isRunning.value = false
        scope.cancel()
        super.onDestroy()
    }
}
