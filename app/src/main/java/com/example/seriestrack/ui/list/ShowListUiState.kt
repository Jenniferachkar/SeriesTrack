package com.example.seriestrack.ui.list

import com.example.seriestrack.data.model.TvShow
import com.example.seriestrack.ui.components.UiError

// etats possibles de l'ecran liste (sealed interface comme ds le cours, slide 88)
sealed interface ShowListUiState {

    // chargement de la 1ere page (squelette de grille a l'ecran)
    data object Loading : ShowListUiState

    // on a au moins une page. Si shows est vide -> etat "aucun résultat"
    data class Success(
        val shows: List<TvShow>,         // liste cumulée de ttes les pages chargées
        val query: String,               // recherche en cours ("" = séries populaires)
        val canLoadMore: Boolean,        // false qd on est a la derniere page
        val isLoadingMore: Boolean = false, // page suivante en cours -> rond en bas de la grille
        val loadMoreError: Boolean = false, // la page suivante a planté -> bouton Réessayer en bas
        val isRefreshing: Boolean = false,  // bonus pull-to-refresh : rond en haut pdt le rechargement
        val refreshFailed: Boolean = false  // le refresh a planté -> snackbar (on garde la liste)
    ) : ShowListUiState

    // erreur sur la 1ere page (pas de reseau, etc.)
    data class Error(val error: UiError) : ShowListUiState
}
