package com.mahmoud.englishjourney.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.PathStage
import com.mahmoud.englishjourney.data.Xp
import com.mahmoud.englishjourney.ui.art.BadgeMedal
import com.mahmoud.englishjourney.ui.art.Coin
import com.mahmoud.englishjourney.ui.art.StreakFlame
import com.mahmoud.englishjourney.ui.art.TreasureChest
import com.mahmoud.englishjourney.ui.art.XpStar
import com.mahmoud.englishjourney.ui.theme.AccentSoft
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.Space
import com.mahmoud.englishjourney.ui.theme.Turquoise
import com.mahmoud.englishjourney.ui.theme.ltr
import com.mahmoud.englishjourney.ui.theme.ratio

/** Everything the path screen shows. Plain data so the screen can be rendered off-device. */
data class PathUiState(
    val name: String = "",
    val xp: Int = 0,
    val level: Int = 1,
    val streak: Int = 0,
    val badges: Int = 0,
    val lessonsDone: Int = 0,
    val lessonsTotal: Int = 0,
    val nextDay: Int? = null,
    val stages: List<PathStage> = emptyList()
)

private const val MAP_W = 390f
private const val MAP_H = 1100f
private val MAP_ASPECT = MAP_H / MAP_W

private data class Rung(val code: String, val en: String, val ar: String)

/** The CEFR ladder. The course stages climb it from the bottom of the map to the top. */
private val LADDER = listOf(
    Rung("Pre-A1", "Starter", "تمهيدي"),
    Rung("A1", "Beginner", "مبتدئ"),
    Rung("A2", "Elementary", "أساسي"),
    Rung("B1", "Intermediate", "متوسط"),
    Rung("B1+", "Intermediate+", "متوسط +"),
    Rung("B2", "Upper-Int.", "فوق المتوسط"),
    Rung("C1", "Advanced", "متقدم"),
    Rung("C2", "Mastery", "إتقان")
)

/**
 * One rung per stage, always ending on C2, so the top of the map is the top of the ladder.
 * A course with fewer stages drops the "+" rungs first.
 */
private fun rungsFor(count: Int): List<Rung> {
    if (count <= 0) return emptyList()
    val base = LADDER.filter { !it.code.endsWith("+") }
    if (count <= base.size) {
        val out = mutableListOf<Rung>()
        for (i in 0 until count) {
            val idx = Math.round(i.toFloat() * (base.size - 1) / (count - 1).coerceAtLeast(1))
            out += base[idx.coerceIn(0, base.lastIndex)]
        }
        return out.distinct().let { picked ->
            // Distinct keeps the labels unique; if dedupe shortens the list, fill from the full ladder.
            if (picked.size == count) picked else LADDER.take(count)
        }
    }
    return LADDER.take(count.coerceAtMost(LADDER.size)) +
        (LADDER.size until count).map { Rung("C2+", "Mastery+", "إتقان +") }
}

/** x positions of the winding trail, bottom to top. Mirrors the v0 level layout. */
private val XS = listOf(200f, 108f, 276f, 136f, 272f, 116f, 214f, 150f, 260f, 120f)

private data class Node(
    val rung: Rung,
    val titleAr: String,
    val x: Float,
    val y: Float,
    val done: Int,
    val total: Int,
    val isDone: Boolean,
    val isCurrent: Boolean,
    val isOpen: Boolean,
    val day: Int?
)

@Composable
fun PathScreen(
    graph: AppGraph,
    onOpenDay: (Int) -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var state by remember { mutableStateOf(PathUiState()) }
    LaunchedEffect(Unit) {
        val completed = graph.repo.completedDays()
        val stats = graph.repo.stats()
        val stages = graph.catalog.stages(completed)
        val next = graph.catalog.nextNode(completed)
        val xp = Xp.total(stats.daysCompleted, stats.quizCorrect)
        state = PathUiState(
            name = graph.repo.profile().name,
            xp = xp,
            level = Xp.level(xp),
            streak = stats.streakDays,
            badges = stats.daysCompleted.coerceAtMost(24),
            lessonsDone = stats.daysCompleted,
            lessonsTotal = stages.sumOf { it.totalCount },
            nextDay = next?.day,
            stages = stages
        )
    }
    PathContent(state, onOpenDay, onOpenVocabulary, onOpenAchievements, onOpenSettings)
}

