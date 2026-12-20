package com.example.seriestrack.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.seriestrack.R
import com.example.seriestrack.data.model.Countdown
import com.example.seriestrack.data.model.Episode
import com.example.seriestrack.data.model.ShowDetails
import com.example.seriestrack.ui.components.ErrorView
import com.example.seriestrack.ui.components.LoadingView
import com.example.seriestrack.ui.list.StatusBadge
import com.example.seriestrack.ui.theme.SeriesTrackTheme

// nb de lignes de la description avant "Voir plus"
private const val DESCRIPTION_MAX_LINES = 6

// ecran 2 : fiche detaillée d'une serie
// recoit juste onBack, le permalink est lu par le ViewModel
// isPane = true qd la fiche est affichée a droite de la liste (mode tablette / paysage)
// -> une croix "fermer" a la place de la fleche retour
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isPane: Boolean = false,
    viewModel: ShowDetailViewModel = hiltViewModel() // bonus Hilt
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    // nom de la serie ds la barre une fois chargée
                    val title = (state as? ShowDetailUiState.Success)?.show?.name ?: ""
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        if (isPane) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.detail_close))
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        // bonus animations : fondu entre chargement / erreur / fiche
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            modifier = Modifier.padding(innerPadding),
            label = "detailState"
        ) { s ->
            when (s) {
                is ShowDetailUiState.Loading -> LoadingView()
                is ShowDetailUiState.Error -> ErrorView(
                    error = s.error,
                    onRetry = viewModel::loadDetails
                )
                is ShowDetailUiState.Success -> ShowDetailContent(
                    show = s.show,
                    episodesBySeason = s.episodesBySeason
                )
            }
        }
    }
}

