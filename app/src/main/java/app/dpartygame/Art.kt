package app.dpartygame

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal val Ivory = Color(0xFFFFF4DC)
internal val Vermilion = Color(0xFFD93A2B)
internal val Brass = Color(0xFFF0BE55)
internal val Ink = Color(0xFF1B0B1E)

/** A drawing made on a [width] x [height] board, scaled to fit and centred. */
@Composable
internal fun Art(modifier: Modifier, width: Float, height: Float, draw: DrawScope.() -> Unit) {
    Canvas(modifier) {
        val unit = min(size.width / width, size.height / height)
        translate((size.width - width * unit) / 2f, (size.height - height * unit) / 2f) {
            scale(unit, unit, Offset.Zero) { draw() }
        }
    }
}

private fun lit(color: Color, top: Float, bottom: Float) =
    Brush.verticalGradient(listOf(lerp(color, Color.White, 0.32f), color, lerp(color, Color.Black, 0.12f)), top, bottom)

private fun shade(color: Color) = lerp(color, Color.Black, 0.45f)

/** The same shape twice: a dark copy [depth] below makes it look cut out of thick wood. */
private fun DrawScope.cutout(path: Path, color: Color, depth: Float, top: Float, bottom: Float) {
    for (step in 1..2) translate(top = depth * step / 2f) { drawPath(path, shade(color)) }
    drawPath(path, lit(color, top, bottom))
    drawPath(path, Color.White.copy(alpha = 0.28f), style = Stroke(1f, join = StrokeJoin.Round))
}

// ---------------------------------------------------------------------------------------
// The impostor's cast: wooden pawns and one red mask
// ---------------------------------------------------------------------------------------

private val PawnBody = Path().apply {
    moveTo(50f, 36f)
    cubicTo(64f, 36f, 92f, 44f, 95f, 56f)
    cubicTo(97f, 67f, 82f, 67f, 72f, 65f)
    cubicTo(74f, 79f, 85f, 92f, 87f, 101f)
    quadraticTo(88f, 107f, 82f, 107f)
    lineTo(62f, 107f)
    cubicTo(57f, 107f, 55f, 98f, 50f, 91f)
    cubicTo(45f, 98f, 43f, 107f, 38f, 107f)
    lineTo(18f, 107f)
    quadraticTo(12f, 107f, 13f, 101f)
    cubicTo(15f, 92f, 26f, 79f, 28f, 65f)
    cubicTo(18f, 67f, 3f, 67f, 5f, 56f)
    cubicTo(8f, 44f, 36f, 36f, 50f, 36f)
    close()
}

private val MaskShape = Path().apply {
    moveTo(3f, 16f)
    cubicTo(16f, 1f, 38f, 5f, 50f, 15f)
    cubicTo(62f, 5f, 84f, 1f, 97f, 16f)
    cubicTo(100f, 36f, 88f, 53f, 71f, 50f)
    cubicTo(60f, 48f, 56f, 38f, 50f, 35f)
    cubicTo(44f, 38f, 40f, 48f, 29f, 50f)
    cubicTo(12f, 53f, 0f, 36f, 3f, 16f)
    close()
}

private fun eye(cx: Float, tilt: Float) = Path().apply {
    moveTo(cx - 13f, 28f + tilt)
    quadraticTo(cx, 15f, cx + 13f, 28f - tilt)
    quadraticTo(cx, 40f, cx - 13f, 28f + tilt)
    close()
}

private val LeftEye = eye(28f, -2.5f)
private val RightEye = eye(72f, 2.5f)

