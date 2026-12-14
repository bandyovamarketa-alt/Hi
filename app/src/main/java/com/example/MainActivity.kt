package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.KlubikScreen
import com.example.ui.KlubikViewModel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ModelsAndSettingsScreen
import com.example.ui.screens.OfflineSetupWizardScreen
import com.example.ui.theme.KlubikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KlubikTheme {
                val viewModel: KlubikViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val conversations by viewModel.conversations.collectAsStateWithLifecycle()
                val messages by viewModel.messages.collectAsStateWithLifecycle()
                val liteRtState by viewModel.liteRtState.collectAsStateWithLifecycle()
                val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
                val isListening by viewModel.isListening.collectAsStateWithLifecycle()
                val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()

                val isEngineReady = viewModel.isEngineReady(settings)
                val activeModelLabel = viewModel.activeModelLabel(settings)

                Crossfade(
                    targetState = uiState.currentScreen,
                    label = "screenCrossfade"
                ) { screen ->
                    when (screen) {
                        KlubikScreen.CHAT -> {
                            ChatScreen(
                                uiState = uiState,
                                settings = settings,
                                conversations = conversations,
                                messages = messages,
                                liteRtState = liteRtState,
                                speakingMessageId = speakingMessageId,
                                isListening = isListening,
                                voiceError = voiceError,
                                isEngineReady = isEngineReady,
                                activeModelLabel = activeModelLabel,
                                onUpdateInput = viewModel::updateInputText,
                                onSendMessage = { viewModel.sendMessage() },
                                onStopGeneration = viewModel::stopGeneration,
                                onNewChat = viewModel::startNewChat,
                                onSelectConversation = viewModel::selectConversation,
                                onDeleteConversation = viewModel::deleteConversation,
                                onOpenModels = { viewModel.openScreen(KlubikScreen.MODELS_AND_SETTINGS) },
                                onOpenWizard = viewModel::launchSetupWizard,
                                onSelectPersona = viewModel::selectPersona,
                                onApplyStarter = viewModel::applyQuickPrompt,
                                onAttachImage = viewModel::attachImageUri,
                                onRemoveAttachedImage = viewModel::removeAttachedImage,
                                onToggleVoiceInput = viewModel::toggleVoiceInput,
                                onToggleSpeakMessage = viewModel::toggleSpeakMessage,
                                onRegenerateMessage = viewModel::regenerateLastAssistantMessage,
                                onDownloadGeminiNano = viewModel::downloadGeminiNano,
                                onDownloadStarterModel = viewModel::downloadCuratedModel,
                                onCancelTransfer = viewModel::cancelTransfer,
                                onClearNotice = viewModel::clearNotice
                            )
                        }

                        KlubikScreen.MODELS_AND_SETTINGS -> {
                            ModelsAndSettingsScreen(
                                uiState = uiState,
                                settings = settings,
                                liteRtState = liteRtState,
                                onNavigateBack = { viewModel.openScreen(KlubikScreen.CHAT) },
                                onOpenWizard = viewModel::launchSetupWizard,
                                onSelectEngine = viewModel::selectEngineType,
                                onSelectBackend = viewModel::selectComputeBackend,
                                onRefreshGeminiNano = viewModel::refreshGeminiNanoStatus,
                                onDownloadGeminiNano = viewModel::downloadGeminiNano,
                                onImportModelUri = viewModel::importLocalModel,
                                onDownloadCuratedModel = viewModel::downloadCuratedModel,
                                onCancelTransfer = viewModel::cancelTransfer,
                                onActivateLocalModel = viewModel::activateLocalModel,
                                onDeleteLocalModel = viewModel::deleteLocalModel,
                                onSelectPersona = viewModel::selectPersona,
                                onSaveSystemPrompt = viewModel::saveCustomSystemPrompt,
                                onUpdateSampling = viewModel::updateSampling,
                                onSetAutoSpeak = viewModel::setAutoSpeak,
                                onClearAllChats = viewModel::clearAllConversations
                            )
                        }

                        KlubikScreen.SETUP_WIZARD -> {
                            OfflineSetupWizardScreen(
                                uiState = uiState,
                                settings = settings,
                                liteRtState = liteRtState,
                                isEngineReady = isEngineReady,
                                activeModelLabel = activeModelLabel,
                                onSetStep = viewModel::setWizardStep,
                                onCompleteWizard = viewModel::completeSetupWizard,
                                onSelectEngine = viewModel::selectEngineType,
                                onSelectBackend = viewModel::selectComputeBackend,
                                onDownloadGeminiNano = viewModel::downloadGeminiNano,
                                onRefreshGeminiNano = viewModel::refreshGeminiNanoStatus,
                                onImportModelUri = viewModel::importLocalModel,
                                onDownloadCuratedModel = viewModel::downloadCuratedModel,
                                onCancelTransfer = viewModel::cancelTransfer,
                                onActivateLocalModel = viewModel::activateLocalModel,
                                onSelectPersona = viewModel::selectPersona,
                                onSetAutoSpeak = viewModel::setAutoSpeak
                            )
                        }
                    }
                }
            }
        }
    }
}
