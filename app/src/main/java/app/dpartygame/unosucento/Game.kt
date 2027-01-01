package app.dpartygame.unosucento

import app.dpartygame.clean
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/** FINAL comes before the last question: the finalists choose whether to play it as a team. */
enum class Phase { ROOM, QUESTION, ANSWER, FINAL, END }

/** [id] recognises a phone that comes back after losing the connection: only the host knows it. */
data class Player(
    val name: String,
    val id: String = "",
    val online: Boolean = true,
    /** To the question in play, `null` until they give it. */
    val answer: String? = null,
    /** The level of the question they skipped, `null` while they still have the joker. */
    val joker: Int? = null,
    /** The level of the question that put them out, `null` while they are in. */
    val out: Int? = null,
    /** What they chose before the last question, `null` until they do. */
    val team: Boolean? = null,
)

/** The whole table: the host's phone keeps it and sends it to the others at every change. */
data class Match(
    val players: List<Player>,
    /** How many of the 100 simulated rivals are still in; `null` when people play together. */
    val bots: Int? = null,
    /** How many of them fell on the question in play. */
    val fallen: Int = 0,
    val phase: Phase = Phase.ROOM,
    val question: Question? = null,
    /** The questions to come: only the host knows them. */
    val deck: List<Question> = emptyList(),
    /** When the question, or the choice before the last one, expires on this phone's own clock. */
    val endsAt: Long = 0,
) {
    val solo: Boolean get() = bots != null
    /** The seats of who is still in. */
    val alive: List<Int> get() = players.indices.filter { players[it].out == null }
    val left: Int get() = alive.size + (bots ?: 0)
    val last: Boolean get() = question?.level == Questions.levels.last()
    /** One who wants to go alone is enough to break the team. */
    val team: Boolean get() = alive.isNotEmpty() && alive.all { players[it].team == true }

    fun skipped(player: Int): Boolean = question != null && players[player].joker == question.level
    fun isRight(player: Int): Boolean = players[player].answer?.let { question?.isRight(it) } == true
}

object Rules {
    const val CROWD = 100
    const val SHARE = 1000
    const val JOKER = 500
    const val ANSWER_LENGTH = 30

    const val SECONDS = 30
    /** Time to announce the question, before the thirty seconds start. */
    const val INTRO_MS = 2500L
    const val CHOICE_SECONDS = 20

    /** The share of everyone who is out, less the jokers. */
    fun pot(m: Match): Int {
        val out = m.players.count { it.out != null } + if (m.bots != null) CROWD - m.bots else 0
        return (out * SHARE - m.players.count { it.joker != null } * JOKER).coerceAtLeast(0)
    }

    /** What each of those still in takes home when the match ends. */
    fun prize(m: Match): Int = if (m.left == 0) 0 else pot(m) / m.left

    fun isOver(m: Match): Boolean = m.alive.isEmpty() || m.last || !m.solo && m.alive.size == 1

    /** Seats from the one who went the farthest. */
    fun ranking(m: Match): List<Int> = m.players.indices.sortedBy { m.players[it].out ?: 0 }

    fun start(m: Match, deck: List<Question>, now: Long): Match = ask(
        m.copy(players = m.players.map { Player(it.name, it.id, it.online) }, bots = m.bots?.let { CROWD }, deck = deck), now,
    )

    private fun ask(m: Match, now: Long) = m.copy(
        phase = Phase.QUESTION, question = m.deck.first(), deck = m.deck.drop(1), fallen = 0, endsAt = now + INTRO_MS + SECONDS * 1000L,
        players = m.players.map { it.copy(answer = null) },
    )

    /** Who did not answer in time is out; who did not choose goes alone. */
    fun timeUp(m: Match, random: Random, now: Long): Match = when (m.phase) {
        Phase.QUESTION -> judge(m, random)
        Phase.FINAL -> ask(m, now)
        else -> m
    }

    private fun judge(m: Match, random: Random): Match {
        val level = m.question!!.level
        // of the rivals who could do the question before, as many as the percentages say can do this one too
        val before = Questions.levels.lastOrNull { it > level } ?: CROWD
        val bots = m.bots?.let { all -> (1..all).count { random.nextInt(before) < level } }
        val right = m.alive.filter { m.isRight(it) || m.skipped(it) }
        // in a team, one who knows it saves everybody
        if (m.last && m.team && right.size + (bots ?: 0) > 0) return m.copy(phase = Phase.ANSWER)
        return m.copy(
            phase = Phase.ANSWER, bots = bots, fallen = if (bots != null) m.bots - bots else 0,
            players = m.players.mapIndexed { i, p -> if (p.out == null && i !in right) p.copy(out = level) else p },
        )
    }

