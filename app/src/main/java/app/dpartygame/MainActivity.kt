package app.dpartygame

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight.Companion.Black
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.*

private val ivory = Color(0xfffff3d9)
private val mint = Color(0xff76f4d0)
private val gold = Color(0xffffd260)
private val night = Color(0xff131129)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = ivory)) {
                Lobby { wave ->
                    val game = if (wave) com.flaviocecca.ondalunga.MainActivity::class.java
                               else it.topperia.game.MainActivity::class.java
                    startActivity(Intent(this, game))
                    @Suppress("DEPRECATION")
                    overridePendingTransition(R.anim.enter_game, R.anim.leave_lobby)
                }
            }
        }
    }
}

@Composable
private fun Lobby(open: (Boolean) -> Unit) {
    var pending by remember { mutableStateOf<Boolean?>(null) }
    var drawing by remember { mutableStateOf(false) }
    var spotlight by remember { mutableStateOf<Boolean?>(null) }
    val wave = rememberInfiniteTransition(label = "Oscillazione")
    val phase by wave.animateFloat(-1f, 1f,
        infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "Lancetta")
    LaunchedEffect(pending) {
        val choice = pending ?: return@LaunchedEffect
        if (drawing) {
            repeat(6) { spotlight = it % 2 == 0; delay(65L + it * 16) }
        }
        spotlight = choice
        delay(if (drawing) 325 else 125)
        open(choice)
        delay(400)
        pending = null
        drawing = false
        spotlight = null
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(
        listOf(Color(0xff31204b), night, Color(0xff201437)))).safeDrawingPadding(),
        contentAlignment = Alignment.Center) {
        val tall = (maxHeight * .31f).coerceIn(222.dp, 300.dp)
        Column(Modifier.widthIn(max = 540.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_launcher_art), "D", Modifier.size(44.dp).clip(CircleShape))
                Spacer(Modifier.width(12.dp))
                Text("Party Game", color = ivory, fontSize = 31.sp, fontWeight = Black, letterSpacing = (-1).sp)
            }
            Text("A cosa giochiamo?", color = ivory.copy(.78f), fontSize = 18.sp)
            for (isWave in listOf(true, false)) {
                GameTile(isWave, tall, phase, spotlight, pending == null) { pending = isWave }
            }
            OutlinedButton(onClick = { drawing = true; pending = kotlin.random.Random.nextBoolean() },
                enabled = pending == null, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                border = BorderStroke(1.dp, ivory.copy(.32f))) {
                Text(if (drawing) "Sorteggio in corso…" else "✦    Scegli per noi", fontSize = 17.sp, fontWeight = Bold)
            }
        }
    }
}

@Composable
private fun GameTile(wave: Boolean, height: Dp, phase: Float, focus: Boolean?, enabled: Boolean, play: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(when {
        pressed -> .96f
        focus == wave -> 1.035f
        focus != null -> .95f
        else -> 1f
    }, spring(.65f, 500f), label = "Pressione")
    val arrival = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(if (wave) 40 else 145)
        arrival.animateTo(1f, tween(490, easing = LinearOutSlowInEasing))
    }
    val accent = if (wave) mint else gold
    val colors = if (wave) listOf(Color(0xff155066), Color(0xff106e82))
                 else listOf(Color(0xff4a298e), Color(0xff803fbe))
    val shape = RoundedCornerShape(30.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = height).graphicsLayer {
        translationY = 48.dp.toPx() * (1 - arrival.value)
        alpha = arrival.value
        scaleX = scale
        scaleY = scale
    }.clip(shape).background(Brush.linearGradient(colors))
        .border(if (focus == wave) 3.dp else 1.dp, accent.copy(if (focus == wave) 1f else .38f), shape)
        .clickable(source, null, enabled, role = Role.Button, onClick = play)) {
        Canvas(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.42f).aspectRatio(1f).offset(x = 8.dp)) {
            val u = size.width / 150
            scale(u, u, Offset.Zero) {
                drawCircle(accent.copy(.1f), 91f, Offset(95f, 105f))
                if (wave) dial(phase) else podium(phase)
                for ((x,y) in listOf(27f to 46f, 115f to 27f, 132f to 65f)) {
                    rotate(phase * 24, Offset(x,y)) {
                        drawLine(ivory, Offset(x-4,y),Offset(x+4,y),2f)
                        drawLine(ivory, Offset(x,y-5),Offset(x,y+5),2f)
                    }
                }
            }
        }
        Column(Modifier.padding(21.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (wave) "2+ GIOCATORI    /    INDIZI" else "1–2 GIOCATORI    /    TRIVIA",
                color = accent, fontSize = 12.sp, fontWeight = Black, letterSpacing = 1.sp)
            Text(if (wave) "Onda Lunga" else "Topperia", color = ivory,
                fontSize = 33.sp, lineHeight = 37.sp, fontWeight = Black, letterSpacing = (-1).sp)
            Text(if (wave) "Un indizio per trovare il bersaglio segreto." else "Indovina le dieci voci in classifica.",
                Modifier.fillMaxWidth(.63f), color = ivory, fontSize = 16.sp, lineHeight = 21.sp)
            Spacer(Modifier.height(3.dp))
            Text("Gioca   →", Modifier.background(accent, CircleShape).padding(horizontal = 19.dp, vertical = 10.dp),
                fontSize = 16.sp, color = night, fontWeight = Black)
        }
    }
}

private fun DrawScope.dial(phase: Float) {
    val c = Offset(77f, 116f)
    drawArc(night, 180f, 180f, true, Offset(9f,48f), Size(136f,136f))
    for (i in 0..11) {
        val ink = when(i) { 7 -> gold; 6,8 -> Color(0xffff725c); else -> mint }
        drawArc(ink, 181f + 15*i, 13f, false, Offset(27f,66f), Size(100f,100f), style = Stroke(21f))
    }
    rotate(40f * phase, c) {
        drawLine(ivory, c, Offset(77f,49f), 5f, StrokeCap.Round)
    }
    drawRoundRect(night, Offset(6f,114f), Size(142f,13f), CornerRadius(7f))
    drawCircle(ivory, 11f, c)
    drawCircle(Color(0xffed545a), 6f, c)
}

private fun DrawScope.podium(phase: Float) {
    for (i in 0..2) {
        val h = listOf(46f,72f,33f)[i] + phase * (if (i == 1) 3 else -3)
        val x = 10f + i * 44
        drawRoundRect(listOf(mint,gold,Color(0xffff907e))[i], Offset(x,132-h),Size(40f,h),CornerRadius(7f))
        repeat(listOf(2,1,3)[i]) { j ->
            drawCircle(night, 3f, Offset(x + 20 + 9 * (j - listOf(.5f,0f,1f)[i]),146-h))
        }
    }
    val star = Path()
    repeat(10) { i ->
        val a = i * PI / 5 - PI / 2
        val r = if (i%2 == 0) 22 else 11
        val x = 74 + (cos(a)*r).toFloat()
        val y = 31 + (sin(a)*r).toFloat() + phase * 5
        if (i == 0) star.moveTo(x,y) else star.lineTo(x,y)
    }
    star.close()
    drawPath(star, gold)
}
