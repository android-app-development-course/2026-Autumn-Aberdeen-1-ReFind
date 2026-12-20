package com.refind.app.match

import com.refind.app.data.ItemColour
import com.refind.app.data.ItemReport
import com.refind.app.data.ItemStatus
import com.refind.app.data.LText
import com.refind.app.data.MatchFactor
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** One computed pairing: the lost side, the found side, the 0-100 score and the factor chips. */
data class MatchCandidate(
    val lost: ItemReport,
    val found: ItemReport,
    val score: Int,
    val factors: List<MatchFactor>,
)

/**
 * The on-device matching engine.
 *
 * A pairing is only considered when both reports share a category (a wallet
 * is never a bottle). The composite score then blends four weighted signals:
 *
 * - colour   (0.30): RGB distance between the report swatches
 * - location (0.35): do both locations fall in the same campus zone
 * - time     (0.25): how close the two timestamps are (2h / 24h / 72h ramps)
 * - photo    (0.10): perceptual-hash similarity when both sides have a photo
 *
 * Weights are not re-normalised when a signal is missing, so a report pair
 * without photos tops out at 90 — photos can lift a match the last 10
 * points. A factor chip is emitted for every signal scoring >= 0.6.
 */
object MatchEngine {

    /** Minimum composite score (0-100) for a pairing to surface as a match. */
    const val MATCH_THRESHOLD = 55

    private const val W_COLOUR = 0.30
    private const val W_LOCATION = 0.35
    private const val W_TIME = 0.25
    private const val W_PHOTO = 0.10

    /** A signal only earns its factor chip above this component score. */
    private const val FACTOR_THRESHOLD = 0.60

    /**
     * Scores one lost report against one found report. Returns null when the
     * categories differ (hard gate) or the arguments are not opposite sides.
     */
    fun score(lost: ItemReport, found: ItemReport): MatchCandidate? {
        if (lost.status != ItemStatus.LOST || found.status != ItemStatus.FOUND) return null
        if (lost.reporter == found.reporter) return null
        if (lost.category != found.category) return null

        val colourSim = colourSimilarity(lost.colour, found.colour)
        val sameZone = campusZone(lost.location.of("en")) == campusZone(found.location.of("en"))
        val locationScore = if (sameZone) 1.0 else 0.15
        val timeScore = timeCloseness(lost.createdAt, found.createdAt)
        val photoSim = photoHashSimilarity(lost.photoHash, found.photoHash)

        val factors = mutableListOf(MatchFactor.CATEGORY)
        if (colourSim != null && colourSim >= FACTOR_THRESHOLD) factors += MatchFactor.COLOUR
        if (sameZone) factors += MatchFactor.LOCATION
        if (timeScore >= FACTOR_THRESHOLD) factors += MatchFactor.TIME
        if (photoSim != null && photoSim >= 0.5) factors += MatchFactor.PHOTO

        var weighted = W_LOCATION * locationScore + W_TIME * timeScore
        if (colourSim != null) weighted += W_COLOUR * colourSim
        if (photoSim != null) weighted += W_PHOTO * photoSim

        return MatchCandidate(
            lost = lost,
            found = found,
            score = (weighted * 100).roundToInt().coerceIn(0, 100),
            factors = factors,
        )
    }

    /**
     * Matches a freshly submitted report against the opposite-direction
     * reports already stored. Works both ways: a new lost report is matched
     * against found reports and vice versa. Pairs below [MATCH_THRESHOLD]
     * are dropped.
     */
    fun findMatches(newReport: ItemReport, storedReports: List<ItemReport>): List<MatchCandidate> =
        storedReports.asSequence()
            .filter { it.reporter != newReport.reporter }
            .filter { it.category == newReport.category }
            .mapNotNull { other ->
                if (newReport.status == ItemStatus.LOST) {
                    score(lost = newReport, found = other)
                } else {
                    score(lost = other, found = newReport)
                }
            }
            .filter { it.score >= MATCH_THRESHOLD }
            .sortedByDescending { it.score }
            .toList()

    /** 1.0 for identical swatches, 0.0 for maximally distant ones; null when unknown. */
    fun colourSimilarity(a: ItemColour?, b: ItemColour?): Double? {
        if (a == null || b == null) return null
        val dr = ((a.swatch shr 16) and 0xFF) - ((b.swatch shr 16) and 0xFF)
        val dg = ((a.swatch shr 8) and 0xFF) - ((b.swatch shr 8) and 0xFF)
        val db = (a.swatch and 0xFF) - (b.swatch and 0xFF)
        val distance = sqrt((dr * dr + dg * dg + db * db).toDouble())
        return 1.0 - distance / 441.67
    }

    /**
     * Time-window closeness from the two createdAt timestamps: full score
     * within 2 hours, easing to 0.25 at 24 hours and 0.05 beyond 3 days —
     * items do surface days later, just with little confidence.
     */
    fun timeCloseness(a: Long, b: Long): Double {
        val hours = abs(a - b) / 3_600_000.0
        return when {
            hours <= 2 -> 1.0
            hours <= 24 -> 1.0 - 0.75 * (hours - 2) / 22.0
            hours <= 72 -> 0.25 - 0.20 * (hours - 24) / 48.0
            else -> 0.05
        }
    }

    /** Average-hash distance to a 0..1 similarity; null unless both hashes exist. */
    fun photoHashSimilarity(a: Long?, b: Long?): Double? {
        if (a == null || b == null) return null
        val distance = java.lang.Long.bitCount(a xor b)
        return ((40 - distance) / 30.0).coerceIn(0.0, 1.0)
    }

    /**
     * Maps a free-text location onto a coarse campus zone. Ordered so the
     * more specific place wins ("Library Cafe" is a library spot, not the
     * food court); keyword lists cover the demo locations in both UI
     * languages.
     */
    fun campusZone(location: String): String {
        val text = location.lowercase()
        val zones = listOf(
            "library" to listOf("library", "图书馆"),
            "sports" to listOf("sport", "gym", "stadium", "court", "体育", "球场"),
            "dorm" to listOf("dorm", "residence", "宿舍", "公寓"),
            "food" to listOf("cafe", "cafeteria", "canteen", "coffee", "dining", "食堂", "咖啡", "餐厅"),
            "teaching" to listOf("lecture", "hall", "classroom", "教室", "报告厅", "教学楼"),
            "gates" to listOf("gate", "entrance", "入口", "大门", "校门"),
        )
        zones.forEach { (zone, keywords) ->
            if (keywords.any { text.contains(it) }) return zone
        }
        return "elsewhere"
    }
}

/** Bilingual texts built by the app when a match is created. */
object MatchTexts {
    fun confirmedSystem(score: Int): LText = LText(
        "Match confirmed with $score% confidence. Please verify ownership before handover.",
        "匹配置信度 $score%。交接前请先完成归属验证。",
    )
}
