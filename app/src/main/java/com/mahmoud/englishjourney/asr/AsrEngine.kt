package com.mahmoud.englishjourney.asr

/**
 * Offline speech recognition behind an interface. The recognizer is always given the words it is
 * allowed to hear, so this is a closed-vocabulary check ("did the expected words come out?"),
 * not free transcription and not a cloud service.
 */
interface AsrEngine {
    /** True when this build actually carries a speech model. */
    fun isBundled(): Boolean

    /** Null when the recognizer is usable; otherwise the honest reason in Arabic. */
    suspend fun ensureReady(): String?

    suspend fun recognize(pcm: ShortArray, grammarWords: List<String>): AsrResult

    fun close()
}

data class AsrResult(
    val words: List<HeardWord>,
    val text: String,
    val error: String? = null
)
