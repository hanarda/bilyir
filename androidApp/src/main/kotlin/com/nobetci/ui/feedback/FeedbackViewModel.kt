package com.nobetci.ui.feedback

import com.nobetci.domain.KullaniciGeriBildirimi
import com.nobetci.domain.repository.GeriBildirimRepository
import kotlinx.coroutines.flow.Flow

/**
 * NBT-019: Geri bildirim bileşeni için ViewModel / iş mantığı yöneticisi.
 */
class FeedbackViewModel(
    private val geriBildirimRepository: GeriBildirimRepository,
) {
    val tumGeriBildirimler: Flow<List<KullaniciGeriBildirimi>> =
        geriBildirimRepository.tumGeriBildirimleriGozlemle()

    suspend fun geriBildirimKaydet(geriBildirim: KullaniciGeriBildirimi) {
        geriBildirimRepository.geriBildirimKaydet(geriBildirim)
    }

    suspend fun tumGeriBildirimleriGetir(): List<KullaniciGeriBildirimi> =
        geriBildirimRepository.tumGeriBildirimleriGetir()
}
