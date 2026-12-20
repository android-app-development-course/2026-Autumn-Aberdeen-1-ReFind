package com.refind.app.data

import kotlinx.serialization.Serializable

/**
 * Domain model for ReFind. Everything here is plain Kotlin so the matching
 * engine and the persistence snapshot can be unit-tested on the JVM.
 *
 * Demo copy is carried in both UI languages ([LText]); the prototype has no
 * backend, so stored records must follow the in-app language switch — text
 * the user types is wrapped with the same value for both languages.
 */
@Serializable
data class LText(val en: String, val zh: String = en) {
    fun of(lang: String): String = if (lang == "zh") zh else en
}

/** [suggestions] feed the one-tap name chips in the report wizard. */
enum class Category(val label: LText, val suggestions: List<LText>) {
    PHONE(LText("Phone", "手机"), listOf(LText("Black iPhone", "黑色 iPhone"), LText("Phone in a clear case", "透明壳手机"))),
    WALLET(LText("Wallet", "钱包"), listOf(LText("Leather wallet", "皮夹"), LText("Card holder", "卡套"))),
    KEYS(LText("Keys", "钥匙"), listOf(LText("Dorm keys", "宿舍钥匙"), LText("Bike key", "自行车钥匙"))),
    HEADPHONES(LText("Headphones", "耳机"), listOf(LText("AirPods case", "AirPods 耳机盒"), LText("Over-ear headphones", "头戴式耳机"))),
    BOTTLE(LText("Bottle", "水杯"), listOf(LText("Sports bottle", "运动水杯"), LText("Thermos flask", "保温杯"))),
    BOOK(LText("Book", "书本"), listOf(LText("Textbook", "教材"), LText("Notebook", "笔记本"))),
    BAG(LText("Bag", "包"), listOf(LText("Backpack", "双肩包"), LText("Laptop bag", "电脑包"))),
    OTHER(LText("Other", "其他"), listOf(LText("Umbrella", "雨伞"), LText("Student card", "校园卡"))),
}

/** Colour options with a real swatch, so chips show what they stand for. */
enum class ItemColour(val label: LText, val swatch: Long) {
    BLUE(LText("Blue", "蓝色"), 0xFF2196F3),
    BLACK(LText("Black", "黑色"), 0xFF212121),
    WHITE(LText("White", "白色"), 0xFFF5F5F5),
    SILVER(LText("Silver", "银色"), 0xFFC8C8C8),
    GREY(LText("Grey", "灰色"), 0xFF9E9E9E),
    ORANGE(LText("Orange", "橙色"), 0xFFFF9800),
    GREEN(LText("Green", "绿色"), 0xFF4CAF50),
    RED(LText("Red", "红色"), 0xFFF44336),
    PURPLE(LText("Purple", "紫色"), 0xFF9C27B0),
    PINK(LText("Pink", "粉色"), 0xFFEC407A),
    YELLOW(LText("Yellow", "黄色"), 0xFFFDD835),
}

/** Shared relative-time labels (seed data and the wizard's quick picks). */
object Times {
    val JUST_NOW = LText("Just now", "刚刚")
    val H1 = LText("1h ago", "1 小时前")
    val H2 = LText("2h ago", "2 小时前")
    val H3 = LText("3h ago", "3 小时前")
    val H5 = LText("5h ago", "5 小时前")
    val YESTERDAY = LText("Yesterday", "昨天")
    val DAYS2 = LText("2 days ago", "2 天前")

    /**
     * Standard label -> hours before now. Drives [ItemReport.createdAt] for
     * quick picks, so the matching engine gets real timestamps to compare.
     */
    val offsetHours: Map<LText, Long> = mapOf(
        JUST_NOW to 0L,
        H1 to 1L,
        H2 to 2L,
        H3 to 3L,
        H5 to 5L,
        YESTERDAY to 24L,
        DAYS2 to 48L,
    )
}

enum class ItemStatus { LOST, FOUND }

/**
 * One lost or found report. [createdAt] is the real epoch-millisecond the
 * item was lost/found (quick-pick labels resolve against submission time);
 * [privateDetails] is the owner-only note the verification questions are
 * generated from; [photoHash] is a perceptual hash of the attached photo
 * (null when the report has no photo).
 */
@Serializable
data class ItemReport(
    val id: Int,
    val title: LText,
    val category: Category,
    val location: LText,
    val timeAgo: LText,
    val status: ItemStatus,
    val colour: ItemColour?,
    val reward: Int? = null,
    val photoUri: String? = null,
    val reporter: String,
    val createdAt: Long = 0L,
    val privateDetails: String? = null,
    val photoHash: Long? = null,
)

/** Matching signals that scored above their threshold for one match. */
enum class MatchFactor { CATEGORY, COLOUR, LOCATION, TIME, PHOTO }

enum class MatchStatus { ACTIVE, REJECTED }

/**
 * A computed pairing of one lost and one found report. [score] is 0-100 and
 * comes from [com.refind.app.match.MatchEngine]; rejecting removes the pair
 * from every surface ("not my item").
 */
@Serializable
data class ItemMatch(
    val id: Int,
    val lostId: Int,
    val foundId: Int,
    val score: Int,
    val factors: List<MatchFactor>,
    val createdAt: Long,
    val status: MatchStatus,
)

@Serializable
data class ChatMessage(
    val id: Int,
    val text: LText,
    val isMe: Boolean,
    val time: String,
    val isSystem: Boolean = false,
    /** Highlighted with a lock: the private ownership check before handover. */
    val isVerification: Boolean = false,
)

/** A chat thread shown on the Messages inbox screen. */
@Serializable
data class Conversation(
    val id: Int,
    val peerName: String,
    val peerRole: LText,
    val peerOnline: Boolean,
    val item: ItemReport?,
    val messages: List<ChatMessage>,
    val preview: LText,
    val time: String,
    val unread: Boolean,
    /** Official/system chats show the ReFind app icon instead of an avatar. */
    val useAppIcon: Boolean = false,
    /** Match this thread was opened for, so chat/detail surfaces stay in sync. */
    val matchId: Int? = null,
)
