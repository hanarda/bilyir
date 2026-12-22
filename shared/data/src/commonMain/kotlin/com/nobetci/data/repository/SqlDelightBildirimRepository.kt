package com.nobetci.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.nobetci.data.db.Bildirim_gecmisi
import com.nobetci.data.db.NobetciDatabase
import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.SiniflandirmaSonucu
import com.nobetci.domain.repository.BildirimRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightBildirimRepository(
    private val database: NobetciDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : BildirimRepository {
    private val queries = database.bildirimGecmisiQueries

    override suspend fun bildirimKaydet(
        olay: BildirimOlayi,
        sonuc: SiniflandirmaSonucu,
    ) {
        withContext(dispatcher) {
            queries.insertBildirim(
                id = olay.id,
                paket_adi = olay.paketAdi,
                baslik_hash = olay.baslikHash,
                govde_hash = olay.govdeHash,
                metin_uzunlugu = olay.metinUzunlugu.toLong(),
                zaman_damgasi = olay.zamanDamgasi,
                yerel_kategori = olay.yerelKategori,
                oncelik_seviyesi = olay.oncelikSeviyesi.toLong(),
                gonderen_hash = olay.gonderenHash,
                atanan_kategori = sonuc.kategori.name,
                guven_skoru = sonuc.guvenSkoru.toDouble(),
                gerekce = sonuc.gerekce,
                hangi_katman = sonuc.hangiKatman.name,
                islem_suresi_ms = sonuc.islemSuresiMs,
                baslik = olay.baslik,
                govde = olay.govde,
            )
        }
    }

    override fun tumBildirimleriGozlemle(): Flow<List<Pair<BildirimOlayi, SiniflandirmaSonucu>>> =
        queries
            .selectAll()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainPair() } }

    override suspend fun tumBildirimleriGetir(): List<Pair<BildirimOlayi, SiniflandirmaSonucu>> =
        withContext(dispatcher) {
            queries.selectAll().executeAsList().map { it.toDomainPair() }
        }

    override suspend fun bildirimGetirById(id: String): Pair<BildirimOlayi, SiniflandirmaSonucu>? =
        withContext(dispatcher) {
            queries.selectById(id).executeAsOneOrNull()?.toDomainPair()
        }

    override suspend fun kategoriyeGoreGetir(kategori: Kategori): List<Pair<BildirimOlayi, SiniflandirmaSonucu>> =
        withContext(dispatcher) {
            queries.selectByKategori(kategori.name).executeAsList().map { it.toDomainPair() }
        }

    override suspend fun bildirimSil(id: String) {
        withContext(dispatcher) {
            queries.deleteById(id)
        }
    }

    override suspend fun tumBildirimleriSil() {
        withContext(dispatcher) {
            queries.deleteAll()
        }
    }

    private fun Bildirim_gecmisi.toDomainPair(): Pair<BildirimOlayi, SiniflandirmaSonucu> {
        val olay =
            BildirimOlayi(
                id = id,
                paketAdi = paket_adi,
                baslikHash = baslik_hash,
                govdeHash = govde_hash,
                metinUzunlugu = metin_uzunlugu.toInt(),
                zamanDamgasi = zaman_damgasi,
                yerelKategori = yerel_kategori,
                oncelikSeviyesi = oncelik_seviyesi.toInt(),
                gonderenHash = gonderen_hash,
                baslik = baslik,
                govde = govde,
            )
        val sonuc =
            SiniflandirmaSonucu(
                bildirimId = id,
                kategori = Kategori.valueOf(atanan_kategori),
                guvenSkoru = guven_skoru.toFloat(),
                gerekce = gerekce,
                hangiKatman = SiniflandirmaKatmani.valueOf(hangi_katman),
                islemSuresiMs = islem_suresi_ms,
            )
        return Pair(olay, sonuc)
    }
}