@Composable
fun PathContent(
    s: PathUiState,
    onOpenDay: (Int) -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val nodes = remember(s.stages) { buildNodes(s.stages) }
    val current = nodes.firstOrNull { it.isCurrent } ?: nodes.firstOrNull { !it.isDone }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(AccentSoft)) {
        val mapWidth = maxWidth
        val mapHeight = mapWidth * MAP_ASPECT
        val unit = mapWidth.value / MAP_W
        val density = LocalDensity.current
        val initial = remember(nodes.size, maxHeight, current?.y) {
            val c = current
            if (c == null) 0 else with(density) {
                ((c.y * unit).dp - maxHeight / 2).roundToPx().coerceAtLeast(0)
            }
        }
        val scroll = rememberScrollState(initial)

        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(s, onOpenSettings, onOpenAchievements)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scroll)
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(mapHeight)) {
                        PathMapArt(nodes, Modifier.fillMaxSize())
                        MapDecor(unit)
                        for (n in nodes) {
                            NodeView(node = n, unit = unit, onOpen = { n.day?.let(onOpenDay) })
                        }
                    }
                    Spacer(Modifier.height(150.dp))
                }
            }
        }
        JourneyCard(
            s = s,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = Space.s, vertical = Space.s)
        )
    }
}

private fun buildNodes(stages: List<PathStage>): List<Node> {
    if (stages.isEmpty()) return emptyList()
    val n = stages.size
    val rungs = rungsFor(n)
    val bottom = 1000f
    val top = 210f
    return stages.mapIndexed { i, st ->
        val t = if (n == 1) 0f else i.toFloat() / (n - 1)
        val y = bottom - t * (bottom - top)
        val x = XS[i % XS.size]
        Node(
            rung = rungs.getOrElse(i) { LADDER.last() },
            titleAr = st.info.titleAr,
            x = x,
            y = y,
            done = st.doneCount,
            total = st.totalCount,
            isDone = st.isComplete,
            isCurrent = st.isOpen && !st.isComplete,
            isOpen = st.isOpen,
            day = st.nodes.firstOrNull { it.unlocked && !it.completed }?.day
                ?: st.nodes.firstOrNull { !it.completed }?.day
                ?: st.nodes.firstOrNull()?.day
        )
    }
}

@Composable
private fun TopBar(s: PathUiState, onOpenSettings: () -> Unit, onOpenAchievements: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFD8EDE2),
                    0.7f to Color(0xFFD8EDE2),
                    1f to Color(0x00D8EDE2)
                )
            )
            .padding(horizontal = Space.m, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIcon(onClick = onOpenSettings) {
            Text("⚙", fontSize = 18.sp, color = Color(0xFF3E4A46))
        }
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            Text("مسار التعلم", style = MaterialTheme.typography.titleMedium, color = OffWhite)
            Text("Learning Path", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Chip { StreakFlame(Modifier.size(13.dp, 16.dp)) }
            Text(ltr(s.streak), style = MaterialTheme.typography.bodyMedium, color = OffWhite)
            Spacer(Modifier.width(Space.xxs))
            Chip { XpStar(Modifier.size(15.dp)) }
            Text(ltr(s.xp), style = MaterialTheme.typography.bodyMedium, color = OffWhite)
        }
        Spacer(Modifier.width(Space.xs))
        RoundIcon(onClick = onOpenAchievements) {
            BadgeMedal(Modifier.size(16.dp, 20.dp))
        }
    }
}

