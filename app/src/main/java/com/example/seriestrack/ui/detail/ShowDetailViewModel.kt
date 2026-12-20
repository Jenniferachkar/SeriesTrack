package com.example.seriestrack.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.seriestrack.data.model.Episode
import com.example.seriestrack.data.repository.ShowRepository
import com.example.seriestrack.navigation.ShowDetail
import com.example.seriestrack.ui.components.UiError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ViewModel de la fiche
// le SavedStateHandle contient les arguments de la route -> on y lit le permalink
// direct, l'ecran n'a pas besoin de le passer (cf sujet)
// bonus Hilt : Hilt fournit le SavedStateHandle ET le repository
@HiltViewModel
class ShowDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ShowRepository
) : ViewModel() {

    private val permalink: String = savedStateHandle.toRoute<ShowDetail>().permalink

    private val _uiState = MutableStateFlow<ShowDetailUiState>(ShowDetailUiState.Loading)
    val uiState: StateFlow<ShowDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadDetails()
    }

    // public car aussi appelé par le bouton Réessayer
    fun loadDetails() {
        if (loadJob?.isActive == true) return // double clic sur Réessayer -> 1 seul appel
        loadJob = viewModelScope.launch {
            _uiState.value = ShowDetailUiState.Loading
            val result = repository.getDetails(permalink)
            _uiState.value = result.fold(
                onSuccess = { show ->
                    ShowDetailUiState.Success(
                        show = show,
                        episodesBySeason = groupEpisodesBySeason(show.episodes.orEmpty())
                    )
                },
                onFailure = { ShowDetailUiState.Error(UiError.from(it)) }
            )
        }
    }
}

// tri par saison puis par n° d'episode, puis groupBy -> Map<saison, episodes>
// distinctBy : au cas ou l'API renvoie 2x le meme episode (sinon 2 keys identiques
// ds la LazyColumn = crash)
// rq : sortie du VM (fonction "pure") -> testable direct ds les tests unitaires
internal fun groupEpisodesBySeason(episodes: List<Episode>): Map<Int, List<Episode>> =
    episodes
        .sortedWith(compareBy({ it.season }, { it.episode }))
        .distinctBy { it.season to it.episode }
        .groupBy { it.season }
