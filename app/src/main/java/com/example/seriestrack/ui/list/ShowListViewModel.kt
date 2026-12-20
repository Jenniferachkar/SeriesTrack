package com.example.seriestrack.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.seriestrack.data.model.ShowListResponse
import com.example.seriestrack.data.repository.ShowRepository
import com.example.seriestrack.ui.components.UiError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

// temps d'attente apres la derniere lettre tapée avant de lancer la recherche (bonus debounce)
const val SEARCH_DEBOUNCE_MS = 500L

// ViewModel de l'ecran liste : gere la recherche + la pagination
// meme structure que ProductViewModel du cours (slide 89)
// bonus Hilt : @HiltViewModel + @Inject -> Hilt donne le repository tt seul
// (ds les tests on fait juste ShowListViewModel(ShowRepository(fausseApi, Gson())))
@HiltViewModel
class ShowListViewModel @Inject constructor(
    private val repository: ShowRepository
) : ViewModel() {

    // etat de l'ecran : prive en ecriture, public en lecture
    private val _uiState = MutableStateFlow<ShowListUiState>(ShowListUiState.Loading)
    val uiState: StateFlow<ShowListUiState> = _uiState.asStateFlow()

    // texte tapé ds la barre de recherche (gardé ici -> survit a la rotation)
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // recherche vraiment lancée (≠ du texte tapé tant que le debounce n'est pas passé)
    private var currentQuery = ""

    // infos de pagination
    private var currentPage = 0 // derniere page chargée
    private var totalPages = 0  // "pages" renvoyé par l'API

    // la requete en cours, pr pouvoir l'annuler si on relance une recherche
    private var loadJob: Job? = null

    init {
        // 1er chargement des que le VM est créé (et pas ds le composable sinon ca
        // relance la requete a chaque recomposition / rotation)
        loadFirstPage()
        observeQuery()
    }

    // bonus debounce : la recherche se lance tte seule qd on arrete de taper pdt 500 ms
    // -> 1 seul appel pr "arrow" au lieu de 5 (a, ar, arr, arro, arrow)
    // rq : pas de distinctUntilChanged ici, c'est le test q != currentQuery qui evite les
    // appels en double (sinon bug si on efface puis retape le meme mot tres vite)
    @OptIn(FlowPreview::class) // debounce est encore marqué "preview" ds kotlinx.coroutines
    private fun observeQuery() {
        viewModelScope.launch {
            _query
                .debounce(SEARCH_DEBOUNCE_MS)
                .map { it.trim() }
                .collect { q ->
                    if (q != currentQuery) {
                        currentQuery = q
                        loadFirstPage() // une nouvelle recherche repart tjrs de la page 1
                    }
                }
        }
    }

    fun onQueryChange(newText: String) {
        _query.value = newText
    }

    // touche "rechercher" du clavier : on lance tt de suite sans attendre le debounce
    fun onSearch() {
        val q = _query.value.trim()
        // meme recherche que celle deja affichée -> pas besoin de rappeler l'API
        if (q == currentQuery && _uiState.value !is ShowListUiState.Error) return
        currentQuery = q
        loadFirstPage()
    }

    // croix ds la barre de recherche -> on revient aux populaires direct
    fun onClearQuery() {
        _query.value = ""
        if (currentQuery.isNotEmpty()) {
            currentQuery = ""
            loadFirstPage()
        }
    }

    // bouton Réessayer : soit la page suivante a planté, soit la 1ere
    fun retry() {
        val state = _uiState.value
        if (state is ShowListUiState.Success && state.loadMoreError) {
            loadNextPage()
        } else {
            loadFirstPage()
        }
    }

    // bonus pull-to-refresh : on recharge la page 1 MAIS on laisse la liste affichée
    // pdt le chargement (pas d'ecran Loading) -> juste le rond en haut
    fun refresh() {
        val state = _uiState.value
        if (state !is ShowListUiState.Success) {
            loadFirstPage()
            return
        }
        if (state.isRefreshing) return
        loadJob?.cancel() // si une page suivante chargeait on l'abandonne, on repart de 0
        _uiState.value = state.copy(isRefreshing = true, isLoadingMore = false, refreshFailed = false)

        loadJob = viewModelScope.launch {
            val result = fetchPage(1)
            _uiState.value = result.fold(
                onSuccess = { response -> firstPageState(response) },
                onFailure = {
                    // on garde ce qu'on avait + un msg en snackbar
                    state.copy(isRefreshing = false, isLoadingMore = false, refreshFailed = true)
                }
            )
        }
    }

    // appelé par l'ecran une fois la snackbar affichée (sinon elle reviendrait a chaque rotation)
    fun onRefreshErrorShown() {
        val state = _uiState.value
        if (state is ShowListUiState.Success && state.refreshFailed) {
            _uiState.value = state.copy(refreshFailed = false)
        }
    }

    private fun loadFirstPage() {
        loadJob?.cancel() // si une autre page chargeait encore on l'arrete
        currentPage = 0
        totalPages = 0
        _uiState.value = ShowListUiState.Loading

        loadJob = viewModelScope.launch {
            val result = fetchPage(1)
            _uiState.value = result.fold(
                onSuccess = { response -> firstPageState(response) },
                onFailure = { ShowListUiState.Error(UiError.from(it)) }
            )
        }
    }

    // etat apres avoir reçu la page 1 (commun a loadFirstPage et refresh)
    private fun firstPageState(response: ShowListResponse): ShowListUiState.Success {
        currentPage = 1
        totalPages = response.pages
        return ShowListUiState.Success(
            shows = response.tvShows.orEmpty().distinctBy { it.id },
            query = currentQuery,
            canLoadMore = currentPage < totalPages
        )
    }

    // appelé par l'ecran qd on arrive en bas de la grille
    fun loadNextPage() {
        val state = _uiState.value
        if (state !is ShowListUiState.Success) return
        // pas d'appel en double pdt un chargement (exigence du sujet)
        if (state.isLoadingMore || state.isRefreshing || loadJob?.isActive == true) return
        // on ne demande jamais une page apres la derniere
        if (currentPage >= totalPages) return

        _uiState.value = state.copy(isLoadingMore = true, loadMoreError = false)

        loadJob = viewModelScope.launch {
            val nextPage = currentPage + 1
            val result = fetchPage(nextPage)
            _uiState.value = result.fold(
                onSuccess = { response ->
                    currentPage = nextPage
                    totalPages = response.pages
                    // distinctBy : most-popular peut renvoyer une serie deja vue sur la page
                    // d'avant (le classement bouge) -> doublon = crash de la grille car meme key !
                    val allShows = (state.shows + response.tvShows.orEmpty()).distinctBy { it.id }
                    state.copy(
                        shows = allShows,
                        canLoadMore = currentPage < totalPages,
                        isLoadingMore = false,
                        loadMoreError = false
                    )
                },
                onFailure = {
                    // on garde ce qui est deja affiché, juste un msg + Réessayer en bas
                    state.copy(isLoadingMore = false, loadMoreError = true)
                }
            )
        }
    }

    // populaires ou recherche selon s'il y a un texte
    private suspend fun fetchPage(page: Int): Result<ShowListResponse> =
        if (currentQuery.isBlank()) {
            repository.getPopular(page)
        } else {
            repository.search(currentQuery, page)
        }
}
