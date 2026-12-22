package com.nobetci.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Epoch milisaniyesini okunabilir Türkçe tarih ve saat dizgesine (Örn: "27 Tem, 11:40") dönüştürür.
 */
object DateFormatterUtil {
    fun formatTimestamp(epochMs: Long): String {
        if (epochMs <= 0) return ""
        return try {
            val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale("tr", "TR"))
            sdf.format(Date(epochMs))
        } catch (e: Exception) {
            ""
        }
    }
}
