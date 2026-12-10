package com.mahmoud.englishjourney.ui.lesson

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mahmoud.englishjourney.data.VocabItem
import com.mahmoud.englishjourney.ui.art.HomeHeroArt
import com.mahmoud.englishjourney.ui.art.RobotMascot
import com.mahmoud.englishjourney.ui.theme.AccentSoft

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.Exercise
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.data.Grader
import com.mahmoud.englishjourney.data.LessonSource
import com.mahmoud.englishjourney.data.Xp
import com.mahmoud.englishjourney.ui.feedback.MascotState
import com.mahmoud.englishjourney.ui.feedback.Sfx
import com.mahmoud.englishjourney.ui.feedback.answerFeedback
import com.mahmoud.englishjourney.ui.feedback.comboSound
import com.mahmoud.englishjourney.ui.feedback.rememberSoundBank
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.Danger
import com.mahmoud.englishjourney.ui.theme.Space
import com.mahmoud.englishjourney.ui.theme.Shape2
import com.mahmoud.englishjourney.ui.theme.Sizes
import com.mahmoud.englishjourney.ui.theme.ltr
import com.mahmoud.englishjourney.ui.theme.ratio
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.ProgressBar
import com.mahmoud.englishjourney.ui.theme.Turquoise
import java.util.Locale

/**
 * The lesson: read the lesson, then work through its exercises, then see what was earned.
 * Every question and every answer comes from the lesson's own content.
 */
private enum class Phase { CONTENT, RUNNING, RESULT }

@Composable
fun LessonScreen(
    graph: AppGraph,
    day: Int,
    onBack: () -> Unit,
    onOpenTutor: () -> Unit
) {
    val lesson = remember(day) { graph.catalog.lesson(day) }
    val exercises = remember(day) { lesson?.let { graph.catalog.exercises(it) }.orEmpty() }
    var phase by remember(day) { mutableStateOf(Phase.CONTENT) }
    var runner by remember(day) { mutableStateOf(RunnerState(exercises)) }
    var saved by remember(day) { mutableStateOf(false) }
    var mascot by remember(day) { mutableStateOf(MascotState.IDLE) }
    var combo by remember(day) { mutableStateOf(0) }
    val speaker = rememberSpeaker()
    val sound = rememberSoundBank()
    val view = LocalView.current

    if (lesson == null) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text("الدرس ده مش موجود في النسخة دي", color = BlueGray)
        }
        return
    }

    when (phase) {
        Phase.CONTENT -> LessonContent(
            lesson = lesson,
            exerciseCount = exercises.size,
            onStart = {
                runner = RunnerState(exercises)
                phase = Phase.RUNNING
            },
            onBack = onBack,
            onOpenTutor = onOpenTutor
        )

        Phase.RUNNING -> {
            val current = runner.exercises.getOrNull(runner.index)
            if (current == null) {
                phase = Phase.RESULT
            } else {
                ExerciseContent(
                    state = runner,
                    exercise = current,
                    onChoose = { choice -> runner = runner.copy(chosen = choice) },
                    onType = { text -> runner = runner.copy(typed = text) },
                    onPickWord = { word ->
                        if (!runner.checked) runner = runner.copy(picked = runner.picked + word)
                    },
                    onRemoveWord = { word ->
                        if (!runner.checked) {
                            val next = runner.picked.toMutableList()
                            next.remove(word)
                            runner = runner.copy(picked = next)
                        }
                    },
                    onSelectLeft = { left -> runner = runner.copy(matchedLeft = left) },
                    onMatchPair = { left, right ->
                        val correct = current.pairs.any { it.first == left && it.second == right }
                        runner = if (correct) {
                            runner.copy(matched = runner.matched + "$left|$right", matchedLeft = "")
                        } else {
                            runner.copy(matchedLeft = "")
                        }
                    },
                    onCheck = {
                        val correct = when (current.type) {
                            ExerciseType.ORDER_WORDS, ExerciseType.BUILD_FROM_PROMPT ->
                                Grader.wordOrderCorrect(current, runner.picked)
                            ExerciseType.MATCH_WORDS ->
                                current.pairs.all { runner.matched.contains("${it.first}|${it.second}") }
                            else -> Grader.isCorrect(current, if (current.isTyped) runner.typed else runner.chosen)
                        }
                        runner = runner.copy(checked = true, wasCorrect = correct)
                        runner = if (correct) {
                            runner.copy(correctCount = runner.correctCount + 1)
                        } else {
                            runner.copy(wrong = runner.wrong + (current to givenAnswer(current, runner)))
                        }
                        // Feedback lands immediately: sound, tap and the mascot's face.
                        sound.play(if (correct) Sfx.CORRECT else Sfx.WRONG)
                        view.answerFeedback(correct)
                        mascot = if (correct) MascotState.HAPPY else MascotState.ENCOURAGING
                        combo = if (correct) {
                            val next = combo + 1
                            comboSound(next)?.let { sound.play(it) }
                            next
                        } else {
                            0
                        }
                    },
                    onNext = {
                        val nextIndex = runner.index + 1
                        runner = runner.copy(
                            index = nextIndex,
                            chosen = "",
                            typed = "",
                            picked = emptyList(),
                            matchedLeft = "",
                            matched = emptySet(),
                            checked = false,
                            wasCorrect = false
                        )
                        if (nextIndex >= exercises.size) phase = Phase.RESULT
                    },
                    onSpeak = { text -> speaker.speak(text) },
                    onBack = onBack,
                    mascot = mascot,
                    combo = combo
                )
            }
        }

        Phase.RESULT -> {
            LaunchedEffect(Unit) {
                if (!saved) {
                    saved = true
                    graph.repo.markDayDone(day, runner.correctCount, exercises.size)
                    sound.play(if (runner.correctCount == exercises.size && exercises.isNotEmpty()) Sfx.PERFECT else Sfx.SESSION_END)
                    mascot = MascotState.CELEBRATING
                    graph.repo.addVocab(lesson)
                    for ((exercise, given) in runner.wrong) {
                        graph.repo.logError(
                            kind = exercise.type.name,
                            learnerText = given,
                            corrected = exercise.answer,
                            explanationAr = exercise.explanationAr
                        )
                    }
                }
            }
            ResultContent(
                lesson = lesson,
                correct = runner.correctCount,
                total = exercises.size,
                xp = Xp.PER_LESSON + runner.correctCount * Xp.PER_CORRECT_ANSWER,
                wrong = runner.wrong,
                onDone = onBack,
                onRetry = {
                    runner = RunnerState(exercises)
                    combo = 0
                    mascot = MascotState.IDLE
                    phase = Phase.RUNNING
                }
            )
        }
    }
}

