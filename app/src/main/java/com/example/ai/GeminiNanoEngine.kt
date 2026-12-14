package com.example.ai

import android.graphics.Bitmap
import com.example.data.local.MessageEntity
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.SystemInstruction
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class GeminiNanoEngine {
    private val model: GenerativeModel by lazy { Generation.getClient() }
    @Volatile
    private var warmedUp = false

    suspend fun checkStatus(): GeminiNanoStatus {
        return try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> {
                    if (!warmedUp) {
                        runCatching {
                            model.warmup()
                            warmedUp = true
                        }
                    }
                    GeminiNanoStatus.Available
                }
                FeatureStatus.DOWNLOADABLE -> GeminiNanoStatus.Downloadable
                FeatureStatus.DOWNLOADING -> GeminiNanoStatus.Downloading(0L)
                FeatureStatus.UNAVAILABLE -> GeminiNanoStatus.Unavailable
                else -> GeminiNanoStatus.Unavailable
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GenAiException) {
            GeminiNanoStatus.Unavailable
        } catch (t: Throwable) {
            GeminiNanoStatus.Unavailable
        }
    }

    fun downloadModel(): Flow<GeminiNanoStatus> = flow {
        try {
            model.download().collect { status ->
                when (status) {
                    is DownloadStatus.DownloadStarted -> emit(GeminiNanoStatus.Downloading(0L))
                    is DownloadStatus.DownloadProgress -> emit(GeminiNanoStatus.Downloading(status.totalBytesDownloaded))
                    DownloadStatus.DownloadCompleted -> {
                        runCatching {
                            model.warmup()
                            warmedUp = true
                        }
                        emit(GeminiNanoStatus.Available)
                    }
                    is DownloadStatus.DownloadFailed -> {
                        emit(GeminiNanoStatus.Error(status.e.localizedMessage ?: "Gemini Nano download failed"))
                    }
                }
            }
        } catch (e: Exception) {
            emit(GeminiNanoStatus.Error(e.localizedMessage ?: "Gemini Nano download failed"))
        }
    }

    fun generateStream(
        recentHistory: List<MessageEntity>,
        userPrompt: String,
        imageBitmap: Bitmap?,
        systemInstructionText: String,
        temperature: Float,
        topK: Int
    ): Flow<String> = flow {
        val formattedPrompt = buildContextPrompt(recentHistory, userPrompt)
        val systemInstruction = SystemInstruction(systemInstructionText.take(600))

        val request = if (imageBitmap != null) {
            generateContentRequest(
                systemInstruction,
                ImagePart(imageBitmap),
                TextPart(formattedPrompt)
            ) {
                this.temperature = temperature.coerceIn(0.0f, 1.0f)
                this.topK = topK.coerceIn(1, 40)
            }
        } else {
            generateContentRequest(
                systemInstruction,
                TextPart(formattedPrompt)
            ) {
                this.temperature = temperature.coerceIn(0.0f, 1.0f)
                this.topK = topK.coerceIn(1, 40)
            }
        }

        model.generateContentStream(request).collect { chunk ->
            val piece = chunk.candidates.firstOrNull()?.text.orEmpty()
            if (piece.isNotEmpty()) {
                emit(piece)
            }
        }
    }

    private fun buildContextPrompt(history: List<MessageEntity>, latestUserPrompt: String): String {
        val recentTurns = history.takeLast(6)
        if (recentTurns.isEmpty()) return latestUserPrompt

        val builder = StringBuilder()
        builder.append("## Recent Conversation\n")
        for (msg in recentTurns) {
            val speaker = if (msg.role == "user") "User" else "Klubík"
            builder.append(speaker).append(": ").append(msg.content.take(500)).append("\n")
        }
        builder.append("## Current User Message\n")
        builder.append(latestUserPrompt)
        return builder.toString()
    }

    fun close() {
        runCatching { model.close() }
    }
}
