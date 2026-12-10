package com.mahmoud.englishjourney.tutor

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import com.mahmoud.englishjourney.data.ChatEntry
import com.mahmoud.englishjourney.models.ModelStore
import com.mahmoud.englishjourney.models.ModelTier
import com.mahmoud.englishjourney.models.TierSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * On-device tutor powered by LiteRT-LM. Everything runs on the phone; this class contains no
 * network call of any kind. GPU is tried first because it is far faster when the device's
 * OpenCL stack cooperates; CPU is the fallback. Which model is loaded (1.7B or 0.6B) is decided
 * by available memory and thermal state, not only by a setting.
 */
class LiteRtTutorEngine(private val context: Context) : TutorEngine {

    private val _status = MutableStateFlow(EngineStatus(EngineState.NOT_BUNDLED))
    override val status: StateFlow<EngineStatus> = _status.asStateFlow()

    private val loadMutex = Mutex()
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var activeTier: ModelTier? = null
    private var backendName: String = ""

    private val sampler = SamplerConfig(topK = 20, topP = 0.9, temperature = 0.6)

    override suspend fun prepare() = prepare(null)

    /** Same as prepare(), but forces a specific model file so both tiers can be measured. */
    suspend fun prepare(forced: ModelTier?) {
        loadMutex.withLock {
            val tier = forced ?: TierSelector.choose(context)
            if (conversation != null && activeTier == tier) return
            if (conversation != null && activeTier != tier) closeQuietly()

            val store = ModelStore(context, tier)
            if (!store.isBundled() && !store.isUnpacked()) {
                _status.value = EngineStatus(
                    EngineState.NOT_BUNDLED,
                    detail = "ملف النموذج مش موجود جوه النسخة دي من التطبيق."
                )
                return
            }
            try {
                if (!store.isUnpacked()) {
                    _status.value = EngineStatus(
                        EngineState.UNPACKING, 0f, "بنفك نموذج ${tier.label} من التطبيق..."
                    )
                    store.unpack { p ->
                        _status.value = EngineStatus(
                            EngineState.UNPACKING, p, "بنفك نموذج ${tier.label} من التطبيق..."
                        )
                    }
                }
                _status.value = EngineStatus(EngineState.LOADING, 0f, "بنحمّل ${tier.label} على الجهاز...")
                val loaded = loadEngine(store)
                engine = loaded.first
                conversation = loaded.second
                backendName = loaded.third
                activeTier = tier
                _status.value = EngineStatus(
                    EngineState.READY, 1f, "شغال محليًا: ${tier.label} · ${loaded.third}", loaded.third
                )
            } catch (t: Throwable) {
                closeQuietly()
                _status.value = EngineStatus(
                    EngineState.ERROR,
                    detail = "النموذج مشتغلش على الجهاز ده: ${t.message ?: t::class.java.simpleName}"
                )
            }
        }
    }

    private suspend fun loadEngine(store: ModelStore): Triple<Engine, Conversation, String> =
        withContext(Dispatchers.IO) {
            val path = store.modelFile.absolutePath
            val cacheDir = context.cacheDir.absolutePath
            var gpuError: Throwable? = null
            try {
                val e = Engine(EngineConfig(modelPath = path, backend = Backend.GPU(), cacheDir = cacheDir))
                e.initialize()
                val c = e.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(TutorPrompts.systemInstruction("", 1, 1)),
                        samplerConfig = sampler,
                        thinkingConfig = ThinkingConfig(enableThinking = false, thinkingTokenBudget = 0),
                        maxOutputToken = 320
                    )
                )
                return@withContext Triple(e, c, "GPU")
            } catch (t: Throwable) {
                gpuError = t
            }
            try {
                val e = Engine(EngineConfig(modelPath = path, backend = Backend.CPU(), cacheDir = cacheDir))
                e.initialize()
                val c = e.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(TutorPrompts.systemInstruction("", 1, 1)),
                        samplerConfig = sampler,
                        thinkingConfig = ThinkingConfig(enableThinking = false, thinkingTokenBudget = 0),
                        maxOutputToken = 320
                    )
                )
                Triple(e, c, "CPU")
            } catch (t: Throwable) {
                throw IllegalStateException("GPU: ${gpuError?.message}; CPU: ${t.message}", t)
            }
        }

    /** A new session starts a fresh conversation because the persona depends on today's lesson. */
    fun startSession(systemInstruction: String) {
        val e = engine ?: return
        try { conversation?.close() } catch (t: Throwable) { }
        conversation = e.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(systemInstruction),
                samplerConfig = sampler,
                thinkingConfig = ThinkingConfig(enableThinking = false, thinkingTokenBudget = 0),
                maxOutputToken = 320
            )
        )
    }

    override fun send(history: List<ChatEntry>, userText: String, learnerContext: String): Flow<String> = flow {
        val conv = conversation ?: error("engine not ready")
        val before = _status.value
        _status.value = before.copy(state = EngineState.GENERATING, detail = "بيكتب...")
        try {
            val payload = if (learnerContext.isBlank()) userText else "$learnerContext\n\nرسالة المتعلم: $userText"
            conv.sendMessageAsync(payload).collect { msg ->
                val text = msg.contents.contents
                    .filterIsInstance<Content.Text>()
                    .joinToString("") { it.text }
                if (text.isNotEmpty()) emit(text)
            }
        } finally {
            _status.value = before.copy(state = EngineState.READY, detail = "شغال محليًا: ${activeTier?.label ?: ""} · $backendName")
        }
    }.flowOn(Dispatchers.Default)

    override fun cancel() {
        try { conversation?.cancelProcess() } catch (t: Throwable) { }
    }

    /**
     * The runtime exposes its own token counters through reflection only (they are hidden from
     * Kotlin metadata in 0.19.1), so they are read defensively and reported as unavailable
     * when the runtime does not hand them over.
     */
    fun runtimeTokensPerSecond(): Double = readBenchmarkDouble("lastDecodeTokensPerSecond")
    fun runtimePrefillTokensPerSecond(): Double = readBenchmarkDouble("lastPrefillTokensPerSecond")
    fun runtimeFirstTokenSeconds(): Double = readBenchmarkDouble("timeToFirstTokenInSecond")

    private fun readBenchmarkDouble(getter: String): Double = try {
        val conv = conversation ?: return -1.0
        val info = conv.javaClass.getMethod("getBenchmarkInfo").invoke(conv) ?: return -1.0
        val method = info.javaClass.getMethod("get" + getter.replaceFirstChar { it.uppercase() })
        (method.invoke(info) as? Double) ?: -1.0
    } catch (t: Throwable) {
        -1.0
    }

    val tierLabel: String get() = activeTier?.label ?: "—"
    val backend: String get() = backendName

    override fun close() {
        closeQuietly()
        _status.value = EngineStatus(EngineState.NOT_BUNDLED)
    }

    private fun closeQuietly() {
        try { conversation?.close() } catch (t: Throwable) { }
        try { engine?.close() } catch (t: Throwable) { }
        conversation = null
        engine = null
        activeTier = null
    }
}
