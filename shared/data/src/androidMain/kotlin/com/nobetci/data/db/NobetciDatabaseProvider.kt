package com.nobetci.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.nobetci.data.repository.SqlDelightBildirimRepository
import com.nobetci.data.repository.SqlDelightGeriBildirimRepository
import com.nobetci.data.repository.SqlDelightKuralRepository
import com.nobetci.data.repository.SqlDelightVipRepository

object NobetciDatabaseProvider {
    @Volatile
    private var instance: NobetciDatabase? = null

    fun getDatabase(context: Context): NobetciDatabase {
        return instance ?: synchronized(this) {
            instance ?: createDatabase(context.applicationContext).also { instance = it }
        }
    }

    private fun createDatabase(context: Context): NobetciDatabase {
        val driver =
            AndroidSqliteDriver(
                schema = NobetciDatabase.Schema,
                context = context,
                name = "nobetci.db",
                callback = object : AndroidSqliteDriver.Callback(NobetciDatabase.Schema) {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        try {
                            db.execSQL("ALTER TABLE bildirim_gecmisi ADD COLUMN baslik TEXT;")
                        } catch (_: Exception) {}
                        try {
                            db.execSQL("ALTER TABLE bildirim_gecmisi ADD COLUMN govde TEXT;")
                        } catch (_: Exception) {}
                    }
                }
            )
        return NobetciDatabase(driver)
    }

    fun getBildirimRepository(context: Context): SqlDelightBildirimRepository =
        SqlDelightBildirimRepository(getDatabase(context))

    fun getGeriBildirimRepository(context: Context): SqlDelightGeriBildirimRepository =
        SqlDelightGeriBildirimRepository(getDatabase(context))

    fun getVipRepository(context: Context): SqlDelightVipRepository =
        SqlDelightVipRepository(getDatabase(context))

    fun getKuralRepository(context: Context): SqlDelightKuralRepository =
        SqlDelightKuralRepository(getDatabase(context))
}
