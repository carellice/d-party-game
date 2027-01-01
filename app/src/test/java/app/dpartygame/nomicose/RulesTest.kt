package app.dpartygame.nomicose

import app.dpartygame.lan.Link
import app.dpartygame.plain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.random.Random

class RulesTest {
    private val none = listOf("", "", "", "")

    /** A table writing with the letter C. */
    private fun table(vararg words: List<String>, phase: Phase = Phase.REVIEW) =
        Match(words.mapIndexed { i, w -> Player("P$i", "id$i", words = w) }, rounds = 2, phase = phase, letters = "C", endsAt = 50_000)

    @Test
    fun pointsDependOnWhatTheOthersWrote() {
        val m = table(
            listOf("Carlo", "Chiave", "Cane", ""),
            listOf("carlo ", "Cuscino", "", ""),
            listOf("Càrlo", "Borsa", "", ""),
        )
        assertEquals(listOf(listOf(5, 10, 20, 0), listOf(5, 10, 0, 0), listOf(5, 0, 0, 0)), Rules.points(m))
    }

    @Test
    fun wordsMustStartWithTheLetter() {
        assertTrue(Rules.fits("  è un'isola", 'E'))
        assertTrue(Rules.fits("L'Aquila", 'L'))
        assertFalse(Rules.fits("C", 'C'))
        assertFalse(Rules.fits("", 'C'))
        assertFalse(Rules.fits("Asino", 'C'))
    }

    @Test
    fun moreThanHalfOfTheOthersRejectAWord() {
        val full = listOf("Carlo", "Chiave", "Cane", "Como")
        var m = table(full, none, none, none)
        m = Rules.play(m, 0, Rules.voteMove(m, 0, 0))
        assertEquals("nobody votes on their own words", 0, Rules.votesAgainst(m, 0, 0))
        m = Rules.play(m, 1, Rules.voteMove(m, 0, 0))
        assertTrue(Rules.isValid(m, 0, 0))
        m = Rules.play(m, 2, Rules.voteMove(m, 0, 0))
        assertFalse(Rules.isValid(m, 0, 0))
        m = Rules.play(m, 2, Rules.voteMove(m, 0, 0))
        assertTrue("a second tap takes the vote back", Rules.isValid(m, 0, 0))
        assertEquals(1, Rules.votesNeeded(table(full, none), 0))
        assertEquals(2, Rules.votesNeeded(table(full, none, none), 0))
    }

    @Test
    fun aCorrectedWordChangesThePoints() {
        var m = table(listOf("Gatto", "Csaa", "", ""), listOf("Cnae", "Casa", "", ""))
        m = Rules.play(m, 1, Rules.voteMove(m, 0, 1))
        assertEquals(listOf(listOf(0, 0, 0, 0), listOf(20, 20, 0, 0)), Rules.points(m))
        m = Rules.play(m, 1, Rules.fixMove(m, 0, 1, " Casa "))
        assertEquals("Casa", m.players[0].words[1])
        assertTrue("the votes were about the word before", m.votes.isEmpty())
        assertEquals(listOf(listOf(0, 5, 0, 0), listOf(20, 5, 0, 0)), Rules.points(m))
        m = Rules.play(m, 0, Rules.fixMove(m, 0, 0, "Cane"))
        assertEquals("also a slip on the first letter", listOf(10, 5, 0, 0), Rules.points(m)[0])

        m = Rules.play(m, 1, Rules.voteMove(m, 0, 0))
        for (move in listOf(
            Rules.fixMove(m, 0, 0, "Cane"), Rules.fixMove(m, 0, 0, ""), Rules.fixMove(m, 0, 0, "Gatto"),
            Rules.fixMove(m, 0, 2, "Cane"), Rules.fixMove(m, 9, 0, "Cane"), Rules.fixMove(m, 0, -1, "Cane"),
        )) assertEquals("$move", m, Rules.play(m, 0, move))
        val writing = m.copy(phase = Phase.WRITE)
        assertEquals(writing, Rules.play(writing, 0, Rules.fixMove(writing, 0, 0, "Cavallo")))
    }

    @Test
    fun aloneYouJudgeEveryWord() {
        val m = Match(listOf(Player("Tu", words = listOf("Cxx", "", "", "")), Player("Telefono", cpu = true, words = listOf("Carlo", "", "", ""))), phase = Phase.REVIEW, letters = "C")
        assertFalse(Rules.isValid(Rules.play(m, 0, Rules.voteMove(m, 0, 0)), 0, 0))
        assertFalse(Rules.isValid(Rules.play(m, 0, Rules.voteMove(m, 1, 0)), 1, 0))
    }

    @Test
    fun onlyAFullSheetStopsTheOthers() {
        val m = table(listOf("Carlo", "Chiave", "Cane", "Roma"), listOf("Carlo", "Chiave", "Cane", "Como"), phase = Phase.WRITE)
        assertEquals(Phase.WRITE, Rules.play(m, 0, Rules.stopMove(m)).phase)
        assertEquals(Phase.REVIEW, Rules.play(m, 1, Rules.stopMove(m)).phase)
        val timed = m.copy(ending = Ending.TIME)
        assertEquals("only the time ends it", timed, Rules.play(timed, 1, Rules.stopMove(timed)))
    }

    @Test
    fun lateOrBrokenMovesChangeNothing() {
        val m = table(none, none, phase = Phase.WRITE)
        val late = Rules.wordsMove(m, listOf("Carlo", "", "", ""))
        val next = m.copy(letters = "CB")
        assertEquals(next, Rules.play(next, 1, late))
        val review = Rules.timeUp(m)
        assertEquals(review, Rules.play(review, 1, late))
        assertEquals(review, Rules.play(review, 1, Rules.voteMove(review, 9, 0)))
        assertEquals(review, Rules.play(review, 1, Rules.voteMove(review, 0, -1)))
        assertEquals(review, Rules.play(review, 1, JSONObject()))
    }