private fun givenAnswer(exercise: Exercise, state: RunnerState): String = when {
    exercise.type == ExerciseType.ORDER_WORDS || exercise.type == ExerciseType.BUILD_FROM_PROMPT ->
        state.picked.joinToString(" ")
    exercise.type == ExerciseType.MATCH_WORDS -> state.matched.joinToString(", ")
    exercise.isTyped -> state.typed
    else -> state.chosen
}

/** Text to speech for listening items, with an honest no-voice path. */
class LessonSpeaker(private val tts: TextToSpeech?) {
    var available: Boolean = false

    fun speak(text: String) {
        if (text.isBlank() || tts == null) return
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mei-${text.hashCode()}")
        } catch (e: Exception) {
            available = false
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            // Nothing to do: the engine is already gone.
        }
    }
}

@Composable
fun rememberSpeaker(): LessonSpeaker {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    val engine = remember {
        try {
            TextToSpeech(context) { status -> ready = status == TextToSpeech.SUCCESS }
        } catch (e: Exception) {
            null
        }
    }
    val speaker = remember(engine) { LessonSpeaker(engine) }
    DisposableEffect(engine) { onDispose { speaker.release() } }
    if (ready && engine != null) {
        try {
            engine.language = Locale.US
            speaker.available = true
        } catch (e: Exception) {
            speaker.available = false
        }
    }
    return speaker
}

// ---------------- content ----------------

