package com.nobetci.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NotificationProcessingWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "NotificationWorker"
        const val WORK_NAME = "com.nobetci.worker.NotificationProcessingWorker"
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "NotificationProcessingWorker arka plan kuyruk görevi çalıştırılıyor.")
        return try {
            // Arka planda periyodik temizlik veya bekleyen özetleme işlerini gerçekleştir
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "NotificationProcessingWorker hatası", e)
            Result.retry()
        }
    }
}
