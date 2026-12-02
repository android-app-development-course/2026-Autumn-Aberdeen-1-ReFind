package com.refind.app.data

/**
 * Demo data for the phase-2 UI prototype. Everything is in-memory and
 * hand-written to tell one coherent campus story: Peter loses his water
 * bottle, ReFind matches it with a finder's report, they verify and chat.
 *
 * The feed mixes reports from the whole community (Peter's own entries are
 * flagged "YOU" in the UI); the profile lists only Peter's own reports.
 */

enum class ItemStatus { LOST, FOUND }

/**
 * Demo copy carried in both UI languages. The prototype has no backend, so
 * the mock records themselves must follow the in-app language switch;
 * text the user types is wrapped with the same value for both.
 */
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

/** Shared relative-time labels (mock data and the wizard's quick picks). */
object Times {
    val JUST_NOW = LText("Just now", "刚刚")
    val H1 = LText("1h ago", "1 小时前")
    val H2 = LText("2h ago", "2 小时前")
    val H3 = LText("3h ago", "3 小时前")
    val H5 = LText("5h ago", "5 小时前")
    val YESTERDAY = LText("Yesterday", "昨天")
    val DAYS2 = LText("2 days ago", "2 天前")
}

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
)

data class ChatMessage(
    val id: Int,
    val text: LText,
    val isMe: Boolean,
    val time: String,
    val isSystem: Boolean = false,
    /** Highlighted with a lock: the private ownership check before handover. */
    val isVerification: Boolean = false,
)

object DemoData {
    const val USER_NAME = "Peter"

    /** Community lost reports — Peter's own two plus other students'. */
    val lostItems = listOf(
        ItemReport(
            id = 1,
            title = LText("Blue water bottle", "蓝色水杯"),
            category = Category.BOTTLE,
            location = LText("Main Library, 2F", "图书馆 2 楼"),
            timeAgo = Times.H2,
            status = ItemStatus.LOST,
            colour = ItemColour.BLUE,
            reward = 5,
            reporter = USER_NAME,
        ),
        ItemReport(
            id = 2,
            title = LText("Black leather wallet", "黑色皮钱包"),
            category = Category.WALLET,
            location = LText("Sports Centre", "体育中心"),
            timeAgo = Times.H5,
            status = ItemStatus.LOST,
            colour = ItemColour.BLACK,
            reward = 20,
            reporter = USER_NAME,
        ),
        ItemReport(
            id = 3,
            title = LText("Pink umbrella", "粉色雨伞"),
            category = Category.OTHER,
            location = LText("West Hall entrance", "西楼入口"),
            timeAgo = Times.YESTERDAY,
            status = ItemStatus.LOST,
            colour = ItemColour.PINK,
            reporter = "Sara",
        ),
        ItemReport(
            id = 4,
            title = LText("Laptop bag, grey", "灰色电脑包"),
            category = Category.BAG,
            location = LText("Lecture Hall B", "B 报告厅"),
            timeAgo = Times.DAYS2,
            status = ItemStatus.LOST,
            colour = ItemColour.GREY,
            reporter = "Tom",
        ),
    )

    /** Community found reports from other students. */
    val foundItems = listOf(
        ItemReport(
            id = 11,
            title = LText("Water bottle, blue", "蓝色运动水杯"),
            category = Category.BOTTLE,
            location = LText("Library Cafe", "图书馆咖啡厅"),
            timeAgo = Times.H1,
            status = ItemStatus.FOUND,
            colour = ItemColour.BLUE,
            reporter = "Amy",
        ),
        ItemReport(
            id = 12,
            title = LText("AirPods case", "AirPods 耳机盒"),
            category = Category.HEADPHONES,
            location = LText("Hall C lounge", "C 楼休息区"),
            timeAgo = Times.H1,
            status = ItemStatus.FOUND,
            colour = ItemColour.WHITE,
            reporter = "Ben",
        ),
        ItemReport(
            id = 13,
            title = LText("Physics textbook, 3rd ed.", "《大学物理》第三版"),
            category = Category.BOOK,
            location = LText("Cafeteria", "学生食堂"),
            timeAgo = Times.H3,
            status = ItemStatus.FOUND,
            colour = ItemColour.ORANGE,
            reporter = "Priya",
        ),
        ItemReport(
            id = 14,
            title = LText("Set of keys with strap", "带挂绳的钥匙串"),
            category = Category.KEYS,
            location = LText("Main Gate", "学校正门"),
            timeAgo = Times.YESTERDAY,
            status = ItemStatus.FOUND,
            colour = ItemColour.SILVER,
            reporter = "Ben",
        ),
    )

