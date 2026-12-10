package com.mahmoud.englishjourney.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

// Ported one-to-one from the v0 SVG art (robot-mascot.tsx, game-icons.tsx, scenery.tsx).
// Drawing in the original viewBox units keeps every proportion the designer chose.

private val BODY_TOP = Color(0xFFFFFFFF)
private val BODY_BOTTOM = Color(0xFFD9EEE6)
private val BODY_STROKE = Color(0xFFBFE0D3)
private val SCREEN_TOP = Color(0xFF1B3B33)
private val SCREEN_BOTTOM = Color(0xFF0E241F)
private val EYE_IN = Color(0xFF7CF2D0)
private val EYE_OUT = Color(0xFF18B68E)
private val GREEN = Color(0xFF12876A)
private val AMBER = Color(0xFFF59E0B)

private inline fun DrawScope.viewBox(vbW: Float, vbH: Float, block: DrawScope.() -> Unit) {
    val s = minOf(size.width / vbW, size.height / vbH)
    scale(scaleX = s, scaleY = s, pivot = Offset.Zero) { block() }
}

/** Robo, the tutor: the full body, exactly as the v0 component draws it. */
@Composable
fun RobotMascot(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        viewBox(160f, 170f) {
            val bodyBrush = Brush.linearGradient(listOf(BODY_TOP, BODY_BOTTOM), Offset(0f, 20f), Offset(0f, 116f))
            val screenBrush = Brush.linearGradient(listOf(SCREEN_TOP, SCREEN_BOTTOM), Offset(32f, 36f), Offset(128f, 100f))
            val eyeBrush = Brush.radialGradient(listOf(EYE_IN, EYE_OUT), Offset(60f, 58f), 22f)

            // ground shadow
            drawOval(Color(0x1F14211D), Offset(36f, 156f), Size(88f, 12f))
            // antenna
            drawLine(Color(0xFF9FC9BA), Offset(80f, 22f), Offset(80f, 8f), strokeWidth = 4f, cap = StrokeCap.Round)
            drawCircle(AMBER, 7f, Offset(80f, 8f))
            drawCircle(Color(0xFFFFF3D6), 2.2f, Offset(78f, 6f))
            // head shell
            drawRoundRect(bodyBrush, Offset(18f, 20f), Size(124f, 96f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(42f))
            drawRoundRect(BODY_STROKE, Offset(18f, 20f), Size(124f, 96f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(42f), style = Stroke(2f))
            // ears
            drawRoundRect(GREEN, Offset(8f, 54f), Size(14f, 30f), androidx.compose.ui.geometry.CornerRadius(7f))
            drawRoundRect(GREEN, Offset(138f, 54f), Size(14f, 30f), androidx.compose.ui.geometry.CornerRadius(7f))
            // face screen
            drawRoundRect(screenBrush, Offset(32f, 36f), Size(96f, 64f), androidx.compose.ui.geometry.CornerRadius(30f))
            // eyes
            drawOval(eyeBrush, Offset(46f, 50f), Size(28f, 32f))
            drawOval(eyeBrush, Offset(86f, 50f), Size(28f, 32f))
            drawCircle(Color.White, 5f, Offset(64f, 60f))
            drawCircle(Color.White, 5f, Offset(104f, 60f))
            drawCircle(Color(0xB3FFFFFF), 2f, Offset(56f, 72f))
            drawCircle(Color(0xB3FFFFFF), 2f, Offset(96f, 72f))
            // smile
            val smile = Path().apply {
                moveTo(68f, 88f)
                quadraticTo(80f, 96f, 92f, 88f)
            }
            drawPath(smile, EYE_IN, style = Stroke(4f, cap = StrokeCap.Round))
            // cheeks
            drawOval(Color(0x80F59E0B), Offset(36f, 82.5f), Size(12f, 7f))
            drawOval(Color(0x80F59E0B), Offset(112f, 82.5f), Size(12f, 7f))
            // torso
            drawRoundRect(bodyBrush, Offset(44f, 112f), Size(72f, 44f), androidx.compose.ui.geometry.CornerRadius(22f))
            drawRoundRect(BODY_STROKE, Offset(44f, 112f), Size(72f, 44f), androidx.compose.ui.geometry.CornerRadius(22f), style = Stroke(2f))
            drawCircle(Color(0xFFE6F4EF), 9f, Offset(80f, 132f))
            drawCircle(GREEN, 9f, Offset(80f, 132f), style = Stroke(2.5f))
            val check = Path().apply {
                moveTo(76f, 132f); lineTo(79f, 135f); lineTo(84f, 129f)
            }
            drawPath(check, GREEN, style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // arms
            val armR = Path().apply {
                moveTo(114f, 124f); quadraticTo(138f, 112f, 142f, 92f)
            }
            drawPath(armR, BODY_STROKE, style = Stroke(10f, cap = StrokeCap.Round))
            drawCircle(GREEN, 9f, Offset(143f, 88f))
            val armL = Path().apply {
                moveTo(46f, 124f); quadraticTo(26f, 134f, 24f, 148f)
            }
            drawPath(armL, BODY_STROKE, style = Stroke(10f, cap = StrokeCap.Round))
            drawCircle(GREEN, 8f, Offset(24f, 150f))
        }
    }
}

/** The same robot cropped to its face, for the header avatar. */
@Composable
fun RobotFace(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        viewBox(64f, 64f) {
            drawRect(Color(0xFFE6F4EF), Offset.Zero, Size(64f, 64f))
            drawRoundRect(Color.White, Offset(10f, 16f), Size(44f, 36f), androidx.compose.ui.geometry.CornerRadius(16f))
            drawRoundRect(BODY_STROKE, Offset(10f, 16f), Size(44f, 36f), androidx.compose.ui.geometry.CornerRadius(16f), style = Stroke(1.5f))
            drawRoundRect(Color(0xFF14302A), Offset(15f, 21f), Size(34f, 24f), androidx.compose.ui.geometry.CornerRadius(11f))
            drawOval(Color(0xFF3EE0B4), Offset(20f, 26f), Size(10f, 12f))
            drawOval(Color(0xFF3EE0B4), Offset(34f, 26f), Size(10f, 12f))
            drawCircle(Color.White, 1.8f, Offset(26.5f, 30f))
            drawCircle(Color.White, 1.8f, Offset(40.5f, 30f))
            val smile = Path().apply { moveTo(28f, 40f); quadraticTo(32f, 43f, 36f, 40f) }
            drawPath(smile, Color(0xFF3EE0B4), style = Stroke(1.8f, cap = StrokeCap.Round))
            drawLine(Color(0xFF9FC9BA), Offset(32f, 16f), Offset(32f, 9f), strokeWidth = 2f, cap = StrokeCap.Round)
            drawCircle(AMBER, 3f, Offset(32f, 8f))
        }
    }
}

/** Streak flame from game-icons.tsx. */
@Composable
fun StreakFlame(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        viewBox(40f, 48f) {
            val outer = Path().apply {
                moveTo(20f, 2f)
                cubicTo(22f, 12f, 34f, 16f, 34f, 30f)
                cubicTo(34f, 40f, 27f, 46f, 20f, 46f)
                cubicTo(13f, 46f, 6f, 40f, 6f, 30f)
                cubicTo(6f, 23f, 10f, 19f, 13f, 16f)
                cubicTo(13f, 22f, 16f, 25f, 18f, 25f)
                cubicTo(16f, 16f, 18f, 8f, 20f, 2f)
                close()
            }
            drawPath(outer, Brush.verticalGradient(listOf(Color(0xFFFFB547), Color(0xFFE4572E)), 0f, 48f))
            val inner = Path().apply {
                moveTo(20f, 22f)
                cubicTo(22f, 28f, 27f, 30f, 27f, 36f)
                cubicTo(27f, 41f, 24f, 44f, 20f, 44f)
                cubicTo(16f, 44f, 13f, 41f, 13f, 36f)
                cubicTo(13f, 31f, 18f, 28f, 20f, 22f)
                close()
            }
            drawPath(inner, Brush.verticalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFF59E0B)), 0f, 48f))
        }
    }
}

