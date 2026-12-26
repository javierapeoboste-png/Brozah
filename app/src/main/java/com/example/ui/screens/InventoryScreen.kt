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
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.SwapHoriz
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
import com.example.data.model.InventoryMovement
import com.example.data.model.Product
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatusPill
import com.example.ui.theme.AzahAmberContainer
import com.example.ui.theme.AzahCrimsonContainer
import com.example.ui.theme.AzahEmeraldContainer
import com.example.util.formatChileDateTime
import com.example.util.formatClp

@Composable
fun InventoryScreen(
    products: List<Product>,
    movements: List<InventoryMovement>,
    branches: List<Branch>,
    role: AzahRole,
    onRecordMovement: (Product, String, Int, String, String, String) -> Unit,
    onSaveBranch: (Branch) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var movementProduct by remember { mutableStateOf<Product?>(null) }
    var showBranchDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Existencias") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Movimientos") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Sucursales") })
        }

        when (selectedTab) {
            0 -> {
                val valuedTotal = products.sumOf { it.precioCompra * it.stockActual }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Inventario Valorizado (Costo)", style = MaterialTheme.typography.labelMedium)
                                    Text(formatClp(valuedTotal), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("${products.sumOf { it.stockActual }} uds.", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    if (products.isEmpty()) {
                        item {
                            AzahEmptyState(
                                icon = Icons.Filled.Inventory2,
                                title = "Sin existencias en bodega",
                                subtitle = "Crea productos primero en el módulo Productos para controlar entradas, salidas y transferencias."
                            )
                        }
                    } else {
                        items(products, key = { it.id }) { prod ->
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
                                        Text(prod.nombre, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${prod.sku} · Stock: ${prod.stockActual} (Mín. ${prod.stockMinimo})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (role.canManageInventory) {
                                        OutlinedButton(onClick = { movementProduct = prod }) {
                                            Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                            Spacer(Modifier.padding(2.dp))
                                            Text("Mover")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (movements.isEmpty()) {
                        item {
                            AzahEmptyState(
                                icon = Icons.Filled.SwapHoriz,
                                title = "Sin movimientos de inventario",
                                subtitle = "Registra entradas, salidas, transferencias entre sucursales, ajustes o mermas."
                            )
                        }
                    } else {
                        items(movements, key = { it.id }) { mov ->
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
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(mov.productNombre, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        AzahStatusPill(
                                            text = "${mov.tipo} · ${mov.cantidad}",
                                            containerColor = when (mov.tipo) {
                                                "ENTRADA" -> AzahEmeraldContainer
                                                "PERDIDA", "DANO" -> AzahCrimsonContainer
                                                else -> AzahAmberContainer
                                            },
                                            contentColor = Color(0xFF1E293B)
                                        )
                                    }
                                    Text(
                                        "${mov.sucursalOrigen.ifBlank { "Bodega Central" }} → ${mov.sucursalDestino.ifBlank { "Tienda" }}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "${mov.motivo.ifBlank { "Sin detalle" }} · ${mov.usuarioNombre} · ${formatChileDateTime(mov.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (role.canManageInventory || role.canManageSettings) {
                        item {
                            Button(
                                onClick = { showBranchDialog = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Filled.AddBusiness, contentDescription = null)
                                Spacer(Modifier.padding(4.dp))
                                Text("Agregar Sucursal / Bodega")
                            }
                        }
                    }
                    if (branches.isEmpty()) {
                        item {
                            AzahEmptyState(
                                icon = Icons.Filled.AddBusiness,
                                title = "Sin sucursales configuradas",
                                subtitle = "Registra tus tiendas por departamento y bodegas para transferencias y mapa de despachos."
                            )
                        }
                    } else {
                        items(branches, key = { it.id }) { br ->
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
                                        Text(br.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (br.bodegaPrincipal) {
                                            AzahStatusPill("Bodega Principal", AzahEmeraldContainer, Color(0xFF14532D))
                                        }
                                    }
                                    Text("${br.direccion}, ${br.comuna}, ${br.ciudad}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    movementProduct?.let { prod ->
        InventoryMovementDialog(
            product = prod,
            branches = branches,
            onConfirm = { tipo, qty, orig, dest, motivo ->
                onRecordMovement(prod, tipo, qty, orig, dest, motivo)
                movementProduct = null
            },
            onDismiss = { movementProduct = null }
        )
    }

    if (showBranchDialog) {
        BranchFormDialog(
            onSave = { br ->
                onSaveBranch(br)
                showBranchDialog = false
            },
            onDismiss = { showBranchDialog = false }
        )
    }
}

@Composable
private fun InventoryMovementDialog(
    product: Product,
    branches: List<Branch>,
    onConfirm: (String, Int, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var tipo by remember { mutableStateOf("ENTRADA") }
    var cantidad by remember { mutableStateOf("1") }
    var origen by remember { mutableStateOf(branches.firstOrNull()?.nombre ?: "Bodega Central") }
    var destino by remember { mutableStateOf(branches.lastOrNull()?.nombre ?: "Sala de Ventas") }
    var motivo by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Movimiento: ${product.nombre}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stock actual: ${product.stockActual} uds.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ENTRADA", "SALIDA", "TRANSFERENCIA").forEach { t ->
                        FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AJUSTE", "PERDIDA", "DANO").forEach { t ->
                        FilterChip(selected = tipo == t, onClick = { tipo = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(
                    value = cantidad,
                    onValueChange = { cantidad = it.filter(Char::isDigit) },
                    label = { Text(if (tipo == "AJUSTE") "Nuevo stock total" else "Cantidad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = origen, onValueChange = { origen = it }, label = { Text("Sucursal/Bodega origen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = destino, onValueChange = { destino = it }, label = { Text("Sucursal destino") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = motivo, onValueChange = { motivo = it }, label = { Text("Motivo o guía de despacho") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = (cantidad.toIntOrNull() ?: 0).coerceAtLeast(1)
                    onConfirm(tipo, qty, origen, destino, motivo)
                },
                enabled = (cantidad.toIntOrNull() ?: 0) >= 1
            ) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun BranchFormDialog(
    onSave: (Branch) -> Unit,
    onDismiss: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("Santiago") }
    var comuna by remember { mutableStateOf("Providencia") }
    var direccion by remember { mutableStateOf("") }
    var bodegaPrincipal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Sucursal / Bodega") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre sucursal *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = direccion, onValueChange = { direccion = it }, label = { Text("Dirección *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = comuna, onValueChange = { comuna = it }, label = { Text("Comuna") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ciudad, onValueChange = { ciudad = it }, label = { Text("Ciudad") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                FilterChip(
                    selected = bodegaPrincipal,
                    onClick = { bodegaPrincipal = !bodegaPrincipal },
                    label = { Text("Marcar como Bodega Principal") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Branch(
                            nombre = nombre.trim(),
                            ciudad = ciudad.trim().ifBlank { "Santiago" },
                            comuna = comuna.trim().ifBlank { "Providencia" },
                            direccion = direccion.trim(),
                            bodegaPrincipal = bodegaPrincipal,
                            activa = true
                        )
                    )
                },
                enabled = nombre.isNotBlank() && direccion.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
