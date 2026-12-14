package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiEngineType
import com.example.ai.ComputeBackend
import com.example.ai.CuratedModelItem
import com.example.ai.GeminiNanoStatus
import com.example.ai.KlubikCatalog
import com.example.ai.KlubikPersona
import com.example.ai.LiteRtEngineState
import com.example.ai.LocalModelFile
import com.example.ai.ModelTransferState
import com.example.data.local.KlubikSettings
import com.example.ui.KlubikUiState

@Composable
fun OfflineSetupWizardScreen(
    uiState: KlubikUiState,
    settings: KlubikSettings,
    liteRtState: LiteRtEngineState,
    isEngineReady: Boolean,
    activeModelLabel: String,
    onSetStep: (Int) -> Unit,
    onCompleteWizard: () -> Unit,
    onSelectEngine: (AiEngineType) -> Unit,
    onSelectBackend: (ComputeBackend) -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onRefreshGeminiNano: () -> Unit,
    onImportModelUri: (Uri) -> Unit,
    onDownloadCuratedModel: (CuratedModelItem) -> Unit,
    onCancelTransfer: () -> Unit,
    onActivateLocalModel: (LocalModelFile) -> Unit,
    onSelectPersona: (KlubikPersona) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit
) {
    val currentStep = uiState.wizardStep.coerceIn(0, 3)

    BackHandler {
        if (currentStep > 0) {
            onSetStep(currentStep - 1)
        } else {
            onCompleteWizard()
        }
    }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportModelUri(uri)
    }

    Column(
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
        Surface(
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (currentStep > 0) onSetStep(currentStep - 1) else onCompleteWizard()
                        },
                        modifier = Modifier.testTag("wizard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (currentStep > 0) "Previous step" else "Close wizard"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Setup Wizard",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Step ${currentStep + 1} of 4",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onCompleteWizard,
                        modifier = Modifier.testTag("wizard_skip_button")
                    ) {
                        Text("Skip")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (stepIndex in 0..3) {
                        val active = stepIndex <= currentStep
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "wizardStepContent",
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (step) {
                        0 -> WizardWelcomeStep(uiState = uiState)
                        1 -> WizardChooseEngineStep(
                            settings = settings,
                            nanoStatus = uiState.geminiNanoStatus,
                            onSelectEngine = onSelectEngine
                        )
                        2 -> WizardGetModelStep(
                            uiState = uiState,
                            settings = settings,
                            liteRtState = liteRtState,
                            isEngineReady = isEngineReady,
                            onSelectEngine = onSelectEngine,
                            onSelectBackend = onSelectBackend,
                            onDownloadGeminiNano = onDownloadGeminiNano,
                            onRefreshGeminiNano = onRefreshGeminiNano,
                            onPickModelFile = { modelPickerLauncher.launch(arrayOf("*/*")) },
                            onDownloadCuratedModel = onDownloadCuratedModel,
                            onCancelTransfer = onCancelTransfer,
                            onActivateLocalModel = onActivateLocalModel
                        )
                        3 -> WizardPersonalizeFinishStep(
                            settings = settings,
                            isEngineReady = isEngineReady,
                            activeModelLabel = activeModelLabel,
                            onSelectPersona = onSelectPersona,
                            onSetAutoSpeak = onSetAutoSpeak
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { onSetStep(currentStep - 1) },
                        modifier = Modifier.testTag("wizard_prev_button")
                    ) {
                        Text("Back")
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                if (currentStep < 3) {
                    Button(
                        onClick = {
                            if (currentStep == 0 &&
                                uiState.geminiNanoStatus !is GeminiNanoStatus.Available &&
                                uiState.geminiNanoStatus !is GeminiNanoStatus.Downloadable &&
                                settings.engineType == AiEngineType.GEMINI_NANO
                            ) {
                                onSelectEngine(AiEngineType.LITERT_LM)
                            }
                            onSetStep(currentStep + 1)
                        },
                        modifier = Modifier.testTag("wizard_next_button")
                    ) {
                        Text(if (currentStep == 2 && isEngineReady) "Continue" else "Next")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onCompleteWizard,
                        modifier = Modifier.testTag("wizard_finish_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start chatting offline")
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardWelcomeStep(uiState: KlubikUiState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.size(110.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_klubik_mascot),
                contentDescription = "Klubík mascot",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Text(
            text = "Set up Klubík offline",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Let's check your phone and prepare a local AI brain in a few quick steps—no cloud account or API key required.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        WizardHighlightRow(
            icon = Icons.Outlined.Lock,
            title = "100% On-Device Privacy",
            subtitle = "Prompts, voice, images, and history never leave your phone."
        )
        WizardHighlightRow(
            icon = Icons.Outlined.PhoneAndroid,
            title = "Device Check: ${uiState.deviceReadiness.androidVersionLabel.ifBlank { "Android Ready" }}",
            subtitle = "Free space: ${wizardFormatBytes(uiState.deviceReadiness.freeStorageBytes)} • RAM: ${
                if (uiState.deviceReadiness.totalRamBytes > 0L) wizardFormatBytes(uiState.deviceReadiness.totalRamBytes) else "Ready"
            } • ${uiState.deviceReadiness.primaryAbi}"
        )
        WizardHighlightRow(
            icon = Icons.Outlined.Shield,
            title = "Free Forever",
            subtitle = "No subscriptions, no usage limits, works even in Airplane Mode."
        )
    }
}

@Composable
private fun WizardChooseEngineStep(
    settings: KlubikSettings,
    nanoStatus: GeminiNanoStatus,
    onSelectEngine: (AiEngineType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Choose your local AI engine",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Klubík supports two ways to run AI locally on your device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val nanoSupported = nanoStatus is GeminiNanoStatus.Available || nanoStatus is GeminiNanoStatus.Downloadable

        EngineOptionCard(
            title = "Local Open Model (.litertlm)",
            badge = if (!nanoSupported) "Recommended for your phone" else "Works on any Android 8+",
            description = "Downloads or imports an open-weights model (like Qwen3 0.6B or Gemma 4) stored privately inside Klubík.",
            selected = settings.engineType == AiEngineType.LITERT_LM,
            onClick = { onSelectEngine(AiEngineType.LITERT_LM) },
            testTag = "wizard_engine_litert"
        )

        val nanoDetail = when (nanoStatus) {
            GeminiNanoStatus.Checking -> "Checking device support…"
            GeminiNanoStatus.Available -> "Already installed on this phone — supports text and images!"
            GeminiNanoStatus.Downloadable -> "Supported via system AICore — zero app storage needed."
            is GeminiNanoStatus.Downloading -> "Currently downloading via AICore…"
            GeminiNanoStatus.Unavailable -> "Not supported by this device's hardware."
            is GeminiNanoStatus.Error -> "Unavailable on this device."
        }
        EngineOptionCard(
            title = "Built-in Gemini Nano (AICore)",
            badge = if (nanoSupported) "Supported on this phone" else "Flagship hardware only",
            description = nanoDetail,
            selected = settings.engineType == AiEngineType.GEMINI_NANO,
            onClick = { onSelectEngine(AiEngineType.GEMINI_NANO) },
            testTag = "wizard_engine_nano"
        )
    }
}

@Composable
private fun WizardGetModelStep(
    uiState: KlubikUiState,
    settings: KlubikSettings,
    liteRtState: LiteRtEngineState,
    isEngineReady: Boolean,
    onSelectEngine: (AiEngineType) -> Unit,
    onSelectBackend: (ComputeBackend) -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onRefreshGeminiNano: () -> Unit,
    onPickModelFile: () -> Unit,
    onDownloadCuratedModel: (CuratedModelItem) -> Unit,
    onCancelTransfer: () -> Unit,
    onActivateLocalModel: (LocalModelFile) -> Unit
) {
    val transfer = uiState.transferState
    val freeBytes = uiState.deviceReadiness.freeStorageBytes

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = if (settings.engineType == AiEngineType.GEMINI_NANO) {
                "Activate Gemini Nano"
            } else {
                "Get your offline model"
            },
            style = MaterialTheme.typography.headlineSmall
        )

        if (settings.engineType == AiEngineType.GEMINI_NANO) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when (val s = uiState.geminiNanoStatus) {
                            GeminiNanoStatus.Available -> "Gemini Nano is ready on this device!"
                            GeminiNanoStatus.Downloadable -> "Gemini Nano can be downloaded via Android AICore."
                            GeminiNanoStatus.Checking -> "Checking AICore availability…"
                            is GeminiNanoStatus.Downloading -> "Downloading Gemini Nano (${wizardFormatBytes(s.bytesDownloaded)})…"
                            else -> "Gemini Nano isn't supported on this device. Switch to Local Open Model below to chat offline on any phone."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (uiState.geminiNanoStatus is GeminiNanoStatus.Downloading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (uiState.geminiNanoStatus is GeminiNanoStatus.Downloadable) {
                            Button(onClick = onDownloadGeminiNano) {
                                Text("Download Gemini Nano")
                            }
                        } else if (uiState.geminiNanoStatus !is GeminiNanoStatus.Available) {
                            Button(onClick = { onSelectEngine(AiEngineType.LITERT_LM) }) {
                                Text("Use Local Model instead")
                            }
                        }
                        OutlinedButton(onClick = onRefreshGeminiNano) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Re-check")
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Download a free model once (Wi-Fi recommended) or import a .litertlm file already saved on your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.computeBackend == ComputeBackend.CPU,
                    onClick = { onSelectBackend(ComputeBackend.CPU) },
                    label = { Text("CPU (Universal)") }
                )
                FilterChip(
                    selected = settings.computeBackend == ComputeBackend.GPU,
                    onClick = { onSelectBackend(ComputeBackend.GPU) },
                    label = { Text("GPU (Faster)") }
                )
            }

            if (transfer is ModelTransferState.InProgress) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(transfer.label, style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = onCancelTransfer) { Text("Cancel") }
                        }
                        if (transfer.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { (transfer.bytesTransferred.toFloat() / transfer.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${wizardFormatBytes(transfer.bytesTransferred)} / ${wizardFormatBytes(transfer.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${wizardFormatBytes(transfer.bytesTransferred)} transferred",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            if (liteRtState.isLoading) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Loading model into memory…", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (isEngineReady) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Model loaded and ready offline! Tap Continue below.",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            uiState.localModels.forEach { localModel ->
                val active = settings.activeModelPath == localModel.absolutePath && liteRtState.isReady
                Surface(
                    onClick = { onActivateLocalModel(localModel) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Outlined.Memory, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(localModel.fileName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${wizardFormatBytes(localModel.sizeBytes)} • ${if (active) "Active offline" else "Tap to load"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            KlubikCatalog.curatedModels.forEachIndexed { idx, item ->
                val alreadySaved = uiState.localModels.any { it.fileName == item.fileName }
                val lowStorage = freeBytes in 1L until item.expectedMinBytes
                if (!alreadySaved) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (idx == 0) "${item.name} (Recommended)" else item.name,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(item.sizeLabel, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (lowStorage) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Needs ${item.sizeLabel} free (${wizardFormatBytes(freeBytes)} available)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onDownloadCuratedModel(item) },
                                enabled = transfer !is ModelTransferState.InProgress && !lowStorage,
                                modifier = Modifier.testTag("wizard_download_${item.id}")
                            ) {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (lowStorage) "Free up storage first" else "Download ${item.name}")
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onPickModelFile,
                enabled = transfer !is ModelTransferState.InProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_import_model_button")
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Or import .litertlm file from phone storage")
            }
        }
    }
}

@Composable
private fun WizardPersonalizeFinishStep(
    settings: KlubikSettings,
    isEngineReady: Boolean,
    activeModelLabel: String,
    onSelectPersona: (KlubikPersona) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = if (isEngineReady) "You're ready to chat offline!" else "Personalize Klubík",
            style = MaterialTheme.typography.headlineSmall
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isEngineReady) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = if (isEngineReady) Icons.Outlined.CheckCircle else Icons.Outlined.AutoAwesome,
                    contentDescription = null
                )
                Column {
                    Text(
                        text = if (isEngineReady) "Active Engine: $activeModelLabel" else "No model loaded yet",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (isEngineReady) {
                            "Turn on Airplane Mode anytime—Klubík runs strictly on this device."
                        } else {
                            "You can explore the app now and finish loading a model anytime in Models & Engine."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Column {
            Text(
                text = "Pick Klubík's default style",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KlubikCatalog.personas.forEach { persona ->
                    FilterChip(
                        selected = persona.id == settings.selectedPersonaId,
                        onClick = { onSelectPersona(persona) },
                        label = { Text(persona.name) }
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(Icons.Outlined.VolumeUp, contentDescription = null)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Read replies aloud automatically", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Uses built-in offline Android speech synthesis",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.autoSpeakReplies,
                    onCheckedChange = onSetAutoSpeak
                )
            }
        }
    }
}

@Composable
private fun WizardHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EngineOptionCard(
    title: String,
    badge: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun wizardFormatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> "${"%.2f".format(gb)} GB"
        mb >= 1.0 -> "${"%.1f".format(mb)} MB"
        else -> "${"%.0f".format(kb)} KB"
    }
}
