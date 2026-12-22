package com.nobetci.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nobetci.domain.repository.BildirimRepository
import com.nobetci.domain.repository.GeriBildirimRepository
import com.nobetci.domain.repository.VipRepository

enum class NobetciTab(val title: String, val icon: String) {
    DASHBOARD("Ana Sayfa", "⚡"),
    HAVUZ("Havuz", "📥"),
    FIRSAT("Fırsat", "🎯"),
    OZET("Özet", "📰"),
    AYARLAR("Ayarlar", "⚙️")
}

/**
 * NBT-032 .. NBT-036: Faz 8 UI/UX Ana Navigasyon Bileşeni.
 * Deep Link ve Sekme Yönlendirme Desteği ile.
 */
@Composable
fun NobetciAppNavigation(
    bildirimRepository: BildirimRepository,
    geriBildirimRepository: GeriBildirimRepository,
    vipRepository: VipRepository,
    modifier: Modifier = Modifier,
) {
    var seciliTab by remember { mutableStateOf(NobetciTab.DASHBOARD) }

    fun navigateTabByName(name: String) {
        when (name.uppercase()) {
            "DASHBOARD" -> seciliTab = NobetciTab.DASHBOARD
            "HAVUZ" -> seciliTab = NobetciTab.HAVUZ
            "FIRSAT" -> seciliTab = NobetciTab.FIRSAT
            "OZET" -> seciliTab = NobetciTab.OZET
            "AYARLAR" -> seciliTab = NobetciTab.AYARLAR
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF1E293B),
                contentColor = Color.White,
            ) {
                NobetciTab.entries.forEach { tab ->
                    val isSelected = seciliTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { seciliTab = tab },
                        icon = { Text(tab.icon, fontSize = 16.sp) },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color(0xFF3B82F6),
                            unselectedIconColor = Color(0xFF94A3B8),
                            unselectedTextColor = Color(0xFF94A3B8),
                            indicatorColor = Color(0xFF334155)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF0F172A))
        ) {
            when (seciliTab) {
                NobetciTab.DASHBOARD -> MainDashboardScreen(
                    bildirimRepository = bildirimRepository,
                    geriBildirimRepository = geriBildirimRepository,
                    vipRepository = vipRepository
                )
                NobetciTab.HAVUZ -> BildirimHavuzuScreen(
                    bildirimRepository = bildirimRepository
                )
                NobetciTab.FIRSAT -> FirsatRadariScreen(
                    bildirimRepository = bildirimRepository
                )
                NobetciTab.OZET -> GunlukOzetScreen(
                    bildirimRepository = bildirimRepository,
                    onNavigateTab = { navigateTabByName(it) }
                )
                NobetciTab.AYARLAR -> AyarlarVeBaglamScreen()
            }
        }
    }
}
