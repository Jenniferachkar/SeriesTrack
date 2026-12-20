package com.example.seriestrack.ui.list

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.seriestrack.R
import com.example.seriestrack.ui.theme.SeriesTrackTheme

// nb de fausses cartes affichées pdt le chargement
private const val SKELETON_COUNT = 12

// bonus animations : a la place du simple rond de chargement, une grille de "fausses cartes"
// grises qui clignotent doucement -> l'utilisateur voit deja la forme de l'ecran
@Composable
fun ShowGridSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    // alpha qui va de 0.3 a 0.8 puis revient (RepeatMode.Reverse), en boucle
    val alphaState = transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    val loadingText = stringResource(R.string.loading)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp), // meme grille que la vraie pr que ca ne "saute" pas
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = loadingText }, // TalkBack lit "Chargement…"
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false
    ) {
        items(SKELETON_COUNT) {
            SkeletonCard(alphaState)
        }
    }
}

// rq : on passe le State et on lit alphaState.value DS graphicsLayer -> seul le dessin est refait
// a chaque frame, pas tte la recomposition (cf slide sur les phases de Compose)
@Composable
private fun SkeletonCard(alphaState: State<Float>, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceVariant
    Card(modifier.graphicsLayer { alpha = alphaState.value }) {
        Column {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .background(color)
            )
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonLine(Modifier.fillMaxWidth(0.9f))
                SkeletonLine(Modifier.fillMaxWidth(0.6f))
                SkeletonLine(Modifier.fillMaxWidth(0.4f))
            }
        }
    }
}

@Composable
private fun SkeletonLine(modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .height(12.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Preview(showBackground = true, name = "Squelette chargement")
@Composable
private fun ShowGridSkeletonPreview() {
    SeriesTrackTheme {
        ShowGridSkeleton()
    }
}
