package com.nobetci.domain.repository

import com.nobetci.domain.VipKisi
import kotlinx.coroutines.flow.Flow

/**
 * VIP kişi ve uygulama yönetimi repository arayüzü.
 */
interface VipRepository {
    /** Yeni bir VIP kayıt ekler */
    suspend fun vipEkle(vipKisi: VipKisi)

    /** Tüm VIP kayıtları reaktif olarak gözlemler */
    fun tumVipKisileriGozlemle(): Flow<List<VipKisi>>

    /** Tüm VIP kayıtları tek seferlik getirir */
    suspend fun tumVipKisileriGetir(): List<VipKisi>

    /** Sadece aktif olan VIP kayıtları getirir */
    suspend fun aktifVipKisileriGetir(): List<VipKisi>

    /** Verilen paket adı veya kişi identifier'ının aktif bir VIP olup olmadığını kontrol eder */
    suspend fun isVip(paketAdiVeyaIdentifier: String): Boolean

    /** VIP kaydının aktiflik durumunu günceller */
    suspend fun vipDurumGuncelle(
        id: String,
        aktifMi: Boolean,
    )

    /** VIP kaydını siler */
    suspend fun vipSil(id: String)
}
