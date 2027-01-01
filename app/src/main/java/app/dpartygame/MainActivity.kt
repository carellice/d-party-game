package app.dpartygame

import android.app.Activity
import android.content.Intent
import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight.Companion.Black
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.text.font.FontWeight.Companion.ExtraBold
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.dpartygame.impostore.ImpostoreActivity
import app.dpartygame.nomicose.NomiCoseActivity
import app.dpartygame.unosucento.UnoSuCentoActivity
import com.flaviocecca.ondalunga.LocalSfx
import com.flaviocecca.ondalunga.SettingsStore
import com.flaviocecca.ondalunga.Sfx
import com.flaviocecca.ondalunga.Sound
import com.flaviocecca.ondalunga.ui.LogoInk
import com.flaviocecca.ondalunga.ui.LogoWord
import com.flaviocecca.ondalunga.ui.PushKey
import com.funcouple.app.PIN_PASSED
import kotlinx.coroutines.delay
import kotlin.math.PI

private enum class Game(
    val title: String,
    val blurb: String,
    val players: String,
    val activity: Class<out Activity>,
    val box: Color,
    val ink: Color,
    val cover: DrawScope.(Float) -> Unit,
) {
    WAVE("Onda Lunga", "Un indizio, un bersaglio", "2+", com.flaviocecca.ondalunga.MainActivity::class.java,
        Color(0xFF1D3473), Ivory, DrawScope::dialCover),
    IMPOSTOR("Impostore", "Uno di voi sta mentendo", "3–12", ImpostoreActivity::class.java,
        Color(0xFF146350), Ivory, DrawScope::impostorCover),
    TOP("Topperia", "Indovina la top 10", "1–2", it.topperia.game.MainActivity::class.java,
        Color(0xFF5A2BB8), Ivory, DrawScope::podiumCover),
    NAMES("Nomi, Cose…", "Animali e Città", "1–12", NomiCoseActivity::class.java,
        Color(0xFFFFC53D), Color(0xFF4A2500), DrawScope::notepad),
    HUNDRED("Uno su cento", "Ragiona fino all’1%", "1–12", UnoSuCentoActivity::class.java,
        Color(0xFF2A2F4A), Color(0xFFFFE3A0), DrawScope::onePercent),
    COUPLE("FunCouple", "Solo per voi due", "2", com.funcouple.app.MainActivity::class.java,
        Color(0xFFFFDCCB), Color(0xFF6B1030), DrawScope::heartsCover),
}

/** The draw is for the whole group, so the game for couples stays out of it. */
private val Drawable = Game.entries - Game.COUPLE

private val TitleInk = LogoInk(listOf(Color.White, Ivory, Color(0xFFFFD27A)), Color(0xFF6B1030))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(TRANSPARENT), SystemBarStyle.dark(TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(darkColorScheme()) {
                val context = LocalContext.current.applicationContext
                val sfx = remember { SettingsStore(context).let { store -> Sfx(context) { store.value } } }
                DisposableEffect(Unit) { onDispose { sfx.release() } }
                // the boxes are drawn to size: cap very large system fonts, and shrink the text with them on narrow screens
                val density = LocalDensity.current
                val textScale = density.fontScale.coerceAtMost(1.15f) * (LocalConfiguration.current.screenWidthDp / 400f).coerceAtMost(1f)
                CompositionLocalProvider(
                    LocalSfx provides sfx,
                    LocalDensity provides Density(density.density, textScale),
                ) {
                    Lobby { game ->
                        // only the PIN dialog leads to FunCouple
                        startActivity(Intent(this, game.activity).putExtra(PIN_PASSED, game == Game.COUPLE))
                        @Suppress("DEPRECATION")
                        overridePendingTransition(R.anim.enter_game, R.anim.leave_lobby)
                    }
                }
            }
        }
    }
}

