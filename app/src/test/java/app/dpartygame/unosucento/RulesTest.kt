package app.dpartygame.unosucento

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RulesTest {
    private val random = Random(4)
    private val deck = Questions.draw(emptySet(), Random(1))

    private fun table(players: Int, bots: Int? = null) = Rules.start(Match(List(players) { Player("P$it", "id$it") }, bots), deck, 0)
    private fun play(m: Match, player: Int, move: JSONObject) = Rules.play(m, player, move, random, 0)
    private fun right(m: Match, player: Int) = play(m, player, Rules.answerMove(m, m.question!!.answers[0]))
    private fun wrong(m: Match, player: Int) = play(m, player, Rules.answerMove(m, "000"))
    private fun next(m: Match) = Rules.next(m, 0)

    /** Everyone still in answers right, up to the last question or to the choice before it. */
    private fun climb(from: Match): Match {
        var m = from
        while (!m.last && m.phase != Phase.FINAL) {
            for (i in m.alive) m = right(m, i)
            m = next(m)
        }
        return m
    }

    @Test
    fun fifteenQuestionsFromNinetyToOne() {
        assertEquals(listOf(90, 80, 70, 60, 50, 45, 40, 35, 30, 25, 20, 15, 10, 5, 1), Questions.levels)
        assertEquals(Questions.levels, deck.map { it.level })
        assertEquals(Questions.all.size, Questions.all.map { it.text }.toSet().size)
        for (level in Questions.levels) assertTrue("$level", Questions.all.count { it.level == level } >= 8)
        for (q in Questions.all) {
            assertTrue(q.text, q.isRight(q.answers[0]) && q.why.isNotEmpty() && !q.isRight("000") == (q.answers[0] != "0"))
            assertTrue(q.text, q.answers.all { it.length <= Rules.ANSWER_LENGTH })
            if (q.options.isNotEmpty()) assertEquals(q.text, 4, q.options.toSet().size)
            assertEquals("the hardest cannot be guessed", false, q.level == 1 && q.options.isNotEmpty())
        }
    }

    @Test
    fun writtenAnswersForgiveAccentsCaseAndArticles() {
        val day = Question(40, "", listOf("martedì"), "")
        for (given in listOf("martedi", " Martedì ", "MARTEDÌ", "il martedì")) assertTrue(given, day.isRight(given))
        assertFalse(day.isRight("mercoledì"))
        assertTrue(Question(40, "", listOf("1 gennaio"), "").isRight("Il 1° gennaio"))
        val number = Question(40, "", listOf("12"), "", number = true)
        assertTrue(number.isRight("012"))
        assertFalse(number.isRight("") || number.isRight("120"))
    }

    @Test
    fun whoIsWrongOrLateIsOutAndFeedsThePot() {
        var m = table(4)
        m = right(m, 0)
        m = wrong(m, 1)
        m = right(m, 2)
        assertEquals("the fourth is still thinking", Phase.QUESTION, m.phase)
        m = Rules.timeUp(m, random, 0)
        assertEquals(Phase.ANSWER, m.phase)
        assertEquals(listOf(null, 90, null, 90), m.players.map { it.out })
        assertEquals(2000, Rules.pot(m))

        m = next(m)
        assertEquals(80, m.question!!.level)
        assertEquals("who is out only watches", m, right(m, 1))
        m = wrong(right(m, 2), 0)
        assertEquals("nobody else to wait for", Phase.ANSWER, m.phase)
        m = next(m)
        assertEquals("one is left: it is over", Phase.END, m.phase)
        assertEquals(3000, Rules.prize(m))
        assertEquals(listOf(2, 0, 1, 3), Rules.ranking(m))

        m = table(2)
        m = next(wrong(wrong(m, 0), 1))
        assertEquals(Phase.END, m.phase)
        assertEquals("everyone out: nobody wins", 0, Rules.prize(m))
    }

    @Test
    fun theJokerSavesOnceAndCosts() {
        var m = table(3)
        m = play(m, 0, Rules.jokerMove(m))
        assertEquals("an answer after the joker does not count", m, wrong(m, 0))
        m = wrong(right(m, 1), 2)
        assertNull(m.players[0].out)
        assertEquals(500, Rules.pot(m))
        m = next(m)
        assertEquals("only one each", m, play(m, 0, Rules.jokerMove(m)))

        m = climb(m).let { final -> final.alive.fold(final) { t, i -> play(t, i, Rules.teamMove(t, false)) } }
        assertTrue(m.last)
        assertEquals("not for the last question", m, play(m, 1, Rules.jokerMove(m)))
    }

    @Test
    fun atTheLastQuestionATeamIsSavedByOne() {
        val final = climb(wrong(right(right(table(3), 0), 1), 2).let(::next))
        assertEquals(Phase.FINAL, final.phase)
        fun choose(a: Boolean, b: Boolean) = play(play(final, 0, Rules.teamMove(final, a)), 1, Rules.teamMove(final, b))

        var m = choose(true, true)
        assertTrue(m.last && m.phase == Phase.QUESTION)
        m = next(wrong(right(m, 0), 1))
        assertEquals(listOf(0, 1), m.alive)
        assertEquals(500, Rules.prize(m))

        m = next(wrong(right(choose(true, false), 0), 1))
        assertEquals("one wants to go alone: no team", listOf(0), m.alive)
        assertEquals(2000, Rules.prize(m))

        m = next(wrong(wrong(choose(true, true), 0), 1))
        assertEquals(0, Rules.prize(m))
        assertEquals("who does not choose goes alone", false, Rules.timeUp(play(final, 0, Rules.teamMove(final, true)), random, 0).team)
    }

    @Test
    fun aHundredRivalsFallAsThePercentagesSay() {
        val left = Questions.levels.associateWith { 0 }.toMutableMap()
        repeat(200) {
            var m = table(1, bots = 7)
            assertEquals(100, m.bots)
            while (true) {
                val before = m.bots!!
                m = right(m, 0)
                assertEquals(before, m.bots!! + m.fallen)
                left.merge(m.question!!.level, m.bots, Int::plus)
                if (m.last) break
                m = next(m)
                if (m.phase == Phase.FINAL) m = play(m, 0, Rules.teamMove(m, false))
            }
            assertEquals((100 - m.bots!!) * 1000, Rules.pot(m))
            assertEquals(Rules.pot(m) / (1 + m.bots), Rules.prize(m))
            assertEquals(Phase.END, next(m).phase)
        }
        for ((level, total) in left) assertEquals("$level%", level.toDouble(), total / 200.0, 2.0)

        val lost = next(wrong(table(1, bots = 100), 0))
        assertEquals("alone it ends when you are out", Phase.END, lost.phase)
        assertEquals(Phase.ROOM, Rules.again(lost).phase)
        assertNull(Rules.again(lost).players[0].out)
    }

    @Test
    fun lateOrBrokenMovesChangeNothing() {
        val m = table(2)
        assertEquals("one answer each", right(m, 0), wrong(right(m, 0), 0))
        for (move in listOf(JSONObject(), Rules.answerMove(m, "  "), Rules.teamMove(m, true), Rules.answerMove(m, "x").put("level", 80))) assertEquals("$move", m, play(m, 0, move))
        val room = Match(listOf(Player("Ada")))
        assertEquals(room, play(room, 0, Rules.answerMove(room, "x")))
        val seen = wrong(right(m, 0), 1)
        assertEquals(seen, right(seen, 1))
    }

    @Test
    fun guestsNeverReceiveTheSolutionNorTheAnswersOfTheOthers() {
        val secret = Question(90, "Quale?", listOf("Quella"), "Perché sì")
        val m = right(table(3).copy(question = secret, endsAt = 50_000), 0).let { play(it, 1, Rules.answerMove(it, "Questa")) }
        val sent = encode(m, 1, 20_000).toString()
        assertFalse("Quella" in sent || "Perché" in sent || "id0" in sent || deck[1].text in sent)
        val seen = decode(JSONObject(sent), 1_000)
        assertEquals(31_000, seen.endsAt)
        assertEquals(listOf("•", "Questa", null), seen.players.map { it.answer })

        val open = Rules.timeUp(m, random, 0)
        assertEquals(open.copy(players = open.players.map { it.copy(id = "") }, deck = emptyList()), decode(JSONObject(encode(open, 1, 0).toString()), 0))
        val room = Match(listOf(Player("Ada")))
        assertEquals(room, decode(JSONObject(encode(room, 0, 0).toString()), 0))
    }

    @Test
    fun questionsDoNotComeBackUntilTheyAreAllSeen() {
        var seen = emptySet<String>()
        val asked = List(8) { Questions.draw(seen, random).first().also { seen = Questions.see(seen, it) } }
        assertEquals(8, asked.toSet().map { it.text }.toSet().size)
        assertEquals("the level starts over from the last one seen", setOf(asked.last().text), seen)
        assertNotEquals(asked.last().text, Questions.draw(seen, random).first().text)
    }
}
