package fr.clrk.reveil.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Alignment
import fr.clrk.reveil.core.WakeInfo
import java.time.ZonedDateTime
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.clrk.reveil.core.Alarm
import fr.clrk.reveil.core.Recurrence
import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.PlaylistLink
import fr.clrk.reveil.core.SpotifyPreparation
import java.time.DayOfWeek
import java.time.LocalTime

private val SNOOZE_CHOICES = listOf(5, 9, 10, 15, 20).map { it to "$it" }
private val MAX_SNOOZE_CHOICES = listOf(1, 2, 3, 5).map { it to "$it" } + (null to "∞")
private val RAMP_CHOICES = listOf(0 to "Non", 30 to "30 s", 60 to "1 min", 120 to "2 min", 300 to "5 min")

@OptIn(ExperimentalMaterial3Api::class)
private class EditorState(private val initial: Alarm, sharedLink: String, val time: TimePickerState) {
    var days by mutableStateOf(initial.days)
    var label by mutableStateOf(initial.label)
    var playlist by mutableStateOf(initialChoice(initial, sharedLink))
    var picking by mutableStateOf(false)
    var showingTitles by mutableStateOf(false)
    var settings by mutableStateOf(false)
    var snooze by mutableStateOf(initial.snoozeMinutes)
    var maxSnoozes by mutableStateOf(initial.maxSnoozes)
    var ramp by mutableStateOf(initial.rampSeconds)

    fun setTime(value: LocalTime) {
        time.hour = value.hour
        time.minute = value.minute
    }

    fun alarm() = initial.copy(
        time = LocalTime.of(time.hour, time.minute), days = days, label = label,
        playlistId = playlist?.id?.value, playlistTitle = playlist?.title,
        playlistCover = playlist?.thumbnail, snoozeMinutes = snooze, enabled = true,
        maxSnoozes = maxSnoozes, rampSeconds = ramp,
    )
}

/** Full-screen alarm editor; [existing] enables the actions that only make sense on a saved alarm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditor(
    initial: Alarm,
    sharedLink: String,
    actions: EditorActions,
    existing: Boolean = false,
    now: () -> ZonedDateTime = ZonedDateTime::now,
    spotify: (PlaylistId) -> SpotifyPreparation? = { null },
    music: (String) -> String? = { null },
) {
    val time = rememberTimePickerState(initial.time.hour, initial.time.minute, is24Hour = true)
    val state = remember(initial) { EditorState(initial, sharedLink, time) }
    val leave = rememberLeave()
    val flight = LocalFlight.current
    val gentle = remember(actions) { Leaving(actions, leave, flight, initial.takeIf { existing && it.playlistId != null }) }
    Layer(gentle::close) {
        Appear(leave) {
            EditorScaffold(if (existing) "Modifier le réveil" else "Nouveau réveil", state, gentle) {
                EditorForm(state, now, music, spotify)
                AlarmActions(state, initial.takeIf { existing }, gentle)
            }
        }
    }
    EditorOverlays(state, music, spotify)
}

/** What opens over the editor: the playlist picker, or the titles of a Spotify playlist. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorOverlays(state: EditorState, music: (String) -> String?, spotify: (PlaylistId) -> SpotifyPreparation?) {
    if (state.picking) {
        PlaylistPicker(EDITOR, onPick = { state.playlist = it }, onClose = { state.picking = false })
    }
    if (state.showingTitles) SpotifyTitlesOf(state, music, spotify)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScaffold(title: String, state: EditorState, actions: EditorActions, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { IconButton(onClick = actions::close) { Icon(Icons.Default.Close, "Fermer") } },
                actions = { TextButton(onClick = { actions.save(state.alarm()) }) { Text("Enregistrer") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorForm(
    state: EditorState,
    now: () -> ZonedDateTime,
    music: (String) -> String?,
    spotify: (PlaylistId) -> SpotifyPreparation?,
) {
    Arrives(order = 0, waits = false) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            TimeWheel(LocalTime.of(state.time.hour, state.time.minute), state::setTime, Modifier.fillMaxWidth(), rows = WHEEL_ROWS)
            Text(WakeInfo.announce(state.alarm(), now()).orEmpty(), color = MaterialTheme.colorScheme.primary)
        }
    }
    Arrives(order = 1) { DayChips(state.days) { state.days = it } }
    Arrives(order = 2) { PlaylistField(state, music, spotify) }
    Arrives(order = 3) {
        val name: @Composable () -> Unit = { Text("Nom (facultatif)") }
        OutlinedTextField(state.label, { state.label = it }, Modifier.fillMaxWidth(), label = name, singleLine = true)
    }
    Arrives(order = 4) { SettingsLine(state) }
}

/** Volume, snooze and how many snoozes, in one line; the choices open below. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsLine(state: EditorState) {
    val line = Modifier.fillMaxWidth().clickable { state.settings = true }.padding(vertical = 14.dp)
    Row(line, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Réglages")
            Text(settings(state.alarm()), color = Night.CAPTION, fontSize = 12.sp)
        }
        Text("Modifier", color = MaterialTheme.colorScheme.primary)
    }
    if (state.settings) {
        ModalBottomSheet(onDismissRequest = { state.settings = false }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                Choices("Montée du volume", RAMP_CHOICES, state.ramp) { state.ramp = it }
                Choices("Snooze (minutes)", SNOOZE_CHOICES, state.snooze) { state.snooze = it }
                Choices("Snoozes au maximum", MAX_SNOOZE_CHOICES, state.maxSnoozes) { state.maxSnoozes = it }
            }
        }
    }
}

/** Always in sight under the settings: try the alarm and, once saved, skip the next one or delete it. */
@Composable
private fun AlarmActions(state: EditorState, saved: Alarm?, actions: EditorActions) {
    HorizontalDivider()
    FlowRow {
        TextButton(onClick = { actions.test(state.alarm()) }) { Text("Tester") }
        saved?.takeIf(::skippable)?.let { TextButton(onClick = { actions.skip(it) }) { Text("Sauter le prochain") } }
        saved?.let { TextButton(onClick = { actions.delete(it) }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) } }
    }
}

