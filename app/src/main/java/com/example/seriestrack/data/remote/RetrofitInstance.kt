package com.example.seriestrack.data.remote

import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// singleton (object) -> une seule instance de Retrofit ds tte l'app (cf slide 86)
object RetrofitInstance {

    // tjrs finir par "/" sinon Retrofit plante (IllegalArgumentException)
    private const val BASE_URL = "https://www.episodate.com/api/"

    // le meme Gson sert a Retrofit et au repository (pr convertir tvShow, cf ShowDetailsResponse)
    val gson: Gson = Gson()

    // intercepteur pr voir les requetes ds Logcat (filtrer sur "okhttp")
    // BASIC = juste l'url + le code de retour, mettre BODY pr voir tt le JSON
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS) // les fiches avec bcp d'episodes (Simpsons...) st lourdes
        .build()

    // by lazy : créé au 1er appel puis réutilisé
    val api: EpisodateApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(EpisodateApi::class.java)
    }
}
