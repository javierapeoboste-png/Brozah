package com.example.data.firebase

import android.content.Context
import com.example.R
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
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AzahRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debe iniciar sesión con Google para operar AZAH Admin.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeCollection(
        uid: String,
        collectionName: String,
        orderField: String = "createdAt",
        descending: Boolean = true
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .orderBy(orderField, if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeBranches(uid: String): Flow<List<Branch>> = observeCollection(uid, "branches")
    fun observeProducts(uid: String): Flow<List<Product>> = observeCollection(uid, "products")
    fun observeInventoryMovements(uid: String): Flow<List<InventoryMovement>> = observeCollection(uid, "inventoryMovements")
    fun observeSales(uid: String): Flow<List<Sale>> = observeCollection(uid, "sales")
    fun observeOrders(uid: String): Flow<List<OnlineOrder>> = observeCollection(uid, "orders")
    fun observeCustomers(uid: String): Flow<List<Customer>> = observeCollection(uid, "customers")
    fun observeSuppliers(uid: String): Flow<List<Supplier>> = observeCollection(uid, "suppliers")
    fun observeCashSessions(uid: String): Flow<List<CashSession>> = observeCollection(uid, "cashSessions")
    fun observeFinanceEntries(uid: String): Flow<List<FinanceEntry>> = observeCollection(uid, "expenses")
    fun observeStaff(uid: String): Flow<List<StaffMember>> = observeCollection(uid, "staff")
    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> = observeCollection(uid, "auditLogs")

    fun observeStoreConfig(uid: String): Flow<StoreConfig> = flow {
        val path = "users/$uid/storeConfig/default"
        emitAll(
            userDoc(uid).collection("storeConfig").document("default").snapshots()
                .map { snap ->
                    snap.toObject(StoreConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                        ?: StoreConfig(userId = uid)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureWorkspaceInitialized(displayName: String, email: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val path = "users/$uid"
        return try {
            val profileSnap = userDoc(uid).get().await()
            if (!profileSnap.exists()) {
                val cleanName = displayName.ifBlank { "Administrador AZAH" }.take(80)
                val cleanEmail = email.ifBlank { "admin@azah.cl" }.take(120)
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "activeRole" to AzahRole.ADMINISTRADOR.name,
                        "activeBranchId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val cfgRef = userDoc(uid).collection("storeConfig").document("default")
            val cfgSnap = cfgRef.get().await()
            if (!cfgSnap.exists()) {
                cfgRef.set(
                    mapOf(
                        "userId" to uid,
                        "razonSocial" to "AZAH Tiendas por Departamento SpA",
                        "rutEmpresa" to "77.450.210-4",
                        "giro" to "Comercio al por menor en tiendas por departamento",
                        "ivaPct" to 19,
                        "moneda" to "CLP",
                        "notificacionesStockBajo" to true,
                        "notificacionesPedidos" to true,
                        "offlinePosSync" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActiveRole(role: AzahRole, branchId: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "activeRole" to role.name,
                    "activeBranchId" to branchId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(uid, auth.currentUser?.displayName ?: "Operador", role.displayName, "Seguridad", "CAMBIO_ROL", "Rol activo: ${role.displayName}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBranch(branch: Branch): Result<Unit> {
        var path = "users/unknown/branches"
        return try {
            val uid = requireUserId()
            val nombre = branch.nombre.trim().take(80)
            require(nombre.isNotEmpty()) { "El nombre de la sucursal es obligatorio." }
            val ref = if (branch.id.isBlank()) {
                userDoc(uid).collection("branches").document()
            } else {
                userDoc(uid).collection("branches").document(branch.id)
            }
            path = ref.path
            if (branch.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "nombre" to nombre,
                        "ciudad" to branch.ciudad.trim().ifBlank { "Santiago" }.take(60),
                        "comuna" to branch.comuna.trim().ifBlank { "Las Condes" }.take(60),
                        "direccion" to branch.direccion.trim().ifBlank { "Por definir" }.take(160),
                        "latitud" to branch.latitud.coerceIn(-90.0, 90.0),
                        "longitud" to branch.longitud.coerceIn(-180.0, 180.0),
                        "bodegaPrincipal" to branch.bodegaPrincipal,
                        "activa" to branch.activa,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "nombre" to nombre,
                        "ciudad" to branch.ciudad.trim().ifBlank { "Santiago" }.take(60),
                        "comuna" to branch.comuna.trim().ifBlank { "Las Condes" }.take(60),
                        "direccion" to branch.direccion.trim().ifBlank { "Por definir" }.take(160),
                        "latitud" to branch.latitud.coerceIn(-90.0, 90.0),
                        "longitud" to branch.longitud.coerceIn(-180.0, 180.0),
                        "bodegaPrincipal" to branch.bodegaPrincipal,
                        "activa" to branch.activa,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Gestión", "Sucursales", "GUARDAR_SUCURSAL", "Sucursal $nombre")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: Product): Result<Unit> {
        var path = "users/unknown/products"
        return try {
            val uid = requireUserId()
            val sku = product.sku.trim().take(40)
            val nombre = product.nombre.trim().take(120)
            val categoria = product.categoria.trim().ifBlank { "General" }.take(60)
            require(sku.isNotEmpty() && nombre.isNotEmpty()) { "SKU y nombre son obligatorios." }
            val estado = if (product.stockActual <= 0 && product.estado == "ACTIVO") "AGOTADO" else product.estado
            val ref = if (product.id.isBlank()) {
                userDoc(uid).collection("products").document()
            } else {
                userDoc(uid).collection("products").document(product.id)
            }
            path = ref.path
            if (product.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "sku" to sku,
                        "codigoBarras" to product.codigoBarras.trim().take(64),
                        "nombre" to nombre,
                        "marca" to product.marca.trim().take(60),
                        "categoria" to categoria,
                        "subcategoria" to product.subcategoria.trim().take(60),
                        "precioCompra" to product.precioCompra.coerceAtLeast(0L),
                        "precioVenta" to product.precioVenta.coerceAtLeast(0L),
                        "descuentoPct" to product.descuentoPct.coerceIn(0, 90),
                        "stockActual" to product.stockActual.coerceAtLeast(0),
                        "stockMinimo" to product.stockMinimo.coerceAtLeast(0),
                        "tallas" to product.tallas.trim().take(120),
                        "colores" to product.colores.trim().take(120),
                        "branchId" to product.branchId.trim().take(128),
                        "fotoUri" to product.fotoUri.trim().take(500),
                        "estado" to estado,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "sku" to sku,
                        "codigoBarras" to product.codigoBarras.trim().take(64),
                        "nombre" to nombre,
                        "marca" to product.marca.trim().take(60),
                        "categoria" to categoria,
                        "subcategoria" to product.subcategoria.trim().take(60),
                        "precioCompra" to product.precioCompra.coerceAtLeast(0L),
                        "precioVenta" to product.precioVenta.coerceAtLeast(0L),
                        "descuentoPct" to product.descuentoPct.coerceIn(0, 90),
                        "stockActual" to product.stockActual.coerceAtLeast(0),
                        "stockMinimo" to product.stockMinimo.coerceAtLeast(0),
                        "tallas" to product.tallas.trim().take(120),
                        "colores" to product.colores.trim().take(120),
                        "branchId" to product.branchId.trim().take(128),
                        "fotoUri" to product.fotoUri.trim().take(500),
                        "estado" to estado,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Catálogo", "Productos", "GUARDAR_PRODUCTO", "$sku - $nombre")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String, productName: String): Result<Unit> {
        var path = "users/unknown/products/$productId"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank())
            val ref = userDoc(uid).collection("products").document(productId)
            path = ref.path
            ref.delete().await()
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Catálogo", "Productos", "ELIMINAR_PRODUCTO", productName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordInventoryMovement(
        product: Product,
        tipo: String,
        cantidad: Int,
        sucursalOrigen: String,
        sucursalDestino: String,
        motivo: String,
        usuarioNombre: String
    ): Result<Unit> {
        var path = "users/unknown/inventoryMovements"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank() && cantidad >= 1) { "Producto y cantidad válida son obligatorios." }
            val newStock = when (tipo) {
                "ENTRADA" -> product.stockActual + cantidad
                "SALIDA", "PERDIDA", "DANO" -> (product.stockActual - cantidad).coerceAtLeast(0)
                "AJUSTE" -> cantidad
                else -> product.stockActual
            }
            val newEstado = if (newStock <= 0) "AGOTADO" else if (product.estado == "AGOTADO") "ACTIVO" else product.estado
            val movRef = userDoc(uid).collection("inventoryMovements").document()
            val prodRef = userDoc(uid).collection("products").document(product.id)
            path = movRef.path

            val batch = db.batch()
            batch.set(
                movRef,
                mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "productNombre" to product.nombre.take(120),
                    "sku" to product.sku.take(40),
                    "tipo" to tipo,
                    "cantidad" to cantidad,
                    "sucursalOrigen" to sucursalOrigen.take(80),
                    "sucursalDestino" to sucursalDestino.take(80),
                    "motivo" to motivo.take(200),
                    "usuarioNombre" to usuarioNombre.ifBlank { "Operador" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                prodRef,
                mapOf(
                    "stockActual" to newStock,
                    "estado" to newEstado,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAudit(uid, usuarioNombre, "Bodega", "Inventario", "MOVIMIENTO_$tipo", "${product.sku} x$cantidad ($motivo)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createSaleAndDeductStock(
        folio: String,
        branchId: String,
        branchNombre: String,
        vendedorNombre: String,
        clienteId: String,
        clienteNombre: String,
        cartItems: List<CartItem>,
        ivaPct: Int,
        descuentoExtraClp: Long,
        medioPago: String,
        openCashSessionId: String?
    ): Result<Sale> {
        var path = "users/unknown/sales"
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "El carrito está vacío." }
            val bruto = cartItems.sumOf { it.subtotalClp }
            val totalClp = (bruto - descuentoExtraClp).coerceAtLeast(0L)
            val divisor = 1.0 + (ivaPct / 100.0)
            val subtotalNeto = if (divisor > 0) (totalClp / divisor).toLong() else totalClp
            val ivaMonto = (totalClp - subtotalNeto).coerceAtLeast(0L)
            val itemsResumen = cartItems.joinToString(" | ") { "${it.cantidad}x ${it.product.nombre}" }.take(500)
            val itemsCount = cartItems.sumOf { it.cantidad }.coerceAtLeast(1)

            val saleRef = userDoc(uid).collection("sales").document()
            path = saleRef.path
            val batch = db.batch()
            batch.set(
                saleRef,
                mapOf(
                    "userId" to uid,
                    "folio" to folio.take(40),
                    "branchId" to branchId.take(128),
                    "branchNombre" to branchNombre.ifBlank { "Casa Matriz" }.take(80),
                    "vendedorNombre" to vendedorNombre.ifBlank { "Vendedor" }.take(80),
                    "clienteId" to clienteId.take(128),
                    "clienteNombre" to clienteNombre.ifBlank { "Público General" }.take(80),
                    "itemsResumen" to itemsResumen,
                    "itemsCount" to itemsCount,
                    "subtotalNeto" to subtotalNeto,
                    "ivaMonto" to ivaMonto,
                    "ivaPct" to ivaPct.coerceIn(0, 30),
                    "descuentoTotal" to descuentoExtraClp.coerceAtLeast(0L),
                    "totalClp" to totalClp,
                    "medioPago" to medioPago,
                    "estado" to "COMPLETADA",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            cartItems.forEach { item ->
                if (item.product.id.isNotBlank()) {
                    val newStock = (item.product.stockActual - item.cantidad).coerceAtLeast(0)
                    val newEstado = if (newStock <= 0) "AGOTADO" else item.product.estado
                    batch.update(
                        userDoc(uid).collection("products").document(item.product.id),
                        mapOf(
                            "stockActual" to newStock,
                            "estado" to newEstado,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            if (!openCashSessionId.isNullOrBlank()) {
                val cashRef = userDoc(uid).collection("cashSessions").document(openCashSessionId)
                val fieldToInc = when (medioPago) {
                    "EFECTIVO" -> "ingresosEfectivoClp"
                    "TRANSFERENCIA" -> "ingresosTransferenciaClp"
                    else -> "ingresosTarjetaClp"
                }
                batch.update(
                    cashRef,
                    mapOf(
                        fieldToInc to FieldValue.increment(totalClp),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAudit(uid, vendedorNombre, "POS", "Ventas", "EMITIR_BOLETA", "Boleta $folio por $totalClp CLP ($medioPago)")
            val createdSale = Sale(
                id = saleRef.id,
                userId = uid,
                folio = folio,
                branchId = branchId,
                branchNombre = branchNombre,
                vendedorNombre = vendedorNombre,
                clienteId = clienteId,
                clienteNombre = clienteNombre,
                itemsResumen = itemsResumen,
                itemsCount = itemsCount,
                subtotalNeto = subtotalNeto,
                ivaMonto = ivaMonto,
                ivaPct = ivaPct,
                descuentoTotal = descuentoExtraClp,
                totalClp = totalClp,
                medioPago = medioPago,
                estado = "COMPLETADA"
            )
            Result.success(createdSale)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSaleStatus(saleId: String, folio: String, newStatus: String, actorName: String): Result<Unit> {
        var path = "users/unknown/sales/$saleId"
        return try {
            val uid = requireUserId()
            require(saleId.isNotBlank() && newStatus in listOf("ANULADA", "DEVUELTA"))
            val ref = userDoc(uid).collection("sales").document(saleId)
            path = ref.path
            ref.update(
                mapOf(
                    "estado" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(uid, actorName, "Supervisor", "POS", "CAMBIO_ESTADO_VENTA", "Boleta $folio -> $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrder(order: OnlineOrder): Result<Unit> {
        var path = "users/unknown/orders"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("orders").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "numeroPedido" to order.numeroPedido.trim().take(40),
                    "clienteId" to order.clienteId.take(128),
                    "clienteNombre" to order.clienteNombre.trim().take(80),
                    "clienteTelefono" to order.clienteTelefono.trim().take(40),
                    "tipoEntrega" to order.tipoEntrega,
                    "direccion" to order.direccion.trim().ifBlank { "Retiro en Tienda" }.take(200),
                    "comuna" to order.comuna.trim().ifBlank { "Santiago" }.take(60),
                    "latitud" to order.latitud.coerceIn(-90.0, 90.0),
                    "longitud" to order.longitud.coerceIn(-180.0, 180.0),
                    "branchId" to order.branchId.take(128),
                    "itemsResumen" to order.itemsResumen.trim().take(500),
                    "totalClp" to order.totalClp.coerceAtLeast(0L),
                    "estado" to "RECIBIDO",
                    "repartidor" to order.repartidor.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(uid, auth.currentUser?.displayName ?: "Sistema", "E-Commerce", "Pedidos", "CREAR_PEDIDO", "${order.numeroPedido} - ${order.clienteNombre}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, numeroPedido: String, newStatus: String, repartidor: String): Result<Unit> {
        var path = "users/unknown/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val ref = userDoc(uid).collection("orders").document(orderId)
            path = ref.path
            ref.update(
                mapOf(
                    "estado" to newStatus,
                    "repartidor" to repartidor.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(uid, auth.currentUser?.displayName ?: "Operador", "Despacho", "Pedidos", "ESTADO_PEDIDO", "$numeroPedido -> $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomer(customer: Customer): Result<Unit> {
        var path = "users/unknown/customers"
        return try {
            val uid = requireUserId()
            val nombre = customer.nombre.trim().take(80)
            require(nombre.isNotEmpty()) { "El nombre del cliente es obligatorio." }
            val ref = if (customer.id.isBlank()) {
                userDoc(uid).collection("customers").document()
            } else {
                userDoc(uid).collection("customers").document(customer.id)
            }
            path = ref.path
            if (customer.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "nombre" to nombre,
                        "rut" to customer.rut.trim().take(20),
                        "email" to customer.email.trim().take(120),
                        "telefono" to customer.telefono.trim().take(40),
                        "direccion" to customer.direccion.trim().take(200),
                        "comuna" to customer.comuna.trim().take(60),
                        "preferencias" to customer.preferencias.trim().take(200),
                        "reclamosCount" to customer.reclamosCount.coerceAtLeast(0),
                        "ultimoReclamo" to customer.ultimoReclamo.trim().take(300),
                        "totalComprasClp" to customer.totalComprasClp.coerceAtLeast(0L),
                        "cantidadCompras" to customer.cantidadCompras.coerceAtLeast(0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "nombre" to nombre,
                        "rut" to customer.rut.trim().take(20),
                        "email" to customer.email.trim().take(120),
                        "telefono" to customer.telefono.trim().take(40),
                        "direccion" to customer.direccion.trim().take(200),
                        "comuna" to customer.comuna.trim().take(60),
                        "preferencias" to customer.preferencias.trim().take(200),
                        "reclamosCount" to customer.reclamosCount.coerceAtLeast(0),
                        "ultimoReclamo" to customer.ultimoReclamo.trim().take(300),
                        "totalComprasClp" to customer.totalComprasClp.coerceAtLeast(0L),
                        "cantidadCompras" to customer.cantidadCompras.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSupplier(supplier: Supplier): Result<Unit> {
        var path = "users/unknown/suppliers"
        return try {
            val uid = requireUserId()
            val razon = supplier.razonSocial.trim().take(100)
            require(razon.isNotEmpty()) { "La razón social es obligatoria." }
            val ref = if (supplier.id.isBlank()) {
                userDoc(uid).collection("suppliers").document()
            } else {
                userDoc(uid).collection("suppliers").document(supplier.id)
            }
            path = ref.path
            if (supplier.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "razonSocial" to razon,
                        "rut" to supplier.rut.trim().take(20),
                        "contacto" to supplier.contacto.trim().take(80),
                        "telefono" to supplier.telefono.trim().take(40),
                        "email" to supplier.email.trim().take(120),
                        "categoria" to supplier.categoria.trim().take(60),
                        "cuentaPendienteClp" to supplier.cuentaPendienteClp.coerceAtLeast(0L),
                        "ultimaOrdenEstado" to supplier.ultimaOrdenEstado,
                        "ultimaOrdenTotalClp" to supplier.ultimaOrdenTotalClp.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "razonSocial" to razon,
                        "rut" to supplier.rut.trim().take(20),
                        "contacto" to supplier.contacto.trim().take(80),
                        "telefono" to supplier.telefono.trim().take(40),
                        "email" to supplier.email.trim().take(120),
                        "categoria" to supplier.categoria.trim().take(60),
                        "cuentaPendienteClp" to supplier.cuentaPendienteClp.coerceAtLeast(0L),
                        "ultimaOrdenEstado" to supplier.ultimaOrdenEstado,
                        "ultimaOrdenTotalClp" to supplier.ultimaOrdenTotalClp.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Abastecimiento", "Proveedores", "ACTUALIZAR_PROVEEDOR", "$razon (${supplier.ultimaOrdenEstado})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun openCashSession(branchId: String, branchNombre: String, cajeroNombre: String, montoInicialClp: Long): Result<Unit> {
        var path = "users/unknown/cashSessions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("cashSessions").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "branchId" to branchId.take(128),
                    "branchNombre" to branchNombre.ifBlank { "Casa Matriz" }.take(80),
                    "cajeroNombre" to cajeroNombre.ifBlank { "Cajero" }.take(80),
                    "montoInicialClp" to montoInicialClp.coerceAtLeast(0L),
                    "ingresosEfectivoClp" to 0L,
                    "ingresosTarjetaClp" to 0L,
                    "ingresosTransferenciaClp" to 0L,
                    "egresosClp" to 0L,
                    "arqueoRealClp" to 0L,
                    "diferenciaClp" to 0L,
                    "estado" to "ABIERTA",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(uid, cajeroNombre, "Caja", "Finanzas", "APERTURA_CAJA", "Inicial: $montoInicialClp CLP en $branchNombre")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeCashSession(session: CashSession, arqueoRealClp: Long): Result<Unit> {
        var path = "users/unknown/cashSessions/${session.id}"
        return try {
            val uid = requireUserId()
            require(session.id.isNotBlank())
            val diff = arqueoRealClp - session.saldoEsperadoEfectivoClp
            val ref = userDoc(uid).collection("cashSessions").document(session.id)
            path = ref.path
            ref.update(
                mapOf(
                    "arqueoRealClp" to arqueoRealClp.coerceAtLeast(0L),
                    "diferenciaClp" to diff,
                    "estado" to "CERRADA",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(uid, session.cajeroNombre, "Caja", "Finanzas", "CIERRE_CAJA", "Arqueo: $arqueoRealClp CLP | Dif: $diff CLP")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addFinanceEntry(entry: FinanceEntry): Result<Unit> {
        var path = "users/unknown/expenses"
        return try {
            val uid = requireUserId()
            val concepto = entry.concepto.trim().take(120)
            require(concepto.isNotEmpty()) { "El concepto es obligatorio." }
            val ref = userDoc(uid).collection("expenses").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "concepto" to concepto,
                    "categoria" to entry.categoria.trim().ifBlank { "Operación" }.take(60),
                    "tipo" to entry.tipo,
                    "montoClp" to entry.montoClp.coerceAtLeast(0L),
                    "medioPago" to entry.medioPago.ifBlank { "TRANSFERENCIA" }.take(40),
                    "branchId" to entry.branchId.take(128),
                    "comprobante" to entry.comprobante.trim().take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Finanzas", "Caja y Finanzas", "REGISTRAR_${entry.tipo}", "$concepto (${entry.montoClp} CLP)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStaffMember(member: StaffMember): Result<Unit> {
        var path = "users/unknown/staff"
        return try {
            val uid = requireUserId()
            val nombre = member.nombre.trim().take(80)
            val email = member.email.trim().take(120)
            require(nombre.isNotEmpty() && email.length >= 3) { "Nombre y correo válidos son obligatorios." }
            val ref = if (member.id.isBlank()) {
                userDoc(uid).collection("staff").document()
            } else {
                userDoc(uid).collection("staff").document(member.id)
            }
            path = ref.path
            if (member.id.isBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "nombre" to nombre,
                        "email" to email,
                        "rol" to member.rol,
                        "branchId" to member.branchId.take(128),
                        "activo" to member.activo,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "nombre" to nombre,
                        "email" to email,
                        "rol" to member.rol,
                        "branchId" to member.branchId.take(128),
                        "activo" to member.activo,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Administrador", "Personal", "GUARDAR_PERSONAL", "$nombre (${member.rol})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(config: StoreConfig): Result<Unit> {
        var path = "users/unknown/storeConfig/default"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("storeConfig").document("default")
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "razonSocial" to config.razonSocial.trim().ifBlank { "AZAH Tiendas SpA" }.take(100),
                        "rutEmpresa" to config.rutEmpresa.trim().take(20),
                        "giro" to config.giro.trim().take(120),
                        "ivaPct" to config.ivaPct.coerceIn(0, 30),
                        "moneda" to config.moneda.ifBlank { "CLP" }.take(10),
                        "notificacionesStockBajo" to config.notificacionesStockBajo,
                        "notificacionesPedidos" to config.notificacionesPedidos,
                        "offlinePosSync" to config.offlinePosSync,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "razonSocial" to config.razonSocial.trim().ifBlank { "AZAH Tiendas SpA" }.take(100),
                        "rutEmpresa" to config.rutEmpresa.trim().take(20),
                        "giro" to config.giro.trim().take(120),
                        "ivaPct" to config.ivaPct.coerceIn(0, 30),
                        "moneda" to config.moneda.ifBlank { "CLP" }.take(10),
                        "notificacionesStockBajo" to config.notificacionesStockBajo,
                        "notificacionesPedidos" to config.notificacionesPedidos,
                        "offlinePosSync" to config.offlinePosSync,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Administrador", "Configuración", "ACTUALIZAR_CONFIG", "IVA ${config.ivaPct}%")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun logAudit(
        uid: String,
        actorNombre: String,
        actorRol: String,
        modulo: String,
        accion: String,
        detalle: String
    ) {
        try {
            userDoc(uid).collection("auditLogs").document().set(
                mapOf(
                    "userId" to uid,
                    "actorNombre" to actorNombre.ifBlank { "Operador" }.take(80),
                    "actorRol" to actorRol.ifBlank { "Sistema" }.take(40),
                    "modulo" to modulo.take(60),
                    "accion" to accion.take(80),
                    "detalle" to detalle.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/auditLogs")
        }
    }

    suspend fun loadDepartmentStoreStarterData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val batch = db.batch()

            val branch1 = userDoc(uid).collection("branches").document()
            val branch2 = userDoc(uid).collection("branches").document()
            batch.set(branch1, mapOf(
                "userId" to uid,
                "nombre" to "AZAH Casa Matriz Costanera",
                "ciudad" to "Santiago",
                "comuna" to "Providencia",
                "direccion" to "Av. Andrés Bello 2425",
                "latitud" to -33.4172,
                "longitud" to -70.6063,
                "bodegaPrincipal" to true,
                "activa" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            batch.set(branch2, mapOf(
                "userId" to uid,
                "nombre" to "AZAH Parque Arauco",
                "ciudad" to "Santiago",
                "comuna" to "Las Condes",
                "direccion" to "Av. Pdte. Kennedy 5413",
                "latitud" to -33.4018,
                "longitud" to -70.5782,
                "bodegaPrincipal" to false,
                "activa" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            val starterProducts = listOf(
                Triple("AZ-VES-001", "7801000000011", "Parka Térmica Impermeable AZAH") to listOf("AZAH Studio", "Vestuario", "Abrigos", 28000L, 69990L, 10, 22, 6, "S,M,L,XL", "Negro,Verde Oliva"),
                Triple("AZ-CAL-002", "7801000000028", "Zapatilla Running Pro Air") to listOf("Andes Sport", "Calzado", "Deportivo", 32000L, 74990L, 15, 14, 5, "39,40,41,42,43", "Negro,Verde Lima"),
                Triple("AZ-TEC-003", "7801000000035", "Audífonos ANC Wireless Studio") to listOf("SoundCore", "Tecnología", "Audio", 45000L, 89990L, 0, 9, 4, "Única", "Negro Mate"),
                Triple("AZ-HOG-004", "7801000000042", "Juego Sábanas Algodón 300 Hilos") to listOf("Casa AZAH", "Hogar", "Dormitorio", 19000L, 44990L, 20, 4, 6, "2 Plazas,King", "Blanco,Gris Perla"),
                Triple("AZ-BEL-005", "7801000000059", "Set Skincare Hidratación Total") to listOf("Botánica CL", "Belleza", "Cuidado Facial", 14500L, 34990L, 0, 18, 5, "150ml", "Neutro")
            )

            starterProducts.forEach { (ids, meta) ->
                val pRef = userDoc(uid).collection("products").document()
                batch.set(pRef, mapOf(
                    "userId" to uid,
                    "sku" to ids.first,
                    "codigoBarras" to ids.second,
                    "nombre" to ids.third,
                    "marca" to meta[0] as String,
                    "categoria" to meta[1] as String,
                    "subcategoria" to meta[2] as String,
                    "precioCompra" to meta[3] as Long,
                    "precioVenta" to meta[4] as Long,
                    "descuentoPct" to meta[5] as Int,
                    "stockActual" to meta[6] as Int,
                    "stockMinimo" to meta[7] as Int,
                    "tallas" to meta[8] as String,
                    "colores" to meta[9] as String,
                    "branchId" to branch1.id,
                    "fotoUri" to "",
                    "estado" to "ACTIVO",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }

            // Two starter georeferenced delivery orders in Santiago so the delivery map is immediately testable
            val o1 = userDoc(uid).collection("orders").document()
            batch.set(o1, mapOf(
                "userId" to uid,
                "numeroPedido" to "PED-2026-01",
                "clienteId" to "",
                "clienteNombre" to "Javiera Soto",
                "clienteTelefono" to "+56981234567",
                "tipoEntrega" to "DOMICILIO",
                "direccion" to "Av. Providencia 1850, Depto 402",
                "comuna" to "Providencia",
                "latitud" to -33.4258,
                "longitud" to -70.6139,
                "branchId" to branch1.id,
                "itemsResumen" to "1x Parka Térmica Impermeable AZAH",
                "totalClp" to 62991L,
                "estado" to "ENVIADO",
                "repartidor" to "Carlos Méndez",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            val o2 = userDoc(uid).collection("orders").document()
            batch.set(o2, mapOf(
                "userId" to uid,
                "numeroPedido" to "PED-2026-02",
                "clienteId" to "",
                "clienteNombre" to "Tomás Herrera",
                "clienteTelefono" to "+56976543210",
                "tipoEntrega" to "DOMICILIO",
                "direccion" to "Av. Irarrázaval 2401",
                "comuna" to "Ñuñoa",
                "latitud" to -33.4543,
                "longitud" to -70.6042,
                "branchId" to branch1.id,
                "itemsResumen" to "1x Audífonos ANC Wireless Studio",
                "totalClp" to 89990L,
                "estado" to "PREPARANDO",
                "repartidor" to "Por asignar",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            val supRef = userDoc(uid).collection("suppliers").document()
            batch.set(supRef, mapOf(
                "userId" to uid,
                "razonSocial" to "Textiles Cordillera SpA",
                "rut" to "76.220.415-3",
                "contacto" to "Rodrigo Silva",
                "telefono" to "+56224109900",
                "email" to "compras@cordillera.cl",
                "categoria" to "Vestuario",
                "cuentaPendienteClp" to 1250000L,
                "ultimaOrdenEstado" to "ORDEN_EMITIDA",
                "ultimaOrdenTotalClp" to 1250000L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            val custRef = userDoc(uid).collection("customers").document()
            batch.set(custRef, mapOf(
                "userId" to uid,
                "nombre" to "Javiera Soto",
                "rut" to "18.920.341-5",
                "email" to "javiera.soto@correo.cl",
                "telefono" to "+56981234567",
                "direccion" to "Av. Providencia 1850",
                "comuna" to "Providencia",
                "preferencias" to "Vestuario mujer talla M, retiro Costanera",
                "reclamosCount" to 0,
                "ultimoReclamo" to "",
                "totalComprasClp" to 62991L,
                "cantidadCompras" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            batch.commit().await()
            logAudit(uid, auth.currentUser?.displayName ?: "Admin", "Administrador", "Configuración", "CARGAR_PLANTILLA", "Catálogo inicial AZAH cargado en Firestore")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
