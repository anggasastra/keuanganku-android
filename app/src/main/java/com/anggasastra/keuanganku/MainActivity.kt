package com.anggasastra.keuanganku

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.model.TransactionItem
import com.anggasastra.keuanganku.native.AppUpdateInfo
import com.anggasastra.keuanganku.native.AppUpdateProgress
import com.anggasastra.keuanganku.native.AppUpdater
import com.anggasastra.keuanganku.native.BiometricLockHelper
import com.anggasastra.keuanganku.native.CsvExporter
import com.anggasastra.keuanganku.native.ExcelExporter
import com.anggasastra.keuanganku.native.PdfExporter
import com.anggasastra.keuanganku.ui.MainViewModel
import com.anggasastra.keuanganku.ui.screens.AddTransactionSheet
import com.anggasastra.keuanganku.ui.screens.AiAssistantScreen
import com.anggasastra.keuanganku.ui.screens.AuthScreen
import com.anggasastra.keuanganku.ui.screens.AutoCaptureScreen
import com.anggasastra.keuanganku.ui.screens.BudgetsScreen
import com.anggasastra.keuanganku.ui.screens.CalculatorScreen
import com.anggasastra.keuanganku.ui.screens.CategoriesScreen
import com.anggasastra.keuanganku.ui.screens.DashboardScreen
import com.anggasastra.keuanganku.ui.screens.DebtsScreen
import com.anggasastra.keuanganku.ui.screens.ImportCsvScreen
import com.anggasastra.keuanganku.ui.screens.MoreScreen
import com.anggasastra.keuanganku.ui.screens.NetWorthScreen
import com.anggasastra.keuanganku.ui.screens.NotificationsScreen
import com.anggasastra.keuanganku.ui.screens.ProfileScreen
import com.anggasastra.keuanganku.ui.screens.ReceiptOcrScreen
import com.anggasastra.keuanganku.ui.screens.RecurringScreen
import com.anggasastra.keuanganku.ui.screens.ReportsScreen
import com.anggasastra.keuanganku.ui.screens.SavingsScreen
import com.anggasastra.keuanganku.ui.screens.SettingsScreen
import com.anggasastra.keuanganku.ui.screens.SplitBillScreen
import com.anggasastra.keuanganku.ui.screens.TransactionsScreen
import com.anggasastra.keuanganku.ui.screens.WalletsScreen
import com.anggasastra.keuanganku.ui.theme.EmeraldDeep
import com.anggasastra.keuanganku.ui.theme.HeroGradientColors
import com.anggasastra.keuanganku.ui.theme.KeuangankuTheme
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as KeuangankuApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAuthDeepLink(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            KeuangankuTheme(darkTheme = uiState.darkMode) {
                val snackbarHostState = remember { SnackbarHostState() }
                var selectedTab by remember { mutableIntStateOf(0) }
                var subRoute by remember { mutableStateOf<String?>(null) }
                var showAddTx by remember { mutableStateOf(false) }
                var editingTx by remember { mutableStateOf<TransactionItem?>(null) }
                var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
                var isDownloadingUpdate by remember { mutableStateOf(false) }
                var downloadProgress by remember { mutableStateOf(AppUpdateProgress()) }

                LaunchedEffect(Unit) {
                    AppUpdater.checkForUpdate().onSuccess { info ->
                        if (info != null) updateInfo = info
                    }
                }

                LaunchedEffect(uiState.message, uiState.error) {
                    uiState.message?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearFeedback()
                    }
                    uiState.error?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearFeedback()
                    }
                }

                LaunchedEffect(uiState.ready, uiState.isAuthenticated, uiState.biometricEnabled, uiState.isUnlocked) {
                    if (uiState.ready && uiState.isAuthenticated && uiState.biometricEnabled && !uiState.isUnlocked) {
                        if (BiometricLockHelper.canAuthenticate(this@MainActivity)) {
                            BiometricLockHelper.authenticate(
                                activity = this@MainActivity,
                                onSuccess = { viewModel.markUnlocked() },
                                onError = { /* tombol ulang tersedia */ }
                            )
                        } else {
                            viewModel.markUnlocked()
                        }
                    }
                }

                when {
                    !uiState.ready -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = EmeraldDeep)
                        }
                    }

                    !uiState.isAuthenticated -> {
                        AuthScreen(
                            uiState = uiState,
                            onSignInEmail = viewModel::signInEmail,
                            onSignUpEmail = viewModel::signUpEmail,
                            onSignInGoogle = viewModel::signInGoogle
                        )
                    }

                    uiState.biometricEnabled && !uiState.isUnlocked -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Outlined.Fingerprint,
                                contentDescription = null,
                                tint = EmeraldDeep
                            )
                            Spacer(Modifier.height(16.dp))
                            Text("Keuanganku Terkunci", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    BiometricLockHelper.authenticate(
                                        activity = this@MainActivity,
                                        onSuccess = { viewModel.markUnlocked() },
                                        onError = { }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep)
                            ) {
                                Text("Buka dengan Biometrik")
                            }
                        }
                    }

                    else -> {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (subRoute == null) {
                                    WebBottomNavBar(
                                        selectedTab = selectedTab,
                                        onSelectTab = { selectedTab = it },
                                        onAddClick = { showAddTx = true }
                                    )
                                }
                            }
                        ) { padding ->
                            Box(Modifier.padding(padding)) {
                                when (subRoute) {
                                    "wallets" -> WalletsScreen(
                                        uiState = uiState,
                                        onAddWallet = viewModel::addAccount,
                                        onUpdateWallet = viewModel::updateAccount,
                                        onDeleteWallet = viewModel::deleteAccount,
                                        onBack = { subRoute = null }
                                    )
                                    "budgets" -> BudgetsScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onAddBudget = viewModel::addBudget,
                                        onUpdateBudget = viewModel::updateBudget,
                                        onDeleteBudget = viewModel::deleteBudget
                                    )
                                    "debts" -> DebtsScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onAddDebt = viewModel::addDebt,
                                        onPayDebt = viewModel::addDebtPayment,
                                        onDeleteDebt = viewModel::deleteDebt
                                    )
                                    "savings" -> SavingsScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onAddGoal = viewModel::addSavingsGoal,
                                        onTopUp = viewModel::topUpSavings,
                                        onDeleteGoal = viewModel::deleteSavingsGoal
                                    )
                                    "recurring" -> RecurringScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onAddRecurring = viewModel::addRecurring,
                                        onToggle = viewModel::toggleRecurring,
                                        onDelete = viewModel::deleteRecurring
                                    )
                                    "networth" -> NetWorthScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onAddAsset = viewModel::addAsset,
                                        onDeleteAsset = viewModel::deleteAsset
                                    )
                                    "calculator" -> CalculatorScreen(
                                        initialTab = 0,
                                        onBack = { subRoute = null }
                                    )
                                    "afford" -> CalculatorScreen(
                                        initialTab = 1,
                                        onBack = { subRoute = null }
                                    )
                                    "emergency" -> CalculatorScreen(
                                        initialTab = 2,
                                        onBack = { subRoute = null }
                                    )
                                    "loan" -> CalculatorScreen(
                                        initialTab = 3,
                                        onBack = { subRoute = null }
                                    )
                                    "settings" -> SettingsScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onToggleBiometric = { enable ->
                                            if (enable && !BiometricLockHelper.canAuthenticate(this@MainActivity)) {
                                                lifecycleScope.launch {
                                                    snackbarHostState.showSnackbar("Biometrik/PIN belum diset di perangkat.")
                                                }
                                            } else {
                                                viewModel.toggleBiometric(enable)
                                            }
                                        },
                                        onOpenProfile = { subRoute = "profile" },
                                        onOpenCategories = { subRoute = "categories" },
                                        onOpenImportCsv = { subRoute = "importcsv" },
                                        onOpenReports = { subRoute = "reports" },
                                        onCheckUpdate = {
                                            lifecycleScope.launch {
                                                AppUpdater.checkForUpdate()
                                                    .onSuccess { info ->
                                                        if (info != null) {
                                                            updateInfo = info
                                                        } else {
                                                            snackbarHostState.showSnackbar("Aplikasi sudah versi terbaru (v${AppUpdater.currentVersion()}).")
                                                        }
                                                    }
                                                    .onFailure {
                                                        snackbarHostState.showSnackbar("Gagal memeriksa pembaruan.")
                                                    }
                                            }
                                        },
                                        onLogout = viewModel::signOut
                                    )
                                    "reports" -> ReportsScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onExportCsv = {
                                            CsvExporter.shareTransactionsCsv(this@MainActivity, uiState)
                                        },
                                        onExportExcel = {
                                            ExcelExporter.shareTransactionsExcel(this@MainActivity, uiState)
                                        },
                                        onExportPdf = {
                                            PdfExporter.shareMonthlyReportPdf(this@MainActivity, uiState)
                                        }
                                    )
                                    "notifications" -> NotificationsScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null }
                                    )
                                    "splitbill" -> SplitBillScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onSaveSplit = viewModel::saveSplitBill
                                    )
                                    "ocr" -> ReceiptOcrScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onSaveExpense = { amt, accId, catId, dt, nt ->
                                            viewModel.addTransaction(
                                                type = "expense",
                                                amount = amt,
                                                accountId = accId,
                                                toAccountId = null,
                                                categoryId = catId,
                                                date = dt,
                                                note = nt
                                            )
                                        }
                                    )
                                    "importcsv" -> ImportCsvScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onImportTransactions = viewModel::importTransactions
                                    )
                                    "assistant" -> AiAssistantScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null }
                                    )
                                    "profile" -> ProfileScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onAddCashBook = viewModel::addCashBook,
                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                        onToggleBiometric = { enable ->
                                            if (enable && !BiometricLockHelper.canAuthenticate(this@MainActivity)) {
                                                lifecycleScope.launch {
                                                    snackbarHostState.showSnackbar("Biometrik/PIN belum diset di perangkat.")
                                                }
                                            } else {
                                                viewModel.toggleBiometric(enable)
                                            }
                                        },
                                        onCheckUpdate = {
                                            lifecycleScope.launch {
                                                AppUpdater.checkForUpdate()
                                                    .onSuccess { info ->
                                                        if (info != null) {
                                                            updateInfo = info
                                                        } else {
                                                            snackbarHostState.showSnackbar("Aplikasi sudah versi terbaru (v${AppUpdater.currentVersion()}).")
                                                        }
                                                    }
                                                    .onFailure {
                                                        snackbarHostState.showSnackbar("Gagal memeriksa pembaruan.")
                                                    }
                                            }
                                        },
                                        onLogout = viewModel::signOut
                                    )
                                    "categories" -> CategoriesScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onAddCategory = viewModel::addCategory,
                                        onDeleteCategory = viewModel::deleteCategory
                                    )
                                    "autocapture" -> AutoCaptureScreen(
                                        uiState = uiState,
                                        onBack = { subRoute = null },
                                        onRecordNotif = { notif ->
                                            val defaultAcc = uiState.workspace.accounts.firstOrNull()?.id ?: return@AutoCaptureScreen
                                            val defaultCat = uiState.workspace.categories
                                                .firstOrNull { it.type == notif.parsedType }?.id
                                            viewModel.addTransaction(
                                                type = notif.parsedType,
                                                amount = notif.parsedAmount,
                                                accountId = defaultAcc,
                                                toAccountId = null,
                                                categoryId = defaultCat,
                                                date = Formatters.todayIso(),
                                                note = "${notif.appLabel}: ${notif.title}".trim().ifBlank { notif.text.take(60) }
                                            )
                                        }
                                    )
                                    else -> {
                                        when (selectedTab) {
                                            0 -> DashboardScreen(
                                                uiState = uiState,
                                                onSync = viewModel::syncNow,
                                                onToggleHideBalance = viewModel::toggleHideBalance,
                                                onOpenNotifications = { subRoute = "notifications" },
                                                onSelectBook = viewModel::selectBook,
                                                onOpenSavings = { subRoute = "savings" },
                                                onOpenDebts = { subRoute = "debts" },
                                                onOpenNetWorth = { subRoute = "networth" },
                                                onOpenAssistant = { subRoute = "assistant" },
                                                onEditTx = { editingTx = it },
                                                onSeeAllTransactions = { selectedTab = 1 },
                                                onSeeWallets = { subRoute = "wallets" },
                                                onOpenSettings = { subRoute = "settings" }
                                            )
                                            1 -> TransactionsScreen(
                                                uiState = uiState,
                                                onFilterChange = viewModel::setFilter,
                                                onSearchChange = viewModel::setSearch,
                                                onEdit = { editingTx = it },
                                                onDelete = viewModel::deleteTransaction
                                            )
                                            2 -> BudgetsScreen(
                                                uiState = uiState,
                                                onBack = null,
                                                onAddBudget = viewModel::addBudget,
                                                onUpdateBudget = viewModel::updateBudget,
                                                onDeleteBudget = viewModel::deleteBudget
                                            )
                                            3 -> MoreScreen(
                                                uiState = uiState,
                                                onOpenWallets = { subRoute = "wallets" },
                                                onOpenDebts = { subRoute = "debts" },
                                                onOpenSavings = { subRoute = "savings" },
                                                onOpenRecurring = { subRoute = "recurring" },
                                                onOpenNetWorth = { subRoute = "networth" },
                                                onOpenSplitBill = { subRoute = "splitbill" },
                                                onOpenReceiptOcr = { subRoute = "ocr" },
                                                onOpenAssistant = { subRoute = "assistant" },
                                                onOpenImportCsv = { subRoute = "importcsv" },
                                                onOpenCalculator = { tabIdx ->
                                                    subRoute = when (tabIdx) {
                                                        1 -> "afford"
                                                        2 -> "emergency"
                                                        3 -> "loan"
                                                        else -> "calculator"
                                                    }
                                                },
                                                onOpenReports = { subRoute = "reports" },
                                                onOpenCategories = { subRoute = "categories" },
                                                onOpenAutoCapture = { subRoute = "autocapture" },
                                                onOpenSettings = { subRoute = "settings" }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showAddTx || editingTx != null) {
                            val target = editingTx
                            AddTransactionSheet(
                                uiState = uiState,
                                initialTx = target,
                                onOpenOcr = { subRoute = "ocr" },
                                onDismiss = {
                                    showAddTx = false
                                    editingTx = null
                                },
                                onSave = { type, amount, accountId, toAccountId, categoryId, date, note, paymentMethod ->
                                    if (target == null) {
                                        viewModel.addTransaction(type, amount, accountId, toAccountId, categoryId, date, note, paymentMethod)
                                    } else {
                                        viewModel.updateTransaction(target.id, type, amount, accountId, toAccountId, categoryId, date, note, paymentMethod)
                                    }
                                }
                            )
                        }

                        updateInfo?.let { info ->
                            AlertDialog(
                                onDismissRequest = { if (!isDownloadingUpdate) updateInfo = null },
                                title = { Text("Pembaruan Tersedia (v${info.versionName})") },
                                text = {
                                    Column {
                                        Text("Versi baru siap dipasang langsung tanpa menghapus data Anda.")
                                        if (isDownloadingUpdate) {
                                            Spacer(Modifier.height(12.dp))
                                            LinearProgressIndicator(progress = { downloadProgress.fraction })
                                            Spacer(Modifier.height(6.dp))
                                            val dlMb = downloadProgress.downloadedBytes / (1024.0 * 1024.0)
                                            val totMb = downloadProgress.totalBytes / (1024.0 * 1024.0)
                                            val label = if (totMb > 0.0) {
                                                String.format("Mengunduh %d%% (%.1f / %.1f MB)", (downloadProgress.fraction * 100).toInt(), dlMb, totMb)
                                            } else {
                                                String.format("Mengunduh %.1f MB...", dlMb)
                                            }
                                            Text(label)
                                        }
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        enabled = !isDownloadingUpdate,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                                        onClick = {
                                            isDownloadingUpdate = true
                                            downloadProgress = AppUpdateProgress()
                                            lifecycleScope.launch {
                                                AppUpdater.downloadAndInstall(this@MainActivity, info) { p ->
                                                    downloadProgress = p
                                                }.onFailure { err ->
                                                    snackbarHostState.showSnackbar(err.message ?: "Gagal mengunduh pembaruan.")
                                                }
                                                isDownloadingUpdate = false
                                                updateInfo = null
                                            }
                                        }
                                    ) {
                                        Text(if (isDownloadingUpdate) "Mengunduh..." else "Unduh & Pasang")
                                    }
                                },
                                dismissButton = {
                                    if (!isDownloadingUpdate) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = {
                                                AppUpdater.openInBrowser(this@MainActivity, info)
                                                updateInfo = null
                                            }) {
                                                Text("Browser")
                                            }
                                            TextButton(onClick = { updateInfo = null }) { Text("Nanti") }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthDeepLink(intent)
    }

    private fun handleAuthDeepLink(intent: Intent?) {
        if (intent?.data == null) return
        val manager = (application as KeuangankuApp).supabaseManager
        lifecycleScope.launch {
            manager.getClient()?.handleDeeplinks(intent)
        }
    }
}

@Composable
private fun WebBottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onAddClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(72.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Home,
                    label = "Dashboard",
                    selected = selectedTab == 0,
                    onClick = { onSelectTab(0) }
                )
                BottomNavItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.ReceiptLong,
                    label = "Transaksi",
                    selected = selectedTab == 1,
                    onClick = { onSelectTab(1) }
                )
                // Center slot label aligned with sibling tabs (never clipped)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAddClick() }
                        .padding(top = 26.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        "Tambah",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                BottomNavItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.TrackChanges,
                    label = "Anggaran",
                    selected = selectedTab == 2,
                    onClick = { onSelectTab(2) }
                )
                BottomNavItem(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.GridView,
                    label = "Lainnya",
                    selected = selectedTab == 3,
                    onClick = { onSelectTab(3) }
                )
            }

            // Raised circular "+" button cleanly positioned above center slot
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-14).dp)
                    .size(50.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(HeroGradientColors))
                    .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .clickable { onAddClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = "Tambah Transaksi",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
