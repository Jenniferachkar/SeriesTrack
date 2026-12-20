package com.example.seriestrack.data.model

import com.google.gson.annotations.SerializedName

// une serie ds une liste (most-popular / search)
// nb : end_date est presque tjrs null (meme pr les series finies), et les dates
// ne st pas tjrs au meme format ("2012-10-10" ou "Sep/22/1977"...) -> on les garde en String
data class TvShow(
    val id: Int,
    val name: String,
    val permalink: String,
    @SerializedName("start_date")
    val startDate: String?,
    @SerializedName("end_date")
    val endDate: String?,
    val country: String?,
    val network: String?,
    val status: String?,
    @SerializedName("image_thumbnail_path")
    val imageThumbnailPath: String?
)
