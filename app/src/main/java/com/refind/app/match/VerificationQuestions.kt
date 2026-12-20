package com.refind.app.match

import com.refind.app.data.ItemReport
import com.refind.app.data.LText

/**
 * Turns the owner's private note — typed when the lost report was filed —
 * into one or two ownership-verification questions, using keyword rules
 * over both UI languages. The questions never quote the note itself: the
 * finder must hear the answer from whoever claims the item.
 */
object VerificationQuestions {

    /** Keyword rule -> the question it generates (bilingual). */
    private val rules: List<Pair<List<String>, LText>> = listOf(
        listOf("sticker", "logo", "decal", "mark", "贴纸", "徽章", "图案", "标记") to LText(
            "Verification: what sticker, logo or marking is on the item?",
            "验证问题：物品上有什么贴纸、logo 或标记？",
        ),
        listOf("scratch", "dent", "crack", "chip", "damage", "划痕", "凹陷", "裂", "破损", "掉漆") to LText(
            "Verification: describe any scratch, dent or damage you remember on it.",
            "验证问题：你还记得物品上有什么划痕、凹陷或破损？",
        ),
        listOf("case", "cover", "sleeve", "pouch", "壳", "套", "袋") to LText(
            "Verification: what does its case or cover look like?",
            "验证问题：它的保护壳或套是什么样？",
        ),
        listOf("inside", "contents", "contains", "里面", "装着", "夹着", "内含") to LText(
            "Verification: what is inside the item?",
            "验证问题：物品里面装了什么？",
        ),
        listOf("charm", "strap", "keychain", "pendant", "挂绳", "挂件", "钥匙扣", "吊坠") to LText(
            "Verification: what charm, strap or keychain is attached to it?",
            "验证问题：物品上挂着什么挂件、挂绳或钥匙扣？",
        ),
        listOf("engrave", "inscription", "handwriting", "刻字", "刻着", "写了") to LText(
            "Verification: is there any engraving or handwriting on it? What does it say?",
            "验证问题：上面有刻字或手写字吗？写了什么？",
        ),
    )

    /** Follow-up used whenever a specific question was generated. */
    private val whereFollowUp = LText(
        "And where exactly do you remember last having it?",
        "另外，你记得最后一次带着它是在哪里？",
    )

    /** Used when the private note matches no keyword rule. */
    private val fallback = LText(
        "The owner noted a private detail about this item — please describe it to verify ownership.",
        "失主为这件物品标注了一条私密细节——请描述它以完成归属验证。",
    )

    /** One or two questions for the given lost report, in chat order. */
    fun generate(lostReport: ItemReport): List<LText> {
        val note = lostReport.privateDetails?.trim().orEmpty()
        if (note.isEmpty()) return listOf(fallback)
        val lowered = note.lowercase()
        val matched = rules.firstOrNull { (keywords, _) -> keywords.any { lowered.contains(it) } }
            ?.second
            ?: return listOf(fallback)
        return listOf(matched, whereFollowUp)
    }
}
