package app.dpartygame.unosucento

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.dpartygame.Art
import app.dpartygame.Ink
import app.dpartygame.Ivory
import app.dpartygame.Vermilion
import app.dpartygame.impostore.Body
import app.dpartygame.impostore.Headline
import app.dpartygame.impostore.Page
import app.dpartygame.impostore.Pawn
import app.dpartygame.lan.Explain
import app.dpartygame.lan.LeaveDialog
import app.dpartygame.lan.MAX_PLAYERS
import app.dpartygame.lan.MainButton
import app.dpartygame.lan.RoomFinder
import app.dpartygame.lan.RoomPage
import app.dpartygame.lan.TableColors
import app.dpartygame.lan.TableNotices
import app.dpartygame.lan.now
import app.dpartygame.onePercent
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
import java.util.Locale
import kotlin.random.Random

private val Studio = Color(0xFF2A2F4A)
private val StudioKey = Color(0xFF4A5483)
private val StudioDark = Color(0xFF0C0E1B)
private val Gold = Color(0xFFFFC94D)
private val Alarm = Color(0xFFFF8A7A)
private val Colors = TableColors(Studio, StudioKey, StudioDark, Color(0xFF3A3F58), Gold)
private val TitleInk = LogoInk(listOf(Color.White, Ivory, Gold), Color(0xFF6B4208))

/** A dark studio with two spotlights from above. */
private fun Modifier.studio(): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF32385C), Color(0xFF191C30), StudioDark)))
    for (x in listOf(0.1f, 0.9f)) {
        val lamp = Offset(size.width * x, 0f)
        drawRect(Brush.radialGradient(listOf(Gold.copy(alpha = 0.16f), Color.Transparent), lamp, size.height * 0.55f))
    }
}

private fun euro(amount: Int) = "%,d €".format(Locale.ITALY, amount)

/** "del 90%", but "dell’80%" and "dell’1%". */
private fun of(level: Int) = if (level == 80 || level == 1) "dell’$level%" else "del $level%"

@Composable
fun UnoSuCentoApp(vm: UnoSuCentoViewModel = viewModel()) {
    val context = LocalContext.current.applicationContext
    val sfx = remember { SettingsStore(context).let { store -> Sfx(context) { store.value } } }
    DisposableEffect(Unit) { onDispose { sfx.release() } }
    // the question and its answers must be read at a glance: cap very large system fonts
    val density = LocalDensity.current
    val gameDensity = Density(density.density, density.fontScale.coerceAtMost(1.15f))
    Box(Modifier.fillMaxSize().studio()) {
        CompositionLocalProvider(
            LocalContentColor provides Ivory,
            LocalSfx provides sfx,
            LocalDensity provides gameDensity,
        ) {
            AnimatedContent(
                targetState = vm.match,
                contentKey = { it?.question?.level to it?.phase },
                transitionSpec = { fadeIn(tween(260, 90)) togetherWith fadeOut(tween(120)) },
                label = "phase",
            ) { match ->
                if (match == null) SetupPage(vm) else MatchPage(match, vm)
            }
            TableNotices(vm, Colors)
        }
    }
}

// ---------------------------------------------------------------------------------------
// Choosing how to play
// ---------------------------------------------------------------------------------------

@Composable
private fun SetupPage(vm: UnoSuCentoViewModel) {
    val activity = LocalActivity.current
    val focus = LocalFocusManager.current
    var rules by rememberSaveable { mutableStateOf(false) }
    if (rules) RulesDialog { rules = false }

    Page(footer = {
        if (vm.lan) MainButton(if (vm.name.isBlank()) "Prima scrivi il tuo nome" else "Crea una stanza", Colors, vm.name.isNotBlank() && !vm.joining) { focus.clearFocus(); vm.openRoom() }
        else MainButton("Gioca", Colors) { focus.clearFocus(); vm.playAlone() }
    }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            RoundIconButton("←", "Torna a D Party Game", { activity?.finish() }, StudioKey)
            Art(Modifier.size(132.dp, 100.dp), 100f, 76f) { onePercent(0f) }
            RoundIconButton("?", "Come si gioca", { rules = true }, StudioKey)
        }
        val intro = remember { Animatable(0f) }
        LaunchedEffect(Unit) { intro.animateTo(1f, tween(1100, easing = LinearEasing)) }
        Column(
            Modifier.clearAndSetSemantics { contentDescription = "Uno su cento" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LogoWord("UNO SU", 0, TitleInk, 0f, intro.value, 0.8f)
            LogoWord("CENTO", 4, TitleInk, 0f, intro.value, 0.8f)
        }
        GameTextField(vm.name, vm::rename, "Il tuo nome", accent = Gold, placeholder = "Come ti chiami?", floor = StudioDark)
        Toggle(listOf(false to "Da solo", true to "Più telefoni"), vm.lan, vm::playInLan, Gold, StudioDark)
        if (vm.lan) RoomFinder(vm, Colors)
        else Body("${Questions.levels.size} domande di logica, dal 90% all’1%. Tu contro ${Rules.CROWD} concorrenti simulati.")
    }
}

