package com.example.seriestrack.ui.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.seriestrack.R
import com.example.seriestrack.data.model.TvShow
import com.example.seriestrack.ui.theme.SeriesTrackTheme

// carte d'une serie ds la grille : vignette, nom, chaine, pays, statut
// selected = true en mode tablette pr la serie affichée a droite (bordure de couleur)
@Composable
fun ShowCard(
    show: TvShow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val unknown = stringResource(R.string.unknown)

    Card(
        onClick = onClick,
        modifier = modifier,
        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        AsyncImage(
            // crossfade(true) : la vignette apparait en fondu (bonus animations)
            model = ImageRequest.Builder(LocalContext.current)
                .data(show.imageThumbnailPath)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.detail_poster, show.name),
            // placeholder pdt le chargement, error si l'url est cassée
            // (y en a ds l'API, ex une vignette qui finit par ".com" au lieu de ".jpg")
            placeholder = painterResource(R.drawable.ic_placeholder),
            error = painterResource(R.drawable.ic_placeholder),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f) // les vignettes st plutot verticales
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Column(Modifier.padding(10.dp)) {
            Text(
                text = show.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                // minLines = maxLines = 2 -> tts les cartes ont la meme hauteur ds la grille
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    R.string.show_card_infos,
                    show.network ?: unknown,
                    show.country ?: unknown
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            StatusBadge(
                status = show.status ?: unknown,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

// petit badge colore pr le statut (Running en couleur principale, le reste en gris)
@Composable
fun StatusBadge(status: String, modifier: Modifier = Modifier) {
    val isRunning = status.equals("Running", ignoreCase = true)
    val bg = if (isRunning) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (isRunning) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

    Text(
        text = status,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

// preview demandée ds le sujet (une carte de serie)
@Preview(showBackground = true, name = "Carte série")
@Composable
private fun ShowCardPreview() {
    SeriesTrackTheme {
        ShowCard(
            show = TvShow(
                id = 35624,
                name = "The Flash",
                permalink = "the-flash",
                startDate = "2014-10-07",
                endDate = null,
                country = "US",
                network = "The CW",
                status = "Running",
                imageThumbnailPath = null
            ),
            onClick = {},
            modifier = Modifier
                .width(170.dp)
                .padding(8.dp)
        )
    }
}
