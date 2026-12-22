package com.nobetci.data.repository

import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaSonucu
import com.nobetci.domain.repository.BildirimRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class InMemoryBildirimRepository : BildirimRepository {
    private val items = MutableStateFlow<List<Pair<BildirimOlayi, SiniflandirmaSonucu>>>(emptyList())

    override suspend fun bildirimKaydet(
        olay: BildirimOlayi,
        sonuc: SiniflandirmaSonucu,
    ) {
        items.value = listOf(Pair(olay, sonuc)) + items.value
    }

    override fun tumBildirimleriGozlemle(): Flow<List<Pair<BildirimOlayi, SiniflandirmaSonucu>>> = items.asStateFlow()

    override suspend fun tumBildirimleriGetir(): List<Pair<BildirimOlayi, SiniflandirmaSonucu>> = items.value

    override suspend fun bildirimGetirById(id: String): Pair<BildirimOlayi, SiniflandirmaSonucu>? =
        items.value.find {
            it.first.id == id
        }

    override suspend fun kategoriyeGoreGetir(kategori: Kategori): List<Pair<BildirimOlayi, SiniflandirmaSonucu>> =
        items.value.filter {
            it.second.kategori == kategori
        }

    override suspend fun bildirimSil(id: String) {
        items.value = items.value.filterNot { it.first.id == id }
    }

    override suspend fun tumBildirimleriSil() {
        items.value = emptyList()
    }
}
