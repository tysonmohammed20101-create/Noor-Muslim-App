package com.example.ui.screens

import android.content.ComponentName
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.R
import com.example.data.local.SurahEntity
import com.example.data.local.WorldCountriesDirectory
import com.example.data.remote.AyahTimingSegment
import com.example.data.remote.ListeningAyahLine
import com.example.data.remote.Mp3QuranReciter
import com.example.data.remote.MushafRepository
import com.example.data.remote.MushafSurahMeta
import com.example.data.remote.RecitationStyle
import com.example.domain.prayer.PrayerTimeEngine
import com.example.service.QuranAudioService
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.components.MorningSunriseBackground
import com.example.ui.components.pressScale
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.RamadanGoldBorder
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QuranAudioRecitersScreen(
    mushafRepository: MushafRepository,
    localSurahs: List<SurahEntity>,
    useEasternDigits: Boolean,
    showAyahs: Boolean,
    onSetShowAyahs: (Boolean) -> Unit,
    loadRoomSurahAyahs: suspend (Int) -> List<ListeningAyahLine>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reciters by remember { mutableStateOf<List<Mp3QuranReciter>>(emptyList()) }
    var metaSurahs by remember { mutableStateOf<List<MushafSurahMeta>>(emptyList()) }
    var selectedStyle by remember { mutableStateOf<RecitationStyle?>(null) }
    var selectedReciter by remember { mutableStateOf<Mp3QuranReciter?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    var downloadedSet by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var downloadingSurah by remember { mutableStateOf<Int?>(null) }
    var downloadError by remember { mutableStateOf<String?>(null) }

    var mediaController by remember { mutableStateOf<MediaController?>(null) }
    var playingKey by remember { mutableStateOf<String?>(null) }
    var playingSurahName by remember { mutableStateOf("") }
    var isAudioPlaying by remember { mutableStateOf(false) }

    var timingReads by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var listeningAyahs by remember { mutableStateOf<List<ListeningAyahLine>>(emptyList()) }
    var isLoadingAyahs by remember { mutableStateOf(false) }
    var ayahsError by remember { mutableStateOf<String?>(null) }
    var timingSegments by remember { mutableStateOf<List<AyahTimingSegment>>(emptyList()) }
    var activeSyncedAyah by remember { mutableStateOf<Int?>(null) }

    // Connect to QuranAudioService so playback continues in the background & lock screen
    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, QuranAudioService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        var listener: Player.Listener? = null
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                isAudioPlaying = controller.isPlaying
                listener = object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        isAudioPlaying = isPlaying
                    }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        playingKey = mediaItem?.mediaId
                        playingSurahName = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                    }
                }
                controller.addListener(listener!!)
                controller.currentMediaItem?.let { item ->
                    if (controller.playbackState != Player.STATE_IDLE &&
                        controller.playbackState != Player.STATE_ENDED
                    ) {
                        playingKey = item.mediaId
                        playingSurahName = item.mediaMetadata.title?.toString().orEmpty()
                    }
                }
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            listener?.let { mediaController?.removeListener(it) }
            MediaController.releaseFuture(future)
            mediaController = null
        }
    }

    val navigateBack: () -> Unit = {
        when {
            selectedReciter != null -> {
                selectedReciter = null
                downloadError = null
            }
            selectedStyle != null -> {
                selectedStyle = null
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    BackHandler(onBack = navigateBack)

    LaunchedEffect(reloadNonce) {
        isLoading = true
        errorMsg = null
        val force = reloadNonce > 0
        mushafRepository.loadMp3QuranReciters(forceRefresh = force)
            .onSuccess { reciters = it }
            .onFailure { errorMsg = it.localizedMessage ?: "error" }
        mushafRepository.loadMushafMeta(forceRefresh = false)
            .onSuccess { (s, _) -> metaSurahs = s }
        isLoading = false
        timingReads = mushafRepository.loadAyatTimingReads(forceRefresh = force)
    }

    val activeKeyParts = remember(playingKey) {
        val parts = playingKey?.split("_").orEmpty()
        if (parts.size == 3) {
            val rId = parts[0].toIntOrNull()
            val mId = parts[1].toIntOrNull()
            val sNum = parts[2].toIntOrNull()
            if (rId != null && mId != null && sNum != null) Triple(rId, mId, sNum) else null
        } else null
    }
    val activeSurahNumber = activeKeyParts?.third
    val activeReciterForPlayback = remember(activeKeyParts, reciters, selectedReciter) {
        val parts = activeKeyParts ?: return@remember null
        reciters.firstOrNull { it.id == parts.first && it.moshafId == parts.second }
            ?: selectedReciter?.takeIf { it.id == parts.first && it.moshafId == parts.second }
    }

    LaunchedEffect(showAyahs, activeSurahNumber, activeReciterForPlayback, timingReads) {
        if (!showAyahs || activeSurahNumber == null) return@LaunchedEffect
        isLoadingAyahs = true
        ayahsError = null
        timingSegments = emptyList()
        activeSyncedAyah = null

        val roomLines = runCatching { loadRoomSurahAyahs(activeSurahNumber) }.getOrDefault(emptyList())
        if (roomLines.isNotEmpty()) {
            listeningAyahs = roomLines
        } else {
            mushafRepository.loadSurahUthmaniAyahs(activeSurahNumber)
                .onSuccess { listeningAyahs = it }
                .onFailure {
                    listeningAyahs = emptyList()
                    ayahsError = it.localizedMessage ?: "error"
                }
        }
        isLoadingAyahs = false

        val folder = activeReciterForPlayback?.serverUrl?.let { MushafRepository.normalizeFolderUrl(it) }
        val readId = if (folder != null) timingReads[folder] else null
        if (readId != null) {
            timingSegments = mushafRepository.loadAyatTimingForSurah(readId, activeSurahNumber)
        }
    }

    val hasVerifiedTiming = timingSegments.isNotEmpty()

    LaunchedEffect(showAyahs, isAudioPlaying, timingSegments, mediaController) {
        if (!showAyahs || !hasVerifiedTiming || !isAudioPlaying) return@LaunchedEffect
        val controller = mediaController ?: return@LaunchedEffect
        while (true) {
            val posMs = controller.currentPosition
            val exact = timingSegments.firstOrNull { posMs in it.startTimeMs..it.endTimeMs }
                ?: timingSegments.lastOrNull { posMs >= it.startTimeMs }
            activeSyncedAyah = exact?.ayah
            delay(250L)
        }
    }

    LaunchedEffect(selectedReciter) {
        downloadedSet = selectedReciter?.let {
            mushafRepository.downloadedSurahsForReciter(it.id, it.moshafId)
        }.orEmpty()
    }

    val surahNames: List<Pair<Int, String>> = remember(localSurahs, metaSurahs) {
        when {
            localSurahs.isNotEmpty() -> localSurahs.map { it.number to it.nameArabic }
            metaSurahs.isNotEmpty() -> metaSurahs.map { it.number to it.nameArabic }
            else -> (1..114).map { it to "سورة $it" }
        }
    }

    val murattalReciters = remember(reciters) {
        reciters.filter { it.style == RecitationStyle.MURATTAL }
    }
    val mujawwadReciters = remember(reciters) {
        reciters.filter { it.style == RecitationStyle.MUJAWWAD }
    }
    val styleReciters = when (selectedStyle) {
        RecitationStyle.MURATTAL -> murattalReciters
        RecitationStyle.MUJAWWAD -> mujawwadReciters
        null -> emptyList()
    }
    val filteredReciters = remember(styleReciters, searchQuery) {
        val q = WorldCountriesDirectory.normalizeArabic(searchQuery)
        if (q.isEmpty()) styleReciters
        else styleReciters.filter { WorldCountriesDirectory.normalizeArabic(it.name).contains(q) }
    }

    fun playSurah(reciter: Mp3QuranReciter, surahNum: Int, surahName: String) {
        val controller = mediaController ?: return
        val key = "${reciter.id}_${reciter.moshafId}_$surahNum"
        if (playingKey == key) {
            if (controller.isPlaying) controller.pause() else controller.play()
            return
        }
        val localFile = mushafRepository.localSurahAudioFile(reciter.id, reciter.moshafId, surahNum)
        val mediaUri = if (localFile.exists() && localFile.length() > 4096L) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(MushafRepository.surahAudioUrl(reciter.serverUrl, surahNum))
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(surahName)
            .setArtist(reciter.name)
            .build()
        val item = MediaItem.Builder()
            .setMediaId(key)
            .setUri(mediaUri)
            .setMediaMetadata(metadata)
            .build()
        playingKey = key
        playingSurahName = surahName
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
    }

    fun downloadSurah(reciter: Mp3QuranReciter, surahNum: Int) {
        if (downloadingSurah != null) return
        downloadError = null
        downloadingSurah = surahNum
        scope.launch {
            mushafRepository.downloadSurahAudio(reciter, surahNum)
                .onSuccess {
                    downloadedSet = mushafRepository.downloadedSurahsForReciter(reciter.id, reciter.moshafId)
                }
                .onFailure {
                    downloadError = context.getString(R.string.quran_audio_download_failed)
                }
            downloadingSurah = null
        }
    }

    fun deleteSurah(reciter: Mp3QuranReciter, surahNum: Int) {
        mushafRepository.deleteSurahAudio(reciter.id, reciter.moshafId, surahNum)
        downloadedSet = mushafRepository.downloadedSurahsForReciter(reciter.id, reciter.moshafId)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppScreenBackgroundBrush)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .testTag("quran_audio_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = navigateBack,
                    modifier = Modifier.testTag("quran_audio_back_button")
                ) {
                    EmeraldCircleIcon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.close),
                        circleSize = 40.dp,
                        iconSize = 22.dp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val headerTitle = when {
                        selectedReciter != null -> selectedReciter!!.name
                        selectedStyle == RecitationStyle.MURATTAL -> stringResource(R.string.quran_style_murattal)
                        selectedStyle == RecitationStyle.MUJAWWAD -> stringResource(R.string.quran_style_mujawwad)
                        else -> stringResource(R.string.quran_audio_card_title)
                    }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                    selectedReciter?.moshafName?.takeIf { it.isNotBlank() }?.let { narration ->
                        Text(
                            text = narration,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMint
                        )
                    }
                }
            }

            // Active playback bar (continues in background via MediaSessionService)
            if (playingKey != null && playingSurahName.isNotBlank()) {
                EmeraldGradientCard(
                    shape = RoundedCornerShape(16.dp),
                    borderColor = EmeraldBorderBase,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmeraldCircleIcon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            circleSize = 36.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.mushaf_playing_surah, playingSurahName),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryWhite,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onSetShowAyahs(!showAyahs) },
                            modifier = Modifier.testTag("toggle_listening_ayahs_button")
                        ) {
                            EmeraldCircleIcon(
                                imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                contentDescription = stringResource(
                                    if (showAyahs) R.string.audio_hide_ayahs else R.string.audio_show_ayahs
                                ),
                                circleSize = 36.dp,
                                iconSize = 20.dp,
                                circleAlpha = if (showAyahs) 1f else 0.45f
                            )
                        }
                        IconButton(onClick = {
                            val c = mediaController ?: return@IconButton
                            if (c.isPlaying) c.pause() else c.play()
                        }) {
                            EmeraldCircleIcon(
                                imageVector = if (isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.play_pause),
                                circleSize = 36.dp,
                                iconSize = 20.dp
                            )
                        }
                        IconButton(onClick = {
                            mediaController?.stop()
                            playingKey = null
                            playingSurahName = ""
                            isAudioPlaying = false
                            activeSyncedAyah = null
                            timingSegments = emptyList()
                        }) {
                            EmeraldCircleIcon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = stringResource(R.string.mushaf_stop_audio),
                                circleSize = 36.dp,
                                iconSize = 20.dp
                            )
                        }
                    }
                }
            }

            if (showAyahs && activeSurahNumber != null) {
                ListeningAyahsPanel(
                    surahNumber = activeSurahNumber,
                    ayahs = listeningAyahs,
                    isLoading = isLoadingAyahs,
                    errorMessage = ayahsError,
                    hasVerifiedTiming = hasVerifiedTiming,
                    activeAyahNumber = activeSyncedAyah,
                    useEasternDigits = useEasternDigits,
                    modifier = Modifier.weight(1f)
                )
            } else {

            downloadError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = TextPrimaryWhite)
                    }
                }

                errorMsg != null && reciters.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmeraldGradientCard(shape = RoundedCornerShape(20.dp)) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.error_reciters),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimaryWhite,
                                    textAlign = TextAlign.Center
                                )
                                EmeraldGradientButton(onClick = { reloadNonce++ }) {
                                    Text(stringResource(R.string.retry), color = TextPrimaryWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                selectedReciter != null -> {
                    val reciter = selectedReciter!!
                    val available = remember(reciter, surahNames) {
                        surahNames.filter { reciter.surahList.contains(it.first) }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(available, key = { it.first }) { (num, name) ->
                            val rowKey = "${reciter.id}_${reciter.moshafId}_$num"
                            val isPlayingThis = playingKey == rowKey
                            val isDownloaded = downloadedSet.contains(num)
                            val isDownloadingThis = downloadingSurah == num
                            EmeraldGradientCard(
                                shape = RoundedCornerShape(16.dp),
                                borderColor = if (isPlayingThis) EmeraldBorderBase else EmeraldBorderSoft,
                                modifier = Modifier.clickable { playSurah(reciter, num, name) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmeraldCircleIcon(
                                        imageVector = if (isPlayingThis && isAudioPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.play_pause),
                                        circleSize = 40.dp,
                                        iconSize = 22.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${PrayerTimeEngine.formatNumber(num, useEasternDigits)}. $name",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = QuranUthmaniFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = TextPrimaryWhite
                                        )
                                        if (isDownloaded) {
                                            Text(
                                                text = stringResource(R.string.quran_audio_downloaded),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = EmeraldBorderBase
                                            )
                                        }
                                    }
                                    when {
                                        isDownloadingThis -> {
                                            Box(
                                                modifier = Modifier.size(48.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = TextPrimaryWhite,
                                                    strokeWidth = 2.5.dp,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        isDownloaded -> {
                                            IconButton(
                                                onClick = { deleteSurah(reciter, num) },
                                                modifier = Modifier.testTag("delete_surah_audio_$num")
                                            ) {
                                                EmeraldCircleIcon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = stringResource(R.string.quran_audio_delete_surah),
                                                    circleSize = 36.dp,
                                                    iconSize = 18.dp
                                                )
                                            }
                                        }
                                        else -> {
                                            IconButton(
                                                onClick = { downloadSurah(reciter, num) },
                                                modifier = Modifier.testTag("download_surah_audio_$num")
                                            ) {
                                                EmeraldCircleIcon(
                                                    imageVector = Icons.Outlined.CloudDownload,
                                                    contentDescription = stringResource(R.string.quran_audio_download_surah),
                                                    circleSize = 36.dp,
                                                    iconSize = 18.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                selectedStyle == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RecitationStyleCard(
                                title = stringResource(R.string.quran_style_murattal),
                                subtitle = pluralStringResource(
                                    R.plurals.quran_audio_reciter_count,
                                    murattalReciters.size,
                                    PrayerTimeEngine.formatNumber(murattalReciters.size, useEasternDigits)
                                ),
                                icon = Icons.Outlined.Headphones,
                                onClick = {
                                    searchQuery = ""
                                    selectedStyle = RecitationStyle.MURATTAL
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("style_card_murattal")
                            )
                            RecitationStyleCard(
                                title = stringResource(R.string.quran_style_mujawwad),
                                subtitle = pluralStringResource(
                                    R.plurals.quran_audio_reciter_count,
                                    mujawwadReciters.size,
                                    PrayerTimeEngine.formatNumber(mujawwadReciters.size, useEasternDigits)
                                ),
                                icon = Icons.Outlined.GraphicEq,
                                onClick = {
                                    searchQuery = ""
                                    selectedStyle = RecitationStyle.MUJAWWAD
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("style_card_mujawwad")
                            )
                        }
                    }
                }

                else -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.quran_search_hint)) },
                        leadingIcon = {
                            EmeraldCircleIcon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                circleSize = 32.dp,
                                iconSize = 18.dp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimaryWhite,
                            unfocusedTextColor = TextPrimaryWhite,
                            focusedBorderColor = EmeraldBorderBase,
                            unfocusedBorderColor = EmeraldBorderSoft,
                            focusedPlaceholderColor = TextSecondaryMint,
                            unfocusedPlaceholderColor = TextSecondaryMint,
                            cursorColor = TextPrimaryWhite,
                            focusedContainerColor = CardGradientStart.copy(alpha = 0.35f),
                            unfocusedContainerColor = CardGradientStart.copy(alpha = 0.25f)
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("reciter_search_input")
                    )
                    if (filteredReciters.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.quran_audio_empty_style),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondaryMint,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredReciters, key = { "${it.id}_${it.moshafId}" }) { reciter ->
                                val countText = stringResource(
                                    R.string.quran_audio_surah_count,
                                    PrayerTimeEngine.formatNumber(reciter.surahList.size, useEasternDigits)
                                )
                                EmeraldGradientCard(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .clickable { selectedReciter = reciter }
                                        .testTag("reciter_card_${reciter.id}_${reciter.moshafId}")
                                ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = reciter.name,
                                        circleSize = 44.dp,
                                        iconSize = 24.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reciter.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimaryWhite
                                        )
                                        val meta = buildString {
                                            if (reciter.moshafName.isNotBlank()) {
                                                append(reciter.moshafName)
                                                append(" • ")
                                            }
                                            append(countText)
                                        }
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondaryMint
                                        )
                                    }
                                    EmeraldCircleIcon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        circleSize = 30.dp,
                                        iconSize = 18.dp
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun RecitationStyleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 200.dp)
            .pressScale(interaction)
            .clip(RoundedCornerShape(22.dp))
            .border(1.2.dp, RamadanGoldBorder, RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        MorningSunriseBackground(
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color(0xFF0A2B25).copy(alpha = 0.48f))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(horizontal = 14.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmeraldCircleIcon(
                imageVector = icon,
                contentDescription = title,
                circleSize = 62.dp,
                iconSize = 32.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryMint,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
