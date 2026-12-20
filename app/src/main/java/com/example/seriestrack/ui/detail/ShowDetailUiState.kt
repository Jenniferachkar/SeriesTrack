package com.example.seriestrack.ui.detail

import com.example.seriestrack.data.model.Episode
import com.example.seriestrack.data.model.ShowDetails
import com.example.seriestrack.ui.components.UiError

// etats de la fiche detaillée
sealed interface ShowDetailUiState {

    data object Loading : ShowDetailUiState

    // episodesBySeason : episodes deja groupés par saison par le VM
    // (cle = n° de saison) -> l'ecran a juste a afficher
    data class Success(
        val show: ShowDetails,
        val episodesBySeason: Map<Int, List<Episode>>
    ) : ShowDetailUiState

    data class Error(val error: UiError) : ShowDetailUiState
}
