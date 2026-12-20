package com.example.seriestrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.seriestrack.navigation.AppNavHost
import com.example.seriestrack.ui.theme.SeriesTrackTheme
import dagger.hilt.android.AndroidEntryPoint

// une seule activité pr tte l'app, la nav entre les 2 ecrans se fait avec Navigation Compose
// (cf cours module 06 : "approche recommandée pr la navigation interne")
// @AndroidEntryPoint (bonus Hilt) : obligatoire pr que hiltViewModel() marche ds les ecrans
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SeriesTrackTheme {
                AppNavHost()
            }
        }
    }
}
