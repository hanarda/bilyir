package com.nobetci.ui.onboarding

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.nobetci.util.PermissionUtil

@Composable
fun OnboardingScreen(
    onContinueClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isPermissionGranted by remember { mutableStateOf(PermissionUtil.isNotificationAccessGranted(context)) }

    // Kullanıcı Ayarlar ekranından geri döndüğünde izin durumunu anlık olarak güncelle
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isPermissionGranted = PermissionUtil.isNotificationAccessGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val darkBackground = Color(0xFF0F172A)
    val cardBackground = Color(0xFF1E293B)
    val accentIndigo = Color(0xFF6366F1)
    val emeraldGreen = Color(0xFF10B981)
    val warningRed = Color(0xFFEF4444)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = darkBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(32.dp))

                // Başlık & Logo Alanı
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(accentIndigo, Color(0xFF818CF8))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🛡️",
                        fontSize = 40.sp,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Nöbetçi'ye Hoş Geldiniz",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Gizlilik öncelikli, akıllı bildirim asistanınız.",
                    color = Color(0xFF94A3B8),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(32.dp))

                // İzin Durum Kartı
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBackground),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bildirim Erişim İzni",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isPermissionGranted) {
                                    "Servis aktif ve bildirimleri işlemeye hazır."
                                } else {
                                    "Bildirimleri önceliklendirebilmek için izin gerekli."
                                },
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp,
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // İzin Rozeti (Status Badge)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isPermissionGranted) emeraldGreen.copy(alpha = 0.2f)
                                    else warningRed.copy(alpha = 0.2f)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isPermissionGranted) "🟢 Aktif" else "🔴 Gerekli",
                                color = if (isPermissionGranted) emeraldGreen else warningRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Gizlilik Güvenceleri Kartı
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBackground),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "🔒 Gizlilik Sözümüz",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        PrivacyFeatureRow(
                            icon = "📱",
                            title = "100% Cihaz İçi İşleme",
                            description = "Bildirimleriniz asla harici bir sunucuya gönderilmez."
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PrivacyFeatureRow(
                            icon = "🔑",
                            title = "Belirlenimci Hash Teknolojisi",
                            description = "Sadece SHA-256 hash'leri saklanır, ham metinler tutulmaz."
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PrivacyFeatureRow(
                            icon = "⚡",
                            title = "Anında Eylem (< 2 ms)",
                            description = "VIP ve Acil bildirimler anında filtreler."
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Buton Alanı
            Column(modifier = Modifier.fillMaxWidth()) {
                if (!isPermissionGranted) {
                    Button(
                        onClick = {
                            context.startActivity(PermissionUtil.getNotificationAccessSettingsIntent())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentIndigo),
                    ) {
                        Text(
                            text = "Bildirim İznini Etkinleştir",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                } else {
                    Button(
                        onClick = onContinueClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = emeraldGreen),
                    ) {
                        Text(
                            text = "Nöbetçi'yi Başlat",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyFeatureRow(
    icon: String,
    title: String,
    description: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(text = icon, fontSize = 18.sp, modifier = Modifier.padding(top = 2.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = description,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
            )
        }
    }
}
