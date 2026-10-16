-- ============================================================
-- V33 - Destinatarios extranjeros mediante IDOtro
--
-- Conserva en Cliente y Factura los datos necesarios para
-- construir el bloque IDOtro de VERI*FACTU sin depender de
-- modificaciones posteriores del cliente.
-- ============================================================

ALTER TABLE clientes
    ADD COLUMN tipo_identificacion_fiscal VARCHAR(2) NULL,
    ADD COLUMN id_otro VARCHAR(20) NULL;

ALTER TABLE facturas
    ADD COLUMN cliente_tipo_identificacion_fiscal VARCHAR(2) NULL,
    ADD COLUMN cliente_id_otro VARCHAR(20) NULL;