private fun skippable(alarm: Alarm) = alarm.enabled && alarm.repeating && alarm.skipped == null

@Composable
private fun PlaylistField(state: EditorState, music: (String) -> String?, spotify: (PlaylistId) -> SpotifyPreparation?) {
    OutlinedCard(Modifier.fillMaxWidth().clickable { state.picking = true }) {
        Column(Modifier.padding(horizontal = 12.dp)) {
            val choice = state.playlist
            if (choice == null) Text("Sonnerie du téléphone", Modifier.padding(vertical = 16.dp)) else Music(choice, state, music, spotify)
        }
    }
    Row {
        TextButton(onClick = { state.picking = true }) { Text(if (state.playlist == null) "Choisir une playlist" else "Changer") }
        if (state.playlist != null) TextButton(onClick = { state.playlist = null }) { Text("Sonnerie du téléphone") }
    }
}

/** The chosen playlist and whether it is ready; a Spotify one opens the detail of its preparation. */
@Composable
private fun Music(choice: PlaylistChoice, state: EditorState, music: (String) -> String?, spotify: (PlaylistId) -> SpotifyPreparation?) {
    MusicSummary(choice, music(choice.id.value))
    if (spotify(choice.id) != null) SpotifyDetailLink { state.showingTitles = true }
}

@Composable
private fun MusicSummary(choice: PlaylistChoice, status: String?) {
    PlaylistRow(choice, cover = Modifier.spot(EDITOR))
    status?.let { MusicStatus(it, Modifier.padding(bottom = 12.dp)) }
}

private fun initialChoice(alarm: Alarm, sharedLink: String): PlaylistChoice? {
    PlaylistLink.parse(sharedLink)?.let { return PlaylistChoice(it, "Playlist partagée") }
    val id = alarm.playlistId?.let(::PlaylistId) ?: return null
    return PlaylistChoice(id, alarm.playlistTitle ?: "Playlist ${id.value}", thumbnail = alarm.playlistCover)
}

@Composable
private fun <T> Choices(title: String, choices: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit) {
    Text(title, Modifier.padding(top = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        choices.forEach { (value, label) -> FilterChip(selected == value, { onPick(value) }, label = { Text(label) }) }
    }
}

@Composable
private fun DayChips(days: Set<DayOfWeek>, onChange: (Set<DayOfWeek>) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
        DayOfWeek.entries.forEach { day ->
            FilterChip(day in days, { onChange(Recurrence.toggle(days, day)) }, label = { Text(Recurrence.letter(day)) })
        }
    }
}

private const val WHEEL_ROWS = 3

/** Where the cover sits in the full editor. */
const val EDITOR = "editor"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpotifyTitlesOf(state: EditorState, music: (String) -> String?, spotify: (PlaylistId) -> SpotifyPreparation?) {
    val choice = state.playlist ?: return
    val preparation = spotify(choice.id) ?: return
    SpotifyTitlesLayer(choice, preparation, music(choice.id.value).orEmpty()) { state.showingTitles = false }
}

/** The titles of a Spotify playlist, over the editor. */
@Composable
private fun SpotifyTitlesLayer(choice: PlaylistChoice, preparation: SpotifyPreparation, status: String, onClose: () -> Unit) {
    val leave = rememberLeave()
    Layer({ leave.then(onClose) }) {
        Appear(leave) { SpotifyPreparationScreen(choice, preparation, status) { leave.then(onClose) } }
    }
}
