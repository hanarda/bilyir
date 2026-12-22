package com.nobetci.data.repository

import com.nobetci.domain.KullaniciGeriBildirimi
import com.nobetci.domain.repository.GeriBildirimRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class InMemoryGeriBildirimRepository : GeriBildirimRepository {
    private val items = MutableStateFlow<List<KullaniciGeriBildirimi>>(emptyList())

    override suspend fun geriBildirimKaydet(geriBildirim: KullaniciGeriBildirimi) {
        items.value = listOf(geriBildirim) + items.value
    }

    override fun tumGeriBildirimleriGozlemle(): Flow<List<KullaniciGeriBildirimi>> = items.asStateFlow()

    override suspend fun tumGeriBildirimleriGetir(): List<KullaniciGeriBildirimi> = items.value

    override suspend fun geriBildirimSil(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun tumGeriBildirimleriSil() {
        items.value = emptyList()
    }
}
