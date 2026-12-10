package com.mahmoud.englishjourney.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.mahmoud.englishjourney.tutor.BenchReport
import java.io.File
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.models.ModelTier
import com.mahmoud.englishjourney.tutor.BenchResult
import com.mahmoud.englishjourney.tutor.BenchmarkRunner
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise
import kotlinx.coroutines.launch

/**
 * Measures the tutor on this actual phone. The numbers shown are the ones this device produced
 * in this run: no estimates and no reference figures from other hardware.
 */
@Composable
fun BenchmarkScreen(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val runner = remember { BenchmarkRunner(context) }
    var running by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<BenchResult>>(emptyList()) }
    var error by remember { mutableStateOf("") }
    var savedFile by remember { mutableStateOf<File?>(null) }

    BenchmarkContent(
        results = results,
        running = running,
        error = error,
        savedPath = savedFile?.absolutePath,
        onRun = { tier ->
            running = true
            error = ""
            scope.launch {
                try {
                    graph.engine.prepare(tier)
                    val r = runner.run(graph.engine)
                    results = results.filterNot { it.tier == r.tier } + r
                } catch (t: Throwable) {
                    error = "فشل القياس على ${tier.label}: ${t.message}"
                } finally {
                    running = false
                }
            }
        },
        onShare = {
            try {
                val f = BenchReport.write(context, results)
                savedFile = f
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f)
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "MEI benchmark " + f.name)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(send, "ابعت ملف القياس"))
            } catch (t: Throwable) {
                error = "مش قادر أحفظ ملف القياس: ${t.message}"
            }
        },
        onBack = onBack
    )
}

@Composable
fun BenchmarkContent(
    results: List<BenchResult>,
    running: Boolean,
    error: String,
    savedPath: String?,
    onRun: (ModelTier) -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("قياس الأداء على الجهاز", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onBack) { Text("رجوع") }
        }
        Text(
            "القياس بيحصل على الموبايل ده فعليًا: زمن تحميل النموذج، زمن أول كلمة، سرعة الكتابة، والذاكرة المستخدمة.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ModelTier.values().forEach { tier ->
            Button(
                onClick = { onRun(tier) },
                enabled = !running,
                modifier = Modifier.fillMaxWidth()
            ) { Text("اختبر ${tier.label}") }
        }

        if (running) Text("بيشتغل القياس... سيب التطبيق مفتوح.", style = MaterialTheme.typography.bodyMedium)
        if (error.isNotBlank()) Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)

        results.forEach { r ->
            Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${r.tier} · ${r.backend}", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                    Line("زمن تحميل النموذج", "${r.loadMs} مللي")
                    Line("زمن أول كلمة", if (r.firstChunkMs < 0) "مش متاح" else "${r.firstChunkMs} مللي")
                    Line("زمن الرد الكامل", "${r.totalMs} مللي")
                    Line("حروف", "${r.chars}")
                    Line("توكنز (من المحرك)", if (r.tokens < 0) "مش متاح" else "${r.tokens}")
                    Line("أول توكن (من المحرك)", if (r.runtimeFirstTokenMs < 0) "مش متاح" else "${r.runtimeFirstTokenMs} مللي")
                    Line("توكن/ثانية (فك التشفير)", if (r.tokensPerSecond < 0) "مش متاح" else "%.1f".format(r.tokensPerSecond))
                    Line("توكن/ثانية (prefill)", if (r.prefillTokensPerSecond < 0) "مش متاح" else "%.1f".format(r.prefillTokensPerSecond))
                    Line("حرف/ثانية", "%.1f".format(r.charsPerSecond))
                    Line("ذاكرة مستخدمة", "${r.peakMemoryMb} ميجا")
                    if (r.reply.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Text("رد المدرس:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(r.reply.take(400), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        if (results.isNotEmpty()) {
            Button(
                onClick = { onShare() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("احفظ النتيجة وابعتها ملف") }
            savedPath?.let { p ->
                Text("الملف: " + p, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = Turquoise)
    }
}
