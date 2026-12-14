package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.AiEngineType
import com.example.ai.CuratedModelItem
import com.example.ai.GeminiNanoStatus
import com.example.ai.KlubikCatalog
import com.example.ai.KlubikPersona
import com.example.ai.LiteRtEngineState
import com.example.ai.ModelTransferState
import com.example.data.local.ConversationEntity
import com.example.data.local.KlubikSettings
import com.example.data.local.MessageEntity
import com.example.ui.KlubikUiState
import com.example.ui.components.ConversationDrawerContent
import com.example.ui.components.MarkdownText
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    uiState: KlubikUiState,
    settings: KlubikSettings,
    conversations: List<ConversationEntity>,
    messages: List<MessageEntity>,
    liteRtState: LiteRtEngineState,
    speakingMessageId: Long?,
    isListening: Boolean,
    voiceError: String?,
    isEngineReady: Boolean,
    activeModelLabel: String,
    onUpdateInput: (String) -> Unit,
    onSendMessage: () -> Unit,
    onStopGeneration: () -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onOpenModels: () -> Unit,
    onOpenWizard: () -> Unit,
    onSelectPersona: (KlubikPersona) -> Unit,
    onApplyStarter: (String) -> Unit,
    onAttachImage: (android.net.Uri?) -> Unit,
    onRemoveAttachedImage: () -> Unit,
    onToggleVoiceInput: () -> Unit,
    onToggleSpeakMessage: (Long, String) -> Unit,
    onRegenerateMessage: (MessageEntity) -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onDownloadStarterModel: (CuratedModelItem) -> Unit,
    onCancelTransfer: () -> Unit,
    onClearNotice: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        onAttachImage(uri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleVoiceInput()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission is needed for voice input.")
            }
        }
    }

    LaunchedEffect(uiState.statusNotice, voiceError) {
        val msg = uiState.statusNotice ?: voiceError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearNotice()
        }
    }

    val handleVoiceClick = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onToggleVoiceInput()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp

        if (isExpandedWidth) {
            Row(modifier = Modifier.fillMaxSize()) {
                ConversationDrawerContent(
                    conversations = conversations,
                    activeConversationId = uiState.activeConversationId,
                    activeModelLabel = activeModelLabel,
                    isEngineReady = isEngineReady,
                    onNewChat = onNewChat,
                    onSelectConversation = onSelectConversation,
                    onDeleteConversation = onDeleteConversation,
                    onOpenModels = onOpenModels,
                    modifier = Modifier.width(290.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    ChatWorkspace(
                        showMenuButton = false,
                        onOpenDrawer = {},
                        uiState = uiState,
                        settings = settings,
                        messages = messages,
                        liteRtState = liteRtState,
                        speakingMessageId = speakingMessageId,
                        isListening = isListening,
                        isEngineReady = isEngineReady,
                        activeModelLabel = activeModelLabel,
                        snackbarHostState = snackbarHostState,
                        onUpdateInput = onUpdateInput,
                        onSendMessage = onSendMessage,
                        onStopGeneration = onStopGeneration,
                        onNewChat = onNewChat,
                        onOpenModels = onOpenModels,
                        onOpenWizard = onOpenWizard,
                        onSelectPersona = onSelectPersona,
                        onApplyStarter = onApplyStarter,
                        onPickImage = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveAttachedImage = onRemoveAttachedImage,
                        onToggleVoiceInput = handleVoiceClick,
                        onToggleSpeakMessage = onToggleSpeakMessage,
                        onRegenerateMessage = onRegenerateMessage,
                        onDownloadGeminiNano = onDownloadGeminiNano,
                        onDownloadStarterModel = onDownloadStarterModel,
                        onCancelTransfer = onCancelTransfer,
                        onShowCopiedToast = {
                            scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                        }
                    )
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(304.dp)) {
                        ConversationDrawerContent(
                            conversations = conversations,
                            activeConversationId = uiState.activeConversationId,
                            activeModelLabel = activeModelLabel,
                            isEngineReady = isEngineReady,
                            onNewChat = {
                                onNewChat()
                                scope.launch { drawerState.close() }
                            },
                            onSelectConversation = { id ->
                                onSelectConversation(id)
                                scope.launch { drawerState.close() }
                            },
                            onDeleteConversation = onDeleteConversation,
                            onOpenModels = {
                                scope.launch { drawerState.close() }
                                onOpenModels()
                            }
                        )
                    }
                }
            ) {
                ChatWorkspace(
                    showMenuButton = true,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    uiState = uiState,
                    settings = settings,
                    messages = messages,
                    liteRtState = liteRtState,
                    speakingMessageId = speakingMessageId,
                    isListening = isListening,
                    isEngineReady = isEngineReady,
                    activeModelLabel = activeModelLabel,
                    snackbarHostState = snackbarHostState,
                    onUpdateInput = onUpdateInput,
                    onSendMessage = onSendMessage,
                    onStopGeneration = onStopGeneration,
                    onNewChat = onNewChat,
                    onOpenModels = onOpenModels,
                    onOpenWizard = onOpenWizard,
                    onSelectPersona = onSelectPersona,
                    onApplyStarter = onApplyStarter,
                    onPickImage = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemoveAttachedImage = onRemoveAttachedImage,
                    onToggleVoiceInput = handleVoiceClick,
                    onToggleSpeakMessage = onToggleSpeakMessage,
                    onRegenerateMessage = onRegenerateMessage,
                    onDownloadGeminiNano = onDownloadGeminiNano,
                    onDownloadStarterModel = onDownloadStarterModel,
                    onCancelTransfer = onCancelTransfer,
                    onShowCopiedToast = {
                        scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                    }
                )
            }
        }
    }
}

