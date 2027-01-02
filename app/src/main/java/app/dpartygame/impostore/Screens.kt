package app.dpartygame.impostore

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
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
import app.dpartygame.Brass
import app.dpartygame.Ink
import app.dpartygame.Ivory
import app.dpartygame.Vermilion
import app.dpartygame.mask
import app.dpartygame.pawn
import com.flaviocecca.ondalunga.LocalSfx
import com.flaviocecca.ondalunga.SettingsStore
import com.flaviocecca.ondalunga.Sfx
import com.flaviocecca.ondalunga.Sound
import com.flaviocecca.ondalunga.ui.ChunkyButton
import com.flaviocecca.ondalunga.ui.GameDialog
import com.flaviocecca.ondalunga.ui.GameSwitch
import com.flaviocecca.ondalunga.ui.GameTextField
import com.flaviocecca.ondalunga.ui.GhostButton
import com.flaviocecca.ondalunga.ui.Label
import com.flaviocecca.ondalunga.ui.LogoInk
import com.flaviocecca.ondalunga.ui.LogoWord
import com.flaviocecca.ondalunga.ui.Panel
import com.flaviocecca.ondalunga.ui.PushKey
import com.flaviocecca.ondalunga.ui.BackKey
import com.flaviocecca.ondalunga.ui.CornerKey
import com.flaviocecca.ondalunga.ui.RoundIconButton
import com.flaviocecca.ondalunga.ui.Toggle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Felt = Color(0xFF14594A)
private val FeltKey = Color(0xFF23705E)
private val FeltDark = Color(0xFF072A23)
private val Quiet = Color(0xFF2A5348)
private val TitleInk = LogoInk(listOf(Color.White, Ivory, Color(0xFFE9CE97)), Color(0xFF7A1C14))

private val PawnColors = listOf(
    0xFFF4E8CC, 0xFF63C7E8, 0xFFF2B84B, 0xFFB693F5, 0xFFFF9EB8, 0xFFF08A3C,
    0xFF4F86E8, 0xFFC8E05A, 0xFFB98055, 0xFF9FB4BC, 0xFFE06FD0, 0xFF5A6478,
).map(::Color)

/** Green cloth under a lamp, with a faint diamond weave. */
private fun Modifier.feltTable(): Modifier = drawBehind {
    val lamp = Offset(size.width / 2f, size.height * 0.36f)
    drawRect(Brush.radialGradient(listOf(Color(0xFF238069), Felt, FeltDark), lamp, size.height * 0.78f))
    val gap = 26.dp.toPx()
    val thread = Color.White.copy(alpha = 0.028f)
    var x = -size.height
    while (x < size.width) {
        drawLine(thread, Offset(x, 0f), Offset(x + size.height, size.height), 1.dp.toPx())
        drawLine(thread, Offset(x + size.height, 0f), Offset(x, size.height), 1.dp.toPx())
        x += gap
    }
}

@Composable
fun ImpostoreApp(vm: ImpostoreViewModel = viewModel()) {
    val context = LocalContext.current.applicationContext
    val sfx = remember { SettingsStore(context).let { store -> Sfx(context) { store.value } } }
    DisposableEffect(Unit) { onDispose { sfx.release() } }
    // the pages scroll, but the cards and pawns are drawn to size: cap very large system fonts
    val density = LocalDensity.current
    val gameDensity = Density(density.density, density.fontScale.coerceAtMost(1.2f))
    Box(Modifier.fillMaxSize().feltTable()) {
        CompositionLocalProvider(
            LocalContentColor provides Ivory,
            LocalSfx provides sfx,
            LocalDensity provides gameDensity,
        ) {
            AnimatedContent(
                targetState = vm.round,
                contentKey = { it?.number to it?.phase },
                transitionSpec = { fadeIn(tween(260, 90)) togetherWith fadeOut(tween(120)) },
                label = "phase",
            ) { round ->
                if (round == null) SetupPage(vm) else RoundPage(round, vm)
            }
        }
    }
}

/** Scrolling content with the main action always in reach below it, and [header] always in sight above. */
@Composable
internal fun Page(footer: @Composable ColumnScope.() -> Unit, header: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.widthIn(max = 540.dp)) { header() }
        BoxWithConstraints(Modifier.weight(1f).widthIn(max = 540.dp).fillMaxWidth()) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
        Column(
            Modifier.widthIn(max = 540.dp).fillMaxWidth().padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = footer,
        )
    }
}

