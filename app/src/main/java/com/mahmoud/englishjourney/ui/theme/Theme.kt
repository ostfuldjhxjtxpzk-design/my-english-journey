package com.mahmoud.englishjourney.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Warm, light palette: a paper workbook rather than a dark console. The token names are kept
// from the earlier build so no call site had to change; the values are the approved light theme.
val Navy = Color(0xFFFFF7EF)
val NavySurface = Color(0xFFFFFFFF)
val Turquoise = Color(0xFF12876A)
val OffWhite = Color(0xFF1C2430)
val BlueGray = Color(0xFF6B7684)
val Danger = Color(0xFFC0392B)
val SoftShadow = Color(0x14000000)
val AccentSoft = Color(0xFFE7F4EF)

private val MeiColors = lightColorScheme(
    primary = Turquoise,
    onPrimary = Color.White,
    secondary = BlueGray,
    onSecondary = Color.White,
    background = Navy,
    onBackground = OffWhite,
    surface = NavySurface,
    onSurface = OffWhite,
    surfaceVariant = AccentSoft,
    onSurfaceVariant = BlueGray,
    error = Danger,
    onError = Color.White
)

// Larger than the Material defaults on purpose: the words on screen are the lesson.
private val MeiTypography = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp),
    titleLarge = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
    titleMedium = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 30.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 25.sp),
    labelLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun MeiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MeiColors, typography = MeiTypography, content = content)
}

/** A simple progress bar: a rounded track and a rounded fill. */
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val safe = fraction.coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(AccentSoft, RoundedCornerShape(10.dp))
        ) {
            if (safe > 0f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth(safe)
                        .height(14.dp)
                        .background(Turquoise, RoundedCornerShape(10.dp))
                ) {}
            }
        }
    }
}

// ---- Design tokens. Every screen uses only these; no screen invents its own. ----
object Space {
    val xxs = 4.dp; val xs = 8.dp; val s = 12.dp
    val m = 16.dp; val l = 24.dp; val xl = 32.dp
}
object Shape2 { val card = RoundedCornerShape(20.dp); val button = RoundedCornerShape(16.dp); val chip = RoundedCornerShape(12.dp) }
object Sizes { val buttonHeight = 56.dp; val node = 64.dp; val nodeCurrent = 84.dp; val cardPad = 16.dp }

/** Wraps a value in LTR isolates so counts, totals and dates never reverse in RTL Arabic. */
fun ltr(value: Any): String = "\u2066" + value.toString() + "\u2069"
fun ratio(done: Any, total: Any): String = ltr(done) + " \u0645\u0646 " + ltr(total)
