package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.model.AzahRole
import com.example.data.model.StoreConfig
import com.example.data.model.UiState
import com.example.ui.components.AzahStatusPill
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.screens.CustomersSuppliersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.OrdersMapScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffAndRolesScreen
import com.example.ui.theme.AzahLimeSoft
import com.example.viewmodel.AzahViewModel
import kotlinx.coroutines.launch

enum class AzahModule(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Filled.Dashboard),
    POS("Punto de Venta", Icons.Filled.PointOfSale),
    PRODUCTS("Productos", Icons.Filled.Inventory),
    INVENTORY("Inventario", Icons.Filled.Inventory2),
    ORDERS("Pedidos y Mapa", Icons.Filled.LocalShipping),
    CUSTOMERS_SUPPLIERS("Clientes / Prov.", Icons.Filled.Groups),
    FINANCE("Caja y Finanzas", Icons.Filled.AccountBalanceWallet),
    STAFF("Personal y Roles", Icons.Filled.AdminPanelSettings),
    REPORTS("Reportes", Icons.Filled.Assessment),
    SETTINGS("Configuración", Icons.Filled.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzahAppScaffold(
    viewModel: AzahViewModel,
    userEmail: String,
    isDarkMode: Boolean,
    onSignOutComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var currentModuleName by rememberSaveable { mutableStateOf(AzahModule.DASHBOARD.name) }
    val currentModule = AzahModule.entries.firstOrNull { it.name == currentModuleName } ?: AzahModule.DASHBOARD

    BackHandler(enabled = currentModule != AzahModule.DASHBOARD) {
        currentModuleName = AzahModule.DASHBOARD.name
    }

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val branchesState by viewModel.branches.collectAsStateWithLifecycle()
    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val movementsState by viewModel.inventoryMovements.collectAsStateWithLifecycle()
    val salesState by viewModel.sales.collectAsStateWithLifecycle()
    val ordersState by viewModel.orders.collectAsStateWithLifecycle()
    val customersState by viewModel.customers.collectAsStateWithLifecycle()
    val suppliersState by viewModel.suppliers.collectAsStateWithLifecycle()
    val cashState by viewModel.cashSessions.collectAsStateWithLifecycle()
    val financeState by viewModel.financeEntries.collectAsStateWithLifecycle()
    val staffState by viewModel.staff.collectAsStateWithLifecycle()
    val auditState by viewModel.auditLogs.collectAsStateWithLifecycle()
    val configState by viewModel.storeConfig.collectAsStateWithLifecycle()

    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val pendingOfflineSales by viewModel.pendingOfflineSales.collectAsStateWithLifecycle()
    val selectedBranchId by viewModel.selectedBranchId.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val lastEmittedSale by viewModel.lastEmittedSale.collectAsStateWithLifecycle()

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val activeProfile = (profileState as? UiState.Success)?.data
    val activeRole = AzahRole.fromString(activeProfile?.activeRole ?: AzahRole.ADMINISTRADOR.name)
    val branches = (branchesState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val movements = (movementsState as? UiState.Success)?.data ?: emptyList()
    val sales = (salesState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val suppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
    val cashSessions = (cashState as? UiState.Success)?.data ?: emptyList()
    val financeEntries = (financeState as? UiState.Success)?.data ?: emptyList()
    val staffList = (staffState as? UiState.Success)?.data ?: emptyList()
    val auditLogs = (auditState as? UiState.Success)?.data ?: emptyList()
    val storeConfig = (configState as? UiState.Success)?.data ?: StoreConfig()

    val firstError = listOf(productsState, salesState, ordersState, branchesState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp)
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.azah_logo),
                                contentDescription = "Logo AZAH",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .height(34.dp)
                                    .width(96.dp)
                            )
                            Column {
                                Text("AZAH ADMIN", style = MaterialTheme.typography.titleSmall, color = Color(0xFF141714))
                                Text(activeRole.displayName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF28A800))
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    AzahModule.entries.forEach { module ->
                        NavigationDrawerItem(
                            label = { Text(module.label) },
                            icon = { Icon(module.icon, contentDescription = null) },
                            selected = currentModule == module,
                            onClick = {
                                currentModuleName = module.name
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("drawer_menu_button")
                        ) {
                            Icon(Icons.Filled.Menu, contentDescription = "Abrir menú de módulos")
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.azah_logo),
                                    contentDescription = "AZAH",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                        .height(22.dp)
                                        .width(64.dp)
                                )
                            }
                            Text(
                                text = currentModule.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        AzahStatusPill(
                            text = activeRole.displayName,
                            containerColor = AzahLimeSoft,
                            contentColor = Color(0xFF141714)
                        )
                        IconButton(onClick = { viewModel.setDarkMode(!isDarkMode) }) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Cambiar modo claro/oscuro"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf(
                        AzahModule.DASHBOARD,
                        AzahModule.POS,
                        AzahModule.PRODUCTS,
                        AzahModule.ORDERS,
                        AzahModule.FINANCE
                    ).forEach { tab ->
                        NavigationBarItem(
                            selected = currentModule == tab,
                            onClick = { currentModuleName = tab.name },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    when (tab) {
                                        AzahModule.DASHBOARD -> "Inicio"
                                        AzahModule.POS -> "POS"
                                        AzahModule.PRODUCTS -> "Productos"
                                        AzahModule.ORDERS -> "Pedidos"
                                        AzahModule.FINANCE -> "Caja"
                                        else -> tab.label
                                    }
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                when {
                    productsState is UiState.Loading && salesState is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(10.dp))
                                Text("Sincronizando AZAH Admin con Firestore...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    firstError != null -> {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Error de sincronización: ${firstError.message}",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    else -> {
                        when (currentModule) {
                            AzahModule.DASHBOARD -> DashboardScreen(
                                products = products,
                                sales = sales,
                                orders = orders,
                                branches = branches,
                                financeEntries = financeEntries,
                                selectedBranchId = selectedBranchId,
                                onNavigateToPos = { currentModuleName = AzahModule.POS.name },
                                onNavigateToInventory = { currentModuleName = AzahModule.INVENTORY.name },
                                onNavigateToOrders = { currentModuleName = AzahModule.ORDERS.name },
                                onLoadStarterTemplate = { viewModel.loadStarterTemplate() }
                            )
                            AzahModule.POS -> PosScreen(
                                products = products,
                                sales = sales,
                                customers = customers,
                                branches = branches,
                                cashSessions = cashSessions,
                                cart = cart,
                                pendingOfflineSales = pendingOfflineSales,
                                storeConfig = storeConfig,
                                role = activeRole,
                                selectedBranchId = selectedBranchId,
                                onAddToCart = viewModel::addToCart,
                                onUpdateCartQty = viewModel::updateCartQuantity,
                                onClearCart = viewModel::clearCart,
                                onCheckout = viewModel::checkoutCart,
                                onSyncOffline = viewModel::syncOfflineSales,
                                onShowReceipt = viewModel::showSaleReceipt,
                                onVoidSale = viewModel::updateSaleStatus,
                                onOpenCashDrawerShortcut = { currentModuleName = AzahModule.FINANCE.name }
                            )
                            AzahModule.PRODUCTS -> ProductsScreen(
                                products = products,
                                branches = branches,
                                role = activeRole,
                                selectedBranchId = selectedBranchId,
                                onSaveProduct = viewModel::saveProduct,
                                onDeleteProduct = viewModel::deleteProduct
                            )
                            AzahModule.INVENTORY -> InventoryScreen(
                                products = products,
                                movements = movements,
                                branches = branches,
                                role = activeRole,
                                onRecordMovement = viewModel::recordMovement,
                                onSaveBranch = viewModel::saveBranch
                            )
                            AzahModule.ORDERS -> OrdersMapScreen(
                                orders = orders,
                                branches = branches,
                                role = activeRole,
                                onCreateOrder = viewModel::createOrder,
                                onUpdateStatus = viewModel::updateOrderStatus
                            )
                            AzahModule.CUSTOMERS_SUPPLIERS -> CustomersSuppliersScreen(
                                customers = customers,
                                suppliers = suppliers,
                                onSaveCustomer = viewModel::saveCustomer,
                                onSaveSupplier = viewModel::saveSupplier
                            )
                            AzahModule.FINANCE -> FinanceScreen(
                                cashSessions = cashSessions,
                                financeEntries = financeEntries,
                                sales = sales,
                                branches = branches,
                                role = activeRole,
                                selectedBranchId = selectedBranchId,
                                onOpenCash = viewModel::openCashSession,
                                onCloseCash = viewModel::closeCashSession,
                                onAddFinanceEntry = viewModel::addFinanceEntry
                            )
                            AzahModule.STAFF -> StaffAndRolesScreen(
                                staff = staffList,
                                auditLogs = auditLogs,
                                branches = branches,
                                activeRole = activeRole,
                                activeBranchId = selectedBranchId,
                                onSwitchRole = viewModel::switchRole,
                                onSaveStaff = viewModel::saveStaffMember
                            )
                            AzahModule.REPORTS -> ReportsScreen(
                                products = products,
                                sales = sales,
                                financeEntries = financeEntries,
                                storeConfig = storeConfig,
                                role = activeRole
                            )
                            AzahModule.SETTINGS -> SettingsScreen(
                                storeConfig = storeConfig,
                                role = activeRole,
                                userEmail = userEmail,
                                isDarkMode = isDarkMode,
                                onToggleDarkMode = viewModel::setDarkMode,
                                onSaveConfig = viewModel::saveStoreConfig,
                                onLoadStarterTemplate = viewModel::loadStarterTemplate,
                                onSignOut = {
                                    signOutUser(credentialManager, scope, onSignOutComplete)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    lastEmittedSale?.let { sale ->
        ReceiptPreviewDialog(
            sale = sale,
            config = storeConfig,
            onDismiss = viewModel::clearEmittedSale
        )
    }
}