/** [Page] header of a game's first page: back to the lobby on the left, the rules on the right. */
@Composable
internal fun GameBar(color: Color, onRules: () -> Unit) {
    val activity = LocalActivity.current
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        BackKey({ activity?.finish() }, color)
        RoundIconButton("?", "Come si gioca", onRules, color, CornerKey)
    }
}

@Composable
private fun MainButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    ChunkyButton(text, onClick, color = Vermilion, contentColor = Ivory, enabled = enabled, disabledColor = Quiet)

@Composable
internal fun Headline(text: String) =
    Text(text, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)

@Composable
internal fun Body(text: String, minLines: Int = 1) =
    Text(text, color = Ivory.copy(alpha = 0.85f), fontSize = 16.sp, lineHeight = 22.sp, textAlign = TextAlign.Center, minLines = minLines)

@Composable
internal fun Pawn(player: Int, height: Dp, masked: Boolean = false) =
    Art(Modifier.size(height * 0.9f, height), 100f, 113f) { pawn(PawnColors[player % PawnColors.size], masked) }

/** Eyes that wander from side to side, resting at each end. */
@Composable
private fun RestlessMask(modifier: Modifier) {
    val look = rememberInfiniteTransition(label = "eyes").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1500, 500, FastOutSlowInEasing), RepeatMode.Reverse), label = "look",
    )
    Art(modifier, 100f, 58f) { mask(look.value) }
}

// ---------------------------------------------------------------------------------------
// Setting the table
// ---------------------------------------------------------------------------------------

@Composable
private fun SetupPage(vm: ImpostoreViewModel) {
    val setup = vm.setup
    var rules by rememberSaveable { mutableStateOf(false) }
    var categories by rememberSaveable { mutableStateOf(false) }
    if (rules) RulesDialog { rules = false }
    if (categories) CategoriesDialog(setup.categories, { vm.configure { s -> s.copy(categories = it) } }) { categories = false }

    Page(footer = { MainButton("Dai le carte") { vm.deal() } }, header = { GameBar(FeltKey) { rules = true } }) {
        RestlessMask(Modifier.size(124.dp, 72.dp))
        val intro = remember { Animatable(0f) }
        LaunchedEffect(Unit) { intro.animateTo(1f, tween(900)) }
        LogoWord(
            "IMPOSTORE", 0, TitleInk, phase = 0f, intro = intro.value, scale = 0.72f,
            modifier = Modifier.clearAndSetSemantics { contentDescription = "Impostore" },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Giocatori · ${setup.names.size}", Modifier.padding(start = 6.dp), Brass)
            setup.names.forEachIndexed { i, name ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pawn(i, 42.dp)
                    GameTextField(
                        value = name,
                        onValueChange = { text ->
                            vm.configure { s -> s.copy(names = s.names.toMutableList().also { it[i] = text.take(16) }) }
                        },
                        label = "",
                        accent = Brass,
                        placeholder = "Giocatore ${i + 1}",
                        showLabel = false,
                        floor = FeltDark,
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Nome del giocatore ${i + 1}" },
                    )
                    if (setup.names.size > Rules.MIN_PLAYERS) {
                        RoundIconButton("✕", "Togli ${name.ifBlank { "Giocatore ${i + 1}" }}", {
                            vm.configure { s -> s.copy(names = s.names.filterIndexed { n, _ -> n != i }) }
                        }, FeltKey)
                    }
                }
            }
        }
        if (setup.names.size < Rules.MAX_PLAYERS) {
            GhostButton("＋  Aggiungi giocatore", { vm.configure { it.copy(names = it.names + "") } }, color = FeltKey)
        }

        val most = Rules.maxImpostors(setup.names.size)
        if (most > 1) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Impostori", Modifier.padding(start = 6.dp), Brass)
            Toggle((1..most).map { it to "$it" }, setup.impostors, { n -> vm.configure { it.copy(impostors = n) } }, Brass, FeltDark)
        }
        Panel {
            Text("Aiuto per l’impostore", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Toggle(
                listOf(Hint.CATEGORY to "Categoria", Hint.CLUE to "Indizio", Hint.NONE to "Nessuno"),
                setup.hint, { h -> vm.configure { it.copy(hint = h) } }, Brass, FeltDark,
            )
            Text(
                when (setup.hint) {
                    Hint.CATEGORY -> "Gli mostra la categoria della parola, per esempio “Animali”"
                    Hint.CLUE -> "Gli mostra una parola simile: se quella segreta è “Bicchiere”, legge “Bottiglia”"
                    Hint.NONE -> "Dovrà arrangiarsi ascoltando gli altri"
                },
                color = Ivory.copy(alpha = 0.75f), fontSize = 14.sp, lineHeight = 18.sp, minLines = 2,
            )
        }
        GhostButton("Categorie · ${setup.categories.size} di ${Words.categories.size}", { categories = true }, color = FeltKey)
    }
}

