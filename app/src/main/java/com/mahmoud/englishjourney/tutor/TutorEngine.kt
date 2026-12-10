package com.mahmoud.englishjourney.tutor

import com.mahmoud.englishjourney.data.ChatEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class EngineState {
    /** No model file inside this build (e.g. a build made without downloading the weights). */
    NOT_BUNDLED,
    /** Copying the model out of the APK into app storage, first run only. */
    UNPACKING,
    LOADING,
    READY,
    GENERATING,
    ERROR
}

data class EngineStatus(
    val state: EngineState,
    val progress: Float = 0f,
    val detail: String = "",
    val backend: String = ""
) {
    val isBusy: Boolean get() = state == EngineState.LOADING || state == EngineState.UNPACKING
}

/**
 * The tutor's brain, behind an interface on purpose: the UI never touches the inference
 * runtime, and the engine can be swapped without rewriting screens.
 */
interface TutorEngine {
    val status: StateFlow<EngineStatus>

    /** Makes the engine ready: unpacks the bundled model if needed, then loads it. Safe to call twice. */
    suspend fun prepare()

    /** Streams the tutor's reply to one learner message. Cancelling the collector stops generation. */
    fun send(history: List<ChatEntry>, userText: String, learnerContext: String): Flow<String>

    /** Stops generation that is already running. Safe to call when nothing is generating. */
    fun cancel()

    fun close()
}
