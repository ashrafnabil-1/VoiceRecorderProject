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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.ashrafanaam.app.data.PreferencesManager
import com.ashrafanaam.app.data.RecordingRepository
import com.ashrafanaam.app.ui.components.SplashScreen
import com.ashrafanaam.app.ui.components.WelcomeDialog
import com.ashrafanaam.app.ui.screens.RecorderTabScreen
import com.ashrafanaam.app.ui.screens.RecordingsListScreen
import com.ashrafanaam.app.ui.screens.SettingsAboutScreen
import com.ashrafanaam.app.ui.theme.NativeAppTheme
import kotlinx.coroutines.launch

private const val COMPANY_NAME = "شركة أشرف أنعم للبرمجيات (a.anaam للبرمجيات)"
private const val APP_VERSION = "v1.0.0"

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            var isDarkTheme by remember { mutableStateOf(PreferencesManager.isDarkMode(context)) }
            var showSplash by remember { mutableStateOf(true) }
            var showWelcome by remember { mutableStateOf(!PreferencesManager.isWelcomeShown(context)) }
            var selectedTab by remember { mutableIntStateOf(0) }

            val generalList by RecordingRepository.generalRecordings.collectAsState()
            val callList by RecordingRepository.callRecordings.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { }

            LaunchedEffect(Unit) {
                RecordingRepository.loadExistingFiles(context)
                val perms = mutableListOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.READ_PHONE_STATE
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                permissionLauncher.launch(perms.toTypedArray())
            }

            fun updateTheme(dark: Boolean) {
                isDarkTheme = dark
                PreferencesManager.setDarkMode(context, dark)
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NativeAppTheme(darkTheme = isDarkTheme) {
                    if (showSplash) {
                        SplashScreen(
                            versionName = APP_VERSION,
                            companyName = COMPANY_NAME,
                            onFinished = { showSplash = false }
                        )
                    } else {
                        if (showWelcome) {
                            WelcomeDialog(
                                versionName = APP_VERSION,
                                companyName = COMPANY_NAME,
                                onStartNow = {
                                    PreferencesManager.markWelcomeShown(context)
                                    showWelcome = false
                                }
                            )
                        }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                CenterAlignedTopAppBar(
                                    title = {
                                        Text(
                                            text = when (selectedTab) {
                                                0 -> "المسجل"
                                                1 -> "الأصوات"
                                                2 -> "المكالمات"
                                                else -> "عن الشركة / الإعدادات"
                                            },
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    actions = {
                                        IconButton(onClick = { updateTheme(!isDarkTheme) }) {
                                            Icon(
                                                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                                contentDescription = "تبديل الوضع",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { selectedTab = 3 }) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = "عن الشركة / الإعدادات",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                    val navColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 0,
                                        onClick = { selectedTab = 0 },
                                        icon = { Icon(Icons.Filled.Mic, contentDescription = null) },
                                        label = { Text("المسجل") },
                                        colors = navColors
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 1,
                                        onClick = { selectedTab = 1 },
                                        icon = { Icon(Icons.Filled.QueueMusic, contentDescription = null) },
                                        label = { Text("الأصوات") },
                                        colors = navColors
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 2,
                                        onClick = { selectedTab = 2 },
                                        icon = { Icon(Icons.Filled.Call, contentDescription = null) },
                                        label = { Text("المكالمات") },
                                        colors = navColors
                                    )
                                }
                            }
                        ) { innerPadding ->
                            when (selectedTab) {
                                0 -> RecorderTabScreen(modifier = Modifier.padding(innerPadding))
                                1 -> RecordingsListScreen(
                                    items = generalList,
                                    emptyMessage = "لا توجد تسجيلات صوتية محفوظة بعد.",
                                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    modifier = Modifier.padding(innerPadding)
                                )
                                2 -> RecordingsListScreen(
                                    items = callList,
                                    emptyMessage = "لا توجد سجلات صوتية للمكالمات بعد.",
                                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    modifier = Modifier.padding(innerPadding)
                                )
                                else -> SettingsAboutScreen(
                                    isDarkMode = isDarkTheme,
                                    onToggleDarkMode = { updateTheme(it) },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
