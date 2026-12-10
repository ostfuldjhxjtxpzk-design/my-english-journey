package com.mahmoud.englishjourney.asr

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.mahmoud.englishjourney.audio.MicRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.io.IOException
import java.util.zip.ZipInputStream

/**
 * Vosk (Apache-2.0) running entirely on the phone. The model ships inside the APK as one zip
 * asset and is unpacked into app storage on first use, the same way the tutor models are.
 *
 * If the zip is missing, or the native library will not load on this device, every method reports
 * that plainly instead of pretending a score.
 */
class VoskAsrEngine(private val context: Context) : AsrEngine {

    companion object {
        private const val ASSET_ZIP = "models/vosk-model-small-en-us-0.15.zip"
        private const val MODEL_DIR_NAME = "vosk-model-small-en-us-0.15"
    }

    private val root = File(context.filesDir, "asr")
    private val modelDir = File(root, MODEL_DIR_NAME)
    private val gson = Gson()
    private val mutex = Mutex()

    @Volatile private var model: Model? = null
    @Volatile private var lastError: String? = null

    override fun isBundled(): Boolean = try {
        context.assets.open(ASSET_ZIP).close()
        true
    } catch (e: IOException) {
        false
    }

    override suspend fun ensureReady(): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (model != null) return@withLock null
            if (!isBundled() && !modelDir.isDirectory) {
                lastError = "النسخة دي من التطبيق مش فيها نموذج سمع"
                return@withLock lastError
            }
            try {
                if (!modelDir.isDirectory) unpack()
                model = Model(modelDir.absolutePath)
                lastError = null
                null
            } catch (t: Throwable) {
                lastError = "نموذج السمع مشتغلش على الجهاز ده: ${t.message ?: t::class.java.simpleName}"
                lastError
            }
        }
    }

    override suspend fun recognize(pcm: ShortArray, grammarWords: List<String>): AsrResult =
        withContext(Dispatchers.IO) {
            val problem = ensureReady()
            if (problem != null) return@withContext AsrResult(emptyList(), "", problem)
            val loaded = model ?: return@withContext AsrResult(emptyList(), "", "نموذج السمع مش محمّل")
            var recognizer: Recognizer? = null
            try {
                val grammar = gson.toJson(grammarWords.distinct())
                recognizer = Recognizer(loaded, MicRecorder.SAMPLE_RATE.toFloat(), grammar)
                recognizer.setWords(true)
                recognizer.acceptWaveForm(pcm, pcm.size)
                val json = recognizer.finalResult
                parse(json)
            } catch (t: Throwable) {
                AsrResult(emptyList(), "", "التعرف على الكلام فشل: ${t.message ?: t::class.java.simpleName}")
            } finally {
                try { recognizer?.close() } catch (t: Throwable) { }
            }
        }

    override fun close() {
        try { model?.close() } catch (t: Throwable) { }
        model = null
    }

    private fun parse(json: String): AsrResult {
        val dto = try {
            gson.fromJson(json, VoskOut::class.java)
        } catch (e: JsonSyntaxException) {
            return AsrResult(emptyList(), "", "رد محرك السمع مش مفهوم")
        }
        val words = ArrayList<HeardWord>()
        dto?.result?.forEach { w ->
            val raw = w.word?.trim().orEmpty()
            if (raw.isEmpty()) return@forEach
            val conf = w.conf ?: 0f
            val pieces = PronunciationScorer.normalizeTokens(raw)
            if (pieces.isEmpty()) words.add(HeardWord(raw.lowercase(), conf))
            else pieces.forEach { words.add(HeardWord(it, conf)) }
        }
        val text = dto?.text?.trim().orEmpty()
        return AsrResult(words, if (text.isNotEmpty()) text else words.joinToString(" ") { it.word }, null)
    }

    private fun unpack() {
        root.mkdirs()
        val staging = File(root, "$MODEL_DIR_NAME.tmp")
        if (staging.exists()) staging.deleteRecursively()
        staging.mkdirs()
        context.assets.open(ASSET_ZIP).use { raw ->
            ZipInputStream(raw).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val target = File(staging, entry.name)
                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else {
                        target.parentFile?.mkdirs()
                        target.outputStream().use { out -> zip.copyTo(out) }
                    }
                    zip.closeEntry()
                }
            }
        }
        if (modelDir.exists()) modelDir.deleteRecursively()
        if (!staging.renameTo(modelDir)) {
            staging.copyRecursively(modelDir, overwrite = true)
            staging.deleteRecursively()
        }
    }

    private data class VoskOut(val text: String?, val result: List<VoskWord>?)
    private data class VoskWord(val word: String?, val conf: Float?)
}
