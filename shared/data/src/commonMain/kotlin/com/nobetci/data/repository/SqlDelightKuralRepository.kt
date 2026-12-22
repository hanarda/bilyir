package com.nobetci.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.nobetci.data.db.Acil_kurallar
import com.nobetci.data.db.NobetciDatabase
import com.nobetci.domain.AcilDurumKurali
import com.nobetci.domain.repository.KuralRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightKuralRepository(
    private val database: NobetciDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : KuralRepository {
    private val queries = database.acilDurumKuraliQueries

    override suspend fun kuralEkle(kural: AcilDurumKurali) {
        withContext(dispatcher) {
            queries.insertKural(
                id = kural.id,
                kural_adi = kural.kuralAdi,
                anahtar_kelimeler = kural.anahtarKelimeler.joinToString(","),
                hedef_paketler = kural.hedefPaketler.joinToString(","),
                aktif_mi = if (kural.aktifMi) 1 else 0,
                olusturulma_zamani = kural.olusturulmaZamani,
            )
        }
    }

    override fun tumKurallariGozlemle(): Flow<List<AcilDurumKurali>> =
        queries
            .selectAllKurallar()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomain() } }

    override suspend fun tumKurallariGetir(): List<AcilDurumKurali> =
        withContext(dispatcher) {
            queries.selectAllKurallar().executeAsList().map { it.toDomain() }
        }

    override suspend fun aktifKurallariGetir(): List<AcilDurumKurali> =
        withContext(dispatcher) {
            queries.selectActiveKurallar().executeAsList().map { it.toDomain() }
        }

    override suspend fun kuralDurumGuncelle(
        id: String,
        aktifMi: Boolean,
    ) {
        withContext(dispatcher) {
            queries.updateKuralStatus(aktif_mi = if (aktifMi) 1 else 0, id = id)
        }
    }

    override suspend fun kuralSil(id: String) {
        withContext(dispatcher) {
            queries.deleteKuralById(id)
        }
    }

    private fun Acil_kurallar.toDomain(): AcilDurumKurali =
        AcilDurumKurali(
            id = id,
            kuralAdi = kural_adi,
            anahtarKelimeler = if (anahtar_kelimeler.isBlank()) emptyList() else anahtar_kelimeler.split(","),
            hedefPaketler = if (hedef_paketler.isBlank()) emptyList() else hedef_paketler.split(","),
            aktifMi = aktif_mi == 1L,
            olusturulmaZamani = olusturulma_zamani,
        )
}
