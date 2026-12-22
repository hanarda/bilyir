package com.nobetci.ui.vip

import com.nobetci.domain.VipKisi
import com.nobetci.domain.VipTip
import com.nobetci.domain.repository.VipRepository
import kotlinx.coroutines.flow.Flow

class VipViewModel(
    private val vipRepository: VipRepository,
) {
    val tumVipKisiler: Flow<List<VipKisi>> = vipRepository.tumVipKisileriGozlemle()

    suspend fun vipEkle(ad: String, paketAdiVeyaIdentifier: String, tip: VipTip) {
        val yeniVip = VipKisi(
            id = "vip_${System.currentTimeMillis()}",
            ad = ad.trim(),
            paketAdiVeyaIdentifier = paketAdiVeyaIdentifier.trim(),
            tip = tip,
            eklendigiZaman = System.currentTimeMillis(),
            aktifMi = true,
        )
        vipRepository.vipEkle(yeniVip)
    }

    suspend fun vipDurumDegistir(id: String, mevcutAktif: Boolean) {
        vipRepository.vipDurumGuncelle(id, !mevcutAktif)
    }

    suspend fun vipSil(id: String) {
        vipRepository.vipSil(id)
    }
}
