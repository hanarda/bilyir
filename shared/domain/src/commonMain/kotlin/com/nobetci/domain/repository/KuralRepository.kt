package com.nobetci.domain.repository

import com.nobetci.domain.AcilDurumKurali
import kotlinx.coroutines.flow.Flow

/**
 * Katman 1 Acil Durum Kuralları repository arayüzü.
 */
interface KuralRepository {
    /** Yeni bir acil durum kuralı ekler */
    suspend fun kuralEkle(kural: AcilDurumKurali)

    /** Tüm acil durum kurallarını reaktif olarak gözlemler */
    fun tumKurallariGozlemle(): Flow<List<AcilDurumKurali>>

    /** Tüm kuralları tek seferlik getirir */
    suspend fun tumKurallariGetir(): List<AcilDurumKurali>

    /** Sadece aktif olan kuralları getirir */
    suspend fun aktifKurallariGetir(): List<AcilDurumKurali>

    /** Kuralın aktiflik durumunu günceller */
    suspend fun kuralDurumGuncelle(
        id: String,
        aktifMi: Boolean,
    )

    /** Kuralı siler */
    suspend fun kuralSil(id: String)
}
