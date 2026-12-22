package com.nobetci.ui.personalization

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nobetci.classification.PersonalizationAccuracyCalculator
import com.nobetci.domain.repository.GeriBildirimRepository
import kotlin.math.roundToInt

/**
 * NBT-021: Gerçek geri bildirim verilerinden hesaplanan
 * "Son 2 haftada doğruluk %X'ten %Y'ye çıktı" özetini gösteren Jetpack Compose UI bileşeni.
 */
@Composable
fun PersonalizationSummaryScreen(
    geriBildirimRepository: GeriBildirimRepository,
    modifier: Modifier = Modifier,
) {
    val feedbackList by geriBildirimRepository.tumGeriBildirimleriGozlemle()
        .collectAsState(initial = emptyList())

    val metrics = PersonalizationAccuracyCalculator.calculateMetrics(feedbackList)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Başlık
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "✨ Kişiselleştirme Etkisi",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (metrics.accuracyDeltaPercent >= 0) Color(0xFF065F46) else Color(0xFF991B1B))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    val sign = if (metrics.accuracyDeltaPercent >= 0) "+" else ""
                    Text(
                        text = "$sign${metrics.accuracyDeltaPercent.roundToInt()}%",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metrik Kartları (Başlangıç vs Mevcut Doğruluk)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Başlangıç Doğruluğu
                MetricCard(
                    title = "İlk Doğruluk",
                    value = "%${metrics.initialAccuracyPercent.roundToInt()}",
                    color = Color(0xFF64748B),
                    modifier = Modifier.weight(1f),
                )

                // Mevcut Doğruluk
                MetricCard(
                    title = "Mevcut Doğruluk",
                    value = "%${metrics.currentAccuracyPercent.roundToInt()}",
                    color = Color(0xFF10B981),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Detay İstatistikleri
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), shape = RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                StatRow(label = "📊 Toplam Geri Bildirim", value = "${metrics.totalFeedbackCount} adet")
                Spacer(modifier = Modifier.height(6.dp))
                StatRow(label = "👍 Onaylanan Sınıflandırma", value = "${metrics.totalApprovalsCount} adet")
                Spacer(modifier = Modifier.height(6.dp))
                StatRow(label = "✏️ Yapılan Düzeltme", value = "${metrics.totalCorrectionsCount} adet")
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Özet Cümle
            Text(
                text = metrics.summaryText,
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(Color(0xFF1E293B), shape = RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Column {
            Text(text = title, color = Color(0xFF94A3B8), fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = Color(0xFFCBD5E1), fontSize = 13.sp)
        Text(text = value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
