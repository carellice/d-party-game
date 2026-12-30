package app.dpartygame.impostore

import kotlin.random.Random

enum class Phase { CARDS, TALK, VOTE, LAST_CHANCE, RESULT }

data class Word(val text: String, val category: String, val similar: String)

/** What the impostor gets to read about the secret word: with [CLUE], a similar one. The names are saved in the preferences. */
enum class Hint { CATEGORY, CLUE, NONE }

/** One hand of cards. Players are always referred to by their index in [players]. */
data class Round(
    val players: List<String>,
    val impostors: Set<Int>,
    val word: Word,
    /** Who speaks first. */
    val starter: Int,
    val scores: List<Int>,
    val number: Int = 1,
    /** Whose card is on the table during [Phase.CARDS]. */
    val turn: Int = 0,
    val phase: Phase = Phase.CARDS,
    val accused: Set<Int> = emptySet(),
    val wordGuessed: Boolean = false,
) {
    val caught: Boolean get() = accused == impostors
    val innocentsWin: Boolean get() = caught && !wordGuessed

    /** What each player earned in this hand: only meaningful once it is over. */
    fun points(player: Int): Int = when {
        player in impostors -> if (!caught) Rules.ESCAPED else if (wordGuessed) Rules.GUESSED_WORD else 0
        else -> if (innocentsWin) Rules.UNMASKED else 0
    }
}

object Rules {
    const val MIN_PLAYERS = 3
    const val MAX_PLAYERS = 12

    /** To each innocent when every impostor is found. */
    const val UNMASKED = 1

    /** To each impostor when the vote gets it wrong. */
    const val ESCAPED = 2

    /** To each impostor when found, but able to name the secret word. */
    const val GUESSED_WORD = 1

    /** Innocents always stay the majority. */
    fun maxImpostors(players: Int): Int = ((players - 1) / 2).coerceAtMost(3)

    /** Deals a new hand; [previous] carries the scores on when the same group keeps playing. */
    fun deal(players: List<String>, impostors: Int, pool: List<Word>, random: Random, previous: Round? = null): Round {
        require(players.size in MIN_PLAYERS..MAX_PLAYERS)
        require(impostors in 1..maxImpostors(players.size))
        return Round(
            players = players,
            impostors = players.indices.shuffled(random).take(impostors).toSet(),
            word = pool.random(random),
            // may well be an impostor: if it never were, going first would prove innocence
            starter = random.nextInt(players.size),
            scores = previous?.scores ?: List(players.size) { 0 },
            number = (previous?.number ?: 0) + 1,
        )
    }

    fun cardSeen(r: Round): Round =
        if (r.turn < r.players.lastIndex) r.copy(turn = r.turn + 1) else r.copy(phase = Phase.TALK)

    /** Finding every impostor gives them one last chance to name the word; a wrong vote ends the hand. */
    fun vote(r: Round, accused: Set<Int>): Round {
        val voted = r.copy(accused = accused)
        return if (voted.caught) voted.copy(phase = Phase.LAST_CHANCE) else finish(voted)
    }

    fun lastChance(r: Round, guessed: Boolean): Round = finish(r.copy(wordGuessed = guessed))

    private fun finish(r: Round): Round =
        r.copy(phase = Phase.RESULT, scores = r.scores.mapIndexed { i, score -> score + r.points(i) })
}
