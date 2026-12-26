package earth.padiahorizon.farmer

import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    private val now = 100 * DAY
    private fun r(ruler: Int, ago: Int) = Reading(ruler, now - ago * DAY)
    @Test fun floodedThenDry() = assertEquals(Due(true, 8, 2), due(listOf(r(20, 8), r(0, 10)), now))
    @Test fun dryThenFlooded() = assertEquals(Due(false, 1, 1), due(listOf(r(0, 1), r(20, 8)), now))
    @Test fun checksInBetweenDontRestartTheCount() = assertEquals(Due(true, 8, 2), due(listOf(r(9, 1), r(20, 8)), now))
    @Test fun noReadings() = assertEquals("Send your first reading", due(emptyList(), now).time())
    @Test fun late() = assertEquals("Late by 1 day", due(listOf(r(20, 11)), now).time())
    @Test fun levels() { assertEquals("6 cm below soil", level(9)); assertEquals("5 cm above soil", level(20)); assertEquals("Level with the soil", level(15)); assertTrue(level(0).startsWith("No water")) }
    @Test fun neverSaysWaterBeforeDry() = (6..30).forEach { assertTrue("$it", advice(it, Due(true, 3, 7)).next.startsWith(if (it > 20) "Stop the water" else "Don’t give water")) }
    @Test fun moreThanFiveAboveIsTooMuch() = listOf(true, false).forEach { d -> assertEquals("Too much water.", advice(21, Due(d, 3, 7)).head); assertNotEquals("Too much water.", advice(20, Due(d, 3, 7)).head) }
    @Test fun horizonAsksTheFormQuestionsAgain() { assertEquals(listOf("water", "years", "before", "other", "plant"), ALARM.map { it.id }); assertTrue("idn" in enrollment(base + ("idc" to "photo")).map { it.id }); assertFalse("idn" in enrollment(base + ("idc" to "typed")).map { it.id }) }
    @Test fun fiveMeansWater() { val a = advice(5, Due(true, 3, 7)); assertTrue(a.good && a.next.contains("Then give water")); assertFalse(advice(0, Due(true, 3, 7)).good); assertEquals("1 cm more to dry", away(6, Due(true, 3, 7))) }
    private val base = mapOf("join" to "y", "own" to "y", "same" to "y")
    @Test fun stepsAppearOnlyWhenNeeded() { val s = enrollment(base).map { it.id }; assertFalse("noc" in s || "note" in s || "diff" in s); assertEquals("consent", s.last())
        assertEquals("note", enrollment(base + ("join" to "n")).last().id); assertTrue("noc" in enrollment(base + ("own" to "n")).map { it.id })
        val d = enrollment(base + mapOf("same" to "n", "diff" to "variety")).map { it.id }; assertTrue("variety@2024" in d && "variety@2023" in d && "yield@2024" !in d); assertEquals(d.size, d.toSet().size) }
    @Test fun closedSquare() = assertEquals(2.47, acres(listOf(0f to 0f, 100f to 0f, 100f to 100f, 0f to 100f)), .01)
    @Test fun liveNumberNeedsTwoThatAgree() { val s = Steady(); assertNull(s.next(6.1f)); assertEquals(6, s.next(6.2f)); assertNull(s.next(16.2f)); assertNull(s.next(null)); assertNull(s.next(6f)) }
    @Test fun lineOnTheRuler() { val s = Scale(floatArrayOf(.5f, .5f, 0f, -1f, 20f, 10f, 0f, 3f, 15f, 1f)); assertEquals(10f, s.at(.5f)!!, .01f); assertEquals(8f, s.at(.6f)!!, .01f); assertNull(s.at(.95f)) }
    @Test fun flatRulerGivesNoNumber() = assertNull(Scale(floatArrayOf(.5f, .5f, 1f, 0f, 20f, 10f, 0f, 3f, 15f, 0f)).at(.5f))
    @Test fun gpsJumpsAreNotWalked() { assertTrue(walkable(2f, 1f)); assertTrue(walkable(9f, 1f)); assertFalse(walkable(60f, 1f)); assertFalse(walkable(5000f, 3f)); assertTrue(walkable(60f, 30f)) }
}
