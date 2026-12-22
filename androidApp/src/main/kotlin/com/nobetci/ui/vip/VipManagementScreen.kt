package com.nobetci.ui.vip

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.nobetci.domain.VipKisi
import com.nobetci.domain.VipTip
import com.nobetci.domain.repository.VipRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class InstalledAppInfo(
    val name: String,
    val packageName: String,
    val icon: Drawable?
)

@Composable
fun VipManagementScreen(
    vipRepository: VipRepository,
    viewModel: VipViewModel = VipViewModel(vipRepository),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val darkCard = Color(0xFF1E293B)
    val inputBackground = Color(0xFF0F172A)
    val amberGold = Color(0xFFF59E0B)

    val vipList by viewModel.tumVipKisiler.collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()

    var selectedTip by remember { mutableStateOf(VipTip.UYGULAMA) }
    var showAppPickerDialog by remember { mutableStateOf(false) }
    var showManualInput by remember { mutableStateOf(false) }
    var newAd by remember { mutableStateOf("") }
    var newIdentifier by remember { mutableStateOf("") }

    // Rehberden Kişi Seçici (Contact Picker Launcher)
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { contactUri: Uri? ->
        if (contactUri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val cursor = context.contentResolver.query(
                        contactUri,
                        arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                        null, null, null
                    )
                    cursor?.use { c ->
                        if (c.moveToFirst()) {
                            val nameIndex = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                            if (nameIndex != -1) {
                                val name = c.getString(nameIndex)
                                if (!name.isNullOrBlank()) {
                                    viewModel.vipEkle(ad = name, paketAdiVeyaIdentifier = name, tip = VipTip.KISI)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = darkCard),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Başlık
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "⭐", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VIP Güvenlik Ağı (${vipList.size})",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(amberGold.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "~0ms Anında Geç",
                        color = amberGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "VIP olarak eklenen uygulama ve kişilerden gelen bildirimler hiçbir sınıflandırma beklenmeden anında ACIL olarak ulaştırılır.",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Yeni VIP Ekle Formu
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(inputBackground)
                    .padding(12.dp),
            ) {
                Text(
                    text = "Yeni VIP Ekle",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))

                // VIP Tipi Seçimi (Uygulama vs Kişi)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { selectedTip = VipTip.UYGULAMA },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTip == VipTip.UYGULAMA) Color(0xFF6366F1) else Color(0xFF334155),
                        ),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("📱 Uygulama", fontSize = 12.sp, color = Color.White)
                    }

                    Button(
                        onClick = { selectedTip = VipTip.KISI },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTip == VipTip.KISI) Color(0xFF6366F1) else Color(0xFF334155),
                        ),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("👤 Kişi", fontSize = 12.sp, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Doğrudan Seçim Butonları
                if (selectedTip == VipTip.UYGULAMA) {
                    Button(
                        onClick = { showAppPickerDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("📱 Yüklü Uygulamalardan Seç", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { contactPickerLauncher.launch(null) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("👤 Rehberden Kişi Seç", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // İsteğe Bağlı Manuel Ekleme Seçeneği
                TextButton(
                    onClick = { showManualInput = !showManualInput },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = if (showManualInput) "▲ Manuel Girişi Gizle" else "▼ Manuel Olarak Gir",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                    )
                }

                if (showManualInput) {
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = newAd,
                        onValueChange = { newAd = it },
                        placeholder = { Text(if (selectedTip == VipTip.UYGULAMA) "Örn: Garanti BBVA" else "Örn: Anne / Eşim", color = Color(0xFF64748B), fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6366F1),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                        ),
                        singleLine = true,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = newIdentifier,
                        onValueChange = { newIdentifier = it },
                        placeholder = { Text(if (selectedTip == VipTip.UYGULAMA) "Paket adı (Örn: com.garanti.cepsubesi)" else "İsim / Tel no / Identifier", color = Color(0xFF64748B), fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF6366F1),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                        ),
                        singleLine = true,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (newAd.isNotBlank() && newIdentifier.isNotBlank()) {
                                coroutineScope.launch {
                                    viewModel.vipEkle(newAd, newIdentifier, selectedTip)
                                    newAd = ""
                                    newIdentifier = ""
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = amberGold),
                        shape = RoundedCornerShape(8.dp),
                        enabled = newAd.isNotBlank() && newIdentifier.isNotBlank(),
                    ) {
                        Text("⭐ Manuel VIP Ekle", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // VIP Listesi
            if (vipList.isEmpty()) {
                Text(
                    text = "Henüz tanımlı VIP kişi veya uygulama yok.",
                    color = Color(0xFF64748B),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                vipList.forEach { vip ->
                    VipItemRow(
                        vip = vip,
                        onToggleActive = {
                            coroutineScope.launch { viewModel.vipDurumDegistir(vip.id, vip.aktifMi) }
                        },
                        onDelete = {
                            coroutineScope.launch { viewModel.vipSil(vip.id) }
                        },
                    )
                }
            }
        }
    }

    // Uygulama Seçim Diyaloğu
    if (showAppPickerDialog) {
        InstalledAppsPickerDialog(
            context = context,
            onAppSelected = { selectedApp ->
                coroutineScope.launch {
                    viewModel.vipEkle(
                        ad = selectedApp.name,
                        paketAdiVeyaIdentifier = selectedApp.packageName,
                        tip = VipTip.UYGULAMA
                    )
                }
                showAppPickerDialog = false
            },
            onDismiss = { showAppPickerDialog = false }
        )
    }
}

@Composable
fun InstalledAppsPickerDialog(
    context: Context,
    onAppSelected: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    remember {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        val apps = resolveInfos.mapNotNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo.packageName
            if (pkg == context.packageName) return@mapNotNull null
            val name = resolveInfo.loadLabel(pm).toString()
            val icon = resolveInfo.loadIcon(pm)
            InstalledAppInfo(name = name, packageName = pkg, icon = icon)
        }.distinctBy { it.packageName }.sortedBy { it.name.lowercase() }
        
        installedApps = apps
        isLoading = false
    }

    val filteredApps = remember(searchQuery, installedApps) {
        val query = searchQuery.trim()
        if (query.isBlank()) {
            installedApps
        } else {
            installedApps
                .filter { app ->
                    app.name.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
                }
                .sortedWith(
                    compareBy<InstalledAppInfo> { app ->
                        when {
                            // 1. İsim doğrudan aranan harf/kelime ile başlıyorsa (Örn: "e" -> Enpara, E-Devlet) EN ÜSTTE
                            app.name.startsWith(query, ignoreCase = true) -> 0
                            // 2. Uygulama ismindeki kelimelerden biri aramayla başlıyorsa (Örn: "Trendyol Express" -> "e")
                            app.name.split(" ", "-", "_", ".").any { it.startsWith(query, ignoreCase = true) } -> 1
                            // 3. İsim arama metnini içeriyorsa
                            app.name.contains(query, ignoreCase = true) -> 2
                            // 4. Paket adı aramayla başlıyorsa (Örn: "com.ebay...")
                            app.packageName.startsWith(query, ignoreCase = true) -> 3
                            // 5. Paket adı arama metnini içeriyorsa
                            else -> 4
                        }
                    }.thenBy { it.name.lowercase() }
                )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E293B),
        title = {
            Text("📱 VIP Uygulama Seçin", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Uygulama Ara...", color = Color(0xFF64748B), fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF6366F1),
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                    ),
                    singleLine = true,
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (isLoading) {
                    Text("Uygulamalar yükleniyor...", color = Color(0xFF94A3B8), fontSize = 12.sp)
                } else if (filteredApps.isEmpty()) {
                    Text("Uygulama bulunamadı.", color = Color(0xFF94A3B8), fontSize = 12.sp)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxHeight()) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAppSelected(app) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bitmap = remember(app.icon) {
                                    try {
                                        app.icon?.toBitmap(width = 72, height = 72)?.asImageBitmap()
                                    } catch (e: Exception) {
                                        null
                                    }
                                }

                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = app.name,
                                        modifier = Modifier.size(36.dp).clip(CircleShape)
                                    )
                                } else {
                                    Text("📱", fontSize = 20.sp)
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = app.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(text = app.packageName, color = Color(0xFF64748B), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = Color(0xFF94A3B8))
            }
        }
    )
}

@Composable
fun VipItemRow(
    vip: VipKisi,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0F172A))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (vip.tip == VipTip.UYGULAMA) "📱" else "👤",
                    fontSize = 14.sp,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = vip.ad,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = vip.paketAdiVeyaIdentifier,
                color = Color(0xFF64748B),
                fontSize = 11.sp,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = vip.aktifMi,
                onCheckedChange = { onToggleActive() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF10B981),
                ),
            )
            IconButton(onClick = onDelete) {
                Text(text = "🗑️", fontSize = 14.sp)
            }
        }
    }
}
