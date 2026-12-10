package com.mahmoud.englishjourney.ui.tutor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.ChatEntry
import com.mahmoud.englishjourney.tutor.Correction
import com.mahmoud.englishjourney.tutor.CorrectionParser
import com.mahmoud.englishjourney.tutor.EngineState
import com.mahmoud.englishjourney.tutor.EngineStatus
import com.mahmoud.englishjourney.tutor.TutorPrompts
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class Bubble(
    val role: String,
    val text: String,
    val correction: Correction? = null
)

@Composable
fun TutorScreen(graph: AppGraph, onOpenSettings: () -> Unit) {
    val scope = rememberCoroutineScope()
    val status by graph.engine.status.collectAsState()
    val bubbles = remember { mutableStateListOf<Bubble>() }
    var streaming by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var systemPrompt by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val history = graph.repo.chatHistory(30)
        bubbles.clear()
        history.forEach { h ->
            bubbles.add(
                if (h.role == "tutor") Bubble("tutor", CorrectionParser.stripBlock(h.text), CorrectionParser.parse(h.text))
                else Bubble("user", h.text)
            )
        }
        val done = graph.repo.completedDays()
        val day = graph.curriculum.nextDay(done)
        val lesson = graph.curriculum.lesson(day)
        val reference = lesson?.let {
            buildString {
                append("كلمات: ").append(it.vocab.joinToString(", ") { v -> "${v.en} (${v.ar})" }).append('\n')
                it.grammar?.let { g ->
                    append("القاعدة: ").append(g.ruleAr).append('\n')
                    append("التركيب: ").append(g.structure).append('\n')
                }
            }
        }.orEmpty()
        val profile = graph.repo.profile()
        systemPrompt = TutorPrompts.systemInstruction(profile.name, day, profile.translationLevel, reference)
        graph.engine.prepare()
        (graph.engine as? com.mahmoud.englishjourney.tutor.LiteRtTutorEngine)?.startSession(systemPrompt)
    }

    TutorContent(
        bubbles = bubbles,
        status = status,
        streaming = streaming,
        onSend = { text ->
            bubbles.add(Bubble("user", text))
            bubbles.add(Bubble("tutor", ""))
            streaming = true
            val index = bubbles.size - 1
            job = scope.launch {
                graph.repo.saveChat("user", text)
                val sb = StringBuilder()
                try {
                    graph.engine.send(emptyList(), text, "").collect { chunk ->
                        sb.append(chunk)
                        bubbles[index] = Bubble(
                            "tutor",
                            CorrectionParser.stripBlock(sb.toString()),
                            CorrectionParser.parse(sb.toString())
                        )
                    }
                } catch (t: Throwable) {
                    bubbles[index] = Bubble("tutor", "حصلت مشكلة في التوليد: ${t.message}")
                } finally {
                    streaming = false
                    val finalText = sb.toString()
                    if (finalText.isNotBlank()) {
                        graph.repo.saveChat("tutor", finalText)
                        CorrectionParser.parse(finalText)?.let { c ->
                            graph.repo.logError("tutor", c.wrong, c.right, c.whyAr)
                        }
                    }
                }
            }
        },
        onCancel = {
            graph.engine.cancel()
            job?.cancel()
            streaming = false
        },
        onSettings = onOpenSettings,
        onRetry = { scope.launch { graph.engine.prepare() } }
    )
}

@Composable
fun TutorContent(
    bubbles: List<Bubble>,
    status: EngineStatus,
    streaming: Boolean,
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
    onSettings: () -> Unit,
    onRetry: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(bubbles.size, status.state) {
        if (bubbles.isNotEmpty()) listState.animateScrollToItem(bubbles.size - 1)
    }
    Column(modifier = Modifier.fillMaxSize()) {
        EngineBanner(status = status, onSettings = onSettings, onRetry = onRetry)

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(bubbles) { b -> ChatBubble(b) }
            if (streaming) {
                item { Text("المدرس بيكتب...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }

        if (status.state == EngineState.READY || status.state == EngineState.GENERATING) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("اكتب جملة إنجليزي...") },
                    maxLines = 4
                )
                if (streaming) {
                    Button(onClick = onCancel) { Text("وقف") }
                } else {
                    Button(
                        onClick = {
                            val text = input.trim()
                            if (text.isEmpty()) return@Button
                            input = ""
                            onSend(text)
                        },
                        enabled = input.isNotBlank()
                    ) { Text("ابعت") }
                }
            }
        }
    }
}

@Composable
private fun EngineBanner(status: EngineStatus, onSettings: () -> Unit, onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NavySurface),
        shape = RoundedCornerShape(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (status.state) {
                EngineState.NOT_BUNDLED -> {
                    Text("مفيش نموذج جوه النسخة دي", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "التطبيق شغال بالدروس كلها، لكن المدرس الذكي محتاج ملف النموذج. نزّل النسخة اللي فيها النموذج.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                EngineState.UNPACKING, EngineState.LOADING -> {
                    Text(status.detail.ifBlank { "بيجهّز النموذج..." }, style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(
                        progress = { status.progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }
                EngineState.READY -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(status.detail, style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                        TextButton(onClick = onSettings) { Text("إعدادات") }
                    }
                }
                EngineState.GENERATING -> Text(status.detail, style = MaterialTheme.typography.bodyMedium)
                EngineState.ERROR -> {
                    Text("النموذج مشتغلش", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                    Text(status.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = onRetry) { Text("جرّب تاني") }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(b: Bubble) {
    val isUser = b.role == "user"
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .background(
                    if (isUser) Turquoise else NavySurface,
                    RoundedCornerShape(16.dp)
                )
                .padding(14.dp)
        ) {
            if (b.text.isNotBlank()) {
                Text(
                    text = b.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start
                )
            }
            b.correction?.let { c ->
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (c.wrong.isNotBlank()) Text("كتبت: ${c.wrong}", style = MaterialTheme.typography.bodyMedium)
                    Text("الصح: ${c.right}", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                    if (c.whyAr.isNotBlank()) Text(c.whyAr, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