@Composable
private fun ChatWorkspace(
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
    uiState: KlubikUiState,
    settings: KlubikSettings,
    messages: List<MessageEntity>,
    liteRtState: LiteRtEngineState,
    speakingMessageId: Long?,
    isListening: Boolean,
    isEngineReady: Boolean,
    activeModelLabel: String,
    snackbarHostState: SnackbarHostState,
    onUpdateInput: (String) -> Unit,
    onSendMessage: () -> Unit,
    onStopGeneration: () -> Unit,
    onNewChat: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenWizard: () -> Unit,
    onSelectPersona: (KlubikPersona) -> Unit,
    onApplyStarter: (String) -> Unit,
    onPickImage: () -> Unit,
    onRemoveAttachedImage: () -> Unit,
    onToggleVoiceInput: () -> Unit,
    onToggleSpeakMessage: (Long, String) -> Unit,
    onRegenerateMessage: (MessageEntity) -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onDownloadStarterModel: (CuratedModelItem) -> Unit,
    onCancelTransfer: () -> Unit,
    onShowCopiedToast: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, uiState.streamingText.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChatTopBar(
                showMenuButton = showMenuButton,
                onOpenDrawer = onOpenDrawer,
                isEngineReady = isEngineReady,
                isLoadingEngine = liteRtState.isLoading ||
                    uiState.geminiNanoStatus is GeminiNanoStatus.Checking ||
                    uiState.geminiNanoStatus is GeminiNanoStatus.Downloading,
                activeModelLabel = activeModelLabel,
                onOpenModels = onOpenModels,
                onNewChat = onNewChat
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (messages.isEmpty()) {
                    EmptyChatWelcome(
                        uiState = uiState,
                        settings = settings,
                        liteRtState = liteRtState,
                        isEngineReady = isEngineReady,
                        activeModelLabel = activeModelLabel,
                        onSelectPersona = onSelectPersona,
                        onApplyStarter = onApplyStarter,
                        onOpenModels = onOpenModels,
                        onOpenWizard = onOpenWizard,
                        onDownloadGeminiNano = onDownloadGeminiNano,
                        onDownloadStarterModel = onDownloadStarterModel,
                        onCancelTransfer = onCancelTransfer,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isStreamingThis = uiState.isGenerating && uiState.streamingMessageId == msg.id
                            val displayText = if (isStreamingThis) uiState.streamingText else msg.content
                            if (msg.role == "user") {
                                UserMessageBubble(message = msg)
                            } else {
                                AssistantMessageBubble(
                                    message = msg,
                                    displayText = displayText,
                                    isStreaming = isStreamingThis,
                                    isSpeaking = speakingMessageId == msg.id,
                                    canRegenerate = !uiState.isGenerating && msg.id == messages.lastOrNull()?.id,
                                    onCopy = onShowCopiedToast,
                                    onToggleSpeak = { onToggleSpeakMessage(msg.id, displayText) },
                                    onRegenerate = { onRegenerateMessage(msg) }
                                )
                            }
                        }
                    }
                }
            }

            ComposerBar(
                inputText = uiState.inputText,
                attachedBitmap = uiState.attachedImageBitmap,
                supportsImageAttachment = settings.engineType == AiEngineType.GEMINI_NANO,
                isGenerating = uiState.isGenerating,
                isListening = isListening,
                onUpdateInput = onUpdateInput,
                onSend = onSendMessage,
                onStop = onStopGeneration,
                onPickImage = onPickImage,
                onRemoveAttachedImage = onRemoveAttachedImage,
                onToggleVoice = onToggleVoiceInput
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        )
    }
}

