package app.dpartygame.unosucento

import android.app.Application
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.core.content.edit
import app.dpartygame.lan.TableViewModel
import app.dpartygame.lan.now
import org.json.JSONObject
import kotlin.random.Random

class UnoSuCentoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(darkColorScheme()) { UnoSuCentoApp() } }
    }
}

class UnoSuCentoViewModel(application: Application) :
    TableViewModel<Match>(application, "unosucento", "_dpg1su100._tcp", roomPort = 47812, protocol = 1) {
    private val seen: Set<String> get() = prefs.getStringSet("seen", null).orEmpty()

    fun playAlone() {
        sitAlone(Match(listOf(Player(name.trim().ifEmpty { "Tu" })), bots = Rules.CROWD))
        start()
    }

    fun start() = match?.let { update(Rules.start(it, Questions.draw(seen, Random), now())) }
    fun next() = match?.let { update(Rules.next(it, now())) }
    fun again() {
        match?.let { update(Rules.again(it)) }
        if (match?.solo == true) start()
    }

    fun answer(text: String) = play { Rules.answerMove(it, text) }
    fun joker() = play(Rules::jokerMove)
    fun team(yes: Boolean) = play { Rules.teamMove(it, yes) }

    override fun room(name: String) = Match(listOf(Player(name)))
    override fun isRoom(m: Match) = m.phase == Phase.ROOM
    override fun ids(m: Match) = m.players.map { it.id }
    override fun sit(m: Match, name: String, id: String) = m.copy(players = m.players + Player(name, id))
    override fun stand(m: Match, id: String) = m.copy(players = m.players.filter { it.id != id })
    override fun connected(m: Match, id: String, online: Boolean) =
        m.copy(players = m.players.map { if (it.id == id) it.copy(online = online) else it })
    override fun play(m: Match, seat: Int, move: JSONObject) = Rules.play(m, seat, move, Random, now())
    override fun deadline(m: Match) = m.endsAt.takeIf { m.phase == Phase.QUESTION || m.phase == Phase.FINAL }
    override fun timeUp(m: Match) = Rules.timeUp(m, Random, now())
    override fun write(m: Match, viewer: Int, now: Long) = encode(m, viewer, now)
    override fun read(json: JSONObject, now: Long) = decode(json, now)

    override fun onShow(old: Match?, next: Match, seat: Int) {
        // also in the rooms of others: what has been played once is no fun again
        val question = next.question?.takeIf { next.phase == Phase.ANSWER && old?.phase != Phase.ANSWER } ?: return
        prefs.edit { putStringSet("seen", Questions.see(seen, question)) }
    }
}