/** Venetian half mask on a 100 x 56 board; [look] from -1 to 1 moves the eyes. */
internal fun DrawScope.mask(look: Float) {
    cutout(MaskShape, Vermilion, 5f, 2f, 52f)
    drawPath(MaskShape, Brass, style = Stroke(2.2f, join = StrokeJoin.Round))
    for ((path, cx) in listOf(LeftEye to 28f, RightEye to 72f)) {
        drawPath(path, Ivory)
        drawCircle(Ink, 5.2f, Offset(cx + look * 5.5f, 27.5f))
        drawCircle(Ivory, 1.5f, Offset(cx + look * 5.5f + 1.8f, 25.6f))
        drawPath(path, shade(Vermilion), style = Stroke(2.4f, join = StrokeJoin.Round))
    }
    val gem = Path().apply { moveTo(50f, 16f); lineTo(54.5f, 22f); lineTo(50f, 28f); lineTo(45.5f, 22f); close() }
    drawPath(gem, Brass)
}

/** A pawn on a 100 x 113 board, wearing the mask when [masked]. */
internal fun DrawScope.pawn(color: Color, masked: Boolean = false, look: Float = 0f) {
    cutout(PawnBody, color, 5f, 34f, 107f)
    drawCircle(shade(color), 21f, Offset(50f, 28f))
    drawCircle(lit(color, 2f, 45f), 21f, Offset(50f, 24f))
    drawCircle(Color.White.copy(alpha = 0.3f), 5f, Offset(42f, 14f))
    if (masked) translate(19f, 9f) { scale(0.62f, 0.62f, Offset.Zero) { mask(look) } }
}

// ---------------------------------------------------------------------------------------
// Covers of the boxes in the lobby, all on a 100 x 76 board. [t] swings between -1 and 1.
// ---------------------------------------------------------------------------------------

internal fun DrawScope.dialCover(t: Float) {
    val c = Offset(50f, 62f)
    fun half(r: Float, brush: Brush) = drawArc(brush, 180f, 180f, true, c - Offset(r, r), Size(r * 2, r * 2))
    half(49f, Brush.verticalGradient(listOf(Color(0xFF7FB0FF), Color(0xFF2A4A9E)), 12f, 62f))
    half(43f, Brush.verticalGradient(listOf(Color(0xFFFFFDF4), Color(0xFFE6D3A6)), 18f, 62f))
    for (i in 0..14) rotate(-84f + i * 12f, c) {
        drawLine(Color(0xFF9A8A66), Offset(50f, 21f), Offset(50f, if (i % 7 == 0) 27f else 24f), 0.9f)
    }
    listOf(0xFFF2B84B, 0xFFE8743B, 0xFF3BA7C9, 0xFFE8743B, 0xFFF2B84B).forEachIndexed { i, color ->
        drawArc(Color(color), 282f + i * 10f, 10f, true, c - Offset(35f, 35f), Size(70f, 70f))
    }
    rotate(t * 38f, c) {
        drawLine(Color.Black.copy(alpha = 0.2f), c + Offset(1.5f, 1f), Offset(51.5f, 26f), 3f, StrokeCap.Round)
        drawLine(Color(0xFFD7263D), c, Offset(50f, 25f), 3f, StrokeCap.Round)
    }
    drawRoundRect(Color(0xFF101D45), Offset(0f, 63f), Size(100f, 11f), CornerRadius(5f))
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF6A97EE), Color(0xFF2A4A9E)), 60f, 70f),
        Offset(0f, 60f), Size(100f, 10f), CornerRadius(5f),
    )
    drawCircle(Color(0xFF7D1020), 9.5f, c + Offset(0f, 2f))
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFF7A86), Color(0xFFC21A31)), 52f, 72f), 9.5f, c)
}