@Composable
private fun ChatTopBar(
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
    isEngineReady: Boolean,
    isLoadingEngine: Boolean,
    activeModelLabel: String,
    onOpenModels: () -> Unit,
    onNewChat: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showMenuButton) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("open_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open conversations"
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Klubík",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Offline • On-Device",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Surface(
                    onClick = onOpenModels,
                    shape = RoundedCornerShape(50),
                    color = if (isEngineReady) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("top_bar_model_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = "Models and Engine",
                            modifier = Modifier.size(16.dp),
                            tint = if (isEngineReady) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                        Text(
                            text = when {
                                isLoadingEngine -> "Loading…"
                                isEngineReady -> activeModelLabel
                                else -> "Set up model"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isEngineReady) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("top_bar_new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddComment,
                        contentDescription = "Start new chat"
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyChatWelcome(
    uiState: KlubikUiState,
    settings: KlubikSettings,
    liteRtState: LiteRtEngineState,
    isEngineReady: Boolean,
    activeModelLabel: String,
    onSelectPersona: (KlubikPersona) -> Unit,
    onApplyStarter: (String) -> Unit,
    onOpenModels: () -> Unit,
    onOpenWizard: () -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onDownloadStarterModel: (CuratedModelItem) -> Unit,
    onCancelTransfer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
            modifier = Modifier.size(116.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_klubik_mascot),
                contentDescription = "Klubík local AI companion",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Ahoj, I'm Klubík",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Free, private AI that thinks right on your phone—no cloud, no fees, works offline.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 460.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))

        EngineStatusSetupCard(
            uiState = uiState,
            settings = settings,
            nanoStatus = uiState.geminiNanoStatus,
            liteRtState = liteRtState,
            isEngineReady = isEngineReady,
            activeModelLabel = activeModelLabel,
            onDownloadGeminiNano = onDownloadGeminiNano,
            onDownloadStarterModel = onDownloadStarterModel,
            onCancelTransfer = onCancelTransfer,
            onOpenModels = onOpenModels,
            onOpenWizard = onOpenWizard
        )

        Spacer(modifier = Modifier.height(22.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "MODE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KlubikCatalog.personas.forEach { persona ->
                    val selected = persona.id == settings.selectedPersonaId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPersona(persona) },
                        label = { Text(persona.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("persona_chip_${persona.id}")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "TRY ASKING",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KlubikCatalog.quickStarters.chunked(2).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEachIndexed { colIdx, starter ->
                            val index = rowIdx * 2 + colIdx
                            Surface(
                                onClick = { onApplyStarter(starter.prompt) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .testTag("starter_card_$index")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = starter.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = starter.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineStatusSetupCard(
    uiState: KlubikUiState,
    settings: KlubikSettings,
    nanoStatus: GeminiNanoStatus,
    liteRtState: LiteRtEngineState,
    isEngineReady: Boolean,
    activeModelLabel: String,
    onDownloadGeminiNano: () -> Unit,
    onDownloadStarterModel: (CuratedModelItem) -> Unit,
    onCancelTransfer: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenWizard: () -> Unit
) {
    val starterModel = KlubikCatalog.curatedModels.first()
    val transfer = uiState.transferState
    val freeMb = uiState.deviceReadiness.freeStorageBytes / (1024L * 1024L)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isEngineReady) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isEngineReady) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = if (isEngineReady) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isEngineReady -> "Ready offline with $activeModelLabel"
                            transfer is ModelTransferState.InProgress -> transfer.label
                            liteRtState.isLoading -> "Loading local model weights…"
                            nanoStatus is GeminiNanoStatus.Downloading -> "Downloading Gemini Nano to device…"
                            nanoStatus is GeminiNanoStatus.Downloadable && settings.engineType == AiEngineType.GEMINI_NANO ->
                                "Gemini Nano available to download"
                            else -> "Activate an offline AI model"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            isEngineReady -> "Everything you type stays strictly on your device."
                            transfer is ModelTransferState.InProgress -> {
                                val mb = transfer.bytesTransferred / (1024.0 * 1024.0)
                                if (transfer.totalBytes > 0L) {
                                    val totalMb = transfer.totalBytes / (1024.0 * 1024.0)
                                    "${"%.1f".format(mb)} MB / ${"%.1f".format(totalMb)} MB — runs 100% offline once saved"
                                } else {
                                    "${"%.1f".format(mb)} MB downloaded…"
                                }
                            }
                            nanoStatus is GeminiNanoStatus.Unavailable && settings.engineType == AiEngineType.GEMINI_NANO ->
                                "This phone doesn't include built-in Gemini Nano. Download ${starterModel.name} (${starterModel.sizeLabel}) once or open Models & Engine."
                            liteRtState.error != null -> liteRtState.error
                            else -> "Use built-in Gemini Nano or save an open-weights .litertlm model on your phone."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (transfer is ModelTransferState.InProgress) {
                Spacer(modifier = Modifier.height(10.dp))
                if (transfer.totalBytes > 0L) {
                    val fraction = (transfer.bytesTransferred.toFloat() / transfer.totalBytes.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCancelTransfer,
                    modifier = Modifier.testTag("welcome_cancel_transfer_button")
                ) {
                    Text("Cancel download")
                }
            } else if (liteRtState.isLoading || nanoStatus is GeminiNanoStatus.Downloading) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else if (!isEngineReady) {
                if (freeMb > 0L) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Phone free storage: ${if (freeMb >= 1024L) "${"%.1f".format(freeMb / 1024.0)} GB" else "$freeMb MB"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (nanoStatus is GeminiNanoStatus.Downloadable) {
                        Button(
                            onClick = onDownloadGeminiNano,
                            modifier = Modifier.testTag("download_gemini_nano_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Get Gemini Nano")
                        }
                    } else if (uiState.localModels.isEmpty()) {
                        Button(
                            onClick = { onDownloadStarterModel(starterModel) },
                            modifier = Modifier.testTag("welcome_download_starter_button")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Get ${starterModel.name} (${starterModel.sizeLabel})")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenWizard,
                        modifier = Modifier.testTag("open_setup_wizard_from_chat_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Setup Wizard")
                    }
                    OutlinedButton(
                        onClick = onOpenModels,
                        modifier = Modifier.testTag("open_models_setup_button")
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Models & Engine")
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(message: MessageEntity) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (message.hasImageAttachment) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Image attached",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Image attached",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun AssistantMessageBubble(
    message: MessageEntity,
    displayText: String,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    canRegenerate: Boolean,
    onCopy: () -> Unit,
    onToggleSpeak: () -> Unit,
    onRegenerate: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_klubik_mascot),
            contentDescription = "Klubík",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(32.dp)
                .clip(CircleShape)
        )
        Spacer(modifier = Modifier.width(10.dp))

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp),
            tonalElevation = 1.dp,
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 600.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp)
                )
        ) {
            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = "Klubík",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (message.modelLabel.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = message.modelLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (displayText.isBlank() && isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "Thinking locally on device…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    MarkdownText(
                        markdown = displayText,
                        onCopiedCode = onCopy
                    )
                }

                if (!isStreaming && displayText.isNotBlank()) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(displayText))
                                onCopy()
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy response",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleSpeak,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop speaking" else "Read aloud",
                                modifier = Modifier.size(18.dp),
                                tint = if (isSpeaking) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (canRegenerate) {
                            IconButton(
                                onClick = onRegenerate,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Regenerate response",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerBar(
    inputText: String,
    attachedBitmap: android.graphics.Bitmap?,
    supportsImageAttachment: Boolean,
    isGenerating: Boolean,
    isListening: Boolean,
    onUpdateInput: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onPickImage: () -> Unit,
    onRemoveAttachedImage: () -> Unit,
    onToggleVoice: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                AnimatedVisibility(visible = attachedBitmap != null) {
                    attachedBitmap?.let { bmp ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Box {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Attached image preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Surface(
                                    onClick = onRemoveAttachedImage,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove image",
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isListening) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Listening offline… tap mic to stop",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        if (supportsImageAttachment) {
                            IconButton(
                                onClick = onPickImage,
                                enabled = !isGenerating,
                                modifier = Modifier.testTag("attach_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = "Attach image",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleVoice,
                            enabled = !isGenerating,
                            modifier = Modifier.testTag("voice_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice input",
                                tint = if (isListening) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Ask Klubík anything offline…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = onUpdateInput,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                maxLines = 5,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_input_field")
                            )
                        }

                        if (isGenerating) {
                            Surface(
                                onClick = onStop,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(44.dp)
                                    .testTag("stop_generation_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "Stop generating",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else {
                            val canSend = inputText.isNotBlank() || attachedBitmap != null
                            Surface(
                                onClick = { if (canSend) onSend() },
                                shape = CircleShape,
                                color = if (canSend) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(44.dp)
                                    .testTag("send_message_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send message",
                                        tint = if (canSend) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
