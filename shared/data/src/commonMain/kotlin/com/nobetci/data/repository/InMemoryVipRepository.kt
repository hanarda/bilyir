package com.nobetci.data.repository

import com.nobetci.domain.VipKisi
import com.nobetci.domain.repository.VipRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class InMemoryVipRepository : VipRepository {
    private val items = MutableStateFlow<List<VipKisi>>(emptyList())

    override suspend fun vipEkle(vipKisi: VipKisi) {
        items.value = items.value.filterNot { it.id == vipKisi.id } + vipKisi
    }

    override fun tumVipKisileriGozlemle(): Flow<List<VipKisi>> = items.asStateFlow()

    override suspend fun tumVipKisileriGetir(): List<VipKisi> = items.value

    override suspend fun aktifVipKisileriGetir(): List<VipKisi> = items.value.filter { it.aktifMi }

    override suspend fun isVip(paketAdiVeyaIdentifier: String): Boolean =
        items.value.any {
            it.aktifMi && it.paketAdiVeyaIdentifier == paketAdiVeyaIdentifier
        }

    override suspend fun vipDurumGuncelle(
        id: String,
        aktifMi: Boolean,
    ) {
        items.value =
            items.value.map {
                if (it.id == id) it.copy(aktifMi = aktifMi) else it
            }
    }

    override suspend fun vipSil(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }
}
