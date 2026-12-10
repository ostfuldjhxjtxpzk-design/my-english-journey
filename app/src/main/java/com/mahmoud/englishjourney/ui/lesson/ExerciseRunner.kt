package com.mahmoud.englishjourney.ui.lesson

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.data.Exercise
import com.mahmoud.englishjourney.data.ExerciseType
import com.mahmoud.englishjourney.ui.feedback.ComboChip
import com.mahmoud.englishjourney.ui.feedback.Mascot
import com.mahmoud.englishjourney.ui.feedback.MascotState
import com.mahmoud.englishjourney.ui.theme.AccentSoft
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.Danger
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.ProgressBar
import com.mahmoud.englishjourney.ui.theme.Turquoise

/**
 * Everything the exercise runner needs to draw one question. Plain data so the runner can be
 * rendered off-device in tests.
 */
data class RunnerState(
    val exercises: List<Exercise>,
    val index: Int = 0,
    val chosen: String = "",
    val typed: String = "",
    val picked: List<String> = emptyList(),
    val matchedLeft: String = "",
    val matched: Set<String> = emptySet(),
    val checked: Boolean = false,
    val wasCorrect: Boolean = false,
    val correctCount: Int = 0,
    val wrong: List<Pair<Exercise, String>> = emptyList()
) {
    val total: Int get() = exercises.size
    val current: Exercise? get() = exercises.getOrNull(index)
}

/**
 * One exercise on screen: the prompt, the way the learner answers it, and the feedback that
 * explains the answer in Arabic after they check it.
 */
