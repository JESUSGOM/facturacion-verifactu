ALTER TABLE productos
    ADD COLUMN tratamiento_fiscal VARCHAR(2) NULL
        AFTER tipo_impuesto;

UPDATE productos
SET tratamiento_fiscal = 'S1'
WHERE tratamiento_fiscal IS NULL;

ALTER TABLE productos
    MODIFY COLUMN tratamiento_fiscal VARCHAR(2) NOT NULL;

ALTER TABLE productos
    ADD CONSTRAINT chk_productos_tratamiento_fiscal
        CHECK (tratamiento_fiscal IN (
            'S1', 'N1', 'N2',
            'E1', 'E2', 'E3', 'E4',
            'E5', 'E6', 'E7', 'E8'
        ));

ALTER TABLE factura_lineas
    ADD COLUMN tratamiento_fiscal VARCHAR(2) NULL
        AFTER tipo_impuesto;

UPDATE factura_lineas
SET tratamiento_fiscal = 'S1'
WHERE tratamiento_fiscal IS NULL;

ALTER TABLE factura_lineas
    MODIFY COLUMN tratamiento_fiscal VARCHAR(2) NOT NULL;

ALTER TABLE factura_lineas
    ADD CONSTRAINT chk_factura_lineas_tratamiento_fiscal
        CHECK (tratamiento_fiscal IN (
            'S1', 'N1', 'N2',
            'E1', 'E2', 'E3', 'E4',
            'E5', 'E6', 'E7', 'E8'
        ));

ALTER TABLE productos
    ADD CONSTRAINT chk_productos_tratamiento_porcentaje
        CHECK (
            tratamiento_fiscal = 'S1'
            OR porcentaje_impuesto = 0
        );

ALTER TABLE factura_lineas
    ADD CONSTRAINT chk_factura_lineas_tratamiento_porcentaje
        CHECK (
            tratamiento_fiscal = 'S1'
            OR porcentaje_impuesto = 0
        );
