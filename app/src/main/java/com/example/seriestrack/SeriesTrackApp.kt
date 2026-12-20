package com.example.seriestrack

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

// bonus Hilt : classe Application obligatoire pr Hilt (déclarée ds le manifest avec android:name)
// @HiltAndroidApp -> Hilt genere ici le "conteneur" qui crée et garde nos dependances
@HiltAndroidApp
class SeriesTrackApp : Application()
