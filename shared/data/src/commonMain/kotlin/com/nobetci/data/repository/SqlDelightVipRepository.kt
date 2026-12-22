package com.nobetci.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.nobetci.data.db.NobetciDatabase
import com.nobetci.data.db.Vip_kisiler
import com.nobetci.domain.VipKisi
import com.nobetci.domain.VipTip
import com.nobetci.domain.repository.VipRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightVipRepository(
    private val database: NobetciDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : VipRepository {
    private val queries = database.vipKisiQueries

    override suspend fun vipEkle(vipKisi: VipKisi) {
        withContext(dispatcher) {
            queries.insertVip(
                id = vipKisi.id,
                ad = vipKisi.ad,
                paket_adi_veya_identifier = vipKisi.paketAdiVeyaIdentifier,
                tip = vipKisi.tip.name,
                eklendigi_zaman = vipKisi.eklendigiZaman,
                aktif_mi = if (vipKisi.aktifMi) 1 else 0,
            )
        }
    }

    override fun tumVipKisileriGozlemle(): Flow<List<VipKisi>> =
        queries
            .selectAllVip()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomain() } }

    override suspend fun tumVipKisileriGetir(): List<VipKisi> =
        withContext(dispatcher) {
            queries.selectAllVip().executeAsList().map { it.toDomain() }
        }

    override suspend fun aktifVipKisileriGetir(): List<VipKisi> =
        withContext(dispatcher) {
            queries.selectActiveVip().executeAsList().map { it.toDomain() }
        }

    override suspend fun isVip(paketAdiVeyaIdentifier: String): Boolean =
        withContext(dispatcher) {
            queries.selectVipByIdentifier(paketAdiVeyaIdentifier).executeAsOneOrNull() != null
        }

    override suspend fun vipDurumGuncelle(
        id: String,
        aktifMi: Boolean,
    ) {
        withContext(dispatcher) {
            queries.updateVipStatus(aktif_mi = if (aktifMi) 1 else 0, id = id)
        }
    }

    override suspend fun vipSil(id: String) {
        withContext(dispatcher) {
            queries.deleteVipById(id)
        }
    }

    private fun Vip_kisiler.toDomain(): VipKisi =
        VipKisi(
            id = id,
            ad = ad,
            paketAdiVeyaIdentifier = paket_adi_veya_identifier,
            tip = VipTip.valueOf(tip),
            eklendigiZaman = eklendigi_zaman,
            aktifMi = aktif_mi == 1L,
        )
}
