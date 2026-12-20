package com.example.seriestrack.data.remote

import com.example.seriestrack.data.model.ShowDetailsResponse
import com.example.seriestrack.data.model.ShowListResponse
import retrofit2.http.GET
import retrofit2.http.Query

// interface Retrofit (point de depart imposé par le sujet)
// les 3 endpoints st en GET et sans clé d'API
interface EpisodateApi {

    // ex : GET https://www.episodate.com/api/most-popular?page=1
    @GET("most-popular")
    suspend fun getPopular(@Query("page") page: Int): ShowListResponse

    // ex : GET .../search?q=arrow&page=1
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("page") page: Int
    ): ShowListResponse

    // ex : GET .../show-details?q=arrow  (q = permalink ou id)
    @GET("show-details")
    suspend fun getDetails(@Query("q") permalink: String): ShowDetailsResponse
}