@Composable
private fun RulesDialog(onClose: () -> Unit) = GameDialog(
    title = "Come si gioca",
    onDismiss = onClose,
    actions = { ChunkyButton("Ho capito", onClose, color = Brass) },
    color = Felt,
) {
    for ((title, text) in listOf(
        "Le carte" to "Passatevi il telefono. Tutti leggono la stessa parola segreta, tranne l’impostore, che scopre solo di esserlo.",
        "Il giro" to "A turno ognuno dice una sola parola legata a quella segreta. Troppo chiara aiuta l’impostore, troppo vaga vi rende sospetti.",
        "Il voto" to "Discutete e scegliete chi accusare. Se sbagliate, ogni impostore prende ${Rules.ESCAPED} punti.",
        "L’ultima possibilità" to "L’impostore scoperto può ancora indovinare la parola e rubare ${Rules.GUESSED_WORD} punto. Altrimenti ${Rules.UNMASKED} punto a ogni innocente.",
    )) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Brass, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(text, color = Ivory.copy(alpha = 0.9f), fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
}

@Composable
private fun CategoriesDialog(chosen: Set<String>, onChange: (Set<String>) -> Unit, onClose: () -> Unit) = GameDialog(
    title = "Categorie",
    onDismiss = onClose,
    actions = { ChunkyButton("Fatto", onClose, color = Brass) },
    color = Felt,
) {
    Words.categories.forEach { category ->
        val on = category in chosen
        Row(
            Modifier.fillMaxWidth()
                // one category always stays on: there must be words to deal
                .toggleable(on, enabled = !on || chosen.size > 1, role = Role.Switch) {
                    onChange(if (it) chosen + category else chosen - category)
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(category, Modifier.weight(1f), color = Ivory, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            GameSwitch(on)
        }
    }
}

// ---------------------------------------------------------------------------------------
// Playing a hand
// ---------------------------------------------------------------------------------------

@Composable
private fun RoundPage(r: Round, vm: ImpostoreViewModel) {
    var leaving by remember { mutableStateOf(false) }
    BackHandler { if (r.phase == Phase.RESULT) vm.quit() else leaving = true }
    if (leaving) GameDialog(
        title = "Interrompere la partita?",
        onDismiss = { leaving = false },
        actions = {
            ChunkyButton("Continua", { leaving = false }, Modifier.weight(1f), color = FeltKey, contentColor = Ivory, fontSize = 16.sp)
            ChunkyButton("Interrompi", vm::quit, Modifier.weight(1f), color = Vermilion, contentColor = Ivory, fontSize = 16.sp)
        },
        color = Felt,
    ) {
        Text("I punti di questo gruppo andranno persi.", color = Ivory.copy(alpha = 0.9f), fontSize = 15.sp, lineHeight = 21.sp)
    }
    val sfx = LocalSfx.current
    LaunchedEffect(Unit) {
        when (r.phase) {
            Phase.LAST_CHANCE -> sfx?.play(Sound.BULLSEYE)
            Phase.RESULT -> sfx?.play(if (r.innocentsWin) Sound.WIN else Sound.MISS)
            else -> {}
        }
    }
    when (r.phase) {
        Phase.CARDS -> CardsPage(r, vm)
        Phase.TALK -> TalkPage(r, vm)
        Phase.VOTE -> VotePage(r, vm)
        Phase.LAST_CHANCE -> LastChancePage(r, vm)
        Phase.RESULT -> ResultPage(r, vm)
    }
}

@Composable
private fun CardsPage(r: Round, vm: ImpostoreViewModel) {
    var seen by rememberSaveable(r.turn) { mutableStateOf(false) }
    val next = r.players.getOrNull(r.turn + 1)
    Page(footer = {
        MainButton(if (next != null) "Passa a $next" else "Inizia il giro", enabled = seen) { vm.update(Rules::cardSeen) }
    }) {
        Label("Carta ${r.turn + 1} di ${r.players.size}", color = Brass)
        AnimatedContent(
            r.turn,
            transitionSpec = {
                (slideInHorizontally(tween(380)) { it } + fadeIn()) togetherWith (slideOutHorizontally(tween(300)) { -it } + fadeOut())
            },
            label = "turn",
        ) { turn ->
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pawn(turn, 52.dp)
                    Text(r.players[turn], fontSize = 32.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val impostor = turn in r.impostors
                SecretCard(
                    intro = if (impostor) "Tu sei" else "La parola è",
                    word = if (impostor) "L’impostore" else r.word.text,
                    // the others always read the category: only the impostor sees the similar word
                    note = when {
                        !impostor || vm.setup.hint == Hint.CATEGORY -> r.word.category
                        vm.setup.hint == Hint.CLUE -> "Parola simile: ${r.word.similar}"
                        else -> "Nessun aiuto"
                    },
                    onSeen = { if (turn == r.turn) seen = true },
                )
            }
        }
        Body(if (seen) "Letta? Lascia la carta e passa il telefono." else "Tieni premuta la carta per leggerla. Gli altri non devono sbirciare!", minLines = 2)
    }
}

/**
 * Face down until held. Both roles get the very same card, so that nobody can tell
 * them apart from across the table by its colour or layout.
 */
@Composable
private fun SecretCard(intro: String, word: String, note: String, onSeen: () -> Unit) {
    val sfx = LocalSfx.current
    var held by remember { mutableStateOf(false) }
    val angle by animateFloatAsState(if (held) 180f else 0f, spring(0.82f, Spring.StiffnessMediumLow), label = "flip")
    val open = angle > 90f
    LaunchedEffect(open) { if (open) onSeen() }
    LaunchedEffect(held) { if (held) sfx?.play(Sound.SLIDE) }
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .width(256.dp)
            .aspectRatio(0.72f)
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 14f * density
            }
            .shadow(18.dp, shape)
            .clip(shape)
            .background(Ivory)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    held = true
                    tryAwaitRelease()
                    held = false
                })
            }
            // a screen reader cannot hold the card down: there a double tap turns it over and back
            .clearAndSetSemantics {
                contentDescription = if (open) "$intro $word. $note" else "Carta coperta"
                onClick(if (held) "Copri la carta" else "Leggi la carta") { held = !held; true }
            }
            .padding(9.dp),
    ) {
        val inner = RoundedCornerShape(15.dp)
        if (!open) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(inner)
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F7560), Color(0xFF0D4437))))
                    .drawBehind {
                        val gap = 17.dp.toPx()
                        var x = -size.height
                        while (x < size.width) {
                            drawLine(Brass.copy(alpha = 0.3f), Offset(x, 0f), Offset(x + size.height, size.height), 1.2.dp.toPx())
                            drawLine(Brass.copy(alpha = 0.3f), Offset(x + size.height, 0f), Offset(x, size.height), 1.2.dp.toPx())
                            x += gap
                        }
                    }
                    .border(2.dp, Brass, inner),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(150.dp).background(Color(0xFF0D4437), CircleShape).border(2.dp, Brass, CircleShape))
                RestlessMask(Modifier.size(126.dp, 74.dp))
            }
        } else {
            Column(
                Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.border(2.dp, Brass, inner).padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(intro, color = Ink.copy(alpha = 0.7f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                val longest = word.split(" ").maxOf { it.length }
                Text(
                    word, color = Ink, fontSize = if (longest > 11) 24.sp else if (longest > 8) 29.sp else 36.sp,
                    lineHeight = 40.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                )
                Text(note, color = Ink.copy(alpha = 0.7f), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Everyone around the table, in speaking order from whoever starts. */
@Composable
private fun TalkPage(r: Round, vm: ImpostoreViewModel) {
    Page(footer = { MainButton("Andiamo al voto") { vm.update { it.copy(phase = Phase.VOTE) } } }) {
        Headline("Una parola a testa")
        Body("Si parte da ${r.players[r.starter]} e si gira in senso orario. Quando avete finito, discutete.")
        BoxWithConstraints(Modifier.widthIn(max = 400.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            val radius = maxWidth / 2 - 40.dp
            Box(
                Modifier
                    .size(radius * 1.5f)
                    .shadow(16.dp, CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFB9824E), Color(0xFF6E4524))), CircleShape)
                    .padding(9.dp)
                    .background(Brush.radialGradient(listOf(Color(0xFF2C937A), Color(0xFF156350))), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Column(Modifier.padding(horizontal = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("Inizia", color = Brass)
                    Text(
                        r.players[r.starter], fontSize = 24.sp, fontWeight = FontWeight.Black,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            r.players.forEachIndexed { i, name ->
                val angle = 2 * PI * (i - r.starter) / r.players.size - PI / 2
                val starts = i == r.starter
                Column(
                    Modifier.offset(radius * cos(angle).toFloat(), radius * sin(angle).toFloat()).width(if (r.players.size > 8) 76.dp else 98.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Pawn(i, if (starts) 58.dp else 46.dp)
                    Text(
                        name,
                        Modifier.background(if (starts) Brass else FeltDark, CircleShape).padding(horizontal = 8.dp, vertical = 1.dp),
                        color = if (starts) Ink else Ivory,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun VotePage(r: Round, vm: ImpostoreViewModel) {
    val wanted = r.impostors.size
    // in the order they were tapped: one suspect too many pushes out the first
    var suspects by remember { mutableStateOf(emptyList<Int>()) }
    Page(footer = {
        MainButton("Giù la maschera", enabled = suspects.size == wanted) { vm.update { Rules.vote(it, suspects.toSet()) } }
    }) {
        Headline(if (wanted == 1) "Chi è l’impostore?" else "Chi sono i $wanted impostori?")
        Body("Votate tutti insieme, al tre, puntando il dito. Poi segnate qui chi avete scelto.")
        r.players.indices.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in row) {
                    val on = i in suspects
                    PushKey(
                        onClick = { suspects = if (on) suspects - i else (suspects + i).takeLast(wanted) },
                        color = if (on) Vermilion else FeltKey,
                        modifier = Modifier.weight(1f).semantics { selected = on },
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Column(Modifier.padding(horizontal = 6.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Pawn(i, 58.dp)
                            Text(r.players[i], fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Unmasked(r: Round) {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(0.5f, 260f)) }
    Row(
        Modifier.graphicsLayer { scaleX = drop.value; scaleY = drop.value },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        for (i in r.impostors.sorted()) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Pawn(i, if (r.impostors.size > 2) 100.dp else 132.dp, masked = true)
            Text(r.players[i], fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
private fun LastChancePage(r: Round, vm: ImpostoreViewModel) {
    val many = r.impostors.size > 1
    Page(footer = {
        MainButton("Parola sbagliata") { vm.update { Rules.lastChance(it, guessed = false) } }
        ChunkyButton("Parola indovinata", { vm.update { Rules.lastChance(it, guessed = true) } }, color = Brass)
    }) {
        Headline("Giù la maschera!")
        Unmasked(r)
        Body(
            if (many) "Avete un’ultima possibilità: mettetevi d’accordo e dite ad alta voce qual era la parola segreta."
            else "Hai un’ultima possibilità: di’ ad alta voce qual era la parola segreta."
        )
    }
}

@Composable
private fun ResultPage(r: Round, vm: ImpostoreViewModel) {
    val many = r.impostors.size > 1
    Page(footer = {
        MainButton("Un’altra mano") { vm.deal() }
        GhostButton("Cambia giocatori", vm::quit, color = FeltKey)
    }) {
        Headline(if (r.innocentsWin) "Vincono gli innocenti" else if (many) "Vincono gli impostori" else "Vince l’impostore")
        Unmasked(r)
        Column(
            Modifier.shadow(10.dp, RoundedCornerShape(18.dp)).background(Ivory, RoundedCornerShape(18.dp)).padding(horizontal = 28.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("La parola era", color = Ink.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(r.word.text, color = Ink, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        }
        Panel {
            r.players.indices.sortedByDescending { r.scores[it] }.forEach { i ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pawn(i, 30.dp, masked = i in r.impostors)
                    Text(r.players[i], Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (r.points(i) > 0) Text("+${r.points(i)}", color = Brass, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("${r.scores[i]}", fontSize = 20.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
