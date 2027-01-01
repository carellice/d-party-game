package app.dpartygame.nomicose

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.graphics.Color
import android.net.nsd.NsdServiceInfo
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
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
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.random.Random

class NomiCoseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(darkColorScheme()) { NomiCoseApp() } }
    }
}

internal fun now() = SystemClock.elapsedRealtime()

/**
 * One table, three ways to sit at it: alone against the phone, hosting a room, or as a guest.
 * Alone and when hosting the match lives here; a guest only shows what the host sends and sends back its moves.
 */
class NomiCoseViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("nomicose", Context.MODE_PRIVATE)
    internal val rooms = Rooms(application)

    var name by mutableStateOf(prefs.getString("name", "").orEmpty())
        private set
    var lan by mutableStateOf(prefs.getBoolean("lan", false))
        private set
    var rounds by mutableIntStateOf(prefs.getInt("rounds", 5))
        private set
    var seconds by mutableIntStateOf(prefs.getInt("seconds", 90))
        private set
    var ending by mutableStateOf(Ending.entries.find { it.name == prefs.getString("ending", null) } ?: Ending.FASTEST)
        private set
    var columns by mutableStateOf(prefs.getString("columns", null)?.split("\n") ?: Words.classic)
        private set

    /** `null` while choosing how to play. */
    var match by mutableStateOf<Match?>(null)
        private set
    var me by mutableIntStateOf(0)
        private set

    /** What I am writing: kept apart from [match], so the network never gets in the way of the keyboard. */
    var words by mutableStateOf(emptyList<String>())
        private set

    /** The room's address, while hosting. */
    var address by mutableStateOf<String?>(null)
        private set
    var joining by mutableStateOf(false)
        private set
    /** The room does not answer any more, and this guest keeps trying. */
    var lost by mutableStateOf(false)
        private set
    /** Something to tell the player. */
    var notice by mutableStateOf<String?>(null)

    /** Whether this phone decides when to go on. */
    val leads: Boolean get() = visit == null

    private var server: ServerSocket? = null
    private val guests = mutableMapOf<String, Link>()
    private var connections = 0
    private var timer: Job? = null

    private var visit by mutableStateOf<Job?>(null)
    private var host: Link? = null

    fun rename(text: String) {
        name = text.take(Rules.NAME_LENGTH)
        prefs.edit { putString("name", name) }
    }

    fun playInLan(on: Boolean) {
        lan = on
        prefs.edit { putBoolean("lan", on) }
    }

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

    // ---- alone, or hosting ----

    fun playAlone() {
        me = 0
        match = Match(listOf(Player(name.trim().ifEmpty { "Tu" }), Player("Telefono", cpu = true)), rounds, seconds, ending, columns)
        start()
    }

    fun openRoom() {
        val here = lanAddress()
        if (here == null) {
            notice = "Collega il telefono al Wi-Fi, oppure accendi l’hotspot e fai collegare gli altri."
            return
        }
        val socket = try {
            ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(PORT)) }
        } catch (_: IOException) {
            notice = "Non riesco a creare la stanza. Chiudi le altre app e riprova."
            return
        }
        server = socket
        address = here
        me = 0
        match = Match(listOf(Player(name.trim())), rounds, seconds, ending, columns)
        rooms.announce("Stanza di ${name.trim()}")
        viewModelScope.launch {
            while (true) {
                val guest = try {
                    withContext(Dispatchers.IO) { socket.accept() }
                } catch (_: IOException) {
                    break // the room was closed
                }
                // a few more than the seats, for those who are coming back
                if (connections < Rules.MAX_PLAYERS * 2) launch { welcome(Link(guest)) } else runCatching { guest.close() }
            }
        }
    }

    private suspend fun welcome(link: Link) {
        connections++
        var id: String? = null
        try {
            link.listen { message ->
                val known = id
                val m = match
                if (m == null) link.close()
                else if (known == null) id = seat(m, link, message)
                else m.players.indexOfFirst { it.id == known }.takeIf { it >= 0 }?.let { update(Rules.play(m, it, message)) }
            }
        } finally {
            connections--
            val gone = id
            if (gone != null && guests[gone] === link) {
                guests -= gone
                match?.let { m ->
                    update(
                        if (m.phase == Phase.ROOM) m.copy(players = m.players.filter { it.id != gone })
                        else m.copy(players = m.players.map { if (it.id == gone) it.copy(online = false) else it })
                    )
                }
            }
        }
    }

    /** Gives a seat to who knocks, or gives back the one they had; returns their id, `null` when turned away. */
    private fun seat(m: Match, link: Link, message: JSONObject): String? {
        val id = message.optString("id").take(64)
        val seated = m.players.any { it.id == id }
        val no = when {
            message.optString("t") != "join" || id.isEmpty() -> "Non riesco a entrare nella stanza."
            message.optInt("v") != PROTOCOL -> "Aggiornate D Party Game: serve la stessa versione su tutti i telefoni."
            seated -> null
            m.phase != Phase.ROOM -> "La partita è già iniziata. Entra quando finisce."
            m.players.size >= Rules.MAX_PLAYERS -> "La stanza è piena."
            else -> null
        }
        if (no != null) {
            link.end(JSONObject().put("t", "no").put("why", no))
            return null
        }
        guests.put(id, link)?.close()
        val guest = Rules.clean(message.optString("name"), Rules.NAME_LENGTH).trim().ifEmpty { "Giocatore" }
        val next = m.copy(players = if (seated) m.players.map { if (it.id == id) it.copy(online = true) else it } else m.players + Player(guest, id))
        update(next)
        link.send(encode(next, next.players.indexOfFirst { it.id == id }, now()))
        return id
    }

    fun start() = match?.let { update(Rules.start(it, Random, now())) }
    fun next() = match?.let { update(Rules.next(it, Random, now())) }
    fun again() {
        match?.let { update(Rules.again(it)) }
        if (match?.solo == true) start()
    }

    /** The new table, shown here and sent to the guests. */
    private fun update(next: Match) {
        val old = match ?: return
        if (next == old) return
        show(next, me)
        if (next.phase == Phase.WRITE && next.letters != old.letters) {
            timer?.cancel()
            timer = viewModelScope.launch {
                delay(next.endsAt - now())
                match?.let { if (it.letters == next.letters) update(Rules.timeUp(it)) }
            }
        }
        for ((id, link) in guests) {
            val seat = next.players.indexOfFirst { it.id == id }
            val news = encode(next, seat, 0).toString()
            // while the others write only the number of words shows: most keystrokes are no news
            if (news != encode(old, old.players.indexOfFirst { it.id == id }, 0).toString()) link.send(encode(next, seat, now()))
        }
    }

    // ---- guest ----

    internal fun enter(room: NsdServiceInfo) {
        joining = true
        rooms.locate(room) { found ->
            if (!joining) return@locate
            if (found != null) enter(found)
            else {
                joining = false
                notice = "La stanza non risponde. Prova a scrivere il suo indirizzo."
            }
        }
    }

    @SuppressLint("HardwareIds") // only to find one's seat again: it goes to the host's phone and nowhere else
    fun enter(address: String) {
        joining = true
        val hello = JSONObject().put("t", "join").put("v", PROTOCOL).put("name", name.trim())
            .put("id", Settings.Secure.getString(getApplication<Application>().contentResolver, Settings.Secure.ANDROID_ID))
        visit = viewModelScope.launch {
            var goodbye: String? = null
            while (true) {
                val socket = withContext(Dispatchers.IO) {
                    runCatching { Socket().apply { connect(InetSocketAddress(address, PORT), 5_000) } }.getOrNull()
                }
                if (socket != null) {
                    val link = Link(socket).also { host = it }
                    link.send(hello)
                    link.listen { message ->
                        when (message.optString("t")) {
                            "state" -> {
                                val table = decode(message, now())
                                val seat = message.getInt("you").also { require(it in table.players.indices) }
                                val back = lost
                                joining = false
                                lost = false
                                show(table, seat)
                                // what was written without connection
                                if (back && table.phase == Phase.WRITE) play { Rules.wordsMove(it, words) }
                            }
                            "no" -> goodbye = message.getString("why")
                            "bye" -> goodbye = "La stanza è stata chiusa."
                        }
                    }
                }
                if (goodbye != null || match == null) break
                lost = true
                delay(2_000)
            }
            notice = goodbye ?: "Non trovo nessuna stanza a questo indirizzo. Controllate di essere tutti sulla stessa rete Wi-Fi."
            quit()
        }
    }

    // ---- everyone ----

    private fun show(next: Match, seat: Int) {
        val old = match
        // a new letter, or a guest coming back: the sheet is the one the host has
        if (next.phase == Phase.WRITE && (old?.phase != Phase.WRITE || old.letters != next.letters)) words = next.players[seat].words
        me = seat
        match = next
    }

    private fun play(move: (Match) -> JSONObject) {
        val m = match ?: return
        if (leads) update(Rules.play(m, me, move(m))) else host?.send(move(m))
    }

    fun write(column: Int, text: String) {
        words = words.mapIndexed { i, word -> if (i == column) text.take(Rules.WORD_LENGTH) else word }
        play { Rules.wordsMove(it, words) }
    }

    fun stop() = play(Rules::stopMove)
    fun vote(player: Int, column: Int) = play { Rules.voteMove(it, player, column) }
    fun fix(player: Int, column: Int, word: String) = play { Rules.fixMove(it, player, column, word) }

    /** Leaves the table; when hosting, the room closes for everyone. */
    fun quit() {
        timer?.cancel()
        rooms.hide()
        runCatching { server?.close() }
        server = null
        val leaving = guests.values.toList()
        guests.clear()
        leaving.forEach { it.end(JSONObject().put("t", "bye")) }
        val trip = visit
        visit = null
        host?.close()
        host = null
        joining = false
        lost = false
        address = null
        match = null
        trip?.cancel()
    }

    override fun onCleared() {
        rooms.stopSearch()
        guests.values.forEach { it.close() }
        quit()
    }

    private companion object {
        /** To raise when the messages between phones change. */
        const val PROTOCOL = 3
    }
}
