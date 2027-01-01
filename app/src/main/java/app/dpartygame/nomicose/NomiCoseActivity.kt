package app.dpartygame.nomicose

import android.app.Application
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import app.dpartygame.lan.TableViewModel
import app.dpartygame.lan.now
import org.json.JSONObject
import kotlin.random.Random

class NomiCoseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(darkColorScheme()) { NomiCoseApp() } }
    }
}

class NomiCoseViewModel(application: Application) :
    TableViewModel<Match>(application, "nomicose", "_dpartygame._tcp", roomPort = 47811, protocol = 3) {
    var rounds by mutableIntStateOf(prefs.getInt("rounds", 5))
        private set
    var seconds by mutableIntStateOf(prefs.getInt("seconds", 90))
        private set
    var ending by mutableStateOf(Ending.entries.find { it.name == prefs.getString("ending", null) } ?: Ending.FASTEST)
        private set
    var columns by mutableStateOf(prefs.getString("columns", null)?.split("\n") ?: Words.classic)
        private set

    /** What I am writing: kept apart from [match], so the network never gets in the way of the keyboard. */
    var words by mutableStateOf(emptyList<String>())
        private set

    fun configure(
        rounds: Int = this.rounds, seconds: Int = this.seconds, ending: Ending = this.ending, columns: List<String> = this.columns,
    ) {
        this.rounds = rounds
        this.seconds = seconds
        this.ending = ending
        this.columns = columns
        prefs.edit {
            putInt("rounds", rounds)
            putInt("seconds", seconds)
            putString("ending", ending.name)
            putString("columns", columns.joinToString("\n"))
        }
        match?.let { update(it.copy(rounds = rounds, seconds = seconds, ending = ending, columns = columns)) }
    }

    fun playAlone() {
        sitAlone(Match(listOf(Player(name.trim().ifEmpty { "Tu" }), Player("Telefono", cpu = true)), rounds, seconds, ending, columns))
        start()
    }

    fun start() = match?.let { update(Rules.start(it, Random, now())) }
    fun next() = match?.let { update(Rules.next(it, Random, now())) }
    fun again() {
        match?.let { update(Rules.again(it)) }
        if (match?.solo == true) start()
    }

    fun write(column: Int, text: String) {
        words = words.mapIndexed { i, word -> if (i == column) text.take(Rules.WORD_LENGTH) else word }
        play { Rules.wordsMove(it, words) }
    }

    fun stop() = play(Rules::stopMove)
    fun vote(player: Int, column: Int) = play { Rules.voteMove(it, player, column) }
    fun fix(player: Int, column: Int, word: String) = play { Rules.fixMove(it, player, column, word) }

    override fun room(name: String) = Match(listOf(Player(name)), rounds, seconds, ending, columns)
    override fun isRoom(m: Match) = m.phase == Phase.ROOM
    override fun ids(m: Match) = m.players.map { it.id }
    override fun sit(m: Match, name: String, id: String) = m.copy(players = m.players + Player(name, id))
    override fun stand(m: Match, id: String) = m.copy(players = m.players.filter { it.id != id })
    override fun connected(m: Match, id: String, online: Boolean) =
        m.copy(players = m.players.map { if (it.id == id) it.copy(online = online) else it })
    override fun play(m: Match, seat: Int, move: JSONObject) = Rules.play(m, seat, move)
    override fun deadline(m: Match) = m.endsAt.takeIf { m.phase == Phase.WRITE }
    override fun timeUp(m: Match) = Rules.timeUp(m)
    override fun write(m: Match, viewer: Int, now: Long) = encode(m, viewer, now)
    override fun read(json: JSONObject, now: Long) = decode(json, now)

    override fun onShow(old: Match?, next: Match, seat: Int) {
        // a new letter, or a guest coming back: the sheet is the one the host has
        if (next.phase == Phase.WRITE && (old?.phase != Phase.WRITE || old.letters != next.letters)) words = next.players[seat].words
    }

    override fun onBack(m: Match) {
        // what was written without connection
        if (m.phase == Phase.WRITE) play { Rules.wordsMove(it, words) }
    }
}
