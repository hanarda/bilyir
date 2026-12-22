package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * NBT-031: iOS Focus Filters (Odak Filtreleri) ve Shortcuts (Kestirmeler) entegrasyon köprüsü.
 *
 * ⚠️ APP STORE GİZLİLİK ŞARTI:
 * Bu modül ve sınıflar ASLA "bildirim içeriğini okur" gibi ifadeler taşımaz.
 * Tüm Odak Filtresi eşleşmeleri cihaz üzerinde (on-device) bağlamsal enum dönüşümü şeklinde yürütülür.
 */
@Serializable
data class IosFocusFilterState(
    val focusIdentifier: String?,
    val isEnabled: Boolean = true,
    val filterName: String? = null,
)

object IosFocusFilterBridge {

    /**
     * iOS Focus Filter identifier değerini Nöbetçi BaglamDurumu enum değerine dönüştürür.
     */
    fun mapFocusIdentifierToBaglam(focusIdentifier: String?, isEnabled: Boolean = true): BaglamDurumu {
        if (!isEnabled || focusIdentifier.isNullOrBlank()) {
            return BaglamDurumu.SERBEST
        }

        val normalized = focusIdentifier.lowercase().trim()

        return when {
            normalized.contains("driving") || normalized.contains("surus") || normalized.contains("carplay") -> {
                BaglamDurumu.SURUS
            }
            normalized.contains("meeting") || normalized.contains("toplanti") || normalized.contains("calendar") -> {
                BaglamDurumu.TOPLANTI
            }
            normalized.contains("work") || normalized.contains("is") ||
                normalized.contains("sleep") || normalized.contains("uyku") ||
                normalized.contains("gaming") || normalized.contains("oyun") ||
                normalized.contains("reading") || normalized.contains("okuma") ||
                normalized.contains("focus") || normalized.contains("odak") -> {
                BaglamDurumu.ODAKLANMIS
            }
            else -> BaglamDurumu.SERBEST
        }
    }
}