    // The story match: Peter's lost bottle vs Amy's find near the library.
    const val MATCHED_LOST_ID = 1
    const val MATCHED_FOUND_ID = 11
    const val MATCH_CONFIDENCE = 0.92f

    val chatMessages = listOf(
        ChatMessage(
            id = 0,
            text = LText("Match confirmed with 92% confidence. Please verify ownership before handover.", "匹配置信度 92%。交接前请先完成归属验证。"),
            isMe = false,
            time = "09:41",
            isSystem = true,
        ),
        ChatMessage(
            id = 1,
            text = LText("Hi! I found a blue bottle at the Library Cafe about an hour ago 👋", "你好！我一小时前在图书馆咖啡厅捡到一个蓝色水杯 👋"),
            isMe = false,
            time = "09:42",
        ),
        ChatMessage(
            id = 2,
            text = LText("That's probably mine! Lost it somewhere on 2F this morning.", "应该是我的！今天上午在 2 楼弄丢的。"),
            isMe = true,
            time = "09:43",
        ),
        ChatMessage(
            id = 3,
            text = LText("Verification question: what sticker is on the bottle?", "验证问题：水杯上贴的是什么贴纸？"),
            isMe = false,
            time = "09:44",
            isVerification = true,
        ),
        ChatMessage(
            id = 4,
            text = LText("A white Miffy sticker right under the cap 😊", "杯盖下面有一张白色米菲兔贴纸 😊"),
            isMe = true,
            time = "09:45",
        ),
        ChatMessage(
            id = 5,
            text = LText("That's the one! Meet at the Library Cafe safe point at 3pm?", "没错，就是它！下午 3 点在图书馆咖啡厅安全交接点见？"),
            isMe = false,
            time = "09:46",
        ),
    )

    /** Chat threads shown on the Messages inbox screen. */
    val conversations = listOf(
        Conversation(
            id = 1,
            peerName = "Amy",
            peerRole = LText("Finder · Library Cafe", "拾获者 · 图书馆咖啡厅"),
            peerOnline = true,
            item = foundItems.first { it.id == MATCHED_FOUND_ID },
            messages = chatMessages,
            preview = LText("That's the one! Meet at the Library Cafe safe point at 3pm?", "没错，就是它！下午 3 点在图书馆咖啡厅安全交接点见？"),
            time = "09:46",
            unread = false,
        ),
        Conversation(
            id = 2,
            peerName = "ReFind Team",
            peerRole = LText("Automated matching assistant", "自动匹配助手"),
            peerOnline = false,
            item = lostItems.first { it.id == 2 },
            messages = listOf(
                ChatMessage(
                    id = 0,
                    text = LText("Good news! Your lost wallet received a new potential match (87%). Review it from the home banner or the report page.", "好消息！你丢失的钱包有一条新的疑似匹配（87%），可在首页或报告页查看。"),
                    isMe = false,
                    time = "08:30",
                ),
            ),
            preview = LText("Good news! Your lost wallet received a new potential match…", "好消息！你丢失的钱包有一条新的疑似匹配…"),
            time = "08:30",
            unread = true,
            useAppIcon = true,
        ),
    )
}

/** A chat thread shown on the Messages inbox screen. */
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
)
