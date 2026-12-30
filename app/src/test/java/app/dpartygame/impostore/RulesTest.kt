package app.dpartygame.impostore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RulesTest {
    private val players = listOf("A", "B", "C", "D", "E")
    private fun deal(impostors: Int = 1, previous: Round? = null) =
        Rules.deal(players, impostors, Words.all, Random(7), previous).copy(impostors = List(impostors) { it }.toSet())

    @Test
    fun innocentsAreAlwaysTheMajority() {
        assertEquals(listOf(1, 1, 2, 2, 3, 3, 3), listOf(3, 4, 5, 6, 7, 8, 12).map(Rules::maxImpostors))
    }

    @Test
    fun dealPicksDistinctImpostorsAndCanLetThemStart() {
        val hands = List(300) { Rules.deal(players, 2, Words.all, Random(it)) }
        assertTrue(hands.all { it.impostors.size == 2 && it.impostors.all(players.indices::contains) })
        assertTrue(hands.any { it.starter in it.impostors })
        assertTrue(hands.any { it.starter !in it.impostors })
    }

    @Test
    fun everyPlayerSeesACardBeforeTheTalk() {
        var r = deal()
        repeat(4) { r = Rules.cardSeen(r); assertEquals(Phase.CARDS, r.phase) }
        assertEquals(4, r.turn)
        assertEquals(Phase.TALK, Rules.cardSeen(r).phase)
    }

    @Test
    fun wrongVoteEndsTheHandAndPaysTheImpostors() {
        val r = Rules.vote(deal(impostors = 2), setOf(0, 3))
        assertEquals(Phase.RESULT, r.phase)
        assertFalse(r.innocentsWin)
        assertEquals(listOf(2, 2, 0, 0, 0), r.scores)
    }

    @Test
    fun caughtImpostorCanStillStealTheHand() {
        val caught = Rules.vote(deal(), setOf(0))
        assertEquals(Phase.LAST_CHANCE, caught.phase)
        assertEquals(listOf(0, 0, 0, 0, 0), caught.scores)
        assertEquals(listOf(1, 0, 0, 0, 0), Rules.lastChance(caught, guessed = true).scores)
        assertEquals(listOf(0, 1, 1, 1, 1), Rules.lastChance(caught, guessed = false).scores)
    }

    @Test
    fun nextHandKeepsTheScores() {
        val next = deal(previous = Rules.vote(deal(), setOf(1)))
        assertEquals(2, next.number)
        assertEquals(listOf(2, 0, 0, 0, 0), next.scores)
        assertEquals(Phase.CARDS, next.phase)
    }

    @Test
    fun wordsAreUniqueAndEvenlySpread() {
        assertEquals(Words.all.size, Words.all.map { it.text.lowercase() }.toSet().size)
        assertTrue(Words.all.groupBy { it.category }.values.all { it.size == 60 })
        assertTrue(Words.all.none { it.text.isBlank() || it.text != it.text.trim() })
    }

    @Test
    fun similarWordsNeverGiveTheSecretOneAway() {
        assertEquals("Bottiglia", Words.all.single { it.text == "Bicchiere" }.similar)
        assertTrue(Words.all.none { it.similar.isBlank() || it.similar != it.similar.trim() })
        assertTrue(Words.all.none { it.similar.contains(it.text, ignoreCase = true) || it.text.contains(it.similar, ignoreCase = true) })
    }
}
