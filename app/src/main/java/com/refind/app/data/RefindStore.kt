package com.refind.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Executors

/** The persisted snapshot, written as one JSON file in filesDir. */
@Serializable
private data class Snapshot(
    val version: Int = 1,
    val reports: List<ItemReport>,
    val matches: List<ItemMatch>,
    val conversations: List<Conversation>,
)

/**
 * Local persistence for reports, matches and chat threads: a single JSON
 * snapshot in filesDir via kotlinx.serialization. No backend, no database —
 * the whole dataset is demo-sized, so reads are an in-memory list and every
 * mutation rewrites the file on a background thread.
 *
 * The first launch seeds from [DemoData.seed] so the demo flow works out of
 * the box; every launch after that loads whatever the user actually did.
 * One store instance is kept per process ([get]) so a rotation can never
 * race the background write of the previous composition. All ids are handed
 * out here, in one place, so UI code never mints them.
 */
class RefindStore private constructor(context: Context) {

    private val file: File = File(context.filesDir, "refind_store.json")
    private val json = Json { ignoreUnknownKeys = true }
    private val io = Executors.newSingleThreadExecutor()
    private val lock = Any()

    private var snapshot: Snapshot

    init {
        val seededFile = !file.exists()
        snapshot = if (seededFile) {
            seed()
        } else {
            runCatching {
                json.decodeFromString(Snapshot.serializer(), file.readText())
            }.getOrNull() ?: seed()
        }
        if (seededFile) persist() // the seed itself must survive a restart
    }

    companion object {
        @Volatile
        private var cached: RefindStore? = null

        fun get(context: Context): RefindStore =
            cached ?: synchronized(this) {
                cached ?: RefindStore(context.applicationContext).also { cached = it }
            }
    }

    private fun seed(): Snapshot {
        val now = System.currentTimeMillis()
        val bundle = DemoData.seed(now)
        return Snapshot(
            reports = bundle.reports,
            matches = bundle.matches,
            conversations = bundle.conversations,
        )
    }

    private fun persist() {
        val toWrite = synchronized(lock) { snapshot }
        io.execute {
            runCatching {
                file.parentFile?.mkdirs()
                file.writeText(json.encodeToString(Snapshot.serializer(), toWrite))
            }
        }
    }

    // ---- Reads ----

    fun reports(): List<ItemReport> = synchronized(lock) { snapshot.reports }
    fun matches(): List<ItemMatch> = synchronized(lock) { snapshot.matches }
    fun conversations(): List<Conversation> = synchronized(lock) { snapshot.conversations }

    fun activeMatches(): List<ItemMatch> = matches().filter { it.status == MatchStatus.ACTIVE }

    fun reportById(id: Int): ItemReport? = reports().firstOrNull { it.id == id }

    fun matchById(id: Int): ItemMatch? = matches().firstOrNull { it.id == id }

    /** Best still-active match touching the given report, highest score first. */
    fun bestMatchFor(reportId: Int): ItemMatch? =
        activeMatches()
            .filter { it.lostId == reportId || it.foundId == reportId }
            .maxByOrNull { it.score }

    fun conversationForMatch(matchId: Int): Conversation? =
        conversations().firstOrNull { it.matchId == matchId }

    // ---- Id allocation ----

    fun nextReportId(): Int = synchronized(lock) { (snapshot.reports.maxOfOrNull { it.id } ?: 0) + 1 }
    fun nextMatchId(): Int = synchronized(lock) { (snapshot.matches.maxOfOrNull { it.id } ?: 0) + 1 }
    fun nextConversationId(): Int =
        synchronized(lock) { (snapshot.conversations.maxOfOrNull { it.id } ?: 0) + 1 }

    // ---- Writes ----

    fun addReport(report: ItemReport) {
        synchronized(lock) { snapshot = snapshot.copy(reports = listOf(report) + snapshot.reports) }
        persist()
    }

    fun addMatch(match: ItemMatch) {
        synchronized(lock) { snapshot = snapshot.copy(matches = listOf(match) + snapshot.matches) }
        persist()
    }

    /** "Not my item": the pairing disappears from every surface, for good. */
    fun rejectMatch(matchId: Int) {
        synchronized(lock) {
            snapshot = snapshot.copy(
                matches = snapshot.matches.map {
                    if (it.id == matchId) it.copy(status = MatchStatus.REJECTED) else it
                },
            )
        }
        persist()
    }

    fun addConversation(conversation: Conversation) {
        synchronized(lock) {
            snapshot = snapshot.copy(conversations = listOf(conversation) + snapshot.conversations)
        }
        persist()
    }

    /** Appends a message and refreshes the inbox preview in one write. */
    fun appendMessage(conversationId: Int, message: ChatMessage) {
        synchronized(lock) {
            snapshot = snapshot.copy(
                conversations = snapshot.conversations.map { conv ->
                    if (conv.id != conversationId) {
                        conv
                    } else {
                        conv.copy(
                            messages = conv.messages + message,
                            preview = message.text,
                            time = message.time,
                        )
                    }
                },
            )
        }
        persist()
    }

    fun markConversationRead(conversationId: Int) {
        synchronized(lock) {
            snapshot = snapshot.copy(
                conversations = snapshot.conversations.map {
                    if (it.id == conversationId) it.copy(unread = false) else it
                },
            )
        }
        persist()
    }
}
