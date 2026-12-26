package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AzahRole
import com.example.data.model.Branch
import com.example.data.model.OnlineOrder
import com.example.ui.components.AzahEmptyState
import com.example.ui.components.AzahStatusPill
import com.example.ui.theme.AzahAmber
import com.example.ui.theme.AzahAmberContainer
import com.example.ui.theme.AzahCharcoal
import com.example.ui.theme.AzahCrimson
import com.example.ui.theme.AzahCrimsonContainer
import com.example.ui.theme.AzahEmerald
import com.example.ui.theme.AzahEmeraldContainer
import com.example.ui.theme.AzahInfoBlue
import com.example.ui.theme.AzahInfoBlueContainer
import com.example.ui.theme.AzahLime
import com.example.util.formatChileDateTime
import com.example.util.formatClp

private data class ComunaCoord(val nombre: String, val lat: Double, val lng: Double)

private val santiagoComunas = listOf(
    ComunaCoord("Providencia", -33.4258, -70.6139),
    ComunaCoord("Las Condes", -33.4018, -70.5782),
    ComunaCoord("Santiago Centro", -33.4489, -70.6693),
    ComunaCoord("Ñuñoa", -33.4543, -70.6042),
    ComunaCoord("Vitacura", -33.3855, -70.5750),
    ComunaCoord("Maipú", -33.5105, -70.7573),
    ComunaCoord("La Florida", -33.5228, -70.5985)
)

