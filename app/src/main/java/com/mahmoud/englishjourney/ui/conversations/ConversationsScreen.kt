package com.mahmoud.englishjourney.ui.conversations

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.Exercise
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.data.Grader
import com.mahmoud.englishjourney.ui.lesson.ExerciseContent
import com.mahmoud.englishjourney.ui.lesson.RunnerState
import com.mahmoud.englishjourney.ui.lesson.rememberSpeaker
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.Turquoise

/**
 * REAL LIFE CONVERSATIONS. Each situation is a real dialogue from the curriculum: the learner
 * reads it, hears it, then practises choosing the right reply. It is a reply choice because
 * offline that is the part that can be judged honestly; the voice section handles speaking.
 */
data class ConversationEntry(
    val day: Int,
    val titleAr: String,
    val opener: String,
    val openerAr: String,
    val lineCount: Int
)

@Composable
fun ConversationsScreen(graph: AppGraph, onOpenTutor: () -> Unit) {
    val entries = remember {
        graph.catalog.lessons()
            .filter { it.dialogue.size >= 3 }
            .map { lesson ->
                val first = lesson.dialogue.first()
                ConversationEntry(lesson.day, lesson.titleAr, first.en, first.ar, lesson.dialogue.size)
            }
    }
    var openDay by remember { mutableStateOf<Int?>(null) }

    val current = openDay
    if (current != null) {
        ConversationScreen(graph = graph, day = current, onBack = { openDay = null })
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("محادثات من الحياة", style = MaterialTheme.typography.headlineMedium, color = OffWhite)
            Text(
                "مواقف حقيقية: اقرا الحوار، اسمعه، وبعدين تدرّب على الرد المناسب.",
                style = MaterialTheme.typography.bodyMedium,
                color = BlueGray
            )
        }
        items(entries) { entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavySurface, RoundedCornerShape(20.dp))
                    .clickable { openDay = entry.day }
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("موقف ${entry.day}", style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                    Spacer(Modifier.weight(1f))
                    Text("${entry.lineCount} سطر", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                }
                Text(entry.titleAr, style = MaterialTheme.typography.titleMedium, color = OffWhite)
                Text(entry.opener, style = MaterialTheme.typography.bodyLarge, color = OffWhite, modifier = Modifier.padding(top = 6.dp))
                Text(entry.openerAr, style = MaterialTheme.typography.bodyMedium, color = BlueGray)
            }
        }
        item {
            OutlinedButton(
                onClick = onOpenTutor,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("اتكلم مع المدرس", style = MaterialTheme.typography.labelLarge, color = Turquoise) }
        }
    }
}

@Composable
private fun ConversationScreen(graph: AppGraph, day: Int, onBack: () -> Unit) {
    val lesson = remember(day) { graph.catalog.lesson(day) }
    val replies = remember(day) {
        lesson?.let { graph.catalog.exercises(it) }
            ?.filter { it.type == ExerciseType.DIALOGUE_REPLY }
            .orEmpty()
    }
    var practising by remember(day) { mutableStateOf(false) }
    var runner by remember(day) { mutableStateOf(RunnerState(replies)) }
    val speaker = rememberSpeaker()

    if (lesson == null) {
        Text("الموقف ده مش موجود", color = BlueGray, modifier = Modifier.padding(20.dp))
        return
    }

    val current = runner.current
    if (practising && current != null) {
        ExerciseContent(
            state = runner,
            exercise = current,
            onChoose = { runner = runner.copy(chosen = it) },
            onType = { runner = runner.copy(typed = it) },
            onPickWord = { runner = runner.copy(picked = runner.picked + it) },
            onRemoveWord = { runner = runner.copy(picked = runner.picked - it) },
            onSelectLeft = {},
            onMatchPair = { _, _ -> },
            onCheck = {
                val correct = Grader.isCorrect(current, runner.chosen)
                runner = runner.copy(checked = true, wasCorrect = correct)
                if (correct) runner = runner.copy(correctCount = runner.correctCount + 1)
            },
            onNext = {
                val next = runner.index + 1
                runner = runner.copy(
                    index = next, chosen = "", checked = false, wasCorrect = false
                )
                if (next >= replies.size) practising = false
            },
            onSpeak = { speaker.speak(it) },
            onBack = { practising = false }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "رجوع",
                style = MaterialTheme.typography.bodyMedium,
                color = BlueGray,
                modifier = Modifier.clickable { onBack() }
            )
            Text(lesson.titleAr, style = MaterialTheme.typography.headlineMedium, color = OffWhite)
        }
        items(lesson.dialogue) { line ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavySurface, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text(line.speaker, style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                Text(line.en, style = MaterialTheme.typography.bodyLarge, color = OffWhite)
                Text(line.ar, style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                Text(
                    "اسمع",
                    style = MaterialTheme.typography.labelLarge,
                    color = Turquoise,
                    modifier = Modifier.padding(top = 6.dp).clickable { speaker.speak(line.en) }
                )
            }
        }
        item {
            Button(
                onClick = {
                    runner = RunnerState(replies)
                    practising = replies.isNotEmpty()
                },
                enabled = replies.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Turquoise)
            ) {
                Text(
                    if (replies.isEmpty()) "مفيش تدريب ردود للموقف ده" else "تدرّب على الردود (${replies.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
