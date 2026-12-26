package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AzahRepository
import com.example.data.local.PendingOfflineSale
import com.example.data.local.PreferencesStore
import com.example.data.model.AuditLog
import com.example.data.model.AzahRole
import com.example.data.model.Branch
import com.example.data.model.CartItem
import com.example.data.model.CashSession
import com.example.data.model.Customer
import com.example.data.model.FinanceEntry
import com.example.data.model.InventoryMovement
import com.example.data.model.OnlineOrder
import com.example.data.model.Product
import com.example.data.model.Sale
import com.example.data.model.StaffMember
import com.example.data.model.StoreConfig
import com.example.data.model.Supplier
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class AzahViewModel(
    private val repository: AzahRepository,
    private val prefs: PreferencesStore,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _lastEmittedSale = MutableStateFlow<Sale?>(null)
    val lastEmittedSale: StateFlow<Sale?> = _lastEmittedSale.asStateFlow()

    val darkMode: StateFlow<Boolean?> = prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val selectedBranchId: StateFlow<String> = prefs.selectedBranchIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val pendingOfflineSales: StateFlow<List<PendingOfflineSale>> = prefs.pendingSalesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .asUiState("Error cargando perfil")

    val branches: StateFlow<UiState<List<Branch>>> = repository.observeBranches(currentUserId)
        .asUiState("Error cargando sucursales")

    val products: StateFlow<UiState<List<Product>>> = repository.observeProducts(currentUserId)
        .asUiState("Error cargando productos")

    val inventoryMovements: StateFlow<UiState<List<InventoryMovement>>> = repository.observeInventoryMovements(currentUserId)
        .asUiState("Error cargando movimientos de inventario")

    val sales: StateFlow<UiState<List<Sale>>> = repository.observeSales(currentUserId)
        .asUiState("Error cargando ventas")

    val orders: StateFlow<UiState<List<OnlineOrder>>> = repository.observeOrders(currentUserId)
        .asUiState("Error cargando pedidos online")

    val customers: StateFlow<UiState<List<Customer>>> = repository.observeCustomers(currentUserId)
        .asUiState("Error cargando clientes")

    val suppliers: StateFlow<UiState<List<Supplier>>> = repository.observeSuppliers(currentUserId)
        .asUiState("Error cargando proveedores")

    val cashSessions: StateFlow<UiState<List<CashSession>>> = repository.observeCashSessions(currentUserId)
        .asUiState("Error cargando sesiones de caja")

    val financeEntries: StateFlow<UiState<List<FinanceEntry>>> = repository.observeFinanceEntries(currentUserId)
        .asUiState("Error cargando movimientos financieros")

    val staff: StateFlow<UiState<List<StaffMember>>> = repository.observeStaff(currentUserId)
        .asUiState("Error cargando personal")

    val auditLogs: StateFlow<UiState<List<AuditLog>>> = repository.observeAuditLogs(currentUserId)
        .asUiState("Error cargando auditoría")

    val storeConfig: StateFlow<UiState<StoreConfig>> = repository.observeStoreConfig(currentUserId)
        .asUiState("Error cargando configuración")

    init {
        viewModelScope.launch {
            repository.ensureWorkspaceInitialized(userDisplayName, userEmail)
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> {
        return this
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AzahViewModel", fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun clearEmittedSale() {
        _lastEmittedSale.value = null
    }

    fun showSaleReceipt(sale: Sale) {
        _lastEmittedSale.value = sale
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun setSelectedBranchId(branchId: String) {
        viewModelScope.launch { prefs.setSelectedBranchId(branchId) }
    }

    fun switchRole(role: AzahRole, branchId: String) {
        viewModelScope.launch {
            val res = repository.updateActiveRole(role, branchId)
            _actionMessage.value = if (res.isSuccess) {
                "Rol activo cambiado a ${role.displayName}"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No se pudo cambiar el rol"
            }
        }
    }

    fun loadStarterTemplate() {
        viewModelScope.launch {
            val res = repository.loadDepartmentStoreStarterData()
            _actionMessage.value = if (res.isSuccess) {
                "Catálogo inicial y sucursales AZAH creados en Firestore."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Error al cargar plantilla."
            }
        }
    }

    // --- Productos e Inventario ---
    fun saveProduct(product: Product) {
        viewModelScope.launch {
            val res = repository.saveProduct(product)
            _actionMessage.value = if (res.isSuccess) "Producto guardado." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteProduct(productId: String, name: String) {
        viewModelScope.launch {
            val res = repository.deleteProduct(productId, name)
            _actionMessage.value = if (res.isSuccess) "Producto eliminado." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun recordMovement(
        product: Product,
        tipo: String,
        cantidad: Int,
        sucursalOrigen: String,
        sucursalDestino: String,
        motivo: String
    ) {
        viewModelScope.launch {
            val res = repository.recordInventoryMovement(
                product = product,
                tipo = tipo,
                cantidad = cantidad,
                sucursalOrigen = sucursalOrigen,
                sucursalDestino = sucursalDestino,
                motivo = motivo,
                usuarioNombre = userDisplayName.ifBlank { "Operador" }
            )
            _actionMessage.value = if (res.isSuccess) "Movimiento registrado ($tipo)." else res.exceptionOrNull()?.localizedMessage
        }
    }

    // --- POS Carrito y Venta ---
    fun addToCart(product: Product) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val existing = current[idx]
            if (existing.cantidad < product.stockActual || product.stockActual == 0) {
                current[idx] = existing.copy(cantidad = existing.cantidad + 1)
            }
        } else {
            current.add(CartItem(product, 1))
        }
        _cart.value = current
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        val current = _cart.value.mapNotNull { item ->
            if (item.product.id == productId) {
                val next = item.cantidad + delta
                if (next <= 0) null else item.copy(cantidad = next)
            } else item
        }
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun checkoutCart(
        branchId: String,
        branchNombre: String,
        clienteId: String,
        clienteNombre: String,
        ivaPct: Int,
        descuentoExtraClp: Long,
        medioPago: String,
        openCashSessionId: String?,
        offlineQueueMode: Boolean
    ) {
        val items = _cart.value
        if (items.isEmpty()) return
        val folio = "BOL-${(100000..999999).random()}"

        viewModelScope.launch {
            if (offlineQueueMode) {
                val bruto = items.sumOf { it.subtotalClp }
                val totalClp = (bruto - descuentoExtraClp).coerceAtLeast(0L)
                val divisor = 1.0 + (ivaPct / 100.0)
                val neto = if (divisor > 0) (totalClp / divisor).toLong() else totalClp
                val iva = (totalClp - neto).coerceAtLeast(0L)
                val resumen = items.joinToString(" | ") { "${it.cantidad}x ${it.product.nombre}" }.take(500)
                prefs.enqueueOfflineSale(
                    PendingOfflineSale(
                        localId = UUID.randomUUID().toString(),
                        branchId = branchId,
                        branchNombre = branchNombre,
                        vendedorNombre = userDisplayName.ifBlank { "Vendedor" },
                        clienteId = clienteId,
                        clienteNombre = clienteNombre,
                        itemsResumen = resumen,
                        itemsCount = items.sumOf { it.cantidad },
                        subtotalNeto = neto,
                        ivaMonto = iva,
                        ivaPct = ivaPct,
                        descuentoTotal = descuentoExtraClp,
                        totalClp = totalClp,
                        medioPago = medioPago,
                        productDeductions = items.map { it.product.id to it.cantidad }
                    )
                )
                _cart.value = emptyList()
                _lastEmittedSale.value = Sale(
                    folio = "$folio-OFF",
                    branchId = branchId,
                    branchNombre = branchNombre,
                    vendedorNombre = userDisplayName.ifBlank { "Vendedor" },
                    clienteNombre = clienteNombre,
                    itemsResumen = resumen,
                    itemsCount = items.sumOf { it.cantidad },
                    subtotalNeto = neto,
                    ivaMonto = iva,
                    ivaPct = ivaPct,
                    descuentoTotal = descuentoExtraClp,
                    totalClp = totalClp,
                    medioPago = medioPago
                )
                _actionMessage.value = "Venta guardada en cola offline local. Sincronice al recuperar conexión."
                return@launch
            }

            val res = repository.createSaleAndDeductStock(
                folio = folio,
                branchId = branchId,
                branchNombre = branchNombre,
                vendedorNombre = userDisplayName.ifBlank { "Vendedor" },
                clienteId = clienteId,
                clienteNombre = clienteNombre,
                cartItems = items,
                ivaPct = ivaPct,
                descuentoExtraClp = descuentoExtraClp,
                medioPago = medioPago,
                openCashSessionId = openCashSessionId
            )
            if (res.isSuccess) {
                _cart.value = emptyList()
                _lastEmittedSale.value = res.getOrNull()
                _actionMessage.value = "Boleta $folio emitida correctamente."
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al emitir boleta."
            }
        }
    }

    fun syncOfflineSales(productsList: List<Product>, openCashSessionId: String?) {
        val pending = pendingOfflineSales.value
        if (pending.isEmpty()) return
        viewModelScope.launch {
            var synced = 0
            pending.forEach { p ->
                val cartItems = p.productDeductions.mapNotNull { (pid, qty) ->
                    val prod = productsList.firstOrNull { it.id == pid } ?: Product(id = pid, nombre = "Producto POS", precioVenta = p.totalClp)
                    CartItem(prod, qty)
                }
                val res = repository.createSaleAndDeductStock(
                    folio = "BOL-${(100000..999999).random()}",
                    branchId = p.branchId,
                    branchNombre = p.branchNombre,
                    vendedorNombre = p.vendedorNombre,
                    clienteId = p.clienteId,
                    clienteNombre = p.clienteNombre,
                    cartItems = cartItems.ifEmpty { listOf(CartItem(Product(nombre = p.itemsResumen, precioVenta = p.totalClp), 1)) },
                    ivaPct = p.ivaPct,
                    descuentoExtraClp = p.descuentoTotal,
                    medioPago = p.medioPago,
                    openCashSessionId = openCashSessionId
                )
                if (res.isSuccess) {
                    prefs.removeOfflineSale(p.localId)
                    synced++
                }
            }
            _actionMessage.value = "Sincronizadas $synced venta(s) offline con Firestore."
        }
    }

    fun updateSaleStatus(saleId: String, folio: String, newStatus: String) {
        viewModelScope.launch {
            val res = repository.updateSaleStatus(saleId, folio, newStatus, userDisplayName.ifBlank { "Supervisor" })
            _actionMessage.value = if (res.isSuccess) "Venta $folio marcada como $newStatus." else res.exceptionOrNull()?.localizedMessage
        }
    }

    // --- Pedidos Online ---
    fun createOrder(order: OnlineOrder) {
        viewModelScope.launch {
            val res = repository.createOrder(order)
            _actionMessage.value = if (res.isSuccess) "Pedido ${order.numeroPedido} registrado." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun updateOrderStatus(orderId: String, numeroPedido: String, newStatus: String, repartidor: String) {
        viewModelScope.launch {
            val res = repository.updateOrderStatus(orderId, numeroPedido, newStatus, repartidor)
            _actionMessage.value = if (res.isSuccess) "Pedido $numeroPedido actualizado a $newStatus." else res.exceptionOrNull()?.localizedMessage
        }
    }

    // --- Clientes, Proveedores, Caja, Finanzas, Personal, Sucursales, Config ---
    fun saveCustomer(customer: Customer) {
        viewModelScope.launch {
            val res = repository.saveCustomer(customer)
            _actionMessage.value = if (res.isSuccess) "Cliente guardado." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveSupplier(supplier: Supplier) {
        viewModelScope.launch {
            val res = repository.saveSupplier(supplier)
            _actionMessage.value = if (res.isSuccess) "Proveedor actualizado." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun openCashSession(branchId: String, branchNombre: String, montoInicialClp: Long) {
        viewModelScope.launch {
            val res = repository.openCashSession(branchId, branchNombre, userDisplayName.ifBlank { "Cajero" }, montoInicialClp)
            _actionMessage.value = if (res.isSuccess) "Caja abierta en $branchNombre." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun closeCashSession(session: CashSession, arqueoRealClp: Long) {
        viewModelScope.launch {
            val res = repository.closeCashSession(session, arqueoRealClp)
            _actionMessage.value = if (res.isSuccess) "Cierre y arqueo de caja registrado." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun addFinanceEntry(entry: FinanceEntry) {
        viewModelScope.launch {
            val res = repository.addFinanceEntry(entry)
            _actionMessage.value = if (res.isSuccess) "Movimiento financiero registrado." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveStaffMember(member: StaffMember) {
        viewModelScope.launch {
            val res = repository.saveStaffMember(member)
            _actionMessage.value = if (res.isSuccess) "Usuario y rol guardados." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveBranch(branch: Branch) {
        viewModelScope.launch {
            val res = repository.saveBranch(branch)
            _actionMessage.value = if (res.isSuccess) "Sucursal guardada." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveStoreConfig(config: StoreConfig) {
        viewModelScope.launch {
            val res = repository.saveStoreConfig(config)
            _actionMessage.value = if (res.isSuccess) "Configuración AZAH guardada." else res.exceptionOrNull()?.localizedMessage
        }
    }
}
