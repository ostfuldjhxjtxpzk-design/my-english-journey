package com.mahmoud.englishjourney.ui.settings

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.mahmoud.englishjourney.tutor.EngineStatus
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mahmoud.englishjourney.AppGraph
import com.mahmoud.englishjourney.models.ModelStore
import com.mahmoud.englishjourney.models.ModelTier
import com.mahmoud.englishjourney.models.TierSelector
import com.mahmoud.englishjourney.ui.theme.NavySurface
import com.mahmoud.englishjourney.ui.theme.Turquoise
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by graph.engine.status.collectAsState()
    var name by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    var storageText by remember { mutableStateOf("") }
    var showBench by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        name = graph.repo.profile().name
        val primary = ModelStore(context, ModelTier.PRIMARY)
        val fallback = ModelStore(context, ModelTier.FALLBACK)
        val bytes = primary.unpackedBytes() + fallback.unpackedBytes()
        storageText = if (bytes <= 0L) "النماذج لسه ما اتفكتش على الجهاز."
        else "مساحة النماذج على الجهاز: ${bytes / (1024 * 1024)} ميجا."
    }

    if (showBench) {
        BenchmarkScreen(graph = graph, onBack = { showBench = false })
        return
    }

    SettingsContent(
        status = status,
        tierLabel = graph.engine.tierLabel,
        backend = graph.engine.backend,
        tierReason = TierSelector.reason(context),
        storageText = storageText,
        initialName = name,
        onSaveName = { n -> scope.launch { graph.repo.setName(n); saved = true } },
        onClearChat = { scope.launch { graph.repo.clearChat() } },
        onOpenBench = { showBench = true },
        onBack = onBack
    )
}

@Composable
fun SettingsContent(
    status: EngineStatus,
    tierLabel: String,
    backend: String,
    tierReason: String,
    storageText: String,
    initialName: String,
    onSaveName: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenBench: () -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var saved by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("الإعدادات", style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = onBack) { Text("رجوع") }
        }

        Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اسمك", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; saved = false },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("اكتب اسمك") },
                    singleLine = true
                )
                Button(
                    onClick = { onSaveName(name.trim()); saved = true },
                    enabled = name.isNotBlank()
                ) { Text(if (saved) "اتحفظ" else "احفظ") }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("المدرس المحلي", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                Text("الحالة: ${status.detail.ifBlank { status.state.name }}", style = MaterialTheme.typography.bodyLarge)
                Text("النسخة اللي بتشتغل دلوقتي: $tierLabel", style = MaterialTheme.typography.bodyMedium)
                Text("المعالج المستخدم: ${backend.ifBlank { "لسه" }}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "سبب اختيار النموذج: $tierReason",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(storageText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "المدرس بيشتغل جوه الموبايل. مفيش أي اتصال بسيرفر في التطبيق.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = NavySurface), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("سجل المحادثات", style = MaterialTheme.typography.titleMedium, color = Turquoise)
                Text(
                    "السجل محفوظ على الجهاز بس. تقدر تمسحه في أي وقت.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onClearChat) { Text("امسح سجل المحادثات") }
                OutlinedButton(onClick = onOpenBench, modifier = Modifier.fillMaxWidth()) {
                    Text("قياس الأداء على الجهاز")
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}