    /** From an answer to the next question, to the choice before the last one, or to the final standings. */
    fun next(m: Match, now: Long): Match = when {
        m.phase != Phase.ANSWER -> m
        isOver(m) -> m.copy(phase = Phase.END)
        m.deck.size == 1 && m.left > 1 -> m.copy(phase = Phase.FINAL, endsAt = now + CHOICE_SECONDS * 1000L)
        else -> ask(m, now)
    }

    /** Back to the room with whoever is still there. */
    fun again(m: Match): Match = Match(m.players.filter { it.online }.map { Player(it.name, it.id) }, m.bots?.let { CROWD })

    /** A move of [player], from this phone or from the network: one that is not allowed changes nothing. */
    fun play(m: Match, player: Int, move: JSONObject, random: Random, now: Long): Match {
        val p = m.players[player]
        val level = m.question?.level
        if (level == null || move.optInt("level") != level || p.out != null) return m // it was about the question before, or they are out
        val waiting = m.phase == Phase.QUESTION && p.answer == null && !m.skipped(player)
        val moved = when (move.optString("t")) {
            "answer" -> clean(move.getString("answer").trim(), ANSWER_LENGTH).takeIf { waiting && it.isNotEmpty() }?.let { p.copy(answer = it) }
            "joker" -> if (waiting && p.joker == null && !m.last) p.copy(joker = level) else null
            "team" -> if (m.phase == Phase.FINAL && p.team == null) p.copy(team = move.getBoolean("team")) else null
            else -> null
        } ?: return m
        val next = m.copy(players = m.players.mapIndexed { i, old -> if (i == player) moved else old })
        // nobody to wait for; who lost the connection has until the time is up to come back
        val done = next.alive.all { if (m.phase == Phase.FINAL) next.players[it].team != null else next.players[it].answer != null || next.skipped(it) }
        return if (done) timeUp(next, random, now) else next
    }

    fun answerMove(m: Match, answer: String): JSONObject = move("answer", m).put("answer", answer)
    fun jokerMove(m: Match): JSONObject = move("joker", m)
    fun teamMove(m: Match, team: Boolean): JSONObject = move("team", m).put("team", team)
    private fun move(type: String, m: Match) = JSONObject().put("t", type).put("level", m.question?.level ?: 0)
}

/** The table as [viewer] may see it: until the time is up, neither the solution nor what the others answered. */
fun encode(m: Match, viewer: Int, now: Long): JSONObject {
    val open = m.phase != Phase.QUESTION
    return JSONObject()
        .put("t", "state").put("you", viewer).put("phase", m.phase.name).put("left", m.endsAt - now)
        .put("question", m.question?.let { q ->
            JSONObject().put("level", q.level).put("text", q.text).put("options", JSONArray(q.options)).put("number", q.number)
                .put("answers", JSONArray(if (open) q.answers else emptyList<String>())).put("why", if (open) q.why else "")
        })
        .put("players", JSONArray(m.players.mapIndexed { i, p ->
            // a null is left out
            JSONObject().put("name", p.name).put("online", p.online).put("joker", p.joker).put("out", p.out).put("team", p.team)
                .put("answer", if (open || i == viewer) p.answer else p.answer?.let { "•" })
        }))
}

fun decode(json: JSONObject, now: Long): Match = Match(
    players = json.getJSONArray("players").let { all -> List(all.length(), all::getJSONObject) }.map { p ->
        Player(
            p.getString("name"), online = p.getBoolean("online"), answer = if (p.has("answer")) p.getString("answer") else null,
            joker = if (p.has("joker")) p.getInt("joker") else null, out = if (p.has("out")) p.getInt("out") else null,
            team = if (p.has("team")) p.getBoolean("team") else null,
        )
    },
    phase = Phase.valueOf(json.getString("phase")),
    question = json.optJSONObject("question")?.let { q ->
        Question(q.getInt("level"), q.getString("text"), q.getJSONArray("answers").strings(), q.getString("why"), q.getJSONArray("options").strings(), q.getBoolean("number"))
    },
    endsAt = now + json.getLong("left"),
).also { m ->
    require(m.phase == Phase.ROOM || m.question != null && (m.phase == Phase.QUESTION || m.question.answers.isNotEmpty()))
}

private fun JSONArray.strings() = List(length(), ::getString)
