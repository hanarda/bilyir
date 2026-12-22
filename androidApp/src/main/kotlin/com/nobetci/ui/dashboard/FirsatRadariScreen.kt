package com.nobetci.ui.dashboard

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
 * NBT-033 / UI Düzeltmesi: Fırsat Radarı Ekranı.
 * Fırsat başlığı, kampanya metni, tarih ve AI gerekçesi eksiksiz sunulur.
 */
@Composable
fun FirsatRadariScreen(
    bildirimRepository: BildirimRepository,
    modifier: Modifier = Modifier,
) {
    val darkBackground = Color(0xFF0F172A)
    val amberColor = Color(0xFFF59E0B)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val notificationList by bildirimRepository.tumBildirimleriGozlemle()
        .collectAsState(initial = emptyList())

    val firsatList = notificationList.filter {
        it.second.kategori == Kategori.FIRSAT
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🎯 Fırsat Radarı",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(amberColor.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${firsatList.size} Fırsat Yakalandı",
                        color = amberColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Text(
                text = "Yakalanan fırsat, kupon ve indirim bildirimleri.",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (firsatList.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Henüz Yakalanmış Aktif Fırsat Yok",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Cihazınıza gelen alışveriş, kampanya veya indirim bildirimleri otomatik taranıp Fırsat Radarı'na eklenecektir.",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(
                        items = firsatList.asReversed(),
                        key = { it.first.id }
                    ) { (olay, sonuc) ->
                        FirsatKartOgesi(
                            olay = olay,
                            sonuc = sonuc,
                            onFirsataGitClick = {
                                AppLauncherUtil.launchAppByPackage(context, olay.paketAdi, bildirimId = olay.id)
                            },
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
}

@Composable
private fun FirsatKartOgesi(
    olay: BildirimOlayi,
    sonuc: SiniflandirmaSonucu,
    onFirsataGitClick: () -> Unit,
    onSilClick: () -> Unit,
) {
    val cardBackground = Color(0xFF1E293B)
    val amberColor = Color(0xFFF59E0B)
    val tarihStr = DateFormatterUtil.formatTimestamp(olay.zamanDamgasi)
    val govdeMetni = olay.govde

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Başlık & Paket & Tarih
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = olay.baslik ?: olay.paketAdi,
                        color = amberColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${olay.paketAdi} • $tarihStr",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }

                Text(
                    text = "%${(sonuc.guvenSkoru * 100).toInt()} Güven",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
            }

            // Gövde Metni
            if (!govdeMetni.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = govdeMetni,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // AI Gerekçe Detayı
            Text(
                text = "Gerekçe: ${sonuc.gerekce}",
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onFirsataGitClick,
                    colors = ButtonDefaults.buttonColors(containerColor = amberColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Fırsata Git ➔", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onSilClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🗑️ Sil", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