    @Test
    fun scoresAddUpAndLettersNeverRepeat() {
        var m = Rules.next(table(listOf("Carlo", "", "", ""), none), Random(1), 0)
        assertEquals(listOf(20, 0), m.players.map { it.score })
        assertEquals(Phase.WRITE, m.phase)
        assertTrue(m.players.all { it.words == none } && m.votes.isEmpty())
        m = Rules.next(Rules.timeUp(m), Random(1), 0)
        assertEquals(Phase.END, m.phase)
        assertEquals(Match(m.players.map { it.copy(score = 0, words = emptyList()) }, rounds = 2), Rules.again(m))

        var long = table(none).copy(rounds = 8)
        while (long.phase != Phase.END) long = Rules.next(Rules.timeUp(long), Random(3), 0)
        assertEquals(8, long.letters.toSet().size)
    }

    @Test
    fun guestsNeverReceiveTheWordsOfTheOthersWhileWriting() {
        val m = table(listOf("Carlo", "Chiave", "", ""), listOf("Cesare", "", "", ""), phase = Phase.WRITE).copy(ending = Ending.TIME, columns = listOf("Nomi", "Cose", "Sport", "Regine di cuori"))
        val sent = encode(m, 1, 20_000).toString()
        assertFalse("Carlo" in sent || "id0" in sent || "id1" in sent)
        val seen = decode(JSONObject(sent), 1_000)
        assertEquals(31_000, seen.endsAt)
        assertEquals(listOf("•", "•", "", ""), seen.players[0].words)
        assertEquals("Cesare", seen.players[1].words[0])

        val review = Rules.timeUp(m).let { Rules.play(it, 1, Rules.voteMove(it, 0, 0)) }
        val open = decode(JSONObject(encode(review, 1, 0).toString()), 0)
        assertEquals(review.copy(players = review.players.map { it.copy(id = "") }), open)

        val room = Match(listOf(Player("Ada")), columns = listOf("Sport"))
        assertEquals("nobody has a sheet yet", room, decode(JSONObject(encode(room, 0, 0).toString()), 0))
    }

    @Test
    fun columnsAreChosenAndMadeUp() {
        assertEquals(listOf("Nomi", "Cose", "Animali", "Città"), Words.classic)
        var columns = Rules.addColumn(listOf("Nomi", "Cose"), "  Scuse   per mamma ")
        assertEquals(listOf("Nomi", "Cose", "Scuse per mamma"), columns)
        columns = Rules.addColumn(columns, "città")
        assertEquals("a ready-made one keeps its name and its place", listOf("Nomi", "Cose", "Città", "Scuse per mamma"), columns)
        for (title in listOf("scuse per mamma", "NOMI", " ", "?!")) assertEquals(title, columns, Rules.addColumn(columns, title))
        for (column in Words.columns) columns = Rules.addColumn(columns, column)
        assertEquals(Rules.MAX_COLUMNS, columns.size)

        val m = Rules.start(Match(listOf(Player("Tu"), Player("Telefono", cpu = true)), columns = columns), Random(5), 0)
        assertEquals(List(12) { "" }, m.players[0].words)
        assertTrue(m.players[1].words.count { Rules.fits(it, m.letter) } > 4)
        assertEquals("the phone has no words for a made-up column", "", m.players[1].words.last())
        val full = Rules.play(m, 0, Rules.wordsMove(m, List(12) { "${m.letter}xx" }))
        assertEquals(Phase.WRITE, Rules.play(full, 0, Rules.stopMove(full).put("round", 0)).phase)
        assertEquals(Phase.REVIEW, Rules.play(full, 0, Rules.stopMove(full)).phase)
        assertEquals(12, Rules.points(full)[0].size)
    }

    @Test
    fun thePhoneKnowsWordsForEveryLetter() {
        assertEquals(19, Words.letters.size)
        for ((column, words) in Words.byColumn) {
            assertEquals(column, words.size, words.map(::plain).toSet().size)
            for (word in words) assertTrue("$column: $word", word.length <= Rules.WORD_LENGTH && Words.letters.any { Rules.fits(word, it) })
            val known = Words.letters.map { Words.of(column, it).size }
            if (column in Words.classic) assertTrue("$column $known", known.all { it >= 4 }) else assertTrue("$column $known", known.count { it > 0 } >= 15)
        }
    }

    @Test
    fun aLinkCarriesMessagesAndHangsUpOnNonsense() = runBlocking {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            val near = Link(Socket(server.inetAddress, server.localPort))
            val farSocket = server.accept()
            val far = Link(farSocket)
            val heard = mutableListOf<String>()
            withTimeout(10_000) {
                val listening = async(Dispatchers.Default) { far.listen { heard += it.getString("w") } }
                val hanging = async(Dispatchers.Default) { near.listen {} }
                near.send(JSONObject().put("w", "Forlì"))
                near.end(JSONObject().put("w", "ciao"))
                listening.await()
                hanging.await()
            }
            assertEquals(listOf("Forlì", "ciao"), heard)

            val stranger = Socket(server.inetAddress, server.localPort)
            val link = Link(server.accept())
            stranger.getOutputStream().write("GET / HTTP/1.1\r\n\r\n".toByteArray())
            withTimeout(10_000) { link.listen {} }
            assertEquals(-1, stranger.getInputStream().read())
        }
    }
}
