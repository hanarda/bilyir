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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nobetci.domain.repository.BildirimRepository
import com.nobetci.domain.repository.GeriBildirimRepository
import com.nobetci.domain.repository.VipRepository
import com.nobetci.ui.feedback.FeedbackViewModel
import com.nobetci.ui.feedback.NotificationCardWithFeedback
import com.nobetci.ui.personalization.PersonalizationSummaryScreen
import com.nobetci.ui.vip.VipManagementScreen
import kotlinx.coroutines.launch

@Composable
fun MainDashboardScreen(
    bildirimRepository: BildirimRepository,
    geriBildirimRepository: GeriBildirimRepository,
    vipRepository: VipRepository,
    feedbackViewModel: FeedbackViewModel = FeedbackViewModel(geriBildirimRepository),
    modifier: Modifier = Modifier,
) {
    val darkBackground = Color(0xFF0F172A)
    val cardBackground = Color(0xFF1E293B)
    val emeraldGreen = Color(0xFF10B981)

    val notificationList by bildirimRepository.tumBildirimleriGozlemle()
        .collectAsState(initial = emptyList())

    val coroutineScope = rememberCoroutineScope()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = darkBackground,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            // Üst Header Alanı
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "⚡ Nöbetçi",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Bildirim Zekası & VIP Güvenlik Ağı",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                        )
                    }

                    // Canlı Çalışıyor Rozeti
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(emeraldGreen.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(emeraldGreen)
                                    .padding(4.dp),
                            )
                            Text(
                                text = " Aktif",
                                color = emeraldGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }

            // NBT-022: VIP Yönetim Ekranı
            item {
                VipManagementScreen(
                    vipRepository = vipRepository,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Kişiselleştirme Rapor Kartı (NBT-021)
            item {
                PersonalizationSummaryScreen(
                    geriBildirimRepository = geriBildirimRepository,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Bildirim Listesi Başlığı
            item {
                Text(
                    text = "🔔 İşlenen Bildirimler (${notificationList.size})",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            if (notificationList.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBackground),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Henüz İşlenen Bildirim Yok",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Cihazınıza yeni bir bildirim geldiğinde (WhatsApp, E-posta vb.) Nöbetçi tarafından otomatik yakalanıp burada sınıflandırılacaktır.",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = notificationList.asReversed(),
                    key = { it.first.id },
                ) { (olay, sonuc) ->
                    NotificationCardWithFeedback(
                        bildirimId = olay.id,
                        paketAdi = olay.paketAdi,
                        baslik = olay.baslik ?: "Bildirim (${olay.paketAdi})",
                        govde = if (!olay.govde.isNullOrBlank()) "${olay.govde}\n\n🤖 Gerekçe: ${sonuc.gerekce}" else "🤖 Gerekçe: ${sonuc.gerekce}",
                        orijinalKategori = sonuc.kategori,
                        onGeriBildirimGonder = { feedback ->
                            coroutineScope.launch {
                                feedbackViewModel.geriBildirimKaydet(feedback)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                    )
                }
            }
        }
    }
}