@Composable
fun LessonContent(
    lesson: DayLesson,
    exerciseCount: Int,
    onStart: () -> Unit,
    onBack: () -> Unit,
    onOpenTutor: () -> Unit,
    initialTab: Int = 0
) {
    var tab by remember { mutableStateOf(initialTab) }
    val scroll = rememberScrollState()
    val speaker = rememberSpeaker()
    val example = lesson.vocab.firstOrNull { it.exampleEn.isNotBlank() }
    val quoteEn = lesson.grammar?.positive?.takeIf { it.isNotBlank() } ?: example?.exampleEn.orEmpty()
    val quoteAr = example?.exampleAr ?: lesson.goalsAr.firstOrNull().orEmpty()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            // Hero: the illustrated scene, the same art the home screen uses, with the lesson chip.
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                HomeHeroArt(Modifier.fillMaxSize())
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color(0x3314211D),
                            0.5f to Color(0x0014211D),
                            1f to MaterialTheme.colorScheme.background
                        )
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Space.m),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundBtn(onClick = onBack) { BackGlyph(20.dp, OffWhite) }
                    Spacer(Modifier.weight(1f))
                    Column(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(20.dp))
                            .padding(horizontal = Space.s, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Lesson " + ltr(lesson.day) + "/" + ltr(66),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.width(80.dp).height(6.dp).background(AccentSoft, RoundedCornerShape(3.dp))) {
                            Box(
                                Modifier.fillMaxWidth((lesson.day / 66f).coerceIn(0f, 1f))
                                    .height(6.dp).background(Turquoise, RoundedCornerShape(3.dp))
                            ) {}
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    RoundBtn(onClick = onOpenTutor) { HelpGlyph(20.dp, OffWhite) }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-48).dp)
                    .padding(horizontal = Space.m)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            lesson.goalsAr.firstOrNull() ?: lesson.titleAr,
                            style = MaterialTheme.typography.headlineMedium,
                            color = OffWhite
                        )
                        Spacer(Modifier.height(Space.xxs))
                        Text(lesson.titleAr, style = MaterialTheme.typography.bodyLarge, color = BlueGray)
                    }
                    Spacer(Modifier.width(Space.s))
                    RobotMascot(Modifier.size(64.dp))
                }
                Spacer(Modifier.height(Space.m))

                // Learn / Practice / Quiz, the v0 three-segment switcher.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, Shape2.card, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                        .background(Color.White, Shape2.card)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf("Learn" to "تعلّم", "Practice" to "تدرّب", "Quiz" to "اختبار")
                    for ((i, t) in tabs.withIndex()) {
                        val active = tab == i
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (active) Modifier.shadow(
                                        10.dp, RoundedCornerShape(14.dp),
                                        ambientColor = Turquoise.copy(alpha = 0.4f),
                                        spotColor = Turquoise.copy(alpha = 0.4f)
                                    ) else Modifier
                                )
                                .background(if (active) Turquoise else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable { tab = i }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                t.first,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (active) Color.White else BlueGray,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                t.second,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (active) Color.White.copy(alpha = 0.85f) else BlueGray.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Space.m))

                when (tab) {
                    0 -> LearnPanel(lesson, quoteEn, quoteAr, speaker)
                    1 -> PracticePanel(example, speaker)
                    else -> QuizPanel(exerciseCount, onStart)
                }
                Spacer(Modifier.height(140.dp))
            }
        }

        // Sticky next bar.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x00FFF7EF),
                        0.35f to Color(0xF2FFF7EF),
                        1f to Color(0xFFFFF7EF)
                    )
                )
                .padding(horizontal = Space.m, vertical = Space.s)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .shadow(14.dp, Shape2.button, ambientColor = Turquoise.copy(alpha = 0.5f), spotColor = Turquoise.copy(alpha = 0.5f))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF12876A), Color(0xFF0A5B48))),
                            Shape2.button
                        )
                        .clickable {
                            when {
                                tab < 2 -> tab += 1
                                else -> onStart()
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (tab < 2) "التالي" else "ابدأ التمارين",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.width(Space.xs))
                    Text(
                        if (tab < 2) "Next" else ltr(exerciseCount) + " questions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.width(Space.xxs))
                    BackGlyph(18.dp, Color.White, flip = true)
                }
                Spacer(Modifier.width(Space.s))
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .shadow(8.dp, Shape2.button, ambientColor = Color(0x1F000000), spotColor = Color(0x1F000000))
                        .background(Color.White, Shape2.button)
                        .clickable { onOpenTutor() },
                    contentAlignment = Alignment.Center
                ) { HelpGlyph(24.dp, Turquoise) }
            }
        }
    }
}

