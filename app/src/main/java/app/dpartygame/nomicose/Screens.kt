package app.dpartygame.nomicose

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.dpartygame.Art
import app.dpartygame.Ink
import app.dpartygame.Ivory
import app.dpartygame.Vermilion
import app.dpartygame.impostore.Body
import app.dpartygame.impostore.Headline
import app.dpartygame.impostore.Page
import app.dpartygame.impostore.Pawn
import app.dpartygame.notepad
import com.flaviocecca.ondalunga.LocalSfx
import com.flaviocecca.ondalunga.SettingsStore
import com.flaviocecca.ondalunga.Sfx
import com.flaviocecca.ondalunga.Sound
import com.flaviocecca.ondalunga.ui.ChunkyButton
import com.flaviocecca.ondalunga.ui.GameDialog
import com.flaviocecca.ondalunga.ui.GameTextField
import com.flaviocecca.ondalunga.ui.GhostButton
import com.flaviocecca.ondalunga.ui.Label
import com.flaviocecca.ondalunga.ui.LogoInk
import com.flaviocecca.ondalunga.ui.LogoWord
import com.flaviocecca.ondalunga.ui.Panel
import com.flaviocecca.ondalunga.ui.PushKey
import com.flaviocecca.ondalunga.ui.Raised
import com.flaviocecca.ondalunga.ui.RoundIconButton
import com.flaviocecca.ondalunga.ui.Toggle
import kotlinx.coroutines.delay
import kotlin.math.pow

private val Sea = Color(0xFF14607A)
private val SeaKey = Color(0xFF2A7E99)
private val SeaDark = Color(0xFF06303F)
private val Quiet = Color(0xFF2B5666)
private val Chalk = Color(0xFFFFD65C)
private val TitleInk = LogoInk(listOf(Color.White, Ivory, Chalk), Color(0xFF7A3E0A))

/** Squared exercise-book paper, in the blue of its cover. */
private fun Modifier.squaredPaper(): Modifier = drawBehind {
    drawRect(Brush.radialGradient(listOf(Color(0xFF23809C), Sea, SeaDark), Offset(size.width / 2f, size.height * 0.3f), size.height * 0.85f))
    val gap = 24.dp.toPx()
    val line = Color.White.copy(alpha = 0.045f)
    var x = gap / 2
    while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()); x += gap }
    var y = gap / 2
    while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += gap }
}

@Composable
fun NomiCoseApp(vm: NomiCoseViewModel = viewModel()) {
    val context = LocalContext.current.applicationContext
    val sfx = remember { SettingsStore(context).let { store -> Sfx(context) { store.value } } }
    DisposableEffect(Unit) { onDispose { sfx.release() } }
    // at least four fields must fit above the keyboard: cap very large system fonts
    val density = LocalDensity.current
    val gameDensity = Density(density.density, density.fontScale.coerceAtMost(1.15f))
    Box(Modifier.fillMaxSize().squaredPaper()) {
        CompositionLocalProvider(
            LocalContentColor provides Ivory,
            LocalSfx provides sfx,
            LocalDensity provides gameDensity,
        ) {
            AnimatedContent(
                targetState = vm.match,
                contentKey = { it?.letters to it?.phase },
                transitionSpec = { fadeIn(tween(260, 90)) togetherWith fadeOut(tween(120)) },
                label = "phase",
            ) { match ->
                if (match == null) SetupPage(vm) else MatchPage(match, vm)
            }
            vm.notice?.let { text ->
                GameDialog("Un attimo", { vm.notice = null }, { ChunkyButton("Ho capito", { vm.notice = null }, color = Chalk) }, Sea) { Explain(text) }
            }
            if (vm.lost) GameDialog(
                "Connessione persa", {}, { ChunkyButton("Esci dalla stanza", vm::quit, color = Vermilion, contentColor = Ivory) }, Sea,
            ) { Explain("La stanza non risponde. Provo a rientrare da solo: il tuo posto e i tuoi punti restano lì.") }
        }
    }
}

@Composable
private fun Explain(text: String) = Text(text, color = Ivory.copy(alpha = 0.9f), fontSize = 15.sp, lineHeight = 21.sp)

@Composable
private fun MainButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    ChunkyButton(text, onClick, color = Chalk, contentColor = Ink, enabled = enabled, disabledColor = Quiet)

