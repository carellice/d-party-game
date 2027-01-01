package app.dpartygame.lan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.dpartygame.Ink
import app.dpartygame.Ivory
import app.dpartygame.Vermilion
import app.dpartygame.impostore.Body
import app.dpartygame.impostore.Headline
import app.dpartygame.impostore.Page
import app.dpartygame.impostore.Pawn
import com.flaviocecca.ondalunga.ui.ChunkyButton
import com.flaviocecca.ondalunga.ui.GameDialog
import com.flaviocecca.ondalunga.ui.GameTextField
import com.flaviocecca.ondalunga.ui.GhostButton
import com.flaviocecca.ondalunga.ui.Label
import com.flaviocecca.ondalunga.ui.Panel

/** The colours of a game: its dialogs, its second-rank keys, the bottom of its slots, the keys that are off, and what stands out. */
internal class TableColors(val page: Color, val key: Color, val floor: Color, val quiet: Color, val accent: Color)

@Composable
internal fun Explain(text: String) = Text(text, color = Ivory.copy(alpha = 0.9f), fontSize = 15.sp, lineHeight = 21.sp)

@Composable
internal fun MainButton(text: String, colors: TableColors, enabled: Boolean = true, onClick: () -> Unit) =
    ChunkyButton(text, onClick, color = colors.accent, contentColor = Ink, enabled = enabled, disabledColor = colors.quiet)

/** What the network has to say, over any page. */
@Composable
internal fun TableNotices(vm: TableViewModel<*>, colors: TableColors) {
    vm.notice?.let { text ->
        GameDialog("Un attimo", { vm.notice = null }, { ChunkyButton("Ho capito", { vm.notice = null }, color = colors.accent) }, colors.page) { Explain(text) }
    }
    if (vm.lost) GameDialog(
        "Connessione persa", {}, { ChunkyButton("Esci dalla stanza", vm::quit, color = Vermilion, contentColor = Ivory) }, colors.page,
    ) { Explain("La stanza non risponde. Provo a rientrare da solo: il tuo posto resta lì, come l’hai lasciato.") }
}

@Composable
internal fun LeaveDialog(vm: TableViewModel<*>, colors: TableColors, inRoom: Boolean, solo: Boolean, loss: String, stay: () -> Unit) = GameDialog(
    title = if (inRoom) "Uscire dalla stanza?" else "Lasciare la partita?",
    onDismiss = stay,
    actions = {
        ChunkyButton("Resta", stay, Modifier.weight(1f), color = colors.key, contentColor = Ivory, fontSize = 16.sp)
        ChunkyButton("Esci", vm::quit, Modifier.weight(1f), color = Vermilion, contentColor = Ivory, fontSize = 16.sp)
    },
    color = colors.page,
) {
    Explain(if (solo) loss else if (vm.leads) "La stanza è tua: si chiude per tutti." else "Gli altri continueranno senza di te.")
}

/** The rooms nearby, and a slot for the address of one that does not show. */
@Composable
internal fun RoomFinder(vm: TableViewModel<*>, colors: TableColors) {
    val focus = LocalFocusManager.current
    var address by rememberSaveable { mutableStateOf("") }
    val ready = vm.name.isNotBlank() && !vm.joining
    LifecycleResumeEffect(Unit) {
        vm.rooms.startSearch()
        onPauseOrDispose { vm.rooms.stopSearch() }
    }
    Panel {
        Label("Stanze vicine", color = colors.accent)
        val rooms = vm.rooms.found
        when {
            vm.joining -> Body("Entro nella stanza…", minLines = 2)
            rooms.isEmpty() -> Body("Ne cerco una. Serve la stessa rete Wi-Fi, e qualcuno che tocchi “Crea una stanza”.", minLines = 2)
            else -> for (room in rooms) ChunkyButton(room.serviceName, { vm.enter(room) }, color = colors.key, contentColor = Ivory, enabled = ready, disabledColor = colors.quiet, fontSize = 16.sp)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("Non la vedi? Scrivi il suo indirizzo", Modifier.padding(start = 6.dp), colors.accent)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GameTextField(
                address, { address = it.trim().take(40) }, "", accent = colors.accent, placeholder = "192.168.1.20", showLabel = false,
                floor = colors.floor, modifier = Modifier.weight(1f).semantics { contentDescription = "Indirizzo della stanza" },
            )
            ChunkyButton("Entra", { focus.clearFocus(); vm.enter(address) }, Modifier.weight(0.5f), colors.key, ready && address.isNotEmpty(), Ivory, fontSize = 16.sp, disabledColor = colors.quiet)
        }
    }
}

/** Waiting for the others: [names] are already here, and [rules] is what they are going to play. */
@Composable
internal fun RoomPage(vm: TableViewModel<*>, colors: TableColors, names: List<String>, start: () -> Unit, leave: () -> Unit, rules: @Composable ColumnScope.() -> Unit) {
    val host = names[0]
    Page(footer = {
        if (vm.leads) MainButton(if (names.size > 1) "Inizia" else "Aspetta almeno un altro", colors, names.size > 1, start)
        else Body("Si parte quando $host tocca Inizia.")
        GhostButton(if (vm.leads) "Chiudi la stanza" else "Esci dalla stanza", leave, color = colors.key)
    }) {
        Headline("Stanza di $host")
        vm.address?.let { address ->
            Panel {
                Body("Gli altri scelgono “Più telefoni” e toccano questa stanza. Se non la vedono, scrivono")
                Text(address, color = colors.accent, fontSize = 26.sp, fontWeight = FontWeight.Black)
            }
        }
        Panel {
            Label("Giocatori · ${names.size}", color = colors.accent)
            names.forEachIndexed { i, name ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pawn(i, 34.dp)
                    Text(name, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (i == vm.me) Label("Tu", color = colors.accent)
                }
            }
        }
        rules()
    }
}