internal fun DrawScope.podiumCover(t: Float) {
    fun step(x: Float, height: Float, color: Color, pips: Int) {
        val top = 71f - height
        drawRoundRect(shade(color), Offset(x, top + 4f), Size(29f, height), CornerRadius(5f))
        drawRoundRect(lit(color, top, 71f), Offset(x, top), Size(29f, height), CornerRadius(5f))
        repeat(pips) { drawCircle(Ink, 2.1f, Offset(x + 14.5f + (it - (pips - 1) / 2f) * 6.5f, top + 9f)) }
    }
    step(4f, 27f + t, Color(0xFF3EE6D0), 2)
    step(67f, 19f - t, Color(0xFFFF6F91), 3)
    step(35.5f, 39f, Color(0xFFFFD23F), 1)
    val star = Path()
    repeat(10) { i ->
        val angle = i * PI / 5 - PI / 2
        val r = if (i % 2 == 0) 15f else 7f
        val p = Offset(50f + (cos(angle) * r).toFloat(), 16f + (sin(angle) * r).toFloat())
        if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
    }
    star.close()
    translate(top = t * 1.6f) { rotate(t * 9f, Offset(50f, 16f)) { cutout(star, Color(0xFFFFD23F), 3f, 1f, 30f) } }
}

private val Heart = Path().apply {
    moveTo(0f, 22f)
    cubicTo(-38f, -2f, -24f, -28f, 0f, -11f)
    cubicTo(24f, -28f, 38f, -2f, 0f, 22f)
    close()
}

internal fun DrawScope.heartsCover(t: Float) {
    fun heart(center: Offset, tilt: Float, grow: Float, color: Color) =
        translate(center.x, center.y) {
            rotate(tilt, Offset.Zero) { scale(grow, grow, Offset.Zero) { cutout(Heart, color, 4f, -20f, 22f) } }
        }
    heart(Offset(34f, 34f), -14f, 1.12f - t * 0.05f, Color(0xFFFF8A5B))
    heart(Offset(63f, 43f), 12f, 1.22f + t * 0.05f, Color(0xFFC21D4F))
}

internal fun DrawScope.impostorCover(t: Float) {
    fun placed(x: Float, y: Float, size: Float, color: Color, masked: Boolean) =
        translate(x, y) { scale(size, size, Offset.Zero) { pawn(color, masked, t) } }
    placed(-1f, 18f, 0.5f, Color(0xFF63C7E8), false)
    placed(51f, 18f, 0.5f, Color(0xFFF2B84B), false)
    placed(16f, 0f, 0.67f, Color(0xFFF4E8CC), true)
}

private val LetterA = Path().apply {
    moveTo(-5f, -14f)
    lineTo(5f, -14f)
    lineTo(14f, 14f)
    lineTo(6.5f, 14f)
    lineTo(4.6f, 8f)
    lineTo(-4.6f, 8f)
    lineTo(-6.5f, 14f)
    lineTo(-14f, 14f)
    close()
    // the hole
    moveTo(0f, -7.5f)
    lineTo(-2.8f, 2.4f)
    lineTo(2.8f, 2.4f)
    close()
}

/** A sheet with a column for each category, the letter in play and a pencil at work. */
internal fun DrawScope.notepad(t: Float) {
    val columns = listOf(Color(0xFFD93A2B), Color(0xFF2F8FE0), Color(0xFF2FA36B), Color(0xFF8A55D0))
    rotate(-5f, Offset(46f, 40f)) {
        drawRoundRect(Color(0xFF6E3A08), Offset(8f, 11f), Size(74f, 62f), CornerRadius(5f))
        drawRoundRect(Brush.verticalGradient(listOf(Color.White, Ivory), 6f, 68f), Offset(8f, 6f), Size(74f, 62f), CornerRadius(5f))
        columns.forEachIndexed { i, color ->
            val x = 12f + i * 17f
            drawRoundRect(lit(color, 10f, 18f), Offset(x, 10f), Size(15f, 8f), CornerRadius(2.5f))
            for (row in 0..4) {
                val y = 26f + row * 8.5f
                drawLine(Color(0xFFBFD3E0), Offset(x, y + 2.5f), Offset(x + 15f, y + 2.5f), 0.7f)
                // the last word is still being written
                if (row < 2 || (row == 2 && i < 2)) drawLine(Ink.copy(alpha = 0.75f), Offset(x + 1f, y), Offset(x + 9f + (i * 5 + row * 3) % 5, y), 2.2f, StrokeCap.Round)
            }
        }
    }
    translate(28f, 55f) { rotate(-8f + t * 4f, Offset.Zero) { scale(1.05f, 1.05f, Offset.Zero) { cutout(LetterA, Vermilion, 4f, -14f, 14f) } } }
    translate(56f + t * 3f, 47f) {
        rotate(38f + t * 3f, Offset.Zero) {
            val tip = Path().apply { moveTo(0f, 0f); lineTo(-4.5f, -10f); lineTo(4.5f, -10f); close() }
            drawPath(tip, Color(0xFFF3D2A2))
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(-1.6f, -3.6f); lineTo(1.6f, -3.6f); close() }, Ink)
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF5FC7E8), Color(0xFF1C7FA6)), -4.5f, 4.5f), Offset(-4.5f, -38f), Size(9f, 28f))
            drawRect(Color(0xFFC9CED6), Offset(-4.5f, -42f), Size(9f, 4f))
            drawRoundRect(Color(0xFFFF9EB8), Offset(-4.5f, -48f), Size(9f, 7f), CornerRadius(3f))
        }
    }
}