/** XP star from game-icons.tsx. */
@Composable
fun XpStar(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        viewBox(48f, 48f) {
            val star = Path().apply {
                moveTo(24f, 4f)
                lineTo(29.9f, 16.2f); lineTo(43.3f, 18.1f); lineTo(33.6f, 27.5f)
                lineTo(35.9f, 40.8f); lineTo(24f, 34.5f); lineTo(12.1f, 40.8f)
                lineTo(14.4f, 27.5f); lineTo(4.7f, 18.1f); lineTo(18.1f, 16.2f)
                close()
            }
            drawPath(star, Brush.verticalGradient(listOf(Color(0xFFFFD66B), Color(0xFFF59E0B)), 0f, 48f))
            drawPath(star, Color(0xFFD98206), style = Stroke(1.5f, join = StrokeJoin.Round))
            drawLine(Color(0xFFFFF6D8), Offset(18f, 18f), Offset(22f, 17f), strokeWidth = 2.5f, cap = StrokeCap.Round)
        }
    }
}

/** Badge medal from game-icons.tsx. */
@Composable
fun BadgeMedal(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        viewBox(44f, 52f) {
            val ribbonL = Path().apply { moveTo(12f, 2f); lineTo(20f, 2f); lineTo(24f, 16f); lineTo(14f, 16f); close() }
            val ribbonR = Path().apply { moveTo(32f, 2f); lineTo(24f, 2f); lineTo(20f, 16f); lineTo(30f, 16f); close() }
            drawPath(ribbonL, Color(0xFFE4572E))
            drawPath(ribbonR, AMBER)
            drawCircle(
                brush = Brush.linearGradient(listOf(Color(0xFF2BB58F), Color(0xFF0B6B53)), Offset(5f, 15f), Offset(39f, 49f)),
                radius = 17f,
                center = Offset(22f, 32f)
            )
            drawCircle(Color(0xFFE6F4EF), 17f, Offset(22f, 32f), style = Stroke(3f))
            val star = Path().apply {
                moveTo(22f, 22f); lineTo(25f, 28.2f); lineTo(31.8f, 29.2f); lineTo(26.9f, 34f)
                lineTo(28.1f, 40.7f); lineTo(22f, 37.5f); lineTo(15.9f, 40.7f); lineTo(17.1f, 34f)
                lineTo(12.2f, 29.2f); lineTo(19f, 28.2f); close()
            }
            drawPath(star, Color.White)
        }
    }
}

