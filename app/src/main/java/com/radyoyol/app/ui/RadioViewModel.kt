package com.radyoyol.app.ui

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.radyoyol.app.RadyoYolApp
import com.radyoyol.app.data.model.RadioCategory
import com.radyoyol.app.data.model.RadioStation
import com.radyoyol.app.media.RadioMediaLibraryService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

enum class StationSort {
    POPULAR,
    ALPHABETICAL,
}

data class RadioUiState(
    val categories: List<RadioCategory> = emptyList(),
    val cities: List<String> = emptyList(),
    val filteredStations: List<RadioStation> = emptyList(),
    val favoriteStations: List<RadioStation> = emptyList(),
    val recentStations: List<RadioStation> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val selectedCategoryId: String? = null,
    val selectedCity: String? = null,
    val searchQuery: String = "",
    val currentStation: RadioStation? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val icyTitle: String = "",
    val playerError: String? = null,
    val sleepMinutesRemaining: Int? = null,
    val isDarkTheme: Boolean = false,
    val isScanning: Boolean = false,
    val stationSort: StationSort = StationSort.POPULAR,
)

class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as RadyoYolApp).repository

    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val selectedCity = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val currentStation = MutableStateFlow<RadioStation?>(null)
    private val isPlaying = MutableStateFlow(false)
    private val isBuffering = MutableStateFlow(false)
    private val icyTitle = MutableStateFlow("")
    private val playerError = MutableStateFlow<String?>(null)
    private val prefs = application.getSharedPreferences("radyokabin_prefs", android.content.Context.MODE_PRIVATE)
    private val sleepMinutesRemaining = MutableStateFlow<Int?>(null)
    private val isDarkTheme = MutableStateFlow(prefs.getBoolean("dark_theme", false))
    private val isScanning = MutableStateFlow(false)
    private val stationSort = MutableStateFlow(StationSort.POPULAR)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var sleepTimerJob: Job? = null

    val uiState: StateFlow<RadioUiState> = combine(
        repository.catalog,
        repository.observeFavoriteIds(),
        repository.observeRecentStations(),
        selectedCategoryId,
        selectedCity,
        searchQuery,
        currentStation,
        isPlaying,
        isBuffering,
        icyTitle,
        playerError,
        sleepMinutesRemaining,
        isDarkTheme,
        isScanning,
        stationSort,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val catalog = values[0] as com.radyoyol.app.data.model.StationCatalog
        @Suppress("UNCHECKED_CAST")
        val favIds = values[1] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val recents = values[2] as List<RadioStation>
        val catId = values[3] as String?
        val city = values[4] as String?
        val query = values[5] as String
        val curStation = values[6] as RadioStation?
        val playing = values[7] as Boolean
        val buffering = values[8] as Boolean
        val icy = values[9] as String
        val error = values[10] as String?
        val sleepMin = values[11] as Int?
        val dark = values[12] as Boolean
        val scanning = values[13] as Boolean
        val sort = values[14] as StationSort

        val trCollator = java.text.Collator.getInstance(java.util.Locale("tr", "TR")).apply {
            strength = java.text.Collator.PRIMARY
        }

        val filtered = catalog.stations.filter { st ->
            val matchCat = catId == null || st.category == catId
            val matchCity = city == null || st.city.equals(city, ignoreCase = true)
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                st.name.lowercase().contains(q) ||
                st.city.lowercase().contains(q)
            matchCat && matchCity && matchQuery
        }.let { list ->
            when (sort) {
                StationSort.POPULAR -> list.sortedByDescending { it.votes }
                StationSort.ALPHABETICAL -> list.sortedWith { a, b -> trCollator.compare(a.name, b.name) }
            }
        }

        val favStations = catalog.stations.filter { it.id in favIds }

        RadioUiState(
            categories = catalog.categories,
            cities = repository.getCities(),
            filteredStations = filtered,
            favoriteStations = favStations,
            recentStations = recents,
            favoriteIds = favIds,
            selectedCategoryId = catId,
            selectedCity = city,
            searchQuery = query,
            currentStation = curStation,
            isPlaying = playing,
            isBuffering = buffering,
            icyTitle = icy,
            playerError = error,
            sleepMinutesRemaining = sleepMin,
            isDarkTheme = dark,
            isScanning = scanning,
            stationSort = sort,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RadioUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureLoaded()
        }
        connectMediaController()
    }

    private fun connectMediaController() {
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, RadioMediaLibraryService::class.java))
        val future = MediaController.Builder(app, token)
            .setListener(object : MediaController.Listener {
                override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
                    extras.getString(RadioMediaLibraryService.EXTRA_ICY_TITLE)?.let {
                        icyTitle.value = it
                    }
                    if (extras.containsKey(RadioMediaLibraryService.EXTRA_IS_SCANNING)) {
                        isScanning.value = extras.getBoolean(RadioMediaLibraryService.EXTRA_IS_SCANNING)
                    }
                }
            })
            .buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    syncFromController(controller)
                    controller.addListener(controllerListener)
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    private val controllerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying.value = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            isBuffering.value = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_READY) {
                playerError.value = null
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            icyTitle.value = ""
            playerError.value = null
            val id = mediaItem?.mediaId
            currentStation.value = id?.let { repository.getStationById(it) }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val title = mediaMetadata.title?.toString()?.trim().orEmpty()
            val stationName = currentStation.value?.name.orEmpty()
            if (title.isNotEmpty() && title != stationName) {
                icyTitle.value = title
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            isBuffering.value = false
            isPlaying.value = false
            playerError.value = "Yayın bağlantısı kurulamadı. Başka bir kanal deneyin."
        }
    }

    private fun syncFromController(controller: MediaController) {
        isPlaying.value = controller.isPlaying
        isBuffering.value = controller.playbackState == Player.STATE_BUFFERING
        val mediaId = controller.currentMediaItem?.mediaId
        currentStation.value = mediaId?.let { repository.getStationById(it) }
        val icyFuture = controller.sendCustomCommand(
            SessionCommand(RadioMediaLibraryService.CMD_GET_ICY_TITLE, Bundle.EMPTY),
            Bundle.EMPTY,
        )
        icyFuture.addListener(
            {
                runCatching {
                    val res = icyFuture.get()
                    val title = res.extras.getString(RadioMediaLibraryService.EXTRA_ICY_TITLE).orEmpty()
                    if (title.isNotEmpty()) {
                        icyTitle.value = title
                    }
                    isScanning.value = res.extras.getBoolean(RadioMediaLibraryService.EXTRA_IS_SCANNING, false)
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    fun playStation(station: RadioStation) {
        val controller = mediaController ?: return
        playerError.value = null
        icyTitle.value = ""
        currentStation.value = station

        val item = MediaItem.Builder()
            .setMediaId(station.id)
            .build()
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && currentStation.value != null) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun skipNext() {
        mediaController?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        mediaController?.seekToPreviousMediaItem()
    }

    fun toggleFavorite(stationId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(stationId)
            mediaController?.sendCustomCommand(
                SessionCommand(RadioMediaLibraryService.CMD_REFRESH_FAVORITES, Bundle.EMPTY),
                Bundle.EMPTY,
            )
        }
    }

    fun selectCategory(categoryId: String?) {
        selectedCategoryId.value = if (selectedCategoryId.value == categoryId) null else categoryId
    }

    fun selectCity(city: String?) {
        selectedCity.value = if (selectedCity.value == city) null else city
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun toggleAutoScan() {
        val controller = mediaController ?: return
        if (!isScanning.value) {
            val list = uiState.value.filteredStations
            if (list.isNotEmpty()) {
                val items = list.take(100).map { MediaItem.Builder().setMediaId(it.id).build() }
                val curIdx = items.indexOfFirst { it.mediaId == currentStation.value?.id }.coerceAtLeast(0)
                controller.setMediaItems(items, curIdx, androidx.media3.common.C.TIME_UNSET)
                controller.prepare()
                controller.play()
            }
        }
        controller.sendCustomCommand(
            SessionCommand(RadioMediaLibraryService.CMD_TOGGLE_SCAN, Bundle.EMPTY),
            Bundle.EMPTY,
        )
    }

    fun playShuffle() {
        val controller = mediaController ?: return
        val item = MediaItem.Builder()
            .setMediaId(RadioMediaLibraryService.ITEM_SHUFFLE_PLAY)
            .build()
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
    }

    fun submitFeedback(
        type: String,
        stationName: String,
        city: String,
        details: String,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(8, TimeUnit.SECONDS)
                        .readTimeout(8, TimeUnit.SECONDS)
                        .build()
                    val body = FormBody.Builder()
                        .add("entry.68927348", type)
                        .add("entry.1137271192", stationName)
                        .add("entry.164065015", city.ifBlank { "Belirtilmedi" })
                        .add("entry.1162864548", details.ifBlank { "-" })
                        .build()
                    val req = Request.Builder()
                        .url("https://docs.google.com/forms/d/e/1FAIpQLSfRnQHMrJj7ECfXAnmDzJK0DQXyl1oLXyv-JhVrp7IQZ9HOYw/formResponse")
                        .post(body)
                        .build()
                    client.newCall(req).execute().use { resp -> resp.isSuccessful || resp.code in 200..399 }
                }.getOrDefault(false)
            }
            onResult(ok)
        }
    }

    fun toggleSort() {
        stationSort.value = if (stationSort.value == StationSort.POPULAR) {
            StationSort.ALPHABETICAL
        } else {
            StationSort.POPULAR
        }
    }

    fun toggleTheme() {
        val next = !isDarkTheme.value
        isDarkTheme.value = next
        prefs.edit().putBoolean("dark_theme", next).apply()
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            sleepMinutesRemaining.value = null
            return
        }
        sleepMinutesRemaining.value = minutes
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining -= 1
                sleepMinutesRemaining.value = if (remaining > 0) remaining else null
            }
            mediaController?.pause()
        }
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        mediaController?.removeListener(controllerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
