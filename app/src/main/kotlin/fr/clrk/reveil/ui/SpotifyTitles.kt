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
import fr.clrk.reveil.core.SpotifyPreparation
import fr.clrk.reveil.core.WakeInfo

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
            "Lue via YouTube Music : les titres absents sont ignorés.",
            color = Night.CAPTION, style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = { onPick(choice) }, Modifier.fillMaxWidth()) { Text("Choisir cette playlist") }
    }
}

/** Under a Spotify playlist in the alarm editor: opens the detail of its preparation. */
@Composable
fun SpotifyDetailLink(onShow: () -> Unit) {
    val area = Modifier.clickable(onClick = onShow).padding(bottom = 8.dp).padding(vertical = 14.dp)
    Text("Voir le détail", area, fontSize = 14.sp, color = Night.EMBER)
}

/** How the preparation of a Spotify playlist goes: the titles on the phone for the alarm, found on YouTube Music, or missing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyPreparationScreen(choice: PlaylistChoice, preparation: SpotifyPreparation, status: String, onClose: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Préparation du réveil") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, "Retour") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            item { PreparationHeader(choice, preparation, status) }
            preparation.sections.forEach { section ->
                item { Text(section.name, Modifier.padding(top = 18.dp, bottom = 4.dp), fontSize = 13.sp, color = Night.EMBER) }
                items(section.titles) { TitleLine(it, section.kind) }
            }
            item { Text(FOOTER, Modifier.padding(vertical = 16.dp), fontSize = 12.sp, color = Night.DIM) }
        }
    }
}

private const val FOOTER =
    "Quelques titres tirés au hasard sont gardés sur le téléphone et renouvelés chaque soir : le réveil sonne même hors ligne."

@Composable
private fun PreparationHeader(choice: PlaylistChoice, preparation: SpotifyPreparation, status: String) {
    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator({ done(preparation) }, Modifier.size(72.dp), color = Night.EMBER, trackColor = Night.LINE)
            Cover(choice.thumbnail, Modifier.size(40.dp))
        }
        Column(Modifier.padding(start = 16.dp)) {
            Text(choice.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(status, color = Night.EMBER, fontSize = 14.sp)
            Text(preparation.search, color = Night.CAPTION, fontSize = 12.sp)
            Text(preparation.cache, color = Night.CAPTION, fontSize = 12.sp)
        }
    }
    HorizontalDivider(color = Night.LINE)
}

/** The ring around the cover: how far the running preparation is, full once nothing runs. */
private fun done(preparation: SpotifyPreparation): Float =
    (preparation.download as? WakeInfo.Download.Running)?.let { WakeInfo.percent(it, preparation.report) / PERCENT } ?: 1f

private const val PERCENT = 100f

@Composable
private fun TitleLine(title: CheckedTitle, kind: SpotifyPreparation.Kind) {
    val missing = kind == SpotifyPreparation.Kind.MISSING
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            val song = title.title.substringBefore(SEPARATOR)
            Text(song, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (missing) Night.DIM else Night.CREAM)
            val artist = title.title.substringAfter(SEPARATOR, "")
            Text(artist, fontSize = 12.sp, color = Night.CAPTION, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(mark(kind), Modifier.padding(start = 12.dp), fontSize = 13.sp, color = Night.EMBER)
    }
    HorizontalDivider(color = Night.LINE)
}

private const val SEPARATOR = " · "

private fun mark(kind: SpotifyPreparation.Kind) = when (kind) {
    SpotifyPreparation.Kind.DOWNLOADED -> "✓"
    SpotifyPreparation.Kind.PENDING -> "…"
    else -> ""
}
