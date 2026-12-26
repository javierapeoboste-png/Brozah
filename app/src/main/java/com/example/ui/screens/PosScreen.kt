package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PendingOfflineSale
import com.example.data.model.AzahRole
import com.example.data.model.Branch
import com.example.data.model.CartItem
import com.example.data.model.CashSession
import com.example.data.model.Customer
import com.example.data.model.Product
import com.example.data.model.Sale
import com.example.data.model.StoreConfig
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatusPill
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.theme.AzahAmberContainer
import com.example.ui.theme.AzahCharcoal
import com.example.ui.theme.AzahCrimsonContainer
import com.example.ui.theme.AzahEmeraldContainer
import com.example.ui.theme.AzahLime
import com.example.util.formatChileDateTime
import com.example.util.formatClp

@Composable
fun PosScreen(
    products: List<Product>,
    sales: List<Sale>,
    customers: List<Customer>,
    branches: List<Branch>,
    cashSessions: List<CashSession>,
    cart: List<CartItem>,
    pendingOfflineSales: List<PendingOfflineSale>,
    storeConfig: StoreConfig,
    role: AzahRole,
    selectedBranchId: String,
    onAddToCart: (Product) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onClearCart: () -> Unit,
    onCheckout: (String, String, String, String, Int, Long, String, String?, Boolean) -> Unit,
    onSyncOffline: (List<Product>, String?) -> Unit,
    onShowReceipt: (Sale) -> Unit,
    onVoidSale: (String, String, String) -> Unit,
    onOpenCashDrawerShortcut: () -> Unit
) {
    if (!role.canAccessPos) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            AzahEmptyState(
                icon = Icons.Filled.PointOfSale,
                title = "Acceso restringido por rol",
                subtitle = "El rol ${role.displayName} no tiene permisos para operar el terminal POS."
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var selectedPayMethod by remember { mutableStateOf("DEBITO") }
    var discountInput by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var offlineMode by remember { mutableStateOf(false) }

    val openSession = remember(cashSessions, selectedBranchId) {
        cashSessions.firstOrNull {
            it.estado == "ABIERTA" && (selectedBranchId.isBlank() || it.branchId == selectedBranchId)
        } ?: cashSessions.firstOrNull { it.estado == "ABIERTA" }
    }
    val activeBranch = remember(branches, selectedBranchId) {
        branches.firstOrNull { it.id == selectedBranchId } ?: branches.firstOrNull()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Terminal POS") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Boletas (${sales.size})") })
        }

        if (selectedTab == 0) {
            val filteredProducts = remember(products, search) {
                val q = search.trim().lowercase()
                products.filter { p ->
                    p.estado != "INACTIVO" && (q.isEmpty() ||
                        p.nombre.lowercase().contains(q) ||
                        p.sku.lowercase().contains(q) ||
                        p.codigoBarras.lowercase().contains(q))
                }
            }
            val bruto = cart.sumOf { it.subtotalClp }
            val rawDiscount = discountInput.toLongOrNull() ?: 0L
            val maxAllowedDiscount = if (role.canVoidSale) bruto else (bruto * 0.05).toLong()
            val discountApplied = rawDiscount.coerceIn(0L, maxAllowedDiscount)
            val totalClp = (bruto - discountApplied).coerceAtLeast(0L)
            val divisor = 1.0 + (storeConfig.ivaPct / 100.0)
            val neto = if (divisor > 0) (totalClp / divisor).toLong() else totalClp
            val iva = (totalClp - neto).coerceAtLeast(0L)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Estado de caja y modo offline
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (openSession != null) "Caja Abierta: ${openSession.branchNombre}"
                                        else "Sin caja abierta en turno",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "IVA configurable: ${storeConfig.ivaPct}% · Sucursal: ${activeBranch?.nombre ?: "Casa Matriz"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (openSession == null) {
                                    OutlinedButton(onClick = onOpenCashDrawerShortcut) {
                                        Text("Abrir Caja")
                                    }
                                } else {
                                    AzahStatusPill("OPERATIVA", AzahEmeraldContainer, Color(0xFF14532D))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        if (offlineMode) Icons.Filled.CloudOff else Icons.Filled.CloudSync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Modo POS Offline", style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = offlineMode, onCheckedChange = { offlineMode = it })
                            }

                            if (pendingOfflineSales.isNotEmpty()) {
                                Button(
                                    onClick = { onSyncOffline(products, openSession?.id) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Sincronizar ${pendingOfflineSales.size} venta(s) offline")
                                }
                            }
                        }
                    }
                }

                // Buscador + Escáner
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Buscar o escanear SKU / EAN-13...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { showScanner = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(54.dp).testTag("pos_scan_button")
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear código")
                        }
                    }
                }

                // Catálogo rápido para agregar al carrito
                if (filteredProducts.isEmpty()) {
                    item {
                        AzahEmptyState(
                            icon = Icons.Filled.ShoppingCart,
                            title = "Sin productos disponibles",
                            subtitle = "Agrega productos en el módulo Productos o limpia el buscador para vender en POS."
                        )
                    }
                } else {
                    items(filteredProducts.take(12), key = { it.id }) { prod ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.nombre, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${prod.sku} · Stock: ${prod.stockActual} · ${formatClp(prod.precioFinalClp)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onAddToCart(prod) },
                                    enabled = prod.stockActual > 0,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Agregar al carrito")
                                }
                            }
                        }
                    }
                }

                // Carrito de compra y Checkout
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Carrito de Venta (${cart.sumOf { it.cantidad }})", style = MaterialTheme.typography.titleMedium)
                                if (cart.isNotEmpty()) {
                                    TextButton(onClick = onClearCart) { Text("Vaciar") }
                                }
                            }

                            if (cart.isEmpty()) {
                                Text(
                                    "Toca + en cualquier producto o escanea un código de barras para armar la boleta.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                cart.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.product.nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${formatClp(item.product.precioFinalClp)} c/u · Subtotal ${formatClp(item.subtotalClp)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onUpdateCartQty(item.product.id, -1) }) {
                                                Icon(Icons.Filled.Remove, contentDescription = "Restar cantidad")
                                            }
                                            Text("${item.cantidad}", style = MaterialTheme.typography.titleSmall)
                                            IconButton(onClick = { onUpdateCartQty(item.product.id, 1) }) {
                                                Icon(Icons.Filled.Add, contentDescription = "Sumar cantidad")
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()

                                // Cliente opcional
                                if (customers.isNotEmpty()) {
                                    Text("Cliente en Boleta", style = MaterialTheme.typography.labelMedium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            FilterChip(
                                                selected = selectedCustomer == null,
                                                onClick = { selectedCustomer = null },
                                                label = { Text("Público General") }
                                            )
                                        }
                                        items(customers, key = { it.id }) { cust ->
                                            FilterChip(
                                                selected = selectedCustomer?.id == cust.id,
                                                onClick = { selectedCustomer = cust },
                                                label = { Text(cust.nombre) }
                                            )
                                        }
                                    }
                                }

                                // Descuento autorizado
                                OutlinedTextField(
                                    value = discountInput,
                                    onValueChange = { discountInput = it.filter(Char::isDigit) },
                                    label = {
                                        Text(
                                            if (role.canVoidSale) "Descuento autorizado CLP"
                                            else "Descuento CLP (Máx 5%: ${formatClp(maxAllowedDiscount)})"
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Medio de Pago", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("EFECTIVO", "DEBITO", "CREDITO", "TRANSFERENCIA", "WEBPAY")) { method ->
                                        FilterChip(
                                            selected = selectedPayMethod == method,
                                            onClick = { selectedPayMethod = method },
                                            label = { Text(method) }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Neto: ${formatClp(neto)} | IVA (${storeConfig.ivaPct}%): ${formatClp(iva)}", style = MaterialTheme.typography.bodySmall)
                                        Text("TOTAL A PAGAR", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Text(formatClp(totalClp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        onCheckout(
                                            activeBranch?.id ?: "",
                                            activeBranch?.nombre ?: "AZAH Casa Matriz",
                                            selectedCustomer?.id ?: "",
                                            selectedCustomer?.nombre ?: "Público General",
                                            storeConfig.ivaPct,
                                            discountApplied,
                                            selectedPayMethod,
                                            openSession?.id,
                                            offlineMode
                                        )
                                        discountInput = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AzahCharcoal,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("checkout_emit_receipt_button")
                                ) {
                                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = AzahLime)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Emitir Boleta con Logo AZAH", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (sales.isEmpty()) {
                    item {
                        AzahEmptyState(
                            icon = Icons.Filled.ReceiptLong,
                            title = "Sin boletas emitidas",
                            subtitle = "Las ventas completadas en el POS aparecerán aquí con opción de ver, imprimir o compartir PDF."
                        )
                    }
                } else {
                    items(sales, key = { it.id }) { sale ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${sale.folio} · ${formatClp(sale.totalClp)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    AzahStatusPill(
                                        text = sale.estado,
                                        containerColor = when (sale.estado) {
                                            "COMPLETADA" -> AzahEmeraldContainer
                                            "DEVUELTA" -> AzahAmberContainer
                                            else -> AzahCrimsonContainer
                                        },
                                        contentColor = Color(0xFF1E293B)
                                    )
                                }
                                Text(sale.itemsResumen, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${sale.medioPago} · ${sale.clienteNombre} · ${formatChileDateTime(sale.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onShowReceipt(sale) }) {
                                        Text("Ver Boleta")
                                    }
                                    if (sale.estado == "COMPLETADA" && role.canVoidSale) {
                                        TextButton(onClick = { onVoidSale(sale.id, sale.folio, "DEVUELTA") }) {
                                            Text("Devolver")
                                        }
                                        TextButton(onClick = { onVoidSale(sale.id, sale.folio, "ANULADA") }) {
                                            Text("Anular", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onCodeScanned = { code ->
                showScanner = false
                val match = products.firstOrNull {
                    it.codigoBarras.equals(code, ignoreCase = true) ||
                        it.sku.equals(code, ignoreCase = true)
                }
                if (match != null) {
                    onAddToCart(match)
                } else {
                    search = code
                }
            },
            onDismiss = { showScanner = false }
        )
    }
}
