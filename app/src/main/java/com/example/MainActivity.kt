package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BillingRepository
import com.example.data.local.AppDatabase
import com.example.ui.BillingViewModel
import com.example.ui.i18n.BengaliStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalStrings
import com.example.ui.screens.CommunicationLogScreen
import com.example.ui.screens.CustomerLedgerScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.InvoiceBuilderScreen
import com.example.ui.screens.InvoicePreviewScreen
import com.example.ui.screens.InvoicesListScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.PurchasesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ReturnsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LoknathBillingTheme

sealed interface AppRoute {
    data object Home : AppRoute
    data object Invoices : AppRoute
    data object Parties : AppRoute
    data object Inventory : AppRoute
    data object More : AppRoute
    data object InvoiceBuilder : AppRoute
    data class InvoicePreview(val invoiceId: Long) : AppRoute
    data class CustomerLedger(val customerId: Long) : AppRoute
    data class Payments(val preselectedCustomerId: Long? = null) : AppRoute
    data object Returns : AppRoute
    data object Purchases : AppRoute
    data object Expenses : AppRoute
    data object Reports : AppRoute
    data object Communications : AppRoute
    data object Settings : AppRoute
}

private data class NavTab(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repo = BillingRepository(db)

        setContent {
            val vm: BillingViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return BillingViewModel(repo) as T
                    }
                }
            )
            LoknathBillingApp(vm)
        }
    }
}

