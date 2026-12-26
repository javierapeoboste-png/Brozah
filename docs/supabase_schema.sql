-- AZAH ADMIN - Esquema SQL Completo (PostgreSQL / Supabase) con RLS
-- Incluye tablas relacionales, índices y políticas Row Level Security (RLS)

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS public.roles (
  id TEXT PRIMARY KEY,
  nombre TEXT NOT NULL UNIQUE,
  descripcion TEXT NOT NULL
);

INSERT INTO public.roles (id, nombre, descripcion) VALUES
  ('ADMINISTRADOR', 'Administrador', 'Control total del sistema'),
  ('GERENTE', 'Gerente', 'Gestión comercial y reportes'),
  ('SUPERVISOR', 'Supervisor', 'Autorizaciones, anulaciones y arqueos'),
  ('VENDEDOR', 'Vendedor', 'Terminal POS, clientes y pedidos'),
  ('BODEGUERO', 'Bodeguero', 'Inventario, mermas y recepción'),
  ('CAJERO', 'Cajero', 'POS, boletas y caja')
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.sucursales (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_uid UUID NOT NULL,
  nombre TEXT NOT NULL,
  ciudad TEXT NOT NULL DEFAULT 'Santiago',
  comuna TEXT NOT NULL,
  direccion TEXT NOT NULL,
  latitud DOUBLE PRECISION NOT NULL,
  longitud DOUBLE PRECISION NOT NULL,
  bodega_principal BOOLEAN NOT NULL DEFAULT FALSE,
  activa BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.productos (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_uid UUID NOT NULL,
  branch_id UUID REFERENCES public.sucursales(id) ON DELETE SET NULL,
  sku TEXT NOT NULL,
  codigo_barras TEXT,
  nombre TEXT NOT NULL,
  marca TEXT,
  categoria TEXT NOT NULL,
  subcategoria TEXT,
  precio_compra BIGINT NOT NULL CHECK (precio_compra >= 0),
  precio_venta BIGINT NOT NULL CHECK (precio_venta >= 0),
  descuento_pct INT NOT NULL DEFAULT 0 CHECK (descuento_pct BETWEEN 0 AND 90),
  stock_actual INT NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
  stock_minimo INT NOT NULL DEFAULT 5 CHECK (stock_minimo >= 0),
  tallas TEXT,
  colores TEXT,
  estado TEXT NOT NULL DEFAULT 'ACTIVO',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.ventas (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_uid UUID NOT NULL,
  branch_id UUID REFERENCES public.sucursales(id),
  folio TEXT NOT NULL,
  vendedor_nombre TEXT NOT NULL,
  cliente_nombre TEXT NOT NULL DEFAULT 'Público General',
  subtotal_neto BIGINT NOT NULL,
  iva_monto BIGINT NOT NULL,
  iva_pct INT NOT NULL DEFAULT 19,
  descuento_total BIGINT NOT NULL DEFAULT 0,
  total_clp BIGINT NOT NULL,
  medio_pago TEXT NOT NULL,
  estado TEXT NOT NULL DEFAULT 'COMPLETADA',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.pedidos (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_uid UUID NOT NULL,
  branch_id UUID REFERENCES public.sucursales(id),
  numero_pedido TEXT NOT NULL,
  cliente_nombre TEXT NOT NULL,
  cliente_telefono TEXT,
  tipo_entrega TEXT NOT NULL CHECK (tipo_entrega IN ('DOMICILIO', 'RETIRO_TIENDA')),
  direccion TEXT NOT NULL,
  comuna TEXT NOT NULL,
  latitud DOUBLE PRECISION NOT NULL,
  longitud DOUBLE PRECISION NOT NULL,
  total_clp BIGINT NOT NULL,
  estado TEXT NOT NULL DEFAULT 'RECIBIDO',
  repartidor TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.sucursales ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.productos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ventas ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pedidos ENABLE ROW LEVEL SECURITY;

CREATE POLICY "owner_all_sucursales" ON public.sucursales
  FOR ALL USING (auth.uid() = owner_uid) WITH CHECK (auth.uid() = owner_uid);
CREATE POLICY "owner_all_productos" ON public.productos
  FOR ALL USING (auth.uid() = owner_uid) WITH CHECK (auth.uid() = owner_uid);
CREATE POLICY "owner_all_ventas" ON public.ventas
  FOR ALL USING (auth.uid() = owner_uid) WITH CHECK (auth.uid() = owner_uid);
CREATE POLICY "owner_all_pedidos" ON public.pedidos
  FOR ALL USING (auth.uid() = owner_uid) WITH CHECK (auth.uid() = owner_uid);

CREATE INDEX IF NOT EXISTS idx_productos_sku ON public.productos(sku);
CREATE INDEX IF NOT EXISTS idx_ventas_folio ON public.ventas(folio);
CREATE INDEX IF NOT EXISTS idx_pedidos_estado ON public.pedidos(estado);
