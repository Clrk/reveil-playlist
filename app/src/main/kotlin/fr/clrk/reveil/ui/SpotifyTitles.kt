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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.Preparation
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

/** Under the playlist in the alarm editor: opens the detail of its preparation. */
@Composable
fun SpotifyDetailLink(onShow: () -> Unit) {
    val area = Modifier.clickable(onClick = onShow).padding(bottom = 8.dp).padding(vertical = 14.dp)
    Text("Voir le détail", area, fontSize = 14.sp, color = Night.EMBER)
}

/**
 * How the music of an alarm is prepared: the titles on the phone for the alarm, then the rest of the playlist,
 * folded until it is touched ([unfolded] is how it starts).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyPreparationScreen(
    choice: PlaylistChoice,
    preparation: Preparation,
    status: String,
    unfolded: Boolean = false,
    onClose: () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(unfolded) }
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
            preparation.phone?.let { block ->
                item { BlockName(block.name) }
                items(block.items) { TitleLine(it) }
            }
            preparation.rest?.let { block ->
                item { Folded(block, open) { open = !open } }
                if (open) items(block.items) { TitleLine(it) }
            }
            item { Text(FOOTER, Modifier.padding(vertical = 16.dp), fontSize = 12.sp, color = Night.DIM) }
        }
    }
}

private const val FOOTER =
    "Quelques titres tirés au hasard sont gardés sur le téléphone et renouvelés après chaque réveil : le réveil sonne même hors ligne."

@Composable
private fun PreparationHeader(choice: PlaylistChoice, preparation: Preparation, status: String) {
    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator({ done(preparation) }, Modifier.size(72.dp), color = Night.EMBER, trackColor = Night.LINE)
            Cover(choice.thumbnail, Modifier.size(40.dp))
        }
        Column(Modifier.padding(start = 16.dp)) {
            Text(choice.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(status, color = Night.EMBER, fontSize = 14.sp)
            Text(preparation.line, color = Night.CAPTION, fontSize = 12.sp)
        }
    }
    HorizontalDivider(color = Night.LINE)
}

/** The ring around the cover: how far the running preparation is, full once nothing runs. */
private fun done(preparation: Preparation): Float {
    val running = preparation.download as? WakeInfo.Download.Running ?: return 1f
    return preparation.spotify?.let { WakeInfo.percent(running, it) / PERCENT } ?: (running.done.toFloat() / running.total.coerceAtLeast(1))
}

private const val PERCENT = 100f

@Composable
private fun BlockName(name: String) {
    Text(name, Modifier.padding(top = 18.dp, bottom = 4.dp), fontSize = 13.sp, color = Night.EMBER)
}

/** The name of the rest of the playlist and a sentence about it: touching it shows or hides its titles. */
@Composable
private fun Folded(block: Preparation.Block, open: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(bottom = 10.dp)) {
            BlockName(block.name)
            block.summary?.let { Text(it, fontSize = 12.sp, color = Night.CAPTION) }
        }
        val arrow = if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown
        Icon(arrow, if (open) "Replier" else "Voir les titres", tint = Night.CAPTION)
    }
    HorizontalDivider(color = Night.LINE)
}

@Composable
private fun TitleLine(item: Preparation.Item) {
    val faded = item.kind == Preparation.Kind.MISSING
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            val song = item.title.title.substringBefore(SEPARATOR)
            Text(song, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (faded) Night.DIM else Night.CREAM)
            Text(caption(item), fontSize = 12.sp, color = Night.CAPTION, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MARKS[item.kind]?.let { (icon, tint) -> Icon(icon, null, Modifier.padding(start = 12.dp).size(18.dp), tint = tint) }
    }
    HorizontalDivider(color = Night.LINE)
}

private const val SEPARATOR = " · "

/** Under a title: its artist, then what its line has to say (« déjà joué », « introuvable »). */
private fun caption(item: Preparation.Item): String {
    val artist = item.title.title.substringAfter(SEPARATOR, "").takeIf { it.isNotEmpty() }
    return listOfNotNull(artist, item.kind.note).joinToString(SEPARATOR)
}

private val MARKS: Map<Preparation.Kind, Pair<ImageVector, Color>> = mapOf(
    Preparation.Kind.DOWNLOADED to (Icons.Default.Check to Night.EMBER),
    Preparation.Kind.PLAYED to (Icons.Default.Refresh to Night.CAPTION),
    Preparation.Kind.MISSING to (Icons.Default.Close to Night.DIM),
)