@Composable
private fun LearnPanel(lesson: DayLesson, quoteEn: String, quoteAr: String, speaker: LessonSpeaker) {
    var playing by remember { mutableStateOf(false) }
    val bullets = buildList {
        lesson.grammar?.ruleAr?.takeIf { it.isNotBlank() }?.let { add(it) }
        lesson.grammar?.structure?.takeIf { it.isNotBlank() }?.let { add(it) }
        lesson.grammar?.whyAr?.takeIf { it.isNotBlank() }?.let { add(it) }
        if (isEmpty()) {
            for (v in lesson.vocab.take(4)) add(v.en + " — " + v.ar)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, Shape2.card, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                .background(Color.White, Shape2.card)
                .padding(Space.m)
        ) {
            Text("القواعد الأساسية", style = MaterialTheme.typography.titleMedium, color = OffWhite)
            Spacer(Modifier.height(Space.s))
            for (b in bullets) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier.size(20.dp).background(Turquoise, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { CheckGlyph(12.dp) }
                    Spacer(Modifier.width(Space.xs))
                    Text(b, style = MaterialTheme.typography.bodyLarge, color = OffWhite)
                }
                Spacer(Modifier.height(Space.xs))
            }
        }

        if (quoteEn.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, Shape2.card, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                    .background(Color(0xFFEAF4EE), Shape2.card)
                    .padding(Space.m)
            ) {
                Text(
                    "\u201C" + quoteEn + "\u201D",
                    style = MaterialTheme.typography.titleLarge,
                    color = OffWhite
                )
                if (quoteAr.isNotBlank()) {
                    Spacer(Modifier.height(Space.xs))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Turquoise.copy(alpha = 0.2f)))
                    Spacer(Modifier.height(Space.xs))
                    Text(quoteAr, style = MaterialTheme.typography.bodyLarge, color = BlueGray)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, Shape2.card, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                .background(Color.White, Shape2.card)
                .padding(Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Turquoise, CircleShape)
                    .clickable {
                        playing = !playing
                        if (playing) speaker.speak(quoteEn) else speaker.speak("")
                    },
                contentAlignment = Alignment.Center
            ) {
                if (playing) PauseGlyph(18.dp, Color.White) else PlayGlyph(18.dp, Color.White)
            }
            Spacer(Modifier.width(Space.s))
            Row(
                modifier = Modifier.weight(1f).height(32.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val wave = listOf(8, 14, 22, 12, 26, 18, 30, 16, 24, 10, 20, 28, 14, 22, 9, 18, 26, 12)
                for ((i, h) in wave.withIndex()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height((h / 2 + 4).dp)
                            .background(
                                if (i < 9) Turquoise else Turquoise.copy(alpha = 0.25f),
                                RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
            Spacer(Modifier.width(Space.s))
            Text("اسمع", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
        }
    }
}

@Composable
private fun PracticePanel(example: VocabItem?, speaker: LessonSpeaker) {
    var revealed by remember { mutableStateOf(false) }
    if (example == null) {
        Text("الدرس ده مفيهوش مثال للنطق", style = MaterialTheme.typography.bodyLarge, color = BlueGray)
        return
    }
    val word = example.en
    val sentence = example.exampleEn
    val parts = sentence.split(word, ignoreCase = false)

    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, Shape2.card, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                .background(Color.White, Shape2.card)
                .padding(Space.m)
        ) {
            Text("أكمل الجملة", style = MaterialTheme.typography.bodyLarge, color = BlueGray)
            Spacer(Modifier.height(Space.s))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(parts.firstOrNull().orEmpty(), style = MaterialTheme.typography.titleLarge, color = OffWhite)
                Box(
                    modifier = Modifier
                        .padding(horizontal = Space.xxs)
                        .background(if (revealed) Color(0xFFEAF4EE) else Color(0x0F12876A), RoundedCornerShape(10.dp))
                        .clickable { revealed = true }
                        .padding(horizontal = Space.s, vertical = 4.dp)
                ) {
                    Text(
                        if (revealed) word else "؟؟؟",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (revealed) Turquoise else BlueGray
                    )
                }
                if (parts.size > 1) {
                    Text(parts.drop(1).joinToString(word), style = MaterialTheme.typography.titleLarge, color = OffWhite)
                }
            }
            Spacer(Modifier.height(Space.xs))
            Text(example.ar, style = MaterialTheme.typography.bodyLarge, color = BlueGray)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, Shape2.card, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
                .background(Color.White, Shape2.card)
                .padding(Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(Color(0xFFFDEFD9), CircleShape)
                    .clickable { speaker.speak(sentence) },
                contentAlignment = Alignment.Center
            ) { PlayGlyph(20.dp, OffWhite) }
            Spacer(Modifier.width(Space.s))
            Column {
                Text("اسمع الجملة وكرّرها بصوت عالي", style = MaterialTheme.typography.bodyLarge, color = OffWhite)
                Text(
                    "النطق هنا للتكرار فقط، مفيش تقييم صوت",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BlueGray
                )
            }
        }
    }
}

