package fr.clrk.reveil.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.clrk.reveil.core.CheckedTitle
import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.SpotifyReport
import fr.clrk.reveil.core.TitleCheck

/** A small « SPOTIFY » label next to a playlist that comes from Spotify. */
@Composable
fun SpotifyTag(text: String = "SPOTIFY") {
    Surface(shape = MaterialTheme.shapes.small, color = Night.FROST, border = BorderStroke(1.dp, Night.LINE)) {
        Text(text, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 11.sp, letterSpacing = 1.sp, color = Night.CAPTION)
    }
}

/** The Spotify playlist a pasted link found, and what will happen to its titles. */
@Composable
fun SpotifyResult(choice: PlaylistChoice, onPick: (PlaylistChoice) -> Unit) {
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PlaylistRow(choice)
        SpotifyTag()
        Text(
            "Nous vérifierons que chaque titre existe sur YouTube Music. " +
                "Seuls quelques-uns sont téléchargés chaque soir pour le réveil.",
            color = Night.CAPTION, style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = { onPick(choice) }, Modifier.fillMaxWidth()) { Text("Choisir cette playlist") }
    }
}

/** What the alarm editor says under a Spotify playlist. */
@Composable
fun SpotifyStatus(report: SpotifyReport?, onShow: () -> Unit) {
    Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SpotifyTag("DEPUIS SPOTIFY")
        report?.let { Text(checkLine(it), fontSize = 13.sp, color = Night.EMBER) }
        Text("Relue chaque soir : les titres ajoutés sur Spotify suivent.", fontSize = 12.sp, color = Night.CAPTION)
        if (report != null) {
            Text("Voir les titres", Modifier.clickable(onClick = onShow).padding(vertical = 4.dp), fontSize = 14.sp, color = Night.EMBER)
        }
    }
}

private fun checkLine(report: SpotifyReport) =
    if (report.checking) "Vérification : ${report.summary}" else "${report.summary} sur YouTube Music"

/** Each title of a Spotify playlist and whether YouTube Music has it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyTitlesScreen(choice: PlaylistChoice, report: SpotifyReport, onClose: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Titres sur YouTube Music") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, "Retour") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            item { CheckHeader(choice, report) }
            items(report.titles) { TitleLine(it) }
            item {
                Text(
                    "Les titres introuvables sont simplement ignorés.",
                    Modifier.padding(vertical = 16.dp), fontSize = 12.sp, color = Night.DIM,
                )
            }
        }
    }
}

@Composable
private fun CheckHeader(choice: PlaylistChoice, report: SpotifyReport) {
    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                { report.titles.count { it.check != TitleCheck.PENDING }.toFloat() / report.total.coerceAtLeast(1) },
                Modifier.size(72.dp), color = Night.EMBER, trackColor = Night.LINE,
            )
            Cover(choice.thumbnail, Modifier.size(40.dp))
        }
        Column(Modifier.padding(start = 16.dp)) {
            Text(choice.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(report.summary, color = Night.EMBER, fontSize = 14.sp)
            if (report.checking) Text("Vous pouvez fermer l'application.", color = Night.CAPTION, fontSize = 12.sp)
        }
    }
    HorizontalDivider(color = Night.LINE)
}

@Composable
private fun TitleLine(title: CheckedTitle) {
    val missing = title.check == TitleCheck.MISSING
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            val song = title.title.substringBefore(SEPARATOR)
            Text(song, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (missing) Night.DIM else Night.CREAM)
            val artist = title.title.substringAfter(SEPARATOR, "")
            Text(artist, fontSize = 12.sp, color = Night.CAPTION, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(mark(title.check), Modifier.padding(start = 12.dp), fontSize = 13.sp, color = if (missing) Night.CAPTION else Night.EMBER)
    }
    HorizontalDivider(color = Night.LINE)
}

private const val SEPARATOR = " · "

private fun mark(check: TitleCheck) = when (check) {
    TitleCheck.FOUND -> "✓"
    TitleCheck.MISSING -> "Introuvable"
    TitleCheck.PENDING -> "…"
}
