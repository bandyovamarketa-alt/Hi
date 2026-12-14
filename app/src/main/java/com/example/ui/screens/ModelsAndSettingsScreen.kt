package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.AiEngineType
import com.example.ai.ComputeBackend
import com.example.ai.CuratedModelItem
import com.example.ai.DeviceReadiness
import com.example.ai.GeminiNanoStatus
import com.example.ai.KlubikCatalog
import com.example.ai.KlubikPersona
import com.example.ai.LiteRtEngineState
import com.example.ai.LocalModelFile
import com.example.ai.ModelTransferState
import com.example.data.local.KlubikSettings
import com.example.ui.KlubikUiState
import kotlin.math.roundToInt

@Composable
fun ModelsAndSettingsScreen(
    uiState: KlubikUiState,
    settings: KlubikSettings,
    liteRtState: LiteRtEngineState,
    onNavigateBack: () -> Unit,
    onOpenWizard: () -> Unit,
    onSelectEngine: (AiEngineType) -> Unit,
    onSelectBackend: (ComputeBackend) -> Unit,
    onRefreshGeminiNano: () -> Unit,
    onDownloadGeminiNano: () -> Unit,
    onImportModelUri: (Uri) -> Unit,
    onDownloadCuratedModel: (CuratedModelItem) -> Unit,
    onCancelTransfer: () -> Unit,
    onActivateLocalModel: (LocalModelFile) -> Unit,
    onDeleteLocalModel: (LocalModelFile) -> Unit,
    onSelectPersona: (KlubikPersona) -> Unit,
    onSaveSystemPrompt: (String) -> Unit,
    onUpdateSampling: (Float, Int, Float) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onClearAllChats: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportModelUri(uri)
    }

    var systemPromptDraft by remember(settings.customSystemPrompt) {
        mutableStateOf(settings.customSystemPrompt)
    }
    var tempSlider by remember(settings.temperature) { mutableFloatStateOf(settings.temperature) }
    var topKSlider by remember(settings.topK) { mutableIntStateOf(settings.topK) }
    var topPSlider by remember(settings.topP) { mutableFloatStateOf(settings.topP) }
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear all conversations?") },
            text = { Text("This permanently deletes all locally stored chat history on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllChats()
                    }
                ) {
                    Text("Clear all", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("models_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to chat"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Models & Engine",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "100% Free & Local On-Device Inference",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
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
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DeviceReadinessCard(
                    readiness = uiState.deviceReadiness,
                    hasGeminiNano = uiState.geminiNanoStatus is GeminiNanoStatus.Available,
                    onOpenWizard = onOpenWizard
                )

                ApkInstallGuideCard()

                SectionCard(title = "Active On-Device Engine") {
                    Text(
                        text = "Choose how Klubík runs locally on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.engineType == AiEngineType.GEMINI_NANO,
                            onClick = { onSelectEngine(AiEngineType.GEMINI_NANO) },
                            label = { Text("Gemini Nano (System)") },
                            modifier = Modifier.testTag("engine_chip_gemini_nano")
                        )
                        FilterChip(
                            selected = settings.engineType == AiEngineType.LITERT_LM,
                            onClick = { onSelectEngine(AiEngineType.LITERT_LM) },
                            label = { Text("Local .litertlm Model") },
                            modifier = Modifier.testTag("engine_chip_litert")
                        )
                    }
                }

                SectionCard(title = "Gemini Nano (AICore System AI)") {
                    val statusText = when (val s = uiState.geminiNanoStatus) {
                        GeminiNanoStatus.Checking -> "Checking device support…"
                        GeminiNanoStatus.Available -> "Downloaded and ready offline (supports text + images)"
                        GeminiNanoStatus.Downloadable -> "Supported on this device — ready to download via AICore"
                        is GeminiNanoStatus.Downloading -> {
                            val mb = s.bytesDownloaded / (1024.0 * 1024.0)
                            if (mb > 0.1) "Downloading to device… ${"%.1f".format(mb)} MB" else "Downloading to device…"
                        }
                        GeminiNanoStatus.Unavailable -> "Not supported on this hardware/emulator. Use a Local .litertlm Model below."
                        is GeminiNanoStatus.Error -> s.message
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.geminiNanoStatus is GeminiNanoStatus.Available) {
                                Icons.Outlined.CheckCircle
                            } else {
                                Icons.Outlined.Memory
                            },
                            contentDescription = null,
                            tint = if (uiState.geminiNanoStatus is GeminiNanoStatus.Available) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (uiState.geminiNanoStatus is GeminiNanoStatus.Downloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (uiState.geminiNanoStatus is GeminiNanoStatus.Downloadable) {
                            Button(
                                onClick = onDownloadGeminiNano,
                                modifier = Modifier.testTag("settings_download_nano")
                            ) {
                                Text("Download Gemini Nano")
                            }
                        }
                        OutlinedButton(
                            onClick = onRefreshGeminiNano,
                            modifier = Modifier.testTag("settings_refresh_nano")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Re-check")
                        }
                    }
                }

                SectionCard(title = "Local Open Models (.litertlm)") {
                    Text(
                        text = "Import a .litertlm file already on your device or download a free open-weights model once to chat offline anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Hardware Accelerator",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.computeBackend == ComputeBackend.CPU,
                            onClick = { onSelectBackend(ComputeBackend.CPU) },
                            label = { Text("CPU (Universal)") },
                            modifier = Modifier.testTag("backend_cpu_chip")
                        )
                        FilterChip(
                            selected = settings.computeBackend == ComputeBackend.GPU,
                            onClick = { onSelectBackend(ComputeBackend.GPU) },
                            label = { Text("GPU (Faster)") },
                            modifier = Modifier.testTag("backend_gpu_chip")
                        )
                    }

                    if (liteRtState.isLoading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Initializing model in memory…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    liteRtState.error?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    val transfer = uiState.transferState
                    if (transfer is ModelTransferState.InProgress) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = transfer.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onCancelTransfer) {
                                        Text("Cancel")
                                    }
                                }
                                if (transfer.totalBytes > 0L) {
                                    val fraction = (transfer.bytesTransferred.toFloat() / transfer.totalBytes.toFloat()).coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${formatBytes(transfer.bytesTransferred)} / ${formatBytes(transfer.totalBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${formatBytes(transfer.bytesTransferred)} transferred",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                        enabled = transfer !is ModelTransferState.InProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_litert_model_button")
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import .litertlm file from phone storage")
                    }

                    if (uiState.localModels.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "ON THIS DEVICE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.localModels.forEach { localModel ->
                                val isActive = settings.engineType == AiEngineType.LITERT_LM &&
                                    settings.activeModelPath == localModel.absolutePath
                                Surface(
                                    onClick = { onActivateLocalModel(localModel) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = localModel.fileName,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${formatBytes(localModel.sizeBytes)} • ${if (isActive && liteRtState.isReady) "Loaded & Ready" else "Tap to load"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteLocalModel(localModel) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete model file"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "FREE OPEN-WEIGHTS CATALOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KlubikCatalog.curatedModels.forEach { catalogItem ->
                            val alreadyOnDevice = uiState.localModels.any { it.fileName == catalogItem.fileName }
                            val freeBytes = uiState.deviceReadiness.freeStorageBytes
                            val lowStorage = freeBytes in 1L until catalogItem.expectedMinBytes
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                        RoundedCornerShape(16.dp)
                                    )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = catalogItem.name,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = catalogItem.sizeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = catalogItem.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (lowStorage && !alreadyOnDevice) {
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
                                                text = "Low free space (${formatBytes(freeBytes)} available)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (alreadyOnDevice) {
                                        Text(
                                            text = "Saved on device — available offline",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    } else {
                                        Button(
                                            onClick = { onDownloadCuratedModel(catalogItem) },
                                            enabled = transfer !is ModelTransferState.InProgress && !lowStorage,
                                            modifier = Modifier.testTag("download_model_${catalogItem.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (lowStorage) "Free up storage first" else "Download once for offline use"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SectionCard(title = "Klubík Persona & Instructions") {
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
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = systemPromptDraft,
                        onValueChange = { systemPromptDraft = it },
                        label = { Text("Custom instructions (optional)") },
                        placeholder = { Text("Leave blank to use the selected persona") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onSaveSystemPrompt(systemPromptDraft) },
                            modifier = Modifier.testTag("save_system_prompt_button")
                        ) {
                            Text("Save instructions")
                        }
                        if (systemPromptDraft.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    systemPromptDraft = ""
                                    onSaveSystemPrompt("")
                                }
                            ) {
                                Text("Reset to preset")
                            }
                        }
                    }
                }

                SectionCard(title = "Generation Tuning & Voice") {
                    Text(
                        text = "Creativity (Temperature): ${"%.2f".format(tempSlider)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = tempSlider,
                        onValueChange = { tempSlider = it },
                        onValueChangeFinished = { onUpdateSampling(tempSlider, topKSlider, topPSlider) },
                        valueRange = 0.0f..1.2f
                    )

                    Text(
                        text = "Top-K: $topKSlider",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = topKSlider.toFloat(),
                        onValueChange = { topKSlider = it.roundToInt() },
                        onValueChangeFinished = { onUpdateSampling(tempSlider, topKSlider, topPSlider) },
                        valueRange = 1f..64f
                    )

                    Text(
                        text = "Top-P: ${"%.2f".format(topPSlider)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = topPSlider,
                        onValueChange = { topPSlider = it },
                        onValueChangeFinished = { onUpdateSampling(tempSlider, topKSlider, topPSlider) },
                        valueRange = 0.5f..1.0f
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Read replies aloud automatically",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Uses built-in offline device Text-to-Speech",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = onSetAutoSpeak,
                            modifier = Modifier.testTag("auto_speak_switch")
                        )
                    }
                }

                SectionCard(title = "Privacy & Storage") {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Klubík has no cloud backend, no API keys, and no analytics. Prompts, voice audio, images, and chat history never leave your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("clear_all_chats_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear all saved conversations")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DeviceReadinessCard(
    readiness: DeviceReadiness,
    hasGeminiNano: Boolean,
    onOpenWizard: () -> Unit
) {
    SectionCard(title = "Device Readiness") {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PhoneAndroid,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = readiness.androidVersionLabel.ifBlank { "Android Device" },
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (hasGeminiNano) {
                        "Ready for system Gemini Nano and local .litertlm models."
                    } else {
                        "Compatible with local CPU/GPU .litertlm models."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReadinessStatChip(
                label = "Free Space",
                value = formatBytes(readiness.freeStorageBytes),
                modifier = Modifier.weight(1f)
            )
            ReadinessStatChip(
                label = "RAM",
                value = if (readiness.totalRamBytes > 0L) formatBytes(readiness.totalRamBytes) else "—",
                modifier = Modifier.weight(1f)
            )
            ReadinessStatChip(
                label = "CPU ABI",
                value = readiness.primaryAbi.ifBlank { "arm64" },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onOpenWizard,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_setup_wizard_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Run Offline Setup Wizard")
        }
    }
}

@Composable
private fun ReadinessStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            shape = RoundedCornerShape(12.dp)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ApkInstallGuideCard() {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Phone APK Install & Offline Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Steps to install the APK on your Android phone and chat offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("toggle_apk_guide_button")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse install guide" else "Expand install guide"
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text(
                        text = "1. Export & download the APK from Google AI Studio's Settings menu onto your phone.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "2. Open the .apk file from your phone's Files or Downloads app and allow \"Install unknown apps\" if Android prompts.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "3. Inside Klubík, download Qwen3 0.6B (~614 MB) or import a .litertlm model once over Wi-Fi (or activate Gemini Nano on supported flagships).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "4. Once saved on device, turn on Airplane Mode anytime—Klubík runs 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

private fun formatBytes(bytes: Long): String {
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
