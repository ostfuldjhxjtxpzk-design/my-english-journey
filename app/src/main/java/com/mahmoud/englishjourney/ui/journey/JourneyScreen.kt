package com.mahmoud.englishjourney.ui.journey

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.mahmoud.englishjourney.data.DayLesson
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.CurriculumParser
import com.mahmoud.englishjourney.data.StageNames
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise

@Composable
fun JourneyScreen(graph: AppGraph, onOpenDay: (Int) -> Unit) {
    var completed by remember { mutableStateOf<Set<Int>>(emptySet()) }

    LaunchedEffect(Unit) { completed = graph.repo.completedDays() }

    JourneyContent(
        completed = completed,
        available = graph.curriculum.availableDays(),
        lessonFor = { day -> graph.curriculum.lesson(day) },
        onOpenDay = onOpenDay
    )
}

@Composable
fun JourneyContent(
    completed: Set<Int>,
    available: Collection<Int>,
    lessonFor: (Int) -> DayLesson?,
    onOpenDay: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 20.dp)
    ) {
        item { Text("دروسك", style = MaterialTheme.typography.headlineMedium) }
        item {
            Text(
                "الدروس مفتوحة وبتزيد. خلّص اللي متاح، والباقي بيتضاف.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(available.sorted()) { day ->
            val lesson = lessonFor(day)
            val isDone = completed.contains(day)
            val isAvailable = available.contains(day)
            Card(
                colors = CardDefaults.cardColors(containerColor = NavySurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable(enabled = isAvailable) { onOpenDay(day) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .background(if (isDone) Turquoise else NavySurface, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "$day",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isDone) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lesson?.titleAr ?: "اليوم $day — لسه مش جاهز",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = StageNames.ar(lesson?.stage ?: CurriculumParser.stageForDay(day)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isDone) Text("خلصت", color = Turquoise, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (available.isNotEmpty() && available.all { completed.contains(it) }) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("خلّصت كل الدروس المتاحة دلوقتي", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                        Text(
                            "دروس جديدة بتتضاف على دفعات. المدرس والتدريب شغالين عادي، وتقدر تعيد أي درس خلصته.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
