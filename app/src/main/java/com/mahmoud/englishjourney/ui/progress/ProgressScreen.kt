package com.mahmoud.englishjourney.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.data.ProgressStats
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.ProgressBar
import com.mahmoud.englishjourney.ui.theme.Turquoise
import com.mahmoud.englishjourney.ui.theme.ratio

@Composable
fun ProgressScreen(graph: AppGraph) {
    var stats by remember { mutableStateOf<ProgressStats?>(null) }

    LaunchedEffect(Unit) { stats = graph.repo.stats() }

    ProgressContent(stats)
}

@Composable
fun ProgressContent(s: ProgressStats?) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("تطوري الحقيقي", style = MaterialTheme.typography.headlineMedium)
        Text(
            "كل رقم هنا جاي من حاجة عملتها فعلًا: اختبارات، كلمات راجعتها، محادثات. مفيش نسبة تقديرية.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (s == null) {
            Text("بنحسب...", style = MaterialTheme.typography.bodyMedium)
            return@Column
        }

        Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("الأرقام", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                Text("${s.daysCompleted}", style = MaterialTheme.typography.headlineMedium, color = Turquoise)
                Text("درس خلّصته", style = MaterialTheme.typography.bodyLarge)
                BarRow("كلمات ثبتت", s.wordsStrong, s.wordsTracked)
                BarRow("إجابات صح في الاختبارات", s.quizCorrect, s.quizTotal)
                Spacer(Modifier.height(6.dp))
                Metric("دروس خلّصتها", "${s.daysCompleted} درس")
                Metric("سلسلة الأيام", "${s.streakDays} يوم")
                Metric("كلمات بتتابعها", "${s.wordsTracked}")
                Metric("كلمات ثبتت (٣ مراجعات صح)", "${s.wordsStrong}")
                Metric("إجابات صح في الاختبارات", ratio(s.quizCorrect, s.quizTotal))
                Metric("رسايل كتبتها للمدرس", "${s.chatsCount}")
                Metric("أخطاء اتسجلت", "${s.errorsLogged}")
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("مقارنة الأداء", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                if (s.quizTotal < 20) {
                    Text(
                        "المقارنة بتظهر لما يكون عندك نتايج كفاية. دلوقتي عندك ${s.quizTotal} سؤال متجاوب. " +
                            "كمّل دروس واختبارات وأول ما الأرقام تكفي هتشوف الفرق بين أول اختبار وآخره.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val ratio = if (s.quizTotal == 0) 0.0 else s.quizCorrect.toDouble() / s.quizTotal
                    Text(
                        "نسبة الإجابات الصح في كل الاختبارات: ${(ratio * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        "ده رقم محسوب من اختباراتك الحقيقية، مش تقدير.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BarRow(label: String, done: Int, total: Int) {
    val fraction = if (total <= 0) 0f else done.toFloat() / total
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(ratio(done, total), style = MaterialTheme.typography.bodyLarge, color = Turquoise)
        }
        ProgressBar(fraction = fraction)
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = Turquoise)
    }
}
