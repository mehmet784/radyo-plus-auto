package com.radyoyol.app.data.repository

import android.content.Context
import com.radyoyol.app.BuildConfig
import com.radyoyol.app.data.local.FavoriteEntity
import com.radyoyol.app.data.local.RadioDao
import com.radyoyol.app.data.local.RadioDatabase
import com.radyoyol.app.data.local.RecentEntity
import com.radyoyol.app.data.model.RadioCategory
import com.radyoyol.app.data.model.RadioStation
import com.radyoyol.app.data.model.StationCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class RadioRepository(private val context: Context) {

    companion object {
        private val REMOTE_CATALOG_URL: String get() = BuildConfig.REMOTE_CATALOG_URL
        private const val CACHED_FILE_NAME = "cached_stations.json"
    }

    private val dao: RadioDao = RadioDatabase.getInstance(context).radioDao()
    private val json = Json { ignoreUnknownKeys = true }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val _catalog = MutableStateFlow(StationCatalog())
    val catalog: StateFlow<StationCatalog> = _catalog.asStateFlow()

    @Volatile
    private var loaded = false

    suspend fun ensureLoaded() {
        if (loaded) return
        withContext(Dispatchers.IO) {
            if (loaded) return@withContext
            val cachedFile = File(context.filesDir, CACHED_FILE_NAME)
            val rawJson = when {
                cachedFile.exists() -> cachedFile.readText()
                else -> context.assets.open("stations.json").bufferedReader().use { it.readText() }
            }
            val parsed = runCatching { json.decodeFromString<StationCatalog>(rawJson) }
                .getOrElse {
                    val fallback = context.assets.open("stations.json").bufferedReader().use { r -> r.readText() }
                    json.decodeFromString<StationCatalog>(fallback)
                }
            _catalog.value = parsed
            loaded = true

            if (REMOTE_CATALOG_URL.isNotBlank()) {
                refreshFromRemote()
            }
        }
    }

    suspend fun refreshFromRemote() {
        if (REMOTE_CATALOG_URL.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(REMOTE_CATALOG_URL).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val body = resp.body?.string() ?: return@use
                    val parsed = json.decodeFromString<StationCatalog>(body)
                    if (parsed.stations.isNotEmpty()) {
                        File(context.filesDir, CACHED_FILE_NAME).writeText(body)
                        _catalog.value = parsed
                    }
                }
            }
        }
    }

    fun getCategories(): List<RadioCategory> = _catalog.value.categories

    fun getStations(): List<RadioStation> = _catalog.value.stations

    fun getStationById(id: String): RadioStation? =
        _catalog.value.stations.firstOrNull { it.id == id }

    fun getStationsByCategory(categoryId: String): List<RadioStation> =
        _catalog.value.stations.filter { it.category == categoryId }

    fun getCities(): List<String> {
        val trCollator = java.text.Collator.getInstance(java.util.Locale("tr", "TR")).apply {
            strength = java.text.Collator.PRIMARY
        }
        return _catalog.value.stations
            .map { it.city }
            .distinct()
            .sortedWith { a, b ->
                when {
                    a == "Ulusal" && b != "Ulusal" -> -1
                    b == "Ulusal" && a != "Ulusal" -> 1
                    else -> trCollator.compare(a, b)
                }
            }
    }

    fun getStationsByCity(city: String): List<RadioStation> =
        _catalog.value.stations.filter { it.city.equals(city, ignoreCase = true) }

    fun searchStations(query: String): List<RadioStation> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return _catalog.value.stations
        return _catalog.value.stations.filter {
            it.name.lowercase().contains(q) ||
                it.city.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }
    }

    fun observeFavoriteIds(): Flow<Set<String>> =
        dao.observeFavoriteIds().map { it.toSet() }

    fun observeRecentStations(): Flow<List<RadioStation>> =
        dao.observeRecentIds().map { ids ->
            val map = _catalog.value.stations.associateBy { it.id }
            ids.mapNotNull { map[it] }
        }

    suspend fun getFavoriteStations(): List<RadioStation> {
        ensureLoaded()
        val map = _catalog.value.stations.associateBy { it.id }
        return dao.getFavoriteIds().mapNotNull { map[it] }
    }

    suspend fun getRecentStations(): List<RadioStation> {
        ensureLoaded()
        val map = _catalog.value.stations.associateBy { it.id }
        return dao.getRecentIds().mapNotNull { map[it] }
    }

    suspend fun isFavorite(stationId: String): Boolean = dao.isFavorite(stationId)

    suspend fun toggleFavorite(stationId: String): Boolean {
        return if (dao.isFavorite(stationId)) {
            dao.deleteFavorite(stationId)
            false
        } else {
            dao.insertFavorite(FavoriteEntity(stationId = stationId))
            true
        }
    }

    suspend fun recordPlayed(stationId: String) {
        dao.upsertRecent(RecentEntity(stationId = stationId, playedAt = System.currentTimeMillis()))
    }
}
