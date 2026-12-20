package com.example.seriestrack.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.seriestrack.R
import com.example.seriestrack.ui.theme.SeriesTrackTheme

// ecran d'erreur : icone + titre + msg selon le type d'erreur + bouton Réessayer (cf slide 94)
// le bouton n'est affiché que si reessayer a du sens (pas pr une série introuvable)
@Composable
fun ErrorView(
    error: UiError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null, // decoratif
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(56.dp)
        )
        Text(
            text = stringResource(R.string.error_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(error.messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (error.canRetry) {
            Button(onClick = onRetry) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.error_retry))
            }
        }
    }
}

// preview demandée ds le sujet (etat d'erreur)
@Preview(showBackground = true, name = "Erreur - pas de connexion")
@Composable
private fun ErrorViewPreview() {
    SeriesTrackTheme {
        ErrorView(error = UiError.NO_CONNECTION, onRetry = {})
    }
}

@Preview(showBackground = true, name = "Erreur - série introuvable")
@Composable
private fun ErrorViewNotFoundPreview() {
    SeriesTrackTheme {
        ErrorView(error = UiError.NOT_FOUND, onRetry = {})
    }
}
