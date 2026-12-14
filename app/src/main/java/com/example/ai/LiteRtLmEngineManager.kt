package com.example.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.Executors

data class LiteRtEngineState(
    val loadedModelPath: String? = null,
    val loadedBackend: ComputeBackend? = null,
    val isLoading: Boolean = false,
    val isReady: Boolean = false,
    val isBusy: Boolean = false,
    val error: String? = null
)

class LiteRtLmEngineManager(private val appContext: Context) {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "KlubikLiteRtLm").apply { isDaemon = true }
    }
    private val dispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mutex = Mutex()

    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var activeConversationId: Long? = null
    private var activeSystemPrompt: String = ""

    private val _state = MutableStateFlow(LiteRtEngineState())
    val state: StateFlow<LiteRtEngineState> = _state.asStateFlow()

    fun loadModel(
        modelPath: String,
        backendChoice: ComputeBackend,
        systemPrompt: String,
        temperature: Float,
        topK: Int,
        topP: Float,
        conversationId: Long?
    ) {
        scope.launch {
            mutex.withLock {
                val file = File(modelPath)
                if (!file.exists() || file.length() <= 0L) {
                    releaseInternal()
                    _state.value = LiteRtEngineState(
                        error = "Selected model file is missing on device."
                    )
                    return@launch
                }

                val sameModel = engine?.engineConfig?.modelPath == modelPath &&
                    _state.value.loadedBackend == backendChoice &&
                    _state.value.isReady

                if (sameModel) {
                    if (activeConversationId != conversationId || activeSystemPrompt != systemPrompt) {
                        recreateConversationInternal(systemPrompt, temperature, topK, topP, conversationId)
                    }
                    return@launch
                }

                releaseInternal()
                _state.value = LiteRtEngineState(isLoading = true)

                var effectiveBackendChoice = backendChoice
                var backend = when (backendChoice) {
                    ComputeBackend.GPU -> Backend.GPU()
                    ComputeBackend.CPU -> Backend.CPU()
                }

                try {
                    val initialized = try {
                        val config = EngineConfig(
                            modelPath = modelPath,
                            backend = backend,
                            cacheDir = appContext.cacheDir.path
                        )
                        Engine(config).also { it.initialize() }
                    } catch (gpuError: Exception) {
                        if (backendChoice == ComputeBackend.GPU) {
                            effectiveBackendChoice = ComputeBackend.CPU
                            backend = Backend.CPU()
                            val fallbackConfig = EngineConfig(
                                modelPath = modelPath,
                                backend = backend,
                                cacheDir = appContext.cacheDir.path
                            )
                            Engine(fallbackConfig).also { it.initialize() }
                        } else {
                            throw gpuError
                        }
                    }
                    engine = initialized
                    recreateConversationInternal(systemPrompt, temperature, topK, topP, conversationId)
                    _state.value = LiteRtEngineState(
                        loadedModelPath = modelPath,
                        loadedBackend = effectiveBackendChoice,
                        isLoading = false,
                        isReady = true,
                        isBusy = false,
                        error = null
                    )
                } catch (e: Exception) {
                    releaseInternal()
                    _state.value = LiteRtEngineState(
                        isLoading = false,
                        isReady = false,
                        error = e.localizedMessage ?: "Failed to initialize local model"
                    )
                }
            }
        }
    }

    fun resetConversation(
        systemPrompt: String,
        temperature: Float,
        topK: Int,
        topP: Float,
        conversationId: Long?
    ) {
        scope.launch {
            mutex.withLock {
                if (engine != null && _state.value.isReady) {
                    while (_state.value.isBusy) {
                        conversation?.cancelProcess()
                        delay(100)
                    }
                    recreateConversationInternal(systemPrompt, temperature, topK, topP, conversationId)
                }
            }
        }
    }

    private fun recreateConversationInternal(
        systemPrompt: String,
        temperature: Float,
        topK: Int,
        topP: Float,
        conversationId: Long?
    ) {
        val currentEngine = engine ?: return
        runCatching { conversation?.close() }
        conversation = null
        activeConversationId = conversationId
        activeSystemPrompt = systemPrompt

        val samplerConfig = SamplerConfig(
            topK = topK.coerceIn(1, 64),
            topP = topP.coerceIn(0.1f, 1.0f).toDouble(),
            temperature = temperature.coerceIn(0.0f, 1.5f).toDouble()
        )
        conversation = currentEngine.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(systemPrompt),
                samplerConfig = samplerConfig
            )
        )
    }

    fun sendMessage(
        prompt: String,
        onChunk: (String) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            if (!_state.value.isReady || _state.value.isBusy) {
                onError("Local model is not ready yet.")
                return@launch
            }
            val currentConversation = conversation
            if (currentConversation == null) {
                onError("Conversation session is unavailable.")
                return@launch
            }

            _state.update { it.copy(isBusy = true, error = null) }
            try {
                currentConversation.sendMessageAsync(prompt).collect { chunk ->
                    val text = chunk.toString()
                    if (text.isNotEmpty()) {
                        onChunk(text)
                    }
                }
                onComplete()
            } catch (e: CancellationException) {
                onComplete()
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Local inference failed"
                _state.update { it.copy(error = msg) }
                onError(msg)
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    fun cancelGeneration() {
        scope.launch {
            runCatching { conversation?.cancelProcess() }
        }
    }

    fun unloadModel() {
        scope.launch {
            mutex.withLock {
                releaseInternal()
            }
        }
    }

    private suspend fun releaseInternal() {
        _state.update { it.copy(isReady = false, isLoading = false) }
        while (_state.value.isBusy) {
            runCatching { conversation?.cancelProcess() }
            delay(100)
        }
        runCatching { conversation?.close() }
        conversation = null
        activeConversationId = null
        runCatching { engine?.close() }
        engine = null
        _state.value = LiteRtEngineState()
    }

    fun shutdown() {
        scope.launch {
            mutex.withLock {
                releaseInternal()
            }
            executor.shutdown()
        }.invokeOnCompletion {
            scope.cancel()
        }
    }
}
