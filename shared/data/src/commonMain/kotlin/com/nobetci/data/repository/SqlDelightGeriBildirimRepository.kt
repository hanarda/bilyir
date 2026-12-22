package com.nobetci.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.nobetci.data.db.Kullanici_tercihleri
import com.nobetci.data.db.NobetciDatabase
import com.nobetci.domain.Kategori
import com.nobetci.domain.KullaniciGeriBildirimi
import com.nobetci.domain.repository.GeriBildirimRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightGeriBildirimRepository(
    private val database: NobetciDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : GeriBildirimRepository {
    private val queries = database.kullaniciTercihiQueries

    override suspend fun geriBildirimKaydet(geriBildirim: KullaniciGeriBildirimi) {
        withContext(dispatcher) {
            queries.insertGeriBildirim(
                id = geriBildirim.id,
                bildirim_id = geriBildirim.bildirimId,
                orijinal_kategori = geriBildirim.orijinalKategori.name,
                duzeltilen_kategori = geriBildirim.duzeltilenKategori.name,
                zaman_damgasi = geriBildirim.zamanDamgasi,
                not_metni = geriBildirim.not,
            )
        }
    }

    override fun tumGeriBildirimleriGozlemle(): Flow<List<KullaniciGeriBildirimi>> =
        queries
            .selectAllGeriBildirim()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomain() } }

    override suspend fun tumGeriBildirimleriGetir(): List<KullaniciGeriBildirimi> =
        withContext(dispatcher) {
            queries.selectAllGeriBildirim().executeAsList().map { it.toDomain() }
        }

    override suspend fun geriBildirimSil(id: String) {
        withContext(dispatcher) {
            queries.deleteGeriBildirimById(id)
        }
    }

    override suspend fun tumGeriBildirimleriSil() {
        withContext(dispatcher) {
            queries.deleteAllGeriBildirim()
        }
    }

    private fun Kullanici_tercihleri.toDomain(): KullaniciGeriBildirimi =
        KullaniciGeriBildirimi(
            id = id,
            bildirimId = bildirim_id,
            orijinalKategori = Kategori.valueOf(orijinal_kategori),
            duzeltilenKategori = Kategori.valueOf(duzeltilen_kategori),
            zamanDamgasi = zaman_damgasi,
            not = not_metni,
        )
}
