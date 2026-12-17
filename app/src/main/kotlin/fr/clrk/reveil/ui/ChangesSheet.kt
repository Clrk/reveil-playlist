package fr.clrk.reveil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.clrk.reveil.display.Changes
import fr.clrk.reveil.display.WhatsNew
import kotlin.math.roundToInt

/**
 * « Ce qui change », once after an update: a panel over the list, the vinyl above the new things (✦) and the
 * fixes (✓). The ✕, « Fermer », a touch beside it, the back key and a swipe down all close it.
 */
@Composable
fun ChangesSheet(changes: Changes, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var drag by remember { mutableFloatStateOf(0f) }
    val away = with(LocalDensity.current) { SWIPE_AWAY.toPx() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().reveal(0).background(SCRIM).clickable(interactionSource = null, indication = null, onClick = onClose))
        val swipe = rememberDraggableState { drag = (drag + it).coerceAtLeast(0f) }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = maxHeight * TALLEST)
                .offset { IntOffset(0, drag.roundToInt()) }.reveal(0)
                .background(SHEET, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .draggable(swipe, Orientation.Vertical, onDragStopped = { if (drag > away) onClose() else drag = 0f })
                .navigationBarsPadding().padding(horizontal = 24.dp).padding(top = 10.dp, bottom = 20.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 4.dp).background(Night.DIM, CircleShape))
            Header(changes, onClose)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).reveal(2)) {
                Section(WhatsNew.NEW, changes.added, "✦", Night.EMBER, EMBER_GLOW)
                Section(WhatsNew.FIXED, changes.fixed, "✓", Night.CREAM, Night.FROST)
            }
            Cta("Fermer", onClose, Modifier.padding(top = 20.dp).reveal(LAST))
        }
    }
}

@Composable
private fun Header(changes: Changes, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp).reveal(1), verticalAlignment = Alignment.CenterVertically) {
        Disc(Modifier.size(64.dp))
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(changes.title.uppercase(), color = Night.EMBER, fontSize = 12.sp, letterSpacing = 1.5.sp)
            Text("Ce qui change", color = Night.CREAM, fontSize = 26.sp, fontWeight = FontWeight.Light)
        }
        IconButton(onClick = onClose, Modifier.align(Alignment.Top).background(Night.FROST, CircleShape).size(40.dp)) {
            Icon(Icons.Default.Close, "Fermer", tint = Night.CREAM)
        }
    }
}

/** « Nouveau » or « Corrigé », each phrase after its round mark; nothing when the version has none. */
@Composable
private fun Section(name: String, phrases: List<String>, mark: String, ink: Color, disc: Color) {
    if (phrases.isEmpty()) return
    Text(name.uppercase(), Modifier.padding(top = 20.dp, bottom = 4.dp), color = Night.CAPTION, fontSize = 12.sp, letterSpacing = 1.sp)
    phrases.forEachIndexed { i, phrase ->
        if (i > 0) HorizontalDivider(color = Night.FROST)
        Row(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Box(Modifier.size(26.dp).background(disc, CircleShape), contentAlignment = Alignment.Center) {
                Text(mark, color = ink, fontSize = 13.sp)
            }
            Text(phrase, color = Night.CREAM, fontSize = 15.sp)
        }
    }
}

private val SCRIM = Color(0x99000000)
private val SHEET = Color(0xFF101417)
private val EMBER_GLOW = Night.EMBER.copy(alpha = 0.16f)
private val SWIPE_AWAY = 120.dp
private const val TALLEST = 0.88f

/** The sheet, its header, the phrases, then « Fermer » arrive one after the other. */
private const val LAST = 3
