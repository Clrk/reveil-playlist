package fr.clrk.reveil.ui

import android.content.Intent
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import fr.clrk.reveil.music.YtMusicAccount
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.PlaylistFinder
import fr.clrk.reveil.core.SearchResult
import fr.clrk.reveil.display.LibraryUi
import fr.clrk.reveil.display.MusicService
import fr.clrk.reveil.display.PickerModel
import fr.clrk.reveil.display.PickerTab
import fr.clrk.reveil.display.PickerUi
import fr.clrk.reveil.SpotifyWeb
import fr.clrk.reveil.music.NewPipePlaylistSearch
import fr.clrk.reveil.music.SpotifyAccount
import fr.clrk.reveil.music.PrefetchScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val DEBOUNCE_MS = 500L

/**
 * Full-screen picker: my YouTube Music or Spotify playlists, or a search (a pasted link works too).
 * It sits over the screen it chooses for: [onPick] right away, [onClose] once it has faded out.
 */
@Composable
fun PlaylistPicker(landing: String, onPick: (PlaylistChoice) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    PlaylistPicker(landing, remember { Accounts(YtMusicAccount(context), SpotifyAccount(context)) }, onPick, onClose)
}

/** The picker over the [accounts] it reads: the two real ones, or slow ones in tests. */
@Composable
internal fun PlaylistPicker(landing: String, accounts: PickerAccounts, onPick: (PlaylistChoice) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val start = remember { PickerUi(library = accounts.start(MusicService.YOUTUBE), spotify = accounts.start(MusicService.SPOTIFY)) }
    var ui by remember { mutableStateOf(start) }
    val model = remember { PickerModel(start) { ui = it } }
    val login = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (accounts.connected(ui.source)) model.shown(LibraryUi.Loading)
    }
    Loads(ui, accounts, model)
    val leave = rememberLeave()
    val flight = LocalFlight.current
    val events = object : PickerEvents {
        override fun query(text: String) = model.query(text)
        override fun tab(tab: PickerTab) = model.tab(tab)
        override fun source(source: MusicService) = model.source(source)
        override fun pick(choice: PlaylistChoice) {
            if (choice.id.isSpotify) PrefetchScheduler.now(context, choice.id.value)
            flight.takeOff(spot(choice), landing, choice.thumbnail)
            onPick(choice)
            leave.then(onClose)
        }
        override fun signIn() = login.launch(Intent(context, accounts.signIn(ui.source)))
        override fun signOut() { accounts.signOut(ui.source); model.shown(LibraryUi.NotConnected) }
        override fun close() = leave.then(onClose)
    }
    Layer(events::close) {
        Appear(leave) { PlaylistPickerScreen(ui, events) }
    }
}

/** Reads the two libraries and runs the search; the [model] writes each answer into the state of the moment. */
@Composable
private fun Loads(ui: PickerUi, accounts: PickerAccounts, model: PickerModel) {
    MusicService.entries.forEach { service ->
        val library = if (service == MusicService.SPOTIFY) ui.spotify else ui.library
        LaunchedEffect(service, library) { if (library == LibraryUi.Loading) model.loaded(service, accounts.load(service)) }
    }
    LaunchedEffect(ui.query) {
        delay(DEBOUNCE_MS)
        model.searching()
        model.found(withContext(Dispatchers.IO) { search(ui.query) })
    }
}

/** What « Mes playlists » asks of the accounts it reads. */
internal interface PickerAccounts {
    fun connected(service: MusicService): Boolean

    fun start(service: MusicService) = if (connected(service)) LibraryUi.Loading else LibraryUi.NotConnected

    /** The sign-in screen of that service. */
    fun signIn(service: MusicService): Class<*>

    fun signOut(service: MusicService)

    suspend fun load(service: MusicService): LibraryUi
}

/** The two accounts « Mes playlists » can read. */
private class Accounts(private val youtube: YtMusicAccount, private val spotify: SpotifyAccount) : PickerAccounts {
    override fun connected(service: MusicService) = if (service == MusicService.SPOTIFY) spotify.connected else youtube.session != null

    override fun signIn(service: MusicService) =
        if (service == MusicService.SPOTIFY) SpotifyLoginActivity::class.java else LoginActivity::class.java

    override fun signOut(service: MusicService) = if (service == MusicService.SPOTIFY) spotify.signOut() else youtube.signOut()

    override suspend fun load(service: MusicService): LibraryUi = withContext(Dispatchers.IO) {
        runCatching { if (service == MusicService.SPOTIFY) requireNotNull(spotify.library()).playlists() else youtube.library() }.fold(
            { LibraryUi.Loaded(it) },
            { LibraryUi.Failed("Impossible de lire votre bibliothèque ${service.label} (${it.message}). Réessayez.") },
        )
    }
}

