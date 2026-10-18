ALTER TABLE productos
    ADD COLUMN porcentaje_recargo_equivalencia DECIMAL(5,2) NULL
        AFTER porcentaje_impuesto;

ALTER TABLE productos
    ADD CONSTRAINT chk_productos_recargo_equivalencia
        CHECK (
            porcentaje_recargo_equivalencia IS NULL
            OR (
                tipo_impuesto = 'IVA'
                AND tratamiento_fiscal = 'S1'
                AND porcentaje_recargo_equivalencia >= 0
                AND porcentaje_recargo_equivalencia <= 100
            )
        );

ALTER TABLE factura_lineas
    ADD COLUMN porcentaje_recargo_equivalencia DECIMAL(5,2) NULL
        AFTER porcentaje_impuesto,
    ADD COLUMN cuota_recargo_equivalencia DECIMAL(15,2) NULL
        AFTER cuota_impuesto;

ALTER TABLE factura_lineas
    ADD CONSTRAINT chk_factura_lineas_recargo_equivalencia
        CHECK (
            porcentaje_recargo_equivalencia IS NULL
            OR (
                tipo_impuesto = 'IVA'
                AND tratamiento_fiscal = 'S1'
                AND porcentaje_recargo_equivalencia >= 0
                AND porcentaje_recargo_equivalencia <= 100
                AND cuota_recargo_equivalencia IS NOT NULL
            )
        );

ALTER TABLE factura_lineas
    ADD CONSTRAINT chk_factura_lineas_cuota_recargo_sin_tipo
        CHECK (
            porcentaje_recargo_equivalencia IS NOT NULL
            OR cuota_recargo_equivalencia IS NULL
        );
