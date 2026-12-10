package com.mahmoud.englishjourney.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahmoud.englishjourney.R
import com.mahmoud.englishjourney.ui.art.BadgeMedal
import com.mahmoud.englishjourney.ui.art.BellIcon
import com.mahmoud.englishjourney.ui.art.HomeHeroArt
import com.mahmoud.englishjourney.ui.art.MoonIcon
import com.mahmoud.englishjourney.ui.art.RobotFace
import com.mahmoud.englishjourney.ui.art.RobotMascot
import com.mahmoud.englishjourney.ui.art.StreakFlame
import com.mahmoud.englishjourney.ui.art.XpStar
import com.mahmoud.englishjourney.ui.theme.AccentSoft
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.Sizes
import com.mahmoud.englishjourney.ui.theme.Space
import com.mahmoud.englishjourney.ui.theme.Turquoise
import com.mahmoud.englishjourney.ui.theme.ltr
import com.mahmoud.englishjourney.ui.theme.ratio

// Ported from the v0 source: same hierarchy, same component boundaries, same spacing rhythm.
private val CardShape = RoundedCornerShape(20.dp)
private val BtnShape = RoundedCornerShape(16.dp)
private val Warm = Color(0xFFE08A2E)
private val WarmSoft = Color(0xFFFDEFD9)
private val DeepGreen = Color(0xFF0E6B57)

data class HomeUiState(
    val name: String = "",
    val levelLabel: String = "A2",
    val levelFraction: Float = 0.72f,
    val nextLevel: String = "B1",
    val xp: Int = 0,
    val streak: Int = 0,
    val badges: Int = 0,
    val missionTitle: String = "",
    val missionDone: Int = 0,
    val missionTotal: Int = 3,
    val missionXp: Int = 100,
    val nextTitle: String = "",
    val nextStage: String = "",
    val nextWords: Int = 12,
    val nextMinutes: Int = 8,
    val weekBars: List<Float> = listOf(0.45f, 0.7f, 0.35f, 0.85f, 0.6f, 0.3f, 0.15f),
    val todayIndex: Int = 4
)

@Composable
fun HomeContent(s: HomeUiState, onContinue: () -> Unit, onStartLesson: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFFEAF4EC), Color(0xFFFFF7EF), Color(0xFFFFF7EF)))
            )
    ) {
        HomeHeroArt(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Transparent, Color(0xCCFFF7EF), Color(0xFFFFF7EF))
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Space.m, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            item { Header(s) }
            item { LevelCard(s) }
            item { StatRow(s) }
            item { ContinueButton(onContinue) }
            item { MissionCard(s) }
            item { NextLessonCard(s, onStartLesson) }
            item { WeeklyCard(s) }
            item { Spacer(Modifier.height(Space.l)) }
        }
    }
}

@Composable
private fun Header(s: HomeUiState) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) { RobotFace(modifier = Modifier.size(44.dp).clip(CircleShape)) }
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            Text("Hello, ${s.name} 👋", style = MaterialTheme.typography.titleMedium, color = OffWhite)
            Text("يلا نكمل رحلتك", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
        }
        CircleIcon { BellIcon(Modifier.size(20.dp)) }
        Spacer(Modifier.width(Space.xs))
        CircleIcon { MoonIcon(Modifier.size(20.dp)) }
    }
}

@Composable
private fun CircleIcon(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(40.dp).background(Color.White, CircleShape).border(1.dp, Color(0x14000000), CircleShape),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun LevelCard(s: HomeUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, CardShape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .background(Color.White.copy(alpha = 0.80f), CardShape)
            .border(1.dp, Color.White, CardShape)
            .padding(Sizes.cardPad)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
                Canvas(Modifier.size(104.dp)) {
                    val stroke = 10.dp.toPx()
                    drawArc(AccentSoft, 0f, 360f, false, style = Stroke(width = stroke))
                    drawArc(
                        brush = Brush.sweepGradient(listOf(Turquoise, Color(0xFF4FD3AE), Turquoise)),
                        startAngle = -90f,
                        sweepAngle = 360f * s.levelFraction.coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.levelLabel, style = MaterialTheme.typography.headlineMedium, color = OffWhite)
                    Text(
                        ltr((s.levelFraction * 100).toInt()) + "٪",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Turquoise
                    )
                }
            }
            Spacer(Modifier.width(Space.s))
            Column(Modifier.weight(1f)) {
                Box(
                    modifier = Modifier.background(AccentSoft, CircleShape).padding(horizontal = Space.xs, vertical = 4.dp)
                ) {
                    Text("مستواك · Your Level", style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                }
                Spacer(Modifier.height(Space.xs))
                Text(
                    "باقي " + ltr((100 - (s.levelFraction * 100).toInt())) + "٪ للوصول إلى " + ltr(s.nextLevel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BlueGray
                )
                Spacer(Modifier.height(Space.xs))
                RobotMascot(modifier = Modifier.size(84.dp).align(Alignment.End))
            }
        }
    }
}