/** The letter in play on a wooden tile. */
@Composable
private fun Tile(letter: Char, size: Dp, modifier: Modifier = Modifier) = Raised(Ivory, modifier.size(size, size + 6.dp)) {
    Text(
        letter.toString(), Modifier.align(Alignment.Center), color = Vermilion,
        fontSize = (size.value * 0.62f).sp, lineHeight = (size.value * 0.7f).sp, fontWeight = FontWeight.Black,
    )
}

// ---------------------------------------------------------------------------------------
// Choosing how to play
// ---------------------------------------------------------------------------------------

@Composable
private fun SetupPage(vm: NomiCoseViewModel) {
    val activity = LocalActivity.current
    val focus = LocalFocusManager.current
    var rules by rememberSaveable { mutableStateOf(false) }
    var address by rememberSaveable { mutableStateOf("") }
    if (rules) RulesDialog { rules = false }
    val ready = vm.name.isNotBlank() && !vm.joining

    Page(footer = {
        if (vm.lan) MainButton(if (vm.name.isBlank()) "Prima scrivi il tuo nome" else "Crea una stanza", ready) { focus.clearFocus(); vm.openRoom() }
        else MainButton("Gioca") { focus.clearFocus(); vm.playAlone() }
    }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            RoundIconButton("←", "Torna a D Party Game", { activity?.finish() }, SeaKey)
            Art(Modifier.size(124.dp, 94.dp), 100f, 76f) { notepad(0f) }
            RoundIconButton("?", "Come si gioca", { rules = true }, SeaKey)
        }
        val intro = remember { Animatable(0f) }
        LaunchedEffect(Unit) { intro.animateTo(1f, tween(1100, easing = LinearEasing)) }
        Column(
            Modifier.clearAndSetSemantics { contentDescription = "Nomi, Cose, Animali e Città" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LogoWord("NOMI COSE", 0, TitleInk, 0f, intro.value, 0.66f)
            LogoWord("ANIMALI", 2, TitleInk, 0f, intro.value, 0.66f)
            LogoWord("CITTÀ", 4, TitleInk, 0f, intro.value, 0.66f)
        }
        GameTextField(vm.name, vm::rename, "Il tuo nome", accent = Chalk, placeholder = "Come ti chiami?", floor = SeaDark)
        Toggle(listOf(false to "Da solo", true to "Più telefoni"), vm.lan, vm::playInLan, Chalk, SeaDark)
        if (!vm.lan) {
            Options(vm)
            Body("Contro il telefono: trova più parole di lui.")
        } else {
            NearbyRooms(vm, ready)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Label("Non la vedi? Scrivi il suo indirizzo", Modifier.padding(start = 6.dp), Chalk)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    GameTextField(
                        address, { address = it.trim().take(40) }, "", accent = Chalk, placeholder = "192.168.1.20", showLabel = false,
                        floor = SeaDark, modifier = Modifier.weight(1f).semantics { contentDescription = "Indirizzo della stanza" },
                    )
                    ChunkyButton("Entra", { focus.clearFocus(); vm.enter(address) }, Modifier.weight(0.5f), SeaKey, ready && address.isNotEmpty(), Ivory, fontSize = 16.sp, disabledColor = Quiet)
                }
            }
        }
    }
}

@Composable
private fun NearbyRooms(vm: NomiCoseViewModel, ready: Boolean) {
    LifecycleResumeEffect(Unit) {
        vm.rooms.startSearch()
        onPauseOrDispose { vm.rooms.stopSearch() }
    }
    Panel {
        Label("Stanze vicine", color = Chalk)
        val rooms = vm.rooms.found
        when {
            vm.joining -> Body("Entro nella stanza…", minLines = 2)
            rooms.isEmpty() -> Body("Ne cerco una. Serve la stessa rete Wi-Fi, e qualcuno che tocchi “Crea una stanza”.", minLines = 2)
            else -> for (room in rooms) ChunkyButton(room.serviceName, { vm.enter(room) }, color = SeaKey, contentColor = Ivory, enabled = ready, disabledColor = Quiet, fontSize = 16.sp)
        }
    }
}