@Composable
fun OrdersMapScreen(
    orders: List<OnlineOrder>,
    branches: List<Branch>,
    role: AzahRole,
    onCreateOrder: (OnlineOrder) -> Unit,
    onUpdateStatus: (String, String, String, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var filterStatus by remember { mutableStateOf("TODOS") }
    var showNewOrderDialog by remember { mutableStateOf(false) }
    var selectedMapOrder by remember { mutableStateOf<OnlineOrder?>(null) }

    val filtered = remember(orders, filterStatus) {
        if (filterStatus == "TODOS") orders
        else orders.filter { it.estado == filterStatus }
    }

    Scaffold(
        floatingActionButton = {
            if (role.canManageOrders) {
                FloatingActionButton(
                    onClick = { showNewOrderDialog = true },
                    modifier = Modifier.testTag("add_order_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Nuevo pedido")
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
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Mapa de Entregas") },
                    icon = { Icon(Icons.Filled.Map, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Pedidos (${orders.size})") },
                    icon = { Icon(Icons.Filled.LocalShipping, contentDescription = null) }
                )
            }

            if (selectedTab == 0) {
                DeliveryMapTab(
                    orders = orders,
                    branches = branches,
                    selectedOrder = selectedMapOrder ?: orders.firstOrNull { it.tipoEntrega == "DOMICILIO" },
                    onSelectOrder = { selectedMapOrder = it },
                    onAdvanceStatus = { ord, next, rep ->
                        onUpdateStatus(ord.id, ord.numeroPedido, next, rep)
                    }
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listOf("TODOS", "RECIBIDO", "CONFIRMADO", "PREPARANDO", "ENVIADO", "ENTREGADO", "CANCELADO")) { st ->
                            FilterChip(
                                selected = filterStatus == st,
                                onClick = { filterStatus = st },
                                label = { Text(st) }
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            AzahEmptyState(
                                icon = Icons.Filled.LocalShipping,
                                title = "Sin pedidos registrados",
                                subtitle = "Registra pedidos online para despacho a domicilio o retiro en tienda.",
                                actionLabel = if (role.canManageOrders) "Crear pedido" else null,
                                onAction = if (role.canManageOrders) { { showNewOrderDialog = true } } else null
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { ord ->
                                OrderCard(
                                    order = ord,
                                    canManage = role.canManageOrders,
                                    onAdvance = { next ->
                                        onUpdateStatus(ord.id, ord.numeroPedido, next, ord.repartidor.ifBlank { "Repartidor AZAH" })
                                    },
                                    onViewOnMap = {
                                        selectedMapOrder = ord
                                        selectedTab = 0
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewOrderDialog) {
        NewOrderDialog(
            branches = branches,
            onCreate = {
                onCreateOrder(it)
                showNewOrderDialog = false
            },
            onDismiss = { showNewOrderDialog = false }
        )
    }
}

@Composable
private fun DeliveryMapTab(
    orders: List<OnlineOrder>,
    branches: List<Branch>,
    selectedOrder: OnlineOrder?,
    onSelectOrder: (OnlineOrder) -> Unit,
    onAdvanceStatus: (OnlineOrder, String, String) -> Unit
) {
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer()
    val deliveryOrders = remember(orders) {
        orders.filter { it.tipoEntrega == "DOMICILIO" }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mapa interactivo vectorial de Santiago / zonas de despacho
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.8f, 3f)
                            offsetX = (offsetX + pan.x).coerceIn(-300f, 300f)
                            offsetY = (offsetY + pan.y).coerceIn(-300f, 300f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerLat = -33.4400
                    val centerLng = -70.6150
                    val spanLat = 0.16 / scale
                    val spanLng = 0.24 / scale

                    fun toScreen(lat: Double, lng: Double): Offset {
                        val nx = ((lng - (centerLng - spanLng / 2)) / spanLng).toFloat()
                        val ny = (1f - ((lat - (centerLat - spanLat / 2)) / spanLat).toFloat())
                        return Offset(
                            x = nx * size.width + offsetX,
                            y = ny * size.height + offsetY
                        )
                    }

                    // Cuadrícula cartográfica de comunas
                    val gridColor = Color(0xFF1E293B)
                    for (i in 1..8) {
                        val gx = size.width * (i / 9f)
                        val gy = size.height * (i / 9f)
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.5f)
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.5f)
                    }

                    // Eje Río Mapocho / Costanera aproximado
                    drawLine(
                        color = Color(0xFF1E40AF).copy(alpha = 0.55f),
                        start = toScreen(-33.405, -70.54),
                        end = toScreen(-33.435, -70.72),
                        strokeWidth = 10f
                    )

                    // Etiquetas de comunas clave
                    santiagoComunas.forEach { c ->
                        val p = toScreen(c.lat, c.lng)
                        if (p.x in 0f..size.width && p.y in 0f..size.height) {
                            drawText(
                                textMeasurer = textMeasurer,
                                text = c.nombre,
                                topLeft = Offset(p.x + 8f, p.y - 22f),
                                style = TextStyle(color = Color(0xFF64748B), fontSize = 10.sp)
                            )
                        }
                    }

                    // Sucursales AZAH como nodos base
                    val originPoint = branches.firstOrNull()?.let { toScreen(it.latitud, it.longitud) }
                        ?: toScreen(-33.4172, -70.6063)

                    branches.forEach { br ->
                        val p = toScreen(br.latitud, br.longitud)
                        drawCircle(color = AzahLime, radius = 16f, center = p)
                        drawCircle(color = AzahCharcoal, radius = 9f, center = p)
                        drawText(
                            textMeasurer = textMeasurer,
                            text = br.nombre.take(18),
                            topLeft = Offset(p.x + 14f, p.y - 8f),
                            style = TextStyle(color = AzahLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    // Rutas y pines de pedidos a domicilio
                    deliveryOrders.forEach { ord ->
                        val p = toScreen(ord.latitud, ord.longitud)
                        val pinColor = when (ord.estado) {
                            "ENTREGADO" -> AzahEmerald
                            "ENVIADO" -> AzahLime
                            "CANCELADO", "DEVUELTO" -> AzahCrimson
                            else -> AzahAmber
                        }
                        if (ord.estado in listOf("PREPARANDO", "ENVIADO")) {
                            drawLine(
                                color = pinColor.copy(alpha = 0.7f),
                                start = originPoint,
                                end = p,
                                strokeWidth = 3.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                            )
                        }
                        val isSelected = selectedOrder?.id == ord.id
                        if (isSelected) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.35f),
                                radius = 26f,
                                center = p,
                                style = Stroke(width = 4f)
                            )
                        }
                        drawCircle(color = pinColor, radius = if (isSelected) 16f else 12f, center = p)
                        drawCircle(color = Color.White, radius = 5f, center = p)
                        drawText(
                            textMeasurer = textMeasurer,
                            text = ord.numeroPedido,
                            topLeft = Offset(p.x - 24f, p.y + 14f),
                            style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // Leyenda superior
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("● AZAH Sucursal", color = AzahLime, style = MaterialTheme.typography.labelSmall)
                    Text("● En ruta", color = AzahEmerald, style = MaterialTheme.typography.labelSmall)
                    Text("● Pendiente", color = AzahAmber, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Selector horizontal de pines
        if (deliveryOrders.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(deliveryOrders, key = { it.id }) { ord ->
                    FilterChip(
                        selected = selectedOrder?.id == ord.id,
                        onClick = { onSelectOrder(ord) },
                        label = { Text("${ord.numeroPedido} · ${ord.comuna}") }
                    )
                }
            }
        }

        // Detalle del pedido seleccionado en mapa
        if (selectedOrder != null) {
            Card(
                shape = RoundedCornerShape(18.dp),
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
                        Text("${selectedOrder.numeroPedido} · ${selectedOrder.clienteNombre}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        AzahStatusPill(selectedOrder.estado, AzahInfoBlueContainer, Color(0xFF075985))
                    }
                    Text("${selectedOrder.direccion}, ${selectedOrder.comuna}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Total: ${formatClp(selectedOrder.totalClp)} · Repartidor: ${selectedOrder.repartidor.ifBlank { "Por asignar" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("geo:${selectedOrder.latitud},${selectedOrder.longitud}?q=${Uri.encode("${selectedOrder.direccion}, ${selectedOrder.comuna}, Chile")}")
                                val mapIntent = Intent(Intent.ACTION_VIEW, uri)
                                context.startActivity(mapIntent)
                            }
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Abrir GPS")
                        }
                        val nextState = nextOrderState(selectedOrder.estado)
                        if (nextState != null) {
                            Button(onClick = {
                                onAdvanceStatus(
                                    selectedOrder,
                                    nextState,
                                    selectedOrder.repartidor.ifBlank { "Repartidor AZAH" }
                                )
                            }) {
                                Text("Pasar a $nextState")
                            }
                        }
                    }
                }
            }
        } else {
            AzahEmptyState(
                icon = Icons.Filled.Map,
                title = "Sin despachos a domicilio activos",
                subtitle = "Crea un pedido a domicilio o carga la plantilla AZAH para ver los pines y rutas en el mapa."
            )
        }
    }
}

private fun nextOrderState(current: String): String? = when (current) {
    "RECIBIDO" -> "CONFIRMADO"
    "CONFIRMADO" -> "PREPARANDO"
    "PREPARANDO" -> "ENVIADO"
    "ENVIADO" -> "ENTREGADO"
    else -> null
}

@Composable
private fun OrderCard(
    order: OnlineOrder,
    canManage: Boolean,
    onAdvance: (String) -> Unit,
    onViewOnMap: () -> Unit
) {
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
                Text("${order.numeroPedido} · ${order.clienteNombre}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                AzahStatusPill(
                    text = order.estado,
                    containerColor = when (order.estado) {
                        "ENTREGADO" -> AzahEmeraldContainer
                        "CANCELADO", "DEVUELTO" -> AzahCrimsonContainer
                        "ENVIADO" -> AzahInfoBlueContainer
                        else -> AzahAmberContainer
                    },
                    contentColor = Color(0xFF1E293B)
                )
            }
            Text(
                "${if (order.tipoEntrega == "DOMICILIO") "Domicilio" else "Retiro en Tienda"}: ${order.direccion}, ${order.comuna}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(order.itemsResumen, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${formatClp(order.totalClp)} · ${formatChileDateTime(order.createdAt)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (order.tipoEntrega == "DOMICILIO") {
                    OutlinedButton(onClick = onViewOnMap) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ver en Mapa")
                    }
                } else {
                    AzahStatusPill("Retiro Tienda", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
                }

                val next = nextOrderState(order.estado)
                if (canManage && next != null) {
                    Button(onClick = { onAdvance(next) }) {
                        Text(next)
                    }
                }
                if (canManage && order.estado in listOf("RECIBIDO", "CONFIRMADO", "PREPARANDO")) {
                    TextButton(onClick = { onAdvance("CANCELADO") }) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun NewOrderDialog(
    branches: List<Branch>,
    onCreate: (OnlineOrder) -> Unit,
    onDismiss: () -> Unit
) {
    var numero by remember { mutableStateOf("PED-${(1000..9999).random()}") }
    var clienteNombre by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("+569") }
    var tipoEntrega by remember { mutableStateOf("DOMICILIO") }
    var selectedComuna by remember { mutableStateOf(santiagoComunas.first()) }
    var direccion by remember { mutableStateOf("") }
    var itemsResumen by remember { mutableStateOf("") }
    var totalClp by remember { mutableStateOf("") }
    var repartidor by remember { mutableStateOf("Repartidor AZAH") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Pedido Online") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = numero, onValueChange = { numero = it }, label = { Text("N° Pedido") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = clienteNombre, onValueChange = { clienteNombre = it }, label = { Text("Nombre cliente *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = telefono, onValueChange = { telefono = it }, label = { Text("Teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tipoEntrega == "DOMICILIO", onClick = { tipoEntrega = "DOMICILIO" }, label = { Text("Domicilio") })
                    FilterChip(selected = tipoEntrega == "RETIRO_TIENDA", onClick = { tipoEntrega = "RETIRO_TIENDA" }, label = { Text("Retiro Tienda") })
                }
                if (tipoEntrega == "DOMICILIO") {
                    Text("Comuna en Mapa", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(santiagoComunas) { c ->
                            FilterChip(selected = selectedComuna == c, onClick = { selectedComuna = c }, label = { Text(c.nombre) })
                        }
                    }
                    OutlinedTextField(value = direccion, onValueChange = { direccion = it }, label = { Text("Dirección de entrega *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = repartidor, onValueChange = { repartidor = it }, label = { Text("Repartidor asignado") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = itemsResumen, onValueChange = { itemsResumen = it }, label = { Text("Detalle de productos *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = totalClp,
                    onValueChange = { totalClp = it.filter(Char::isDigit) },
                    label = { Text("Total CLP *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        OnlineOrder(
                            numeroPedido = numero.trim(),
                            clienteNombre = clienteNombre.trim(),
                            clienteTelefono = telefono.trim(),
                            tipoEntrega = tipoEntrega,
                            direccion = if (tipoEntrega == "DOMICILIO") direccion.trim() else "Retiro en Sucursal",
                            comuna = selectedComuna.nombre,
                            latitud = selectedComuna.lat,
                            longitud = selectedComuna.lng,
                            branchId = branches.firstOrNull()?.id ?: "",
                            itemsResumen = itemsResumen.trim(),
                            totalClp = totalClp.toLongOrNull() ?: 0L,
                            repartidor = repartidor.trim()
                        )
                    )
                },
                enabled = clienteNombre.isNotBlank() && itemsResumen.isNotBlank() && (tipoEntrega != "DOMICILIO" || direccion.isNotBlank())
            ) { Text("Guardar Pedido") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