@Composable
fun ExerciseContent(
    state: RunnerState,
    exercise: Exercise,
    onChoose: (String) -> Unit,
    onType: (String) -> Unit,
    onPickWord: (String) -> Unit,
    onRemoveWord: (String) -> Unit,
    onSelectLeft: (String) -> Unit,
    onMatchPair: (String, String) -> Unit,
    onCheck: () -> Unit,
    onNext: () -> Unit,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit,
    mascot: MascotState = MascotState.IDLE,
    combo: Int = 0
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "خروج",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BlueGray,
                    modifier = Modifier.clickable { onBack() }
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "سؤال ${state.index + 1} من ${state.total}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BlueGray
                )
                Spacer(Modifier.weight(1f))
                ComboChip(combo)
            }
            Spacer(Modifier.height(8.dp))
            ProgressBar(fraction = if (state.total == 0) 0f else state.index.toFloat() / state.total)
        }

        item {
            Text(
                text = exercise.type.labelAr,
                style = MaterialTheme.typography.bodyMedium,
                color = Turquoise
            )
            Text(
                text = exercise.promptAr,
                style = MaterialTheme.typography.titleLarge,
                color = OffWhite,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (exercise.passage.isNotBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavySurface, RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Text(exercise.passage, style = MaterialTheme.typography.bodyLarge, color = OffWhite)
                }
            }
        }

        // The English the learner has to work with, per exercise type.
        item {
            when {
                exercise.type == ExerciseType.LISTEN_CHOOSE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AccentSoft, RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("اسمع", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onSpeak(exercise.audioEn) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Turquoise)
                        ) { Text("شغّل الجملة", style = MaterialTheme.typography.labelLarge) }
                        if (state.checked) {
                            Text(
                                exercise.audioEn,
                                style = MaterialTheme.typography.bodyLarge,
                                color = OffWhite,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }

                exercise.type == ExerciseType.PICTURE_CHOICE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySurface, RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = exercise.picture,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                exercise.promptEn.isNotBlank() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySurface, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = exercise.promptEn,
                            style = MaterialTheme.typography.titleLarge,
                            color = OffWhite
                        )
                    }
                }
            }
        }

        // The answer surface.
        when {
            exercise.type == ExerciseType.MATCH_WORDS -> {
                item {
                    MatchBoard(
                        exercise = exercise,
                        state = state,
                        onSelectLeft = onSelectLeft,
                        onMatchPair = onMatchPair
                    )
                }
            }

            exercise.type == ExerciseType.ORDER_WORDS || exercise.type == ExerciseType.BUILD_FROM_PROMPT -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NavySurface, RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        if (state.picked.isEmpty()) {
                            Text("دوس على الكلمات بالترتيب", style = MaterialTheme.typography.bodyMedium, color = BlueGray)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (word in state.picked) {
                                WordChip(word, selected = true) { if (!state.checked) onRemoveWord(word) }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (word in exercise.words) {
                                if (!state.picked.contains(word)) {
                                    WordChip(word, selected = false) { onPickWord(word) }
                                }
                            }
                        }
                    }
                }
            }

            exercise.isTyped -> {
                item {
                    OutlinedTextField(
                        value = state.typed,
                        onValueChange = { if (!state.checked) onType(it) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.checked,
                        label = { Text("اكتب الإجابة") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (!state.checked) onCheck() })
                    )
                }
            }

            else -> {
                for (option in exercise.options) {
                    item {
                        OptionRow(
                            text = option,
                            selected = state.chosen == option,
                            checked = state.checked,
                            isAnswer = option == exercise.answer,
                            onClick = { if (!state.checked) onChoose(option) }
                        )
                    }
                }
            }
        }

        // Feedback, in Arabic, with the right answer and why.
        if (state.checked) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (state.wasCorrect) AccentSoft else NavySurface, RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mascot(state = mascot, size = 44)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (state.wasCorrect) "برافو" else "مش مشكلة",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (state.wasCorrect) Turquoise else Danger
                        )
                    }
                    if (!state.wasCorrect) {
                        Text("الصح: ${exercise.answer}", style = MaterialTheme.typography.bodyLarge, color = OffWhite)
                    }
                    if (exercise.explanationAr.isNotBlank()) {
                        Text(
                            exercise.explanationAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BlueGray,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    if (exercise.exampleEn.isNotBlank() && exercise.exampleEn != exercise.answer) {
                        Text(
                            "مثال تاني: ${exercise.exampleEn}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Turquoise,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { if (state.checked) onNext() else onCheck() },
                enabled = canCheck(state, exercise),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Turquoise)
            ) {
                Text(
                    text = if (state.checked) "كمّل" else "تحقق",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

private fun canCheck(state: RunnerState, exercise: Exercise): Boolean {
    if (state.checked) return true
    return when {
        exercise.type == ExerciseType.MATCH_WORDS -> exercise.pairs.all { state.matched.contains("${it.first}|${it.second}") }
        exercise.type == ExerciseType.ORDER_WORDS || exercise.type == ExerciseType.BUILD_FROM_PROMPT -> state.picked.isNotEmpty()
        exercise.isTyped -> state.typed.isNotBlank()
        else -> state.chosen.isNotBlank()
    }
}

@Composable
private fun OptionRow(
    text: String,
    selected: Boolean,
    checked: Boolean,
    isAnswer: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        checked && isAnswer -> AccentSoft
        checked && selected -> Color(0xFFFBEAE8)
        selected -> AccentSoft
        else -> NavySurface
    }
    val fg = when {
        checked && isAnswer -> Turquoise
        checked && selected -> Danger
        else -> OffWhite
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(18.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = fg)
    }
}

@Composable
private fun WordChip(word: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(if (selected) AccentSoft else NavySurface, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(word, style = MaterialTheme.typography.bodyLarge, color = if (selected) Turquoise else OffWhite)
    }
}

@Composable
private fun MatchBoard(
    exercise: Exercise,
    state: RunnerState,
    onSelectLeft: (String) -> Unit,
    onMatchPair: (String, String) -> Unit
) {
    val left = exercise.pairs.map { it.first }
    val right = exercise.pairs.map { it.second }.shuffled(kotlin.random.Random(exercise.answer.hashCode().toLong()))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavySurface, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (word in left) {
                    val done = state.matched.any { it.startsWith("$word|") }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (done) AccentSoft else Color.White, RoundedCornerShape(12.dp))
                            .clickable(enabled = !done) { onSelectLeft(word) }
                            .padding(12.dp)
                    ) {
                        Text(
                            word,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (done) Turquoise else OffWhite,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (meaning in right) {
                    val done = state.matched.any { it.endsWith("|$meaning") }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (done) AccentSoft else Color.White, RoundedCornerShape(12.dp))
                            .clickable(enabled = !done && state.matchedLeft.isNotBlank()) {
                                onMatchPair(state.matchedLeft, meaning)
                            }
                            .padding(12.dp)
                    ) {
                        Text(
                            meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (done) Turquoise else OffWhite
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "دوس على الكلمة وبعدين على معناها",
            style = MaterialTheme.typography.bodyMedium,
            color = BlueGray
        )
    }
}
