package com.nobetci.ui.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nobetci.domain.Kategori
import com.nobetci.domain.KullaniciGeriBildirimi

/**
 * NBT-019: Her bildirim kartında 👍/👎 + "düzelt" aksiyonu barındıran
 * ve GeriBildirimRepository'ye kayıt oluşturan Jetpack Compose UI bileşeni.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationCardWithFeedback(
    bildirimId: String,
    paketAdi: String,
    baslik: String,
    govde: String,
    orijinalKategori: Kategori,
    onGeriBildirimGonder: (KullaniciGeriBildirimi) -> Unit,
    modifier: Modifier = Modifier,
) {
    var feedbackSubmitted by remember { mutableStateOf(false) }
    var submittedCategory by remember { mutableStateOf<Kategori?>(null) }
    var isCorrectionPickerOpen by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(orijinalKategori) }
    var userNote by remember { mutableStateOf("") }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Başlık & Paket Adı
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = paketAdi,
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                CategoryBadge(kategori = submittedCategory ?: orijinalKategori)
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Bildirim İçeriği
            Text(
                text = baslik,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = govde,
                color = Color(0xFFCBD5E1),
                fontSize = 14.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Geri Bildirim Aksiyonları
            if (feedbackSubmitted) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF064E3B),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "✓ Geri bildiriminiz alındı, teşekkürler!",
                            color = Color(0xFF34D399),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Sınıflandırma doğru mu?",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp,
                    )

                    Row {
                        // 👍 Doğru (Thumbs Up)
                        IconButton(
                            onClick = {
                                val gb = KullaniciGeriBildirimi(
                                    id = "gb_${System.currentTimeMillis()}",
                                    bildirimId = bildirimId,
                                    orijinalKategori = orijinalKategori,
                                    duzeltilenKategori = orijinalKategori,
                                    zamanDamgasi = System.currentTimeMillis(),
                                )
                                submittedCategory = orijinalKategori
                                feedbackSubmitted = true
                                onGeriBildirimGonder(gb)
                            },
                        ) {
                            Text(text = "👍", fontSize = 18.sp)
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // 👎 / Düzelt (Thumbs Down & Fix)
                        Button(
                            onClick = { isCorrectionPickerOpen = !isCorrectionPickerOpen },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCorrectionPickerOpen) Color(0xFFDC2626) else Color(0xFF334155),
                            ),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = if (isCorrectionPickerOpen) "Vazgeç" else "👎 Düzelt",
                                color = Color.White,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                // Düzeltme Alanı (Inline Picker)
                AnimatedVisibility(visible = isCorrectionPickerOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .background(Color(0xFF0F172A), shape = RoundedCornerShape(8.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = "Doğru Kategoriyi Seçin:",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Kategori.entries.forEach { kat ->
                                val isSelected = kat == selectedCategory
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) Color(0xFF6366F1) else Color(0xFF1E293B))
                                        .clickable { selectedCategory = kat }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = kat.name,
                                        color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = userNote,
                            onValueChange = { userNote = it },
                            placeholder = { Text("Not ekleyin (opsiyonel)", color = Color(0xFF64748B), fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF6366F1),
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                            ),
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                val gb = KullaniciGeriBildirimi(
                                    id = "gb_${System.currentTimeMillis()}",
                                    bildirimId = bildirimId,
                                    orijinalKategori = orijinalKategori,
                                    duzeltilenKategori = selectedCategory,
                                    zamanDamgasi = System.currentTimeMillis(),
                                    not = userNote.ifBlank { null },
                                )
                                submittedCategory = selectedCategory
                                feedbackSubmitted = true
                                isCorrectionPickerOpen = false
                                onGeriBildirimGonder(gb)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(text = "Geri Bildirimi Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBadge(kategori: Kategori) {
    val (bgColor, textColor) = when (kategori) {
        Kategori.ACIL -> Color(0xFF991B1B) to Color(0xFFFCA5A5)
        Kategori.FIRSAT -> Color(0xFF065F46) to Color(0xFF6EE7B7)
        Kategori.SOSYAL -> Color(0xFF1E40AF) to Color(0xFF93C5FD)
        Kategori.SISTEM -> Color(0xFF374151) to Color(0xFFD1D5DB)
        Kategori.BULTENSEL -> Color(0xFF854D0E) to Color(0xFFFDE047)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = kategori.name,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