@Composable
private fun LoknathBillingApp(vm: BillingViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val metrics by vm.dashboardMetrics.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val returns by vm.returns.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val purchases by vm.purchases.collectAsStateWithLifecycle()
    val commLogs by vm.communicationLogs.collectAsStateWithLifecycle()
    val pinUnlocked by vm.pinUnlocked.collectAsStateWithLifecycle()
    val settingsLoaded by vm.settingsLoaded.collectAsStateWithLifecycle()

    val strings = if (settings.language == "BN") BengaliStrings else EnglishStrings
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.Home) }
    var previousTab by remember { mutableStateOf<AppRoute>(AppRoute.Home) }

    fun openTab(tab: AppRoute) {
        previousTab = tab
        currentRoute = tab
    }

    val showBottomChrome = currentRoute is AppRoute.Home ||
        currentRoute is AppRoute.Invoices ||
        currentRoute is AppRoute.Parties ||
        currentRoute is AppRoute.Inventory ||
        currentRoute is AppRoute.More

    CompositionLocalProvider(LocalStrings provides strings) {
        LoknathBillingTheme(darkTheme = settings.darkMode, isBengali = strings.isBengali) {
            if (settingsLoaded && settings.pinEnabled && !pinUnlocked) {
                PinLockScreen(
                    businessName = settings.businessName,
                    onSubmitPin = { pin, cb -> vm.unlockWithPin(pin, cb) }
                )
            } else {
                val tabs = listOf(
                    NavTab(AppRoute.Home, strings.navHome, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
                    NavTab(AppRoute.Invoices, strings.navInvoices, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_invoices"),
                    NavTab(AppRoute.Parties, strings.navParties, Icons.Filled.Group, Icons.Outlined.Group, "nav_parties"),
                    NavTab(AppRoute.Inventory, strings.navInventory, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_inventory"),
                    NavTab(AppRoute.More, strings.navMore, Icons.Filled.Menu, Icons.Outlined.Menu, "nav_more")
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (showBottomChrome && useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { openTab(tab.route) },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.background,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                if (showBottomChrome && !useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        tabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { openTab(tab.route) },
                                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag(tab.testTag)
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                when (val route = currentRoute) {
                                    AppRoute.Home -> DashboardScreen(
                                        settings = settings,
                                        metrics = metrics,
                                        onToggleLanguage = { vm.toggleLanguage() },
                                        onNewInvoice = { currentRoute = AppRoute.InvoiceBuilder },
                                        onOpenInvoices = { openTab(AppRoute.Invoices) },
                                        onOpenInvoiceDetail = { id -> currentRoute = AppRoute.InvoicePreview(id) },
                                        onOpenPayments = { currentRoute = AppRoute.Payments() },
                                        onOpenProducts = { openTab(AppRoute.Inventory) },
                                        onOpenExpenses = { currentRoute = AppRoute.Expenses },
                                        onOpenPurchases = { currentRoute = AppRoute.Purchases },
                                        onOpenCustomers = { openTab(AppRoute.Parties) },
                                        onOpenReturns = { currentRoute = AppRoute.Returns },
                                        onOpenReports = { currentRoute = AppRoute.Reports }
                                    )

                                    AppRoute.Invoices -> InvoicesListScreen(
                                        invoices = invoices,
                                        onNewInvoice = { currentRoute = AppRoute.InvoiceBuilder },
                                        onOpenInvoice = { id -> currentRoute = AppRoute.InvoicePreview(id) }
                                    )

                                    AppRoute.Parties -> CustomersScreen(
                                        customers = customers,
                                        onSaveCustomer = { c, done -> vm.saveCustomer(c, done) },
                                        onOpenLedger = { id -> currentRoute = AppRoute.CustomerLedger(id) }
                                    )

                                    AppRoute.Inventory -> ProductsScreen(
                                        products = products,
                                        onSaveProduct = { p, done -> vm.saveProduct(p, done) },
                                        onDeleteProduct = { vm.deleteProduct(it) },
                                        onAdjustStock = { id, delta -> vm.adjustStock(id, delta) }
                                    )

                                    AppRoute.More -> MoreHubScreen(
                                        settings = settings,
                                        onOpenPayments = { currentRoute = AppRoute.Payments() },
                                        onOpenReturns = { currentRoute = AppRoute.Returns },
                                        onOpenPurchases = { currentRoute = AppRoute.Purchases },
                                        onOpenExpenses = { currentRoute = AppRoute.Expenses },
                                        onOpenReports = { currentRoute = AppRoute.Reports },
                                        onOpenCommunications = { currentRoute = AppRoute.Communications },
                                        onOpenSettings = { currentRoute = AppRoute.Settings }
                                    )

                                    AppRoute.InvoiceBuilder -> InvoiceBuilderScreen(
                                        settings = settings,
                                        customers = customers,
                                        products = products,
                                        onBack = { currentRoute = previousTab },
                                        onCreateInvoice = { date, cid, cname, cphone, caddr, cgst, supply, items, recv, mode, notes ->
                                            vm.createInvoice(date, cid, cname, cphone, caddr, cgst, supply, items, recv, mode, notes) { newId ->
                                                currentRoute = AppRoute.InvoicePreview(newId)
                                            }
                                        }
                                    )

                                    is AppRoute.InvoicePreview -> {
                                        val iwi = invoices.find { it.invoice.id == route.invoiceId }
                                        if (iwi != null) {
                                            InvoicePreviewScreen(
                                                settings = settings,
                                                invoiceWithItems = iwi,
                                                onBack = { currentRoute = previousTab },
                                                onDelete = {
                                                    vm.deleteInvoice(iwi) { currentRoute = previousTab }
                                                },
                                                onLogComm = { ch, type, body ->
                                                    vm.logComm(iwi.invoice.customerId, iwi.invoice.customerName, iwi.invoice.customerPhone, ch, type, body)
                                                },
                                                onSendSmsGateway = { phone, body ->
                                                    vm.sendSmsGateway(phone, body, iwi.invoice.customerId, iwi.invoice.customerName, "INVOICE")
                                                }
                                            )
                                        } else {
                                            LaunchedEffect(Unit) { currentRoute = previousTab }
                                        }
                                    }

                                    is AppRoute.CustomerLedger -> {
                                        val cust = customers.find { it.id == route.customerId }
                                        if (cust != null) {
                                            CustomerLedgerScreen(
                                                settings = settings,
                                                customer = cust,
                                                invoices = invoices,
                                                payments = payments,
                                                returns = returns,
                                                commLogs = commLogs,
                                                onBack = { currentRoute = AppRoute.Parties },
                                                onSaveCustomer = { vm.saveCustomer(it) },
                                                onDeleteCustomer = {
                                                    vm.deleteCustomer(cust)
                                                    currentRoute = AppRoute.Parties
                                                },
                                                onOpenInvoice = { id -> currentRoute = AppRoute.InvoicePreview(id) },
                                                onCollectPayment = { currentRoute = AppRoute.Payments(it.id) },
                                                onLogComm = { ch, type, body ->
                                                    vm.logComm(cust.id, cust.name, cust.phone, ch, type, body)
                                                },
                                                onSendSmsGateway = { phone, body ->
                                                    vm.sendSmsGateway(phone, body, cust.id, cust.name, "REMINDER")
                                                }
                                            )
                                        } else {
                                            LaunchedEffect(Unit) { currentRoute = AppRoute.Parties }
                                        }
                                    }

                                    is AppRoute.Payments -> PaymentsScreen(
                                        settings = settings,
                                        payments = payments,
                                        customers = customers,
                                        preselectedCustomerId = route.preselectedCustomerId,
                                        onBack = { currentRoute = previousTab },
                                        onRecordPayment = { cid, cname, invId, amt, mode, ref, date, notes ->
                                            vm.recordPayment(cid, cname, invId, amt, mode, ref, date, notes)
                                        },
                                        onDeletePayment = { vm.deletePayment(it) }
                                    )

                                    AppRoute.Returns -> ReturnsScreen(
                                        returns = returns,
                                        customers = customers,
                                        products = products,
                                        onBack = { currentRoute = AppRoute.More },
                                        onRecordReturn = { cid, cname, pid, pname, type, qty, unit, rate, amt, adj, reason, date ->
                                            vm.recordReturn(null, cid, cname, pid, pname, type, qty, unit, rate, amt, adj, reason, date)
                                        },
                                        onDeleteReturn = { vm.deleteReturn(it) }
                                    )

                                    AppRoute.Purchases -> PurchasesScreen(
                                        purchases = purchases,
                                        products = products,
                                        onBack = { currentRoute = AppRoute.More },
                                        onRecordPurchase = { v, ref, pid, pname, qty, unit, cost, date, notes ->
                                            vm.recordPurchase(v, ref, pid, pname, qty, unit, cost, date, notes)
                                        },
                                        onDeletePurchase = { vm.deletePurchase(it) }
                                    )

                                    AppRoute.Expenses -> ExpensesScreen(
                                        expenses = expenses,
                                        onBack = { currentRoute = AppRoute.More },
                                        onSaveExpense = { vm.saveExpense(it) },
                                        onDeleteExpense = { vm.deleteExpense(it) }
                                    )

                                    AppRoute.Reports -> ReportsScreen(
                                        settings = settings,
                                        invoices = invoices,
                                        customers = customers,
                                        payments = payments,
                                        returns = returns,
                                        expenses = expenses,
                                        onBack = { currentRoute = AppRoute.More }
                                    )

                                    AppRoute.Communications -> CommunicationLogScreen(
                                        logs = commLogs,
                                        onBack = { currentRoute = AppRoute.More }
                                    )

                                    AppRoute.Settings -> SettingsScreen(
                                        settings = settings,
                                        onBack = { currentRoute = AppRoute.More },
                                        onSaveSettings = { vm.saveSettings(it) },
                                        onToggleLanguage = { vm.toggleLanguage() },
                                        onToggleDarkMode = { vm.toggleDarkMode() },
                                        onEnablePin = { pin, cb -> vm.enablePin(pin, cb) },
                                        onDisablePin = { vm.disablePin() },
                                        onLockNow = { vm.lockApp() },
                                        onExportBackupJson = { vm.exportBackupJson() },
                                        onRestoreBackupJson = { vm.restoreBackupJson(it) },
                                        onNotify = { vm.emitMessage(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
