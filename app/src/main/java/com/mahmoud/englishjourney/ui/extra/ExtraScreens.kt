package com.mahmoud.englishjourney.ui.extra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.ProgressStats
import com.mahmoud.englishjourney.data.VocabEntry
import com.mahmoud.englishjourney.ui.theme.AccentSoft
import com.mahmoud.englishjourney.ui.theme.ratio
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.Turquoise

/**
 * The vocabulary section reads the same word bank the path is built from, so the list here and
 * the lessons can never drift apart. Mastery comes from the spaced-repetition cards.
 */
@Composable
fun VocabularyScreen(graph: AppGraph, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val all = remember { graph.catalog.bank.all() }
    val results: List<VocabEntry> = remember(query, all) {
        if (query.isBlank()) all.take(200)
        else all.filter { it.en.contains(query.trim(), ignoreCase = true) || it.ar.contains(query.trim()) }.take(200)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("المفردات", style = MaterialTheme.typography.headlineMedium, color = OffWhite)
            Text(
                text = "البنك فيه ${all.size} كلمة. بتشوف أول ${results.size} نتيجة.",
                style = MaterialTheme.typography.bodyMedium,
                color = BlueGray
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("دوّر بالعربي أو الإنجليزي") },
                singleLine = true
            )
            Spacer(Modifier.height(6.dp))
            Text("رجوع", style = MaterialTheme.typography.bodyMedium, color = Turquoise)
        }

        items(results) { word ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavySurface, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(word.en, style = MaterialTheme.typography.titleMedium, color = OffWhite)
                    Spacer(Modifier.weight(1f))
                    if (word.category.isNotBlank()) {
                        Text(word.category, style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                    }
                }
                Text(word.ar, style = MaterialTheme.typography.bodyLarge, color = BlueGray)
                if (word.exampleEn.isNotBlank()) {
                    Text(
                        word.exampleEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffWhite,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    if (word.exampleAr.isNotBlank()) {
                        Text(word.exampleAr, style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                    }
                }
            }
        }
    }
}

/** The grammar points that are actually in the bundled lessons, in path order. */
@Composable
fun GrammarScreen(graph: AppGraph, onBack: () -> Unit) {
    val points = remember {
        graph.catalog.lessons().mapNotNull { lesson ->
            lesson.grammar?.let { g -> Triple(lesson.day, lesson.titleAr, g) }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("القواعد", style = MaterialTheme.typography.headlineMedium, color = OffWhite)
            Text("${points.size} قاعدة في الدروس المتاحة", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
        }
        items(points) { entry ->
            val (day, title, g) = entry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavySurface, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("درس $day · $title", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                Text(g.ruleAr, style = MaterialTheme.typography.bodyLarge, color = OffWhite)
                if (g.structure.isNotBlank()) {
                    Text(g.structure, style = MaterialTheme.typography.titleMedium, color = Turquoise, modifier = Modifier.padding(top = 6.dp))
                }
                for (example in listOf(g.positive, g.negative, g.question)) {
                    if (example.isNotBlank()) {
                        Text(example, style = MaterialTheme.typography.bodyMedium, color = OffWhite, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                if (g.commonMistakeAr.isNotBlank()) {
                    Text(
                        g.commonMistakeAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BlueGray,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

/** Badges, each one tied to evidence in the database rather than to time passing. */
data class Badge(val titleAr: String, val detailAr: String, val unlocked: Boolean)

fun badgesFor(stats: ProgressStats, perfectLessons: Int): List<Badge> = listOf(
    Badge("أول درس", "خلصت أول درس", stats.daysCompleted >= 1),
    Badge("عشرة دروس", "خلصت 10 دروس", stats.daysCompleted >= 10),
    Badge("50 كلمة", "عندك 50 كلمة محفوظة", stats.wordsTracked >= 50),
    Badge("كلمات ثابتة", "20 كلمة بتفتكرها كويس", stats.wordsStrong >= 20),
    Badge("أول محادثة", "سجلت أول تدريب صوتي", stats.speakingAttempts >= 1),
    Badge("درس كامل", "جاوبت كل أسئلة درس صح", perfectLessons >= 1),
    Badge("3 أيام ورا بعض", "دخلت 3 أيام متتابعة", stats.streakDays >= 3),
    Badge("أسبوع كامل", "دخلت 7 أيام متتابعة", stats.streakDays >= 7)
)

@Composable
fun AchievementsScreen(graph: AppGraph, stats: ProgressStats, perfectLessons: Int) {
    val badges = remember(stats, perfectLessons) { badgesFor(stats, perfectLessons) }
    AchievementsContent(badges)
}

/** The badges list on its own, so it can be rendered off-device. */
@Composable
fun AchievementsContent(badges: List<Badge>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("الإنجازات", style = MaterialTheme.typography.headlineMedium, color = OffWhite)
            Text(
                ratio(badges.count { it.unlocked }, badges.size) + " مفتوحة",
                style = MaterialTheme.typography.bodyMedium,
                color = BlueGray
            )
        }
        items(badges) { badge ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (badge.unlocked) AccentSoft else NavySurface, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        badge.titleAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (badge.unlocked) Turquoise else OffWhite
                    )
                    Text(badge.detailAr, style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                }
                Text(
                    if (badge.unlocked) "مفتوح" else "مقفول",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (badge.unlocked) Turquoise else BlueGray
                )
            }
        }
    }
}
