package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.TransactionRepository
import com.example.ui.DashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.BudgetViewModel
import com.example.viewmodel.BudgetViewModelFactory

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.LoginScreen

import androidx.activity.viewModels
import com.example.viewmodel.AuthViewModel

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.ExistingWorkPolicy
import java.util.concurrent.TimeUnit
import com.example.worker.PaymentReminderWorker

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.widget.Toast
import com.example.ui.AppUpdateDialog
import com.example.ui.UpdateDialogState
import com.example.updater.AppUpdater
import com.example.updater.UpdateInfo

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()
    private val checkUpdateTrigger = kotlinx.coroutines.flow.MutableStateFlow(0)
    private val openAddFromWidgetTrigger = kotlinx.coroutines.flow.MutableStateFlow(0)

    override fun onResume() {
        super.onResume()
        AppUpdater(this).resumePendingInstallIfPermitted()
        checkUpdateTrigger.value += 1
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: android.content.Intent?) {
        if (intent?.getBooleanExtra(com.example.widget.BudgetWidgetProvider.EXTRA_OPEN_ADD_TRANSACTION, false) == true) {
            intent.removeExtra(com.example.widget.BudgetWidgetProvider.EXTRA_OPEN_ADD_TRANSACTION)
            openAddFromWidgetTrigger.value += 1
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            setupWorkManager()
        }

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = TransactionRepository(
            database.transactionDao(), 
            database.savingDao(),
            database.categoryDao(),
            database.personDao(), database.besDao()
        )
        val prefManager = com.example.data.PreferenceManager(applicationContext)
        val viewModelFactory = BudgetViewModelFactory(application, repository, prefManager)
        val viewModel = ViewModelProvider(this, viewModelFactory)[BudgetViewModel::class.java]
        val appUpdater = AppUpdater(this)

        val startDest = if (prefManager.userId.isNotBlank()) "dashboard" else "login"
        handleWidgetIntent(intent)

        setContent {
            val isDarkTheme by viewModel.darkThemeEnabled.collectAsState()
            var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
            val trigger by checkUpdateTrigger.collectAsState()
            val widgetOpenAddTrigger by openAddFromWidgetTrigger.collectAsState()

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ ->
                setupWorkManager()
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            LaunchedEffect(trigger) {
                if (trigger > 0) {
                    val info = appUpdater.checkForUpdate()
                    if (info != null) {
                        updateInfo = info
                    }
                }
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                val navController = rememberNavController()

                updateInfo?.let { info ->
                    AppUpdateDialog(
                        state = UpdateDialogState.Available(info),
                        onInstall = { selected ->
                            appUpdater.downloadAndInstallUpdate(selected)
                        },
                        onDismiss = {
                            if (!info.isMandatory) {
                                updateInfo = null
                            }
                        }
                    )
                }

                NavHost(navController = navController, startDestination = startDest) {
                    composable("login") {
                        LoginScreen(
                            onLoginSuccess = {
                                navController.navigate("dashboard") {
                                    popUpTo("login") { inclusive = true }
                                }
                            },
                            onBypassLogin = {
                                prefManager.userId = "offline_user"
                                viewModel.login("offline_user")
                                navController.navigate("dashboard") {
                                    popUpTo("login") { inclusive = true }
                                }
                            },
                            viewModel = authViewModel
                        )
                    }
                    composable("dashboard") {
                        DashboardScreen(
                            viewModel = viewModel,
                            authViewModel = authViewModel,
                            externalOpenAddTrigger = widgetOpenAddTrigger,
                            onSignOut = {
                                viewModel.logout()
                                authViewModel.signOut()
                                navController.navigate("login") {
                                    popUpTo("dashboard") { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun setupWorkManager() {
        val prefManager = com.example.data.PreferenceManager(applicationContext)
        val interval = prefManager.updateIntervalHours.toLong()
        val workRequest = PeriodicWorkRequestBuilder<PaymentReminderWorker>(interval, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "PaymentReminderWork",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )

        // Güncelleme kontrolü için günlük Worker
        val updateWorkRequest = PeriodicWorkRequestBuilder<com.example.worker.AppUpdateWorker>(24, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "AppUpdateWork",
            ExistingPeriodicWorkPolicy.KEEP,
            updateWorkRequest
        )

        // Günlük bulut yedeklemesi için Worker
        val backupWorkRequest = PeriodicWorkRequestBuilder<com.example.worker.CloudBackupWorker>(24, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "CloudBackupWork",
            ExistingPeriodicWorkPolicy.KEEP,
            backupWorkRequest
        )

        // Canlı piyasa bildirim ve fiyat alarmı zamanlayıcısı
        com.example.worker.MarketAlertScheduler.syncSchedule(applicationContext)
    }
}
