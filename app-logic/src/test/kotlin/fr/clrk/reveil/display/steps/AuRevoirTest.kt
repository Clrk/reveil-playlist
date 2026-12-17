package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import fr.clrk.reveil.display.Farewell
import fr.clrk.reveil.display.FarewellStage
import fr.clrk.reveil.display.Goodbye
import fr.clrk.reveil.display.Greeting
import fr.clrk.reveil.display.StopSlide
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory

private const val N = "\"(\\d+)\""
private const val S = "\"([^\"]+)\""

/** Dusk and dawn shares of each way the light is said to have moved. */
private val LIGHT = mapOf(
    "sans recul" to (0f to 0f), "à moitié recouchée" to (0.5f to 0f), "recouchée" to (1f to 0f),
    "à moitié levée" to (0f to 0.5f), "levée" to (0f to 1f),
)

class AuRevoirWorld {
    var goodbye = Goodbye.STOP
    var ms = 0L
    var forecast = true
    val stage: FarewellStage get() = Farewell.at(goodbye, ms, forecast)
}

class AuRevoirTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/au-revoir.feature", ::AuRevoirWorld) {
        step("le réveil est arrêté depuis $N ms") { (t) -> goodbye = Goodbye.STOP; ms = t.toLong() }
        step("le snooze est demandé depuis $N ms") { (t) -> goodbye = Goodbye.SNOOZE; ms = t.toLong() }
        step("le réveil sans météo est arrêté depuis $N ms") { (t) -> goodbye = Goodbye.STOP; forecast = false; ms = t.toLong() }
        step("à $N s d'une lumière qui monte en $N s, (.+), la lumière est celle de $N ms") { (at, ramp, moved, light) ->
            val (dusk, dawn) = LIGHT.getValue(moved)
            assertEquals(light.toLong(), Farewell.lightMs(at.toLong() * 1000, ramp.toInt(), dusk, dawn))
        }
        thumbSteps()
        helloSteps()
        deckSteps()
        roomSteps()
        endSteps()
    }
}

private fun StepRegistry<AuRevoirWorld>.deckSteps() {
    step("le bras est posé sur le disque") { assertTrue(stage.arm.lift < 0.05f && stage.arm.swing < 0.1f, "${stage.arm}") }
    step("le bras est soulevé") { assertTrue(stage.arm.lift > 0.5f, "${stage.arm}") }
    step("le bras est reposé sur son support") { assertTrue(stage.arm.lift < 0.05f && stage.arm.swing > 0.9f, "${stage.arm}") }
    step("le disque tourne à $N % de sa vitesse") { (p) -> assertEquals(p.toFloat() / 100, stage.speed) }
    step("le disque tourne moins vite") { assertTrue(stage.speed > 0f && stage.speed < 1f, "speed=${stage.speed}") }
    step("le disque est arrêté") { assertEquals(0f, stage.speed) }
}

private fun StepRegistry<AuRevoirWorld>.roomSteps() {
    step("les boutons sont visibles") { assertEquals(1f, stage.buttons) }
    step("les boutons ont disparu") { assertEquals(0f, stage.buttons) }
    step("la date et la météo sont visibles") { assertEquals(1f, stage.details) }
    step("la date et la météo ont disparu") { assertEquals(0f, stage.details) }
    step("il fait toujours jour") { assertEquals(0f, stage.dusk) }
    step("le soleil se recouche") { assertTrue(stage.dusk > 0f && stage.dusk < 1f, "dusk=${stage.dusk}") }
    step("il fait nuit") { assertEquals(1f, stage.dusk) }
    step("l'heure n'a pas bougé") { assertEquals(0f, stage.glide); assertEquals(0f, stage.nextTime) }
    step("l'heure descend") { assertTrue(stage.glide > 0f && stage.glide < 1f, "glide=${stage.glide}") }
    step("l'heure est à sa place d'au revoir") { assertEquals(1f, stage.glide) }
    step("l'heure du prochain réveil a remplacé l'heure") { assertEquals(1f, stage.nextTime) }
    step("les mots d'au revoir sont affichés") { assertEquals(1f, stage.words) }
}

private fun StepRegistry<AuRevoirWorld>.endSteps() {
    step("l'écran n'est pas encore noir") { assertEquals(0f, stage.black) }
    step("l'écran est noir") { assertEquals(1f, stage.black) }
    step("l'arrêt est terminé") { assertEquals(Farewell.lasts(Goodbye.STOP, forecast), ms) }
    step("le snooze est terminé") { assertEquals(Farewell.lasts(Goodbye.SNOOZE), ms) }
}

private fun StepRegistry<AuRevoirWorld>.thumbSteps() {
    step("une pastille poussée à $N % est armée") { (p) -> assertTrue(StopSlide.armed(false, p.toFloat() / 100)) }
    step("une pastille poussée à $N % n'est pas armée") { (p) -> assertFalse(StopSlide.armed(false, p.toFloat() / 100)) }
    step("une pastille armée ramenée à $N % reste armée") { (p) -> assertTrue(StopSlide.armed(true, p.toFloat() / 100)) }
    step("une pastille armée ramenée à $N % n'est plus armée") { (p) -> assertFalse(StopSlide.armed(true, p.toFloat() / 100)) }
}

private fun StepRegistry<AuRevoirWorld>.helloSteps() {
    step("l'heure est entièrement visible") { assertEquals(1f, stage.time) }
    step("l'heure a disparu") { assertEquals(0f, stage.time) }
    step("le jour finit de se lever") { assertTrue(stage.dawn > 0f && stage.dawn < 1f, "dawn=${stage.dawn}") }
    step("il fait grand jour") { assertEquals(1f, stage.dawn) }
    step("la météo en grand est affichée") { assertEquals(1f to 1f, stage.weather to stage.weatherLeft) }
    step("la météo en grand n'est pas affichée") { assertEquals(0f, stage.weather) }
    step("la météo en grand a disparu") { assertEquals(0f, stage.weatherLeft) }
    step("le bonjour n'est pas encore un souhait") { assertEquals(0f, stage.wished) }
    step("le bonjour devient un souhait") { assertTrue(stage.wish > 0f && stage.wish < 1f, "wish=${stage.wish}") }
    step("le bonjour est devenu un souhait") { assertEquals(1f, stage.wished) }
    step("à $N h on lit $S puis $S") { (hour, hello, wish) ->
        assertEquals(hello to wish, Greeting.at(hour.toInt()).let { it.hello to it.wish })
    }
}
