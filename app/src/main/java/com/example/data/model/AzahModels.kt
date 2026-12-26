package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AzahRole(
    val displayName: String,
    val description: String,
    val canAccessPos: Boolean,
    val canVoidSale: Boolean,
    val canManageProducts: Boolean,
    val canManageInventory: Boolean,
    val canManageOrders: Boolean,
    val canViewFinance: Boolean,
    val canEditFinance: Boolean,
    val canManageStaff: Boolean,
    val canManageSettings: Boolean,
    val canExportReports: Boolean
) {
    ADMINISTRADOR(
        displayName = "Administrador",
        description = "Control total de sucursales, finanzas, roles y configuración",
        canAccessPos = true, canVoidSale = true, canManageProducts = true,
        canManageInventory = true, canManageOrders = true, canViewFinance = true,
        canEditFinance = true, canManageStaff = true, canManageSettings = true, canExportReports = true
    ),
    GERENTE(
        displayName = "Gerente",
        description = "Gestión comercial, reportes, finanzas y supervisión general",
        canAccessPos = true, canVoidSale = true, canManageProducts = true,
        canManageInventory = true, canManageOrders = true, canViewFinance = true,
        canEditFinance = true, canManageStaff = true, canManageSettings = false, canExportReports = true
    ),
    SUPERVISOR(
        displayName = "Supervisor",
        description = "Autoriza descuentos, anulaciones, pedidos y arqueos de caja",
        canAccessPos = true, canVoidSale = true, canManageProducts = true,
        canManageInventory = true, canManageOrders = true, canViewFinance = true,
        canEditFinance = false, canManageStaff = false, canManageSettings = false, canExportReports = true
    ),
    VENDEDOR(
        displayName = "Vendedor",
        description = "Ventas en POS, consulta de productos, clientes y pedidos",
        canAccessPos = true, canVoidSale = false, canManageProducts = false,
        canManageInventory = false, canManageOrders = true, canViewFinance = false,
        canEditFinance = false, canManageStaff = false, canManageSettings = false, canExportReports = false
    ),
    BODEGUERO(
        displayName = "Bodeguero",
        description = "Entradas, salidas, transferencias, mermas y recepción de compras",
        canAccessPos = false, canVoidSale = false, canManageProducts = true,
        canManageInventory = true, canManageOrders = true, canViewFinance = false,
        canEditFinance = false, canManageStaff = false, canManageSettings = false, canExportReports = false
    ),
    CAJERO(
        displayName = "Cajero",
        description = "Punto de venta POS, boletas, apertura y cierre de caja",
        canAccessPos = true, canVoidSale = false, canManageProducts = false,
        canManageInventory = false, canManageOrders = false, canViewFinance = true,
        canEditFinance = false, canManageStaff = false, canManageSettings = false, canExportReports = false
    );

    companion object {
        fun fromString(raw: String): AzahRole =
            entries.firstOrNull { it.name == raw } ?: ADMINISTRADOR
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeRole: String = AzahRole.ADMINISTRADOR.name,
    val activeBranchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Branch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombre: String = "",
    val ciudad: String = "Santiago",
    val comuna: String = "Las Condes",
    val direccion: String = "",
    val latitud: Double = -33.4172,
    val longitud: Double = -70.6063,
    val bodegaPrincipal: Boolean = false,
    val activa: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sku: String = "",
    val codigoBarras: String = "",
    val nombre: String = "",
    val marca: String = "",
    val categoria: String = "Vestuario",
    val subcategoria: String = "",
    val precioCompra: Long = 0L,
    val precioVenta: Long = 0L,
    val descuentoPct: Int = 0,
    val stockActual: Int = 0,
    val stockMinimo: Int = 5,
    val tallas: String = "",
    val colores: String = "",
    val branchId: String = "",
    val fotoUri: String = "",
    val estado: String = "ACTIVO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val precioFinalClp: Long
        get() = ((precioVenta * (100 - descuentoPct)) / 100.0).toLong().coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class InventoryMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productNombre: String = "",
    val sku: String = "",
    val tipo: String = "ENTRADA",
    val cantidad: Int = 1,
    val sucursalOrigen: String = "",
    val sucursalDestino: String = "",
    val motivo: String = "",
    val usuarioNombre: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Sale(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folio: String = "",
    val branchId: String = "",
    val branchNombre: String = "",
    val vendedorNombre: String = "",
    val clienteId: String = "",
    val clienteNombre: String = "Público General",
    val itemsResumen: String = "",
    val itemsCount: Int = 1,
    val subtotalNeto: Long = 0L,
    val ivaMonto: Long = 0L,
    val ivaPct: Int = 19,
    val descuentoTotal: Long = 0L,
    val totalClp: Long = 0L,
    val medioPago: String = "DEBITO",
    val estado: String = "COMPLETADA",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numeroPedido: String = "",
    val clienteId: String = "",
    val clienteNombre: String = "",
    val clienteTelefono: String = "",
    val tipoEntrega: String = "DOMICILIO",
    val direccion: String = "",
    val comuna: String = "Providencia",
    val latitud: Double = -33.4258,
    val longitud: Double = -70.6139,
    val branchId: String = "",
    val itemsResumen: String = "",
    val totalClp: Long = 0L,
    val estado: String = "RECIBIDO",
    val repartidor: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombre: String = "",
    val rut: String = "",
    val email: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val comuna: String = "",
    val preferencias: String = "",
    val reclamosCount: Int = 0,
    val ultimoReclamo: String = "",
    val totalComprasClp: Long = 0L,
    val cantidadCompras: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val userId: String = "",
    val razonSocial: String = "",
    val rut: String = "",
    val contacto: String = "",
    val telefono: String = "",
    val email: String = "",
    val categoria: String = "",
    val cuentaPendienteClp: Long = 0L,
    val ultimaOrdenEstado: String = "SIN_ORDENES",
    val ultimaOrdenTotalClp: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CashSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val branchNombre: String = "",
    val cajeroNombre: String = "",
    val montoInicialClp: Long = 0L,
    val ingresosEfectivoClp: Long = 0L,
    val ingresosTarjetaClp: Long = 0L,
    val ingresosTransferenciaClp: Long = 0L,
    val egresosClp: Long = 0L,
    val arqueoRealClp: Long = 0L,
    val diferenciaClp: Long = 0L,
    val estado: String = "ABIERTA",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val saldoEsperadoEfectivoClp: Long
        get() = montoInicialClp + ingresosEfectivoClp - egresosClp
    val totalVentasSesionClp: Long
        get() = ingresosEfectivoClp + ingresosTarjetaClp + ingresosTransferenciaClp
}

@Keep
@IgnoreExtraProperties
data class FinanceEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val concepto: String = "",
    val categoria: String = "Operación",
    val tipo: String = "GASTO",
    val montoClp: Long = 0L,
    val medioPago: String = "TRANSFERENCIA",
    val branchId: String = "",
    val comprobante: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombre: String = "",
    val email: String = "",
    val rol: String = AzahRole.VENDEDOR.name,
    val branchId: String = "",
    val activo: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorNombre: String = "",
    val actorRol: String = "",
    val modulo: String = "",
    val accion: String = "",
    val detalle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val razonSocial: String = "AZAH Tiendas por Departamento SpA",
    val rutEmpresa: String = "77.450.210-4",
    val giro: String = "Comercio al por menor en tiendas por departamento",
    val ivaPct: Int = 19,
    val moneda: String = "CLP",
    val notificacionesStockBajo: Boolean = true,
    val notificacionesPedidos: Boolean = true,
    val offlinePosSync: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val product: Product,
    val cantidad: Int = 1
) {
    val subtotalClp: Long get() = product.precioFinalClp * cantidad
}
