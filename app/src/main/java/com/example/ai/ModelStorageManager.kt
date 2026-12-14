package com.example.ai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface ModelTransferState {
    data object Idle : ModelTransferState
    data class InProgress(
        val label: String,
        val bytesTransferred: Long,
        val totalBytes: Long
    ) : ModelTransferState
    data class Completed(val model: LocalModelFile) : ModelTransferState
    data class Failed(val message: String) : ModelTransferState
}

class ModelStorageManager(private val context: Context) {
    private val modelsDir: File
        get() = File(context.filesDir, "models").apply {
            if (!exists()) mkdirs()
        }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun readDeviceReadiness(): DeviceReadiness {
        val freeBytes = runCatching {
            StatFs(modelsDir.absolutePath).availableBytes
        }.getOrDefault(0L)

        val totalRam = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            memInfo.totalMem
        }.getOrDefault(0L)

        val abis = Build.SUPPORTED_ABIS.toList()
        val primaryAbi = abis.firstOrNull().orEmpty().ifBlank { "unknown" }
        val is64Bit = Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()

        return DeviceReadiness(
            freeStorageBytes = freeBytes,
            totalRamBytes = totalRam,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            primaryAbi = primaryAbi,
            is64BitAbi = is64Bit
        )
    }

    fun listLocalModels(): List<LocalModelFile> {
        val files = modelsDir.listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && it.name.endsWith(".litertlm", ignoreCase = true) && it.length() > 0L }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                LocalModelFile(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    sizeBytes = file.length()
                )
            }
    }

    fun deleteModel(absolutePath: String): Boolean {
        val target = File(absolutePath)
        val canonicalDir = modelsDir.canonicalPath
        val canonicalTarget = target.canonicalPath
        if (!canonicalTarget.startsWith(canonicalDir)) return false
        return target.delete()
    }

    fun importFromUri(uri: Uri): Flow<ModelTransferState> = flow {
        val rawName = resolveDisplayName(uri) ?: "imported_model.litertlm"
        val sanitized = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val finalName = if (sanitized.endsWith(".litertlm", ignoreCase = true)) {
            sanitized
        } else {
            "$sanitized.litertlm"
        }

        val totalSize = resolveFileSize(uri)
        val destFile = File(modelsDir, finalName)
        val tempFile = File(modelsDir, "$finalName.importing.tmp")
        if (tempFile.exists()) tempFile.delete()

        emit(ModelTransferState.InProgress("Importing $finalName", 0L, totalSize))

        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not open selected file.")

            inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    var lastEmitTime = 0L
                    while (true) {
                        if (!currentCoroutineContext().isActive) {
                            throw InterruptedException("Import cancelled")
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        copied += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmitTime >= 150L) {
                            emit(ModelTransferState.InProgress("Importing $finalName", copied, totalSize))
                            lastEmitTime = now
                        }
                    }
                    output.flush()
                }
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                throw IllegalStateException("Failed to save model file into internal storage.")
            }

            emit(
                ModelTransferState.Completed(
                    LocalModelFile(
                        fileName = destFile.name,
                        absolutePath = destFile.absolutePath,
                        sizeBytes = destFile.length()
                    )
                )
            )
        } catch (e: Exception) {
            tempFile.delete()
            emit(ModelTransferState.Failed(e.localizedMessage ?: "Model import failed"))
        }
    }.flowOn(Dispatchers.IO)

    fun downloadCuratedModel(item: CuratedModelItem): Flow<ModelTransferState> = flow {
        val availableBytes = runCatching { StatFs(modelsDir.absolutePath).availableBytes }.getOrDefault(Long.MAX_VALUE)
        if (availableBytes < item.expectedMinBytes) {
            val neededMb = item.expectedMinBytes / (1024 * 1024)
            val availMb = availableBytes / (1024 * 1024)
            emit(
                ModelTransferState.Failed(
                    "Not enough free storage for ${item.name} (needs ~$neededMb MB, $availMb MB free)."
                )
            )
            return@flow
        }

        val destFile = File(modelsDir, item.fileName)
        val tempFile = File(modelsDir, "${item.fileName}.downloading.tmp")
        if (tempFile.exists()) tempFile.delete()

        emit(ModelTransferState.InProgress("Downloading ${item.name}", 0L, -1L))

        try {
            val request = Request.Builder()
                .url(item.downloadUrl)
                .header("User-Agent", "Klubik-Android/1.0")
                .build()
            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                throw IllegalStateException("Download failed with HTTP ${response.code}")
            }

            val body = response.body ?: throw IllegalStateException("Empty response body")
            val totalBytes = body.contentLength()

            response.use {
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var downloaded = 0L
                        var lastEmitTime = 0L
                        while (true) {
                            if (!currentCoroutineContext().isActive) {
                                throw InterruptedException("Download cancelled")
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 150L) {
                                emit(
                                    ModelTransferState.InProgress(
                                        "Downloading ${item.name}",
                                        downloaded,
                                        totalBytes
                                    )
                                )
                                lastEmitTime = now
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (tempFile.length() <= 0L) {
                throw IllegalStateException("Downloaded file is empty.")
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                throw IllegalStateException("Could not finalize downloaded model file.")
            }

            emit(
                ModelTransferState.Completed(
                    LocalModelFile(
                        fileName = destFile.name,
                        absolutePath = destFile.absolutePath,
                        sizeBytes = destFile.length()
                    )
                )
            )
        } catch (e: Exception) {
            tempFile.delete()
            emit(ModelTransferState.Failed(e.localizedMessage ?: "Model download failed"))
        }
    }.flowOn(Dispatchers.IO)

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }

    private fun resolveFileSize(uri: Uri): Long {
        return context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0) cursor.getLong(idx) else -1L
            } else {
                -1L
            }
        } ?: -1L
    }
}
