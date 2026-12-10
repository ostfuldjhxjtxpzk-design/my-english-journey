package com.mahmoud.englishjourney.ui.practice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.activity.compose.LocalActivityResultRegistryOwner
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
import androidx.core.content.ContextCompat
import com.mahmoud.englishjourney.asr.AsrEngine
import com.mahmoud.englishjourney.asr.PronunciationScorer
import com.mahmoud.englishjourney.asr.ScoreResult
import com.mahmoud.englishjourney.asr.SpeechTarget
import com.mahmoud.englishjourney.asr.Verdict
import com.mahmoud.englishjourney.audio.MicRecorder
import com.mahmoud.englishjourney.audio.Speaker
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise
import kotlinx.coroutines.launch

private enum class SpeakPhase { IDLE, RECORDING, SCORING, RESULT }

/**
 * Pronunciation practice. The learner hears the sentence from the day's own content, says it, and
 * the offline recognizer is asked only whether the expected words came out. Nothing is graded on
 * the transcript text and nothing leaves the phone.
 */
@Composable
fun SpeakingSection(asr: AsrEngine, targets: List<SpeechTarget>, dayLabel: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speaker = remember { Speaker(context) }
    val mic = remember { MicRecorder() }
    DisposableEffect(Unit) { onDispose { speaker.release() } }

    var index by remember(targets) { mutableStateOf(0) }
    var phase by remember { mutableStateOf(SpeakPhase.IDLE) }
    var result by remember { mutableStateOf<ScoreResult?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var denied by remember { mutableStateOf(false) }
    var pendingRecord by remember { mutableStateOf(false) }

    val target = targets.getOrNull(index)

    // A host without an activity result registry (a render environment, for example) cannot ask
    // for the microphone. That is reported when the learner taps the button, not hidden.
    val hasRegistry = LocalActivityResultRegistryOwner.current != null
    val permissionLauncher = if (hasRegistry) {
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) pendingRecord = true else denied = true
        }
    } else {
        null
    }

    fun startRecording() {
        val t = target ?: return
        val allowed = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!allowed) {
            val launcher = permissionLauncher
            if (launcher == null) {
                problem = "مش قادر أطلب إذن الميكروفون هنا. جرّب من التطبيق نفسه."
                return
            }
            launcher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        phase = SpeakPhase.RECORDING
        result = null
        problem = null
        denied = false
        scope.launch {
            val recording = mic.record()
            if (recording.error != null) {
                problem = recording.error
                phase = SpeakPhase.IDLE
                return@launch
            }
            phase = SpeakPhase.SCORING
            val expected = PronunciationScorer.expected(t.sentence)
            val heard = asr.recognize(recording.pcm, PronunciationScorer.grammarWords(expected))
            if (heard.error != null) {
                problem = heard.error
                phase = SpeakPhase.IDLE
                return@launch
            }
            result = PronunciationScorer.score(expected, heard.words, recording.voicedMs)
            phase = SpeakPhase.RESULT
        }
    }

    LaunchedEffect(pendingRecord) {
        if (pendingRecord) {
            pendingRecord = false
            startRecording()
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("النطق", style = MaterialTheme.typography.titleMedium, color = Turquoise)
            if (dayLabel.isNotBlank()) {
                Text(dayLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (targets.isEmpty()) {
                Text(
                    "درس النهاردة مش فيه جملة كاملة تتقال. كمّل الدرس وهتلاقي جمل هنا.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            Text("جملة ${index + 1} من ${targets.size}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(target?.sentence.orEmpty(), style = MaterialTheme.typography.headlineMedium)
            if (!target?.hintAr.isNullOrBlank()) {
                Text(target?.hintAr.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { target?.let { speaker.say(it.sentence, false) } },
                    modifier = Modifier.weight(1f)
                ) { Text("اسمع") }
                Button(
                    onClick = { startRecording() },
                    enabled = phase == SpeakPhase.IDLE || phase == SpeakPhase.RESULT,
                    modifier = Modifier.weight(1f)
                ) { Text(if (phase == SpeakPhase.RESULT) "تاني" else "اتكلم") }
            }

            if (!speaker.isReady) {
                Text(
                    "الصوت مش هيشتغل: " + (speaker.unavailableReason ?: "محرك الصوت لسه بيجهّز"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            when (phase) {
                SpeakPhase.RECORDING -> Text("بتسجل... اتكلم دلوقتي", style = MaterialTheme.typography.bodyMedium)
                SpeakPhase.SCORING -> Text("بحلل اللي قلته...", style = MaterialTheme.typography.bodyMedium)
                else -> Unit
            }

            if (denied) {
                Text(
                    "محتاج إذن الميكروفون عشان التقييم. تقدر تديه من إعدادات التطبيق.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            problem?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }

            result?.let { r -> VerdictBlock(r) }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        index = (index + 1) % targets.size
                        result = null
                        problem = null
                        phase = SpeakPhase.IDLE
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("الجملة اللي بعدها") }
            }

            Text(
                "التقييم بيقيس إن كلمات الجملة اتقالت بترتيبها، مش بيدّي درجة لنبرة الصوت.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VerdictBlock(r: ScoreResult) {
    val (title, color) = when (r.verdict) {
        Verdict.CLEAR -> "نطقك واضح" to Turquoise
        Verdict.CLOSE -> "قريب جدًا، جرّب مرة كمان" to MaterialTheme.colorScheme.tertiary
        Verdict.RETRY -> "محتاج تعيدها" to MaterialTheme.colorScheme.error
        Verdict.NO_SPEECH -> "مسِعتش حاجة" to MaterialTheme.colorScheme.error
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = color)
        when (r.verdict) {
            Verdict.NO_SPEECH -> Text(
                "قرّب من الميكروفون واتكلم بصوت أعلى شوية.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Verdict.RETRY -> Text(
                "الكلمات اللي مش واضحة: " + r.missingCore.joinToString(", "),
                style = MaterialTheme.typography.bodyLarge
            )
            else -> {
                if (r.heardText.isNotBlank()) {
                    Text("اللي سمعته: " + r.heardText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (r.words.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                r.words.take(8).forEach { w ->
                    Column(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(w.word, style = MaterialTheme.typography.bodyMedium, color = if (w.heard) Turquoise else MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
