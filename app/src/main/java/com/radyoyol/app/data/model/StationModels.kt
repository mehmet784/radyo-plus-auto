package com.radyoyol.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class StationCatalog(
    val version: Int = 1,
    val updatedAt: String = "",
    val categories: List<RadioCategory> = emptyList(),
    val stations: List<RadioStation> = emptyList(),
)

@Serializable
data class RadioCategory(
    val id: String,
    val name: String,
)

@Serializable
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val category: String,
    val city: String = "Ulusal",
    val bitrate: Int = 0,
    val codec: String = "MP3",
    val votes: Int = 0,
)
