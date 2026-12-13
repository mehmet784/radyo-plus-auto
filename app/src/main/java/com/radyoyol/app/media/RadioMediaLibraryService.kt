package com.radyoyol.app.media

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import com.radyoyol.app.MainActivity
import com.radyoyol.app.R
import com.radyoyol.app.RadyoYolApp
import com.radyoyol.app.data.model.RadioStation
import com.radyoyol.app.data.repository.RadioRepository
import com.radyoyol.app.util.StationBadgeHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class RadioMediaLibraryService : MediaLibraryService() {

    companion object {
        const val ROOT_ID = "root"
        const val SUGGESTED_ROOT_ID = "suggested_root"
        const val TAB_FAVORITES = "tab_favorites"
        const val TAB_CATEGORIES = "tab_categories"
        const val TAB_CITIES = "tab_cities"
        const val TAB_RECENTS = "tab_recents"
        const val PREFIX_CATEGORY = "cat_"
        const val PREFIX_CITY = "city_"

        const val EXTRA_STATION_CATEGORY = "extra_station_category"
        const val EXTRA_STATION_CITY = "extra_station_city"
        const val EXTRA_ICY_TITLE = "extra_icy_title"
        const val EXTRA_IS_SCANNING = "extra_is_scanning"
        const val ITEM_SHUFFLE_PLAY = "item_shuffle_play"
        const val ITEM_AUTO_SCAN = "item_auto_scan"
        const val CMD_GET_ICY_TITLE = "com.radyoyol.app.CMD_GET_ICY_TITLE"
        const val CMD_TOGGLE_FAVORITE = "com.radyoyol.app.CMD_TOGGLE_FAVORITE"
        const val CMD_REFRESH_FAVORITES = "com.radyoyol.app.CMD_REFRESH_FAVORITES"
        const val CMD_TOGGLE_SCAN = "com.radyoyol.app.CMD_TOGGLE_SCAN"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: RadioRepository
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var sessionPlayer: RadioForwardingPlayer
    private var mediaLibrarySession: MediaLibrarySession? = null

    @Volatile
    private var currentIcyTitle: String = ""

    @Volatile
    private var isScanning: Boolean = false
    @Volatile
    private var scanSecondsLeft: Int = 9
    private var scanJob: Job? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        repository = (application as RadyoYolApp).repository
        serviceScope.launch { repository.ensureLoaded() }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        sessionPlayer = RadioForwardingPlayer(exoPlayer)

        exoPlayer.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentIcyTitle = ""
                publishIcyTitle("")
                val stationId = mediaItem?.mediaId ?: return
                serviceScope.launch {
                    repository.recordPlayed(stationId)
                    refreshFavoriteButton(stationId)
                }
            }

            override fun onMetadata(metadata: Metadata) {
                for (i in 0 until metadata.length()) {
                    val entry = metadata[i]
                    if (entry is IcyInfo) {
                        val icy = entry.title?.trim().orEmpty()
                        if (icy.isNotEmpty() && icy != currentIcyTitle) {
                            currentIcyTitle = icy
                            publishIcyTitle(icy)
                        }
                    }
                }
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                val icy = mediaMetadata.title?.toString()?.trim().orEmpty()
                val stationName = exoPlayer.currentMediaItem?.mediaMetadata?.title?.toString().orEmpty()
                if (icy.isNotEmpty() && icy != stationName && icy != currentIcyTitle) {
                    currentIcyTitle = icy
                    publishIcyTitle(icy)
                }
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, sessionPlayer, LibraryCallback())
            .setSessionActivity(pendingIntent)
            .setBitmapLoader(CachedBitmapLoader(cacheDir.resolve("aa_art_cache")))
            .build()

        serviceScope.launch {
            refreshFavoriteButton(exoPlayer.currentMediaItem?.mediaId)
        }
    }

    private fun publishIcyTitle(title: String) {
        val extras = Bundle().apply {
            putString(EXTRA_ICY_TITLE, title)
            putBoolean(EXTRA_IS_SCANNING, isScanning)
        }
        mediaLibrarySession?.setSessionExtras(extras)
        sessionPlayer.notifyMetadataUpdated()
    }

    private fun setScanning(enabled: Boolean) {
        isScanning = enabled
        scanJob?.cancel()
        if (enabled) {
            scanSecondsLeft = 9
            scanJob = serviceScope.launch {
                while (isActive && isScanning) {
                    for (sec in 9 downTo 1) {
                        if (!isScanning) break
                        scanSecondsLeft = sec
                        publishIcyTitle(currentIcyTitle)
                        delay(1_000L)
                    }
                    if (!isScanning) break
                    if (exoPlayer.mediaItemCount > 1) {
                        if (exoPlayer.hasNextMediaItem()) {
                            exoPlayer.seekToNextMediaItem()
                        } else {
                            exoPlayer.seekToDefaultPosition(0)
                        }
                        exoPlayer.play()
                    }
                }
            }
        }
        publishIcyTitle(currentIcyTitle)
        serviceScope.launch {
            refreshFavoriteButton(exoPlayer.currentMediaItem?.mediaId)
        }
    }

    private suspend fun refreshFavoriteButton(stationId: String?) {
        val session = mediaLibrarySession ?: return
        val isFav = stationId != null && repository.isFavorite(stationId)
        val favButton = CommandButton.Builder(
            if (isFav) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED,
        )
            .setDisplayName(if (isFav) "Favoriden Çıkar" else "Favoriye Ekle")
            .setIconResId(if (isFav) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_FAVORITE, Bundle.EMPTY))
            .build()

        val scanButton = CommandButton.Builder(
            if (isScanning) CommandButton.ICON_CHECK_CIRCLE_FILLED else CommandButton.ICON_RADIO,
        )
            .setDisplayName(if (isScanning) "Bu Kanalda Kal" else "Oto Tara (9 sn)")
            .setIconResId(if (isScanning) R.drawable.ic_check else R.drawable.ic_scan)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_SCAN, Bundle.EMPTY))
            .build()

        session.setCustomLayout(ImmutableList.of(favButton, scanButton))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onDestroy() {
        mediaLibrarySession?.run {
            exoPlayer.release()
            release()
            mediaLibrarySession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    @OptIn(UnstableApi::class)
    private inner class RadioForwardingPlayer(player: Player) : ForwardingPlayer(player) {
        private val listeners = CopyOnWriteArraySet<Player.Listener>()

        override fun addListener(listener: Player.Listener) {
            listeners.add(listener)
            super.addListener(listener)
        }

        override fun removeListener(listener: Player.Listener) {
            listeners.remove(listener)
            super.removeListener(listener)
        }

        override fun getMediaMetadata(): MediaMetadata {
            val base = super.getMediaMetadata()
            if (isScanning) {
                val scanText = "Oto Tarama (${scanSecondsLeft} sn) • Kalmak için ✓"
                return base.buildUpon()
                    .setArtist(scanText)
                    .setSubtitle(scanText)
                    .build()
            }
            val icy = currentIcyTitle
            if (icy.isBlank()) return base
            return base.buildUpon()
                .setArtist(icy)
                .setSubtitle(icy)
                .build()
        }

        fun notifyMetadataUpdated() {
            val updated = mediaMetadata
            listeners.forEach { it.onMediaMetadataChanged(updated) }
        }
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()
                .add(SessionCommand(CMD_GET_ICY_TITLE, Bundle.EMPTY))
                .add(SessionCommand(CMD_TOGGLE_FAVORITE, Bundle.EMPTY))
                .add(SessionCommand(CMD_REFRESH_FAVORITES, Bundle.EMPTY))
                .add(SessionCommand(CMD_TOGGLE_SCAN, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            return when (customCommand.customAction) {
                CMD_GET_ICY_TITLE -> {
                    val bundle = Bundle().apply {
                        putString(EXTRA_ICY_TITLE, currentIcyTitle)
                        putBoolean(EXTRA_IS_SCANNING, isScanning)
                    }
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS, bundle))
                }

                CMD_TOGGLE_SCAN -> {
                    setScanning(!isScanning)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }

                CMD_TOGGLE_FAVORITE -> serviceScope.future {
                    val stationId = exoPlayer.currentMediaItem?.mediaId
                    if (stationId != null) {
                        repository.toggleFavorite(stationId)
                        notifyFavoritesChanged(stationId)
                    }
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }

                CMD_REFRESH_FAVORITES -> serviceScope.future {
                    notifyFavoritesChanged(exoPlayer.currentMediaItem?.mediaId)
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }

                else -> super.onCustomCommand(session, controller, customCommand, args)
            }
        }

        private suspend fun notifyFavoritesChanged(currentStationId: String?) {
            refreshFavoriteButton(currentStationId)
            val favCount = repository.getFavoriteStations().size
            mediaLibrarySession?.notifyChildrenChanged(TAB_FAVORITES, favCount, null)
            mediaLibrarySession?.notifyChildrenChanged(SUGGESTED_ROOT_ID, favCount.coerceAtLeast(1), null)
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            if (params?.isSuggested == true) {
                val suggestedRoot = buildBrowsableItem(
                    SUGGESTED_ROOT_ID,
                    "Size Özel",
                    MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS,
                )
                return Futures.immediateFuture(LibraryResult.ofItem(suggestedRoot, params))
            }
            val rootItem = buildBrowsableItem(ROOT_ID, "Radyo Plus Auto", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
            return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
            repository.ensureLoaded()
            val items: List<MediaItem> = when {
                parentId == ROOT_ID -> listOf(
                    buildBrowsableItem(TAB_FAVORITES, "Favoriler", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
                    buildBrowsableItem(TAB_CATEGORIES, "Kategoriler", MediaMetadata.MEDIA_TYPE_FOLDER_GENRES),
                    buildBrowsableItem(TAB_CITIES, "Şehirler", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED),
                    buildBrowsableItem(TAB_RECENTS, "Son Çalınan", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
                )

                parentId == SUGGESTED_ROOT_ID -> {
                    val favs = repository.getFavoriteStations()
                    val recents = repository.getRecentStations()
                    val combined = LinkedHashMap<String, RadioStation>()
                    favs.forEach { combined[it.id] = it }
                    recents.forEach { combined.putIfAbsent(it.id, it) }
                    if (combined.size < 10) {
                        repository.getStations().take(15).forEach { combined.putIfAbsent(it.id, it) }
                    }
                    val shuffleItem = MediaItem.Builder()
                        .setMediaId(ITEM_SHUFFLE_PLAY)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle("Karışık Çal (Rastgele)")
                                .setSubtitle("Tüm kanallardan rastgele")
                                .setIsBrowsable(false)
                                .setIsPlayable(true)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                                .build(),
                        )
                        .build()
                    val autoScanItem = MediaItem.Builder()
                        .setMediaId(ITEM_AUTO_SCAN)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle("Oto Tarama Başlat (9 sn)")
                                .setSubtitle("Kanalları 9 sn çalıp geçer")
                                .setIsBrowsable(false)
                                .setIsPlayable(true)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                                .build(),
                        )
                        .build()
                    listOf(shuffleItem, autoScanItem) + combined.values.map { it.toPlayableMediaItem() }
                }

                parentId == TAB_FAVORITES -> {
                    repository.getFavoriteStations().map { it.toPlayableMediaItem() }
                }

                parentId == TAB_RECENTS -> {
                    repository.getRecentStations().map { it.toPlayableMediaItem() }
                }

                parentId == TAB_CATEGORIES -> {
                    repository.getCategories().map { cat ->
                        buildBrowsableItem(
                            id = "$PREFIX_CATEGORY${cat.id}",
                            title = cat.name,
                            mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_GENRES,
                        )
                    }
                }

                parentId.startsWith(PREFIX_CATEGORY) -> {
                    val catId = parentId.removePrefix(PREFIX_CATEGORY)
                    repository.getStationsByCategory(catId).map { it.toPlayableMediaItem() }
                }

                parentId == TAB_CITIES -> {
                    repository.getCities().map { city ->
                        buildBrowsableItem(
                            id = "$PREFIX_CITY$city",
                            title = city,
                            mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                        )
                    }
                }

                parentId.startsWith(PREFIX_CITY) -> {
                    val city = parentId.removePrefix(PREFIX_CITY)
                    repository.getStationsByCity(city).map { it.toPlayableMediaItem() }
                }

                else -> return@future LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            }

            val paged = paginate(items, page, pageSize)
            LibraryResult.ofItemList(ImmutableList.copyOf(paged), params)
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> = serviceScope.future {
            repository.ensureLoaded()
            val station = repository.getStationById(mediaId)
                ?: return@future LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            LibraryResult.ofItem(station.toPlayableMediaItem(), null)
        }

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<Void>> = serviceScope.future {
            repository.ensureLoaded()
            val count = repository.searchStations(query).size
            session.notifySearchResultChanged(browser, query, count, params)
            LibraryResult.ofVoid()
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
            repository.ensureLoaded()
            val results = repository.searchStations(query).map { it.toPlayableMediaItem() }
            LibraryResult.ofItemList(ImmutableList.copyOf(paginate(results, page, pageSize)), params)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = serviceScope.future {
            repository.ensureLoaded()
            mediaItems.mapNotNull { item ->
                if (item.localConfiguration != null) {
                    item
                } else {
                    repository.getStationById(item.mediaId)?.toPlayableMediaItem()
                }
            }.toMutableList()
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = serviceScope.future {
            repository.ensureLoaded()
            if (mediaItems.size == 1 && mediaItems[0].localConfiguration == null) {
                val targetId = mediaItems[0].mediaId
                if (targetId == ITEM_SHUFFLE_PLAY) {
                    setScanning(false)
                    val shuffled = repository.getStations().shuffled().take(50).map { it.toPlayableMediaItem() }
                    return@future MediaSession.MediaItemsWithStartPosition(shuffled, 0, C.TIME_UNSET)
                }
                if (targetId == ITEM_AUTO_SCAN) {
                    val scanList = repository.getStations().shuffled().take(80).map { it.toPlayableMediaItem() }
                    setScanning(true)
                    return@future MediaSession.MediaItemsWithStartPosition(scanList, 0, C.TIME_UNSET)
                }
                val station = repository.getStationById(targetId)
                if (station != null) {
                    val categoryStations = repository.getStationsByCategory(station.category)
                    val list = if (categoryStations.isNotEmpty()) categoryStations else listOf(station)
                    val resolvedIndex = list.indexOfFirst { it.id == targetId }.coerceAtLeast(0)
                    val resolvedItems = list.map { it.toPlayableMediaItem() }
                    return@future MediaSession.MediaItemsWithStartPosition(
                        resolvedItems,
                        resolvedIndex,
                        C.TIME_UNSET,
                    )
                }
            }
            val resolved = mediaItems.mapNotNull { item ->
                if (item.localConfiguration != null) item
                else repository.getStationById(item.mediaId)?.toPlayableMediaItem()
            }
            MediaSession.MediaItemsWithStartPosition(
                resolved,
                startIndex.coerceIn(0, (resolved.size - 1).coerceAtLeast(0)),
                startPositionMs,
            )
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = serviceScope.future {
            repository.ensureLoaded()
            val lastStation = repository.getRecentStations().firstOrNull()
                ?: repository.getFavoriteStations().firstOrNull()
                ?: repository.getStations().firstOrNull()
                ?: return@future MediaSession.MediaItemsWithStartPosition(emptyList(), 0, C.TIME_UNSET)

            val categoryStations = repository.getStationsByCategory(lastStation.category)
            val list = if (categoryStations.isNotEmpty()) categoryStations else listOf(lastStation)
            val resolvedIndex = list.indexOfFirst { it.id == lastStation.id }.coerceAtLeast(0)
            MediaSession.MediaItemsWithStartPosition(
                list.map { it.toPlayableMediaItem() },
                resolvedIndex,
                C.TIME_UNSET,
            )
        }
    }

    private fun buildBrowsableItem(id: String, title: String, mediaType: Int): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(mediaType)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun RadioStation.toPlayableMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putString(EXTRA_STATION_CATEGORY, category)
            putString(EXTRA_STATION_CITY, city)
        }
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(city)
            .setGenre(category)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .setExtras(extras)

        if (logoUrl.startsWith("https://", ignoreCase = true)) {
            metadataBuilder.setArtworkUri(Uri.parse(logoUrl))
        } else {
            metadataBuilder.setArtworkData(
                StationBadgeHelper.createBadgeBytes(name, category),
                MediaMetadata.PICTURE_TYPE_FRONT_COVER,
            )
        }
        val metadata = metadataBuilder.build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(streamUrl)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun <T> paginate(list: List<T>, page: Int, pageSize: Int): List<T> {
        if (pageSize <= 0 || page < 0) return list
        val from = (page * pageSize).coerceAtMost(list.size)
        val to = ((page + 1) * pageSize).coerceAtMost(list.size)
        return list.subList(from, to)
    }

    @OptIn(UnstableApi::class)
    private class CachedBitmapLoader(private val cacheDir: File) : BitmapLoader {
        private val executor: ListeningExecutorService =
            MoreExecutors.listeningDecorator(Executors.newFixedThreadPool(4))
        private val memCache = LruCache<String, Bitmap>(120)
        private val httpClient = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()

        init {
            cacheDir.mkdirs()
        }

        override fun supportsMimeType(mimeType: String): Boolean = true

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            return executor.submit<Bitmap> {
                BitmapFactory.decodeByteArray(data, 0, data.size)
                    ?: throw IllegalArgumentException("Failed to decode bitmap")
            }
        }

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            val key = sha256(uri.toString())
            memCache.get(key)?.let { return Futures.immediateFuture(it) }

            if (uri.scheme == "radyoplus") {
                val stName = uri.getQueryParameter("name").orEmpty()
                val stCat = uri.getQueryParameter("cat").orEmpty()
                val bmp = StationBadgeHelper.createBadgeBitmap(stName, stCat)
                memCache.put(key, bmp)
                return Futures.immediateFuture(bmp)
            }

            return executor.submit<Bitmap> {
                val diskFile = File(cacheDir, "$key.png")
                if (diskFile.exists()) {
                    BitmapFactory.decodeFile(diskFile.absolutePath)?.let { bmp ->
                        memCache.put(key, bmp)
                        return@submit bmp
                    }
                }

                try {
                    val req = Request.Builder().url(uri.toString()).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        val bytes = resp.body?.bytes() ?: throw IllegalStateException("Empty body")
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: throw IllegalArgumentException("Invalid image")
                        memCache.put(key, bmp)
                        runCatching {
                            FileOutputStream(diskFile).use { out ->
                                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
                            }
                        }
                        bmp
                    }
                } catch (_: Exception) {
                    val fallback = StationBadgeHelper.createBadgeBitmap("FM", "karma")
                    memCache.put(key, fallback)
                    fallback
                }
            }
        }

        private fun sha256(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
