package com.nobetci

import android.media.MediaScannerConnection
import android.os.Bundle
import android.os.Environment
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.nobetci.data.db.NobetciDatabaseProvider
import com.nobetci.ui.dashboard.MainDashboardScreen
import com.nobetci.ui.onboarding.OnboardingScreen
import com.nobetci.util.PermissionUtil
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Download/nobetci/models/gemma3 klasörünü cihazın İndirilenler (Download) alanında oluştur ve MTP'ye kaydet
        try {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val nobetciDir = File(downloadsDir, "nobetci/models/gemma3")
            nobetciDir.mkdirs()
            MediaScannerConnection.scanFile(
                applicationContext,
                arrayOf(nobetciDir.absolutePath),
                null,
                null
            )
        } catch (e: Exception) {
            Log.e("MainActivity", "Download/nobetci dizini oluşturulamadı", e)
        }

        setContent {
            val context = LocalContext.current
            var isOnboardingCompleted by remember {
                mutableStateOf(PermissionUtil.isNotificationAccessGranted(context))
            }

            val bildirimRepo = remember(context) { NobetciDatabaseProvider.getBildirimRepository(context) }
            val geriBildirimRepo = remember(context) { NobetciDatabaseProvider.getGeriBildirimRepository(context) }
            val vipRepo = remember(context) { NobetciDatabaseProvider.getVipRepository(context) }

            MaterialTheme {
                if (!isOnboardingCompleted) {
                    OnboardingScreen(
                        onContinueClick = {
                            isOnboardingCompleted = true
                        }
                    )
                } else {
                    com.nobetci.ui.dashboard.NobetciAppNavigation(
                        bildirimRepository = bildirimRepo,
                        geriBildirimRepository = geriBildirimRepo,
                        vipRepository = vipRepo,
                    )
                }
            }
        }
    }
}