@Composable
private fun Options(vm: NomiCoseViewModel) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) ColumnsDialog(vm) { choosing = false }
    Columns(vm.columns) {
        GhostButton("Scegli le colonne", { choosing = true }, Modifier.padding(top = 8.dp), SeaKey)
    }
    Label("Quante lettere", Modifier.padding(start = 6.dp), Chalk)
    Toggle(listOf(3, 5, 8).map { it to "$it" }, vm.rounds, { vm.configure(rounds = it) }, Chalk, SeaDark)
    Label("Tempo per lettera", Modifier.padding(start = 6.dp), Chalk)
    Toggle(listOf(60, 90, 120, 180).map { it to "$it s" }, vm.seconds, { vm.configure(seconds = it) }, Chalk, SeaDark)
    Label("Il turno finisce", Modifier.padding(start = 6.dp), Chalk)
    Toggle(listOf(Ending.FASTEST to "Col più veloce", Ending.TIME to "A tempo"), vm.ending, { vm.configure(ending = it) }, Chalk, SeaDark)
    Body(vm.ending.explained, minLines = 3)
}

/** What is to be written, for who chooses it and for who is waiting to start. */
@Composable
private fun Columns(columns: List<String>, action: @Composable () -> Unit = {}) = Panel {
    Label("Colonne · ${columns.size}", color = Chalk)
    Body(columns.joinToString(" · "))
    action()
}