/** Searches YouTube Music; a pasted link gets its real name and size, read from Spotify for a Spotify link. */
private fun search(query: String): SearchResult {
    val result = PlaylistFinder(NewPipePlaylistSearch).find(query)
    val pasted = (result as? SearchResult.Found)?.playlists?.singleOrNull()?.takeIf { it.trackCount < 0 } ?: return result
    if (pasted.id.isSpotify) return SpotifyWeb.playlists.choice(pasted.id)
    return SearchResult.Found(listOf(runCatching { NewPipePlaylistSearch.describe(pasted) }.getOrDefault(pasted)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickerScreen(ui: PickerUi, events: PickerEvents) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quelle playlist ?") },
                navigationIcon = { IconButton(onClick = events::close) { Icon(Icons.Default.ArrowBack, "Retour") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            PrimaryTabRow(selectedTabIndex = ui.tab.ordinal) {
                PickerTab.entries.forEach { tab -> Tab(ui.tab == tab, { events.tab(tab) }, text = { Text(tab.label) }) }
            }
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Turn(ui.tab, { from, to -> to > from }) { tab ->
                    Column { if (tab == PickerTab.MINE) Mine(ui, events) else SearchTab(ui, events) }
                }
            }
        }
    }
}

@Composable
private fun SearchTab(ui: PickerUi, events: PickerEvents) {
    OutlinedTextField(
        ui.query, events::query, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, null) },
        placeholder = { Text("Artiste, ambiance… ou lien de playlist") },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
    if (ui.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    Results(ui.result, events::pick)
}

/** « YouTube Music » or « Spotify », then that library. */
@Composable
private fun Mine(ui: PickerUi, events: PickerEvents) {
    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MusicService.entries.forEach { service ->
            FilterChip(ui.source == service, { events.source(service) }, label = { Text(service.label) })
        }
    }
    Library(ui.shown, ui.source, events)
}

@Composable
private fun Library(library: LibraryUi, service: MusicService, events: PickerEvents) {
    when (library) {
        LibraryUi.NotConnected -> SignInCard(service, events)
        LibraryUi.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 16.dp))
        is LibraryUi.Failed -> Column {
            Hint(library.message)
            OutlinedButton(onClick = events::signIn) { Text("Se reconnecter") }
        }
        is LibraryUi.Loaded -> Crate(library.playlists, service, events)
    }
}

/** Your playlists as a crate of sleeves, two per row. */
@Composable
private fun Crate(playlists: List<PlaylistChoice>, service: MusicService, events: PickerEvents) {
    val opened = remember { SystemClock.uptimeMillis() }
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(playlists, key = { _, choice -> choice.id.value }) { i, choice ->
            Column(Modifier.reveal(row(i, 0), opened).clickable { events.pick(choice) }) {
                Cover(choice.thumbnail, Modifier.fillMaxWidth().aspectRatio(1f).spot(spot(choice)))
                Text(choice.title, Modifier.padding(top = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle(choice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(span = { GridItemSpan(2) }) { TextButton(onClick = events::signOut) { Text("Se déconnecter de ${service.label}") } }
    }
}

@Composable
private fun SignInCard(service: MusicService, events: PickerEvents) {
    val spotify = service == MusicService.SPOTIFY
    Card(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val title = if (spotify) "Retrouvez vos playlists Spotify" else "Retrouvez vos playlists"
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(service.pitch)
            Button(onClick = events::signIn) { Text("Se connecter à ${service.label}") }
        }
    }
}

@Composable
private fun Results(result: SearchResult, onPick: (PlaylistChoice) -> Unit) {
    when (result) {
        SearchResult.Idle -> Hint("Le lien d'une playlist YouTube Music ou Spotify marche aussi.")
        is SearchResult.Message -> Hint(result.text)
        is SearchResult.Found -> FoundOrSpotify(result.playlists, onPick)
    }
}

/** A pasted Spotify link gets its own card; anything else is a list. */
@Composable
private fun FoundOrSpotify(playlists: List<PlaylistChoice>, onPick: (PlaylistChoice) -> Unit) {
    val spotify = playlists.singleOrNull()?.takeIf { it.id.isSpotify }
    if (spotify != null) SpotifyResult(spotify, onPick) else Found(playlists, onPick)
}

/** Results cascade in once; rows scrolled into view afterwards are simply there. */
@Composable
private fun Found(playlists: List<PlaylistChoice>, onPick: (PlaylistChoice) -> Unit) {
    val found = remember(playlists) { SystemClock.uptimeMillis() }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        itemsIndexed(playlists, key = { _, choice -> choice.id.value }) { i, choice ->
            PlaylistRow(choice, Modifier.reveal(row(i, 0), found).clickable { onPick(choice) })
        }
    }
}

@Composable
private fun Hint(text: String) = Text(text, Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)

/** One playlist: cover, title, author and size. Also used in the alarm editor. */
@Composable
fun PlaylistRow(choice: PlaylistChoice, modifier: Modifier = Modifier, cover: Modifier = Modifier.spot(spot(choice))) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Cover(choice.thumbnail, cover.size(56.dp))
        Column(Modifier.padding(start = 12.dp)) {
            Text(choice.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle(choice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Where the cover of [choice] sits in the picker. */
private fun spot(choice: PlaylistChoice) = "pick:${choice.id.value}"

private fun subtitle(choice: PlaylistChoice) =
    listOfNotNull(choice.author.ifBlank { null }, choice.trackCount.takeIf { it >= 0 }?.let { "$it titres" }).joinToString(" · ")
