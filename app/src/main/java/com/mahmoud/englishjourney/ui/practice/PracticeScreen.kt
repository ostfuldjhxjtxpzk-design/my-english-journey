package com.mahmoud.englishjourney.ui.practice

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.asr.AsrEngine
import com.mahmoud.englishjourney.asr.SpeechTarget
import com.mahmoud.englishjourney.asr.SpeechTargets
import com.mahmoud.englishjourney.audio.Speaker
import com.mahmoud.englishjourney.data.ErrorEntry
import com.mahmoud.englishjourney.data.VocabCard
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise
import kotlinx.coroutines.launch

@Composable
fun PracticeScreen(graph: AppGraph) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.release() } }

    var cards by remember { mutableStateOf<List<VocabCard>>(emptyList()) }
    var index by remember { mutableStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var reviewed by remember { mutableStateOf(0) }
    var errors by remember { mutableStateOf<List<ErrorEntry>>(emptyList()) }
    var speakTargets by remember { mutableStateOf<List<SpeechTarget>>(emptyList()) }
    var dayLabel by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        cards = graph.repo.dueCards(30)
        errors = graph.repo.recentErrors(5)
        val day = graph.curriculum.nextDay(graph.repo.completedDays())
        val lesson = graph.curriculum.lesson(day)
        dayLabel = if (lesson != null) "اليوم $day · ${lesson.titleAr}" else "اليوم $day"
        speakTargets = lesson?.let { SpeechTargets.forLesson(it) } ?: emptyList()
    }

    PracticeContent(
        cards = cards,
        errors = errors,
        speakTargets = speakTargets,
        dayLabel = dayLabel,
        asr = graph.asr,
        onReview = { card, ok -> scope.launch { graph.repo.reviewCard(card, ok) } }
    )
}

@Composable
fun PracticeContent(
    cards: List<VocabCard>,
    errors: List<ErrorEntry>,
    speakTargets: List<SpeechTarget>,
    dayLabel: String,
    asr: AsrEngine,
    onReview: (VocabCard, Boolean) -> Unit
) {
    val context = LocalContext.current
    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) { onDispose { speaker.release() } }
    var index by remember { mutableStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var reviewed by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("التدريب", style = MaterialTheme.typography.headlineMedium)
        Text(
            "مراجعة الكلمات اللي مستحقة النهاردة. الكلمة اللي تفتكرها بترجع بعد وقت أطول، واللي تنساها بترجع بكرة.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (cards.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("مفيش كلمات مستحقة دلوقتي", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "الكلمات بتتضاف لما تخلّص درس. لو خلّصت درس النهاردة، ارجع هنا بعد شوية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (index < cards.size) {
            val card = cards[index]
            Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("كلمة ${index + 1} من ${cards.size}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(card.en, style = MaterialTheme.typography.headlineMedium, color = Turquoise)
                    OutlinedButton(onClick = { speaker.say(card.en, false) }) { Text("اسمع") }
                    if (revealed) {
                        Text(card.ar, style = MaterialTheme.typography.titleLarge)
                        if (card.exampleEn.isNotBlank()) Text(card.exampleEn, style = MaterialTheme.typography.bodyLarge)
                        if (card.exampleAr.isNotBlank()) {
                            Text(card.exampleAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onReview(card, true)
                                    reviewed++
                                    index++
                                    revealed = false
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("فاكرها") }
                            Button(
                                onClick = {
                                    onReview(card, false)
                                    reviewed++
                                    index++
                                    revealed = false
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("نسيتها") }
                        }
                    } else {
                        Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth()) { Text("شوف المعنى") }
                    }
                }
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("خلّصت المراجعة", style = MaterialTheme.typography.titleLarge, color = Turquoise)
                    Text("راجعت $reviewed كلمة النهاردة.", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        SpeakingSection(asr = asr, targets = speakTargets, dayLabel = dayLabel)

        if (errors.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أخطاء سجّلها المدرس", style = MaterialTheme.typography.titleMedium)
                    errors.forEach { e ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            if (e.learnerText.isNotBlank()) Text(e.learnerText, style = MaterialTheme.typography.bodyMedium)
                            if (e.corrected.isNotBlank()) Text(e.corrected, style = MaterialTheme.typography.bodyLarge, color = Turquoise)
                            if (e.explanationAr.isNotBlank()) {
                                Text(e.explanationAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}