@Composable
private fun RulesDialog(onClose: () -> Unit) = GameDialog(
    title = "Come si gioca",
    onDismiss = onClose,
    actions = { ChunkyButton("Ho capito", onClose, color = Gold) },
    color = Studio,
) {
    for ((title, text) in listOf(
        "Le domande" to "Sono ${Questions.levels.size}, di logica e di intuito: non serve sapere niente, basta guardare bene. La percentuale dice quante persone la risolvono, secondo noi: si parte dal 90% e si scende fino all’1%.",
        "Il tempo" to "Hai ${Rules.SECONDS} secondi. Tocca Conferma prima che scadano: chi sbaglia o non risponde è fuori.",
        "Il montepremi" to "Ogni eliminato ci lascia ${euro(Rules.SHARE)}. Lo prende chi resta.",
        "Il jolly" to "Una volta sola puoi saltare una domanda e restare in gara. Costa ${euro(Rules.JOKER)} al montepremi, e non vale per l’ultima.",
        "L’ultima domanda" to "Se ci arrivate in due o più, scegliete. In squadra basta che uno la sappia, e il montepremi si divide. Da soli lo prende chi risponde giusto. Per fare squadra dovete volerlo tutti.",
        "Da solo" to "Contro ${Rules.CROWD} concorrenti simulati, che escono secondo le percentuali. Si va avanti finché non sbagli.",
        "Più telefoni" to "Uno crea la stanza, gli altri la toccano nell’elenco: da 2 a $MAX_PLAYERS, sulla stessa rete Wi-Fi e con l’app installata. Rispondete tutti insieme, e vince l’ultimo che resta.",
    )) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Gold, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Explain(text)
        }
    }
}

// ---------------------------------------------------------------------------------------
// At the table
// ---------------------------------------------------------------------------------------

@Composable
private fun MatchPage(m: Match, vm: UnoSuCentoViewModel) {
    var leaving by remember { mutableStateOf(false) }
    val view = LocalView.current
    // thinking without touching the screen must not turn it off and drop the connection
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    val leave = { if (m.phase == Phase.END && m.solo) vm.quit() else leaving = true }
    BackHandler(onBack = leave)
    if (leaving) LeaveDialog(vm, Colors, m.phase == Phase.ROOM, m.solo, "La partita finisce qui, senza montepremi.") { leaving = false }
    when (m.phase) {
        Phase.ROOM -> RoomPage(vm, Colors, m.players.map { it.name }, { vm.start() }, leave) {
            Body("${Questions.levels.size} domande, ${Rules.SECONDS} secondi l’una. Chi sbaglia è fuori: vince l’ultimo che resta, o chi risolve quella dell’1%.")
        }
        Phase.QUESTION -> QuestionPage(m, m.question!!, vm)
        Phase.ANSWER -> AnswerPage(m, m.question!!, vm)
        Phase.FINAL -> FinalPage(m, vm)
        Phase.END -> EndPage(m, vm, leave)
    }
}

/** The milliseconds to the end of this phase. */
@Composable
private fun timeLeft(m: Match): Long {
    var left by remember { mutableLongStateOf(m.endsAt - now()) }
    LaunchedEffect(m.endsAt) { while (true) { left = m.endsAt - now(); delay(100) } }
    return left
}

