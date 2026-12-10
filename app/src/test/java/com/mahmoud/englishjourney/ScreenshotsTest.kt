package com.mahmoud.englishjourney

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.mahmoud.englishjourney.asr.AsrEngine
import com.mahmoud.englishjourney.asr.AsrResult
import com.mahmoud.englishjourney.asr.SpeechTargets
import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.ErrorEntry
import com.mahmoud.englishjourney.data.Exercise
import com.mahmoud.englishjourney.data.ExerciseFactory
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.data.LearnerProfile
import com.mahmoud.englishjourney.data.PathBuilder
import com.mahmoud.englishjourney.data.ProgressStats
import com.mahmoud.englishjourney.data.ReadingPack
import com.mahmoud.englishjourney.data.VocabCard
import com.mahmoud.englishjourney.data.Xp
import com.mahmoud.englishjourney.tutor.BenchResult
import com.mahmoud.englishjourney.tutor.Correction
import com.mahmoud.englishjourney.tutor.EngineState
import com.mahmoud.englishjourney.tutor.EngineStatus
import com.mahmoud.englishjourney.ui.extra.AchievementsContent
import com.mahmoud.englishjourney.ui.extra.badgesFor
import com.mahmoud.englishjourney.ui.lesson.ExerciseContent
import com.mahmoud.englishjourney.ui.lesson.LessonContent
import com.mahmoud.englishjourney.ui.lesson.ResultContent
import com.mahmoud.englishjourney.ui.lesson.RunnerState
import com.mahmoud.englishjourney.ui.home.HomeContent
import com.mahmoud.englishjourney.ui.path.PathContent
import com.mahmoud.englishjourney.ui.path.PathUiState
import com.mahmoud.englishjourney.ui.practice.PracticeContent
import com.mahmoud.englishjourney.ui.progress.ProgressContent
import com.mahmoud.englishjourney.ui.session.SessionContent
import com.mahmoud.englishjourney.ui.session.SessionEndContent
import com.mahmoud.englishjourney.ui.settings.BenchmarkContent
import com.mahmoud.englishjourney.ui.settings.SettingsContent
import com.mahmoud.englishjourney.ui.theme.MeiTheme
import com.mahmoud.englishjourney.ui.tutor.Bubble
import com.mahmoud.englishjourney.ui.tutor.TutorContent
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Renders the real screens with Paparazzi, which runs the actual Compose code on the JVM through
 * layoutlib. Nothing here is a mockup: these are the same composables the app shows, fed the real
 * curriculum from assets.
 *
 * Device: 1080 x 2400 at 420 dpi, a tall 6.7 inch phone, close to the Infinix Hot 60 Pro.
 */
class ScreenshotsTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2400,
            density = Density.XXHIGH,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar",
        showSystemUi = false
    )

    private val ready = EngineStatus(EngineState.READY, 1f, "شغال محليًا: Qwen3-1.7B INT4 · GPU", "GPU")

    private fun lesson(day: Int): DayLesson {
        val f = File("src/main/assets/curriculum/day%02d.json".format(day))
        return CurriculumParser.parse(f.readText(), day) ?: error("day $day did not parse")
    }

    private fun allLessons(): List<DayLesson> = (1..52).map { lesson(it) }

    private val readings by lazy {
        val f = File("src/main/assets/reading_passages.json")
        if (f.exists()) ReadingPack.parse(f.readText()) else emptyMap()
    }

    private fun exercises(day: Int): List<Exercise> {
        val all = allLessons()
        return ExerciseFactory.build(all.first { it.day == day }, all, emptyMap(), readings)
    }

    private val profile = LearnerProfile(name = "Mahmoud", createdAt = 0L, dailyMinutes = 15, translationLevel = 1)
    private val stats = ProgressStats(
        daysCompleted = 7, wordsTracked = 64, wordsStrong = 21, chatsCount = 3,
        errorsLogged = 12, speakingAttempts = 9, streakDays = 4, quizCorrect = 78, quizTotal = 92
    )

    private object OfflineAsrStub : AsrEngine {
        override fun isBundled(): Boolean = true
        override suspend fun ensureReady(): String? = null
        override suspend fun recognize(pcm: ShortArray, grammarWords: List<String>): AsrResult =
            AsrResult(emptyList(), "", null)
        override fun close() {}
    }

    private fun frame(content: @androidx.compose.runtime.Composable () -> Unit) {
        paparazzi.snapshot {
            MeiTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
    }


    // ---- the 15 minute session ----

    @Test
    fun session() = frame {
        val plan = com.mahmoud.englishjourney.data.SessionComposer.compose(dueCount = 14, newWordAllowance = 6)
        SessionContent(
            s = com.mahmoud.englishjourney.ui.session.SessionUiState(
                plan = plan,
                index = 0,
                minutesLeft = 9,
                promptAr = "أنا بحب القهوة الصبح",
                promptEn = "",
                answered = 3,
                total = 14
            ),
            onContinue = {},
            onQuit = {}
        )
    }

    @Test
    fun sessionEnd() = frame {
        SessionEndContent(
            r = com.mahmoud.englishjourney.ui.session.SessionResult(
                reviewed = 14,
                newWords = 6,
                sentencesSaid = 3,
                streak = 4,
                freezesLeft = 1,
                minutes = 12,
                canDo = listOf(
                    "أقدر أعرّف نفسي" to true,
                    "أقدر أطلب أكل" to true,
                    "أقدر أسأل عن السعر" to false
                )
            ),
            onDone = {}
        )
    }


    @Test
    fun home() = frame {
        HomeContent(
            s = com.mahmoud.englishjourney.ui.home.HomeUiState(
                name = "Mahmoud",
                levelLabel = "A2",
                levelFraction = 0.42f,
                xp = 2260,
                streak = 12,
                badges = 7,
                missionDone = 1,
                missionTotal = 3,
                nextLevel = "B1",
                missionTitle = "The Red Bus",
                missionXp = 100,
                nextTitle = "Travel English: At the Station",
                nextStage = "المرحلة 2 · بناء الجملة",
                nextWords = 12,
                nextMinutes = 8
            ),
            onContinue = {},
            onStartLesson = {}
        )
    }

    // ---- the learning loop ----

    @Test
    fun path() = frame {
        val completed = (1..7).toSet()
        val stages = PathBuilder.build(allLessons(), completed)
        val xp = Xp.total(stats.daysCompleted, stats.quizCorrect)
        PathContent(
            s = PathUiState(
                name = profile.name,
                xp = xp,
                level = Xp.level(xp),
                streak = stats.streakDays,
                badges = stats.daysCompleted.coerceAtMost(24),
                lessonsDone = stats.daysCompleted,
                lessonsTotal = stages.sumOf { it.totalCount },
                nextDay = stages.firstOrNull { !it.isComplete }?.nodes?.firstOrNull { !it.completed }?.day,
                stages = stages
            ),
            onOpenDay = {}, onOpenVocabulary = {}, onOpenAchievements = {}, onOpenSettings = {}
        )
    }

    @Test
    fun lesson() = frame {
        LessonContent(lesson = lesson(8), exerciseCount = 12, onStart = {}, onBack = {}, onOpenTutor = {})
    }

    @Test
    fun lessonPractice() = frame {
        LessonContent(lesson = lesson(8), exerciseCount = 12, onStart = {}, onBack = {}, onOpenTutor = {}, initialTab = 1)
    }

    @Test
    fun lessonQuiz() = frame {
        LessonContent(lesson = lesson(8), exerciseCount = 12, onStart = {}, onBack = {}, onOpenTutor = {}, initialTab = 2)
    }

    @Test
    fun exerciseChoice() = frame {
        val list = exercises(8)
        val item = list.first { it.options.isNotEmpty() }
        ExerciseContent(
            state = RunnerState(list), exercise = item,
            onChoose = {}, onType = {}, onPickWord = {}, onRemoveWord = {},
            onSelectLeft = {}, onMatchPair = { _, _ -> }, onCheck = {}, onNext = {},
            onSpeak = {}, onBack = {}
        )
    }

    @Test
    fun exerciseOrderWords() = frame {
        val list = exercises(8)
        val item = list.first { it.type == ExerciseType.ORDER_WORDS }
        ExerciseContent(
            state = RunnerState(list, picked = item.words.take(2)),
            exercise = item,
            onChoose = {}, onType = {}, onPickWord = {}, onRemoveWord = {},
            onSelectLeft = {}, onMatchPair = { _, _ -> }, onCheck = {}, onNext = {},
            onSpeak = {}, onBack = {}
        )
    }

    @Test
    fun exerciseReading() = frame {
        val list = exercises(8)
        val item = list.first { it.type == ExerciseType.READING }
        ExerciseContent(
            state = RunnerState(list), exercise = item,
            onChoose = {}, onType = {}, onPickWord = {}, onRemoveWord = {},
            onSelectLeft = {}, onMatchPair = { _, _ -> }, onCheck = {}, onNext = {},
            onSpeak = {}, onBack = {}
        )
    }

    @Test
    fun exerciseFeedbackWrong() = frame {
        val list = exercises(8)
        val item = list.first { it.options.isNotEmpty() }
        ExerciseContent(
            state = RunnerState(
                exercises = list,
                chosen = item.options.first { it != item.answer },
                checked = true,
                wasCorrect = false
            ),
            exercise = item,
            onChoose = {}, onType = {}, onPickWord = {}, onRemoveWord = {},
            onSelectLeft = {}, onMatchPair = { _, _ -> }, onCheck = {}, onNext = {},
            onSpeak = {}, onBack = {}
        )
    }

    @Test
    fun lessonResult() = frame {
        val list = exercises(8)
        ResultContent(
            lesson = lesson(8),
            correct = 9,
            total = list.size,
            xp = Xp.PER_LESSON + 9 * Xp.PER_CORRECT_ANSWER,
            wrong = list.filter { it.options.isNotEmpty() }.take(2).map { it to it.options.last() },
            onDone = {}, onRetry = {}
        )
    }

    @Test
    fun achievements() = frame {
        AchievementsContent(badgesFor(stats, perfectLessons = 2))
    }

    // ---- the other sections ----

    @Test
    fun tutor() = frame {
        TutorContent(
            bubbles = listOf(
                Bubble("tutor", "Hello! What is your name?"),
                Bubble("user", "I from Fayoum."),
                Bubble(
                    "tutor",
                    "Good try. Say: I am from Fayoum.",
                    Correction(wrong = "I from Fayoum.", right = "I am from Fayoum.", whyAr = "لازم am بعد I عشان تقول أنت منين.")
                )
            ),
            status = ready, streaming = false,
            onSend = {}, onCancel = {}, onSettings = {}, onRetry = {}
        )
    }

    @Test
    fun practice() = frame {
        PracticeContent(
            cards = listOf(
                VocabCard(id = 1, en = "hello", ar = "مرحبا", exampleEn = "Hello, I am Ali.", exampleAr = "مرحبا، أنا علي.", day = 1, ease = 2.5, intervalDays = 1, reps = 2, lapses = 0, dueAt = 0L),
                VocabCard(id = 2, en = "name", ar = "اسم", exampleEn = "My name is Ali.", exampleAr = "اسمي علي.", day = 1, ease = 2.5, intervalDays = 1, reps = 2, lapses = 0, dueAt = 0L)
            ),
            errors = listOf(
                ErrorEntry(id = 1, kind = "tutor", learnerText = "I from Fayoum.", corrected = "I am from Fayoum.", explanationAr = "لازم am بعد I.", createdAt = 0L)
            ),
            speakTargets = SpeechTargets.forLesson(lesson(1)),
            dayLabel = "درس 1 · ${lesson(1).titleAr}",
            asr = OfflineAsrStub,
            onReview = { _, _ -> }
        )
    }

    @Test
    fun progress() = frame { ProgressContent(stats) }

    @Test
    fun settings() = frame {
        SettingsContent(
            status = ready,
            tierLabel = "Qwen3-1.7B INT4",
            backend = "GPU",
            tierReason = "الجهاز عنده ذاكرة كفاية للنموذج الكبير",
            storageText = "مساحة النماذج على الجهاز: 1288 ميجا.",
            initialName = "Mahmoud",
            onSaveName = {}, onClearChat = {}, onOpenBench = {}, onBack = {}
        )
    }

    @Test
    fun benchmark() = frame {
        BenchmarkContent(
            results = listOf(
                BenchResult(
                    tier = "Qwen3-1.7B INT4", backend = "GPU", loadMs = 5200, firstChunkMs = 9100,
                    totalMs = 21400, chars = 212, tokens = -1, tokensPerSecond = 3.1,
                    runtimeFirstTokenMs = 8600, prefillTokensPerSecond = 44.0,
                    charsPerSecond = 9.9, peakMemoryMb = 2410, reply = "Hello! I am your teacher. Say: I am fine."
                )
            ),
            running = false, error = "", savedPath = null,
            onRun = {}, onShare = {}, onBack = {}
        )
    }
}