/** Lucide-style bell, drawn instead of a glyph. */
@Composable
fun BellIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF1C2430)) {
    Canvas(modifier) {
        viewBox(24f, 24f) {
            val body = Path().apply {
                moveTo(6f, 8f)
                cubicTo(6f, 4.7f, 8.7f, 2f, 12f, 2f)
                cubicTo(15.3f, 2f, 18f, 4.7f, 18f, 8f)
                cubicTo(18f, 14f, 20f, 16f, 20f, 16f)
                lineTo(4f, 16f)
                cubicTo(4f, 16f, 6f, 14f, 6f, 8f)
                close()
            }
            drawPath(body, tint, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(tint, Offset(10f, 20f), Offset(14f, 20f), strokeWidth = 1.8f, cap = StrokeCap.Round)
        }
    }
}

/** Lucide-style moon, drawn instead of a glyph. */
@Composable
fun MoonIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF1C2430)) {
    Canvas(modifier) {
        viewBox(24f, 24f) {
            val moon = Path().apply {
                moveTo(21f, 12.8f)
                cubicTo(20.2f, 17.2f, 16.4f, 20.5f, 12f, 20.5f)
                cubicTo(7.1f, 20.5f, 3.5f, 16.5f, 3.5f, 11.6f)
                cubicTo(3.5f, 7.2f, 6.8f, 3.4f, 11.2f, 2.6f)
                cubicTo(9.6f, 4.1f, 8.7f, 6.3f, 8.7f, 8.6f)
                cubicTo(8.7f, 13.5f, 12.4f, 17.2f, 17.3f, 17.2f)
                cubicTo(18.6f, 17.2f, 19.9f, 16.9f, 21f, 16.4f)
                close()
            }
            drawPath(moon, tint, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** HomeHeroArt: sky, sun, clouds, a town on the hills and two foreground ridges. */
@Composable
fun HomeHeroArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sx = w / 390f
        val sy = h / 300f
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFFDCEFE5), Color(0xFFFFF7EF))),
            size = size
        )
        drawCircle(Color(0xFFFFD66B).copy(alpha = 0.85f), 34f * sx, Offset(300f * sx, 70f * sy))
        drawCircle(Color(0xFFFFD66B).copy(alpha = 0.18f), 52f * sx, Offset(300f * sx, 70f * sy))
        cloud(80f * sx, 60f * sy, 0.9f * sx, Color.White)
        cloud(230f * sx, 110f * sy, 0.6f * sx, Color.White)
        cloud(350f * sx, 150f * sy, 0.7f * sx, Color.White)

        val town = Color(0xFFB9D9C6)
        drawRect(town.copy(alpha = 0.55f), Offset(40f * sx, 150f * sy), Size(16f * sx, 80f * sy))
        val roof1 = Path().apply {
            moveTo(40f * sx, 150f * sy); lineTo(48f * sx, 128f * sy); lineTo(56f * sx, 150f * sy); close()
        }
        drawPath(roof1, town.copy(alpha = 0.55f))
        drawRect(town.copy(alpha = 0.55f), Offset(64f * sx, 176f * sy), Size(40f * sx, 54f * sy))
        val roof2 = Path().apply {
            moveTo(64f * sx, 176f * sy); quadraticTo(84f * sx, 152f * sy, 104f * sx, 176f * sy); close()
        }
        drawPath(roof2, town.copy(alpha = 0.55f))
        drawRect(town.copy(alpha = 0.55f), Offset(112f * sx, 186f * sy), Size(24f * sx, 44f * sy))
        drawRect(town.copy(alpha = 0.55f), Offset(140f * sx, 170f * sy), Size(30f * sx, 60f * sy))
        val roof3 = Path().apply {
            moveTo(140f * sx, 170f * sy); lineTo(155f * sx, 156f * sy); lineTo(170f * sx, 170f * sy); close()
        }
        drawPath(roof3, town.copy(alpha = 0.55f))
        drawRect(town.copy(alpha = 0.55f), Offset(260f * sx, 180f * sy), Size(26f * sx, 50f * sy))
        drawRect(town.copy(alpha = 0.55f), Offset(292f * sx, 164f * sy), Size(18f * sx, 66f * sy))
        val roof4 = Path().apply {
            moveTo(292f * sx, 164f * sy); lineTo(301f * sx, 144f * sy); lineTo(310f * sx, 164f * sy); close()
        }
        drawPath(roof4, town.copy(alpha = 0.55f))
        drawRect(town.copy(alpha = 0.55f), Offset(316f * sx, 190f * sy), Size(36f * sx, 40f * sy))

        val hill = Path().apply {
            moveTo(0f, 196f * sy)
            quadraticTo(90f * sx, 156f * sy, 190f * sx, 190f * sy)
            quadraticTo(290f * sx, 224f * sy, 390f * sx, 176f * sy)
            lineTo(390f * sx, 300f * sy); lineTo(0f, 300f * sy); close()
        }
        drawPath(hill, Color(0xFFC9E4D4))
        val hillDeep = Path().apply {
            moveTo(0f, 230f * sy)
            quadraticTo(110f * sx, 194f * sy, 220f * sx, 226f * sy)
            quadraticTo(310f * sx, 258f * sy, 390f * sx, 216f * sy)
            lineTo(390f * sx, 300f * sy); lineTo(0f, 300f * sy); close()
        }
        drawPath(hillDeep, Color(0xFFA9CFB9).copy(alpha = 0.55f))
        val base = Path().apply {
            moveTo(0f, 300f * sy)
            lineTo(0f, 270f * sy)
            quadraticTo(120f * sx, 250f * sy, 230f * sx, 272f * sy)
            quadraticTo(320f * sx, 290f * sy, 390f * sx, 268f * sy)
            lineTo(390f * sx, 300f * sy); close()
        }
        drawPath(base, Color(0xFFFFF7EF))
    }
}

