package com.mahmoud.englishjourney.ui.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.ui.theme.AccentSoft
import com.mahmoud.englishjourney.ui.theme.BlueGray
import com.mahmoud.englishjourney.ui.theme.OffWhite
import com.mahmoud.englishjourney.ui.theme.Turquoise

/**
 * The feedback layer: a small bundled sound pack, haptics, a mascot and the combo counter.
 *
 * The point of this file is feedback density. Something good happens within a fraction of a
 * second of every answer, and something bigger every few answers. Everything is local: the
 * sounds are WAV files shipped in the APK, the mascot is drawn with the Compose canvas, so
 * there is no download and no network anywhere in this path.
 */
object Sfx {
    const val CORRECT = "correct"
    const val WRONG = "wrong"
    const val COMBO5 = "combo5"
    const val COMBO10 = "combo10"
    const val PERFECT = "perfect"
    const val SESSION_END = "session_end"
    const val CHEST = "chest"
    const val MILESTONE = "milestone"
    const val STAR = "star"
    const val RECORD_START = "record_start"
    const val RECORD_STOP = "record_stop"
    const val APP_OPEN = "app_open"

    val ALL = listOf(
        CORRECT, WRONG, COMBO5, COMBO10, PERFECT, SESSION_END,
        CHEST, MILESTONE, STAR, RECORD_START, RECORD_STOP, APP_OPEN
    )
}

/** Plays the bundled sounds. One player per sound, preloaded, so a tap makes noise immediately. */
class SoundBank(private val context: Context) {

    private val players = mutableMapOf<String, MediaPlayer>()
    var enabled: Boolean = true

    fun preload() {
        if (players.isNotEmpty()) return
        for (name in Sfx.ALL) {
            try {
                val afd = context.assets.openFd("sounds/$name.wav")
                val player = MediaPlayer()
                afd.use {
                    player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                player.prepare()
                players[name] = player
            } catch (e: Exception) {
                // A missing or unreadable sound must never stop the lesson.
            }
        }
    }

    fun play(name: String) {
        if (!enabled) return
        val player = players[name] ?: return
        try {
            if (player.isPlaying) player.pause()
            player.seekTo(0)
            player.start()
        } catch (e: Exception) {
            // Ignore: sound is a bonus, never a requirement.
        }
    }

    fun release() {
        for (player in players.values) {
            try {
                player.release()
            } catch (e: Exception) {
                // Already gone.
            }
        }
        players.clear()
    }
}

@Composable
fun rememberSoundBank(): SoundBank {
    val context = LocalContext.current
    val bank = remember { SoundBank(context.applicationContext) }
    DisposableEffect(bank) {
        bank.preload()
        onDispose { bank.release() }
    }
    return bank
}

/** A short tap for correct, a heavier one for wrong. Never a long buzz. */
fun View.answerFeedback(correct: Boolean) {
    try {
        if (correct) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        } else {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    } catch (e: Exception) {
        // Some devices refuse haptics; the colour and sound still carry the feedback.
    }
}

/** Optional stronger vibration for the end of a session, when the device has a vibrator. */
fun Context.sessionBuzz() {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    } catch (e: Exception) {
        // Haptics are a bonus.
    }
}

/** The five faces of the mascot. It is sad sometimes; the copy never scolds. */
enum class MascotState { IDLE, HAPPY, ENCOURAGING, CELEBRATING, SAD }

/**
 * The mascot, drawn in-app: a round friendly character with a leaf on its head, so nothing is
 * downloaded and it scales to any size.
 */