@Composable
private fun Chip(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(Color.White, CircleShape)
            .border(1.dp, Color(0x14000000), CircleShape),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun RoundIcon(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .shadow(8.dp, CircleShape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .background(Color.White, CircleShape)
            .border(1.dp, Color(0x14000000), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

private val LABEL_W = 150.dp
private val LABEL_H = 58.dp
private val GAP = 12.dp

@Composable
private fun NodeView(node: Node, unit: Float, onOpen: () -> Unit) {
    val sizeDp = if (node.isCurrent) 84.dp else 62.dp
    val cx = (node.x * unit).dp
    val cy = (node.y * unit).dp
    val labelOnRight = node.x < MAP_W / 2f
    val rowH = maxOf(sizeDp, LABEL_H)
    val rowW = sizeDp + GAP + LABEL_W
    val rowLeft = if (labelOnRight) cx - sizeDp / 2 else cx - sizeDp / 2 - GAP - LABEL_W

    Box {
        Row(
            modifier = Modifier
                .absoluteOffset(x = rowLeft, y = cy - rowH / 2)
                .width(rowW),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (labelOnRight) {
                NodeCircle(node, sizeDp, onOpen)
                Spacer(Modifier.width(GAP))
                NodeLabel(node, Alignment.Start, TextAlign.Start)
            } else {
                NodeLabel(node, Alignment.End, TextAlign.End)
                Spacer(Modifier.width(GAP))
                NodeCircle(node, sizeDp, onOpen)
            }
        }
        if (node.isCurrent) {
            Column(
                modifier = Modifier
                    .absoluteOffset(x = cx - 70.dp, y = cy - sizeDp / 2 - 54.dp)
                    .width(140.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFFE08A2E), RoundedCornerShape(20.dp))
                        .padding(horizontal = Space.xs, vertical = 4.dp)
                ) {
                    Text(
                        "You are here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .rotate(45f)
                        .size(10.dp)
                        .background(Color(0xFFE08A2E))
                )
            }
        }
    }
}

@Composable
private fun NodeCircle(node: Node, sizeDp: Dp, onOpen: () -> Unit) {
    Box(modifier = Modifier.size(sizeDp)) {
        Box(
            modifier = Modifier
                .absoluteOffset(y = 6.dp)
                .size(sizeDp)
                .background(
                    when {
                        node.isDone || node.isCurrent -> Color(0xFF0A5B48)
                        node.isOpen -> Color(0xFFCFD8D4)
                        else -> Color(0xFFB9B0A6)
                    },
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(sizeDp)
                .then(
                    if (node.isCurrent) Modifier.shadow(
                        24.dp,
                        CircleShape,
                        ambientColor = Turquoise.copy(alpha = 0.5f),
                        spotColor = Turquoise.copy(alpha = 0.5f)
                    ) else Modifier
                )
                .background(
                    when {
                        node.isDone || node.isCurrent ->
                            Brush.verticalGradient(listOf(Color(0xFF3EC79D), Turquoise))
                        node.isOpen ->
                            Brush.verticalGradient(listOf(Color.White, Color(0xFFF6F7F5)))
                        else ->
                            Brush.verticalGradient(listOf(Color(0xFFEFEDEA), Color(0xFFE4E0DA)))
                    },
                    CircleShape
                )
                .border(4.dp, Color.White, CircleShape)
                .clickable(enabled = node.isOpen) { onOpen() },
            contentAlignment = Alignment.Center
        ) {
            when {
                !node.isOpen -> LockGlyph(if (node.isCurrent) 24.dp else 18.dp, Color(0xFF8A857E))
                node.isDone -> CheckGlyph(if (node.isCurrent) 30.dp else 24.dp)
                else -> Text(
                    node.rung.code,
                    fontSize = if (node.isCurrent) 19.sp else 15.sp,
                    color = if (node.isCurrent) Color.White else OffWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun NodeLabel(node: Node, boxAlign: Alignment.Horizontal, textAlign: TextAlign) {
    Column(
        modifier = Modifier
            .width(LABEL_W)
            .height(LABEL_H)
            .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x1F000000), spotColor = Color(0x1F000000))
            .background(Color.White.copy(alpha = 0.96f), RoundedCornerShape(14.dp))
            .border(1.dp, Color(0x14000000), RoundedCornerShape(14.dp))
            .padding(horizontal = Space.xs, vertical = 6.dp),
        horizontalAlignment = boxAlign,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                node.rung.code + " · ",
                style = MaterialTheme.typography.bodyMedium,
                color = Turquoise,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                node.rung.en,
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhite,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            if (node.total > 0) "\u200F" + ratio(node.done, node.total) + " · " + node.titleAr else "\u200F" + node.titleAr,
            style = MaterialTheme.typography.bodyMedium,
            color = BlueGray,
            textAlign = textAlign,
            maxLines = 1
        )
    }
}

@Composable
private fun LockGlyph(size: Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.44f),
            size = Size(w * 0.68f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.16f),
            size = Size(w * 0.44f, h * 0.48f),
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun CheckGlyph(size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.14f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.78f)
            lineTo(w * 0.88f, h * 0.24f)
        }
        drawPath(p, Color.White, style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
    }
}

@Composable
private fun JourneyCard(s: PathUiState, modifier: Modifier = Modifier) {
    val doneStages = s.stages.count { it.isComplete }
    val total = s.stages.size
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
            .background(Color.White.copy(alpha = 0.97f), RoundedCornerShape(22.dp))
            .border(1.dp, Color.White, RoundedCornerShape(22.dp))
            .padding(Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(62.dp).background(Color(0xFFFDEFD9), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) { TreasureChest(Modifier.size(46.dp, 40.dp)) }
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("رحلتك", style = MaterialTheme.typography.titleMedium, color = OffWhite)
                Spacer(Modifier.width(Space.xxs))
                Text("Your Journey", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                Spacer(Modifier.weight(1f))
                Text(
                    ltr("$doneStages / $total") + " Levels",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Turquoise,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(Space.xs))
            Box(Modifier.fillMaxWidth().height(9.dp).background(AccentSoft, RoundedCornerShape(5.dp))) {
                Box(
                    Modifier
                        .fillMaxWidth(if (total == 0) 0f else doneStages.toFloat() / total)
                        .height(9.dp)
                        .background(Turquoise, RoundedCornerShape(5.dp))
                ) {}
            }
            Spacer(Modifier.height(Space.xxs))
            Text("أكمل المستويات لفتح الكنز في القمة", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
        }
    }
}

/** Loose coins, stars and the treasure chest the v0 map scatters along the trail. */
@Composable
private fun MapDecor(unit: Float) {
    @Composable
    fun at(x: Float, y: Float, w: Dp, h: Dp, content: @Composable () -> Unit) {
        Box(modifier = Modifier.absoluteOffset(x = (x * unit).dp - w / 2, y = (y * unit).dp - h / 2)) {
            content()
        }
    }
    at(240f, 940f, 26.dp, 26.dp) { Coin(Modifier.size(26.dp)) }
    at(60f, 800f, 26.dp, 26.dp) { Coin(Modifier.size(26.dp)) }
    at(200f, 680f, 26.dp, 26.dp) { Coin(Modifier.size(26.dp)) }
    at(330f, 830f, 26.dp, 26.dp) { XpStar(Modifier.size(26.dp)) }
    at(46f, 470f, 26.dp, 26.dp) { XpStar(Modifier.size(26.dp)) }
    at(120f, 130f, 26.dp, 26.dp) { XpStar(Modifier.size(26.dp)) }
    at(330f, 210f, 66.dp, 58.dp) { TreasureChest(Modifier.size(66.dp, 58.dp)) }
}

/** The illustrated map from the v0 source: sky, mountains, hills, a floating island and the trail. */
@Composable
private fun PathMapArt(nodes: List<Node>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.width / MAP_W
        fun u(v: Float) = v * s

        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFFD8EDE2),
                0.45f to Color(0xFFE6F3EA),
                1f to Color(0xFFFFF7EF)
            ),
            size = size
        )

        val ridge = Path().apply {
            moveTo(u(-20f), u(260f)); lineTo(u(70f), u(120f)); lineTo(u(120f), u(190f))
            lineTo(u(200f), u(70f)); lineTo(u(270f), u(170f)); lineTo(u(320f), u(110f))
            lineTo(u(410f), u(250f)); close()
        }
        drawPath(ridge, Color(0xFF9DC4B1).copy(alpha = 0.45f))
        val cap1 = Path().apply {
            moveTo(u(170f), u(110f)); lineTo(u(200f), u(70f)); lineTo(u(230f), u(112f))
            lineTo(u(214f), u(104f)); lineTo(u(200f), u(116f)); lineTo(u(186f), u(104f)); close()
        }
        drawPath(cap1, Color.White.copy(alpha = 0.9f))
        val cap2 = Path().apply {
            moveTo(u(52f), u(148f)); lineTo(u(70f), u(120f)); lineTo(u(88f), u(146f))
            lineTo(u(76f), u(142f)); lineTo(u(70f), u(150f)); lineTo(u(64f), u(142f)); close()
        }
        drawPath(cap2, Color.White.copy(alpha = 0.8f))
        drawLine(
            Color(0xFF5B6B66), Offset(u(200f), u(70f)), Offset(u(200f), u(34f)),
            strokeWidth = u(3f), cap = StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(u(201f), u(36f)); lineTo(u(230f), u(46f)); lineTo(u(201f), u(56f)); close()
        }
        drawPath(flag, Color(0xFFE4572E))

        cloud(u(70f), u(60f), 0.8f * s)
        cloud(u(330f), u(40f), 0.6f * s)
        cloud(u(40f), u(430f), 0.7f * s)
        cloud(u(350f), u(600f), 0.8f * s)
        cloud(u(30f), u(760f), 0.6f * s)

        fun hillBand(base: Float, c1: Float, c2: Float, c3: Float, color: Color) {
            val p = Path().apply {
                moveTo(u(-20f), u(base))
                quadraticTo(u(60f), u(c1), u(150f), u(base - 40f))
                quadraticTo(u(230f), u(c2), u(320f), u(base - 60f))
                quadraticTo(u(370f), u(c3), u(410f), u(base - 60f))
                lineTo(u(410f), size.height); lineTo(u(-20f), size.height); close()
            }
            drawPath(p, color)
        }
        hillBand(420f, 300f, 290f, 330f, Color(0xFFB4D9C6).copy(alpha = 0.55f))
        hillBand(620f, 540f, 520f, 590f, Color(0xFFA6D0BB).copy(alpha = 0.75f))
        hillBand(860f, 790f, 800f, 840f, Color(0xFF8FC4AC).copy(alpha = 0.5f))

        island(u(322f), u(368f), s)

        tree(u(40f), u(980f), u(16f))
        tree(u(356f), u(900f), u(20f))
        tree(u(340f), u(690f), u(14f))
        tree(u(34f), u(560f), u(14f))

        if (nodes.size > 1) {
            val trail = Path()
            for ((i, n) in nodes.withIndex()) {
                val px = u(n.x)
                val py = u(n.y)
                if (i == 0) {
                    trail.moveTo(px, py)
                } else {
                    val prev = nodes[i - 1]
                    val cx = u(prev.x)
                    val cy = u(prev.y)
                    val midY = (cy + py) / 2f
                    trail.cubicTo(cx, midY, px, midY, px, py)
                }
            }
            drawPath(trail, Color(0xFF14211D).copy(alpha = 0.08f), style = Stroke(u(26f), cap = StrokeCap.Round))
            drawPath(trail, Color.White.copy(alpha = 0.85f), style = Stroke(u(18f), cap = StrokeCap.Round))
            drawPath(
                trail,
                Turquoise.copy(alpha = 0.6f),
                style = Stroke(
                    width = u(4f),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(u(2f), u(12f)))
                )
            )
        }
    }
}

