package com.nobetci.domain.repository

import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaSonucu
import kotlinx.coroutines.flow.Flow

/**
 * Bildirim olayı ve sınıflandırma sonucu kayıt arayüzü.
 */
interface BildirimRepository {
    /** Yeni bir bildirim olayı ve onun sınıflandırma sonucunu kaydeder */
    suspend fun bildirimKaydet(
        olay: BildirimOlayi,
        sonuc: SiniflandirmaSonucu,
    )

    /** Tüm işlenmiş bildirimleri reaktif olarak gözlemler */
    fun tumBildirimleriGozlemle(): Flow<List<Pair<BildirimOlayi, SiniflandirmaSonucu>>>

    /** Tüm işlenmiş bildirimleri tek seferlik getirir */
    suspend fun tumBildirimleriGetir(): List<Pair<BildirimOlayi, SiniflandirmaSonucu>>

    /** ID'ye göre tek bir bildirimi getirir */
    suspend fun bildirimGetirById(id: String): Pair<BildirimOlayi, SiniflandirmaSonucu>?

    /** Belirli bir kategoriye ait bildirimleri getirir */
    suspend fun kategoriyeGoreGetir(kategori: Kategori): List<Pair<BildirimOlayi, SiniflandirmaSonucu>>

    /** Belirtilen bildirimi siler */
    suspend fun bildirimSil(id: String)

    /** Tüm bildirim geçmişini siler (Gizlilik: "Verileri Temizle") */
    suspend fun tumBildirimleriSil()
}
