package com.nobetci.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.nobetci.classification.HibritOzetUretici
import com.nobetci.classification.OzetGruplayici
import com.nobetci.domain.HibritOzetSonucu
import com.nobetci.domain.repository.BildirimRepository
import com.nobetci.util.AppLauncherUtil
import kotlinx.coroutines.launch

/**
 * NBT-034 / UI Düzeltmesi: Günlük Özet Ekranı.
 * "Bülten Detayına Git" tüm bülten detaylarını genişletir.
 * Gruplardaki "Aç" butonu ilgili dış uygulamayı (WhatsApp, SBrowser vb.) cihazda başlatır.
 */
@Composable
fun GunlukOzetScreen(
    bildirimRepository: BildirimRepository,
    onNavigateTab: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val darkBackground = Color(0xFF0F172A)
    val blueColor = Color(0xFF3B82F6)
    val context = LocalContext.current

    var ozetSonuc by remember { mutableStateOf<HibritOzetSonucu?>(null) }
    var detayAcikMi by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            val tumBildirimler = bildirimRepository.tumBildirimleriGetir()
            val gruplayici = OzetGruplayici()
            val uretici = HibritOzetUretici()

            val bulten = gruplayici.grupla(tumBildirimler)
            ozetSonuc = uretici.ozetUret(bulten)
        }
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
            Text(
                text = "📰 Günlük Bildirim Bülteni",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Cihaz içi yapay zeka ile özetlenmiş halüsinasyonsuz bülten",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            val sonuc = ozetSonuc
            if (sonuc == null || sonuc.toplamBildirimSayisi == 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Bültende Gösterilecek Bildirim Yok",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Gün içerisinde biriken sosyal, bültensel ve sistem bildirimleriniz belirlenen özet saatlerinde burada derlenecektir.",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Ana Özet Kartı
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = sonuc.sablonBaslik,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(blueColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (sonuc.llmKullanildiMi) "LLM Hibrit" else "Deterministik Şablon",
                                            color = blueColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = sonuc.tamMetin,
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        detayAcikMi = !detayAcikMi
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = blueColor),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (detayAcikMi) "Detayları Gizle ▲" else "Bülten Detayına Git (Tümünü İncele) ➔",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Detaylı İnceleme Alanı (Genişletildiğinde Açılır)
                    item {
                        AnimatedVisibility(visible = detayAcikMi) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "🔍 Detaylı Bülten Akışı",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Bülten ID: ${sonuc.bultenId}\nToplam Uygulama: ${sonuc.toplamUygulamaSayisi}\nToplam Bildirim: ${sonuc.toplamBildirimSayisi}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { onNavigateTab("HAVUZ") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Bildirim Havuzunda Gör ➔", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Uygulama Bazlı Özet Kartları
                    items(sonuc.grupOzetleri) { grup ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${grup.grupBasligi} (${grup.bildirimSayisi} Bildirim)",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = grup.anlatiMetni,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Paket: ${grup.paketAdi}",
                                        color = Color(0xFF64748B),
                                        fontSize = 10.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Button(
                                    onClick = {
                                        AppLauncherUtil.launchAppByPackage(context, grup.paketAdi)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Aç ➔", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
