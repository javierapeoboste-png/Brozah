# AZAH ADMIN — Sistema Integral de Gestión Comercial (Android)

Aplicación Android nativa en **Kotlin + Jetpack Compose + Material 3**, conectada a **Firebase Firestore** y **Google Sign-In (Jetpack Credential Manager)**, diseñada con la identidad oficial de **AZAH** en español, moneda chilena **CLP** y formato de fecha chileno (`dd/MM/yyyy`).

## Módulos Implementados
- **Dashboard**: Ventas del día y del mes en CLP, ganancias netas, pedidos pendientes, gráfico de rendimiento, productos más vendidos y alertas de stock bajo.
- **Productos**: CRUD completo con fotografía (Android Photo Picker), SKU, código de barras EAN-13, categorías/subcategorías, precios compra/venta, descuentos, tallas y colores.
- **Inventario**: Entradas, salidas, transferencias entre sucursales, ajustes, pérdidas/daños, inventario valorizado y gestión de sucursales/bodegas.
- **Punto de Venta POS**: Escáner de códigos con cámara (CameraX + ZXing), carrito, descuentos autorizados por rol, IVA configurable, medios de pago, modo offline con sincronización y **emisión de boletas en PDF / impresión con el logo AZAH y QR**.
- **Pedidos Online y Mapa de Entregas**: Flujo completo (`RECIBIDO` → `CONFIRMADO` → `PREPARANDO` → `ENVIADO` → `ENTREGADO` / `CANCELADO`), retiro en tienda y **mapa interactivo de despachos a domicilio** con rutas y apertura en GPS.
- **Clientes y Proveedores**: Fichas, preferencias, reclamos, órdenes de compra y cuentas pendientes.
- **Caja y Finanzas**: Apertura, arqueo y cierre de caja, ingresos, gastos y control por rol.
- **Personal, Roles y Auditoría**: 6 roles (`Administrador`, `Gerente`, `Supervisor`, `Vendedor`, `Bodeguero`, `Cajero`) y registro inmutable de auditoría.
- **Reportes y Configuración**: Exportación real a **PDF con logo AZAH** y **Excel (`.csv` UTF-8)**, modo claro/oscuro y parámetros de tienda.

## Compilación Android (APK / AAB) y GitHub
1. Sube el proyecto a tu repositorio GitHub (`git init && git add . && git commit -m "AZAH Admin"`).
2. Configura Firebase en AI Studio o vincula tu `app/google-services.json` y despliega `firestore.rules`.
3. Para compilar APK de pruebas: `./gradlew :app:assembleDebug`
4. Para compilar AAB para Google Play: `./gradlew :app:bundleRelease`
