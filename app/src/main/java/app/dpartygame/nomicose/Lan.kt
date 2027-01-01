package app.dpartygame.nomicose

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.io.Reader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.Socket

/** Fixed, so that a room can also be reached by typing only its address. */
internal const val PORT = 47811

private const val BEAT_MS = 4_000L
private const val SILENCE_MS = 15_000
private const val LONGEST_LINE = 64 * 1024

/** A connection between two phones: one JSON object per line. Empty lines only say "still here". */
internal class Link(private val socket: Socket) {
    private val outbox = Channel<String>(Channel.UNLIMITED)

    fun send(message: JSONObject) {
        outbox.trySend(message.toString())
    }

    /** Sends a last message, then hangs up. */
    fun end(message: JSONObject) {
        send(message)
        outbox.close()
    }

    fun close() {
        outbox.close()
        runCatching { socket.close() }
    }

    /** Hands over every message, on the caller's thread, until the connection ends. */
    suspend fun listen(onMessage: (JSONObject) -> Unit) = coroutineScope {
        val writer = launch(Dispatchers.IO) {
            try {
                val out = socket.getOutputStream().writer()
                for (line in outbox) {
                    out.write(line + "\n")
                    out.flush()
                }
            } catch (_: IOException) {
            } finally {
                runCatching { socket.close() }
            }
        }
        val beat = launch { while (true) { delay(BEAT_MS); outbox.trySend("") } }
        try {
            val input = withContext(Dispatchers.IO) {
                socket.soTimeout = SILENCE_MS
                socket.tcpNoDelay = true
                socket.getInputStream().bufferedReader()
            }
            while (true) {
                val line = withContext(Dispatchers.IO) { input.line() } ?: break
                if (line.isNotEmpty()) onMessage(JSONObject(line))
            }
        } catch (_: IOException) { // gone, or silent for too long
        } catch (_: JSONException) { // not one of ours
        } catch (_: IllegalArgumentException) {
        } finally {
            close()
            beat.cancel()
            writer.cancel()
        }
    }

    /** Like readLine, but a stranger on the network cannot fill the memory. */
    private fun Reader.line(): String? {
        val text = StringBuilder()
        while (true) {
            val c = read()
            if (c < 0) return null
            if (c == '\n'.code) return text.toString()
            if (text.length == LONGEST_LINE) throw IOException("Riga troppo lunga")
            text.append(c.toChar())
        }
    }
}

/** This phone's address on the Wi-Fi or on its own hotspot; a VPN is point to point and does not count. */
internal fun lanAddress(): String? = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback && !it.isPointToPoint }
        // mobile data may have a private address too
        .sortedByDescending { Regex("wlan|ap|eth").containsMatchIn(it.name) }
        .flatMap { it.inetAddresses.toList() }
        .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
}.getOrNull()

/** Rooms announced on the local network (mDNS). Where the router blocks it, the address still works. */
internal class Rooms(context: Context) {
    private val nsd = context.getSystemService(NsdManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var announcement: NsdManager.RegistrationListener? = null
    private var search: NsdManager.DiscoveryListener? = null

    var found by mutableStateOf(emptyList<NsdServiceInfo>())
        private set

    fun announce(name: String) {
        val room = NsdServiceInfo().apply { serviceName = name; serviceType = TYPE; port = PORT }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {}
            override fun onRegistrationFailed(info: NsdServiceInfo, error: Int) {}
            override fun onServiceUnregistered(info: NsdServiceInfo) {}
            override fun onUnregistrationFailed(info: NsdServiceInfo, error: Int) {}
        }
        if (runCatching { nsd.registerService(room, NsdManager.PROTOCOL_DNS_SD, listener) }.isSuccess) announcement = listener
    }

    fun hide() {
        announcement?.let { runCatching { nsd.unregisterService(it) } }
        announcement = null
    }

    fun startSearch() {
        stopSearch()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) = change(this) { rooms -> rooms.filter { it.serviceName != info.serviceName } + info }
            override fun onServiceLost(info: NsdServiceInfo) = change(this) { rooms -> rooms.filter { it.serviceName != info.serviceName } }
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onStartDiscoveryFailed(type: String, error: Int) {}
            override fun onStopDiscoveryFailed(type: String, error: Int) {}
        }
        if (runCatching { nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }.isSuccess) search = listener
    }

    fun stopSearch() {
        search?.let { runCatching { nsd.stopServiceDiscovery(it) } }
        search = null
        found = emptyList()
    }

    private fun change(from: NsdManager.DiscoveryListener, edit: (List<NsdServiceInfo>) -> List<NsdServiceInfo>) {
        main.post { if (search === from) found = edit(found) }
    }

    /** Asks the network for the address of a room, `null` when it does not answer. */
    @Suppress("DEPRECATION") // its replacement needs Android 14
    fun locate(room: NsdServiceInfo, onResult: (String?) -> Unit) {
        val listener = object : NsdManager.ResolveListener {
            override fun onServiceResolved(info: NsdServiceInfo) {
                val address = (if (Build.VERSION.SDK_INT >= 34) info.hostAddresses.firstOrNull { it is Inet4Address } else null) ?: info.host
                main.post { onResult(address?.hostAddress) }
            }
            override fun onResolveFailed(info: NsdServiceInfo, error: Int) { main.post { onResult(null) } }
        }
        runCatching { nsd.resolveService(room, listener) }.onFailure { onResult(null) }
    }

    private companion object {
        const val TYPE = "_dpartygame._tcp"
    }
}
