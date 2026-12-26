package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.data.model.Customer
import com.example.data.model.Supplier
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatusPill
import com.example.ui.theme.AzahAmberContainer
import com.example.ui.theme.AzahCrimsonContainer
import com.example.ui.theme.AzahEmeraldContainer
import com.example.util.formatClp

@Composable
fun CustomersSuppliersScreen(
    customers: List<Customer>,
    suppliers: List<Supplier>,
    onSaveCustomer: (Customer) -> Unit,
    onSaveSupplier: (Supplier) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var claimCustomer by remember { mutableStateOf<Customer?>(null) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) editingCustomer = Customer()
                    else editingSupplier = Supplier()
                }
            ) {
                Icon(Icons.Filled.Add, contentDescription = if (selectedTab == 0) "Nuevo cliente" else "Nuevo proveedor")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Clientes (${customers.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Proveedores (${suppliers.size})") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (customers.isEmpty()) {
                        item {
                            AzahEmptyState(
                                icon = Icons.Filled.Person,
                                title = "Sin clientes registrados",
                                subtitle = "Registra clientes con RUT, teléfono, dirección, preferencias y seguimiento de reclamos.",
                                actionLabel = "Registrar cliente",
                                onAction = { editingCustomer = Customer() }
                            )
                        }
                    } else {
                        items(customers, key = { it.id }) { cust ->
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cust.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("RUT: ${cust.rut.ifBlank { "-" }} · ${cust.telefono}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { editingCustomer = cust }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Editar cliente")
                                        }
                                    }
                                    Text("${cust.direccion}, ${cust.comuna} · ${cust.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (cust.preferencias.isNotBlank()) {
                                        Text("Preferencias: ${cust.preferencias}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Compras: ${cust.cantidadCompras} (${formatClp(cust.totalComprasClp)})", style = MaterialTheme.typography.labelMedium)
                                        OutlinedButton(onClick = { claimCustomer = cust }) {
                                            Icon(Icons.Filled.ReportProblem, contentDescription = null)
                                            Spacer(Modifier.padding(2.dp))
                                            Text("Reclamo (${cust.reclamosCount})")
                                        }
                                    }
                                    if (cust.ultimoReclamo.isNotBlank()) {
                                        AzahStatusPill("Último reclamo: ${cust.ultimoReclamo}", AzahAmberContainer, Color(0xFF92400E))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (suppliers.isEmpty()) {
                        item {
                            AzahEmptyState(
                                icon = Icons.Filled.Business,
                                title = "Sin proveedores registrados",
                                subtitle = "Gestiona órdenes de compra, recepción de mercadería y cuentas por pagar en CLP.",
                                actionLabel = "Registrar proveedor",
                                onAction = { editingSupplier = Supplier() }
                            )
                        }
                    } else {
                        items(suppliers, key = { it.id }) { sup ->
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sup.razonSocial, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("RUT: ${sup.rut} · Contacto: ${sup.contacto}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        AzahStatusPill(
                                            text = sup.ultimaOrdenEstado,
                                            containerColor = when (sup.ultimaOrdenEstado) {
                                                "RECIBIDA" -> AzahEmeraldContainer
                                                "SIN_ORDENES" -> MaterialTheme.colorScheme.surfaceVariant
                                                else -> AzahAmberContainer
                                            },
                                            contentColor = Color(0xFF1E293B)
                                        )
                                    }
                                    Text(
                                        "Cuenta pendiente: ${formatClp(sup.cuentaPendienteClp)} · Última orden: ${formatClp(sup.ultimaOrdenTotalClp)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { editingSupplier = sup }) {
                                            Text("Editar / Orden")
                                        }
                                        if (sup.ultimaOrdenEstado != "RECIBIDA") {
                                            Button(onClick = {
                                                onSaveSupplier(sup.copy(ultimaOrdenEstado = "RECIBIDA"))
                                            }) {
                                                Text("Recibir Mercadería")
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
    }

    editingCustomer?.let { c ->
        CustomerFormDialog(
            initial = c,
            onSave = {
                onSaveCustomer(it)
                editingCustomer = null
            },
            onDismiss = { editingCustomer = null }
        )
    }

    claimCustomer?.let { c ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { claimCustomer = null },
            title = { Text("Registrar Reclamo: ${c.nombre}") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Detalle del reclamo o solicitud") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomer(c.copy(reclamosCount = c.reclamosCount + 1, ultimoReclamo = text.trim()))
                        claimCustomer = null
                    },
                    enabled = text.isNotBlank()
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { claimCustomer = null }) { Text("Cancelar") } }
        )
    }

    editingSupplier?.let { s ->
        SupplierFormDialog(
            initial = s,
            onSave = {
                onSaveSupplier(it)
                editingSupplier = null
            },
            onDismiss = { editingSupplier = null }
        )
    }
}

@Composable
private fun CustomerFormDialog(initial: Customer, onSave: (Customer) -> Unit, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf(initial.nombre) }
    var rut by remember { mutableStateOf(initial.rut) }
    var email by remember { mutableStateOf(initial.email) }
    var telefono by remember { mutableStateOf(initial.telefono) }
    var direccion by remember { mutableStateOf(initial.direccion) }
    var comuna by remember { mutableStateOf(initial.comuna) }
    var preferencias by remember { mutableStateOf(initial.preferencias) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo Cliente" else "Editar Cliente") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre completo *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rut, onValueChange = { rut = it }, label = { Text("RUT") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = direccion, onValueChange = { direccion = it }, label = { Text("Dirección") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = comuna, onValueChange = { comuna = it }, label = { Text("Comuna") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = preferencias, onValueChange = { preferencias = it }, label = { Text("Preferencias de compra") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(initial.copy(nombre = nombre.trim(), rut = rut.trim(), email = email.trim(), telefono = telefono.trim(), direccion = direccion.trim(), comuna = comuna.trim(), preferencias = preferencias.trim())) },
                enabled = nombre.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun SupplierFormDialog(initial: Supplier, onSave: (Supplier) -> Unit, onDismiss: () -> Unit) {
    var razon by remember { mutableStateOf(initial.razonSocial) }
    var rut by remember { mutableStateOf(initial.rut) }
    var contacto by remember { mutableStateOf(initial.contacto) }
    var telefono by remember { mutableStateOf(initial.telefono) }
    var email by remember { mutableStateOf(initial.email) }
    var categoria by remember { mutableStateOf(initial.categoria) }
    var pendiente by remember { mutableStateOf(initial.cuentaPendienteClp.toString()) }
    var ordenTotal by remember { mutableStateOf(initial.ultimaOrdenTotalClp.toString()) }
    var ordenEstado by remember { mutableStateOf(initial.ultimaOrdenEstado) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo Proveedor" else "Editar Proveedor y Orden") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = razon, onValueChange = { razon = it }, label = { Text("Razón social *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rut, onValueChange = { rut = it }, label = { Text("RUT Empresa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contacto, onValueChange = { contacto = it }, label = { Text("Contacto comercial") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = categoria, onValueChange = { categoria = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = pendiente,
                    onValueChange = { pendiente = it.filter(Char::isDigit) },
                    label = { Text("Cuenta pendiente CLP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ordenTotal,
                    onValueChange = { ordenTotal = it.filter(Char::isDigit) },
                    label = { Text("Monto orden de compra CLP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SIN_ORDENES", "ORDEN_EMITIDA", "EN_TRANSITO", "RECIBIDA").forEach { st ->
                        FilterChip(selected = ordenEstado == st, onClick = { ordenEstado = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            razonSocial = razon.trim(),
                            rut = rut.trim(),
                            contacto = contacto.trim(),
                            telefono = telefono.trim(),
                            email = email.trim(),
                            categoria = categoria.trim(),
                            cuentaPendienteClp = pendiente.toLongOrNull() ?: 0L,
                            ultimaOrdenEstado = ordenEstado,
                            ultimaOrdenTotalClp = ordenTotal.toLongOrNull() ?: 0L
                        )
                    )
                },
                enabled = razon.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
