package com.example.ui.state

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.NoorApplication
import com.example.R
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.ReciterEntity
import com.example.data.local.SurahEntity
import com.example.data.remote.EditionDto
import com.example.data.repository.QuranDownloadResult
import com.example.domain.model.QuranPreferences
import com.example.domain.model.QuranReadingTheme
import com.example.service.QuranAudioService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuranPlaybackState(
    val isPlaying: Boolean = false,
    val activeSurahNumber: Int? = null,
    val activeAyahIndex: Int = -1,
    val activeGlobalAyahNumber: Int? = null,
    val speed: Float = 1.0f,
    val repeatAyah: Boolean = false,
    val sleepMinutesRemaining: Int = 0
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NoorApplication
    private val repo = app.container.quranRepository
    private val settings = app.container.settings

    val surahs: StateFlow<List<SurahEntity>> = repo.surahsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val juzNumbers: StateFlow<List<Int>> = repo.juzNumbersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repo.bookmarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reciters: StateFlow<List<ReciterEntity>> = repo.recitersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedSurahs: StateFlow<List<DownloadedSurahEntity>> = repo.downloadedSurahsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prefs: StateFlow<QuranPreferences> = settings.quranPrefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuranPreferences())

    val isVerified: StateFlow<Boolean> = settings.quranVerifiedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _isDownloadingQuran = MutableStateFlow(false)
    val isDownloadingQuran: StateFlow<Boolean> = _isDownloadingQuran.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0)
    val downloadProgress: StateFlow<Int> = _downloadProgress.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _searchResults = MutableStateFlow<List<AyahEntity>>(emptyList())
    val searchResults: StateFlow<List<AyahEntity>> = _searchResults.asStateFlow()

    private val _playback = MutableStateFlow(QuranPlaybackState())
    val playback: StateFlow<QuranPlaybackState> = _playback.asStateFlow()

    private val _translationEditions = MutableStateFlow<List<EditionDto>>(emptyList())
    val translationEditions: StateFlow<List<EditionDto>> = _translationEditions.asStateFlow()

    private val _isLoadingTranslation = MutableStateFlow(false)
    val isLoadingTranslation: StateFlow<Boolean> = _isLoadingTranslation.asStateFlow()

    private val _translationError = MutableStateFlow<String?>(null)
    val translationError: StateFlow<String?> = _translationError.asStateFlow()

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controllerDeferred: CompletableDeferred<MediaController?>? = null
    private var sleepTimerJob: Job? = null
    private var currentSurahAyahs: List<AyahEntity> = emptyList()

    init {
        viewModelScope.launch {
            if (reciters.value.isEmpty()) {
                repo.refreshReciters()
            }
        }
    }

    private suspend fun awaitMediaController(): MediaController? {
        mediaController?.let { return it }
        controllerDeferred?.let { return it.await() }

        val deferred = CompletableDeferred<MediaController?>()
        controllerDeferred = deferred
        val token = SessionToken(app, ComponentName(app, QuranAudioService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val controller = runCatching { future.get() }.getOrNull()
                if (controller != null) {
                    mediaController = controller
                    controller.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            _playback.value = _playback.value.copy(isPlaying = isPlaying)
                        }

                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            val idx = controller.currentMediaItemIndex
                            val ayah = currentSurahAyahs.getOrNull(idx)
                            _playback.value = _playback.value.copy(
                                activeAyahIndex = idx,
                                activeGlobalAyahNumber = ayah?.numberGlobal
                            )
                        }
                    })
                } else {
                    controllerDeferred = null
                    controllerFuture = null
                }
                deferred.complete(controller)
            },
            ContextCompat.getMainExecutor(app)
        )
        return deferred.await()
    }

    fun observeSurahAyahs(surahNumber: Int) = repo.observeAyahsBySurah(surahNumber)

    fun downloadFullQuran() {
        if (_isDownloadingQuran.value) return
        viewModelScope.launch {
            _isDownloadingQuran.value = true
            _downloadProgress.value = 0
            _errorMessage.value = null
            when (val result = repo.downloadFullQuran { _downloadProgress.value = it }) {
                is QuranDownloadResult.Verified -> {
                    _downloadProgress.value = 100
                    repo.refreshReciters()
                }
                is QuranDownloadResult.Error -> {
                    _errorMessage.value = result.message
                }
            }
            _isDownloadingQuran.value = false
        }
    }

    fun refreshReciters() {
        viewModelScope.launch {
            repo.refreshReciters()
                .onFailure { _errorMessage.value = app.getString(R.string.error_reciters) }
        }
    }

    fun loadTranslationEditions() {
        if (_translationEditions.value.isNotEmpty() || _isLoadingTranslation.value) return
        viewModelScope.launch {
            _isLoadingTranslation.value = true
            _translationError.value = null
            repo.fetchTranslationEditions()
                .onSuccess { list -> _translationEditions.value = list }
                .onFailure { _translationError.value = app.getString(R.string.error_network) }
            _isLoadingTranslation.value = false
        }
    }

    fun selectTranslation(edition: String, translatorName: String, surahNumber: Int) {
        viewModelScope.launch {
            _isLoadingTranslation.value = true
            _translationError.value = null
            settings.updateQuranTranslation(enabled = true, edition = edition, translatorName = translatorName)
            repo.fetchAndCacheSurahTranslation(surahNumber, edition)
                .onFailure { _translationError.value = app.getString(R.string.error_network) }
            _isLoadingTranslation.value = false
        }
    }

    fun ensureTranslationForSurah(surahNumber: Int) {
        val p = prefs.value
        if (!p.showTranslation || p.selectedTranslationEdition.isBlank()) return
        viewModelScope.launch {
            val ayahs = repo.getAyahsBySurahOnce(surahNumber)
            val missing = ayahs.any { it.translationEdition != p.selectedTranslationEdition || it.translationText.isNullOrBlank() }
            if (missing) {
                _isLoadingTranslation.value = true
                repo.fetchAndCacheSurahTranslation(surahNumber, p.selectedTranslationEdition)
                    .onFailure { _translationError.value = app.getString(R.string.error_network) }
                _isLoadingTranslation.value = false
            }
        }
    }

    fun disableTranslation() {
        viewModelScope.launch {
            _translationError.value = null
            settings.updateQuranTranslation(enabled = false)
        }
    }

    fun search(query: String) {
        viewModelScope.launch {
            _searchResults.value = repo.searchAyahs(query)
        }
    }

    fun toggleBookmark(ayah: AyahEntity, surahName: String, currentlyBookmarked: Boolean) {
        viewModelScope.launch { repo.toggleBookmark(ayah, surahName, currentlyBookmarked) }
    }

    fun deleteBookmark(numberGlobal: Int) {
        viewModelScope.launch { repo.deleteBookmark(numberGlobal) }
    }

    fun saveLastRead(surahNumber: Int, ayahInSurah: Int) {
        viewModelScope.launch { settings.updateLastRead(surahNumber, ayahInSurah) }
    }

    fun updateFontSize(sizeSp: Float) {
        viewModelScope.launch { settings.updateQuranFontSize(sizeSp) }
    }

    fun updateLineSpacing(spacing: Float) {
        viewModelScope.launch { settings.updateQuranLineSpacing(spacing) }
    }

    fun updateReadingTheme(theme: QuranReadingTheme) {
        viewModelScope.launch { settings.updateQuranTheme(theme) }
    }

    fun updateKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settings.updateQuranKeepScreenOn(enabled) }
    }

    fun updatePageViewMode(enabled: Boolean) {
        viewModelScope.launch { settings.updateQuranPageView(enabled) }
    }

    fun selectReciter(edition: String) {
        viewModelScope.launch { settings.updateSelectedReciter(edition) }
    }

    fun playSurah(surahNumber: Int, startIndex: Int = 0, surahName: String = "${app.getString(R.string.surah_label)} $surahNumber") {
        viewModelScope.launch {
            val controller = awaitMediaController() ?: run {
                _errorMessage.value = app.getString(R.string.error_audio_init)
                return@launch
            }
            val ayahs = repo.getAyahsBySurahOnce(surahNumber)
            if (ayahs.isEmpty()) return@launch
            currentSurahAyahs = ayahs
            val edition = prefs.value.selectedReciterEdition
            val apiAudioMap = repo.resolveSurahAudioUrls(surahNumber, edition)
            val reciterArabicName = reciters.value.firstOrNull { it.identifier == edition }?.name ?: "تلاوة قرآنية"

            val items = ayahs.map { ayah ->
                val url = apiAudioMap[ayah.numberGlobal]
                    ?: repo.getAyahAudioUrl(edition, ayah.numberGlobal)
                MediaItem.Builder()
                    .setUri(Uri.parse(url))
                    .setMediaId("${ayah.numberGlobal}")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("$surahName • آية ${ayah.numberInSurah}")
                            .setArtist(reciterArabicName)
                            .build()
                    )
                    .build()
            }

            controller.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
            controller.repeatMode = if (_playback.value.repeatAyah) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
            controller.setPlaybackSpeed(_playback.value.speed)
            controller.prepare()
            controller.play()

            _playback.value = _playback.value.copy(
                activeSurahNumber = surahNumber,
                activeAyahIndex = startIndex,
                activeGlobalAyahNumber = ayahs.getOrNull(startIndex)?.numberGlobal,
                isPlaying = true
            )
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun skipNextAyah() {
        mediaController?.seekToNextMediaItem()
    }

    fun skipPreviousAyah() {
        mediaController?.seekToPreviousMediaItem()
    }

    fun toggleRepeatAyah() {
        val next = !_playback.value.repeatAyah
        mediaController?.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _playback.value = _playback.value.copy(repeatAyah = next)
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val idx = speeds.indexOf(_playback.value.speed)
        val nextSpeed = speeds[(idx + 1) % speeds.size]
        mediaController?.setPlaybackSpeed(nextSpeed)
        _playback.value = _playback.value.copy(speed = nextSpeed)
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _playback.value = _playback.value.copy(sleepMinutesRemaining = 0)
            return
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes
            while (remaining > 0) {
                _playback.value = _playback.value.copy(sleepMinutesRemaining = remaining)
                delay(60_000L)
                remaining--
            }
            mediaController?.pause()
            _playback.value = _playback.value.copy(sleepMinutesRemaining = 0, isPlaying = false)
        }
    }

    fun downloadSurahAudio(surahNumber: Int) {
        repo.enqueueSurahAudioDownload(prefs.value.selectedReciterEdition, surahNumber)
    }

    fun deleteSurahAudio(edition: String, surahNumber: Int) {
        viewModelScope.launch { repo.deleteDownloadedSurah(edition, surahNumber) }
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        controllerDeferred?.cancel()
        controllerDeferred = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        super.onCleared()
    }
}
