package com.example.seriestrack.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.seriestrack.ui.detail.NoSelectionView
import com.example.seriestrack.ui.detail.ShowDetailScreen
import com.example.seriestrack.ui.list.ShowListScreen

// largeur a partir de laquelle on met liste + fiche cote a cote (bonus tablette / paysage)
// 600dp = debut des ecrans "medium" ds les guidelines Material -> ttes les tablettes
// + quasi tous les tels en paysage
private const val TWO_PANE_MIN_WIDTH_DP = 600

// durée des animations de navigation
private const val NAV_ANIM_MS = 300

// tte la navigation de l'app est ici, les ecrans eux ne connaissent pas le NavController
// (ils exposent juste des lambdas onShowClick / onBack, cf slide 73)
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController()
) {
    // serie ouverte ds le panneau de droite (mode 2 panneaux seulement)
    // rememberSaveable -> survit a la rotation. On garde le MutableState (pas "by") pr le
    // passer aux destinations sans recréer le graphe de nav a chaque changement
    val selectedState = rememberSaveable { mutableStateOf<String?>(null) }

    NavHost(
        navController = navController,
        startDestination = ShowList,
        // bonus animations : la fiche arrive par la droite et repart par la droite au retour
        enterTransition = {
            slideIntoContainer(SlideDirection.Start, tween(NAV_ANIM_MS)) + fadeIn(tween(NAV_ANIM_MS))
        },
        exitTransition = { fadeOut(tween(NAV_ANIM_MS)) },
        popEnterTransition = { fadeIn(tween(NAV_ANIM_MS)) },
        popExitTransition = {
            slideOutOfContainer(SlideDirection.End, tween(NAV_ANIM_MS)) + fadeOut(tween(NAV_ANIM_MS))
        }
    ) {

        composable<ShowList> {
            ListDetailLayout(
                twoPane = isTwoPane(),
                selectedState = selectedState,
                onOpenFullScreen = { permalink ->
                    navController.navigate(ShowDetail(permalink)) {
                        // evite d'ouvrir 2 fois la fiche si on clique 2x tres vite
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<ShowDetail> { backStackEntry ->
            if (isTwoPane()) {
                // cas inverse : fiche en plein ecran puis on tourne en paysage
                // -> on revient a la liste et la fiche s'affiche ds le panneau de droite
                LaunchedEffect(Unit) {
                    selectedState.value = backStackEntry.toRoute<ShowDetail>().permalink
                    navController.popBackStack()
                }
            }
            // rq : pas besoin de passer le permalink, c'est le ViewModel qui le recupere
            // avec savedStateHandle.toRoute<ShowDetail>()
            ShowDetailScreen(
                onBack = {
                    // si on appuie 2 fois sur retour on risque de vider la pile -> ecran blanc
                    // donc on depile seulement s'il y a un ecran avant
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    }
                }
            )
        }
    }
}

// true si l'ecran est assez large pr 2 panneaux
// LocalConfiguration change a la rotation -> recomposition auto
@Composable
private fun isTwoPane(): Boolean =
    LocalConfiguration.current.screenWidthDp >= TWO_PANE_MIN_WIDTH_DP

// ecran "liste" : sur tel juste la liste, en mode 2 panneaux liste a gauche + fiche a droite
// rq : ShowListScreen est tjrs appelé au meme endroit (1er enfant de la Row) -> a la rotation
// Compose garde la grille et sa position de scroll au lieu de tt recréer
@Composable
private fun ListDetailLayout(
    twoPane: Boolean,
    selectedState: MutableState<String?>,
    onOpenFullScreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = selectedState.value

    // on passe de paysage (fiche ouverte a droite) a portrait :
    // on ouvre la fiche en plein ecran pr ne pas "perdre" la serie
    LaunchedEffect(twoPane) {
        if (!twoPane) {
            selectedState.value?.let { permalink ->
                selectedState.value = null
                onOpenFullScreen(permalink)
            }
        }
    }

    // bouton retour du tel : ferme d'abord la fiche de droite, puis quitte l'appli
    BackHandler(enabled = twoPane && selected != null) {
        selectedState.value = null
    }

    Row(modifier.fillMaxSize()) {
        ShowListScreen(
            onShowClick = { permalink ->
                if (twoPane) selectedState.value = permalink else onOpenFullScreen(permalink)
            },
            selectedPermalink = if (twoPane) selected else null,
            modifier = if (twoPane) Modifier.weight(0.45f) else Modifier.fillMaxSize()
        )
        if (twoPane) {
            VerticalDivider()
            if (selected == null) {
                NoSelectionView(Modifier.weight(0.55f).fillMaxHeight())
            } else {
                // le panneau de droite a SON propre petit NavHost qui demarre direct sur
                // ShowDetail(permalink) -> le ShowDetailViewModel lit le permalink avec toRoute
                // exactement comme sur tel, pas besoin de modifier le VM
                // key(selected) : nouvelle serie cliquée = nouveau NavHost = nouveau ViewModel
                key(selected) {
                    val paneNavController = rememberNavController()
                    NavHost(
                        navController = paneNavController,
                        startDestination = ShowDetail(selected),
                        modifier = Modifier.weight(0.55f)
                    ) {
                        composable<ShowDetail> {
                            ShowDetailScreen(
                                onBack = { selectedState.value = null },
                                isPane = true
                            )
                        }
                    }
                }
            }
        }
    }
}
