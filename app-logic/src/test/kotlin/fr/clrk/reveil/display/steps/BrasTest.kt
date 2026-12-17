package fr.clrk.reveil.display.steps

import fr.clrk.reveil.display.ArmPose
import fr.clrk.reveil.display.Tonearm
import fr.clrk.reveil.display.Turntable
import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory
import kotlin.math.abs

class BrasWorld {
    var pose = ArmPose(lift = 0f, swing = 0f)
    var elapsedMs = 0L
    var bobs: List<Float> = emptyList()
    val speed get() = Turntable.speed(elapsedMs)

    /** The ring at [ms], with a needle that touches at [landedMs]. */
    fun at(ms: Long, landedMs: Long?) {
        elapsedMs = Tonearm.startClock(ms, landedMs)
        pose = Tonearm.start(elapsedMs)
    }
}

class BrasTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/bras.feature", ::BrasWorld) {
        step("le retour du bras en est à \"(\\d+)\" %") { (p) -> pose = Tonearm.pose(p.toFloat() / 100) }
        step("la sonnerie dure depuis \"(\\d+)\" ms") { (ms) -> elapsedMs = ms.toLong(); pose = Tonearm.start(elapsedMs) }
        needleSteps()
        step("le disque est à l'arrêt") { assertEquals(0f, speed) }
        step("le disque accélère") { assertTrue(speed > 0f && speed < 1f, "speed=$speed") }
        step("le disque tourne à \"(\\d+)\" tours par minute") { (rpm) -> assertEquals(rpm.toInt(), Turntable.rpm(elapsedMs).toInt()) }
        step("le bras est posé") { assertTrue(pose.lift < 0.05f, "lift=${pose.lift}") }
        step("le bras est soulevé") { assertTrue(pose.lift > 0.5f, "lift=${pose.lift}") }
        step("le bras est au-dessus du disque") { assertTrue(pose.swing < 0.1f, "swing=${pose.swing}") }
        step("le bras est entre le disque et son support") { assertTrue(pose.swing in 0.1f..0.9f, "swing=${pose.swing}") }
        step("le disque tourne à pleine vitesse") { bobs = (0 until 36).map { Tonearm.bob(it * 10f, 1f) } }
        step("le disque est arrêté") { bobs = (0 until 36).map { Tonearm.bob(it * 10f, 0f) } }
        step("le bras monte et descend d'au plus \"(\\d+)\" pixel à chaque tour") { (px) ->
            assertTrue(bobs.max() > 0f && bobs.min() < 0f && bobs.all { abs(it) <= px.toFloat() }, "bobs=$bobs")
        }
        step("le bras ne monte ni ne descend") { assertTrue(bobs.all { it == 0f }) }
        step("le bras est sur son support") { assertTrue(pose.swing > 0.9f, "swing=${pose.swing}") }
    }
}

/** The needle waits for the music. */
private fun StepRegistry<BrasWorld>.needleSteps() {
    step("la sonnerie dure depuis \"(\\d+)\" ms et la musique n'est pas prête") { (ms) -> at(ms.toLong(), null) }
    step("la sonnerie dure depuis \"(\\d+)\" ms et la musique démarre à \"(\\d+)\" ms") { (ms, landed) ->
        at(ms.toLong(), landed.toLong())
    }
    step("une musique prête à \"(\\d+)\" ms démarre \"(\\d+)\" ms plus tard") { (ready, wait) ->
        assertEquals(wait.toLong(), Tonearm.landIn(ready.toLong()))
    }
    step("l'aiguille touche le disque") { assertTrue(Tonearm.plays(pose), "$pose") }
    step("l'aiguille ne touche pas le disque") { assertTrue(!Tonearm.plays(pose), "$pose") }
}