@Composable
private fun Countdown(left: Long) {
    val sfx = LocalSfx.current
    val seconds = (left.coerceAtLeast(0) + 999) / 1000
    LaunchedEffect(seconds) { if (seconds in 1..10) sfx?.play(Sound.TICK) }
    Text(
        "$seconds", Modifier.semantics { contentDescription = "$seconds secondi" },
        color = if (seconds <= 10) Alarm else Ivory, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Black,
    )
}

@Composable
private fun Percent(level: Int, height: Dp, modifier: Modifier = Modifier) = Raised(Gold, modifier.size(height * 1.45f, height + 6.dp)) {
    Text("$level%", Modifier.align(Alignment.Center), color = Ink, fontSize = (height.value * 0.5f).sp, lineHeight = (height.value * 0.6f).sp, fontWeight = FontWeight.Black, maxLines = 1)
}

/** The seats go dark in no particular order. */
private val Seats = (0 until Rules.CROWD).shuffled(Random(7))

/** The hundred rivals: lit, just [fallen], or already out. */
@Composable
private fun Crowd(bots: Int, fallen: Int) = Canvas(
    Modifier.fillMaxWidth().aspectRatio(4f).semantics { contentDescription = "In gara $bots su ${Rules.CROWD}" },
) {
    val gap = size.width / 20
    Seats.forEachIndexed { order, seat ->
        val center = Offset((seat % 20 + 0.5f) * gap, (seat / 20 + 0.5f) * gap)
        when {
            order < bots -> {
                drawCircle(Gold.copy(alpha = 0.22f), gap * 0.48f, center)
                drawCircle(Gold, gap * 0.3f, center)
            }
            order < bots + fallen -> drawCircle(Vermilion, gap * 0.3f, center)
            else -> drawCircle(Color.White.copy(alpha = 0.12f), gap * 0.3f, center)
        }
    }
}

@Composable
private fun QuestionText(text: String) = Text(
    text, Modifier.fillMaxWidth(), fontSize = 21.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
)

@Composable
private fun QuestionPage(m: Match, q: Question, vm: UnoSuCentoViewModel) {
    val left = timeLeft(m)
    if (left > Rules.SECONDS * 1000L) return IntroPage(m, q)

    val me = m.players[vm.me]
    val focus = LocalFocusManager.current
    var draft by rememberSaveable { mutableStateOf("") }
    val waiting = me.out == null && me.answer == null && !m.skipped(vm.me)
    Page(footer = {
        when {
            me.out != null -> Body("Sei fuori. Guarda come va a finire.")
            m.skipped(vm.me) -> Body("Hai giocato il jolly: questa la salti.")
            !waiting -> Body("Hai risposto “${me.answer}”. Aspettiamo gli altri.")
            else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (me.joker == null && !m.last) ChunkyButton(
                    "Jolly", { focus.clearFocus(); vm.joker() }, Modifier.weight(0.6f), StudioKey, contentColor = Ivory, fontSize = 16.sp,
                )
                ChunkyButton("Conferma", { focus.clearFocus(); vm.answer(draft) }, Modifier.weight(1f), Gold, draft.isNotBlank(), Ink, disabledColor = Colors.quiet)
            }
        }
    }, header = {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Percent(q.level, 52.dp)
            Column(Modifier.weight(1f)) {
                Label("Montepremi", color = Gold)
                Text(euro(Rules.pot(m)), fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1)
                if (!m.solo) Rivals(m, vm.me)
            }
            Countdown(left)
        }
    }) {
        Panel { QuestionText(q.text) }
        for (option in q.options) {
            val on = option == (me.answer ?: draft)
            PushKey({ draft = option }, if (on) Gold else StudioKey, Modifier.fillMaxWidth().semantics { selected = on }, depth = 5.dp, shape = RoundedCornerShape(16.dp), enabled = waiting) {
                Text(
                    option, Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), color = if (on) Ink else Ivory,
                    fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                )
            }
        }
        if (q.options.isEmpty() && waiting) GameTextField(
            draft, { text -> draft = (if (q.number) text.filter(Char::isDigit) else text).take(if (q.number) 9 else Rules.ANSWER_LENGTH) },
            if (q.number) "La tua risposta, in cifre" else "La tua risposta", accent = Gold, placeholder = if (q.number) "0" else "Scrivi…", floor = StudioDark, number = q.number,
        )
    }
}

