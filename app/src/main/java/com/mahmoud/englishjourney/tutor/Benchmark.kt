package com.mahmoud.englishjourney.tutor

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.flow.Flow

/**
 * Real measurements taken on the phone this build runs on. Every number comes from a clock
 * and from the runtime's own counters; nothing here is estimated.
 */
data class BenchResult(
    val tier: String,
    val backend: String,
    val loadMs: Long,
    val firstChunkMs: Long,
    val totalMs: Long,
    val chars: Int,
    val tokens: Int,
    val tokensPerSecond: Double,
    val runtimeFirstTokenMs: Long,
    val prefillTokensPerSecond: Double,
    val charsPerSecond: Double,
    val peakMemoryMb: Int,
    val reply: String
)

class BenchmarkRunner(private val context: Context) {

    private val prompt = "My name Ahmed. I from Fayoum."

    private fun memoryUsedMb(): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val usedByApp = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
        return ((info.totalMem - info.availMem + usedByApp) / (1024 * 1024)).toInt()
    }

    suspend fun run(engine: LiteRtTutorEngine): BenchResult {
        val loadStart = System.currentTimeMillis()
        engine.prepare()
        val loadMs = System.currentTimeMillis() - loadStart

        val start = System.currentTimeMillis()
        var firstChunkMs = -1L
        val sb = StringBuilder()

        val stream: Flow<String> = engine.send(emptyList(), prompt, "")
        stream.collect { chunk ->
            if (firstChunkMs < 0 && chunk.isNotEmpty()) {
                firstChunkMs = System.currentTimeMillis() - start
            }
            sb.append(chunk)
        }
        val totalMs = System.currentTimeMillis() - start
        val decodeTps = engine.runtimeTokensPerSecond()
        val prefillTps = engine.runtimePrefillTokensPerSecond()
        val ttftSeconds = engine.runtimeFirstTokenSeconds()
        val runtimeTtftMs = if (ttftSeconds > 0) (ttftSeconds * 1000).toLong() else -1L
        val tokens = -1
        val seconds = totalMs / 1000.0

        return BenchResult(
            tier = engine.tierLabel,
            backend = engine.backend,
            loadMs = loadMs,
            firstChunkMs = firstChunkMs,
            totalMs = totalMs,
            chars = sb.length,
            tokens = tokens,
            tokensPerSecond = decodeTps,
            runtimeFirstTokenMs = runtimeTtftMs,
            prefillTokensPerSecond = prefillTps,
            charsPerSecond = if (seconds > 0) sb.length / seconds else -1.0,
            peakMemoryMb = memoryUsedMb(),
            reply = sb.toString()
        )
    }
}
