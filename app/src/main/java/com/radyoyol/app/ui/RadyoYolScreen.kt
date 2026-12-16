package com.radyoyol.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.radyoyol.app.data.model.RadioCategory
import com.radyoyol.app.data.model.RadioStation
import com.radyoyol.app.util.StationBadgeHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadyoYolScreen(
    state: RadioUiState,
    onPlayStation: (RadioStation) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectCity: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleAutoScan: () -> Unit,
    onPlayShuffle: () -> Unit,
    onSubmitFeedback: (type: String, stationName: String, city: String, details: String, onResult: (Boolean) -> Unit) -> Unit,
    onToggleSort: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchVisible by remember { mutableStateOf(false) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackInitialReportMode by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val categoryNameMap = remember(state.categories) {
        state.categories.associate { it.id to it.name }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searchVisible) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Radyo veya şehir ara...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Radyo ", fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = "Plus Auto",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Text(
                                text = "Türkiye'nin radyoları tek uygulamada • ${state.filteredStations.size} kanal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                actions = {
                    IconButton(
                        onClick = {
                            feedbackInitialReportMode = false
                            showFeedbackDialog = true
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = "Radyo Öner / Bildir",
                        )
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (state.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Tema Değiştir",
                        )
                    }
                    if (state.sleepMinutesRemaining != null) {
                        TextButton(onClick = { showSleepDialog = true }) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${state.sleepMinutesRemaining} dk")
                        }
                    } else {
                        IconButton(onClick = { showSleepDialog = true }) {
                            Icon(Icons.Default.Bedtime, contentDescription = "Uyku Zamanlayıcısı")
                        }
                    }
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) onSearchChange("")
                        },
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Ara",
                        )
                    }
                },
            )
        },
        bottomBar = {
            Column {
                if (state.isScanning) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Otomatik Tarama (9 sn)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Row {
                                TextButton(onClick = onToggleAutoScan) {
                                    Text("Bu Kanalda Kal", fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = onSkipNext) {
                                    Text("Sıradaki")
                                }
                            }
                        }
                    }
                }
                if (state.currentStation != null) {
                    MiniPlayerBar(
                        station = state.currentStation,
                        icyTitle = state.icyTitle,
                        isPlaying = state.isPlaying,
                        isBuffering = state.isBuffering,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipNext = onSkipNext,
                        onClick = { showFullPlayer = true },
                    )
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                        label = { Text("Keşfet") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                        label = { Text("Favoriler") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        label = { Text("Son Çalınan") },
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.playerError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = state.playerError,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            when (selectedTab) {
                0 -> DiscoverTab(
                    categories = state.categories,
                    selectedCategoryId = state.selectedCategoryId,
                    selectedCity = state.selectedCity,
                    stations = state.filteredStations,
                    favoriteIds = state.favoriteIds,
                    currentStationId = state.currentStation?.id,
                    categoryNameMap = categoryNameMap,
                    onSelectCategory = onSelectCategory,
                    onOpenCityFilter = { showCityDialog = true },
                    onClearCity = { onSelectCity(null) },
                    onPlayStation = onPlayStation,
                    onToggleFavorite = onToggleFavorite,
                    isScanning = state.isScanning,
                    onToggleAutoScan = onToggleAutoScan,
                    onPlayShuffle = onPlayShuffle,
                    stationSort = state.stationSort,
                    onToggleSort = onToggleSort,
                )

                1 -> StationListTab(
                    emptyMessage = "Henüz favori kanalın yok.\nKalp ikonuna dokunarak Android Auto listene de ekleyebilirsin.",
                    stations = state.favoriteStations,
                    favoriteIds = state.favoriteIds,
                    currentStationId = state.currentStation?.id,
                    categoryNameMap = categoryNameMap,
                    onPlayStation = onPlayStation,
                    onToggleFavorite = onToggleFavorite,
                )

                2 -> StationListTab(
                    emptyMessage = "Henüz dinlediğin bir radyo yok.",
                    stations = state.recentStations,
                    favoriteIds = state.favoriteIds,
                    currentStationId = state.currentStation?.id,
                    categoryNameMap = categoryNameMap,
                    onPlayStation = onPlayStation,
                    onToggleFavorite = onToggleFavorite,
                )
            }
        }
    }

    if (showFullPlayer && state.currentStation != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFullPlayer = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            FullPlayerSheet(
                station = state.currentStation,
                categoryName = categoryNameMap[state.currentStation.category] ?: state.currentStation.category,
                icyTitle = state.icyTitle,
                isPlaying = state.isPlaying,
                isBuffering = state.isBuffering,
                isFavorite = state.currentStation.id in state.favoriteIds,
                sleepMinutesRemaining = state.sleepMinutesRemaining,
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onToggleFavorite = { onToggleFavorite(state.currentStation.id) },
                onOpenSleepTimer = { showSleepDialog = true },
                onReportBroken = {
                    showFullPlayer = false
                    feedbackInitialReportMode = true
                    showFeedbackDialog = true
                },
                onFindSong = {
                    val song = state.icyTitle.trim()
                    if (song.isNotEmpty()) {
                        val query = Uri.encode(song)
                        val ytIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.youtube.com/results?search_query=$query"),
                        )
                        val ok = runCatching { context.startActivity(ytIntent) }.isSuccess
                        if (!ok) {
                            Toast.makeText(context, "Arama açılamadı.", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val shazamIntent = Intent("com.shazam.android.intent.actions.START_TAGGING")
                        val googleMusicIntent = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH")
                        val launched = runCatching { context.startActivity(shazamIntent) }.isSuccess ||
                            runCatching { context.startActivity(googleMusicIntent) }.isSuccess
                        if (!launched) {
                            Toast.makeText(
                                context,
                                "Sesle tanıma için Google uygulaması veya Shazam kurulu olmalıdır.",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
            )
        }
    }

    if (showCityDialog) {
        CityPickerDialog(
            cities = state.cities,
            selectedCity = state.selectedCity,
            onSelectCity = {
                onSelectCity(it)
                showCityDialog = false
            },
            onDismiss = { showCityDialog = false },
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            currentMinutes = state.sleepMinutesRemaining,
            onSelectMinutes = {
                onSetSleepTimer(it)
                showSleepDialog = false
            },
            onDismiss = { showSleepDialog = false },
        )
    }

    if (showFeedbackDialog) {
        SuggestOrReportDialog(
            isReportModeInitial = feedbackInitialReportMode,
            currentStation = state.currentStation,
            onSubmit = { type, stName, stCity, stDetails ->
                showFeedbackDialog = false
                onSubmitFeedback(type, stName, stCity, stDetails) { success ->
                    val msg = if (success) {
                        "Bildiriminiz iletildi, teşekkürler!"
                    } else {
                        "Gönderilemedi, internet bağlantınızı kontrol edin."
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showFeedbackDialog = false },
        )
    }
}

@Composable
private fun DiscoverTab(
    categories: List<RadioCategory>,
    selectedCategoryId: String?,
    selectedCity: String?,
    stations: List<RadioStation>,
    favoriteIds: Set<String>,
    currentStationId: String?,
    categoryNameMap: Map<String, String>,
    onSelectCategory: (String?) -> Unit,
    onOpenCityFilter: () -> Unit,
    onClearCity: () -> Unit,
    onPlayStation: (RadioStation) -> Unit,
    onToggleFavorite: (String) -> Unit,
    isScanning: Boolean,
    onToggleAutoScan: () -> Unit,
    onPlayShuffle: () -> Unit,
    stationSort: StationSort,
    onToggleSort: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = true,
                    onClick = onToggleSort,
                    leadingIcon = {
                        Icon(
                            imageVector = if (stationSort == StationSort.ALPHABETICAL) {
                                Icons.Default.SortByAlpha
                            } else {
                                Icons.AutoMirrored.Filled.TrendingUp
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(if (stationSort == StationSort.ALPHABETICAL) "Sıra: A-Z" else "Sıra: Popüler") },
                )
            }
            item {
                FilterChip(
                    selected = isScanning,
                    onClick = onToggleAutoScan,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(if (isScanning) "Taramayı Durdur" else "Oto Tara") },
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = onPlayShuffle,
                    leadingIcon = {
                        Icon(
                            Icons.Default.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Karışık Çal") },
                )
            }
            item {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("Tümü") },
                )
            }
            item {
                FilterChip(
                    selected = selectedCity != null,
                    onClick = {
                        if (selectedCity != null) onClearCity() else onOpenCityFilter()
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.LocationCity,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(selectedCity ?: "Şehirler") },
                )
            }
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategoryId == cat.id,
                    onClick = { onSelectCategory(cat.id) },
                    label = { Text(cat.name) },
                )
            }
        }

        StationListTab(
            emptyMessage = "Seçilen filtreye uygun radyo bulunamadı.",
            stations = stations,
            favoriteIds = favoriteIds,
            currentStationId = currentStationId,
            categoryNameMap = categoryNameMap,
            onPlayStation = onPlayStation,
            onToggleFavorite = onToggleFavorite,
        )
    }
}

@Composable
private fun StationListTab(
    emptyMessage: String,
    stations: List<RadioStation>,
    favoriteIds: Set<String>,
    currentStationId: String?,
    categoryNameMap: Map<String, String>,
    onPlayStation: (RadioStation) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    if (stations.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = emptyMessage,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(stations, key = { it.id }) { station ->
            StationRowCard(
                station = station,
                categoryName = categoryNameMap[station.category] ?: station.category,
                isFavorite = station.id in favoriteIds,
                isPlayingCurrent = station.id == currentStationId,
                onClick = { onPlayStation(station) },
                onToggleFavorite = { onToggleFavorite(station.id) },
            )
        }
    }
}

@Composable
private fun StationRowCard(
    station: RadioStation,
    categoryName: String,
    isFavorite: Boolean,
    isPlayingCurrent: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlayingCurrent) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StationArtwork(station = station, size = 50.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isPlayingCurrent) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${station.city} • $categoryName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StationArtwork(station: RadioStation, size: androidx.compose.ui.unit.Dp) {
    val (startInt, endInt) = remember(station.category) {
        StationBadgeHelper.categoryGradientColors(station.category)
    }
    val initials = remember(station.name) {
        StationBadgeHelper.initialsFor(station.name)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(startInt), Color(endInt)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.34f).sp,
        )
        if (station.logoUrl.isNotBlank()) {
            AsyncImage(
                model = station.logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun MiniPlayerBar(
    station: RadioStation,
    icyTitle: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StationArtwork(station = station, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = icyTitle.ifBlank { "Canlı Yayın • ${station.city}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .size(22.dp),
                    strokeWidth = 2.5.dp,
                )
            } else {
                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Oynat/Duraklat",
                    )
                }
            }
            IconButton(onClick = onSkipNext) {
                Icon(Icons.Default.SkipNext, contentDescription = "Sonraki Kanal")
            }
        }
    }
}

