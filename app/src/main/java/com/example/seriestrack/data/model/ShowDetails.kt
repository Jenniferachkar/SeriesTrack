package com.example.seriestrack.data.model

import com.google.gson.annotations.SerializedName

// fiche complete d'une serie (endpoint show-details)
// presque tt est nullable : on a vu pdt l'etape 0 que bcp de champs peuvent etre null
// (youtube_link, end_date, countdown...)
data class ShowDetails(
    val id: Int,
    val name: String,
    val permalink: String,
    val description: String?, // contient du HTML (des <br> surtout) -> nettoyé ds l'UI
    @SerializedName("start_date")
    val startDate: String?,
    @SerializedName("end_date")
    val endDate: String?,
    val country: String?,
    val status: String?,
    // runtime et rating_count : nombres ds nos tests mais on les lit en String pr
    // accepter aussi "60" ou "" (un "" en Int ferait planter tte la fiche)
    val runtime: String?, // en minutes
    val network: String?,
    @SerializedName("youtube_link")
    val youtubeLink: String?,
    @SerializedName("image_path")
    val imagePath: String?,
    @SerializedName("image_thumbnail_path")
    val imageThumbnailPath: String?,
    val rating: String?, // !! arrive en String ds le JSON ("9.1052") et pas en nombre
    @SerializedName("rating_count")
    val ratingCount: String?,
    val countdown: Countdown?, // null si pas de prochain episode prévu
    val genres: List<String>?,
    val pictures: List<String>?, // liste d'url d'images
    val episodes: List<Episode>?
)

// un episode de la liste "episodes"
// air_date est en GMT, format "2012-10-11 00:00:00"
data class Episode(
    val season: Int,
    val episode: Int,
    val name: String?,
    @SerializedName("air_date")
    val airDate: String?
)

// prochain episode (meme champs qu'un Episode en fait)
// ex pr les simpsons : {"season":38,"episode":12,"name":"The Offendables","air_date":"2026-12-21 01:00:00"}
data class Countdown(
    val season: Int,
    val episode: Int,
    val name: String?,
    @SerializedName("air_date")
    val airDate: String?
)
