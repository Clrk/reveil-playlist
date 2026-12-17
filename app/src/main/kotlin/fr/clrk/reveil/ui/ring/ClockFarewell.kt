package fr.clrk.reveil.ui.ring

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.clrk.reveil.display.DayWeather
import fr.clrk.reveil.display.FarewellStage
import fr.clrk.reveil.display.Greeting
import fr.clrk.reveil.display.HalfDay
import java.time.LocalTime

/**
 * The clock in a farewell, and how far its [stage] has gone. A snooze shows the [next] ring time; a stop has a
 * [greeting], and shows the day's weather where the time was.
 */
class ClockFarewell(val next: LocalTime, val stage: FarewellStage, val greeting: Greeting? = null)

/** How much of the current time, and of the date and weather under it, is shown; all of it with no farewell. */
internal val ClockFarewell?.time: Float get() = this?.stage?.time ?: 1f
internal val ClockFarewell?.details: Float get() = this?.stage?.details ?: 1f

/**
 * What takes the place of the time, each fading into the next: the next ring time after a snooze; after a stop
 * the day's weather, then the wish.
 */
@Composable
internal fun BoxScope.TimeFarewell(weather: DayWeather?, farewell: ClockFarewell) {
    val stage = farewell.stage
    Digits(farewell.next, stage.nextTime)
    weather?.let { Forecast(it, stage) }
    farewell.greeting?.let {
        val wish = Modifier.matchParentSize().wrapContentSize(unbounded = true).alpha(stage.wished)
        Text(it.wish, wish, fontSize = 36.sp, color = CREAM, maxLines = 1, softWrap = false, style = LIFTED)
    }
}

/**
 * The day's weather, large, in the very place of the time: the temperatures are written like the hours and the
 * minutes they replace. Morning comes first, afternoon just after; both fade as the wish comes.
 */
@Composable
private fun BoxScope.Forecast(day: DayWeather, stage: FarewellStage) {
    val stay = stage.weatherLeft
    Row(
        Modifier.matchParentSize().wrapContentSize(Alignment.BottomCenter, unbounded = true),
        verticalAlignment = Alignment.Bottom,
    ) {
        Half("matin", day.morning, (stage.weather * STAGGER).coerceAtMost(1f) * stay)
        Box(Modifier.width(48.dp).height(110.dp).alpha(stage.weather * stay), contentAlignment = Alignment.Center) {
            Box(Modifier.width(1.dp).height(80.dp).background(DIVIDER))
        }
        Half("après-midi", day.afternoon, (stage.weather * STAGGER - STAGGER + 1f).coerceAtLeast(0f) * stay)
    }
}

@Composable
private fun Half(name: String, half: HalfDay, shown: Float) {
    Column(Modifier.alpha(shown), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.graphicsLayer { translationY = RISE.toPx() * (1f - shown) }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name, fontSize = 16.sp, color = CAPTION, style = LIFTED)
            WeatherIcon(half.sky, ICON, Modifier.padding(top = 10.dp, bottom = 4.dp).size(84.dp))
        }
        Text("${half.temperature}°", fontSize = 92.sp, fontWeight = FontWeight.Thin, color = CREAM, style = LIFTED)
    }
}

/** The words under the time: « À tout à l'heure » after a snooze; after a stop a greeting that leaves with the time. */
@Composable
internal fun FarewellWords(farewell: ClockFarewell) {
    val stage = farewell.stage
    val words = farewell.greeting?.hello ?: "À tout à l'heure"
    val left = if (farewell.greeting == null) 1f else stage.time
    Text(words, Modifier.alpha(stage.words * left), fontSize = 22.sp, color = CREAM, style = LIFTED)
}

private const val STAGGER = 1.5f

/**
 * The farewell words glide down the wall and may cross the sleeve on some screens: a soft dark shadow keeps
 * them readable on the pale cardboard, and is lost in the dark wall everywhere else.
 */
private val LIFTED = TextStyle(shadow = Shadow(Color(0xF0000000), Offset(0f, 2f), blurRadius = 14f))
private val RISE = 12.dp
