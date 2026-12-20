# SeriesTrack

Projet noté de Mobile Dev (Jetpack Compose) : une appli Android de 2 écrans qui affiche les séries TV de l'API [EpisoDate](https://www.episodate.com/api).

- **Écran 1** : liste des séries populaires en grille, avec une barre de recherche et une pagination infinie.
- **Écran 2** : fiche détaillée d'une série (infos, genres, résumé, prochain épisode, galerie, épisodes par saison).

Aucune donnée n'est stockée sur le téléphone, tout vient de l'API.

## Membre

| Membre | GitHub |
|---|---|
| Jennifer El Achkar | [@Jenniferachkar](https://github.com/Jenniferachkar) |

Projet réalisé **seule** (pas de binôme).

## Captures d'écran

Captures faites sur l'émulateur (Pixel « Medium Phone », API 37).

| Liste | Recherche | Fiche | Épisodes |
|---|---|---|---|
| ![liste](docs/liste.png) | ![recherche](docs/recherche.png) | ![fiche](docs/fiche.png) | ![episodes](docs/episodes.png) |

| Erreur | Tablette / paysage |
|---|---|
| ![erreur](docs/erreur.png) | ![tablette](docs/tablette.png) |

## Vidéo de démo

👉 [docs/demo.mp4](docs/demo.mp4) (2 min 50, aussi dispo dans la release v1.0)

Ce qu'on y voit, dans l'ordre : chargement (squelette animé) → scroll infini (page 2) → pull-to-refresh → recherche en direct avec debounce → fiche détaillée + résumé dépliable → épisodes par saison (en-têtes collants) → mode avion (snackbar puis écran d'erreur + Réessayer) → mode paysage avec liste et fiche côte à côte.

## APK

L'APK de debug est dans la release [v1.0](../../releases) du dépôt. Il est construit automatiquement par la CI GitHub Actions à partir du tag `v1.0` (voir plus bas).

## Lancer le projet

1. Ouvrir le dossier dans Android Studio et laisser Gradle synchroniser.
2. Lancer sur un émulateur ou un téléphone (API 24 minimum), avec Internet.

## Étape 0 : structure du JSON relevée

On a ouvert les 3 URL dans le navigateur avant d'écrire les data class. Ce qu'on a noté :

### `most-popular?page=1` et `search?q=arrow&page=1`

Même format pour les deux :

```json
{
  "total": 30420,
  "page": 1,
  "pages": 1521,
  "tv_shows": [
    {
      "id": 35624,
      "name": "The Flash",
      "permalink": "the-flash",
      "start_date": "2014-10-07",
      "end_date": null,
      "country": "US",
      "network": "The CW",
      "status": "Ended",
      "image_thumbnail_path": "https://static.episodate.com/images/tv-show/thumbnail/35624.jpg"
    }
  ]
}
```

- `page`, `pages` et `id` sont bien des nombres. `total` aussi dans nos essais, mais le sujet prévient que certains nombres peuvent arriver en texte : on le lit en `String?` (Gson accepte les deux). De toute façon l'appli ne s'en sert pas, la pagination utilise `pages`.
- `end_date` est `null` pour presque toutes les séries, même celles qui sont finies.
- Les dates ne sont pas toujours au même format : `"2012-10-10"` mais aussi `"Sep/22/1977"` (vu dans la recherche "arrow"). Donc on les garde en `String`.
- `status` peut valoir `"Running"`, `"Ended"`, `"Canceled/Ended"`...
- Certaines vignettes ont une URL cassée (ex. `.../43467.com` au lieu de `.jpg` pour Lucifer) : on met une image par défaut en cas d'erreur.
- Une recherche sans résultat renvoie `{"total":0,"page":1,"pages":0,"tv_shows":[]}`.
- 20 séries par page.
- Une même série peut revenir sur 2 pages de `most-popular` (le classement change), donc on enlève les doublons par `id` quand on ajoute une page.

### `show-details?q=arrow`

La fiche est dans un objet `tvShow` :

| Champ | Type relevé | Remarque |
|---|---|---|
| `id` | nombre | |
| `name`, `permalink`, `url` | texte | |
| `description` | texte | contient du HTML (surtout des `<br>`) |
| `description_source` | texte | pas utilisé |
| `start_date` | texte | |
| `end_date` | texte ou `null` | |
| `country`, `status`, `network` | texte | |
| `runtime` | nombre | durée d'un épisode en minutes, lu en `String?` par sécurité puis `toIntOrNull()` |
| `youtube_link` | texte ou `null` | `null` pour toutes les séries testées (arrow, the-flash, the-simpsons, breaking-bad...) |
| `image_path` | texte | grande image |
| `image_thumbnail_path` | texte | |
| `rating` | **texte** | ex. `"9.1052"` : c'est un nombre mais il arrive en String |
| `rating_count` | nombre | lu en `String?` comme `runtime` |
| `countdown` | objet ou `null` | prochain épisode : `season`, `episode`, `name`, `air_date` |
| `genres` | liste de textes | ex. `["Drama","Action","Science-Fiction"]` |
| `pictures` | liste de textes | URL d'images |
| `episodes` | liste d'objets | `season` (nombre), `episode` (nombre), `name`, `air_date` |

- `air_date` est en GMT au format `"2012-10-11 00:00:00"`. On le convertit en heure locale pour l'affichage.
- Exemple de `countdown` non null (The Simpsons) : `{"season":38,"episode":12,"name":"The Offendables","air_date":"2026-12-21 01:00:00"}`.
- Si le permalink n'existe pas, l'API renvoie `{"tvShow":[]}` (un **tableau** vide au lieu d'un objet). Avec `tvShow: ShowDetails` Gson plantait ("Expected BEGIN_OBJECT but was BEGIN_ARRAY"). Donc `ShowDetailsResponse` garde `tvShow` en `JsonElement` : le Repository vérifie que c'est un objet, sinon il renvoie une `ShowNotFoundException` et l'écran affiche « Cette série n'existe pas » (sans bouton Réessayer, ça ne servirait à rien).

## Architecture

MVVM comme dans le cours : une seule activité, Navigation Compose, un ViewModel par écran et un Repository. Les dépendances sont injectées avec Hilt (bonus).

```
com.example.seriestrack
├── SeriesTrackApp.kt            @HiltAndroidApp
├── MainActivity.kt              @AndroidEntryPoint, setContent { SeriesTrackTheme { AppNavHost() } }
├── di
│   └── NetworkModule.kt         fournit EpisodateApi et Gson à Hilt
├── navigation
│   ├── Routes.kt                @Serializable ShowList, ShowDetail(permalink)
│   └── AppNavHost.kt            NavHost, animations, mode 2 panneaux
├── data
│   ├── model                    ShowListResponse, TvShow, ShowDetailsResponse, ShowDetails (+ Episode, Countdown)
│   ├── remote                   EpisodateApi (Retrofit), RetrofitInstance (baseUrl, Gson, logs, timeouts)
│   └── repository               ShowRepository -> Result<T>, ShowNotFoundException
└── ui
    ├── list                     ShowListUiState, ShowListViewModel, ShowListScreen, ShowCard, ShowGridSkeleton
    ├── detail                   ShowDetailUiState, ShowDetailViewModel, ShowDetailScreen, NoSelectionView, DateUtils
    ├── components               LoadingView, ErrorView, UiError
    └── theme
```

Flux des données : `Écran -> ViewModel -> ShowRepository -> EpisodateApi (Retrofit) -> API`, et l'état remonte en `StateFlow` jusqu'à l'écran (`collectAsStateWithLifecycle()`).

Quelques choix :

- **États d'écran** : `sealed interface` Loading / Success / Error pour chaque écran. Pour la liste, `Success` contient aussi `isLoadingMore` (indicateur en bas), `loadMoreError` (bouton Réessayer en bas), `canLoadMore` (dernière page atteinte) et `isRefreshing` / `refreshFailed` (pull-to-refresh). Une liste vide dans `Success` = état "aucun résultat".
- **Pagination** : gérée dans `ShowListViewModel` (page courante, `pages` renvoyé par l'API, liste cumulée). On ne lance pas de requête si une autre est en cours ou si on est à la dernière page. L'écran détecte le bas de la grille avec `derivedStateOf` sur l'état de la `LazyVerticalGrid`. Les doublons entre pages sont enlevés par `id` (sinon deux `key` identiques font planter la grille).
- **Recherche** : le texte tapé est gardé dans le ViewModel. La recherche se lance toute seule 500 ms après la dernière lettre (debounce) ou tout de suite avec la touche "rechercher" du clavier, et repart toujours de la page 1. La croix vide le champ et ré-affiche les populaires.
- **Fiche** : le `ShowDetailViewModel` lit le permalink avec `savedStateHandle.toRoute<ShowDetail>()`. Les épisodes sont triés et groupés par saison (`groupEpisodesBySeason`). Tout le contenu est dans une seule `LazyColumn` (genres et galerie en `LazyRow`, un `stickyHeader` par saison). La description est nettoyée avec `AnnotatedString.fromHtml()` et repliée après 6 lignes ("Voir plus"). Si un prochain épisode est prévu, on affiche sa date en heure locale et un compte à rebours ("Dans 3 jours", avec des `plurals`). Un bouton ouvre la bande-annonce YouTube quand l'API donne un `youtube_link`.
- **Erreurs** : les exceptions sont traduites en messages compréhensibles (`UiError`) : pas de connexion, délai dépassé, erreur serveur, série introuvable, données illisibles. Avant on affichait le message technique de l'exception.
- **Annulation** : dans le Repository on n'utilise pas `runCatching` directement, parce qu'il attrape aussi l'annulation des coroutines. Quand on relançait une recherche pendant un chargement, l'ancienne requête annulée affichait une erreur par-dessus la nouvelle.
- Les écrans ne reçoivent pas le `NavController`, seulement des lambdas (`onShowClick`, `onBack`). Tous les composables ont un paramètre `modifier: Modifier = Modifier`.
- Toutes les chaînes affichées sont dans `strings.xml`.
- Previews : `ShowCard`, `ErrorView` (2 cas), `LoadingView`, `ShowGridSkeleton`, `NoSelectionView` et `ShowDetailContent`.

## Bonus réalisés

| Bonus | Où | Comment |
|---|---|---|
| **Recherche avec debounce** | `ShowListViewModel.observeQuery()` | `_query.debounce(500)` : une seule requête pour "arrow" au lieu de 5. La touche "rechercher" du clavier lance sans attendre. Pas de `distinctUntilChanged`, c'est la comparaison avec la recherche en cours qui évite les appels en double (sinon bug si on efface puis retape le même mot très vite). |
| **Pull-to-refresh** | `ShowListScreen` + `ShowListViewModel.refresh()` | `PullToRefreshBox` de Material 3. La liste reste affichée pendant le rechargement de la page 1. Si ça échoue, la liste est gardée et une snackbar prévient. |
| **Tablette / paysage** | `AppNavHost.ListDetailLayout()` | À partir de 600 dp de large : liste à gauche, fiche à droite, la série ouverte est entourée dans la grille. Le panneau de droite a son propre petit `NavHost` qui démarre sur `ShowDetail(permalink)`, donc le `ShowDetailViewModel` est le même que sur téléphone. En tournant l'écran, la fiche ouverte passe du panneau au plein écran (et inversement) sans être perdue. Le bouton retour ferme d'abord la fiche de droite. |
| **Animations** | partout | Glissement entre les 2 écrans (transitions du `NavHost`), fondu entre Chargement / Erreur / Contenu (`AnimatedContent`), squelette de grille qui "pulse" pendant le premier chargement (`rememberInfiniteTransition`), nouvelles cartes en fondu (`Modifier.animateItem()`), croix de recherche qui apparaît en zoom (`AnimatedVisibility`), images en fondu (`crossfade` de Coil), description qui s'ouvre en douceur (`animateContentSize`). |
| **Hilt** | `di/`, `SeriesTrackApp`, ViewModels | `@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel` + `@Inject constructor`, `NetworkModule` qui fournit l'API Retrofit. Les écrans utilisent `hiltViewModel()`. Le Repository reçoit l'API en paramètre, ce qui permet aussi de le tester avec une fausse API. |

## Tests unitaires

Dans `app/src/test`, lancés avec `./gradlew testDebugUnitTest` :

- `ShowListViewModelTest` (avec une fausse API `FakeEpisodateApi`, et `kotlinx-coroutines-test` pour contrôler le temps) : chargement de la page 1, page suivante ajoutée, **pas d'appel en double** pendant un chargement, arrêt à la dernière page, suppression des doublons, nouvelle recherche depuis la page 1, **debounce** (une seule requête quand on tape vite), effacer la recherche, erreur puis Réessayer, erreur sur la page suivante, pull-to-refresh (succès et échec).
- `ShowRepositoryTest` : `{"tvShow":[]}` donne `ShowNotFoundException`, les nombres sont lus même s'ils arrivent en texte, une exception réseau devient un `Result.failure`.
- `DetailUtilsTest` : conversion des dates GMT, compte à rebours, tri des épisodes, lien YouTube.
- `UiErrorTest` : chaque exception donne le bon message.

## Intégration continue

`.github/workflows/android.yml` : à chaque push sur `main`, GitHub Actions lance les tests unitaires puis compile l'APK debug (téléchargeable dans l'onglet Actions). Quand on pousse un tag `v*` (`git tag v1.0` puis `git push origin v1.0`), l'APK est ajouté automatiquement à une Release GitHub.

## Répartition du travail

Pas de binôme : j'ai tout fait seule (étape 0, code des deux écrans, bonus, tests, README, vidéo).

## Bibliothèques

Retrofit 2.11 + Gson, OkHttp logging-interceptor 4.12, Coil 2.7, Navigation Compose 2.8.5, kotlinx-serialization 1.7.3, Lifecycle 2.8.7 (viewmodel-compose, runtime-compose), Material 3 (BOM 2024.12.01), Hilt 2.53.1 + hilt-navigation-compose 1.2.0 (avec KSP). Tests : JUnit 4, kotlinx-coroutines-test 1.8.1.