private fun DrawScope.cloud(x: Float, y: Float, s: Float) {
    drawOval(Color.White, Offset(x - 34f * s, y - 2f * s), Size(68f * s, 24f * s))
    drawCircle(Color.White, 14f * s, Offset(x - 12f * s, y))
    drawCircle(Color.White, 18f * s, Offset(x + 10f * s, y - 4f * s))
}

private fun DrawScope.tree(x: Float, y: Float, r: Float) {
    drawCircle(Color(0xFF6FBCA0), r, Offset(x, y))
    drawRect(Color(0xFF6B4426), topLeft = Offset(x - r * 0.12f, y + r * 0.6f), size = Size(r * 0.24f, r))
}

private fun DrawScope.island(cx: Float, cy: Float, scale: Float) {
    fun s(v: Float) = v * scale
    val rock = Path().apply {
        moveTo(cx + s(-46f), cy)
        quadraticTo(cx, cy - s(10f), cx + s(46f), cy)
        lineTo(cx + s(22f), cy + s(40f))
        lineTo(cx + s(6f), cy + s(58f))
        lineTo(cx + s(-6f), cy + s(46f))
        lineTo(cx + s(-24f), cy + s(30f))
        close()
    }
    drawPath(
        rock,
        Brush.verticalGradient(
            0f to Color(0xFFB07A4C),
            0.25f to Color(0xFFB07A4C),
            1f to Color(0xFF6B4426),
            startY = cy,
            endY = cy + s(58f)
        )
    )
    drawOval(Color(0xFF8FD1B5), Offset(cx - s(46f), cy - s(8f)), Size(s(92f), s(16f)))
    drawRect(Color(0xFFEDE2D3), Offset(cx + s(-22f), cy + s(-40f)), Size(s(44f), s(38f)))
    drawRect(Color(0xFFE2D4C1), Offset(cx + s(-30f), cy + s(-56f)), Size(s(14f), s(54f)))
    drawRect(Color(0xFFE2D4C1), Offset(cx + s(16f), cy + s(-56f)), Size(s(14f), s(54f)))
    val roofL = Path().apply {
        moveTo(cx + s(-32f), cy + s(-56f)); lineTo(cx + s(-23f), cy + s(-74f)); lineTo(cx + s(-14f), cy + s(-56f)); close()
    }
    drawPath(roofL, Color(0xFFE4572E))
    val roofR = Path().apply {
        moveTo(cx + s(14f), cy + s(-56f)); lineTo(cx + s(23f), cy + s(-74f)); lineTo(cx + s(32f), cy + s(-56f)); close()
    }
    drawPath(roofR, Color(0xFFE4572E))
    drawRect(Color(0xFFE2D4C1), Offset(cx + s(-7f), cy + s(-60f)), Size(s(14f), s(22f)))
    val top = Path().apply {
        moveTo(cx + s(-9f), cy + s(-60f)); lineTo(cx, cy + s(-80f)); lineTo(cx + s(9f), cy + s(-60f)); close()
    }
    drawPath(top, Color(0xFF12876A))
    val door = Path().apply {
        moveTo(cx + s(-6f), cy + s(-2f)); lineTo(cx + s(-6f), cy + s(-16f))
        quadraticTo(cx, cy + s(-24f), cx + s(6f), cy + s(-16f)); lineTo(cx + s(6f), cy + s(-2f)); close()
    }
    drawPath(door, Color(0xFF6B4426))
    drawRect(Color(0xFF5B6B66), Offset(cx + s(-26f), cy + s(-46f)), Size(s(5f), s(7f)))
    drawRect(Color(0xFF5B6B66), Offset(cx + s(21f), cy + s(-46f)), Size(s(5f), s(7f)))
    drawLine(Color(0xFF5B6B66), Offset(cx, cy + s(-80f)), Offset(cx, cy + s(-92f)), strokeWidth = s(1.5f))
    val pennant = Path().apply {
        moveTo(cx, cy + s(-92f)); lineTo(cx + s(10f), cy + s(-88f)); lineTo(cx, cy + s(-84f)); close()
    }
    drawPath(pennant, Color(0xFFF59E0B))
}