@Composable
private fun Lobby(open: (Game) -> Unit) {
    var pending by remember { mutableStateOf<Game?>(null) }
    var drawing by remember { mutableStateOf(false) }
    var spotlight by remember { mutableStateOf<Game?>(null) }
    var asking by remember { mutableStateOf(false) }
    if (asking) PinDialog(Game.COUPLE.title, { asking = false }) { asking = false; pending = Game.COUPLE }
    var face by remember { mutableIntStateOf(5) }
    val sfx = LocalSfx.current
    val roll = remember { Animatable(0f) }
    LaunchedEffect(pending) {
        val choice = pending ?: return@LaunchedEffect
        if (drawing) {
            // the light runs over the boxes and slows down on the chosen one
            val steps = Drawable.size * 4 + Drawable.indexOf(choice)
            for (step in 0..steps) {
                spotlight = Drawable[step % Drawable.size]
                face = (face + step) % 6 + 1
                sfx?.play(Sound.TICK)
                delay(45L + 190L * step * step / (steps * steps))
            }
            sfx?.play(Sound.BULLSEYE)
        }
        spotlight = choice
        delay(if (drawing) 600 else 125)
        open(choice)
        delay(400)
        pending = null
        drawing = false
        spotlight = null
    }
    LaunchedEffect(drawing) {
        if (drawing) {
            roll.snapTo(0f)
            roll.animateTo(1080f, tween(1700, easing = LinearOutSlowInEasing))
        }
    }
    val motion = rememberInfiniteTransition(label = "Palco")
    val sway = motion.animateFloat(-1f, 1f, infiniteRepeatable(tween(1900), RepeatMode.Reverse), label = "Oscillazione")
    val rays = motion.animateFloat(0f, 360f, infiniteRepeatable(tween(90_000, easing = LinearEasing)), label = "Raggi")
    val wave = motion.animateFloat(0f, 2f * PI.toFloat(), infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "Titolo")

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFF7E57), Color(0xFFC92A55), Color(0xFF7A123F)))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { sunburst(Offset(size.width / 2, size.height * 0.15f), rays.value) }
        BoxWithConstraints(Modifier.safeDrawingPadding().widthIn(max = 540.dp)) {
            // title, die and gaps keep their size; the three shelves share the rest
            val shelf = ((maxHeight - 320.dp) / 3).coerceIn(164.dp, 290.dp)
            Column(
                Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Title(wave)
                Game.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        for (game in row) GameBox(game, shelf, sway, spotlight, pending == null, Modifier.weight(1f)) {
                            if (game == Game.COUPLE) asking = true else pending = game
                        }
                    }
                }
                PushKey(
                    onClick = { drawing = true; pending = Drawable.random() },
                    color = Ivory,
                    modifier = Modifier.fillMaxWidth().height(76.dp),
                    depth = 8.dp,
                    shape = RoundedCornerShape(24.dp),
                    enabled = pending == null,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Art(Modifier.size(42.dp, 46.dp), 40f, 44f) { rotate(roll.value, Offset(20f, 21f)) { die(face) } }
                        Text(if (drawing) "Il dado rotola…" else "Scegli per noi", color = Ink, fontSize = 21.sp, fontWeight = Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun Title(wave: State<Float>) {
    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) { intro.animateTo(1f, tween(1100, easing = LinearEasing)) }
    Column(
        Modifier.clearAndSetSemantics { contentDescription = "D Party Game" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoWord("PARTY", 0, TitleInk, wave.value, intro.value, 0.98f)
        LogoWord("GAME", 5, TitleInk, wave.value, intro.value, 0.98f, Modifier.offset(y = (-8).dp))
    }
}

/** A board game box seen from the front: cover art, a badge with the players, the name on the lid. */
@Composable
private fun GameBox(
    game: Game,
    height: Dp,
    sway: State<Float>,
    spotlight: Game?,
    enabled: Boolean,
    modifier: Modifier,
    play: () -> Unit,
) {
    val lit = spotlight == game
    val lift by animateFloatAsState(if (lit) 1.06f else if (spotlight != null) 0.94f else 1f, spring(0.6f, 700f), label = "Risalto")
    val dim by animateFloatAsState(if (spotlight != null && !lit) 0.55f else 1f, label = "Ombra")
    val arrival = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120L + game.ordinal * 90L)
        arrival.animateTo(1f, spring(0.68f, 240f))
    }
    PushKey(
        onClick = play,
        color = game.box,
        modifier = modifier.height(height).graphicsLayer {
            translationY = 90.dp.toPx() * (1 - arrival.value)
            rotationZ = (1 - arrival.value) * if (game.ordinal % 2 == 0) -9f else 9f
            alpha = arrival.value.coerceIn(0f, 1f) * dim
            scaleX = lift
            scaleY = lift
        },
        depth = 11.dp,
        shape = RoundedCornerShape(24.dp),
        enabled = enabled,
    ) {
        Column(Modifier.fillMaxSize().padding(vertical = 14.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Art(Modifier.fillMaxSize().padding(start = 6.dp, end = 6.dp, top = 26.dp, bottom = 6.dp), 100f, 76f) { game.cover(this, sway.value) }
                Text(
                    "${game.players} giocatori",
                    Modifier.padding(start = 14.dp).background(game.ink, CircleShape).padding(horizontal = 9.dp, vertical = 2.dp),
                    color = game.box, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = ExtraBold,
                )
            }
            Text(game.title, Modifier.padding(horizontal = 14.dp), color = game.ink, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = Black, letterSpacing = (-0.4).sp, maxLines = 1)
            Text(
                game.blurb, Modifier.padding(horizontal = 14.dp), color = game.ink.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
