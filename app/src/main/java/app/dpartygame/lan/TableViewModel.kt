package app.dpartygame.lan

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.net.nsd.NsdServiceInfo
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.dpartygame.clean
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

internal fun now() = SystemClock.elapsedRealtime()

internal const val MAX_PLAYERS = 12
internal const val NAME_LENGTH = 16

/**
 * One table, three ways to sit at it: alone against the phone, hosting a room, or as a guest.
 * Alone and when hosting the match lives here; a guest only shows what the host sends and sends back its moves.
 *
 * [M] is the whole table of a game, which says below what its moves do. Each game has its own [roomPort], fixed so that
 * a room can also be reached by typing only its address, and a [protocol] to raise when its messages change.
 */
abstract class TableViewModel<M : Any>(
    application: Application, key: String, type: String, private val roomPort: Int, private val protocol: Int,
) : AndroidViewModel(application) {
    protected val prefs = application.getSharedPreferences(key, Context.MODE_PRIVATE)
    internal val rooms = Rooms(application, type, roomPort)

    var name by mutableStateOf(prefs.getString("name", "").orEmpty())
        private set
    var lan by mutableStateOf(prefs.getBoolean("lan", false))
        private set

    /** `null` while choosing how to play. */
    var match by mutableStateOf<M?>(null)
        private set
    var me by mutableIntStateOf(0)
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

    // ---- what changes from game to game ----

    /** A table with only the host, waiting for the others. */
    protected abstract fun room(name: String): M
    protected abstract fun isRoom(m: M): Boolean
    /** Who sits at the table, seat by seat. */
    protected abstract fun ids(m: M): List<String>
    protected abstract fun sit(m: M, name: String, id: String): M
    /** Gone before the start: the seat is free again. */
    protected abstract fun stand(m: M, id: String): M
    /** Gone during the match, or back: the seat stays. */
    protected abstract fun connected(m: M, id: String, online: Boolean): M
    /** A move from this phone or from the network: one that is not allowed changes nothing. */
    protected abstract fun play(m: M, seat: Int, move: JSONObject): M
    /** When the table changes by itself with [timeUp], `null` when it waits for someone. */
    protected abstract fun deadline(m: M): Long?
    protected abstract fun timeUp(m: M): M
    /** The table as [viewer] may see it. */
    protected abstract fun write(m: M, viewer: Int, now: Long): JSONObject
    protected abstract fun read(json: JSONObject, now: Long): M
    protected open fun onShow(old: M?, next: M, seat: Int) {}
    /** This guest has found the room again. */
    protected open fun onBack(m: M) {}

    fun rename(text: String) {
        name = text.take(NAME_LENGTH)
        prefs.edit { putString("name", name) }
    }

    fun playInLan(on: Boolean) {
        lan = on
        prefs.edit { putBoolean("lan", on) }
    }

    // ---- alone, or hosting ----

    /** Sits down alone at [table]. */
    protected fun sitAlone(table: M) {
        me = 0
        match = table
    }

    fun openRoom() {
        val here = lanAddress()
        if (here == null) {
            notice = "Collega il telefono al Wi-Fi, oppure accendi l’hotspot e fai collegare gli altri."
            return
        }
        val socket = try {
            ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(roomPort)) }
        } catch (_: IOException) {
            notice = "Non riesco a creare la stanza. Chiudi le altre app e riprova."
            return
        }
        server = socket
        address = here
        me = 0
        match = room(name.trim())
        rooms.announce("Stanza di ${name.trim()}")
        viewModelScope.launch {
            while (true) {
                val guest = try {
                    withContext(Dispatchers.IO) { socket.accept() }
                } catch (_: IOException) {
                    break // the room was closed
                }
                // a few more than the seats, for those who are coming back
                if (connections < MAX_PLAYERS * 2) launch { welcome(Link(guest)) } else runCatching { guest.close() }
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
                else ids(m).indexOf(known).takeIf { it >= 0 }?.let { update(play(m, it, message)) }
            }
        } finally {
            connections--
            val gone = id
            if (gone != null && guests[gone] === link) {
                guests -= gone
                match?.let { update(if (isRoom(it)) stand(it, gone) else connected(it, gone, false)) }
            }
        }
    }

    /** Gives a seat to who knocks, or gives back the one they had; returns their id, `null` when turned away. */
    private fun seat(m: M, link: Link, message: JSONObject): String? {
        val id = message.optString("id").take(64)
        val seated = id in ids(m)
        val no = when {
            message.optString("t") != "join" || id.isEmpty() -> "Non riesco a entrare nella stanza."
            message.optInt("v") != protocol -> "Aggiornate D Party Game: serve la stessa versione su tutti i telefoni."
            seated -> null
            !isRoom(m) -> "La partita è già iniziata. Entra quando finisce."
            ids(m).size >= MAX_PLAYERS -> "La stanza è piena."
            else -> null
        }
        if (no != null) {
            link.end(JSONObject().put("t", "no").put("why", no))
            return null
        }
        guests.put(id, link)?.close()
        val guest = clean(message.optString("name"), NAME_LENGTH).trim().ifEmpty { "Giocatore" }
        val next = if (seated) connected(m, id, true) else sit(m, guest, id)
        update(next)
        link.send(write(next, ids(next).indexOf(id), now()))
        return id
    }

    /** The new table, shown here and sent to the guests. */
    protected fun update(next: M) {
        val old = match ?: return
        if (next == old) return
        show(next, me)
        val end = deadline(next)
        if (end != deadline(old)) {
            timer?.cancel()
            if (end != null) timer = viewModelScope.launch {
                delay(end - now())
                match?.let { if (deadline(it) == end) update(timeUp(it)) }
            }
        }
        for ((id, link) in guests) {
            val seat = ids(next).indexOf(id)
            val news = write(next, seat, 0).toString()
            // what the others are not meant to see is no news for them
            if (news != write(old, ids(old).indexOf(id), 0).toString()) link.send(write(next, seat, now()))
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
        val hello = JSONObject().put("t", "join").put("v", protocol).put("name", name.trim())
            .put("id", Settings.Secure.getString(getApplication<Application>().contentResolver, Settings.Secure.ANDROID_ID))
        visit = viewModelScope.launch {
            var goodbye: String? = null
            while (true) {
                val socket = withContext(Dispatchers.IO) {
                    runCatching { Socket().apply { connect(InetSocketAddress(address, roomPort), 5_000) } }.getOrNull()
                }
                if (socket != null) {
                    val link = Link(socket).also { host = it }
                    link.send(hello)
                    link.listen { message ->
                        when (message.optString("t")) {
                            "state" -> {
                                val table = read(message, now())
                                val seat = message.getInt("you").also { require(it in ids(table).indices) }
                                val back = lost
                                joining = false
                                lost = false
                                show(table, seat)
                                if (back) onBack(table)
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

    private fun show(next: M, seat: Int) {
        onShow(match, next, seat)
        me = seat
        match = next
    }

    protected fun play(move: (M) -> JSONObject) {
        val m = match ?: return
        if (leads) update(play(m, me, move(m))) else host?.send(move(m))
    }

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
}