@Composable
private fun ColumnsDialog(vm: NomiCoseViewModel, onClose: () -> Unit) = GameDialog(
    title = "Colonne · ${vm.columns.size}",
    onDismiss = onClose,
    actions = { ChunkyButton("Fatto", onClose, color = Chalk) },
    color = Sea,
) {
    var mine by rememberSaveable { mutableStateOf("") }
    val full = vm.columns.size >= Rules.MAX_COLUMNS
    if (full) Explain("Sono ${Rules.MAX_COLUMNS}, il massimo. Togline una per metterne un’altra.")
    else {
        Explain("Tocca quelle su cui giocare, fino a ${Rules.MAX_COLUMNS}, o inventane una." + if (vm.lan) "" else " Nelle tue il telefono non sa rispondere.")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GameTextField(
                mine, { mine = it.take(Rules.COLUMN_LENGTH) }, "", accent = Chalk, placeholder = "Una tua colonna", showLabel = false,
                floor = SeaDark, modifier = Modifier.weight(1f).semantics { contentDescription = "Una tua colonna" },
            )
            RoundIconButton("＋", "Aggiungi la colonna", { vm.configure(columns = Rules.addColumn(vm.columns, mine)); mine = "" }, SeaKey)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (column in vm.columns - Words.columns.toSet() + Words.columns) {
            val on = column in vm.columns
            PushKey(
                { vm.configure(columns = if (on) vm.columns - column else Rules.addColumn(vm.columns, column)) },
                if (on) Chalk else if (full) Quiet else SeaKey, Modifier.semantics { selected = on }, depth = 4.dp, shape = RoundedCornerShape(14.dp),
                // one column always stays: there must be something to write
                enabled = if (on) vm.columns.size > 1 else !full,
            ) {
                Text(
                    column, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), color = if (on) Ink else Ivory.copy(alpha = if (full) 0.5f else 1f),
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private val Ending.explained: String
    get() = when (this) {
        Ending.FASTEST -> "Chi riempie tutto per primo tocca Stop! e si fermano tutti. Se nessuno ci riesce, decide il tempo."
        Ending.TIME -> "Si scrive fino all’ultimo secondo: nessuno può fermare gli altri."
    }

@Composable
private fun RulesDialog(onClose: () -> Unit) = GameDialog(
    title = "Come si gioca",
    onDismiss = onClose,
    actions = { ChunkyButton("Ho capito", onClose, color = Chalk) },
    color = Sea,
) {
    for ((title, text) in listOf(
        "La lettera" to "Esce una lettera. Scrivi un nome, una cosa, un animale e una città che iniziano così.",
        "Le colonne" to "Puoi cambiarle: ce ne sono ${Words.columns.size} pronte, più quelle che inventi tu. Se ne giocano da 1 a ${Rules.MAX_COLUMNS}.",
        "Stop!" to "Chi ha finito tocca Stop! e tutti posano la penna. Altrimenti decide il tempo. Se preferite, scegliete “A tempo”: si scrive fino all’ultimo secondo.",
        "I punti" to "${Rules.UNIQUE} punti per una parola che hai solo tu, ${Rules.SHARED} se l’ha scritta anche un altro, ${Rules.ALONE} se sei l’unico ad averne trovata una.",
        "Non vale!" to "Una parola non convince? Tocca ✕. Se più di metà degli altri è d’accordo, non vale. Da solo fai tu da giudice.",
        "Errori di battitura" to "A fine turno chiunque può toccare una parola e correggerla: i punti si ricalcolano. Chi non ha scritto niente non può aggiungere parole.",
        "Giù il telefono" to "Se giocate “A tempo” e hai finito, tocca 🙈 in alto: le tue parole diventano puntini e nessuno le copia.",
        "Più telefoni" to "Uno crea la stanza, gli altri la toccano nell’elenco: da 2 a ${Rules.MAX_PLAYERS}, sulla stessa rete Wi-Fi e con l’app installata.",
    )) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Chalk, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Explain(text)
        }
    }
}

// ---------------------------------------------------------------------------------------
// At the table
// ---------------------------------------------------------------------------------------

@Composable
private fun MatchPage(m: Match, vm: NomiCoseViewModel) {
    var leaving by remember { mutableStateOf(false) }
    val view = LocalView.current
    // thinking without touching the screen must not turn it off and drop the connection
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    BackHandler { if (m.phase == Phase.END && m.solo) vm.quit() else leaving = true }
    if (leaving) GameDialog(
        title = if (m.phase == Phase.ROOM) "Uscire dalla stanza?" else "Lasciare la partita?",
        onDismiss = { leaving = false },
        actions = {
            ChunkyButton("Resta", { leaving = false }, Modifier.weight(1f), color = SeaKey, contentColor = Ivory, fontSize = 16.sp)
            ChunkyButton("Esci", vm::quit, Modifier.weight(1f), color = Vermilion, contentColor = Ivory, fontSize = 16.sp)
        },
        color = Sea,
    ) {
        Explain(if (m.solo) "I punti andranno persi." else if (vm.leads) "La stanza è tua: si chiude per tutti." else "Gli altri continueranno senza di te.")
    }
    when (m.phase) {
        Phase.ROOM -> RoomPage(m, vm) { leaving = true }
        Phase.WRITE -> WritePage(m, vm)
        Phase.REVIEW -> ReviewPage(m, vm)
        Phase.END -> EndPage(m, vm) { if (m.solo) vm.quit() else leaving = true }
    }
}

@Composable
private fun RoomPage(m: Match, vm: NomiCoseViewModel, leave: () -> Unit) {
    val host = m.players[0].name
    Page(footer = {
        if (vm.leads) MainButton(if (m.players.size > 1) "Inizia" else "Aspetta almeno un altro", m.players.size > 1) { vm.start() }
        else Body("Si parte quando $host tocca Inizia.")
        GhostButton(if (vm.leads) "Chiudi la stanza" else "Esci dalla stanza", leave, color = SeaKey)
    }) {
        Headline("Stanza di $host")
        vm.address?.let { address ->
            Panel {
                Body("Gli altri scelgono “Più telefoni” e toccano questa stanza. Se non la vedono, scrivono")
                Text(address, color = Chalk, fontSize = 26.sp, fontWeight = FontWeight.Black)
            }
        }
        Panel {
            Label("Giocatori · ${m.players.size}", color = Chalk)
            m.players.forEachIndexed { i, p ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pawn(i, 34.dp)
                    Text(p.name, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (i == vm.me) Label("Tu", color = Chalk)
                }
            }
        }
        if (vm.leads) Options(vm) else {
            Columns(m.columns)
            Body("${m.rounds} lettere, ${m.seconds} secondi per lettera. ${m.ending.explained}")
        }
    }
}

@Composable
private fun WritePage(m: Match, vm: NomiCoseViewModel) {
    var left by remember { mutableLongStateOf(m.endsAt - now()) }
    LaunchedEffect(m.endsAt) { while (true) { left = m.endsAt - now(); delay(100) } }
    if (left > m.seconds * 1000L) return DrawPage(m, left - m.seconds * 1000L)

    val sfx = LocalSfx.current
    val seconds = (left.coerceAtLeast(0) + 999) / 1000
    LaunchedEffect(seconds) { if (seconds in 1..10) sfx?.play(Sound.TICK) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    val done = vm.words.all { Rules.fits(it, m.letter) }
    val focus = LocalFocusManager.current
    var hidden by rememberSaveable { mutableStateOf(false) }

    Page(footer = {
        if (m.ending == Ending.TIME) Body("Si scrive fino allo scadere del tempo.")
        else MainButton(if (done) "Stop!" else "Riempi tutto per dire Stop!", done, vm::stop)
    }, header = {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(m.letter, 60.dp)
            Column(Modifier.weight(1f)) {
                Label("Lettera ${m.letters.length} di ${m.rounds}", color = Chalk)
                if (!m.solo) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    m.players.forEachIndexed { i, p ->
                        if (i != vm.me) Row(
                            Modifier.alpha(if (p.online) 1f else 0.4f).clearAndSetSemantics { contentDescription = "${p.name}: ${p.words.count(String::isNotBlank)} su ${m.columns.size}" },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Pawn(i, 26.dp)
                            Text("${p.words.count(String::isNotBlank)}/${m.columns.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            // who stops early lays the phone on the table, in sight of the others
            if (m.ending == Ending.TIME) RoundIconButton(
                "🙈", if (hidden) "Mostra le parole" else "Nascondi le parole", { hidden = !hidden; focus.clearFocus() }, if (hidden) Vermilion else SeaKey,
            )
            Text(
                "$seconds", Modifier.semantics { contentDescription = "$seconds secondi" },
                color = if (seconds <= 10) Color(0xFFFF8A7A) else Ivory, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black,
            )
        }
    }) {
        // close together: as many as possible must stay above the keyboard
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            m.columns.forEachIndexed { i, column ->
                val word = vm.words.getOrElse(i) { "" }
                val wrong = word.length > 1 && !Rules.fits(word, m.letter)
                GameTextField(
                    word, { vm.write(i, it) }, if (wrong) "$column · deve iniziare per ${m.letter}" else column,
                    accent = if (wrong) Color(0xFFFF8A7A) else Chalk, placeholder = "${m.letter}…", floor = SeaDark,
                    hidden = hidden, next = i < m.columns.lastIndex,
                    modifier = if (i == 0) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
    }
}

/** Thirteen heartbeats, closer and stronger each time: they last the two seconds in which the letters run. */
private val BeatTimes = LongArray(26) { if (it % 2 == 0) (300 * 0.8.pow(it / 2)).toLong() else 45 }
private val BeatStrengths = IntArray(26) { if (it % 2 == 0) 0 else 50 + it * 8 }

/** Letters run on the tile, then the one in play stays. */
@Composable
private fun DrawPage(m: Match, left: Long) {
    val sfx = LocalSfx.current
    val out = left < 1000
    val pop = remember { Animatable(1f) }
    LaunchedEffect(left / 100) { if (!out) sfx?.tick() }
    DisposableEffect(Unit) { onDispose { sfx?.stopVibrating() } }
    LaunchedEffect(out) { if (out) sfx?.vibrate(longArrayOf(0, 350), intArrayOf(0, 255)) else sfx?.vibrate(BeatTimes, BeatStrengths) }
    LaunchedEffect(out) { if (out) { sfx?.play(Sound.BULLSEYE); pop.snapTo(1.35f); pop.animateTo(1f, spring(0.4f, 300f)) } }
    Column(
        Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label("Lettera ${m.letters.length} di ${m.rounds}", color = Chalk)
        Tile(
            if (out) m.letter else Words.letters.elementAt((left / 100 * 7 % Words.letters.size).toInt()), 190.dp,
            Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clearAndSetSemantics {
                contentDescription = if (out) "Lettera ${m.letter}" else "Estraggo la lettera"
                liveRegion = LiveRegionMode.Assertive
            },
        )
        Headline(if (out) "Via!" else "Che lettera esce?")
    }
}

@Composable
private fun ReviewPage(m: Match, vm: NomiCoseViewModel) {
    val points = Rules.points(m)
    val sfx = LocalSfx.current
    LaunchedEffect(Unit) { sfx?.play(Sound.GOOD) }
    Page(footer = {
        if (vm.leads) MainButton(if (m.letters.length < m.rounds) "Prossima lettera" else "Classifica finale") { vm.next() }
        else Body("Quando siete d’accordo, ${m.players[0].name} va avanti.")
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(m.letter, 52.dp)
            Headline("Giù le penne!")
        }
        Body(if (m.solo) "Fai tu da giudice: tocca ✕ sulle parole che non valgono." else "Una parola non vi convince? Toccate ✕.")
        Body("Un errore di battitura? " + if (m.solo) "Tocca la parola e correggila." else "Toccate la parola e correggetela.")
        m.columns.forEachIndexed { c, column ->
            Panel {
                Label(column, color = Chalk)
                m.players.forEachIndexed { i, p -> WordRow(m, vm, i, p, c, points[i][c]) }
            }
        }
        Panel {
            Label("Classifica", color = Chalk)
            Standings(m, vm.me, m.players.mapIndexed { i, p -> p.score + points[i].sum() }, points.map { it.sum() })
        }
    }
}

@Composable
private fun WordRow(m: Match, vm: NomiCoseViewModel, player: Int, p: Player, column: Int, points: Int) {
    val word = p.words[column]
    val valid = Rules.isValid(m, player, column)
    val against = Rules.votesAgainst(m, player, column)
    val fixable = word.isNotBlank() && !p.cpu
    var fixing by rememberSaveable { mutableStateOf(false) }
    if (fixing) FixDialog(m, p.name, column, word, { fixing = false }) { vm.fix(player, column, it); fixing = false }
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Pawn(player, 32.dp)
        Column(Modifier.weight(1f).clickable(fixable, "Correggi") { fixing = true }) {
            Text(
                word.ifBlank { "—" } + if (fixable) " ✎" else "", color = Ivory.copy(alpha = if (valid) 1f else 0.55f), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                textDecoration = if (valid || word.isBlank()) null else TextDecoration.LineThrough, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                p.name + if (against > 0 && !m.solo) " · $against contro, ne servono ${Rules.votesNeeded(m, player)}" else "",
                color = Ivory.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            if (points > 0) "+$points" else "0",
            Modifier.background(if (points > 0) Chalk else Quiet, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
            color = if (points > 0) Ink else Ivory, fontSize = 15.sp, fontWeight = FontWeight.Black,
        )
        if (Rules.fits(word, m.letter) && (player != vm.me || m.solo)) {
            val mine = Vote(vm.me, player, column) in m.votes
            RoundIconButton("✕", if (mine) "$word vale" else "$word non vale", { vm.vote(player, column) }, if (mine) Vermilion else SeaKey)
        } else Spacer(Modifier.size(38.dp))
    }
}

@Composable
private fun FixDialog(m: Match, name: String, column: Int, word: String, onClose: () -> Unit, onFix: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(word) }
    val fits = Rules.fits(text, m.letter)
    GameDialog(
        title = "Correggi la parola",
        onDismiss = onClose,
        actions = {
            ChunkyButton("Annulla", onClose, Modifier.weight(1f), color = SeaKey, contentColor = Ivory, fontSize = 16.sp)
            ChunkyButton("Correggi", { onFix(text) }, Modifier.weight(1f), color = Chalk, enabled = fits, fontSize = 16.sp, disabledColor = Quiet)
        },
        color = Sea,
    ) {
        Explain("L’ha scritta $name. I punti si ricalcolano da soli.")
        GameTextField(
            text, { text = it.take(Rules.WORD_LENGTH) }, m.columns[column] + if (fits) "" else " · deve iniziare per ${m.letter}",
            accent = if (fits) Chalk else Color(0xFFFF8A7A), floor = SeaDark,
        )
    }
}

@Composable
private fun Standings(m: Match, me: Int, totals: List<Int>, earned: List<Int>? = null) {
    for (i in m.players.indices.sortedByDescending { totals[it] }) Row(
        Modifier.fillMaxWidth().alpha(if (m.players[i].online) 1f else 0.5f),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Pawn(i, 32.dp)
        Text(
            m.players[i].name + if (m.players[i].online) "" else " (scollegato)", Modifier.weight(1f),
            color = if (i == me) Chalk else Ivory, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        earned?.let { if (it[i] > 0) Text("+${it[i]}", color = Chalk, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        Text("${totals[i]}", fontSize = 21.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun EndPage(m: Match, vm: NomiCoseViewModel, leave: () -> Unit) {
    val best = m.players.maxOf { it.score }
    val winners = m.players.indices.filter { m.players[it].score == best }
    val won = vm.me in winners
    val sfx = LocalSfx.current
    LaunchedEffect(Unit) { sfx?.play(if (won) Sound.WIN else Sound.MISS) }
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(0.5f, 260f)) }
    Page(footer = {
        if (vm.leads) MainButton("Un’altra partita") { vm.again() } else Body("Se ${m.players[0].name} vuole, si rigioca.")
        GhostButton(if (m.solo) "Cambia gioco" else if (vm.leads) "Chiudi la stanza" else "Esci dalla stanza", leave, color = SeaKey)
    }) {
        Headline(
            when {
                winners.size > 1 -> "Pareggio!"
                won -> "Hai vinto!"
                else -> "Vince ${m.players[winners[0]].name}"
            }
        )
        Row(Modifier.graphicsLayer { scaleX = drop.value; scaleY = drop.value }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in winners.take(3)) Pawn(i, 120.dp)
        }
        Text("$best punti", color = Chalk, fontSize = 24.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Panel { Standings(m, vm.me, m.players.map { it.score }) }
    }
}