private val Figure1 = Path().apply {
    moveTo(-4f, -22f)
    lineTo(7f, -22f)
    lineTo(7f, 22f)
    lineTo(-4f, 22f)
    lineTo(-4f, -9f)
    lineTo(-12f, -5f)
    lineTo(-12f, -15f)
    close()
}

private val PercentSign = Path().apply {
    for (y in listOf(-12f, 12f)) {
        addOval(Rect(Offset(y * 1.08f, y), 9.5f))
        // the hole
        addOval(Rect(Offset(y * 1.08f, y), 4f))
    }
    fillType = PathFillType.EvenOdd
}

private val PercentBar = Path().apply {
    moveTo(9f, -22f)
    lineTo(16f, -22f)
    lineTo(-9f, 22f)
    lineTo(-16f, 22f)
    close()
}

/** A hundred seats in the dark, and the one that stays lit. */
internal fun DrawScope.onePercent(t: Float) {
    val gold = Color(0xFFFFC94D)
    for (i in 0 until 100) drawCircle(Color.White.copy(alpha = 0.16f), 2.1f, Offset(5f + i % 10 * 10f, 3f + i / 10 * 7.8f))
    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.42f + t * 0.1f), Color.Transparent), Offset(50f, 38f), 50f), 50f, Offset(50f, 38f))
    translate(27f, 37f + t) { cutout(Figure1, gold, 5f, -22f, 22f) }
    translate(66f, 37f - t) {
        cutout(PercentBar, gold, 5f, -22f, 22f)
        cutout(PercentSign, gold, 5f, -22f, 22f)
    }
}

/** A die on a 40 x 44 board. */
internal fun DrawScope.die(face: Int) {
    drawRoundRect(shade(Vermilion), Offset(2f, 6f), Size(36f, 36f), CornerRadius(9f))
    drawRoundRect(lit(Vermilion, 2f, 38f), Offset(2f, 2f), Size(36f, 36f), CornerRadius(9f))
    for (x in -1..1) for (y in -1..1) {
        val on = when {
            x == 0 && y == 0 -> face % 2 == 1
            x == 0 -> false
            y == 0 -> face == 6
            x == y -> face >= 2
            else -> face >= 4
        }
        if (on) drawCircle(Ivory, 3.4f, Offset(20f + x * 10f, 20f + y * 10f))
    }
}

/** Fan of light behind the title, turned by [angle] degrees. */
internal fun DrawScope.sunburst(center: Offset, angle: Float) {
    val r = size.height * 1.2f
    for (i in 0 until 14) drawArc(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.17f), Color.Transparent), center, r * 0.8f),
        angle + i * 360f / 14, 360f / 28, true, center - Offset(r, r), Size(r * 2, r * 2),
    )
}

