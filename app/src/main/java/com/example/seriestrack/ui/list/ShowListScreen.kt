package com.example.seriestrack.ui.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.seriestrack.R
import com.example.seriestrack.data.model.TvShow
import com.example.seriestrack.ui.components.ErrorView

// nb d'elements avant la fin a partir duquel on charge la page suivante
// (on charge un peu avant d'etre tt en bas, c'est plus fluide)
private const val LOAD_MORE_THRESHOLD = 4

// ecran 1 : barre de recherche + grille paginée
// l'ecran ne connait pas le NavController, il remonte juste le permalink cliqué
// selectedPermalink : seulement en mode tablette (2 panneaux) pr surligner la serie ouverte
@OptIn(ExperimentalMaterial3Api::class) // PullToRefreshBox + TopAppBar st encore experimentaux
@Composable
fun ShowListScreen(
    onShowClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedPermalink: String? = null,
    viewModel: ShowListViewModel = hiltViewModel() // bonus Hilt (avant : viewModel())
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    // snackbar qd le pull-to-refresh plante (la liste reste affichée derriere)
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshErrorMsg = stringResource(R.string.list_refresh_error)
    val refreshFailed = (state as? ShowListUiState.Success)?.refreshFailed == true
    LaunchedEffect(refreshFailed) {
        if (refreshFailed) {
            snackbarHostState.showSnackbar(refreshErrorMsg)
            // apres (et pas avant) sinon la clé change et la snackbar disparait direct
            viewModel.onRefreshErrorShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            SearchField(
                query = query,
                onQueryChange = viewModel::onQueryChange,
                onSearch = viewModel::onSearch,
                onClear = viewModel::onClearQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // bonus pull-to-refresh : on tire la grille vers le bas -> viewModel.refresh()
            PullToRefreshBox(
                isRefreshing = (state as? ShowListUiState.Success)?.isRefreshing == true,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                // bonus animations : fondu entre Loading / Error / Success
                // contentKey = la classe de l'etat -> pas d'animation qd on passe de Success a
                // Success (nouvelle page), sinon la grille clignoterait a chaque page
                AnimatedContent(
                    targetState = state,
                    contentKey = { it::class },
                    transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
                    label = "listState"
                ) { s ->
                    // when exhaustif sur la sealed interface
                    when (s) {
                        is ShowListUiState.Loading -> ShowGridSkeleton()

                        is ShowListUiState.Error -> ErrorView(
                            error = s.error,
                            onRetry = viewModel::retry
                        )

                        is ShowListUiState.Success -> {
                            if (s.shows.isEmpty()) {
                                EmptyResultView(query = s.query)
                            } else {
                                // key(query) : nouvelle recherche = nouvelle grille qui repart en haut
                                // (bug trouvé en testant : si l'API repond pdt le fondu de 300 ms,
                                // AnimatedContent reutilisait l'ancienne grille avec son scroll ->
                                // on arrivait direct a la fin des resultats)
                                key(s.query) {
                                    ShowGrid(
                                        state = s,
                                        onShowClick = onShowClick,
                                        onLoadMore = viewModel::loadNextPage,
                                        onRetryLoadMore = viewModel::retry,
                                        selectedPermalink = selectedPermalink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// barre de recherche en haut (OutlinedTextField + croix pr effacer)
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text(stringResource(R.string.search_placeholder)) },
        leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search_icon))
        },
        trailingIcon = {
            // la croix n'apparait que s'il y a du texte (avec un petit zoom, bonus animations)
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                IconButton(onClick = {
                    onClear()
                    focusManager.clearFocus()
                }) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.search_clear))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        // bouton "loupe" du clavier = lancer la recherche tt de suite (sans attendre le debounce)
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            onSearch()
            focusManager.clearFocus() // ferme le clavier
        })
    )
}

// la grille + la detection du bas de liste pr la pagination
@Composable
fun ShowGrid(
    state: ShowListUiState.Success,
    onShowClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetryLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    selectedPermalink: String? = null
) {
    // state de la grille ici (et pas ds ShowListScreen) : avec le key(query) au dessus,
    // chaque nouvelle recherche recrée la grille -> elle remonte en haut tte seule
    val gridState = rememberLazyGridState()

    // true qd le dernier element visible est proche de la fin
    // derivedStateOf -> ne recalcule que si le resultat change (cf slide 59)
    val reachedBottom by remember {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            layoutInfo.totalItemsCount > 0 &&
                    lastVisible >= layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }

    // on relance aussi qd isLoadingMore repasse a false : si la page reçue ne remplit
    // pas l'ecran (tablette), on est tjrs en bas et il faut charger la suivante
    LaunchedEffect(reachedBottom, state.isLoadingMore) {
        if (reachedBottom && state.canLoadMore && !state.isLoadingMore && !state.loadMoreError) {
            onLoadMore()
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp), // grille adaptative (+ de colonnes en paysage)
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // titre sur tte la largeur
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
            Text(
                text = if (state.query.isBlank()) {
                    stringResource(R.string.list_popular_title)
                } else {
                    stringResource(R.string.list_search_title, state.query)
                },
                style = MaterialTheme.typography.titleMedium
            )
        }

        // key = id de la serie (exigé par le sujet)
        items(
            items = state.shows,
            key = { show: TvShow -> show.id },
            contentType = { "show" }
        ) { show ->
            ShowCard(
                show = show,
                onClick = { onShowClick(show.permalink) },
                selected = show.permalink == selectedPermalink,
                // bonus animations : les nouvelles cartes apparaissent en fondu
                // (marche grace a la key, Compose sait quelle carte est nouvelle)
                modifier = Modifier.animateItem()
            )
        }

        // pied de liste : chargement / erreur / fin
        item(span = { GridItemSpan(maxLineSpan) }, contentType = "footer") {
            ListFooter(
                isLoadingMore = state.isLoadingMore,
                loadMoreError = state.loadMoreError,
                isLastPage = !state.canLoadMore,
                onRetry = onRetryLoadMore
            )
        }
    }
}

@Composable
private fun ListFooter(
    isLoadingMore: Boolean,
    loadMoreError: Boolean,
    isLastPage: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingMore -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Text(stringResource(R.string.loading))
            }

            loadMoreError -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.list_load_more_error),
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedButton(onClick = onRetry) {
                    Text(stringResource(R.string.error_retry))
                }
            }

            isLastPage -> Text(
                text = stringResource(R.string.list_end),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// etat "aucun résultat" pr une recherche
@Composable
private fun EmptyResultView(query: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Text(
            text = stringResource(R.string.list_empty, query),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.list_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
