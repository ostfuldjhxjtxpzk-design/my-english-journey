package com.mahmoud.englishjourney.tutor

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Writes the on-device measurements to a real file so the numbers can come back off the phone
 * instead of being read aloud off a screen. Every value is what this device produced in this run;
 * a field the runtime did not hand over is written as null, never as a made-up number.
 */
object BenchReport {

    fun write(context: Context, results: List<BenchResult>): File {
        val dir = File(context.filesDir, "bench")
        dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val json = buildJson(context, results, stamp)
        val file = File(dir, "mei-benchmark-$stamp.json")
        file.writeText(json)
        File(dir, "latest.json").writeText(json)
        return file
    }

    private fun buildJson(context: Context, results: List<BenchResult>, stamp: String): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)

        val root = JsonObject()
        root.addProperty("app", "MY ENGLISH JOURNEY")
        root.addProperty("appVersion", com.mahmoud.englishjourney.BuildConfig.VERSION_NAME)
        root.addProperty("runId", stamp)
        root.addProperty("note", "All timings measured on this phone during this run. -1 or null means the runtime did not report that value.")

        val device = JsonObject()
        device.addProperty("manufacturer", Build.MANUFACTURER)
        device.addProperty("model", Build.MODEL)
        device.addProperty("device", Build.DEVICE)
        device.addProperty("androidSdk", Build.VERSION.SDK_INT)
        device.addProperty("androidRelease", Build.VERSION.RELEASE)
        device.add("abis", JsonArray().apply { Build.SUPPORTED_ABIS.forEach { add(it) } })
        device.addProperty("totalRamMb", (info.totalMem / (1024 * 1024)).toInt())
        device.addProperty("lowRamDevice", am.isLowRamDevice)
        device.addProperty("appHeapMaxMb", (Runtime.getRuntime().maxMemory() / (1024 * 1024)).toInt())
        root.add("device", device)

        val arr = JsonArray()
        results.forEach { r ->
            val o = JsonObject()
            o.addProperty("tier", r.tier)
            o.addProperty("backend", r.backend)
            o.addProperty("modelLoadMs", r.loadMs)
            o.addProperty("firstWordMs", r.firstChunkMs)
            o.addProperty("fullReplyMs", r.totalMs)
            o.addProperty("chars", r.chars)
            o.addProperty("tokensFromRuntime", r.tokens)
            o.addProperty("firstTokenMsFromRuntime", r.runtimeFirstTokenMs)
            o.addProperty("decodeTokensPerSecond", r.tokensPerSecond)
            o.addProperty("prefillTokensPerSecond", r.prefillTokensPerSecond)
            o.addProperty("charsPerSecond", r.charsPerSecond)
            o.addProperty("processUsedMb", r.peakMemoryMb)
            o.addProperty("replySample", r.reply.take(2000))
            arr.add(o)
        }
        root.add("runs", arr)

        return GsonBuilder().setPrettyPrinting().create().toJson(root)
    }
}