@Composable
private fun QuizPanel(exerciseCount: Int, onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, Shape2.card, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
            .background(Color.White, Shape2.card)
            .padding(Space.m)
    ) {
        Text("اختبار الدرس", style = MaterialTheme.typography.titleMedium, color = OffWhite)
        Spacer(Modifier.height(Space.xs))
        Text(
            "\u200F" + ltr(exerciseCount) + " سؤال من كلمات وقواعد الدرس ده",
            style = MaterialTheme.typography.bodyLarge,
            color = BlueGray
        )
        Spacer(Modifier.height(Space.s))
        Text(
            "الأسئلة كلها من محتوى الدرس: اختيار، ترتيب كلمات، كتابة، ونطق.",
            style = MaterialTheme.typography.bodyMedium,
            color = BlueGray
        )
    }
}

@Composable
private fun RoundBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .shadow(6.dp, CircleShape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
            .background(Color.White.copy(alpha = 0.94f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun BackGlyph(size: androidx.compose.ui.unit.Dp, tint: Color, flip: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            if (flip) {
                moveTo(w * 0.62f, h * 0.2f); lineTo(w * 0.3f, h * 0.5f); lineTo(w * 0.62f, h * 0.8f)
            } else {
                moveTo(w * 0.38f, h * 0.2f); lineTo(w * 0.7f, h * 0.5f); lineTo(w * 0.38f, h * 0.8f)
            }
        }
        drawPath(p, tint, style = Stroke(width = w * 0.12f, cap = StrokeCap.Round))
    }
}

@Composable
private fun PlayGlyph(size: androidx.compose.ui.unit.Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.3f, h * 0.18f); lineTo(w * 0.82f, h * 0.5f); lineTo(w * 0.3f, h * 0.82f); close()
        }
        drawPath(p, tint)
    }
}

@Composable
private fun PauseGlyph(size: androidx.compose.ui.unit.Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(tint, Offset(w * 0.26f, h * 0.2f), Size(w * 0.16f, h * 0.6f), CornerRadius(w * 0.06f, w * 0.06f))
        drawRoundRect(tint, Offset(w * 0.58f, h * 0.2f), Size(w * 0.16f, h * 0.6f), CornerRadius(w * 0.06f, w * 0.06f))
    }
}

@Composable
private fun CheckGlyph(size: androidx.compose.ui.unit.Dp) {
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
private fun HelpGlyph(size: androidx.compose.ui.unit.Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawCircle(tint, w * 0.46f, Offset(w / 2f, w / 2f), style = Stroke(w * 0.1f))
        val p = Path().apply {
            moveTo(w * 0.38f, w * 0.4f)
            quadraticTo(w * 0.5f, w * 0.24f, w * 0.62f, w * 0.4f)
            quadraticTo(w * 0.5f, w * 0.5f, w * 0.5f, w * 0.58f)
        }
        drawPath(p, tint, style = Stroke(w * 0.1f, cap = StrokeCap.Round))
        drawCircle(tint, w * 0.055f, Offset(w * 0.5f, w * 0.72f))
    }
}

// ---------------- result ----------------

@Composable
fun ResultContent(
    lesson: DayLesson,
    correct: Int,
    total: Int,
    xp: Int,
    wrong: List<Pair<Exercise, String>>,
    onDone: () -> Unit,
    onRetry: () -> Unit
) {
    val fraction = if (total == 0) 0f else correct.toFloat() / total
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavySurface, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("خلصت درس ${lesson.day}", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                Text("$correct من $total", style = MaterialTheme.typography.headlineMedium, color = OffWhite)
                Spacer(Modifier.height(12.dp))
                ProgressBar(fraction = fraction)
                Spacer(Modifier.height(12.dp))
                Text("+$xp نقطة", style = MaterialTheme.typography.titleMedium, color = Turquoise)
            }
        }

        if (wrong.isNotEmpty()) {
            item { Text("الأخطاء اللي هتراجعها", style = MaterialTheme.typography.titleMedium, color = OffWhite) }
            items(wrong) { pair ->
                val exercise = pair.first
                val given = pair.second
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavySurface, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text(exercise.promptAr, style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                    Text("إجابتك: $given", style = MaterialTheme.typography.bodyLarge, color = Danger)
                    Text("الصح: ${exercise.answer}", style = MaterialTheme.typography.bodyLarge, color = Turquoise)
                    if (exercise.explanationAr.isNotBlank()) {
                        Text(
                            exercise.explanationAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BlueGray,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Turquoise)
            ) { Text("تمام، كمّل", style = MaterialTheme.typography.titleMedium) }
        }
        item {
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("أعد الدرس", style = MaterialTheme.typography.labelLarge, color = Turquoise) }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
