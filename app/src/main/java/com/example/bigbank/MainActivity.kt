package com.example.bigbank

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.bigbank.data.database.DatabaseProvider
import com.example.bigbank.data.repository.AuthRepository
import com.example.bigbank.data.repository.BankRepository
import com.example.bigbank.ui.analytics.AnalyticsScreen
import com.example.bigbank.ui.analytics.AnalyticsViewModel
import com.example.bigbank.ui.auth.AuthScreen
import com.example.bigbank.ui.auth.AuthViewModel
import com.example.bigbank.ui.budget.BudgetScreen
import com.example.bigbank.ui.budget.BudgetViewModel
import com.example.bigbank.ui.dashboard.DashboardScreen
import com.example.bigbank.ui.dashboard.DashboardViewModel
import com.example.bigbank.ui.deposit.DepositScreen
import com.example.bigbank.ui.deposit.DepositViewModel
import com.example.bigbank.ui.history.HistoryScreen
import com.example.bigbank.ui.history.HistoryViewModel
import com.example.bigbank.ui.history.TransactionDetailScreen
import com.example.bigbank.ui.history.TransactionDetailViewModel
import com.example.bigbank.ui.loan.LoanScreen
import com.example.bigbank.ui.loan.LoanViewModel
import com.example.bigbank.ui.notifications.NotificationScreen
import com.example.bigbank.ui.notifications.NotificationViewModel
import com.example.bigbank.ui.payment.PaymentScreen
import com.example.bigbank.ui.payment.PaymentViewModel
import com.example.bigbank.ui.settings.SettingsScreen
import com.example.bigbank.ui.theme.BigBankTheme
import com.example.bigbank.ui.transfer.TransferScreen
import com.example.bigbank.ui.transfer.TransferViewModel
import com.example.bigbank.utils.NotificationHelper
import com.example.bigbank.utils.SessionManager
import com.example.bigbank.utils.ThemeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val themeManager = remember { ThemeManager(context) }
            val isDarkTheme by themeManager.isDarkTheme.collectAsState(initial = false)

            BigBankTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(themeManager, isDarkTheme)
                }
            }
        }
    }
}

@Composable
fun AppNavigation(themeManager: ThemeManager, isDarkTheme: Boolean) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }

    // Разрешение на уведомления для Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var authRepository by remember { mutableStateOf<AuthRepository?>(null) }
    var bankRepository by remember { mutableStateOf<BankRepository?>(null) }
    var isDbReady by remember { mutableStateOf(false) }

    // Инициализация БД и репозиториев
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val db = DatabaseProvider.getDatabase(context)

            authRepository = AuthRepository(
                db.userDao(),
                db.accountDao(),
                db.transactionDao()
            )

            val notificationDao = db.notificationDao()
            val notificationHelper = NotificationHelper(context, notificationDao)

            bankRepository = BankRepository(
                db.userDao(),
                db.accountDao(),
                db.transactionDao(),
                db.templateDao(),
                db.budgetDao(),
                db.depositDao(),
                db.loanDao(),
                notificationDao,
                notificationHelper
            )

            isDbReady = true
        }
    }

    if (!isDbReady || authRepository == null || bankRepository == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val authViewModelFactory = remember {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return AuthViewModel(authRepository!!) as T
            }
        }
    }
    val authViewModel: AuthViewModel = viewModel(factory = authViewModelFactory)

    val startDestination = if (sessionManager.getUserId() != -1L) "dashboard" else "auth"

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(300)
            ) + fadeIn(animationSpec = tween(300))
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(300)
            ) + fadeOut(animationSpec = tween(300))
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(300)
            ) + fadeIn(animationSpec = tween(300))
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(300)
            ) + fadeOut(animationSpec = tween(300))
        }
    ) {
        composable("auth") {
            AuthScreen(
                viewModel = authViewModel,
                onLoginSuccess = { userId ->
                    sessionManager.saveUserSession(userId)
                    navController.navigate("dashboard") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        composable("dashboard") {
            val dashboardViewModel: DashboardViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return DashboardViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            DashboardScreen(
                viewModel = dashboardViewModel,
                onNavigateToTransfer = { navController.navigate("transfer") },
                onNavigateToPayment = { navController.navigate("payment") },
                onNavigateToHistory = { navController.navigate("history") },
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToBudget = { navController.navigate("budget") },
                onNavigateToAnalytics = { navController.navigate("analytics") },
                onNavigateToDeposit = { navController.navigate("deposit") },
                onNavigateToLoan = { navController.navigate("loan") },
                onNavigateToQr = { navController.navigate("payment?openQr=true") },
                onNavigateToNotifications = { navController.navigate("notifications") }
            )
        }

        composable("transfer") {
            val transferViewModel: TransferViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return TransferViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            TransferScreen(
                viewModel = transferViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "payment?openQr={openQr}",
            arguments = listOf(
                navArgument("openQr") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val openQr = backStackEntry.arguments?.getBoolean("openQr") ?: false

            val paymentViewModel: PaymentViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return PaymentViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            PaymentScreen(
                viewModel = paymentViewModel,
                onBack = { navController.popBackStack() },
                openQr = openQr
            )
        }

        composable("settings") {
            SettingsScreen(
                isDarkTheme = isDarkTheme,
                onThemeChange = { isDark ->
                    CoroutineScope(Dispatchers.IO).launch {
                        themeManager.setDarkTheme(isDark)
                    }
                },
                onLogout = {
                    sessionManager.logout()
                    authViewModel.clearState()
                    navController.navigate("auth") {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("history") {
            val historyViewModel: HistoryViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return HistoryViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            HistoryScreen(
                viewModel = historyViewModel,
                onBack = { navController.popBackStack() },
                onTransactionClick = { transaction ->
                    navController.navigate("transaction_detail/${transaction.id}") {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable("transaction_detail/{transactionId}") { backStackEntry ->
            val transactionId = backStackEntry.arguments
                ?.getString("transactionId")
                ?.toLongOrNull() ?: -1L

            val detailViewModel: TransactionDetailViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return TransactionDetailViewModel(
                            bankRepository!!,
                            transactionId
                        ) as T
                    }
                }
            )
            val transaction by detailViewModel.transaction.collectAsState()
            TransactionDetailScreen(
                transaction = transaction,
                onBack = { navController.popBackStack() }
            )
        }

        composable("budget") {
            val budgetViewModel: BudgetViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return BudgetViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            BudgetScreen(
                viewModel = budgetViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("analytics") {
            val analyticsViewModel: AnalyticsViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return AnalyticsViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            AnalyticsScreen(
                viewModel = analyticsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("deposit") {
            val depositViewModel: DepositViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return DepositViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            DepositScreen(
                viewModel = depositViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("loan") {
            val loanViewModel: LoanViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return LoanViewModel(
                            bankRepository!!,
                            sessionManager.getUserId()
                        ) as T
                    }
                }
            )
            LoanScreen(
                viewModel = loanViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("notifications") {
            val notificationViewModel: NotificationViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        @Suppress("UNCHECKED_CAST")
                        return NotificationViewModel(bankRepository!!) as T
                    }
                }
            )
            NotificationScreen(
                viewModel = notificationViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}