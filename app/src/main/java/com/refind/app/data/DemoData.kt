package com.refind.app.data

import com.refind.app.match.MatchEngine
import com.refind.app.match.VerificationQuestions

/**
 * Seed data for the first launch, written into the local store so the demo
 * flow (report -> match -> verify) works out of the box. Timestamps are
 * derived from `now`, so a fresh install always tells the same campus story:
 * Peter lost his water bottle, ReFind already paired it with a finder's
 * report, and the verification chat is open.
 */
object DemoData {
    const val USER_NAME = "Peter"

    /** Default location pre-filled in the report wizard. */
    val DEFAULT_LOCATION = LText("Main Library, 2F", "图书馆 2 楼")

    /** All seed content for one first launch. */
    data class SeedBundle(
        val reports: List<ItemReport>,
        val matches: List<ItemMatch>,
        val conversations: List<Conversation>,
    )

    fun seed(now: Long): SeedBundle {
        fun hoursAgo(hours: Long): Long = now - hours * 3_600_000L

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
                createdAt = hoursAgo(2),
                privateDetails = "A white Miffy sticker right under the cap",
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
                createdAt = hoursAgo(5),
                privateDetails = "Photos of my family are inside the card slot",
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
                createdAt = hoursAgo(26),
                privateDetails = "A small cat charm hanging on the handle",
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
                createdAt = hoursAgo(50),
                privateDetails = "A charger and a mouse are inside the front pocket",
            ),
        )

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
                createdAt = hoursAgo(1),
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
                createdAt = hoursAgo(1),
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
                createdAt = hoursAgo(3),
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
                createdAt = hoursAgo(26),
            ),
        )

        // The story match is computed by the same engine that scores new
        // reports — no hand-written confidence anywhere.
        val seedCandidate = MatchEngine.score(lostItems[0], foundItems[0])
            ?: error("Seed reports must produce a match")
        val seedMatch = ItemMatch(
            id = 1,
            lostId = lostItems[0].id,
            foundId = foundItems[0].id,
            score = seedCandidate.score,
            factors = seedCandidate.factors,
            createdAt = now,
            status = MatchStatus.ACTIVE,
        )

        // Verification questions come from the same generator used for new
        // matches, so the demo chat shows exactly what the app would ask.
        val questions = VerificationQuestions.generate(lostItems[0])

        val chatMessages = listOf(
            ChatMessage(
                id = 0,
                text = com.refind.app.match.MatchTexts.confirmedSystem(seedMatch.score),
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
            ChatMessage(id = 3, text = questions[0], isMe = false, time = "09:44", isVerification = true),
            ChatMessage(
                id = 4,
                text = LText("A white Miffy sticker right under the cap 😊", "杯盖下面有一张白色米菲兔贴纸 😊"),
                isMe = true,
                time = "09:45",
            ),
            if (questions.size > 1) {
                ChatMessage(id = 5, text = questions[1], isMe = false, time = "09:46", isVerification = true)
            } else {
                ChatMessage(
                    id = 5,
                    text = LText("A white Miffy sticker right under the cap 😊", "杯盖下面有一张白色米菲兔贴纸 😊"),
                    isMe = true,
                    time = "09:46",
                )
            },
            ChatMessage(
                id = 6,
                text = LText("On the 2nd floor of the Main Library, by the study area.", "在图书馆 2 楼的自习区那边。"),
                isMe = true,
                time = "09:47",
            ),
            ChatMessage(
                id = 7,
                text = LText("That's the one! Meet at the Library Cafe safe point at 3pm?", "没错，就是它！下午 3 点在图书馆咖啡厅安全交接点见？"),
                isMe = false,
                time = "09:48",
            ),
        )

        val conversations = listOf(
            Conversation(
                id = 1,
                peerName = "Amy",
                peerRole = LText("Finder · Library Cafe", "拾获者 · 图书馆咖啡厅"),
                peerOnline = true,
                item = foundItems[0],
                messages = chatMessages,
                preview = chatMessages.last().text,
                time = chatMessages.last().time,
                unread = false,
                matchId = seedMatch.id,
            ),
            Conversation(
                id = 2,
                peerName = "ReFind Team",
                peerRole = LText("Automated matching assistant", "自动匹配助手"),
                peerOnline = false,
                item = lostItems[1],
                messages = listOf(
                    ChatMessage(
                        id = 0,
                        text = LText(
                            "No match for your wallet yet — it has been compared with every found report on campus. We'll message you the moment a new one appears.",
                            "你的钱包还没有匹配——已与校内所有拾获报告比对过。一出现新的拾获报告我们就会立刻通知你。",
                        ),
                        isMe = false,
                        time = "08:30",
                    ),
                ),
                preview = LText(
                    "No match for your wallet yet — compared with every found report so far.",
                    "你的钱包还没有匹配——已与目前所有拾获报告比对过。",
                ),
                time = "08:30",
                unread = true,
                useAppIcon = true,
            ),
        )

        return SeedBundle(lostItems + foundItems, listOf(seedMatch), conversations)
    }
}