@Composable
private fun FullPlayerSheet(
    station: RadioStation,
    categoryName: String,
    icyTitle: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isFavorite: Boolean,
    sleepMinutesRemaining: Int?,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onReportBroken: () -> Unit,
    onFindSong: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StationArtwork(station = station, size = 160.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            text = station.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${station.city} • $categoryName",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = icyTitle.ifBlank { "Canlı Radyo Yayını" },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(24.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onSkipPrevious, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Önceki", modifier = Modifier.size(34.dp))
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(68.dp)
                    .clickable(onClick = onTogglePlayPause),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isBuffering) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Oynat/Duraklat",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }
            IconButton(onClick = onSkipNext, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.SkipNext, contentDescription = "Sonraki", modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = onOpenSleepTimer) {
                Icon(
                    imageVector = Icons.Default.Bedtime,
                    contentDescription = "Uyku Zamanlayıcısı",
                    tint = if (sleepMinutesRemaining != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onFindSong) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (icyTitle.isNotBlank()) "Şarkıyı YouTube'da Aç" else "Şarkıyı Bul")
            }
            TextButton(onClick = onReportBroken) {
                Icon(
                    imageVector = Icons.Default.ReportProblem,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Bozuk Yayın Bildir")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CityPickerDialog(
    cities: List<String>,
    selectedCity: String?,
    onSelectCity: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Şehir Seç") },
        text = {
            LazyColumn(modifier = Modifier.height(340.dp)) {
                item {
                    TextButton(onClick = { onSelectCity(null) }) {
                        Text("Tüm Şehirler", fontWeight = if (selectedCity == null) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                items(cities) { city ->
                    TextButton(onClick = { onSelectCity(city) }) {
                        Text(city, fontWeight = if (selectedCity == city) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        },
    )
}

@Composable
private fun SleepTimerDialog(
    currentMinutes: Int?,
    onSelectMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(null to "Kapalı", 15 to "15 Dakika", 30 to "30 Dakika", 45 to "45 Dakika", 60 to "60 Dakika")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Uyku Zamanlayıcısı") },
        text = {
            Column {
                options.forEach { (mins, label) ->
                    TextButton(onClick = { onSelectMinutes(mins) }) {
                        Text(
                            text = if (currentMinutes == mins && mins != null) "$label (Aktif)" else label,
                            fontWeight = if (currentMinutes == mins) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        },
    )
}

@Composable
private fun SuggestOrReportDialog(
    isReportModeInitial: Boolean,
    currentStation: RadioStation?,
    onSubmit: (type: String, stationName: String, city: String, details: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var isReportMode by remember { mutableStateOf(isReportModeInitial) }
    var stationName by remember {
        mutableStateOf(if (isReportModeInitial) currentStation?.name.orEmpty() else "")
    }
    var city by remember {
        mutableStateOf(if (isReportModeInitial) currentStation?.city.orEmpty() else "")
    }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isReportMode) "Bozuk Yayın Bildir" else "Yeni Radyo Öner") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isReportMode,
                        onClick = {
                            isReportMode = false
                            stationName = ""
                            city = ""
                        },
                        label = { Text("Radyo Öner") },
                    )
                    FilterChip(
                        selected = isReportMode,
                        onClick = {
                            isReportMode = true
                            stationName = currentStation?.name.orEmpty()
                            city = currentStation?.city.orEmpty()
                        },
                        label = { Text("Bozuk Yayın") },
                    )
                }
                OutlinedTextField(
                    value = stationName,
                    onValueChange = { stationName = it },
                    label = { Text("Radyo Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Şehir (Örn: Kahramanmaraş)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = {
                        Text(if (isReportMode) "Sorun Açıklaması" else "Web Sitesi / Yayın Linki (Varsa)")
                    },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = stationName.isNotBlank(),
                onClick = {
                    val typeLabel = if (isReportMode) "Bozuk Yayın" else "Radyo Öner"
                    val fullDetails = buildString {
                        if (isReportMode && currentStation != null) {
                            append("Stream: ${currentStation.streamUrl}")
                            if (details.isNotBlank()) append(" | ")
                        }
                        append(details)
                    }
                    onSubmit(typeLabel, stationName.trim(), city.trim(), fullDetails.trim())
                },
            ) {
                Text("Gönder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