@Composable
fun Mascot(
    state: MascotState,
    modifier: Modifier = Modifier,
    size: Int = 64
) {
    val bounce by animateFloatAsState(
        targetValue = when (state) {
            MascotState.HAPPY -> 1.08f
            MascotState.CELEBRATING -> 1.18f
            MascotState.ENCOURAGING -> 0.98f
            MascotState.SAD -> 0.94f
            MascotState.IDLE -> 1f
        },
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 900f),
        label = "mascot-bounce"
    )
    val body = when (state) {
        MascotState.SAD -> BlueGray
        else -> Turquoise
    }
    Canvas(modifier = modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.42f * bounce
        val center = Offset(w / 2f, h * 0.56f)
        // body
        drawCircle(color = body, radius = r, center = center)
        // leaf
        drawOval(
            color = Color(0xFF2FBF8F),
            topLeft = Offset(w * 0.5f, h * 0.02f),
            size = Size(w * 0.20f, h * 0.16f)
        )
        // eyes
        val eyeY = center.y - r * 0.18f
        val eyeDx = r * 0.34f
        val eyeR = r * 0.13f
        drawCircle(Color.White, eyeR, Offset(center.x - eyeDx, eyeY))
        drawCircle(Color.White, eyeR, Offset(center.x + eyeDx, eyeY))
        val pupil = r * 0.07f
        val look = when (state) {
            MascotState.ENCOURAGING -> -pupil * 0.4f
            else -> 0f
        }
        drawCircle(OffWhite, pupil, Offset(center.x - eyeDx + look, eyeY))
        drawCircle(OffWhite, pupil, Offset(center.x + eyeDx + look, eyeY))
        // mouth
        val mouthY = center.y + r * 0.24f
        when (state) {
            MascotState.HAPPY, MascotState.CELEBRATING -> {
                drawArc(
                    color = Color.White,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.36f, mouthY - r * 0.24f),
                    size = Size(r * 0.72f, r * 0.52f),
                    style = Stroke(width = r * 0.11f)
                )
            }

            MascotState.SAD -> {
                drawArc(
                    color = Color.White,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.32f, mouthY - r * 0.06f),
                    size = Size(r * 0.64f, r * 0.44f),
                    style = Stroke(width = r * 0.10f)
                )
            }

            MascotState.ENCOURAGING -> {
                drawLine(
                    color = Color.White,
                    start = Offset(center.x - r * 0.24f, mouthY),
                    end = Offset(center.x + r * 0.24f, mouthY),
                    strokeWidth = r * 0.10f
                )
            }

            MascotState.IDLE -> {
                drawArc(
                    color = Color.White,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.24f, mouthY - r * 0.12f),
                    size = Size(r * 0.48f, r * 0.32f),
                    style = Stroke(width = r * 0.09f)
                )
            }
        }
        // cheeks when celebrating
        if (state == MascotState.CELEBRATING) {
            drawCircle(Color(0xFFFFB4A2), r * 0.12f, Offset(center.x - r * 0.62f, mouthY - r * 0.1f))
            drawCircle(Color(0xFFFFB4A2), r * 0.12f, Offset(center.x + r * 0.62f, mouthY - r * 0.1f))
        }
    }
}

/** The combo counter: "3 صح على التوالي". Never takes anything away when it resets. */
@Composable
fun ComboChip(count: Int, modifier: Modifier = Modifier) {
    if (count < 2) return
    Row(
        modifier = modifier
            .background(AccentSoft, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("🔥", style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "$count صح على التوالي",
            style = MaterialTheme.typography.bodyMedium,
            color = Turquoise
        )
    }
}

/** A small ring showing how much of today's goal is done. */
@Composable
fun GoalRing(
    fraction: Float,
    label: String,
    modifier: Modifier = Modifier,
    size: Int = 72
) {
    Box(modifier = modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size.dp)) {
            val stroke = this.size.width * 0.12f
            drawArc(
                color = AccentSoft,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = Turquoise,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke)
            )
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, color = OffWhite)
    }
}

/** Convenience: the sound a given combo tier should make. */
fun comboSound(count: Int): String? = when {
    count > 0 && count % 10 == 0 -> Sfx.COMBO10
    count > 0 && count % 5 == 0 -> Sfx.COMBO5
    else -> null
}
