package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.NoorApplication
import com.example.R
import com.example.domain.model.AdhanMode
import com.example.domain.model.AppLanguage
import com.example.domain.model.MuezzinVoice
import com.example.domain.model.PrayerType
import com.example.domain.prayer.PrayerTimeEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.TimeZone

class AdhanPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "noor_adhan_channel"
        const val REMINDER_CHANNEL_ID = "noor_prayer_reminder_channel"
        const val NOTIFICATION_ID = 4101
        private const val REMINDER_NOTIF_BASE_ID = 4200
        const val ACTION_START = "com.example.ACTION_START_ADHAN"
        const val ACTION_STOP = "com.example.ACTION_STOP_ADHAN"
        const val ACTION_PREVIEW = "com.example.ACTION_PREVIEW_ADHAN"
        const val EXTRA_VOICE_ID = "com.example.EXTRA_VOICE_ID"
        private const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        private const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"

        private val _isPlaying = MutableStateFlow(false)
        val isPlayingFlow: StateFlow<Boolean> = _isPlaying.asStateFlow()

        private val _previewingVoiceId = MutableStateFlow<String?>(null)
        val previewingVoiceIdFlow: StateFlow<String?> = _previewingVoiceId.asStateFlow()

        fun previewTone(
            context: Context,
            prayerType: PrayerType = PrayerType.DHUHR,
            voiceId: String? = null
        ) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PREVIEW
                putExtra(AlarmScheduler.EXTRA_PRAYER_TYPE, prayerType.name)
                putExtra(AlarmScheduler.EXTRA_ADHAN_MODE, AdhanMode.FULL_ADHAN.name)
                putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_MILLIS, System.currentTimeMillis())
                if (!voiceId.isNullOrBlank()) putExtra(EXTRA_VOICE_ID, voiceId)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stopAdhan(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var volumeReceiverRegistered = false
    private var playbackStartedElapsedMs = 0L

    private val volumeKeyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!_isPlaying.value) return
            if (intent?.action != VOLUME_CHANGED_ACTION) return
            // Ignore initial sticky/setup events fired right as playback begins
            if (SystemClock.elapsedRealtime() - playbackStartedElapsedMs < 600L) return
            val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
            val newVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
            val prevVol = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
            val isRelevantStream = streamType == AudioManager.STREAM_ALARM ||
                streamType == AudioManager.STREAM_MUSIC ||
                streamType == AudioManager.STREAM_RING
            if (isRelevantStream && (prevVol == -1 || newVol != prevVol)) {
                stopAllAndFinish()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAllAndFinish()
                return START_NOT_STICKY
            }

            ACTION_PREVIEW -> {
                val prayer = parsePrayer(intent)
                val requestedVoiceId = intent.getStringExtra(EXTRA_VOICE_ID)
                val prayerTimeMillis = intent.getLongExtra(
                    AlarmScheduler.EXTRA_PRAYER_TIME_MILLIS,
                    System.currentTimeMillis()
                )
                acquireWakeLock()
                activateMediaSession(prayer, formattedTime = "")
                startForegroundCompat(
                    NOTIFICATION_ID,
                    buildAdhanNotification(
                        prayer = prayer,
                        formattedTime = "",
                        isPreview = true,
                        isMuted = false,
                        isPreReminder = false,
                        reminderMinutes = 0
                    )
                )
                scope.launch {
                    val container = (application as NoorApplication).container
                    val settings = container.settings.snapshotAdhanSettings()
                    val calc = container.settings.snapshotCalcConfig()
                    val tz = container.settings.snapshotLocation()?.timeZoneId ?: TimeZone.getDefault().id
                    val formatted = PrayerTimeEngine.formatTime(
                        prayerTimeMillis, tz, calc.use24Hour, calc.useEasternDigits
                    )
                    val resolvedVoice = if (!requestedVoiceId.isNullOrBlank()) {
                        MuezzinVoice.fromId(requestedVoiceId)
                    } else {
                        settings.resolveVoiceFor(prayer)
                    }
                    activateMediaSession(prayer, formatted)
                    val notif = buildAdhanNotification(
                        prayer = prayer,
                        formattedTime = formatted,
                        isPreview = true,
                        isMuted = false,
                        isPreReminder = false,
                        reminderMinutes = 0
                    )
                    notifySafely(NOTIFICATION_ID, notif)
                    _previewingVoiceId.value = resolvedVoice.id
                    playMuezzinAudio(
                        voice = resolvedVoice,
                        volumePercent = settings.volumePercent,
                        isShort = false
                    )
                }
            }

            else -> {
                val prayer = parsePrayer(intent)
                val mode = intent?.getStringExtra(AlarmScheduler.EXTRA_ADHAN_MODE)
                    ?.let { runCatching { AdhanMode.valueOf(it) }.getOrNull() }
                    ?: AdhanMode.FULL_ADHAN
                val isPreReminder = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_PRE_REMINDER, false) ?: false
                val prayerTimeMillis = intent?.getLongExtra(
                    AlarmScheduler.EXTRA_PRAYER_TIME_MILLIS,
                    System.currentTimeMillis()
                ) ?: System.currentTimeMillis()
                val reminderMinutes = intent?.getIntExtra(AlarmScheduler.EXTRA_REMINDER_MINUTES, 0) ?: 0

                acquireWakeLock()
                // Immediately satisfy Android O+ startForegroundService contract
                startForegroundCompat(
                    NOTIFICATION_ID,
                    buildAdhanNotification(
                        prayer = prayer,
                        formattedTime = "",
                        isPreview = false,
                        isMuted = false,
                        isPreReminder = isPreReminder,
                        reminderMinutes = reminderMinutes
                    )
                )

                scope.launch {
                    val container = (application as NoorApplication).container
                    val settings = container.settings.snapshotAdhanSettings()
                    val calc = container.settings.snapshotCalcConfig()
                    val tz = container.settings.snapshotLocation()?.timeZoneId ?: TimeZone.getDefault().id
                    val formattedTime = PrayerTimeEngine.formatTime(
                        prayerTimeMillis, tz, calc.use24Hour, calc.useEasternDigits
                    )

                    val shouldPlayAudio = !isPreReminder &&
                        !settings.isMuted &&
                        (mode == AdhanMode.FULL_ADHAN || mode == AdhanMode.SHORT_ALERT)

                    if (!shouldPlayAudio) {
                        // Post persistent regular notification (name + time) and stop foreground service cleanly
                        val silentNotif = buildAdhanNotification(
                            prayer = prayer,
                            formattedTime = formattedTime,
                            isPreview = false,
                            isMuted = settings.isMuted && !isPreReminder,
                            isPreReminder = isPreReminder,
                            reminderMinutes = reminderMinutes
                        )
                        notifySafely(REMINDER_NOTIF_BASE_ID + prayer.ordinal, silentNotif)
                        stopPlaybackAndSession()
                        ServiceCompat.stopForeground(this@AdhanPlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@launch
                    }

                    // Pause Quran audio if playing
                    QuranAudioService.requestPauseForAdhan(this@AdhanPlaybackService)

                    activateMediaSession(prayer, formattedTime)
                    val activeNotif = buildAdhanNotification(
                        prayer = prayer,
                        formattedTime = formattedTime,
                        isPreview = false,
                        isMuted = false,
                        isPreReminder = false,
                        reminderMinutes = 0
                    )
                    notifySafely(NOTIFICATION_ID, activeNotif)

                    val resolvedVoice = settings.resolveVoiceFor(prayer)
                    _previewingVoiceId.value = null
                    playMuezzinAudio(
                        voice = resolvedVoice,
                        volumePercent = settings.volumePercent,
                        isShort = mode == AdhanMode.SHORT_ALERT
                    )
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun parsePrayer(intent: Intent?): PrayerType {
        return intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_TYPE)
            ?.let { runCatching { PrayerType.valueOf(it) }.getOrNull() }
            ?: PrayerType.FAJR
    }

    private fun startForegroundCompat(id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            }.onFailure {
                startForeground(id, notification)
            }
        } else {
            startForeground(id, notification)
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(PowerManager::class.java) ?: return@runCatching
            val wl = wakeLock ?: pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "noor:adhan_playback_wake_lock"
            ).apply {
                setReferenceCounted(false)
            }.also { wakeLock = it }
            wl.acquire(5 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.runCatching {
            if (isHeld) release()
        }
        wakeLock = null
    }

    private fun notifySafely(id: Int, notification: Notification) {
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(id, notification)
        }
    }

    private fun activateMediaSession(prayer: PrayerType, formattedTime: String) {
        val (lCtx, isRtl) = resolveServiceLocale()
        val mark = if (isRtl) "\u200F" else ""
        val prayerLabel = lCtx.getString(prayer.labelRes)
        val title = mark + if (formattedTime.isNotBlank()) {
            lCtx.getString(R.string.prayer_notif_title, prayerLabel, formattedTime)
        } else {
            lCtx.getString(R.string.adhan_playing, prayerLabel)
        }

        val session = mediaSession ?: MediaSession(this, "AdhanPlaybackSession").also { ms ->
            ms.setCallback(object : MediaSession.Callback() {
                override fun onStop() {
                    stopAllAndFinish()
                }

                override fun onPause() {
                    stopAllAndFinish()
                }

                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    stopAllAndFinish()
                    return true
                }
            }, mainHandler)

            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM).coerceIn(0, maxVol)
            val volumeProvider = object : VolumeProvider(VOLUME_CONTROL_RELATIVE, maxVol, currentVol) {
                override fun onAdjustVolume(direction: Int) {
                    if (direction != 0) {
                        mainHandler.post { stopAllAndFinish() }
                    }
                }
            }
            ms.setPlaybackToRemote(volumeProvider)
            mediaSession = ms
        }

        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, mark + lCtx.getString(R.string.app_name))
                .build()
        )
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_STOP or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE
                )
                .setState(PlaybackState.STATE_PLAYING, 0L, 1f)
                .build()
        )
        session.isActive = true
    }

    private fun registerVolumeReceiver() {
        if (volumeReceiverRegistered) return
        val filter = IntentFilter(VOLUME_CHANGED_ACTION)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(volumeKeyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(volumeKeyReceiver, filter)
            }
            volumeReceiverRegistered = true
        }
    }

    private fun unregisterVolumeReceiver() {
        if (!volumeReceiverRegistered) return
        runCatching { unregisterReceiver(volumeKeyReceiver) }
        volumeReceiverRegistered = false
    }

    private fun playMuezzinAudio(
        voice: MuezzinVoice,
        volumePercent: Int,
        isShort: Boolean
    ) {
        stopMediaPlayerOnly()
        val uri = Uri.parse("android.resource://$packageName/${voice.rawResId}")
        val volume = (volumePercent.coerceIn(10, 100) / 100f)
        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(this@AdhanPlaybackService, uri)
                setVolume(volume, volume)
                isLooping = false
                setOnCompletionListener { stopAllAndFinish() }
                setOnErrorListener { _, _, _ ->
                    stopAllAndFinish()
                    true
                }
                prepare()
                start()
            }
            playbackStartedElapsedMs = SystemClock.elapsedRealtime()
            _isPlaying.value = true
            registerVolumeReceiver()

            if (isShort) {
                scope.launch {
                    delay(18_000L)
                    if (_isPlaying.value) stopAllAndFinish()
                }
            }
        }.onFailure {
            stopAllAndFinish()
        }
    }

    private fun resolveServiceLocale(): Pair<Context, Boolean> {
        val rawTag = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
            .toLanguageTags()
            .substringBefore(',')
        val effectiveTag = AppLanguage.resolveEffectiveTag(rawTag)
        return AppLanguage.localizedContext(this, effectiveTag) to AppLanguage.isRtl(effectiveTag)
    }

    private fun buildAdhanNotification(
        prayer: PrayerType,
        formattedTime: String,
        isPreview: Boolean,
        isMuted: Boolean,
        isPreReminder: Boolean,
        reminderMinutes: Int
    ): Notification {
        val (lCtx, isRtl) = resolveServiceLocale()
        val mark = if (isRtl) "\u200F" else ""
        val prayerLabel = lCtx.getString(prayer.labelRes)
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AdhanPlaybackService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = mark + when {
            isPreview && formattedTime.isNotBlank() ->
                "${lCtx.getString(R.string.preview_adhan)}: $prayerLabel — $formattedTime"
            isPreview -> "${lCtx.getString(R.string.preview_adhan)}: $prayerLabel"
            isPreReminder -> lCtx.getString(R.string.pre_reminder_title, prayerLabel)
            formattedTime.isNotBlank() -> lCtx.getString(R.string.prayer_notif_title, prayerLabel, formattedTime)
            else -> lCtx.getString(R.string.adhan_playing, prayerLabel)
        }
        val body = mark + when {
            isPreReminder && reminderMinutes > 0 && formattedTime.isNotBlank() ->
                lCtx.getString(R.string.pre_reminder_body_with_time, prayerLabel, reminderMinutes.toString(), formattedTime)
            isPreReminder -> lCtx.getString(R.string.pre_reminder_body, prayerLabel)
            isMuted && formattedTime.isNotBlank() ->
                lCtx.getString(R.string.prayer_notif_muted_body, prayerLabel, formattedTime)
            formattedTime.isNotBlank() ->
                lCtx.getString(R.string.prayer_notif_body_with_time, prayerLabel, formattedTime)
            else -> lCtx.getString(R.string.prayer_time_reached, prayerLabel)
        }

        val isSilentNotif = isPreReminder || isMuted
        val channelId = if (isSilentNotif) REMINDER_CHANNEL_ID else CHANNEL_ID

        // Use platform Notification.Builder with MediaStyle when actively playing Adhan so lock-screen
        // media controls & hardware volume interception are bound directly to MediaSession.
        if (!isSilentNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mediaSession != null) {
            val stopAction = Notification.Action.Builder(
                Icon.createWithResource(this, R.drawable.ic_notification_logo),
                mark + lCtx.getString(R.string.stop_short),
                stopIntent
            ).build()

            return Notification.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle(title)
                .setContentText(body)
                .setSubText(mark + lCtx.getString(R.string.adhan_volume_stop_hint))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(openAppIntent)
                .setDeleteIntent(stopIntent)
                .addAction(stopAction)
                .setStyle(
                    Notification.MediaStyle()
                        .setMediaSession(mediaSession?.sessionToken)
                        .setShowActionsInCompactView(0)
                )
                .build()
        }

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isSilentNotif) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(!isSilentNotif)
            .setAutoCancel(isSilentNotif)
            .setContentIntent(openAppIntent)

        if (!isSilentNotif) {
            builder.setDeleteIntent(stopIntent)
            builder.addAction(0, mark + lCtx.getString(R.string.stop_short), stopIntent)
        }
        return builder.build()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val (lCtx, _) = resolveServiceLocale()
            val nm = getSystemService(NotificationManager::class.java)
            val adhanChannel = NotificationChannel(
                CHANNEL_ID,
                lCtx.getString(R.string.adhan_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = lCtx.getString(R.string.adhan_channel_desc)
                setSound(null, null) // MediaPlayer manages playback & volume directly
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                lCtx.getString(R.string.adhan_reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = lCtx.getString(R.string.adhan_reminder_channel_desc)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(adhanChannel)
            nm.createNotificationChannel(reminderChannel)
        }
    }

    private fun stopMediaPlayerOnly() {
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    private fun stopPlaybackAndSession() {
        unregisterVolumeReceiver()
        stopMediaPlayerOnly()
        _isPlaying.value = false
        _previewingVoiceId.value = null
        mediaSession?.runCatching {
            setPlaybackState(
                PlaybackState.Builder()
                    .setState(PlaybackState.STATE_STOPPED, 0L, 0f)
                    .build()
            )
            isActive = false
            release()
        }
        mediaSession = null
        releaseWakeLock()
    }

    private fun stopAllAndFinish() {
        stopPlaybackAndSession()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopPlaybackAndSession()
        scope.cancel()
        super.onDestroy()
    }
}
