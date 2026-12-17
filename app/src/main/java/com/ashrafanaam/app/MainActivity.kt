package com.ashrafanaam.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.ashrafanaam.app.ui.components.TopAppHeader
import com.ashrafanaam.app.ui.home.RecorderDashboardScreen
import com.ashrafanaam.app.ui.onboarding.OnboardingScreen
import com.ashrafanaam.app.ui.theme.NativeAppTheme

private const val COMPANY_NAME = "شركة أشرف أنعم للبرمجيات"
private const val APP_VERSION = "1.0.0"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkTheme by remember { mutableStateOf(false) }
            var showOnboarding by remember { mutableStateOf(false) }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { }

            LaunchedEffect(Unit) {
                val perms = mutableListOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.READ_PHONE_STATE
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                permissionLauncher.launch(perms.toTypedArray())
            }

            NativeAppTheme(darkTheme = isDarkTheme) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        TopAppHeader(
                            title = "المسجل الذكي",
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { isDarkTheme = !isDarkTheme }
                        )
                    }
                ) { innerPadding ->
                    if (showOnboarding) {
                        OnboardingScreen(
                            companyName = COMPANY_NAME,
                            versionName = APP_VERSION,
                            onFinish = { showOnboarding = false },
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        RecorderDashboardScreen(
                            companyName = COMPANY_NAME,
                            versionName = APP_VERSION,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