/** Who has already answered, among the others still in. */
@Composable
private fun Rivals(m: Match, me: Int) = Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    for (i in m.alive) if (i != me) {
        val done = m.players[i].answer != null || m.skipped(i)
        Row(
            Modifier.alpha(if (m.players[i].online) 1f else 0.4f).clearAndSetSemantics { contentDescription = m.players[i].name + if (done) " ha risposto" else " sta pensando" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pawn(i, 24.dp)
            Text(if (done) "✓" else "…", color = if (done) Gold else Ivory, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun IntroPage(m: Match, q: Question) {
    val sfx = LocalSfx.current
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { sfx?.play(Sound.BULLSEYE); pop.animateTo(1f, spring(0.45f, 260f)) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label("Domanda ${Questions.levels.indexOf(q.level) + 1} di ${Questions.levels.size}", color = Gold)
        Percent(
            q.level, 150.dp,
            Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clearAndSetSemantics {
                contentDescription = "Domanda ${of(q.level)}"
                liveRegion = LiveRegionMode.Assertive
            },
        )
        Headline(if (q.level == 1) "La risolve uno su cento" else "La risolvono in ${q.level} su 100")
        Body(if (m.last && m.left > 1) if (m.team) "Giocate in squadra: basta che uno la sappia." else "Ognuno per sé." else "Montepremi ${euro(Rules.pot(m))}")
    }
}

@Composable
private fun AnswerPage(m: Match, q: Question, vm: UnoSuCentoViewModel) {
    val me = m.players[vm.me]
    val right = m.isRight(vm.me)
    val outNow = me.out == q.level
    val sfx = LocalSfx.current
    LaunchedEffect(Unit) { sfx?.play(if (outNow) Sound.MISS else Sound.GOOD) }
    Page(footer = {
        if (vm.leads) MainButton(if (Rules.isOver(m)) "Classifica finale" else "Prossima domanda", Colors) { vm.next() }
        else Body("Quando siete pronti, ${m.players[0].name} va avanti.")
    }) {
        Headline(
            when {
                me.out != null && !outNow -> "Ecco la risposta"
                right -> "Giusto!"
                m.skipped(vm.me) -> "Saltata col jolly"
                !outNow -> "Ti salva la squadra!"
                me.answer == null -> "Tempo scaduto: sei fuori"
                else -> "Sbagliato: sei fuori"
            }
        )
        if (outNow && me.answer != null) Body("Avevi risposto “${me.answer}”.")
        Panel {
            Text(q.text, color = Ivory.copy(alpha = 0.75f), fontSize = 15.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
            Text(q.answers[0].replaceFirstChar(Char::uppercase), color = Gold, fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Body(q.why)
        }
        if (m.bots != null) Panel {
            Label("Concorrenti in gara · ${m.bots} su ${Rules.CROWD}", color = Gold)
            Crowd(m.bots, m.fallen)
            Body(if (m.fallen == 0) "Questa volta non è uscito nessuno." else if (m.fallen == 1) "Ne è uscito uno." else "Ne sono usciti ${m.fallen}.")
        } else Panel {
            Label("In gara · ${m.alive.size}", color = Gold)
            m.players.forEachIndexed { i, p ->
                // who was already out has nothing to do with this question
                if (p.out == null || p.out == q.level) PlayerRow(
                    m, i, vm.me, if (m.skipped(i)) "Jolly" else p.answer ?: "Nessuna risposta", if (p.out != null) "Fuori" else if (m.isRight(i) || m.skipped(i)) "✓" else "Salvo", p.out == null,
                )
            }
        }
        Text("Montepremi ${euro(Rules.pot(m))}", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun PlayerRow(m: Match, player: Int, me: Int, note: String, result: String, good: Boolean) = Row(
    Modifier.fillMaxWidth().padding(vertical = 3.dp).alpha(if (m.players[player].online) 1f else 0.5f),
    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Pawn(player, 32.dp)
    Column(Modifier.weight(1f)) {
        Text(
            m.players[player].name + if (m.players[player].online) "" else " (scollegato)",
            color = if (player == me) Gold else Ivory, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(note, color = Ivory.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Text(result, color = if (good) Gold else Alarm, fontSize = 17.sp, fontWeight = FontWeight.Black)
}

/** The last question is next, and more than one is still in. */
@Composable
private fun FinalPage(m: Match, vm: UnoSuCentoViewModel) {
    val me = m.players[vm.me]
    val left = timeLeft(m)
    Page(footer = {
        when {
            me.out != null -> Body("I finalisti stanno scegliendo.")
            me.team != null -> Body("Hai scelto. Aspettiamo gli altri.")
            else -> {
                MainButton("In squadra", Colors) { vm.team(true) }
                ChunkyButton("Da solo", { vm.team(false) }, color = StudioKey, contentColor = Ivory)
            }
        }
    }) {
        Countdown(left)
        Percent(Questions.levels.last(), 96.dp)
        Headline("In ${m.left} per ${euro(Rules.pot(m))}")
        Panel {
            Choice("In squadra", "Basta che uno la sappia, e vi dividete il montepremi: ${euro(Rules.prize(m))} a testa.")
            Choice("Da solo", "Chi sbaglia è fuori. Il montepremi va solo a chi risponde giusto.")
        }
        if (m.solo) Body("Gli altri finalisti fanno come decidi tu.")
        else {
            Body("Per fare squadra dovete volerlo tutti. Chi non sceglie gioca da solo.")
            Panel {
                for (i in m.alive) PlayerRow(m, i, vm.me, if (m.players[i].team == null) "Ci sta pensando" else "Ha scelto", when (m.players[i].team) { null -> "…"; true -> "In squadra"; false -> "Da solo" }, m.players[i].team != false)
            }
        }
    }
}

@Composable
private fun ColumnScope.Choice(title: String, text: String) {
    Text(title, color = Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    Body(text)
}

@Composable
private fun EndPage(m: Match, vm: UnoSuCentoViewModel, leave: () -> Unit) {
    val won = vm.me in m.alive
    val prize = Rules.prize(m)
    val sfx = LocalSfx.current
    LaunchedEffect(Unit) { sfx?.play(if (won) Sound.WIN else Sound.MISS) }
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(0.5f, 260f)) }
    Page(footer = {
        if (vm.leads) MainButton("Un’altra partita", Colors) { vm.again() } else Body("Se ${m.players[0].name} vuole, si rigioca.")
        GhostButton(if (m.solo) "Cambia gioco" else if (vm.leads) "Chiudi la stanza" else "Esci dalla stanza", leave, color = StudioKey)
    }) {
        Headline(
            when {
                won && m.alive.size > 1 -> "Avete vinto!"
                won -> "Hai vinto!"
                m.solo -> "Fuori alla domanda ${of(m.players[0].out!!)}"
                m.alive.isEmpty() -> "Non ha vinto nessuno"
                m.alive.size == 1 -> "Vince ${m.players[m.alive[0]].name}"
                else -> "Vincono in ${m.alive.size}"
            }
        )
        if (m.alive.isNotEmpty()) {
            Row(Modifier.graphicsLayer { scaleX = drop.value; scaleY = drop.value }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (i in m.alive.take(3)) Pawn(i, 120.dp)
            }
            Text(euro(prize) + if (m.left > 1) " a testa" else "", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Black)
        }
        if (m.bots != null) Panel {
            // who fell on the same question did not do worse
            val beaten = Rules.CROWD - m.bots - if (won) 0 else m.fallen
            Label("Su ${Rules.CROWD} concorrenti", color = Gold)
            Crowd(m.bots, m.fallen)
            Body(
                when {
                    !won -> "Sei andato più lontano di $beaten. Altri ${m.fallen} sono usciti con te, e ${m.bots} erano ancora in gara."
                    m.bots == 0 -> "Sei andato più lontano di tutti."
                    else -> "Sei andato più lontano di $beaten, e hai diviso il montepremi con ${if (m.bots == 1) "un altro finalista" else "altri ${m.bots} finalisti"}."
                }
            )
        } else Panel {
            Label("Classifica", color = Gold)
            for (i in Rules.ranking(m)) {
                val out = m.players[i].out
                PlayerRow(m, i, vm.me, if (out == null) "In gara fino alla fine" else "Fuori alla domanda ${of(out)}", if (out == null) euro(prize) else "$out%", out == null)
            }
        }
    }
}
