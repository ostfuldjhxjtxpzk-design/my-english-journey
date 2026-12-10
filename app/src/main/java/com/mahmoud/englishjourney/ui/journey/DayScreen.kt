package com.mahmoud.englishjourney.ui.journey

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.audio.Speaker
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.StageNames
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise
import kotlinx.coroutines.launch

@Composable
fun DayScreen(
    graph: AppGraph,
    day: Int,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.release() } }

    var lesson by remember(day) { mutableStateOf<DayLesson?>(null) }
    var loaded by remember(day) { mutableStateOf(false) }
    val answers = remember(day) { mutableStateMapOf<Int, String>() }
    var submitted by remember(day) { mutableStateOf(false) }
    var saved by remember(day) { mutableStateOf(false) }

    LaunchedEffect(day) {
        lesson = graph.curriculum.lesson(day)
        loaded = true
    }

    DayContent(
        lesson = lesson,
        loaded = loaded,
        day = day,
        onBack = onBack,
        onFinish = { score, total ->
            scope.launch {
                lesson?.let { graph.repo.addVocab(it) }
                graph.repo.markDayDone(day, score, total)
                onFinished()
            }
        }
    )
}

@Composable
fun DayContent(
    lesson: DayLesson?,
    loaded: Boolean,
    day: Int,
    onBack: () -> Unit,
    onFinish: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.release() } }
    val answers = remember(day) { mutableStateMapOf<Int, String>() }
    var submitted by remember(day) { mutableStateOf(false) }
    val l = lesson
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("رجوع") }
            Text("درس $day", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (!loaded) {
            Text("بنفتح الدرس...", style = MaterialTheme.typography.bodyMedium)
            return@Column
        }

        if (l == null) {
            Text("الدرس ده مش موجود في النسخة اللي عندك", style = MaterialTheme.typography.titleLarge)
            Text(
                "الأيام بتتضاف على دفعات، وتقدمك محفوظ. جرّب يوم تاني من رحلة التعلم.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }

        Text(l.titleAr, style = MaterialTheme.typography.headlineMedium)
        Text(StageNames.ar(l.stage), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (l.goalsAr.isNotEmpty()) {
            SectionCard("هدف اليوم") {
                l.goalsAr.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
            }
        }

        if (l.vocab.isNotEmpty()) {
            SectionCard("كلمات النهاردة") {
                l.vocab.forEach { v ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(v.en, style = MaterialTheme.typography.titleMedium, color = Turquoise)
                            Text("— ${v.ar}", style = MaterialTheme.typography.bodyLarge)
                        }
                        if (v.exampleEn.isNotBlank()) Text(v.exampleEn, style = MaterialTheme.typography.bodyMedium)
                        if (v.exampleAr.isNotBlank()) {
                            Text(v.exampleAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { speaker.say(v.en, false) }) { Text("اسمع") }
                            TextButton(onClick = { speaker.say(v.en, true) }) { Text("بالراحة") }
                        }
                        HorizontalDivider(color = NavySurface)
                        Spacer(Modifier.height(4.dp))
                    }
                }
                if (!speaker.isReady) {
                    Text(
                        speaker.unavailableReason ?: "الصوت لسه بيجهز",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        l.grammar?.let { g ->
            SectionCard("القاعدة") {
                if (g.ruleAr.isNotBlank()) Text(g.ruleAr, style = MaterialTheme.typography.bodyLarge)
                if (g.whyAr.isNotBlank()) Text(g.whyAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (g.structure.isNotBlank()) Text(g.structure, style = MaterialTheme.typography.titleMedium, color = Turquoise)
                if (g.positive.isNotBlank()) Text("مثبت: ${g.positive}", style = MaterialTheme.typography.bodyLarge)
                if (g.negative.isNotBlank()) Text("منفي: ${g.negative}", style = MaterialTheme.typography.bodyLarge)
                if (g.question.isNotBlank()) Text("سؤال: ${g.question}", style = MaterialTheme.typography.bodyLarge)
                if (g.commonMistakeAr.isNotBlank()) {
                    Text("خطأ شائع: ${g.commonMistakeAr}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (l.dialogue.isNotEmpty()) {
            SectionCard("محادثة") {
                l.dialogue.forEach { line ->
                    Column {
                        Text(line.speaker, style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                        Text(line.en, style = MaterialTheme.typography.bodyLarge)
                        if (line.ar.isNotBlank()) {
                            Text(line.ar, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { speaker.say(line.en, false) }) { Text("اسمع الجملة") }
                    }
                }
            }
        }

        if (l.tasksAr.isNotEmpty()) {
            SectionCard("مهام النهاردة") {
                l.tasksAr.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
            }
        }

        if (l.quiz.isNotEmpty()) {
            SectionCard("اختبار سريع") {
                l.quiz.forEachIndexed { index, q ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(q.qAr, style = MaterialTheme.typography.titleMedium)
                        q.options.forEach { option ->
                            val chosen = answers[index] == option
                            val correct = submitted && option == q.answer
                            val wrong = submitted && chosen && option != q.answer
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            correct -> Turquoise
                                            wrong -> MaterialTheme.colorScheme.error
                                            chosen -> NavySurface
                                            else -> MaterialTheme.colorScheme.background
                                        },
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = !submitted) { answers[index] = option }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (correct) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (!submitted) {
                    Button(
                        onClick = { submitted = true },
                        enabled = answers.size == l.quiz.size,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("صحّح الاختبار") }
                } else {
                    val score = l.quiz.indices.count { answers[it] == l.quiz[it].answer }
                    Text("نتيجتك: $score من ${l.quiz.size}", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                }
            }
        }

        Button(
            onClick = {
                val score = if (l.quiz.isEmpty()) 0 else l.quiz.indices.count { answers[it] == l.quiz[it].answer }
                onFinish(score, l.quiz.size)
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("خلّصت درس النهاردة", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Turquoise)
            content()
        }
    }
}
