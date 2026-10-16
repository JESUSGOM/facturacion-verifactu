ALTER TABLE productos
    ADD COLUMN clave_regimen VARCHAR(2) NULL
        AFTER tratamiento_fiscal;

UPDATE productos
SET clave_regimen = CASE
    WHEN tipo_impuesto = 'IPSI' THEN NULL
    ELSE '01'
END;

ALTER TABLE productos
    ADD CONSTRAINT chk_productos_clave_regimen_valor
        CHECK (
            clave_regimen IS NULL
            OR clave_regimen IN (
                '01','02','03','04','05','06','07','08','09','10','11',
                '14','15','17','18','19','20','21'
            )
        );

ALTER TABLE productos
    ADD CONSTRAINT chk_productos_clave_regimen_impuesto
        CHECK (
            (tipo_impuesto = 'IPSI' AND clave_regimen IS NULL)
            OR
            (tipo_impuesto IN ('IVA','IGIC') AND clave_regimen IS NOT NULL)
        );

ALTER TABLE factura_lineas
    ADD COLUMN clave_regimen VARCHAR(2) NULL
        AFTER tratamiento_fiscal;

UPDATE factura_lineas
SET clave_regimen = CASE
    WHEN tipo_impuesto = 'IPSI' THEN NULL
    ELSE '01'
END;

ALTER TABLE factura_lineas
    ADD CONSTRAINT chk_factura_lineas_clave_regimen_valor
        CHECK (
            clave_regimen IS NULL
            OR clave_regimen IN (
                '01','02','03','04','05','06','07','08','09','10','11',
                '14','15','17','18','19','20','21'
            )
        );

ALTER TABLE factura_lineas
    ADD CONSTRAINT chk_factura_lineas_clave_regimen_impuesto
        CHECK (
            (tipo_impuesto = 'IPSI' AND clave_regimen IS NULL)
            OR
            (tipo_impuesto IN ('IVA','IGIC') AND clave_regimen IS NOT NULL)
        );
