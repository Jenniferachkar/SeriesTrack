package com.example.seriestrack.di

import com.example.seriestrack.data.remote.EpisodateApi
import com.example.seriestrack.data.remote.RetrofitInstance
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// bonus Hilt : explique a Hilt comment fabriquer ce qu'on ne peut pas annoter avec @Inject
// (EpisodateApi est une interface créée par Retrofit, Gson vient d'une lib)
// SingletonComponent = vit aussi longtemps que l'app -> une seule instance
// rq : on garde RetrofitInstance du cours (slide 86), le module ne fait que le "brancher"
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideEpisodateApi(): EpisodateApi = RetrofitInstance.api

    @Provides
    @Singleton
    fun provideGson(): Gson = RetrofitInstance.gson
}
