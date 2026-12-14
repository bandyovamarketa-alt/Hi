package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiEngineType
import com.example.ai.ComputeBackend
import com.example.ai.CuratedModelItem
import com.example.ai.DeviceReadiness
import com.example.ai.GeminiNanoEngine
import com.example.ai.GeminiNanoStatus
import com.example.ai.KlubikCatalog
import com.example.ai.KlubikPersona
import com.example.ai.LiteRtEngineState
import com.example.ai.LiteRtLmEngineManager
import com.example.ai.LocalModelFile
import com.example.ai.ModelStorageManager
import com.example.ai.ModelTransferState
import com.example.data.local.ChatRepository
import com.example.data.local.ConversationEntity
import com.example.data.local.KlubikDatabase
import com.example.data.local.KlubikSettings
import com.example.data.local.MessageEntity
import com.example.data.local.UserPreferencesRepository
import com.example.voice.VoiceAssistantHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class KlubikScreen {
    CHAT,
    MODELS_AND_SETTINGS,
    SETUP_WIZARD
}

data class KlubikUiState(
    val currentScreen: KlubikScreen = KlubikScreen.CHAT,
    val wizardStep: Int = 0,
    val activeConversationId: Long? = null,
    val inputText: String = "",
    val attachedImageBitmap: Bitmap? = null,
    val geminiNanoStatus: GeminiNanoStatus = GeminiNanoStatus.Checking,
    val localModels: List<LocalModelFile> = emptyList(),
    val deviceReadiness: DeviceReadiness = DeviceReadiness(),
    val transferState: ModelTransferState = ModelTransferState.Idle,
    val activeTransferModelId: String? = null,
    val isGenerating: Boolean = false,
    val streamingMessageId: Long? = null,
    val streamingText: String = "",
    val statusNotice: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class KlubikViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = KlubikDatabase.getInstance(appContext)
    private val chatRepository = ChatRepository(database.chatDao())
    private val prefsRepository = UserPreferencesRepository(appContext)
    private val geminiNanoEngine = GeminiNanoEngine()
    private val liteRtManager = LiteRtLmEngineManager(appContext)
    private val modelStorage = ModelStorageManager(appContext)
    private val voiceHelper = VoiceAssistantHelper(appContext)

    private val _uiState = MutableStateFlow(KlubikUiState())
    val uiState: StateFlow<KlubikUiState> = _uiState.asStateFlow()

    val settings: StateFlow<KlubikSettings> = prefsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, KlubikSettings())

    val conversations: StateFlow<List<ConversationEntity>> = chatRepository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val activeConvIdFlow = MutableStateFlow<Long?>(null)

    val messages: StateFlow<List<MessageEntity>> = activeConvIdFlow
        .flatMapLatest { convId ->
            if (convId == null) flowOf(emptyList()) else chatRepository.observeMessages(convId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liteRtState: StateFlow<LiteRtEngineState> = liteRtManager.state
    val speakingMessageId: StateFlow<Long?> = voiceHelper.speakingMessageId
    val isListening: StateFlow<Boolean> = voiceHelper.isListening
    val voiceError: StateFlow<String?> = voiceHelper.voiceError

    private var generationJob: Job? = null
    private var transferJob: Job? = null

    init {
        refreshLocalModelsAndEngines()
    }

    fun refreshLocalModelsAndEngines() {
        viewModelScope.launch {
            val (models, readiness) = withContext(Dispatchers.IO) {
                modelStorage.listLocalModels() to modelStorage.readDeviceReadiness()
            }
            _uiState.update {
                it.copy(
                    localModels = models,
                    deviceReadiness = readiness,
                    geminiNanoStatus = GeminiNanoStatus.Checking
                )
            }

            val nanoStatus = geminiNanoEngine.checkStatus()
            _uiState.update { it.copy(geminiNanoStatus = nanoStatus) }

            val currentSettings = prefsRepository.settingsFlow.first()
            val savedModelStillExists = currentSettings.activeModelPath.isNotEmpty() &&
                models.any { it.absolutePath == currentSettings.activeModelPath }

            if (currentSettings.engineType == AiEngineType.GEMINI_NANO &&
                nanoStatus !is GeminiNanoStatus.Available &&
                models.isNotEmpty()
            ) {
                val targetPath = if (savedModelStillExists) {
                    currentSettings.activeModelPath
                } else {
                    models.first().absolutePath
                }
                prefsRepository.setEngineType(AiEngineType.LITERT_LM)
                prefsRepository.setActiveModelPath(targetPath)
                loadLiteRtModel(targetPath, currentSettings)
            } else if (currentSettings.engineType == AiEngineType.LITERT_LM && savedModelStillExists) {
                loadLiteRtModel(currentSettings.activeModelPath, currentSettings)
            } else if (currentSettings.engineType == AiEngineType.LITERT_LM && models.isNotEmpty() && !savedModelStillExists) {
                val fallback = models.first().absolutePath
                prefsRepository.setActiveModelPath(fallback)
                loadLiteRtModel(fallback, currentSettings)
            }

            if (!currentSettings.hasCompletedSetupWizard &&
                nanoStatus !is GeminiNanoStatus.Available &&
                models.isEmpty() &&
                _uiState.value.currentScreen == KlubikScreen.CHAT
            ) {
                _uiState.update { it.copy(currentScreen = KlubikScreen.SETUP_WIZARD, wizardStep = 0) }
            }
        }
    }

    fun openScreen(screen: KlubikScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun launchSetupWizard() {
        _uiState.update { it.copy(currentScreen = KlubikScreen.SETUP_WIZARD, wizardStep = 0) }
    }

    fun setWizardStep(step: Int) {
        _uiState.update { it.copy(wizardStep = step.coerceIn(0, 3)) }
    }

    fun completeSetupWizard() {
        viewModelScope.launch {
            prefsRepository.setSetupWizardCompleted(true)
            _uiState.update { it.copy(currentScreen = KlubikScreen.CHAT, wizardStep = 0) }
        }
    }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(statusNotice = null) }
        voiceHelper.clearVoiceError()
    }

    fun selectConversation(conversationId: Long) {
        if (_uiState.value.isGenerating) stopGeneration()
        voiceHelper.stopSpeaking()
        activeConvIdFlow.value = conversationId
        _uiState.update {
            it.copy(
                activeConversationId = conversationId,
                currentScreen = KlubikScreen.CHAT
            )
        }
        val currentSettings = settings.value
        if (currentSettings.engineType == AiEngineType.LITERT_LM && liteRtState.value.isReady) {
            liteRtManager.resetConversation(
                systemPrompt = effectiveSystemPrompt(currentSettings),
                temperature = currentSettings.temperature,
                topK = currentSettings.topK,
                topP = currentSettings.topP,
                conversationId = conversationId
            )
        }
    }

    fun startNewChat() {
        if (_uiState.value.isGenerating) stopGeneration()
        voiceHelper.stopSpeaking()
        activeConvIdFlow.value = null
        _uiState.update {
            it.copy(
                activeConversationId = null,
                attachedImageBitmap = null,
                currentScreen = KlubikScreen.CHAT
            )
        }
        val currentSettings = settings.value
        if (currentSettings.engineType == AiEngineType.LITERT_LM && liteRtState.value.isReady) {
            liteRtManager.resetConversation(
                systemPrompt = effectiveSystemPrompt(currentSettings),
                temperature = currentSettings.temperature,
                topK = currentSettings.topK,
                topP = currentSettings.topP,
                conversationId = null
            )
        }
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            if (_uiState.value.activeConversationId == conversationId) {
                startNewChat()
            }
            chatRepository.deleteConversation(conversationId)
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            startNewChat()
            chatRepository.clearAllConversations()
            _uiState.update { it.copy(statusNotice = "All local conversations cleared.") }
        }
    }

    fun attachImageUri(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val bitmap = runCatching {
                val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(appContext.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val maxDim = 1024
                        val w = info.size.width
                        val h = info.size.height
                        if (w > maxDim || h > maxDim) {
                            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
                            decoder.setTargetSize(
                                (w * scale).toInt().coerceAtLeast(1),
                                (h * scale).toInt().coerceAtLeast(1)
                            )
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(appContext.contentResolver, uri)
                }
                raw
            }.getOrNull()

            if (bitmap != null) {
                _uiState.update { it.copy(attachedImageBitmap = bitmap) }
            } else {
                _uiState.update { it.copy(statusNotice = "Could not load selected image.") }
            }
        }
    }

    fun removeAttachedImage() {
        _uiState.update { it.copy(attachedImageBitmap = null) }
    }

    fun applyQuickPrompt(prompt: String) {
        _uiState.update { it.copy(inputText = prompt) }
    }

    fun selectPersona(persona: KlubikPersona) {
        viewModelScope.launch {
            prefsRepository.setSelectedPersona(persona.id)
            val currentSettings = settings.value.copy(selectedPersonaId = persona.id)
            if (currentSettings.engineType == AiEngineType.LITERT_LM && liteRtState.value.isReady) {
                liteRtManager.resetConversation(
                    systemPrompt = effectiveSystemPrompt(currentSettings),
                    temperature = currentSettings.temperature,
                    topK = currentSettings.topK,
                    topP = currentSettings.topP,
                    conversationId = _uiState.value.activeConversationId
                )
            }
        }
    }

    fun saveCustomSystemPrompt(prompt: String) {
        viewModelScope.launch {
            prefsRepository.setCustomSystemPrompt(prompt)
            val updated = settings.value.copy(customSystemPrompt = prompt)
            if (updated.engineType == AiEngineType.LITERT_LM && liteRtState.value.isReady) {
                liteRtManager.resetConversation(
                    systemPrompt = effectiveSystemPrompt(updated),
                    temperature = updated.temperature,
                    topK = updated.topK,
                    topP = updated.topP,
                    conversationId = _uiState.value.activeConversationId
                )
            }
            _uiState.update { it.copy(statusNotice = "Instructions saved locally.") }
        }
    }

    fun updateSampling(temperature: Float, topK: Int, topP: Float) {
        viewModelScope.launch {
            prefsRepository.setSampling(temperature, topK, topP)
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAutoSpeakReplies(enabled)
        }
    }

    fun selectEngineType(engineType: AiEngineType) {
        viewModelScope.launch {
            prefsRepository.setEngineType(engineType)
            val current = settings.value.copy(engineType = engineType)
            if (engineType == AiEngineType.LITERT_LM) {
                val path = current.activeModelPath.takeIf { it.isNotEmpty() && File(it).exists() }
                    ?: _uiState.value.localModels.firstOrNull()?.absolutePath
                if (path != null) {
                    prefsRepository.setActiveModelPath(path)
                    loadLiteRtModel(path, current)
                }
            }
        }
    }

    fun selectComputeBackend(backend: ComputeBackend) {
        viewModelScope.launch {
            prefsRepository.setComputeBackend(backend)
            val current = settings.value.copy(computeBackend = backend)
            if (current.engineType == AiEngineType.LITERT_LM && current.activeModelPath.isNotEmpty()) {
                loadLiteRtModel(current.activeModelPath, current)
            }
        }
    }

    fun activateLocalModel(model: LocalModelFile) {
        viewModelScope.launch {
            prefsRepository.setEngineType(AiEngineType.LITERT_LM)
            prefsRepository.setActiveModelPath(model.absolutePath)
            val current = settings.value.copy(
                engineType = AiEngineType.LITERT_LM,
                activeModelPath = model.absolutePath
            )
            loadLiteRtModel(model.absolutePath, current)
        }
    }

    private fun loadLiteRtModel(modelPath: String, currentSettings: KlubikSettings) {
        liteRtManager.loadModel(
            modelPath = modelPath,
            backendChoice = currentSettings.computeBackend,
            systemPrompt = effectiveSystemPrompt(currentSettings),
            temperature = currentSettings.temperature,
            topK = currentSettings.topK,
            topP = currentSettings.topP,
            conversationId = _uiState.value.activeConversationId
        )
    }

    fun downloadGeminiNano() {
        viewModelScope.launch {
            geminiNanoEngine.downloadModel().collect { status ->
                _uiState.update { it.copy(geminiNanoStatus = status) }
            }
        }
    }

    fun refreshGeminiNanoStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(geminiNanoStatus = GeminiNanoStatus.Checking) }
            val status = geminiNanoEngine.checkStatus()
            _uiState.update { it.copy(geminiNanoStatus = status) }
        }
    }

    fun importLocalModel(uri: Uri) {
        transferJob?.cancel()
        transferJob = viewModelScope.launch {
            modelStorage.importFromUri(uri).collect { progress ->
                _uiState.update { it.copy(transferState = progress, activeTransferModelId = "import") }
                if (progress is ModelTransferState.Completed) {
                    val (refreshed, readiness) = withContext(Dispatchers.IO) {
                        modelStorage.listLocalModels() to modelStorage.readDeviceReadiness()
                    }
                    _uiState.update {
                        it.copy(
                            localModels = refreshed,
                            deviceReadiness = readiness,
                            statusNotice = "Imported ${progress.model.fileName} for offline use.",
                            activeTransferModelId = null
                        )
                    }
                    activateLocalModel(progress.model)
                } else if (progress is ModelTransferState.Failed) {
                    _uiState.update {
                        it.copy(
                            statusNotice = progress.message,
                            activeTransferModelId = null
                        )
                    }
                }
            }
        }
    }

    fun downloadCuratedModel(item: CuratedModelItem) {
        transferJob?.cancel()
        transferJob = viewModelScope.launch {
            modelStorage.downloadCuratedModel(item).collect { progress ->
                _uiState.update { it.copy(transferState = progress, activeTransferModelId = item.id) }
                if (progress is ModelTransferState.Completed) {
                    val (refreshed, readiness) = withContext(Dispatchers.IO) {
                        modelStorage.listLocalModels() to modelStorage.readDeviceReadiness()
                    }
                    _uiState.update {
                        it.copy(
                            localModels = refreshed,
                            deviceReadiness = readiness,
                            statusNotice = "${item.name} is ready offline.",
                            activeTransferModelId = null
                        )
                    }
                    activateLocalModel(progress.model)
                } else if (progress is ModelTransferState.Failed) {
                    _uiState.update {
                        it.copy(
                            statusNotice = progress.message,
                            activeTransferModelId = null
                        )
                    }
                }
            }
        }
    }

    fun cancelTransfer() {
        transferJob?.cancel()
        transferJob = null
        _uiState.update { it.copy(transferState = ModelTransferState.Idle, activeTransferModelId = null) }
    }

    fun deleteLocalModel(model: LocalModelFile) {
        viewModelScope.launch {
            if (liteRtState.value.loadedModelPath == model.absolutePath) {
                liteRtManager.unloadModel()
            }
            val deleted = withContext(Dispatchers.IO) { modelStorage.deleteModel(model.absolutePath) }
            val (refreshed, readiness) = withContext(Dispatchers.IO) {
                modelStorage.listLocalModels() to modelStorage.readDeviceReadiness()
            }
            if (settings.value.activeModelPath == model.absolutePath) {
                prefsRepository.setActiveModelPath(refreshed.firstOrNull()?.absolutePath ?: "")
            }
            _uiState.update {
                it.copy(
                    localModels = refreshed,
                    deviceReadiness = readiness,
                    statusNotice = if (deleted) "Removed ${model.fileName}" else "Could not remove file"
                )
            }
        }
    }

    fun sendMessage(overridePrompt: String? = null) {
        val rawPrompt = (overridePrompt ?: _uiState.value.inputText).trim()
        val imageBitmap = _uiState.value.attachedImageBitmap
        if (rawPrompt.isEmpty() && imageBitmap == null) return
        if (_uiState.value.isGenerating) return

        val promptText = if (rawPrompt.isEmpty() && imageBitmap != null) {
            "Describe this image and highlight key details."
        } else {
            rawPrompt
        }

        val currentSettings = settings.value
        val engineReady = isEngineReady(currentSettings)
        if (!engineReady) {
            _uiState.update {
                it.copy(
                    statusNotice = "Activate Gemini Nano or load a local .litertlm model first.",
                    currentScreen = KlubikScreen.MODELS_AND_SETTINGS
                )
            }
            return
        }

        if (currentSettings.engineType == AiEngineType.LITERT_LM && imageBitmap != null) {
            _uiState.update {
                it.copy(statusNotice = "Image attachments require Gemini Nano; sending text to local model.")
            }
        }

        if (overridePrompt == null) {
            _uiState.update { it.copy(inputText = "", attachedImageBitmap = null) }
        }

        generationJob = viewModelScope.launch {
            val convId = _uiState.value.activeConversationId ?: run {
                val title = promptText.replace("\n", " ").take(42).let {
                    if (promptText.length > 42) "$it…" else it
                }
                val created = chatRepository.createConversation(title, currentSettings.selectedPersonaId)
                activeConvIdFlow.value = created
                _uiState.update { it.copy(activeConversationId = created) }
                created
            }

            val priorHistory = chatRepository.getMessagesSnapshot(convId)
            val modelLabel = activeModelLabel(currentSettings)

            chatRepository.addMessage(
                conversationId = convId,
                role = "user",
                content = promptText,
                hasImageAttachment = imageBitmap != null && currentSettings.engineType == AiEngineType.GEMINI_NANO
            )

            val assistantMsgId = chatRepository.addMessage(
                conversationId = convId,
                role = "assistant",
                content = "",
                modelLabel = modelLabel
            )

            _uiState.update {
                it.copy(
                    isGenerating = true,
                    streamingMessageId = assistantMsgId,
                    streamingText = ""
                )
            }

            val systemPrompt = effectiveSystemPrompt(currentSettings)

            if (currentSettings.engineType == AiEngineType.GEMINI_NANO) {
                var accumulated = ""
                try {
                    geminiNanoEngine.generateStream(
                        recentHistory = priorHistory,
                        userPrompt = promptText,
                        imageBitmap = imageBitmap,
                        systemInstructionText = systemPrompt,
                        temperature = currentSettings.temperature,
                        topK = currentSettings.topK
                    ).collect { chunk ->
                        accumulated += chunk
                        _uiState.update { it.copy(streamingText = accumulated) }
                    }
                    val finalContent = accumulated.ifBlank { "I couldn't generate a response for that prompt." }
                    chatRepository.updateMessage(assistantMsgId, finalContent, modelLabel)
                    finalizeGeneration(assistantMsgId, finalContent, currentSettings.autoSpeakReplies)
                } catch (e: Exception) {
                    val partialOrError = accumulated.ifBlank {
                        "Local inference stopped: ${e.localizedMessage ?: "Unknown error"}"
                    }
                    chatRepository.updateMessage(assistantMsgId, partialOrError, modelLabel)
                    finalizeGeneration(assistantMsgId, partialOrError, false)
                }
            } else {
                val accumulatedBuilder = StringBuilder()
                liteRtManager.sendMessage(
                    prompt = promptText,
                    onChunk = { chunk ->
                        accumulatedBuilder.append(chunk)
                        _uiState.update { it.copy(streamingText = accumulatedBuilder.toString()) }
                    },
                    onComplete = {
                        viewModelScope.launch {
                            val finalContent = accumulatedBuilder.toString()
                                .ifBlank { "Generation stopped." }
                            chatRepository.updateMessage(assistantMsgId, finalContent, modelLabel)
                            finalizeGeneration(assistantMsgId, finalContent, currentSettings.autoSpeakReplies)
                        }
                    },
                    onError = { errorMsg ->
                        viewModelScope.launch {
                            val finalContent = accumulatedBuilder.toString()
                                .ifBlank { "Local model error: $errorMsg" }
                            chatRepository.updateMessage(assistantMsgId, finalContent, modelLabel)
                            finalizeGeneration(assistantMsgId, finalContent, false)
                        }
                    }
                )
            }
        }
    }

    private fun finalizeGeneration(messageId: Long, finalText: String, autoSpeak: Boolean) {
        _uiState.update {
            it.copy(
                isGenerating = false,
                streamingMessageId = null,
                streamingText = ""
            )
        }
        if (autoSpeak && finalText.isNotBlank()) {
            voiceHelper.speak(messageId, finalText)
        }
    }

    fun stopGeneration() {
        if (settings.value.engineType == AiEngineType.LITERT_LM) {
            liteRtManager.cancelGeneration()
        } else {
            generationJob?.cancel()
            val msgId = _uiState.value.streamingMessageId
            val partial = _uiState.value.streamingText
            if (msgId != null && partial.isNotBlank()) {
                viewModelScope.launch {
                    chatRepository.updateMessage(msgId, partial, activeModelLabel(settings.value))
                }
            }
            _uiState.update {
                it.copy(isGenerating = false, streamingMessageId = null, streamingText = "")
            }
        }
    }

    fun regenerateLastAssistantMessage(assistantMessage: MessageEntity) {
        if (_uiState.value.isGenerating) return
        val currentMessages = messages.value
        val idx = currentMessages.indexOfFirst { it.id == assistantMessage.id }
        if (idx <= 0) return
        val precedingUser = currentMessages.subList(0, idx).lastOrNull { it.role == "user" } ?: return

        viewModelScope.launch {
            chatRepository.deleteMessage(assistantMessage.id)
            chatRepository.deleteMessage(precedingUser.id)
            sendMessage(overridePrompt = precedingUser.content)
        }
    }

    fun toggleSpeakMessage(messageId: Long, text: String) {
        if (speakingMessageId.value == messageId) {
            voiceHelper.stopSpeaking()
        } else {
            voiceHelper.speak(messageId, text)
        }
    }

    fun toggleVoiceInput() {
        if (isListening.value) {
            voiceHelper.stopListening()
        } else {
            val baseText = _uiState.value.inputText.trim()
            voiceHelper.startListening(
                onPartial = { partial ->
                    val combined = if (baseText.isEmpty()) partial else "$baseText $partial"
                    _uiState.update { it.copy(inputText = combined) }
                },
                onFinal = { finalSpoken ->
                    val combined = if (baseText.isEmpty()) finalSpoken else "$baseText $finalSpoken"
                    _uiState.update { it.copy(inputText = combined) }
                }
            )
        }
    }

    fun isEngineReady(currentSettings: KlubikSettings = settings.value): Boolean {
        return when (currentSettings.engineType) {
            AiEngineType.GEMINI_NANO -> _uiState.value.geminiNanoStatus is GeminiNanoStatus.Available
            AiEngineType.LITERT_LM -> liteRtState.value.isReady
        }
    }

    fun activeModelLabel(currentSettings: KlubikSettings = settings.value): String {
        return when (currentSettings.engineType) {
            AiEngineType.GEMINI_NANO -> "Gemini Nano"
            AiEngineType.LITERT_LM -> {
                val fileName = File(currentSettings.activeModelPath).nameWithoutExtension
                val backend = if (currentSettings.computeBackend == ComputeBackend.GPU) "GPU" else "CPU"
                if (fileName.isNotEmpty()) "$fileName • $backend" else "LiteRT-LM"
            }
        }
    }

    fun effectiveSystemPrompt(currentSettings: KlubikSettings): String {
        val custom = currentSettings.customSystemPrompt.trim()
        if (custom.isNotEmpty()) return custom
        return KlubikCatalog.personas
            .firstOrNull { it.id == currentSettings.selectedPersonaId }
            ?.systemInstruction
            ?: KlubikCatalog.personas.first().systemInstruction
    }

    override fun onCleared() {
        super.onCleared()
        geminiNanoEngine.close()
        liteRtManager.shutdown()
        voiceHelper.shutdown()
    }
}
