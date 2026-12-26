package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AzahRole
import com.example.data.model.Branch
import com.example.data.model.CashSession
import com.example.data.model.FinanceEntry
import com.example.data.model.Sale
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatCard
import com.example.ui.components.AzahStatusPill
import com.example.ui.theme.AzahAmber
import com.example.ui.theme.AzahCrimson
import com.example.ui.theme.AzahCrimsonContainer
import com.example.ui.theme.AzahEmerald
import com.example.ui.theme.AzahEmeraldContainer
import com.example.util.formatChileDateTime
import com.example.util.formatClp

@Composable
fun FinanceScreen(
    cashSessions: List<CashSession>,
    financeEntries: List<FinanceEntry>,
    sales: List<Sale>,
    branches: List<Branch>,
    role: AzahRole,
    selectedBranchId: String,
    onOpenCash: (String, String, Long) -> Unit,
    onCloseCash: (CashSession, Long) -> Unit,
    onAddFinanceEntry: (FinanceEntry) -> Unit
) {
    if (!role.canViewFinance) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            AzahEmptyState(
                icon = Icons.Filled.Lock,
                title = "Acceso financiero restringido",
                subtitle = "Por seguridad, el rol ${role.displayName} no puede visualizar ni modificar información de caja y finanzas sin autorización."
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showOpenCashDialog by remember { mutableStateOf(false) }
    var closingSession by remember { mutableStateOf<CashSession?>(null) }
    var showFinanceDialog by remember { mutableStateOf(false) }

    val activeBranch = remember(branches, selectedBranchId) {
        branches.firstOrNull { it.id == selectedBranchId } ?: branches.firstOrNull()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cajas y Arqueo") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Ingresos y Gastos") })
        }

        if (selectedTab == 0) {
            val openSession = cashSessions.firstOrNull { it.estado == "ABIERTA" }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    if (openSession == null) {
                        Button(
                            onClick = { showOpenCashDialog = true },
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Filled.PointOfSale, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Abrir Turno de Caja")
                        }
                    } else {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Caja Abierta · ${openSession.branchNombre}", style = MaterialTheme.typography.titleMedium)
                                    AzahStatusPill("ABIERTA", AzahEmeraldContainer, Color(0xFF14532D))
                                }
                                Text("Cajero: ${openSession.cajeroNombre} · Apertura: ${formatChileDateTime(openSession.createdAt)}", style = MaterialTheme.typography.bodySmall)
                                Text("Inicial: ${formatClp(openSession.montoInicialClp)} | Efectivo: ${formatClp(openSession.ingresosEfectivoClp)} | Tarjetas: ${formatClp(openSession.ingresosTarjetaClp)}", style = MaterialTheme.typography.bodySmall)
                                Text("Saldo esperado en caja: ${formatClp(openSession.saldoEsperadoEfectivoClp)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { closingSession = openSession },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Realizar Arqueo y Cerrar Caja")
                                }
                            }
                        }
                    }
                }

                if (cashSessions.isEmpty()) {
                    item {
                        AzahEmptyState(
                            icon = Icons.Filled.PointOfSale,
                            title = "Sin sesiones de caja",
                            subtitle = "Abre una caja para registrar el monto inicial, cobros del POS y arqueo de cierre."
                        )
                    }
                } else {
                    items(cashSessions, key = { it.id }) { session ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${session.branchNombre} · ${session.cajeroNombre}", style = MaterialTheme.typography.titleSmall)
                                    AzahStatusPill(
                                        text = session.estado,
                                        containerColor = if (session.estado == "ABIERTA") AzahEmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    "Total ventas: ${formatClp(session.totalVentasSesionClp)} · Arqueo: ${formatClp(session.arqueoRealClp)} · Dif: ${formatClp(session.diferenciaClp)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(formatChileDateTime(session.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        } else {
            val salesTotal = sales.filter { it.estado == "COMPLETADA" }.sumOf { it.totalClp }
            val extraIngresos = financeEntries.filter { it.tipo == "INGRESO" }.sumOf { it.montoClp }
            val gastosTotal = financeEntries.filter { it.tipo == "GASTO" }.sumOf { it.montoClp }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AzahStatCard(
                            title = "Ingresos Totales",
                            value = formatClp(salesTotal + extraIngresos),
                            subtitle = "Ventas + ingresos",
                            icon = Icons.Filled.AccountBalanceWallet,
                            accentColor = AzahEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        AzahStatCard(
                            title = "Gastos Totales",
                            value = formatClp(gastosTotal),
                            subtitle = "Egresos registrados",
                            icon = Icons.Filled.AccountBalanceWallet,
                            accentColor = AzahCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (role.canEditFinance) {
                    item {
                        Button(
                            onClick = { showFinanceDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Registrar Ingreso o Gasto")
                        }
                    }
                }

                if (financeEntries.isEmpty()) {
                    item {
                        AzahEmptyState(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "Sin movimientos financieros manuales",
                            subtitle = "Registra arriendos, servicios básicos, pagos a proveedores o ingresos adicionales."
                        )
                    }
                } else {
                    items(financeEntries, key = { it.id }) { entry ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.concepto, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${entry.categoria} · ${entry.medioPago} · ${formatChileDateTime(entry.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AzahStatusPill(
                                    text = "${if (entry.tipo == "GASTO") "-" else "+"}${formatClp(entry.montoClp)}",
                                    containerColor = if (entry.tipo == "GASTO") AzahCrimsonContainer else AzahEmeraldContainer,
                                    contentColor = Color(0xFF1E293B)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOpenCashDialog) {
        var initialCash by remember { mutableStateOf("50000") }
        AlertDialog(
            onDismissRequest = { showOpenCashDialog = false },
            title = { Text("Apertura de Caja") },
            text = {
                OutlinedTextField(
                    value = initialCash,
                    onValueChange = { initialCash = it.filter(Char::isDigit) },
                    label = { Text("Fondo inicial CLP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onOpenCash(
                        activeBranch?.id ?: "",
                        activeBranch?.nombre ?: "AZAH Casa Matriz",
                        initialCash.toLongOrNull() ?: 0L
                    )
                    showOpenCashDialog = false
                }) { Text("Abrir Caja") }
            },
            dismissButton = { TextButton(onClick = { showOpenCashDialog = false }) { Text("Cancelar") } }
        )
    }

    closingSession?.let { session ->
        var counted by remember { mutableStateOf(session.saldoEsperadoEfectivoClp.toString()) }
        AlertDialog(
            onDismissRequest = { closingSession = null },
            title = { Text("Arqueo y Cierre de Caja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saldo esperado efectivo: ${formatClp(session.saldoEsperadoEfectivoClp)}")
                    OutlinedTextField(
                        value = counted,
                        onValueChange = { counted = it.filter(Char::isDigit) },
                        label = { Text("Efectivo contado real CLP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCloseCash(session, counted.toLongOrNull() ?: 0L)
                    closingSession = null
                }) { Text("Confirmar Cierre") }
            },
            dismissButton = { TextButton(onClick = { closingSession = null }) { Text("Cancelar") } }
        )
    }

    if (showFinanceDialog) {
        var concepto by remember { mutableStateOf("") }
        var categoria by remember { mutableStateOf("Operación") }
        var tipo by remember { mutableStateOf("GASTO") }
        var monto by remember { mutableStateOf("") }
        var medioPago by remember { mutableStateOf("TRANSFERENCIA") }
        var comprobante by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showFinanceDialog = false },
            title = { Text("Nuevo Movimiento Financiero") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = tipo == "GASTO", onClick = { tipo = "GASTO" }, label = { Text("Gasto") })
                        FilterChip(selected = tipo == "INGRESO", onClick = { tipo = "INGRESO" }, label = { Text("Ingreso") })
                    }
                    OutlinedTextField(value = concepto, onValueChange = { concepto = it }, label = { Text("Concepto *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = categoria, onValueChange = { categoria = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = monto,
                        onValueChange = { monto = it.filter(Char::isDigit) },
                        label = { Text("Monto CLP *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = medioPago, onValueChange = { medioPago = it }, label = { Text("Medio de pago") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = comprobante, onValueChange = { comprobante = it }, label = { Text("N° Factura / Boleta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddFinanceEntry(
                            FinanceEntry(
                                concepto = concepto.trim(),
                                categoria = categoria.trim(),
                                tipo = tipo,
                                montoClp = monto.toLongOrNull() ?: 0L,
                                medioPago = medioPago.trim(),
                                branchId = activeBranch?.id ?: "",
                                comprobante = comprobante.trim()
                            )
                        )
                        showFinanceDialog = false
                    },
                    enabled = concepto.isNotBlank() && (monto.toLongOrNull() ?: 0L) > 0
                ) { Text("Registrar") }
            },
            dismissButton = { TextButton(onClick = { showFinanceDialog = false }) { Text("Cancelar") } }
        )
    }
}
