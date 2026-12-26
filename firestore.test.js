const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_01";
const BOB_UID = "bob_seller_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any AZAH collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/products`).doc("prod_1").set({
      userId: ALICE_UID,
      sku: "AZ-001",
      codigoBarras: "7801234567890",
      nombre: "Chaqueta Urbana",
      marca: "AZAH Studio",
      categoria: "Vestuario",
      subcategoria: "Abrigos",
      precioCompra: 25000,
      precioVenta: 49990,
      descuentoPct: 10,
      stockActual: 15,
      stockMinimo: 5,
      tallas: "S,M,L",
      colores: "Negro,Verde",
      branchId: "branch_1",
      fotoUri: "",
      estado: "ACTIVO",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner can create and update product, and invalid/ghost payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_1").set({
      userId: ALICE_UID,
      sku: "AZ-001",
      codigoBarras: "7801234567890",
      nombre: "Chaqueta Urbana",
      marca: "AZAH Studio",
      categoria: "Vestuario",
      subcategoria: "Abrigos",
      precioCompra: 25000,
      precioVenta: 49990,
      descuentoPct: 10,
      stockActual: 15,
      stockMinimo: 5,
      tallas: "S,M,L",
      colores: "Negro",
      branchId: "branch_1",
      fotoUri: "",
      estado: "ACTIVO",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_1").update({
      stockActual: 12,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject changing immutable createdAt
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' ghost field on create
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_2").set({
      id: "prod_2",
      userId: ALICE_UID,
      sku: "AZ-002",
      codigoBarras: "",
      nombre: "Polera",
      marca: "AZAH",
      categoria: "Vestuario",
      subcategoria: "Poleras",
      precioCompra: 5000,
      precioVenta: 12990,
      descuentoPct: 0,
      stockActual: 20,
      stockMinimo: 5,
      tallas: "M",
      colores: "Blanco",
      branchId: "branch_1",
      fotoUri: "",
      estado: "ACTIVO",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/branches`).doc("branch_future").set({
      userId: ALICE_UID,
      nombre: "Sucursal Costanera",
      ciudad: "Santiago",
      comuna: "Providencia",
      direccion: "Av. Andrés Bello 2425",
      latitud: -33.4172,
      longitud: -70.6063,
      bodegaPrincipal: true,
      activa: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/branches`).doc("branch_main").set({
      userId: ALICE_UID,
      nombre: "Casa Matriz AZAH",
      ciudad: "Santiago",
      comuna: "Las Condes",
      direccion: "Av. Kennedy 9001",
      latitud: -33.3905,
      longitud: -70.5471,
      bodegaPrincipal: true,
      activa: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/branches`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/branches`).doc("branch_main").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/branches`).doc("branch_main").update({
      nombre: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Terminal state locking: closed cash session, voided sale, and immutable audit logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  // CashSession open -> close -> lock
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cashSessions`).doc("caja_1").set({
      userId: ALICE_UID,
      branchId: "branch_main",
      branchNombre: "Casa Matriz AZAH",
      cajeroNombre: "Camila Rojas",
      montoInicialClp: 50000,
      ingresosEfectivoClp: 100000,
      ingresosTarjetaClp: 200000,
      ingresosTransferenciaClp: 0,
      egresosClp: 10000,
      arqueoRealClp: 140000,
      diferenciaClp: 0,
      estado: "ABIERTA",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cashSessions`).doc("caja_1").update({
      estado: "CERRADA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot reopen or edit closed session
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cashSessions`).doc("caja_1").update({
      estado: "ABIERTA",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Sale create -> annul -> lock
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/sales`).doc("sale_1").set({
      userId: ALICE_UID,
      folio: "BOL-000101",
      branchId: "branch_main",
      branchNombre: "Casa Matriz AZAH",
      vendedorNombre: "Camila Rojas",
      clienteId: "",
      clienteNombre: "Público General",
      itemsResumen: "1x Chaqueta Urbana",
      itemsCount: 1,
      subtotalNeto: 42008,
      ivaMonto: 7982,
      ivaPct: 19,
      descuentoTotal: 0,
      totalClp: 49990,
      medioPago: "DEBITO",
      estado: "COMPLETADA",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/sales`).doc("sale_1").update({
      estado: "ANULADA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/sales`).doc("sale_1").update({
      estado: "COMPLETADA",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Audit logs are append-only
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/auditLogs`).doc("log_1").set({
      userId: ALICE_UID,
      actorNombre: "Admin",
      actorRol: "ADMINISTRADOR",
      modulo: "POS",
      accion: "ANULAR_VENTA",
      detalle: "Folio BOL-000101 anulado",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/auditLogs`).doc("log_1").update({
      detalle: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/auditLogs`).doc("log_1").delete()
  );
});

test("Orders, Customers, Suppliers, Expenses, Staff, StoreConfig CRUD parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).doc("ord_1").set({
      userId: ALICE_UID,
      numeroPedido: "PED-1001",
      clienteId: "cust_1",
      clienteNombre: "Javiera Muñoz",
      clienteTelefono: "+56981234567",
      tipoEntrega: "DOMICILIO",
      direccion: "Av. Providencia 1850",
      comuna: "Providencia",
      latitud: -33.4258,
      longitud: -70.6139,
      branchId: "branch_main",
      itemsResumen: "2x Zapatilla Running",
      totalClp: 89990,
      estado: "RECIBIDO",
      repartidor: "Carlos Pérez",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).doc("ord_1").update({
      estado: "ENVIADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/customers`).doc("cust_1").set({
      userId: ALICE_UID,
      nombre: "Javiera Muñoz",
      rut: "18.456.789-2",
      email: "javiera@correo.cl",
      telefono: "+56981234567",
      direccion: "Av. Providencia 1850",
      comuna: "Providencia",
      preferencias: "Vestuario mujer, talla M",
      reclamosCount: 0,
      ultimoReclamo: "",
      totalComprasClp: 89990,
      cantidadCompras: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/suppliers`).doc("sup_1").set({
      userId: ALICE_UID,
      razonSocial: "Textiles Cordillera SpA",
      rut: "76.123.456-8",
      contacto: "Rodrigo Silva",
      telefono: "+56223456789",
      email: "ventas@cordillera.cl",
      categoria: "Vestuario",
      cuentaPendienteClp: 450000,
      ultimaOrdenEstado: "ORDEN_EMITIDA",
      ultimaOrdenTotalClp: 450000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").set({
      userId: ALICE_UID,
      concepto: "Arriendo bodega central",
      categoria: "Operación",
      tipo: "GASTO",
      montoClp: 850000,
      medioPago: "TRANSFERENCIA",
      branchId: "branch_main",
      comprobante: "FAC-9821",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/staff`).doc("staff_1").set({
      userId: ALICE_UID,
      nombre: "Mateo Valdés",
      email: "mateo@azah.cl",
      rol: "SUPERVISOR",
      branchId: "branch_main",
      activo: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/storeConfig`).doc("default").set({
      userId: ALICE_UID,
      razonSocial: "AZAH Tiendas por Departamento SpA",
      rutEmpresa: "77.450.210-4",
      giro: "Comercio al por menor en tiendas por departamento",
      ivaPct: 19,
      moneda: "CLP",
      notificacionesStockBajo: true,
      notificacionesPedidos: true,
      offlinePosSync: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
