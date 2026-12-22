package com.nobetci.rulesengine

import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.HashUtil
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.SiniflandirmaSonucu
import com.nobetci.domain.currentTimeMillis
import com.nobetci.domain.repository.KuralRepository
import com.nobetci.domain.repository.VipRepository

/**
 * Katman 1 — VIP ve Acil Durum Kural Motoru.
 *
 * Performans hedefi: < 2 ms (VIP için ~0ms).
 * Amacı: VIP kişilerden veya acil durum kurallarından gelen kritik bildirimleri
 * LLM çalıştırmadan anında "ACIL" kategorisi olarak işaretleyip kullanıcının dikkatine sunmaktır.
 */
class Katman1AcilKuralEngine(
    private val vipRepository: VipRepository,
    private val kuralRepository: KuralRepository,
) {
    /**
     * Ham bildirim metni (veya başlık/gövde) ve bildirim olayı ile Katman 1 değerlendirmesi yapar.
     *
     * @param rawTitle Ham bildirim başlığı
     * @param rawBody Ham bildirim gövdesi
     * @param olay Hash'lenmiş ve işlenmiş BildirimOlayi
     * @return Eşleşme varsa [SiniflandirmaSonucu], aksi halde Katman 2'ye devretmek için `null`
     */
    suspend fun degerlendir(
        rawTitle: String,
        rawBody: String,
        olay: BildirimOlayi,
    ): SiniflandirmaSonucu? {
        val startTime = currentTimeMillis()

        // 1. VIP Kontrolü (Paket Adı, Gönderen Hash veya Başlık/İsim Eşleşmesi)
        val activeVipList = vipRepository.aktifVipKisileriGetir()
        if (activeVipList.isNotEmpty()) {
            val matchedVip =
                activeVipList.firstOrNull { vip ->
                    val id = vip.paketAdiVeyaIdentifier
                    val isPkgMatch = olay.paketAdi.equals(id, ignoreCase = true)
                    val isSenderMatch =
                        olay.gonderenHash != null &&
                            olay.gonderenHash.equals(id, ignoreCase = true)
                    val isTitleMatch =
                        rawTitle.isNotBlank() &&
                            (
                                rawTitle.equals(vip.ad, ignoreCase = true) ||
                                    rawTitle.equals(id, ignoreCase = true) ||
                                    HashUtil.normalizeTurkish(rawTitle).contains(HashUtil.normalizeTurkish(vip.ad))
                            )
                    isPkgMatch || isSenderMatch || isTitleMatch
                }

            if (matchedVip != null) {
                return SiniflandirmaSonucu(
                    bildirimId = olay.id,
                    kategori = Kategori.ACIL,
                    guvenSkoru = 1.0f,
                    gerekce = "VIP kayıt eşleşti: ${matchedVip.ad} (${matchedVip.paketAdiVeyaIdentifier})",
                    hangiKatman = SiniflandirmaKatmani.VIP_ACIL_KURALI,
                    islemSuresiMs = (currentTimeMillis() - startTime).coerceAtLeast(1L),
                )
            }
        }

        // 2. Özel Acil Durum Kuralları Kontrolü (Kullanıcının tanımladığı özel kurallar)
        val activeRules = kuralRepository.aktifKurallariGetir()
        if (activeRules.isNotEmpty()) {
            val combinedNormalizedText = HashUtil.normalizeTurkish("$rawTitle $rawBody")

            for (kural in activeRules) {
                if (kural.hedefPaketler.isNotEmpty() && !kural.hedefPaketler.contains(olay.paketAdi)) {
                    continue
                }

                val matchedKeyword =
                    kural.anahtarKelimeler.firstOrNull { keyword ->
                        val normalizedKeyword = HashUtil.normalizeTurkish(keyword.trim())
                        normalizedKeyword.isNotEmpty() && combinedNormalizedText.contains(normalizedKeyword)
                    }

                if (matchedKeyword != null) {
                    return SiniflandirmaSonucu(
                        bildirimId = olay.id,
                        kategori = Kategori.ACIL,
                        guvenSkoru = 1.0f,
                        gerekce = "Acil durum kuralı eşleşti: '${kural.kuralAdi}' (Anahtar: '$matchedKeyword')",
                        hangiKatman = SiniflandirmaKatmani.VIP_ACIL_KURALI,
                        islemSuresiMs = (currentTimeMillis() - startTime).coerceAtLeast(1L),
                    )
                }
            }
        }

        // 3. TIER 1 Yerleşik Acil Durum Dil Kalıbı Ön-Filtresi (NBT-023 / NBT-023b)
        if (EmergencyMatcher.isTier1Emergency(rawTitle, rawBody)) {
            return SiniflandirmaSonucu(
                bildirimId = olay.id,
                kategori = Kategori.ACIL,
                guvenSkoru = 1.0f,
                gerekce = "Acil Durum Ön-Filtresi eşleşti (Hayat Güvenliği / Kriz İkazı)",
                hangiKatman = SiniflandirmaKatmani.VIP_ACIL_KURALI,
                islemSuresiMs = (currentTimeMillis() - startTime).coerceAtLeast(1L),
            )
        }

        return null
    }
}
