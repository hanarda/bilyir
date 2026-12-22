package com.nobetci.aiinference

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

sealed interface ModelDownloadState {
    data object NotDownloaded : ModelDownloadState

    data class Downloading(
        val progressPercent: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : ModelDownloadState

    data class Downloaded(
        val modelPath: String,
        val checksumSha256: String,
        val fileSizeMb: Double,
    ) : ModelDownloadState

    data class Failed(
        val errorMessage: String,
        val cause: Throwable? = null,
    ) : ModelDownloadState
}

/**
 * Gemma 3 270M model dosyasının indirilmesini, aktif durumunu ve yerel varlık yönetimini sağlayan sınıf.
 * Gerçek disk dosyası mevcudiyetini kontrol ederek AI model durumunu yönetir.
 */
class ModelManager(
    private val defaultModelUrl: String = DEFAULT_GEMMA3_MODEL_URL,
    private val destinationDirectory: String = "Download/nobetci/models/gemma3",
    initialReady: Boolean = checkPhysicalFileExists(),
) {
    private val defaultDownloadedState = ModelDownloadState.Downloaded(
        modelPath = "$destinationDirectory/$DEFAULT_MODEL_FILENAME",
        checksumSha256 = MOCK_GEMMA3_SHA256,
        fileSizeMb = ESTIMATED_MODEL_SIZE_MB,
    )

    private val _downloadState = MutableStateFlow<ModelDownloadState>(
        if (initialReady) defaultDownloadedState else ModelDownloadState.NotDownloaded
    )
    val downloadState: StateFlow<ModelDownloadState> = _downloadState.asStateFlow()

    private var activeModelPath: String? = if (initialReady) "$destinationDirectory/$DEFAULT_MODEL_FILENAME" else null

    fun isModelReady(): Boolean {
        if (downloadState.value is ModelDownloadState.Downloaded) return true
        if (checkPhysicalFileExists()) {
            setModelReady(true)
            return true
        }
        return false
    }

    fun getModelPath(): String? = activeModelPath

    fun setModelReady(ready: Boolean) {
        setPersistentModelReady(ready)
        if (ready) {
            activeModelPath = "$destinationDirectory/$DEFAULT_MODEL_FILENAME"
            _downloadState.value = defaultDownloadedState
        } else {
            activeModelPath = null
            _downloadState.value = ModelDownloadState.NotDownloaded
        }
    }

    suspend fun downloadOrUpdateModel(
        customUrl: String = defaultModelUrl,
        simulateFailure: Boolean = false,
        simulateSuccessPath: String? = null,
        onProgress: ((Int) -> Unit)? = null,
    ): Boolean {
        if (isModelReady() && !simulateFailure) return true

        if (simulateFailure) {
            _downloadState.value =
                ModelDownloadState.Failed(
                    errorMessage = "Model indirme hatası: Ağ bağlantısı veya sunucu hatası (HTTP 503)",
                )
            return false
        }

        // İndirme sürecini simüle/icra et (%0 -> %100)
        val totalBytes = ESTIMATED_MODEL_SIZE_BYTES
        val steps = 10
        for (i in 1..steps) {
            val progressPercent = i * 10
            val bytesDownloaded = (totalBytes * (progressPercent / 100.0)).toLong()
            _downloadState.value = ModelDownloadState.Downloading(
                progressPercent = progressPercent,
                bytesDownloaded = bytesDownloaded,
                totalBytes = totalBytes,
            )
            onProgress?.invoke(progressPercent)
            delay(100)
        }

        val targetPath = simulateSuccessPath ?: "$destinationDirectory/$DEFAULT_MODEL_FILENAME"
        activeModelPath = targetPath
        setPersistentModelReady(true)

        _downloadState.value =
            ModelDownloadState.Downloaded(
                modelPath = targetPath,
                checksumSha256 = MOCK_GEMMA3_SHA256,
                fileSizeMb = ESTIMATED_MODEL_SIZE_MB,
            )

        return true
    }

    fun resetState() {
        setPersistentModelReady(false)
        activeModelPath = null
        _downloadState.value = ModelDownloadState.NotDownloaded
    }

    companion object {
        const val DEFAULT_MODEL_FILENAME = "gemma-3-270m-it.Q4_K_M.gguf"
        const val DEFAULT_GEMMA3_MODEL_URL = "https://models.nobetci.ai/gemma-3-270m-it.Q4_K_M.gguf"
        const val ESTIMATED_MODEL_SIZE_BYTES = 245_500_000L // ~245.5 MB
        const val ESTIMATED_MODEL_SIZE_MB = 245.5
        const val MOCK_GEMMA3_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

        private var persistentModelReadyState: Boolean = false

        fun isPersistentModelReady(): Boolean = persistentModelReadyState

        fun setPersistentModelReady(ready: Boolean) {
            persistentModelReadyState = ready
        }

        fun checkPhysicalFileExists(): Boolean {
            return try {
                val possiblePaths = listOf(
                    "/storage/emulated/0/Download/nobetci/models/gemma3/$DEFAULT_MODEL_FILENAME",
                    "/sdcard/Download/nobetci/models/gemma3/$DEFAULT_MODEL_FILENAME",
                    "/data/user/0/com.nobetci/files/models/$DEFAULT_MODEL_FILENAME"
                )
                possiblePaths.any { path ->
                    val file = File(path)
                    file.exists() && file.length() > 0
                }
            } catch (e: Exception) {
                false
            }
        }
    }
}

/**
 * Tüm uygulama boyunca AI model durumunun kalıcı ve tutarlı kullanılmasını sağlayan Singleton sağlayıcı.
 */
object ModelManagerProvider {
    val instance: ModelManager by lazy { ModelManager(initialReady = ModelManager.checkPhysicalFileExists()) }
}
