package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Branch
import com.example.data.model.FinanceEntry
import com.example.data.model.OnlineOrder
import com.example.data.model.Product
import com.example.data.model.Sale
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatCard
import com.example.ui.components.AzahStatusPill
import com.example.ui.theme.AzahAmber
import com.example.ui.theme.AzahAmberContainer
import com.example.ui.theme.AzahCrimson
import com.example.ui.theme.AzahEmerald
import com.example.ui.theme.AzahInfoBlue
import com.example.ui.theme.AzahLimeDark
import com.example.util.formatChileDate
import com.example.util.formatClp
import java.util.Calendar

@Composable
fun DashboardScreen(
    products: List<Product>,
    sales: List<Sale>,
    orders: List<OnlineOrder>,
    branches: List<Branch>,
    financeEntries: List<FinanceEntry>,
    selectedBranchId: String,
    onNavigateToPos: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onLoadStarterTemplate: () -> Unit
) {
    val activeSales = remember(sales, selectedBranchId) {
        sales.filter { it.estado == "COMPLETADA" && (selectedBranchId.isBlank() || it.branchId == selectedBranchId) }
    }
    val todaySalesClp = remember(activeSales) {
        val today = Calendar.getInstance()
        activeSales.filter { s ->
            val d = s.createdAt?.toDate() ?: return@filter true
            val cal = Calendar.getInstance().apply { time = d }
            cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        }.sumOf { it.totalClp }
    }
    val monthSalesClp = remember(activeSales) {
        val today = Calendar.getInstance()
        activeSales.filter { s ->
            val d = s.createdAt?.toDate() ?: return@filter true
            val cal = Calendar.getInstance().apply { time = d }
            cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                cal.get(Calendar.MONTH) == today.get(Calendar.MONTH)
        }.sumOf { it.totalClp }
    }
    val totalExpensesClp = remember(financeEntries) {
        financeEntries.filter { it.tipo == "GASTO" }.sumOf { it.montoClp }
    }
    val extraIncomeClp = remember(financeEntries) {
        financeEntries.filter { it.tipo == "INGRESO" }.sumOf { it.montoClp }
    }
    val profitClp = (monthSalesClp + extraIncomeClp) - totalExpensesClp

    val pendingOrders = remember(orders) {
        orders.filter { it.estado in listOf("RECIBIDO", "CONFIRMADO", "PREPARANDO", "ENVIADO") }
    }
    val lowStockProducts = remember(products, selectedBranchId) {
        products.filter {
            (selectedBranchId.isBlank() || it.branchId == selectedBranchId) &&
                it.stockActual <= it.stockMinimo
        }
    }

    // Ventas agrupadas por categoría / día para el gráfico de rendimiento
    val chartBars = remember(activeSales) {
        val grouped = activeSales.groupBy { formatChileDate(it.createdAt).take(5) }
            .entries
            .take(6)
            .map { it.key to it.value.sumOf { s -> s.totalClp } }
        if (grouped.isEmpty()) emptyList() else grouped.reversed()
    }

    val topProducts = remember(activeSales, products) {
        val counts = mutableMapOf<String, Int>()
        activeSales.forEach { sale ->
            sale.itemsResumen.split(" | ").forEach { part ->
                val qty = part.substringBefore("x ").trim().toIntOrNull() ?: 1
                val name = part.substringAfter("x ", part).trim()
                if (name.isNotBlank()) counts[name] = (counts[name] ?: 0) + qty
            }
        }
        counts.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (branches.isEmpty() && products.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.RocketLaunch, contentDescription = null)
                            Text("Espacio AZAH listo", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Tu base de datos Firestore está conectada y limpia. Puedes crear productos manualmente o cargar una plantilla inicial de tienda por departamentos AZAH.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onLoadStarterTemplate,
                                modifier = Modifier.testTag("load_starter_template_button")
                            ) {
                                Text("Cargar plantilla AZAH")
                            }
                            OutlinedButton(onClick = onNavigateToInventory) {
                                Text("Crear sucursal")
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid 2x2
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AzahStatCard(
                    title = "Ventas del día",
                    value = formatClp(todaySalesClp),
                    subtitle = "${activeSales.size} boletas emitidas",
                    icon = Icons.Filled.PointOfSale,
                    accentColor = AzahLimeDark,
                    modifier = Modifier.weight(1f)
                )
                AzahStatCard(
                    title = "Ventas del mes",
                    value = formatClp(monthSalesClp),
                    subtitle = "Moneda CLP · IVA incl.",
                    icon = Icons.Filled.TrendingUp,
                    accentColor = AzahInfoBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AzahStatCard(
                    title = "Ganancias netas",
                    value = formatClp(profitClp),
                    subtitle = "Gastos: ${formatClp(totalExpensesClp)}",
                    icon = Icons.Filled.AttachMoney,
                    accentColor = if (profitClp >= 0) AzahEmerald else AzahCrimson,
                    modifier = Modifier.weight(1f)
                )
                AzahStatCard(
                    title = "Pedidos pendientes",
                    value = pendingOrders.size.toString(),
                    subtitle = "${orders.size} pedidos totales",
                    icon = Icons.Filled.LocalShipping,
                    accentColor = AzahAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Gráfico de rendimiento
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Rendimiento de Ventas (CLP)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Distribución por fecha de emisión",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onNavigateToPos) {
                            Text("Ir al POS")
                        }
                    }

                    if (chartBars.isEmpty()) {
                        AzahEmptyState(
                            icon = Icons.Filled.PointOfSale,
                            title = "Aún sin ventas registradas",
                            subtitle = "Emite tu primera boleta en el POS para visualizar el gráfico de rendimiento diario.",
                            actionLabel = "Abrir Punto de Venta",
                            onAction = onNavigateToPos
                        )
                    } else {
                        val barColor = MaterialTheme.colorScheme.secondary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val maxVal = chartBars.maxOf { it.second }.coerceAtLeast(1L)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        ) {
                            val count = chartBars.size
                            val slotW = size.width / count
                            val barW = (slotW * 0.52f).coerceAtMost(48.dp.toPx())
                            chartBars.forEachIndexed { idx, (_, amount) ->
                                val x = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                                val ratio = (amount.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                                val barH = size.height * ratio
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            chartBars.forEach { (dateLabel, amount) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(dateLabel, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        formatClp(amount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Productos más vendidos
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Productos más vendidos", style = MaterialTheme.typography.titleMedium)
                    if (topProducts.isEmpty()) {
                        Text(
                            "Las unidades más vendidas aparecerán aquí automáticamente al registrar boletas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        topProducts.forEachIndexed { idx, (name, qty) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${idx + 1}. $name",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                AzahStatusPill(
                                    text = "$qty uds.",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Alertas de Stock Bajo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AzahAmber)
                    Text("Alertas de Stock Bajo (${lowStockProducts.size})", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(onClick = onNavigateToInventory) {
                    Text("Gestionar")
                }
            }
        }

        if (lowStockProducts.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = AzahEmerald)
                        Text(
                            if (products.isEmpty()) "Sin alertas de stock registradas aún."
                            else "Todos los productos están sobre su stock mínimo.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(lowStockProducts.take(6), key = { it.id }) { prod ->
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
                                "SKU ${prod.sku} · Mínimo: ${prod.stockMinimo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AzahStatusPill(
                            text = "Stock: ${prod.stockActual}",
                            containerColor = AzahAmberContainer,
                            contentColor = Color(0xFF92400E)
                        )
                    }
                }
            }
        }

        if (pendingOrders.isNotEmpty()) {
            item {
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
                            Text("Despachos activos en ruta", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${pendingOrders.size} pedido(s) esperando confirmación o entrega",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = onNavigateToOrders) {
                            Text("Ver Mapa")
                        }
                    }
                }
            }
        }
    }
}
