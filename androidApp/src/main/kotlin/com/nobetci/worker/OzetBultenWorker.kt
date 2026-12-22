package com.nobetci.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nobetci.classification.HibritOzetUretici
import com.nobetci.classification.OzetGruplayici
import com.nobetci.data.db.NobetciDatabaseProvider
import com.nobetci.data.repository.SqlDelightBildirimRepository

/**
 * NBT-028: Arka planda periyodik olarak özet bildirimini hazırlayan ve tetikleyen WorkManager görevi.
 */
class OzetBultenWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "OzetBultenWorker"
        const val WORK_NAME = "com.nobetci.worker.OzetBultenWorker"
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "OzetBultenWorker periyodik özetleme görevi başladı.")

        return try {
            val db = NobetciDatabaseProvider.getDatabase(applicationContext)
            val bildirimRepository = SqlDelightBildirimRepository(db)

            val tumKayıtlar = bildirimRepository.tumBildirimleriGetir()
            if (tumKayıtlar.isEmpty()) {
                Log.d(TAG, "İşlenecek bildirim bulunamadı, bülten atlanıyor.")
                return Result.success()
            }

            val gruplayici = OzetGruplayici()
            val uretici = HibritOzetUretici()

            val bulten = gruplayici.grupla(tumKayıtlar)
            val hibritSonuc = uretici.ozetUret(bulten)

            Log.i(TAG, "Özet bülteni üretildi: ${hibritSonuc.sablonBaslik} (${hibritSonuc.toplamBildirimSayisi} bildirim)")

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "OzetBultenWorker çalıştırma hatası", e)
            Result.retry()
        }
    }
}
