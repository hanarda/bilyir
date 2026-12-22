package com.nobetci.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.nobetci.domain.OzetZamanlayici
import java.util.concurrent.TimeUnit

/**
 * Android platformunda WorkManager ile özet zamanlamasını gerçekleştiren somut sınıf.
 */
class AndroidOzetZamanlayici(
    private val context: Context,
) : OzetZamanlayici {

    private val workManager by lazy { WorkManager.getInstance(context) }

    override fun ozetZamanla(saatAraligi: Int) {
        val aralik = saatAraligi.coerceAtLeast(1).toLong()
        val workRequest = PeriodicWorkRequestBuilder<OzetBultenWorker>(
            aralik, TimeUnit.HOURS
        ).build()

        workManager.enqueueUniquePeriodicWork(
            OzetBultenWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    override fun ozetZamanlamasiniIptalEt() {
        workManager.cancelUniqueWork(OzetBultenWorker.WORK_NAME)
    }

    override fun ozetZamanlamasiAktifMi(): Boolean {
        val workInfos = workManager.getWorkInfosForUniqueWork(OzetBultenWorker.WORK_NAME).get()
        return workInfos.any { !it.state.isFinished }
    }
}
