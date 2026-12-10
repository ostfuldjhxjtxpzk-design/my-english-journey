package com.mahmoud.englishjourney.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.ProgressStats
import com.mahmoud.englishjourney.ui.conversations.ConversationsScreen
import com.mahmoud.englishjourney.ui.extra.AchievementsScreen
import com.mahmoud.englishjourney.ui.extra.GrammarScreen
import com.mahmoud.englishjourney.ui.extra.VocabularyScreen
import com.mahmoud.englishjourney.ui.lesson.LessonScreen
import com.mahmoud.englishjourney.ui.path.PathScreen
import com.mahmoud.englishjourney.ui.practice.PracticeScreen
import com.mahmoud.englishjourney.ui.progress.ProgressScreen
import com.mahmoud.englishjourney.ui.settings.SettingsScreen
import com.mahmoud.englishjourney.ui.theme.Turquoise
import com.mahmoud.englishjourney.ui.tutor.TutorScreen

/** A destination in the bottom bar. Five sections, not everything on one screen. */
private data class Tab(val glyph: String, val title: String)

private val tabs = listOf(
    Tab("🗺", "المسار"),
    Tab("💬", "محادثات"),
    Tab("🎧", "الصوت"),
    Tab("📊", "تقدمي"),
    Tab("🤖", "المدرس")
)

private enum class Overlay { NONE, LESSON, SETTINGS, VOCABULARY, GRAMMAR, ACHIEVEMENTS }

@Composable
fun AppRoot(graph: AppGraph) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var overlay by rememberSaveable { mutableStateOf(Overlay.NONE) }
    var openDay by rememberSaveable { mutableStateOf(-1) }
    var stats by remember { mutableStateOf<ProgressStats?>(null) }
    var perfect by remember { mutableStateOf(0) }

    LaunchedEffect(overlay, tab) {
        stats = graph.repo.stats()
        perfect = graph.repo.perfectLessons()
    }

    fun goLesson(day: Int) {
        openDay = day
        overlay = Overlay.LESSON
    }

    fun closeOverlay() {
        overlay = Overlay.NONE
    }

    BackHandler(enabled = overlay != Overlay.NONE) { closeOverlay() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index && overlay == Overlay.NONE,
                        onClick = {
                            overlay = Overlay.NONE
                            tab = index
                        },
                        icon = { Text(item.glyph, style = MaterialTheme.typography.titleMedium) },
                        label = { Text(item.title, style = MaterialTheme.typography.bodyMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor = Turquoise,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (overlay) {
                Overlay.LESSON -> LessonScreen(
                    graph = graph,
                    day = openDay,
                    onBack = { closeOverlay() },
                    onOpenTutor = {
                        closeOverlay()
                        tab = 4
                    }
                )

                Overlay.SETTINGS -> SettingsScreen(graph = graph, onBack = { closeOverlay() })
                Overlay.VOCABULARY -> VocabularyScreen(graph = graph, onBack = { closeOverlay() })
                Overlay.GRAMMAR -> GrammarScreen(graph = graph, onBack = { closeOverlay() })
                Overlay.ACHIEVEMENTS -> AchievementsScreen(
                    graph = graph,
                    stats = stats ?: ProgressStats(0, 0, 0, 0, 0, 0, 0, 0, 0),
                    perfectLessons = perfect
                )

                Overlay.NONE -> when (tab) {
                    0 -> PathScreen(
                        graph = graph,
                        onOpenDay = { goLesson(it) },
                        onOpenVocabulary = { overlay = Overlay.VOCABULARY },
                        onOpenAchievements = { overlay = Overlay.ACHIEVEMENTS },
                        onOpenSettings = { overlay = Overlay.SETTINGS }
                    )

                    1 -> ConversationsScreen(
                        graph = graph,
                        onOpenTutor = { tab = 4 }
                    )

                    2 -> PracticeScreen(graph = graph)

                    3 -> ProgressScreen(graph = graph)

                    else -> TutorScreen(graph = graph, onOpenSettings = { overlay = Overlay.SETTINGS })
                }
            }
        }
    }
}
