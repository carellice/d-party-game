package app.dpartygame.nomicose

import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import kotlin.random.Random

enum class Phase { ROOM, WRITE, REVIEW, END }

/** What ends the writing: the first who fills the sheet, with the time as a limit, or only the time. */
enum class Ending { FASTEST, TIME }

/** [id] recognises a phone that comes back after losing the connection: only the host knows it. */
data class Player(
    val name: String,
    val id: String = "",
    val cpu: Boolean = false,
    val online: Boolean = true,
    val score: Int = 0,
    /** One word for each of [Match.columns], once the first letter is out. */
    val words: List<String> = emptyList(),
)

/** [voter] says that a word of [player] does not count. Players and columns are always referred to by their index in the [Match]. */
data class Vote(val voter: Int, val player: Int, val column: Int)

/** The whole table: the host's phone keeps it and sends it to the others at every change. */
data class Match(
    val players: List<Player>,
    val rounds: Int = 5,
    val seconds: Int = 90,
    val ending: Ending = Ending.FASTEST,
    /** What to write: some of [Words.columns], or anything the players came up with. */
    val columns: List<String> = Words.classic,
    val phase: Phase = Phase.ROOM,
    /** The letters drawn so far: the last one is in play. */
    val letters: String = "",
    /** When the writing ends, on this phone's own clock. */
    val endsAt: Long = 0,
    val votes: Set<Vote> = emptySet(),
) {
    val letter: Char get() = letters.last()
    val solo: Boolean get() = players.any { it.cpu }
}

object Rules {
    const val MAX_PLAYERS = 12
    const val NAME_LENGTH = 16
    const val WORD_LENGTH = 30
    const val MAX_COLUMNS = 12
    const val COLUMN_LENGTH = 24

    /** To a word nobody else wrote, to one that others wrote too, and to the only valid one of its column. */
    const val UNIQUE = 10
    const val SHARED = 5
    const val ALONE = 20

    /** Time to draw the letter, before the writing time starts. */
    const val DRAW_MS = 3000L

    /** How often the phone finds a word when it plays against you. */
    private const val CPU_SKILL = 0.8

    /** Lower case, without accents, spaces and punctuation: "Forlì" and "forli" are the same word. */
    fun plain(word: String): String =
        Normalizer.normalize(word, Normalizer.Form.NFD).filter(Char::isLetterOrDigit).lowercase()

    fun fits(word: String, letter: Char): Boolean = plain(word).let { it.length > 1 && it[0] == letter.lowercaseChar() }

    fun clean(text: String, length: Int): String = text.replace(Regex("\\s+"), " ").take(length)

    /** [columns] and one more, with the ready-made ones first; the same ones if it is already there or there is no room. */
    fun addColumn(columns: List<String>, title: String): List<String> {
        val column = clean(title.trim(), COLUMN_LENGTH)
        if (plain(column).isEmpty() || columns.size >= MAX_COLUMNS) return columns
        val all = columns + ((Words.columns + columns).find { plain(it) == plain(column) } ?: column)
        return Words.columns.filter { it in all } + (all - Words.columns.toSet()).distinct()
    }

    fun votesAgainst(m: Match, player: Int, column: Int): Int = m.votes.count { it.player == player && it.column == column }

    /** More than half of the others; alone with the phone, you are the judge of your words too. */
    fun votesNeeded(m: Match, player: Int): Int =
        m.players.filterIndexed { i, p -> i != player && !p.cpu && p.online }.size / 2 + 1

    fun isValid(m: Match, player: Int, column: Int): Boolean =
        fits(m.players[player].words[column], m.letter) && votesAgainst(m, player, column) < votesNeeded(m, player)

    /** What each player earns in this round, column by column. */
    fun points(m: Match): List<List<Int>> = m.players.indices.map { player ->
        m.columns.indices.map { c ->
            val rivals = m.players.indices.filter { it != player && isValid(m, it, c) }.map { plain(m.players[it].words[c]) }
            when {
                !isValid(m, player, c) -> 0
                rivals.isEmpty() -> ALONE
                plain(m.players[player].words[c]) in rivals -> SHARED
                else -> UNIQUE
            }
        }
    }

    /** Draws a letter not used yet and clears the sheets. */
    fun start(m: Match, random: Random, now: Long): Match {
        val letter = (Words.letters - m.letters.toSet()).random(random)
        return m.copy(
            phase = Phase.WRITE,
            letters = m.letters + letter,
            endsAt = now + DRAW_MS + m.seconds * 1000L,
            votes = emptySet(),
            players = m.players.map { p ->
                p.copy(words = m.columns.map { Words.of(it, letter).randomOrNull(random)?.takeIf { p.cpu && random.nextDouble() < CPU_SKILL }.orEmpty() })
            },
        )
    }

    fun timeUp(m: Match): Match = if (m.phase == Phase.WRITE) m.copy(phase = Phase.REVIEW) else m

