package com.nobetci.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaSonucu
import com.nobetci.domain.repository.BildirimRepository
import com.nobetci.util.AppLauncherUtil
import com.nobetci.util.DateFormatterUtil
import kotlinx.coroutines.launch

/**
 * NBT-032 / UI İyileştirmesi: Bildirim Havuzu Ekranı.
 * Gelen bildirim başlığı, gönderen kişi, mesaj içeriği, tarih/saat ve AI gerekçesi eksiksiz gösterilir.
 */
@Composable
fun BildirimHavuzuScreen(
    bildirimRepository: BildirimRepository,
    modifier: Modifier = Modifier,
) {
    val darkBackground = Color(0xFF0F172A)
    val cardBackground = Color(0xFF1E293B)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val notificationList by bildirimRepository.tumBildirimleriGozlemle()
        .collectAsState(initial = emptyList())

    var seciliKategori by remember { mutableStateOf<Kategori?>(null) }
    var seciliOge by remember { mutableStateOf<Pair<BildirimOlayi, SiniflandirmaSonucu>?>(null) }
    var tumunuSilOnayDialogAcik by remember { mutableStateOf(false) }

    val filtrelenmisList = remember(notificationList, seciliKategori) {
        if (seciliKategori == null) notificationList
        else notificationList.filter { it.second.kategori == seciliKategori }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = darkBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📥 Bildirim Havuzu",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "İçeriği görmek veya doğrudan sohbete/uygulamaya gitmek için dokunun.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }

                if (notificationList.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { tumunuSilOnayDialogAcik = true },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444))
                    ) {
                        Text("🗑️ Tümünü Temizle", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Kategori Filtreleme Çipleri
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = seciliKategori == null,
                        onClick = { seciliKategori = null },
                        label = { Text("Tümü (${notificationList.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF3B82F6),
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(Kategori.entries.toTypedArray()) { kat ->
                    val count = notificationList.count { it.second.kategori == kat }
                    FilterChip(
                        selected = seciliKategori == kat,
                        onClick = { seciliKategori = if (seciliKategori == kat) null else kat },
                        label = { Text("${kat.name} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = getKategoriColor(kat),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filtrelenmisList.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardBackground),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Bu kategoride henüz bildirim bulunmuyor.",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = filtrelenmisList.asReversed(),
                        key = { it.first.id }
                    ) { (olay, sonuc) ->
                        BildirimOgesiKart(
                            olay = olay,
                            sonuc = sonuc,
                            onClick = { seciliOge = olay to sonuc },
                            onSilClick = {
                                coroutineScope.launch {
                                    bildirimRepository.bildirimSil(olay.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Tümünü Temizle Onay Modalı
    if (tumunuSilOnayDialogAcik) {
        AlertDialog(
            onDismissRequest = { tumunuSilOnayDialogAcik = false },
            containerColor = Color(0xFF1E293B),
            title = { Text("Tüm Havuzu Temizle?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Tüm bildirim geçmişiniz veritabanından kalıcı olarak silinecektir.", color = Color(0xFFCBD5E1)) },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            bildirimRepository.tumBildirimleriSil()
                            tumunuSilOnayDialogAcik = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Evet, Tümünü Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { tumunuSilOnayDialogAcik = false },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Vazgeç", color = Color(0xFF94A3B8))
                }
            }
        )
    }

    // Detay Dialog Modal
    val oge = seciliOge
    if (oge != null) {
        val (olay, sonuc) = oge
        val katColor = getKategoriColor(sonuc.kategori)
        val tarihStr = DateFormatterUtil.formatTimestamp(olay.zamanDamgasi)
        val govdeMetni = olay.govde

        AlertDialog(
            onDismissRequest = { seciliOge = null },
            containerColor = Color(0xFF1E293B),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = olay.baslik ?: olay.paketAdi,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Paket: ${olay.paketAdi} • $tarihStr",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(katColor.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(text = sonuc.kategori.name, color = katColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            },
            text = {
                Column {
                    if (!govdeMetni.isNullOrBlank()) {
                        Text(text = "💬 Bildirim İçeriği:", color = Color(0xFF3B82F6), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = govdeMetni, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Text(text = "🤖 Yapay Zeka Gerekçesi:", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = sonuc.gerekce, color = Color(0xFFCBD5E1), fontSize = 13.sp, lineHeight = 19.sp)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Sınıflandırma Katmanı: ${sonuc.hangiKatman.name}", color = Color(0xFF64748B), fontSize = 11.sp)
                    Text(text = "Güven Skoru: %${(sonuc.guvenSkoru * 100).toInt()}", color = Color(0xFF64748B), fontSize = 11.sp)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            AppLauncherUtil.launchAppByPackage(context, olay.paketAdi, bildirimId = olay.id)
                            seciliOge = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Sohbete / Uygulamaya Git ➔", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                bildirimRepository.bildirimSil(olay.id)
                                seciliOge = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("🗑️ Sil", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { seciliOge = null },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Kapat", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

@Composable
private fun BildirimOgesiKart(
    olay: BildirimOlayi,
    sonuc: SiniflandirmaSonucu,
    onClick: () -> Unit,
    onSilClick: () -> Unit,
) {
    val cardBackground = Color(0xFF1E293B)
    val katColor = getKategoriColor(sonuc.kategori)
    val tarihStr = DateFormatterUtil.formatTimestamp(olay.zamanDamgasi)
    val govdeMetni = olay.govde

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Başlık & Gönderen & Tarih
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = olay.baslik ?: olay.paketAdi,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = olay.paketAdi,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                        if (tarihStr.isNotEmpty()) {
                            Text(
                                text = " • $tarihStr",
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Kategori Rozeti
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(katColor.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = sonuc.kategori.name,
                            color = katColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Tekil Sil Butonu
                    Text(
                        text = "✕",
                        color = Color(0xFF94A3B8),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSilClick() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Gelen Bildirimin Metin İçeriği (Body)
            if (!govdeMetni.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = govdeMetni,
                    color = Color(0xFFE2E8F0),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // AI Gerekçesi
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .background(katColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Gerekçe: ${sonuc.gerekce}",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Katman: ${sonuc.hangiKatman.name}",
                    color = Color(0xFF64748B),
                    fontSize = 10.sp
                )
                Text(
                    text = "Sohbete / Uygulamaya Git ➔",
                    color = Color(0xFF3B82F6),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun getKategoriColor(kategori: Kategori): Color {
    return when (kategori) {
        Kategori.ACIL -> Color(0xFFEF4444)
        Kategori.FIRSAT -> Color(0xFFF59E0B)
        Kategori.BULTENSEL -> Color(0xFF3B82F6)
        Kategori.SOSYAL -> Color(0xFF10B981)
        Kategori.SISTEM -> Color(0xFF8B5CF6)
    }
}