private fun DrawScope.cloud(x: Float, y: Float, s: Float, tint: Color) {
    drawOval(tint, Offset(x - 34f * s, y + 10f * s - 12f * s), Size(68f * s, 24f * s))
    drawCircle(tint, 14f * s, Offset(x - 12f * s, y + 2f * s))
    drawCircle(tint, 18f * s, Offset(x + 10f * s, y - 2f * s))
}

/** Ported from game-icons.tsx TreasureChest. */
@Composable
fun TreasureChest(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.width / 64f
        val sy = size.height / 56f
        fun p(vararg pts: Float): Path = Path().apply {
            moveTo(pts[0] * s, pts[1] * sy)
            var i = 2
            while (i + 1 < pts.size) {
                lineTo(pts[i] * s, pts[i + 1] * sy)
                i += 2
            }
            close()
        }
        drawOval(Color(0x2614211D), Offset(6f * s, 48.5f * sy), Size(52f * s, 7f * sy))
        drawPath(p(6f, 24f, 6f, 6f, 32f, 6f, 58f, 6f, 58f, 24f), Color(0xFFB5652A))
        drawPath(p(10f, 22f, 12f, 10f, 32f, 10f, 52f, 10f, 54f, 22f), Color(0xFFD27B36))
        drawRoundRect(Color(0xFF9B5222), Offset(6f * s, 24f * sy), Size(52f * s, 26f * sy), CornerRadius(4f * s, 4f * sy))
        drawRect(Color(0xFFF5B53A), Offset(6f * s, 24f * sy), Size(52f * s, 6f * sy))
        drawRect(Color(0xFFF5B53A), Offset(14f * s, 6f * sy), Size(5f * s, 44f * sy))
        drawRect(Color(0xFFF5B53A), Offset(45f * s, 6f * sy), Size(5f * s, 44f * sy))
        drawRoundRect(
            Color(0xFFFFD66B), Offset(26f * s, 22f * sy), Size(12f * s, 14f * sy),
            CornerRadius(3f * s, 3f * sy)
        )
        drawRoundRect(
            Color(0xFFC47F0C), Offset(26f * s, 22f * sy), Size(12f * s, 14f * sy),
            CornerRadius(3f * s, 3f * sy), style = Stroke(1.5f * s)
        )
        drawCircle(Color(0xFF7A3E14), 2f * s, Offset(32f * s, 29f * sy))
        drawCircle(Color(0xFFFFF3C4), 2f * s, Offset(26f * s, 8f * sy))
        drawPath(
            p(50f, 2f, 51.2f, 4.8f, 54f, 6f, 51.2f, 7.2f, 50f, 10f, 48.8f, 7.2f, 46f, 6f, 48.8f, 4.8f),
            Color(0xFFFFD66B)
        )
    }
}

/** Ported from game-icons.tsx Coin. */
@Composable
fun Coin(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        val u = r / 12f
        drawCircle(Color(0xFFF5B53A), r, c)
        drawCircle(Color(0xFFC47F0C), r, c, style = Stroke(1.5f * u))
        drawCircle(Color(0xFFFFE39A), 6.5f * u, c, style = Stroke(1.5f * u))
        val arc = Path().apply {
            moveTo(c.x - 3f * u, c.y - 3f * u)
            quadraticTo(c.x, c.y - 5f * u, c.x + 2f * u, c.y - 3f * u)
        }
        drawPath(arc, Color(0xFFFFF6D8), style = Stroke(1.5f * u, cap = StrokeCap.Round))
    }
}