    /** Cashes in the points, then the next letter or the final standings. */
    fun next(m: Match, random: Random, now: Long): Match {
        if (m.phase != Phase.REVIEW) return m
        val points = points(m)
        val paid = m.copy(players = m.players.mapIndexed { i, p -> p.copy(score = p.score + points[i].sum()) })
        return if (m.letters.length < m.rounds) start(paid, random, now) else paid.copy(phase = Phase.END)
    }

    /** Back to the room with whoever is still there. */
    fun again(m: Match): Match = m.copy(
        players = m.players.filter { it.online }.map { it.copy(score = 0, words = emptyList()) },
        phase = Phase.ROOM, letters = "", endsAt = 0, votes = emptySet(),
    )

    /** A move of [player], from this phone or from the network: one that is not allowed changes nothing. */
    fun play(m: Match, player: Int, move: JSONObject): Match {
        if (move.optInt("round") != m.letters.length) return m // it was about the letter before
        when (move.optString("t")) {
            "words" -> if (m.phase == Phase.WRITE) {
                val sent = move.getJSONArray("words")
                val words = m.columns.indices.map { clean(sent.optString(it), WORD_LENGTH) }
                return m.copy(players = m.players.mapIndexed { i, p -> if (i == player) p.copy(words = words) else p })
            }
            "stop" -> if (m.phase == Phase.WRITE && m.ending == Ending.FASTEST && m.players[player].words.all { fits(it, m.letter) }) return timeUp(m)
            "vote" -> {
                val vote = Vote(player, move.getInt("player"), move.getInt("column"))
                if (m.phase == Phase.REVIEW && vote.player in m.players.indices && vote.column in m.columns.indices &&
                    (vote.player != player || m.solo)
                ) return m.copy(votes = if (vote in m.votes) m.votes - vote else m.votes + vote)
            }
            "fix" -> {
                val owner = move.getInt("player")
                val column = move.getInt("column")
                val word = clean(move.getString("word").trim(), WORD_LENGTH)
                val typed = m.players.getOrNull(owner)?.words?.getOrNull(column).orEmpty()
                // only slips of the pen: who left a blank cannot fill it now
                if (m.phase == Phase.REVIEW && typed.isNotBlank() && word != typed && fits(word, m.letter)) return m.copy(
                    players = m.players.mapIndexed { i, p -> if (i == owner) p.copy(words = p.words.mapIndexed { c, old -> if (c == column) word else old }) else p },
                    votes = m.votes.filterNot { it.player == owner && it.column == column }.toSet(), // they were about the word before
                )
            }
        }
        return m
    }

    fun wordsMove(m: Match, words: List<String>): JSONObject = move("words", m).put("words", JSONArray(words))
    fun stopMove(m: Match): JSONObject = move("stop", m)
    fun voteMove(m: Match, player: Int, column: Int): JSONObject = move("vote", m).put("player", player).put("column", column)
    fun fixMove(m: Match, player: Int, column: Int, word: String): JSONObject =
        move("fix", m).put("player", player).put("column", column).put("word", word)
    private fun move(type: String, m: Match) = JSONObject().put("t", type).put("round", m.letters.length)
}

/** The table as [viewer] may see it: while writing, the words of the others are only dots. */
fun encode(m: Match, viewer: Int, now: Long): JSONObject = JSONObject()
    .put("t", "state").put("you", viewer)
    .put("phase", m.phase.name).put("rounds", m.rounds).put("seconds", m.seconds).put("ending", m.ending.name).put("columns", JSONArray(m.columns))
    .put("letters", m.letters).put("left", m.endsAt - now)
    .put("votes", JSONArray(m.votes.map { JSONArray(listOf(it.voter, it.player, it.column)) }))
    .put("players", JSONArray(m.players.mapIndexed { i, p ->
        val words = if (m.phase == Phase.WRITE && i != viewer) p.words.map { if (it.isBlank()) "" else "•" } else p.words
        JSONObject().put("name", p.name).put("online", p.online).put("score", p.score).put("words", JSONArray(words))
    }))

fun decode(json: JSONObject, now: Long): Match = Match(
    players = json.getJSONArray("players").objects().map { p ->
        Player(p.getString("name"), online = p.getBoolean("online"), score = p.getInt("score"), words = p.getJSONArray("words").strings())
    },
    rounds = json.getInt("rounds"),
    seconds = json.getInt("seconds"),
    ending = Ending.valueOf(json.getString("ending")),
    columns = json.getJSONArray("columns").strings(),
    phase = Phase.valueOf(json.getString("phase")),
    letters = json.getString("letters"),
    endsAt = now + json.getLong("left"),
    votes = json.getJSONArray("votes").let { all ->
        List(all.length()) { i -> all.getJSONArray(i).let { Vote(it.getInt(0), it.getInt(1), it.getInt(2)) } }.toSet()
    },
).also { m ->
    require(m.phase == Phase.ROOM || m.letters.isNotEmpty() && m.players.all { it.words.size == m.columns.size })
}

private fun JSONArray.objects() = List(length(), ::getJSONObject)
private fun JSONArray.strings() = List(length(), ::getString)
