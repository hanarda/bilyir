package com.nobetci.data.repository

import com.nobetci.domain.AcilDurumKurali
import com.nobetci.domain.repository.KuralRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class InMemoryKuralRepository : KuralRepository {
    private val items = MutableStateFlow<List<AcilDurumKurali>>(emptyList())

    override suspend fun kuralEkle(kural: AcilDurumKurali) {
        items.value = items.value.filterNot { it.id == kural.id } + kural
    }

    override fun tumKurallariGozlemle(): Flow<List<AcilDurumKurali>> = items.asStateFlow()

    override suspend fun tumKurallariGetir(): List<AcilDurumKurali> = items.value

    override suspend fun aktifKurallariGetir(): List<AcilDurumKurali> = items.value.filter { it.aktifMi }

    override suspend fun kuralDurumGuncelle(
        id: String,
        aktifMi: Boolean,
    ) {
        items.value =
            items.value.map {
                if (it.id == id) it.copy(aktifMi = aktifMi) else it
            }
    }

    override suspend fun kuralSil(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }
}