@Composable
private fun StatRow(s: HomeUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs), modifier = Modifier.fillMaxWidth()) {
        StatTile(ltr(s.streak), "يوم متواصل", WarmSoft, Modifier.weight(1f)) {
            StreakFlame(Modifier.size(22.dp, 26.dp))
        }
        StatTile(ltr(s.xp), "نقاط الخبرة", WarmSoft, Modifier.weight(1f)) {
            XpStar(Modifier.size(26.dp))
        }
        StatTile(ltr(s.badges), "أوسمة", AccentSoft, Modifier.weight(1f)) {
            BadgeMedal(Modifier.size(22.dp, 26.dp))
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, tint: Color, modifier: Modifier = Modifier, icon: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .shadow(6.dp, CardShape, ambientColor = Color(0x14000000), spotColor = Color(0x11000000))
            .background(Color.White, CardShape)
            .border(1.dp, Color(0x11000000), CardShape)
            .padding(vertical = Space.xs, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(tint, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = OffWhite)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = BlueGray, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ContinueButton(onContinue: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .shadow(14.dp, BtnShape, ambientColor = Turquoise.copy(alpha = 0.4f), spotColor = Turquoise.copy(alpha = 0.4f))
            .clip(BtnShape)
            .background(Brush.horizontalGradient(listOf(DeepGreen, Turquoise)))
            .padding(horizontal = Space.m),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("أكمل التعلم", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("Continue Learning", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            }
            Box(
                modifier = Modifier.size(40.dp).background(Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) { Text("←", fontSize = 18.sp, color = Color.White) }
        }
    }
}

@Composable
private fun MissionCard(s: HomeUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, CardShape, ambientColor = Color(0x18000000), spotColor = Color(0x14000000))
            .background(Color.White, CardShape)
            .border(1.dp, Color(0x11000000), CardShape)
            .padding(Sizes.cardPad)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("مهمة اليوم", style = MaterialTheme.typography.titleMedium, color = OffWhite)
            Spacer(Modifier.weight(1f))
            Box(Modifier.background(WarmSoft, CircleShape).padding(horizontal = Space.xs, vertical = 4.dp)) {
                Text("+" + ltr(s.missionXp) + " XP", style = MaterialTheme.typography.bodyMedium, color = Warm)
            }
        }
        Spacer(Modifier.height(Space.s))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.photo_travel_bus),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.width(Space.s))
            Column(Modifier.weight(1f)) {
                Text(s.missionTitle, style = MaterialTheme.typography.titleMedium, color = OffWhite)
                Text(
                    ltr(s.missionTotal) + " exercises · +" + ltr(s.missionXp) + " XP",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BlueGray
                )
                Spacer(Modifier.height(Space.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.weight(1f).height(8.dp).background(AccentSoft, RoundedCornerShape(4.dp))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(
                                    if (s.missionTotal == 0) 0f else s.missionDone.toFloat() / s.missionTotal
                                )
                                .height(8.dp)
                                .background(Turquoise, RoundedCornerShape(4.dp))
                        ) {}
                    }
                    Spacer(Modifier.width(Space.xs))
                    Text(ratio(s.missionDone, s.missionTotal), style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                }
            }
        }
    }
}

@Composable
private fun NextLessonCard(s: HomeUiState, onStartLesson: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, CardShape, ambientColor = Color(0x18000000), spotColor = Color(0x14000000))
            .background(Color.White, CardShape)
            .border(1.dp, Color(0x11000000), CardShape)
            .padding(Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.photo_airport),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(96.dp).height(80.dp).clip(RoundedCornerShape(14.dp))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .background(Color.White.copy(alpha = 0.92f), CircleShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) { Text("التالي", style = MaterialTheme.typography.bodyMedium, color = Turquoise) }
        }
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            Text("الدرس القادم", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
            Text(s.nextTitle, style = MaterialTheme.typography.titleMedium, color = OffWhite)
            Text(
                ltr(s.nextWords) + " words · " + ltr(s.nextMinutes) + " min",
                style = MaterialTheme.typography.bodyMedium,
                color = BlueGray
            )
        }
        Text("‹", fontSize = 22.sp, color = BlueGray, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun WeeklyCard(s: HomeUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, CardShape, ambientColor = Color(0x18000000), spotColor = Color(0x14000000))
            .background(Color.White, CardShape)
            .border(1.dp, Color(0x11000000), CardShape)
            .padding(Sizes.cardPad)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("تقدّمك هذا الأسبوع", style = MaterialTheme.typography.titleMedium, color = OffWhite)
                Text("Weekly progress", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
            }
            Box(Modifier.background(AccentSoft, CircleShape).padding(horizontal = Space.xs, vertical = 4.dp)) {
                Text("+82٪", style = MaterialTheme.typography.bodyMedium, color = Turquoise)
            }
        }
        Spacer(Modifier.height(Space.m))
        Row(
            modifier = Modifier.fillMaxWidth().height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            verticalAlignment = Alignment.Bottom
        ) {
            for ((i, v) in s.weekBars.withIndex()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((10f + 96f * v.coerceIn(0f, 1f)).dp)
                        .background(
                            if (i == s.todayIndex) Brush.verticalGradient(listOf(DeepGreen, Turquoise))
                            else Brush.verticalGradient(listOf(Turquoise.copy(alpha = 0.3f), Turquoise.copy(alpha = 0.3f))),
                            RoundedCornerShape(10.dp)
                        )
                ) {}
            }
        }
    }
}