// tt le contenu de la fiche ds UNE seule LazyColumn (image -> episodes)
// pas de Column + verticalScroll autour sinon erreur "infinite height constraints" (slide 60)
// stickyHeader est encore experimental ds foundation -> OptIn
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShowDetailContent(
    show: ShowDetails,
    episodesBySeason: Map<Int, List<Episode>>,
    modifier: Modifier = Modifier
) {
    val genres = show.genres.orEmpty().distinct()
    val pictures = show.pictures.orEmpty().distinct()
    val nbEpisodes = episodesBySeason.values.sumOf { it.size }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. image principale
        item(key = "image") {
            AsyncImage(
                // crossfade : l'image apparait en fondu une fois telechargée (bonus animations)
                model = ImageRequest.Builder(LocalContext.current)
                    .data(show.imagePath ?: show.imageThumbnailPath)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.detail_poster, show.name),
                placeholder = painterResource(R.drawable.ic_placeholder),
                error = painterResource(R.drawable.ic_placeholder),
                // Fit et pas Crop : les images st des affiches verticales, en Crop on coupait les tetes
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }

        // 2. infos (chaine, pays, statut, dates, durée, note)
        item(key = "infos") {
            ShowInfos(show = show, modifier = Modifier.padding(16.dp))
        }

        // 2 bis. bouton bande-annonce si l'API donne un youtube_link
        youtubeUrl(show.youtubeLink)?.let { url ->
            item(key = "trailer") {
                TrailerButton(
                    url = url,
                    modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)
                )
            }
        }

        // 3. genres en puces ds une LazyRow
        if (genres.isNotEmpty()) {
            item(key = "genres") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(genres, key = { it }) { genre ->
                        GenreChip(genre)
                    }
                }
            }
        }

        // 4. description sans le HTML
        item(key = "description") {
            DescriptionSection(
                description = show.description,
                modifier = Modifier.padding(16.dp)
            )
        }

        // 5. prochain episode, seulement si countdown != null
        show.countdown?.let { countdown ->
            item(key = "countdown") {
                NextEpisodeCard(
                    countdown = countdown,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // 6. galerie d'images ds une LazyRow
        if (pictures.isNotEmpty()) {
            item(key = "gallery") {
                Column(Modifier.padding(vertical = 8.dp)) {
                    SectionTitle(
                        text = stringResource(R.string.detail_gallery),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    PicturesRow(pictures)
                }
            }
        }

        // 7. episodes groupés par saison, un stickyHeader par saison
        if (nbEpisodes > 0) {
            item(key = "episodes_title") {
                SectionTitle(
                    text = stringResource(R.string.detail_episodes, nbEpisodes),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                )
            }
        }
        episodesBySeason.forEach { (season, episodes) ->
            stickyHeader(key = "season_$season", contentType = "season") {
                SeasonHeader(season)
            }
            items(
                items = episodes,
                key = { "ep_${it.season}_${it.episode}" },
                contentType = { "episode" }
            ) { episode ->
                EpisodeRow(episode)
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun ShowInfos(show: ShowDetails, modifier: Modifier = Modifier) {
    val unknown = stringResource(R.string.unknown)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = show.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.show_card_infos,
                    show.network ?: unknown,
                    show.country ?: unknown
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            StatusBadge(status = show.status ?: unknown)
        }

        // dates de debut / fin
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            val start = stringResource(R.string.detail_start, show.startDate ?: unknown)
            val end = if (show.endDate.isNullOrBlank()) stringResource(R.string.detail_end_none)
            else stringResource(R.string.detail_end, show.endDate)
            Text(
                text = "$start   $end",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // durée d'un episode
        // runtime est lu en String (cf ShowDetails) -> toIntOrNull, null si "" ou bizarre
        show.runtime?.toIntOrNull()?.takeIf { it > 0 }?.let { minutes ->
            Text(
                text = stringResource(R.string.detail_runtime, minutes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // note : "9.1052" (String) -> 9,1 (arrondi a 1 chiffre)
        val rating = show.rating?.toDoubleOrNull()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.tertiary
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (rating != null && rating > 0) {
                    stringResource(
                        R.string.detail_rating,
                        "%.1f".format(rating), // Locale du tel -> "9,1" en francais
                        show.ratingCount?.toIntOrNull() ?: 0
                    )
                } else {
                    stringResource(R.string.detail_no_rating)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ouvre la video ds l'appli YouTube (ou le navigateur) avec LocalUriHandler
// = un Intent ACTION_VIEW implicite, Compose s'en occupe pr nous (cf cours sur les Intents)
@Composable
private fun TrailerButton(url: String, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    OutlinedButton(
        onClick = {
            // try : si aucune appli ne sait ouvrir le lien (emulateur sans navigateur) ca
            // lance une exception -> on ignore plutot que de crasher l'appli
            try {
                uriHandler.openUri(url)
            } catch (e: Exception) {
                // rien a faire
            }
        },
        modifier = modifier
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null)
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.detail_trailer))
    }
}

// une "puce" de genre (juste un texte arrondi avec bordure, pas cliquable)
@Composable
private fun GenreChip(genre: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = genre,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DescriptionSection(description: String?, modifier: Modifier = Modifier) {
    // fromHtml transforme le HTML en texte (les <br> deviennent des retours a la ligne,
    // les <b> en gras...) -> plus aucune balise visible
    // remember pr ne pas re-parser a chaque recomposition
    val text = remember(description) {
        if (description.isNullOrBlank()) null
        else AnnotatedString.fromHtml(description.trim())
    }

    // description repliée par defaut (certaines font 20 lignes), "Voir plus" pr tt lire
    // rememberSaveable -> reste ouverte apres une rotation
    var expanded by rememberSaveable { mutableStateOf(false) }
    // true si le texte est coupé -> sinon pas besoin du bouton
    var isCut by remember { mutableStateOf(false) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.detail_description))
        if (text != null && text.isNotBlank()) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else DESCRIPTION_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result -> if (!expanded) isCut = result.hasVisualOverflow },
                // bonus animations : la hauteur s'agrandit en douceur au lieu de sauter
                modifier = Modifier.animateContentSize()
            )
            if (isCut || expanded) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(
                        stringResource(if (expanded) R.string.detail_see_less else R.string.detail_see_more)
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.detail_no_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// encart "Prochain épisode"
@Composable
private fun NextEpisodeCard(countdown: Countdown, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.detail_next_episode),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = stringResource(
                    R.string.detail_next_episode_value,
                    countdown.season,
                    countdown.episode,
                    countdown.name.orEmpty()
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            formatAirDate(countdown.airDate, withTime = true)?.let { date ->
                Text(
                    text = stringResource(R.string.detail_next_episode_date, date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            // compte a rebours "Dans 3 jours" (plurals -> "1 jour" / "3 jours")
            // remember : calculé 1 fois, pas a chaque recomposition
            val timeLeft = remember(countdown.airDate) { timeUntil(countdown.airDate) }
            timeLeft?.let {
                val res = if (it.inDays) R.plurals.detail_countdown_days else R.plurals.detail_countdown_hours
                Text(
                    text = pluralStringResource(res, it.value, it.value),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PicturesRow(pictures: List<String>, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // key = l'url (unique, on a fait distinct() avant)
        itemsIndexed(pictures, key = { _, url -> url }) { index, url ->
            AsyncImage(
                model = url,
                contentDescription = stringResource(R.string.detail_gallery_picture, index + 1),
                placeholder = painterResource(R.drawable.ic_placeholder),
                error = painterResource(R.drawable.ic_placeholder),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(200.dp)
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

// en-tete collant d'une saison
// background obligatoire sinon les episodes se voient a travers qd ca defile
@Composable
private fun SeasonHeader(season: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.detail_season, season),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun EpisodeRow(episode: Episode, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = episode.episode.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(36.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = episode.name.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            formatAirDate(episode.airDate)?.let { date ->
                Text(
                    text = date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

// preview demandée ds le sujet (la fiche detaillée), avec des fausses données
// (copiées de la vraie reponse de show-details?q=arrow, en plus court)
@Preview(showBackground = true, heightDp = 1400, name = "Fiche détaillée")
@Composable
private fun ShowDetailContentPreview() {
    val episodes = listOf(
        Episode(1, 1, "Pilot", "2012-10-11 00:00:00"),
        Episode(1, 2, "Honor Thy Father", "2012-10-18 00:00:00"),
        Episode(1, 3, "Lone Gunmen", "2012-10-25 00:00:00"),
        Episode(2, 1, "City of Heroes", "2013-10-10 00:00:00"),
        Episode(2, 2, "Identity", "2013-10-17 00:00:00")
    )
    val show = ShowDetails(
        id = 29560,
        name = "Arrow",
        permalink = "arrow",
        description = "Arrow is an American television series developed by writer/producers " +
                "Greg Berlanti, Marc Guggenheim, and Andrew Kreisberg.<br><br>It is based on " +
                "the DC Comics character <b>Green Arrow</b>.",
        startDate = "2012-10-10",
        endDate = null,
        country = "US",
        status = "Ended",
        runtime = "60",
        network = "The CW",
        youtubeLink = "id_video", // faux id juste pr voir le bouton ds la preview
        imagePath = null,
        imageThumbnailPath = null,
        rating = "9.1052",
        ratingCount = "656",
        countdown = Countdown(9, 1, "Exemple d'épisode", "2026-12-21 01:00:00"),
        genres = listOf("Drama", "Action", "Science-Fiction"),
        pictures = listOf("a", "b", "c"),
        episodes = episodes
    )
    SeriesTrackTheme {
        ShowDetailContent(
            show = show,
            episodesBySeason = episodes.groupBy { it.season }
        )
    }
}
