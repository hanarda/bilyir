package com.nobetci.domain.repository

import com.nobetci.domain.KullaniciGeriBildirimi
import kotlinx.coroutines.flow.Flow

/**
 * Kullanıcı geri bildirim kayıtları (ML döngüsü için) repository arayüzü.
 */
interface GeriBildirimRepository {
    /** Kullanıcı geri bildirimini kaydeder */
    suspend fun geriBildirimKaydet(geriBildirim: KullaniciGeriBildirimi)

    /** Tüm geri bildirimleri reaktif olarak gözlemler */
    fun tumGeriBildirimleriGozlemle(): Flow<List<KullaniciGeriBildirimi>>

    /** Tüm geri bildirim kayıtlarını getirir */
    suspend fun tumGeriBildirimleriGetir(): List<KullaniciGeriBildirimi>

    /** Geri bildirim kaydını siler */
    suspend fun geriBildirimSil(id: String)

    /** Tüm geri bildirim geçmişini siler */
    suspend fun tumGeriBildirimleriSil()
}
