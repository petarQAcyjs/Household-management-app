package com.petar.smrdici.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.google.firebase.messaging.FirebaseMessaging
import com.petar.smrdici.SmrdiciApplication
import com.petar.smrdici.notification.NotificationManager
import com.petar.smrdici.ui.components.AppUpdateDialog
import com.petar.smrdici.ui.navigation.NavGraph
import com.petar.smrdici.ui.navigation.Screen
import com.petar.smrdici.ui.theme.SmrdiciTheme
import com.petar.smrdici.ui.theme.ThemeViewModel
import com.petar.smrdici.ui.theme.ThemeViewModelFactory
import com.petar.smrdici.update.AppUpdateManager
import com.petar.smrdici.update.UpdateUiState

class MainActivity : ComponentActivity() {

    private lateinit var notificationManager: NotificationManager
    private lateinit var appUpdateManager: AppUpdateManager

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d("MainActivity", "Notification permission granted")
            notificationManager.notificationsEnabled = true
        } else {
            Log.d("MainActivity", "Notification permission denied")
            notificationManager.notificationsEnabled = false
        }
    }

    private val installPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        appUpdateManager.onInstallPermissionReturned()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure window to handle system bars properly
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Искључујемо потенцијално упозорење за неважећи ресурс ID
        handleInvalidResourceId()

        // Get NotificationManager & AppUpdateManager instances
        notificationManager = SmrdiciApplication.getNotificationManager()
        appUpdateManager = AppUpdateManager.getInstance(this)

        // Request notification permission if needed
        requestNotificationPermission()

        // Subscribe to app update notifications and check Firestore for a newer version
        FirebaseMessaging.getInstance().subscribeToTopic(AppUpdateManager.FCM_UPDATE_TOPIC)
        appUpdateManager.checkForUpdate()

        setContent {
            val themeViewModel: ThemeViewModel = viewModel(factory = ThemeViewModelFactory(this))
            val themeMode by themeViewModel.themeMode.collectAsState()
            val updateState by appUpdateManager.updateState.collectAsState()
            var autoLaunchedInstall by remember { mutableStateOf(false) }

            LaunchedEffect(updateState) {
                if (updateState is UpdateUiState.ReadyToInstall && !autoLaunchedInstall) {
                    autoLaunchedInstall = true
                    val readyState = updateState as UpdateUiState.ReadyToInstall
                    startActivity(appUpdateManager.createInstallIntent(readyState.apkFile))
                } else if (updateState !is UpdateUiState.ReadyToInstall) {
                    autoLaunchedInstall = false
                }
            }

            SmrdiciTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavGraph(
                        navController = navController,
                        startDestination = Screen.Login.route
                    )

                    AppUpdateDialog(
                        state = updateState,
                        onStartDownload = {
                            val info = when (val current = updateState) {
                                is UpdateUiState.Available -> current.info
                                is UpdateUiState.Error -> current.info
                                else -> null
                            }
                            if (info != null) {
                                appUpdateManager.startDownload(info)
                            }
                        },
                        onRequestInstallPermission = {
                            appUpdateManager.createInstallPermissionIntent()?.let { intent ->
                                installPermissionLauncher.launch(intent)
                            }
                        },
                        onInstallApk = { apkFile ->
                            startActivity(appUpdateManager.createInstallIntent(apkFile))
                        },
                        onDismiss = {
                            appUpdateManager.dismissUpdate()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::appUpdateManager.isInitialized) {
            appUpdateManager.onInstallPermissionReturned()
        }
    }

    /**
     * Спречава грешке са невалидним Resource ID-ом (0x00000000)
     * које могу да се појаве у логовима
     */
    private fun handleInvalidResourceId() {
        try {
            val resources = resources
            val configuration = resources.configuration
            createConfigurationContext(configuration)
        } catch (e: Exception) {
            Log.e("MainActivity", "Грешка у функцији handleInvalidResourceId", e)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    notificationManager.notificationsEnabled = true
                }
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            notificationManager.notificationsEnabled = true
        }
    }
}
