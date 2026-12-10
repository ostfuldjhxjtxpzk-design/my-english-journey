package com.mahmoud.englishjourney.ui.path

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.data.NodeState
import com.mahmoud.englishjourney.data.PathNode
import com.mahmoud.englishjourney.ui.feedback.Mascot
import com.mahmoud.englishjourney.ui.feedback.MascotState
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise
import com.mahmoud.englishjourney.ui.theme.ltr

private val ROW_HEIGHT = 108.dp
private val AMPLITUDE = 56.dp
private val TRACK = Color(0xFFD9E4DE)
private val INK_ON_ACCENT = Color(0xFFFFFFFF)
private val LOCKED_FILL = Color(0xFFEFEDE7)
private val LOCKED_RING = Color(0xFFCFD6CF)
private val OFFSETS = listOf(0f, 0.62f, 1f, 0.62f, 0f, -0.62f, -1f, -0.62f)

private fun offsetFor(i: Int): Float = OFFSETS[i % OFFSETS.size]

/**
 * A stage's lessons laid out as one winding vertical path: circular nodes on a drawn curve,
 * alternating left and right of the centre line, so the screen reads as a journey rather than a grid.
 */
@Composable
fun WindingPath(nodes: List<PathNode>, currentDay: Int?, onOpenDay: (Int) -> Unit) {
    if (nodes.isEmpty()) return
    Box(Modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) {
            if (nodes.size > 1) {
                val stepY = ROW_HEIGHT.toPx()
                val amp = AMPLITUDE.toPx()
                val cx = size.width / 2f
                val path = Path()
                for (i in nodes.indices) {
                    val x = cx + offsetFor(i) * amp
                    val y = stepY * i + stepY / 2f
                    if (i == 0) {
                        path.moveTo(x, y)
                    } else {
                        val px = cx + offsetFor(i - 1) * amp
                        val py = stepY * (i - 1) + stepY / 2f
                        val midY = (py + y) / 2f
                        path.cubicTo(px, midY, x, midY, x, y)
                    }
                }
                drawPath(path, color = TRACK, style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Column(Modifier.fillMaxWidth()) {
            nodes.forEachIndexed { i, node ->
                val isCurrent = currentDay != null && node.day == currentDay && !node.completed
                Box(
                    modifier = Modifier.fillMaxWidth().height(ROW_HEIGHT),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier.offset(x = AMPLITUDE * offsetFor(i)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isCurrent) {
                                Mascot(
                                    state = MascotState.HAPPY,
                                    size = 52,
                                    modifier = Modifier.offset(x = 76.dp)
                                )
                            }
                            PathNodeDot(
                                node = node,
                                isCurrent = isCurrent,
                                onClick = { if (node.state != NodeState.LOCKED) onOpenDay(node.day) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PathNodeDot(node: PathNode, isCurrent: Boolean, onClick: () -> Unit) {
    val dim = if (isCurrent) 88.dp else 64.dp
    val transition = rememberInfiniteTransition(label = "node-pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "node-pulse-scale"
    )
    // Current reads as an open ring you are standing in, finished as a solid stamped disc,
    // locked as a dim disc. Shape and fill both change, so colour is never the only signal.
    val fill = when (node.state) {
        NodeState.DONE -> Turquoise
        NodeState.OPEN -> NavySurface
        NodeState.LOCKED -> LOCKED_FILL
    }
    val ring = when (node.state) {
        NodeState.DONE -> Color.Transparent
        NodeState.OPEN -> Turquoise
        NodeState.LOCKED -> LOCKED_RING
    }
    val ringWidth = if (isCurrent) 5.dp else 3.dp
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(dim)
            .scale(if (isCurrent) pulse else 1f)
            .background(fill, shape)
            .then(if (ring == Color.Transparent) Modifier else Modifier.border(ringWidth, ring, shape))
            .clickable(enabled = node.state != NodeState.LOCKED) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        when {
            node.state == NodeState.DONE -> CheckGlyph(INK_ON_ACCENT, 32.dp)
            node.state == NodeState.LOCKED -> LockGlyph(Color(0xFF8A9299), 26.dp)
            else -> Text(
                text = ltr(node.day),
                style = MaterialTheme.typography.titleLarge,
                color = if (isCurrent) Turquoise else INK_ON_ACCENT
            )
        }
    }
}

@Composable
private fun CheckGlyph(color: Color, dim: Dp) {
    Canvas(Modifier.size(dim)) {
        val w = size.width
        val h = size.height
        val p = Path()
        p.moveTo(w * 0.08f, h * 0.52f)
        p.lineTo(w * 0.38f, h * 0.82f)
        p.lineTo(w * 0.94f, h * 0.16f)
        drawPath(p, color = color, style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
    }
}

@Composable
private fun LockGlyph(color: Color, dim: Dp) {
    Canvas(Modifier.size(dim)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.46f),
            size = Size(w * 0.84f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.14f)
        )
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.12f),
            size = Size(w * 0.52f, h * 0.52f),
            style = Stroke(width = w * 0.14f)
        )
    }
}
