package com.mahmoud.englishjourney.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.data.BlockKind
import com.mahmoud.englishjourney.data.SessionBlock
import com.mahmoud.englishjourney.ui.feedback.Mascot
import com.mahmoud.englishjourney.ui.feedback.MascotState
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.Shape2
import com.mahmoud.englishjourney.ui.theme.Sizes
import com.mahmoud.englishjourney.ui.theme.Space
import com.mahmoud.englishjourney.ui.theme.Turquoise
import com.mahmoud.englishjourney.ui.theme.ltr
import com.mahmoud.englishjourney.ui.theme.ratio

/** What the running session shows. Plain data so the screen renders off-device. */
data class SessionUiState(
    val plan: List<SessionBlock> = emptyList(),
    val index: Int = 0,
    val minutesLeft: Int = 12,
    val promptAr: String = "",
    val promptEn: String = "",
    val answered: Int = 0,
    val total: Int = 0
) {
    val block: SessionBlock? get() = plan.getOrNull(index)
}

@Composable
fun SessionContent(
    s: SessionUiState,
    onContinue: () -> Unit,
    onQuit: () -> Unit
) {
    val block = s.block ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "خلص كفاية",
                style = MaterialTheme.typography.bodyMedium,
                color = BlueGray
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = ratio(s.index + 1, s.plan.size),
                style = MaterialTheme.typography.bodyMedium,
                color = BlueGray
            )
            Spacer(Modifier.width(Space.s))
            Text(
                text = ltr(s.minutesLeft) + " دقايق فاضلة",
                style = MaterialTheme.typography.bodyMedium,
                color = Turquoise
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.xxs)
        ) {
            for ((i, b) in s.plan.withIndex()) {
                Box(
                    modifier = Modifier
                        .weight(b.minutes.toFloat())
                        .height(6.dp)
                        .background(
                            if (i <= s.index) Turquoise else NavySurface,
                            RoundedCornerShape(3.dp)
                        )
                ) {}
            }
        }
        Text(block.titleAr, style = MaterialTheme.typography.titleLarge, color = OffWhite)
        Text(block.hintAr, style = MaterialTheme.typography.bodyMedium, color = BlueGray)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavySurface, Shape2.card)
                .padding(Sizes.cardPad)
        ) {
            Text(block.titleAr, style = MaterialTheme.typography.bodyMedium, color = Turquoise)
            Spacer(Modifier.height(Space.xs))
            Text(s.promptAr, style = MaterialTheme.typography.titleMedium, color = OffWhite)
            Spacer(Modifier.height(Space.s))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Sizes.buttonHeight)
                    .background(MaterialTheme.colorScheme.background, Shape2.button),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (s.promptEn.isBlank()) "اكتب أو قول الجملة" else s.promptEn,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (s.promptEn.isBlank()) BlueGray else OffWhite,
                    modifier = Modifier.padding(horizontal = Space.m)
                )
            }
            if (s.total > 0) {
                Spacer(Modifier.height(Space.s))
                Text(
                    text = ratio(s.answered, s.total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BlueGray
                )
            }
        }

        Spacer(Modifier.weight(1f))
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(Sizes.buttonHeight),
            shape = Shape2.button,
            colors = ButtonDefaults.buttonColors(containerColor = Turquoise)
        ) { Text("كمّل", style = MaterialTheme.typography.titleMedium) }
    }
}

/** What one session actually produced. Nothing here is a random reward. */
data class SessionResult(
    val reviewed: Int = 0,
    val newWords: Int = 0,
    val sentencesSaid: Int = 0,
    val streak: Int = 0,
    val freezesLeft: Int = 0,
    val canDo: List<Pair<String, Boolean>> = emptyList(),
    val minutes: Int = 0
)

@Composable
fun SessionEndContent(r: SessionResult, onDone: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Mascot(state = MascotState.CELEBRATING, size = 96)
                Spacer(Modifier.height(Space.s))
                Text("خلصت الجلسة", style = MaterialTheme.typography.headlineMedium, color = OffWhite)
                Text(
                    ltr(r.minutes) + " دقايق عمل حقيقي، مش تقدير",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BlueGray
                )
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavySurface, Shape2.card)
                    .padding(Sizes.cardPad)
            ) {
                StatRow("كلمات راجعتها", ltr(r.reviewed))
                StatRow("كلمات جديدة في جمل", ltr(r.newWords))
                StatRow("جمل قلتها بنفسك", ltr(r.sentencesSaid))
                StatRow("أيام ورا بعض", ltr(r.streak) + " · فريز " + ltr(r.freezesLeft))
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavySurface, Shape2.card)
                    .padding(Sizes.cardPad)
            ) {
                Text("أقدر أعمل إيه", style = MaterialTheme.typography.bodyMedium, color = Turquoise)
                Spacer(Modifier.height(Space.xs))
                for ((label, done) in r.canDo) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = Space.xxs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (done) "تم" else "لسه",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (done) Turquoise else BlueGray
                        )
                        Spacer(Modifier.width(Space.xs))
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (done) OffWhite else BlueGray)
                    }
                }
            }
        }
        item {
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(Sizes.buttonHeight),
                shape = Shape2.button,
                colors = ButtonDefaults.buttonColors(containerColor = Turquoise)
            ) { Text("تمام", style = MaterialTheme.typography.titleMedium) }
        }
        item { Spacer(Modifier.height(Space.m)) }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = Space.xxs)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = BlueGray)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = Turquoise, textAlign = TextAlign.End)
    }
}
