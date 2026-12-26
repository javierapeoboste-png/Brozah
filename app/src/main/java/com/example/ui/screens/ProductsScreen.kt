package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AzahRole
import com.example.data.model.Branch
import com.example.data.model.Product
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatusPill
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.theme.AzahAmberContainer
import com.example.ui.theme.AzahCrimsonContainer
import com.example.ui.theme.AzahEmeraldContainer
import com.example.util.formatClp

@Composable
fun ProductsScreen(
    products: List<Product>,
    branches: List<Branch>,
    role: AzahRole,
    selectedBranchId: String,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (String, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todas") }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    val categories = remember(products) {
        listOf("Todas") + products.map { it.categoria }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(products, searchQuery, selectedCategory, selectedBranchId) {
        products.filter { p ->
            val matchesBranch = selectedBranchId.isBlank() || p.branchId == selectedBranchId
            val matchesCat = selectedCategory == "Todas" || p.categoria.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                p.nombre.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.codigoBarras.lowercase().contains(q) ||
                p.marca.lowercase().contains(q)
            matchesBranch && matchesCat && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            if (role.canManageProducts) {
                FloatingActionButton(
                    onClick = { editingProduct = Product(branchId = selectedBranchId) },
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Nuevo producto")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por nombre, SKU, marca o código...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showBarcodeScanner = true },
                    modifier = Modifier.testTag("products_scan_button")
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear código de barras")
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                AzahEmptyState(
                    icon = Icons.Filled.Inventory,
                    title = "Sin productos coincidentes",
                    subtitle = if (role.canManageProducts)
                        "Agrega productos con SKU, códigos de barras, tallas, colores y precios CLP."
                    else "No hay productos visibles para los filtros actuales.",
                    actionLabel = if (role.canManageProducts) "Crear producto" else null,
                    onAction = if (role.canManageProducts) {
                        { editingProduct = Product(branchId = selectedBranchId) }
                    } else null
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        ProductRowCard(
                            product = prod,
                            canManage = role.canManageProducts,
                            onEdit = { editingProduct = prod },
                            onDelete = { onDeleteProduct(prod.id, prod.nombre) }
                        )
                    }
                }
            }
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            onCodeScanned = { code ->
                searchQuery = code
                showBarcodeScanner = false
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }

    editingProduct?.let { target ->
        ProductFormDialog(
            initial = target,
            branches = branches,
            onSave = { saved ->
                onSaveProduct(saved)
                editingProduct = null
            },
            onDismiss = { editingProduct = null }
        )
    }
}

@Composable
private fun ProductRowCard(
    product: Product,
    canManage: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (product.fotoUri.isNotBlank()) {
                    AsyncImage(
                        model = product.fotoUri,
                        contentDescription = product.nombre,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Filled.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(product.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${product.sku} · ${product.marca.ifBlank { product.categoria }} · ${product.subcategoria.ifBlank { product.categoria }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (product.tallas.isNotBlank() || product.colores.isNotBlank()) {
                    Text(
                        "Tallas: ${product.tallas.ifBlank { "-" }} | Colores: ${product.colores.ifBlank { "-" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        formatClp(product.precioFinalClp),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (product.descuentoPct > 0) {
                        Text(
                            formatClp(product.precioVenta),
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AzahStatusPill(
                            text = "-${product.descuentoPct}%",
                            containerColor = AzahEmeraldContainer,
                            contentColor = Color(0xFF14532D)
                        )
                    }
                    AzahStatusPill(
                        text = "Stock ${product.stockActual}",
                        containerColor = when {
                            product.stockActual <= 0 -> AzahCrimsonContainer
                            product.stockActual <= product.stockMinimo -> AzahAmberContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = when {
                            product.stockActual <= 0 -> Color(0xFF991B1B)
                            product.stockActual <= product.stockMinimo -> Color(0xFF92400E)
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            if (canManage) {
                Column {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar producto")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar producto", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductFormDialog(
    initial: Product,
    branches: List<Branch>,
    onSave: (Product) -> Unit,
    onDismiss: () -> Unit
) {
    var sku by remember { mutableStateOf(initial.sku) }
    var codigoBarras by remember { mutableStateOf(initial.codigoBarras) }
    var nombre by remember { mutableStateOf(initial.nombre) }
    var marca by remember { mutableStateOf(initial.marca) }
    var categoria by remember { mutableStateOf(initial.categoria) }
    var subcategoria by remember { mutableStateOf(initial.subcategoria) }
    var precioCompra by remember { mutableStateOf(if (initial.precioCompra > 0) initial.precioCompra.toString() else "") }
    var precioVenta by remember { mutableStateOf(if (initial.precioVenta > 0) initial.precioVenta.toString() else "") }
    var descuentoPct by remember { mutableStateOf(initial.descuentoPct.toString()) }
    var stockActual by remember { mutableStateOf(initial.stockActual.toString()) }
    var stockMinimo by remember { mutableStateOf(initial.stockMinimo.toString()) }
    var tallas by remember { mutableStateOf(initial.tallas) }
    var colores by remember { mutableStateOf(initial.colores) }
    var branchId by remember { mutableStateOf(initial.branchId.ifBlank { branches.firstOrNull()?.id ?: "" }) }
    var fotoUri by remember { mutableStateOf(initial.fotoUri) }
    var estado by remember { mutableStateOf(initial.estado) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) fotoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo Producto AZAH" else "Editar Producto") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (fotoUri.isBlank()) "Seleccionar fotografía" else "Fotografía seleccionada")
                }
                OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = codigoBarras, onValueChange = { codigoBarras = it }, label = { Text("Código de barras EAN-13") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre producto *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = marca, onValueChange = { marca = it }, label = { Text("Marca") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = categoria, onValueChange = { categoria = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = subcategoria, onValueChange = { subcategoria = it }, label = { Text("Subcategoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = precioCompra,
                        onValueChange = { precioCompra = it.filter(Char::isDigit) },
                        label = { Text("Compra CLP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = precioVenta,
                        onValueChange = { precioVenta = it.filter(Char::isDigit) },
                        label = { Text("Venta CLP *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = descuentoPct,
                        onValueChange = { descuentoPct = it.filter(Char::isDigit) },
                        label = { Text("Desc. %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockActual,
                        onValueChange = { stockActual = it.filter(Char::isDigit) },
                        label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockMinimo,
                        onValueChange = { stockMinimo = it.filter(Char::isDigit) },
                        label = { Text("Mín.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = tallas, onValueChange = { tallas = it }, label = { Text("Tallas (ej: S,M,L)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = colores, onValueChange = { colores = it }, label = { Text("Colores (ej: Negro,Verde)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ACTIVO", "INACTIVO", "AGOTADO").forEach { st ->
                        FilterChip(
                            selected = estado == st,
                            onClick = { estado = st },
                            label = { Text(st) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            sku = sku.trim(),
                            codigoBarras = codigoBarras.trim(),
                            nombre = nombre.trim(),
                            marca = marca.trim(),
                            categoria = categoria.trim().ifBlank { "General" },
                            subcategoria = subcategoria.trim(),
                            precioCompra = precioCompra.toLongOrNull() ?: 0L,
                            precioVenta = precioVenta.toLongOrNull() ?: 0L,
                            descuentoPct = (descuentoPct.toIntOrNull() ?: 0).coerceIn(0, 90),
                            stockActual = stockActual.toIntOrNull() ?: 0,
                            stockMinimo = stockMinimo.toIntOrNull() ?: 5,
                            tallas = tallas.trim(),
                            colores = colores.trim(),
                            branchId = branchId,
                            fotoUri = fotoUri,
                            estado = estado
                        )
                    )
                },
                enabled = sku.isNotBlank() && nombre.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
