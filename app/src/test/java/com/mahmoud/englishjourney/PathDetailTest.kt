package com.mahmoud.englishjourney

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.DayLesson
import com.mahmoud.englishjourney.data.PathBuilder
import com.mahmoud.englishjourney.data.PathStage
import com.mahmoud.englishjourney.ui.path.WindingPath
import com.mahmoud.englishjourney.ui.theme.MeiTheme
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.Shape2
import com.mahmoud.englishjourney.ui.theme.Space
import com.mahmoud.englishjourney.ui.theme.Turquoise
import com.mahmoud.englishjourney.ui.theme.ratio
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * A close look at the path itself, rendered large enough that the current node and the mascot
 * beside it are both in frame. Same composables as the app, fed the real curriculum.
 */
class PathDetailTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2000,
            density = Density.XXHIGH,
            softButtons = false
        ),
        theme = "android:Theme.Material.NoActionBar",
        showSystemUi = false
    )

    private fun allLessons(): List<DayLesson> {
        val dir = File("src/main/assets/curriculum")
        return dir.listFiles().orEmpty()
            .filter { it.name.endsWith(".json") }
            .sortedBy { it.name }
            .mapNotNull { f ->
                val day = Regex("""(\d+)""").find(f.name)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
                CurriculumParser.parse(f.readText(), day)
            }
    }

    @Test
    fun pathNodeStates() = paparazzi.snapshot {
        MeiTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val s: PathStage = PathBuilder.build(allLessons(), (1..10).toSet()).first { it.info.index == 2 }
                val current = s.nodes.firstOrNull { it.unlocked && !it.completed }?.day
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(PaddingValues(Space.m))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySurface, Shape2.card)
                            .padding(Space.m)
                    ) {
                        Text("المرحلة ${s.info.index}", style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                        Text(s.info.titleAr, style = MaterialTheme.typography.titleMedium, color = OffWhite)
                        Text(ratio(s.doneCount, s.totalCount), style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                    }
                    WindingPath(nodes = s.nodes, currentDay = current, onOpenDay = {})
                }
            }
        }
    }
}
