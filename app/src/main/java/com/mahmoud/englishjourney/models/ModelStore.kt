package com.mahmoud.englishjourney.models

import android.content.Context
import java.io.File
import java.io.IOException

/**
 * Both models ship inside the APK as assets. Android exposes no file path for assets and the
 * inference runtime needs one, so on first launch each file is copied once into app storage.
 * No network is involved at any point.
 */
enum class ModelTier(val assetName: String, val label: String) {
    PRIMARY("Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm", "Qwen3-1.7B INT4"),
    FALLBACK("Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm", "Qwen3-0.6B INT4")
}

class ModelStore(private val context: Context, private val tier: ModelTier) {

    private val dir = File(context.filesDir, "models")
    val modelFile: File get() = File(dir, tier.assetName)

    fun isUnpacked(): Boolean = modelFile.isFile && modelFile.length() > 0

    /** Size of the bundled asset in bytes, or -1 when this build has no such model inside. */
    fun bundledSize(): Long {
        return try {
            context.assets.openFd("models/${tier.assetName}").use { it.length }
        } catch (e: IOException) {
            -1L
        }
    }

    fun isBundled(): Boolean = bundledSize() > 0

    /** Bytes already on disk, for honest progress when several models are unpacked. */
    fun unpackedBytes(): Long = if (isUnpacked()) modelFile.length() else 0L

    suspend fun unpack(onProgress: (Float) -> Unit) {
        if (isUnpacked()) return
        dir.mkdirs()
        val total = bundledSize()
        if (total <= 0L) throw IOException("no model bundled: ${tier.assetName}")
        val part = File(dir, "${tier.assetName}.part")
        part.delete()
        context.assets.open("models/${tier.assetName}").use { input ->
            part.outputStream().use { output ->
                val buf = ByteArray(1 shl 20)
                var copied = 0L
                var lastReport = 0L
                val step = (total / 200).coerceAtLeast(1L shl 20)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    copied += n
                    if (copied - lastReport >= step) {
                        lastReport = copied
                        onProgress((copied.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
                output.flush()
            }
        }
        if (!part.renameTo(modelFile)) {
            part.copyTo(modelFile, overwrite = true)
            part.delete()
        }
        onProgress(1f)
    }
}
