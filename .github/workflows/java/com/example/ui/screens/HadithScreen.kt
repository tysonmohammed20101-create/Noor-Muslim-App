package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.HadeethCategory
import com.example.data.remote.HadeethDetail
import com.example.data.remote.HadeethEncRepository
import com.example.data.remote.HadeethSummary
import com.example.domain.prayer.PrayerTimeEngine
import com.example.ui.components.EmeraldCircleIcon
import com.example.ui.components.EmeraldGradientButton
import com.example.ui.components.EmeraldGradientCard
import com.example.ui.theme.AppScreenBackgroundBrush
import com.example.ui.theme.CardGradientStart
import com.example.ui.theme.EmeraldBorderBase
import com.example.ui.theme.EmeraldBorderSoft
import com.example.ui.theme.EmeraldSelected
import com.example.ui.theme.QuranUthmaniFontFamily
import com.example.ui.theme.TextPrimaryWhite
import com.example.ui.theme.TextSecondaryMint
import kotlinx.coroutines.launch

@Composable
fun HadithScreen(
    repository: HadeethEncRepository,
    useEasternDigits: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = categories, 1 = favorites
    var categories by remember { mutableStateOf<List<HadeethCategory>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf<HadeethCategory?>(null) }
    var hadithList by remember { mutableStateOf<List<HadeethSummary>>(emptyList()) }
    var currentPage by remember { mutableIntStateOf(1) }
    var lastPage by remember { mutableIntStateOf(1) }
    var selectedDetail by remember { mutableStateOf<HadeethDetail?>(null) }
    var favorites by remember { mutableStateOf<List<HadeethDetail>>(emptyList()) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<HadeethSummary>>(emptyList()) }

    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val navigateBack: () -> Unit = {
        when {
            selectedDetail != null -> selectedDetail = null
            selectedCategory != null -> {
                selectedCategory = null
                hadithList = emptyList()
            }
            else -> onBack()
        }
    }

    BackHandler(onBack = navigateBack)

    LaunchedEffect(reloadNonce) {
        isLoading = true
        errorMsg = null
        favorites = repository.loadFavorites()
        repository.getCategories(forceRefresh = reloadNonce > 0)
            .onSuccess { (list, _) -> categories = list }
            .onFailure { errorMsg = it.localizedMessage ?: "error" }
        isLoading = false
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        searchResults = if (q.length >= 2) {
            repository.searchCachedTitles(q)
        } else {
            emptyList()
        }
    }

    fun openCategory(cat: HadeethCategory) {
        selectedCategory = cat
        hadithList = emptyList()
        currentPage = 1
        lastPage = 1
        errorMsg = null
        scope.launch {
            isLoading = true
            repository.getHadithsByCategory(cat.id, page = 1)
                .onSuccess { page ->
                    hadithList = page.items
                    currentPage = page.currentPage
                    lastPage = page.lastPage
                }
                .onFailure { errorMsg = it.localizedMessage ?: "error" }
            isLoading = false
        }
    }

    fun loadMore() {
        val cat = selectedCategory ?: return
        if (isLoadingMore || currentPage >= lastPage) return
        scope.launch {
            isLoadingMore = true
            repository.getHadithsByCategory(cat.id, page = currentPage + 1)
                .onSuccess { page ->
                    hadithList = hadithList + page.items
                    currentPage = page.currentPage
                    lastPage = page.lastPage
                }
            isLoadingMore = false
        }
    }

    fun openHadithDetail(id: String) {
        scope.launch {
            isLoading = true
            errorMsg = null
            repository.getHadithDetail(id)
                .onSuccess { (detail, _) -> selectedDetail = detail }
                .onFailure { errorMsg = it.localizedMessage ?: "error" }
            isLoading = false
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimaryWhite,
        unfocusedTextColor = TextPrimaryWhite,
        focusedBorderColor = EmeraldBorderBase,
        unfocusedBorderColor = EmeraldBorderSoft,
        focusedPlaceholderColor = TextSecondaryMint,
        unfocusedPlaceholderColor = TextSecondaryMint,
        cursorColor = TextPrimaryWhite,
        focusedContainerColor = CardGradientStart.copy(alpha = 0.35f),
        unfocusedContainerColor = CardGradientStart.copy(alpha = 0.25f)
    )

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
                .testTag("hadith_screen")
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = navigateBack,
                    modifier = Modifier.testTag("hadith_back_button")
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
                    Text(
                        text = selectedCategory?.title ?: stringResource(R.string.hadith_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimaryWhite
                    )
                }
                selectedDetail?.let { detail ->
                    val isFav = favorites.any { it.id == detail.id }
                    IconButton(
                        onClick = {
                            scope.launch { favorites = repository.toggleFavorite(detail) }
                        },
                        modifier = Modifier.testTag("hadith_favorite_button")
                    ) {
                        EmeraldCircleIcon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isFav) R.string.hadith_remove_favorite else R.string.hadith_add_favorite
                            ),
                            circleSize = 40.dp,
                            iconSize = 22.dp
                        )
                    }
                }
            }

            when {
                selectedDetail != null -> {
                    HadithDetailView(
                        detail = selectedDetail!!,
                        modifier = Modifier.weight(1f)
                    )
                }

                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = TextPrimaryWhite)
                    }
                }

                errorMsg != null && categories.isEmpty() && selectedCategory == null -> {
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
                                    text = stringResource(R.string.error_network),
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

                selectedCategory != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(hadithList, key = { it.id }) { item ->
                            EmeraldGradientCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable { openHadithDetail(item.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmeraldCircleIcon(
                                        imageVector = Icons.Outlined.LibraryBooks,
                                        contentDescription = null,
                                        circleSize = 36.dp,
                                        iconSize = 18.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    EmeraldCircleIcon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        circleSize = 30.dp,
                                        iconSize = 18.dp
                                    )
                                }
                            }
                        }
                        if (currentPage < lastPage) {
                            item {
                                EmeraldGradientButton(
                                    onClick = { loadMore() },
                                    enabled = !isLoadingMore,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(
                                            color = TextPrimaryWhite,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.hadith_load_more),
                                        color = TextPrimaryWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.hadith_search_hint)) },
                        leadingIcon = {
                            EmeraldCircleIcon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                circleSize = 32.dp,
                                iconSize = 18.dp
                            )
                        },
                        colors = fieldColors,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("hadith_search_input")
                    )

                    if (searchQuery.trim().length >= 2) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(searchResults, key = { it.id }) { item ->
                                EmeraldGradientCard(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.clickable { openHadithDetail(item.id) }
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryWhite,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        PrimaryTabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.Transparent,
                            contentColor = TextPrimaryWhite
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                selectedContentColor = TextPrimaryWhite,
                                unselectedContentColor = TextSecondaryMint,
                                text = { Text(stringResource(R.string.hadith_categories)) }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                selectedContentColor = TextPrimaryWhite,
                                unselectedContentColor = TextSecondaryMint,
                                text = { Text(stringResource(R.string.hadith_favorites)) }
                            )
                        }

                        if (selectedTab == 0) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(categories, key = { it.id }) { cat ->
                                    EmeraldGradientCard(
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.clickable { openCategory(cat) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            EmeraldCircleIcon(
                                                imageVector = Icons.Outlined.LibraryBooks,
                                                contentDescription = null,
                                                circleSize = 42.dp,
                                                iconSize = 22.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cat.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimaryWhite
                                                )
                                                Text(
                                                    text = "${PrayerTimeEngine.formatNumber(cat.count, useEasternDigits)} حديث",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TextSecondaryMint
                                                )
                                            }
                                            EmeraldCircleIcon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                circleSize = 32.dp,
                                                iconSize = 18.dp
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (favorites.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.hadith_no_favorites),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextSecondaryMint
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(favorites, key = { it.id }) { fav ->
                                        EmeraldGradientCard(
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.clickable { selectedDetail = fav }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = fav.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimaryWhite
                                                )
                                                if (fav.grade.isNotBlank()) {
                                                    Text(
                                                        text = "${stringResource(R.string.hadith_grade)}: ${fav.grade}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = EmeraldBorderBase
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
    }
}

@Composable
private fun HadithDetailView(
    detail: HadeethDetail,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (detail.title.isNotBlank()) {
            Text(
                text = detail.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimaryWhite
            )
        }

        // Main Hadith text card
        EmeraldGradientCard(shape = RoundedCornerShape(20.dp), borderColor = EmeraldBorderBase) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = detail.hadeeth,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = QuranUthmaniFontFamily,
                        fontSize = 26.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimaryWhite
                )
                if (detail.grade.isNotBlank() || detail.attribution.isNotBlank()) {
                    HorizontalDivider(color = EmeraldBorderSoft)
                    if (detail.grade.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(EmeraldSelected)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.hadith_grade)}: ${detail.grade}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimaryWhite
                            )
                        }
                    }
                    if (detail.attribution.isNotBlank()) {
                        Text(
                            text = "${stringResource(R.string.hadith_attribution)}: ${detail.attribution}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryMint
                        )
                    }
                }
            }
        }

        if (detail.explanation.isNotBlank()) {
            EmeraldGradientCard(shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hadith_explanation),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldBorderBase
                    )
                    Text(
                        text = detail.explanation,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 30.sp),
                        color = TextPrimaryWhite
                    )
                }
            }
        }

        if (detail.hints.isNotEmpty()) {
            EmeraldGradientCard(shape = RoundedCornerShape(18.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hadith_hints),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldBorderBase
                    )
                    detail.hints.forEach { hint ->
                        Text(
                            text = "• $hint",
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 28.sp),
                            color = TextPrimaryWhite
                        )
                    }
                }
            }
        }

        if (detail.reference.isNotBlank()) {
            EmeraldGradientCard(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hadith_reference),
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldBorderBase
                    )
                    Text(
                        text = detail.reference,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryMint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
