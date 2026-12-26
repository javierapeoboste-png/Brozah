package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AuditLog
import com.example.data.model.AzahRole
import com.example.data.model.Branch
import com.example.data.model.FinanceEntry
import com.example.data.model.Product
import com.example.data.model.Sale
import com.example.data.model.StaffMember
import com.example.data.model.StoreConfig
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatusPill
import com.example.ui.theme.AzahCharcoal
import com.example.ui.theme.AzahEmeraldContainer
import com.example.ui.theme.AzahLime
import com.example.util.ExportManager
import com.example.util.formatChileDateTime
import com.example.util.formatClp

@Composable
fun StaffAndRolesScreen(
    staff: List<StaffMember>,
    auditLogs: List<AuditLog>,
    branches: List<Branch>,
    activeRole: AzahRole,
    activeBranchId: String,
    onSwitchRole: (AzahRole, String) -> Unit,
    onSaveStaff: (StaffMember) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingMember by remember { mutableStateOf<StaffMember?>(null) }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0 && activeRole.canManageStaff) {
                FloatingActionButton(onClick = { editingMember = StaffMember(branchId = activeBranchId) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Agregar colaborador")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Personal y Roles") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Auditoría (${auditLogs.size})") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Simulador / Selector de Rol Activo", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Rol actual: ${activeRole.displayName} — ${activeRole.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(AzahRole.entries) { role ->
                                        FilterChip(
                                            selected = activeRole == role,
                                            onClick = { onSwitchRole(role, activeBranchId) },
                                            label = { Text(role.displayName) }
                                        )
                                    }
                                }
                                Text(
                                    "Permisos: POS=${siNo(activeRole.canAccessPos)} · Anular=${siNo(activeRole.canVoidSale)} · Finanzas=${siNo(activeRole.canEditFinance)} · Personal=${siNo(activeRole.canManageStaff)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (staff.isEmpty()) {
                        item {
                            AzahEmptyState(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = "Sin colaboradores registrados",
                                subtitle = "Asigna roles de Administrador, Gerente, Supervisor, Vendedor, Bodeguero o Cajero.",
                                actionLabel = if (activeRole.canManageStaff) "Agregar usuario" else null,
                                onAction = if (activeRole.canManageStaff) { { editingMember = StaffMember(branchId = activeBranchId) } } else null
                            )
                        }
                    } else {
                        items(staff, key = { it.id }) { member ->
                            val roleEnum = AzahRole.fromString(member.rol)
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
                                        Text(member.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(member.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        AzahStatusPill(roleEnum.displayName, AzahEmeraldContainer, Color(0xFF14532D))
                                        if (activeRole.canManageStaff) {
                                            TextButton(onClick = { editingMember = member }) { Text("Editar") }
                                        }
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
                    if (auditLogs.isEmpty()) {
                        item {
                            AzahEmptyState(
                                icon = Icons.Filled.Description,
                                title = "Sin registros de auditoría",
                                subtitle = "Cada venta, anulación, cambio de rol o movimiento administrativo queda registrado automáticamente."
                            )
                        }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${log.modulo} · ${log.accion}", style = MaterialTheme.typography.titleSmall)
                                        Text(log.actorRol, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(log.detalle, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${log.actorNombre} · ${formatChileDateTime(log.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingMember?.let { initial ->
        var nombre by remember { mutableStateOf(initial.nombre) }
        var email by remember { mutableStateOf(initial.email) }
        var selectedRole by remember { mutableStateOf(AzahRole.fromString(initial.rol)) }

        AlertDialog(
            onDismissRequest = { editingMember = null },
            title = { Text(if (initial.id.isBlank()) "Nuevo Usuario AZAH" else "Editar Usuario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo electrónico *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Rol asignado", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AzahRole.entries) { r ->
                            FilterChip(selected = selectedRole == r, onClick = { selectedRole = r }, label = { Text(r.displayName) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveStaff(
                            initial.copy(
                                nombre = nombre.trim(),
                                email = email.trim(),
                                rol = selectedRole.name,
                                branchId = branches.firstOrNull()?.id ?: initial.branchId
                            )
                        )
                        editingMember = null
                    },
                    enabled = nombre.isNotBlank() && email.contains("@")
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { editingMember = null }) { Text("Cancelar") } }
        )
    }
}

private fun siNo(v: Boolean): String = if (v) "Sí" else "No"

@Composable
fun ReportsScreen(
    products: List<Product>,
    sales: List<Sale>,
    financeEntries: List<FinanceEntry>,
    storeConfig: StoreConfig,
    role: AzahRole
) {
    if (!role.canExportReports) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            AzahEmptyState(
                icon = Icons.Filled.Lock,
                title = "Reportes restringidos",
                subtitle = "El rol ${role.displayName} no tiene permisos para visualizar o exportar reportes comerciales."
            )
        }
        return
    }

    val context = LocalContext.current
    val completedSales = remember(sales) { sales.filter { it.estado == "COMPLETADA" } }
    val totalSalesClp = completedSales.sumOf { it.totalClp }
    val totalExpensesClp = financeEntries.filter { it.tipo == "GASTO" }.sumOf { it.montoClp }
    val inventoryValuedClp = products.sumOf { it.precioCompra * it.stockActual }
    val netProfitClp = totalSalesClp - totalExpensesClp

    val salesBySeller = remember(completedSales) {
        completedSales.groupBy { it.vendedorNombre }.mapValues { (_, list) -> list.sumOf { it.totalClp } }
    }
    val salesByPayment = remember(completedSales) {
        completedSales.groupBy { it.medioPago }.mapValues { (_, list) -> list.sumOf { it.totalClp } }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Assessment, contentDescription = null)
                        Text("Exportación Ejecutiva", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Genera informes consolidados en formato PDF (con logo AZAH) o planilla Excel (.csv UTF-8).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val rows = buildList {
                                    add("Ventas Completadas (${completedSales.size})" to formatClp(totalSalesClp))
                                    add("Gastos Registrados" to formatClp(totalExpensesClp))
                                    add("Ganancia Operacional" to formatClp(netProfitClp))
                                    add("Inventario Valorizado (Costo)" to formatClp(inventoryValuedClp))
                                    salesBySeller.forEach { (seller, amt) ->
                                        add("Vendedor: $seller" to formatClp(amt))
                                    }
                                    salesByPayment.forEach { (pay, amt) ->
                                        add("Medio de Pago: $pay" to formatClp(amt))
                                    }
                                }
                                ExportManager.exportReportPdfAndShare(
                                    context = context,
                                    reportTitle = "Reporte Comercial AZAH Admin",
                                    subtitle = "Moneda CLP · Fecha exportación",
                                    rows = rows,
                                    config = storeConfig
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AzahCharcoal, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = AzahLime, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val headers = listOf("Folio", "Fecha", "Sucursal", "Vendedor", "Cliente", "Medio Pago", "Total CLP", "Estado")
                                val rows = sales.map {
                                    listOf(
                                        it.folio,
                                        formatChileDateTime(it.createdAt),
                                        it.branchNombre,
                                        it.vendedorNombre,
                                        it.clienteNombre,
                                        it.medioPago,
                                        it.totalClp.toString(),
                                        it.estado
                                    )
                                }
                                ExportManager.exportExcelCsvAndShare(context, "ventas_azah", headers, rows)
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel (.csv)")
                        }
                    }
                }
            }
        }

        item {
            ReportSummaryCard(
                title = "Resumen Financiero y Valorización",
                entries = listOf(
                    "Ventas brutas completadas" to formatClp(totalSalesClp),
                    "Gastos operacionales" to formatClp(totalExpensesClp),
                    "Ganancia neta" to formatClp(netProfitClp),
                    "Inventario valorizado (costo)" to formatClp(inventoryValuedClp),
                    "Productos activos en catálogo" to "${products.size} ítems"
                )
            )
        }

        if (salesBySeller.isNotEmpty()) {
            item {
                ReportSummaryCard(
                    title = "Ventas por Vendedor",
                    entries = salesBySeller.map { it.key to formatClp(it.value) }
                )
            }
        }

        if (salesByPayment.isNotEmpty()) {
            item {
                ReportSummaryCard(
                    title = "Ventas por Medio de Pago",
                    entries = salesByPayment.map { it.key to formatClp(it.value) }
                )
            }
        }
    }
}

@Composable
private fun ReportSummaryCard(title: String, entries: List<Pair<String, String>>) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            entries.forEach { (k, v) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(k, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    storeConfig: StoreConfig,
    role: AzahRole,
    userEmail: String,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSaveConfig: (StoreConfig) -> Unit,
    onLoadStarterTemplate: () -> Unit,
    onSignOut: () -> Unit
) {
    var razonSocial by remember(storeConfig.razonSocial) { mutableStateOf(storeConfig.razonSocial) }
    var rutEmpresa by remember(storeConfig.rutEmpresa) { mutableStateOf(storeConfig.rutEmpresa) }
    var giro by remember(storeConfig.giro) { mutableStateOf(storeConfig.giro) }
    var ivaPct by remember(storeConfig.ivaPct) { mutableStateOf(storeConfig.ivaPct.toString()) }
    var notifStock by remember(storeConfig.notificacionesStockBajo) { mutableStateOf(storeConfig.notificacionesStockBajo) }
    var notifOrders by remember(storeConfig.notificacionesPedidos) { mutableStateOf(storeConfig.notificacionesPedidos) }
    var offlineSync by remember(storeConfig.offlinePosSync) { mutableStateOf(storeConfig.offlinePosSync) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.azah_logo),
                        contentDescription = "Logo AZAH",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(42.dp)
                            .width(110.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AZAH Admin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Rol: ${role.displayName}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.DarkMode, contentDescription = null)
                        Column {
                            Text("Modo Oscuro", style = MaterialTheme.typography.titleSmall)
                            Text("Apariencia visual de AZAH Admin", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Switch(checked = isDarkMode, onCheckedChange = onToggleDarkMode)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Datos Comerciales e Impuestos", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = razonSocial, onValueChange = { razonSocial = it }, label = { Text("Razón Social") }, singleLine = true, enabled = role.canManageSettings, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rutEmpresa, onValueChange = { rutEmpresa = it }, label = { Text("RUT Empresa") }, singleLine = true, enabled = role.canManageSettings, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = giro, onValueChange = { giro = it }, label = { Text("Giro comercial") }, singleLine = true, enabled = role.canManageSettings, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = ivaPct,
                        onValueChange = { ivaPct = it.filter(Char::isDigit) },
                        label = { Text("IVA configurable (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = role.canManageSettings,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Alertas de stock mínimo", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifStock, onCheckedChange = { notifStock = it }, enabled = role.canManageSettings)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notificaciones de pedidos online", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifOrders, onCheckedChange = { notifOrders = it }, enabled = role.canManageSettings)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Respaldo offline POS automático", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = offlineSync, onCheckedChange = { offlineSync = it }, enabled = role.canManageSettings)
                    }

                    if (role.canManageSettings) {
                        Button(
                            onClick = {
                                onSaveConfig(
                                    storeConfig.copy(
                                        razonSocial = razonSocial.trim(),
                                        rutEmpresa = rutEmpresa.trim(),
                                        giro = giro.trim(),
                                        ivaPct = (ivaPct.toIntOrNull() ?: 19).coerceIn(0, 30),
                                        notificacionesStockBajo = notifStock,
                                        notificacionesPedidos = notifOrders,
                                        offlinePosSync = offlineSync
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar Configuración")
                        }
                    } else {
                        Text("Solo el rol Administrador puede editar parámetros tributarios.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onLoadStarterTemplate,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Cargar sucursales y productos iniciales AZAH")
            }
        }

        item {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión de Google")
            }
        }
    }
}
