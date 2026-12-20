package com.refind.app

import com.refind.app.data.Category
import com.refind.app.data.ItemColour
import com.refind.app.data.ItemReport
import com.refind.app.data.ItemStatus
import com.refind.app.data.LText
import com.refind.app.data.MatchFactor
import com.refind.app.match.MatchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin tests for the on-device matching engine: category gate,
 * colour/location/time signals, factor chips, bidirectional lookup and the
 * perceptual photo hash.
 */
class MatchEngineTest {

    private val hour = 3_600_000L
    private val base = 1_000_000L

    private fun lost(
        id: Int = 1,
        category: Category = Category.BOTTLE,
        colour: ItemColour? = ItemColour.BLUE,
        location: String = "Main Library, 2F",
        createdAt: Long = base,
        photoHash: Long? = null,
        reporter: String = "Peter",
    ) = ItemReport(
        id = id,
        title = LText("Blue water bottle"),
        category = category,
        location = LText(location),
        timeAgo = LText("2h ago"),
        status = ItemStatus.LOST,
        colour = colour,
        reporter = reporter,
        createdAt = createdAt,
        photoHash = photoHash,
    )

    private fun found(
        id: Int = 11,
        category: Category = Category.BOTTLE,
        colour: ItemColour? = ItemColour.BLUE,
        location: String = "Library Cafe",
        createdAt: Long = base + hour,
        photoHash: Long? = null,
        reporter: String = "Amy",
    ) = ItemReport(
        id = id,
        title = LText("Water bottle, blue"),
        category = category,
        location = LText(location),
        timeAgo = LText("1h ago"),
        status = ItemStatus.FOUND,
        colour = colour,
        reporter = reporter,
        createdAt = createdAt,
        photoHash = photoHash,
    )

    @Test
    fun `same category, colour, zone and recent time scores high`() {
        val result = MatchEngine.score(lost(), found())!!
        // Without photos the composite tops out at 90 (photo weight unused).
        assertTrue("expected >= 85, got ${result.score}", result.score >= 85)
        assertTrue(result.score <= 90)
        assertTrue(result.factors.contains(MatchFactor.CATEGORY))
        assertTrue(result.factors.contains(MatchFactor.COLOUR))
        assertTrue(result.factors.contains(MatchFactor.LOCATION))
        assertTrue(result.factors.contains(MatchFactor.TIME))
        assertFalse(result.factors.contains(MatchFactor.PHOTO))
    }

    @Test
    fun `different categories never match`() {
        assertNull(MatchEngine.score(lost(category = Category.BOTTLE), found(category = Category.WALLET)))
    }

    @Test
    fun `wrong direction arguments are rejected`() {
        assertNull(MatchEngine.score(lost = found(), found = lost()))
    }

    @Test
    fun `same reporter is never matched`() {
        assertNull(MatchEngine.score(lost(reporter = "Peter"), found(reporter = "Peter")))
    }

    @Test
    fun `distant colour lowers the score and drops the colour chip`() {
        val strong = MatchEngine.score(lost(), found(colour = ItemColour.BLUE))!!
        val weak = MatchEngine.score(lost(), found(colour = ItemColour.RED))!!
        assertTrue(weak.score < strong.score)
        assertFalse(weak.factors.contains(MatchFactor.COLOUR))
    }

    @Test
    fun `missing colour is neutral, not penalised`() {
        val withColour = MatchEngine.score(lost(), found())!!
        val withoutColour = MatchEngine.score(lost(colour = null), found(colour = null))!!
        assertFalse(withoutColour.factors.contains(MatchFactor.COLOUR))
        // Colour is 30% of a 90-point ceiling: dropping it costs ~27 points.
        assertTrue("expected ~63, got ${withoutColour.score}", withoutColour.score in 55..70)
        assertTrue(withoutColour.score < withColour.score)
    }

    @Test
    fun `different campus zones drop the location chip and the score`() {
        val same = MatchEngine.score(lost(), found(location = "Library Cafe"))!!
        val other = MatchEngine.score(lost(), found(location = "Sports Centre"))!!
        assertTrue(other.score < same.score)
        assertFalse(other.factors.contains(MatchFactor.LOCATION))
    }

    @Test
    fun `zone mapping handles bilingual demo locations`() {
        assertEquals(MatchEngine.campusZone("Main Library, 2F"), MatchEngine.campusZone("图书馆咖啡厅"))
        assertEquals(MatchEngine.campusZone("Sports Centre"), MatchEngine.campusZone("体育中心"))
        assertTrue(MatchEngine.campusZone("Main Gate") != MatchEngine.campusZone("Main Library, 2F"))
    }

    @Test
    fun `time window decays with distance`() {
        val near = MatchEngine.score(lost(), found(createdAt = base + hour))!!
        val far = MatchEngine.score(lost(), found(createdAt = base + 72 * hour))!!
        assertTrue(far.score < near.score)
        assertFalse(far.factors.contains(MatchFactor.TIME))
    }

    @Test
    fun `photo hash similarity adds the photo chip and lifts the score`() {
        val hashA = 0x7F00000000000000L
        val hashB = hashA xor 0x3L // three bits apart: visually near-identical
        val withPhoto = MatchEngine.score(lost(photoHash = hashA), found(photoHash = hashB))!!
        assertTrue(withPhoto.factors.contains(MatchFactor.PHOTO))
        assertTrue("expected 100, got ${withPhoto.score}", withPhoto.score == 100)
    }

    @Test
    fun `findMatches works in both directions`() {
        val lostReport = lost()
        val foundReport = found()

        val fromLost = MatchEngine.findMatches(lostReport, listOf(foundReport))
        assertEquals(1, fromLost.size)
        assertEquals(foundReport.id, fromLost[0].found.id)
        assertEquals(lostReport.id, fromLost[0].lost.id)

        val fromFound = MatchEngine.findMatches(foundReport, listOf(lostReport))
        assertEquals(1, fromFound.size)
        assertEquals(lostReport.id, fromFound[0].lost.id)
        assertEquals(foundReport.id, fromFound[0].found.id)
    }

    @Test
    fun `findMatches filters by threshold and sorts by score`() {
        val strong = found(id = 11)
        // Same category, wrong colour: still above the threshold (~70).
        val medium = found(id = 12, colour = ItemColour.RED)
        // Wrong colour, wrong zone, three days later: below the threshold.
        val weak = found(
            id = 13,
            colour = ItemColour.RED,
            location = "Sports Centre",
            createdAt = base + 80 * hour,
        )

        val results = MatchEngine.findMatches(lost(), listOf(weak, medium, strong))
        assertEquals(listOf(11, 12), results.map { it.found.id })
        assertTrue(results[0].score > results[1].score)
    }

    @Test
    fun `average hash is stable and distance-sensitive`() {
        val gray = IntArray(64) { if (it < 32) 255 else 0 }
        val hash = com.refind.app.match.PhotoHash.averageHash(gray)
        // Deterministic: same input, same hash.
        assertEquals(hash, com.refind.app.match.PhotoHash.averageHash(gray))
        // Inverting every pixel flips all 64 bits.
        val inverted = IntArray(64) { 255 - gray[it] }
        assertEquals(64, java.lang.Long.bitCount(hash xor com.refind.app.match.PhotoHash.averageHash(inverted)))
    }
}
