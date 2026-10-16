ALTER TABLE productos
    DROP CHECK chk_productos_tratamiento_fiscal;

ALTER TABLE productos
    ADD CONSTRAINT chk_productos_tratamiento_fiscal
        CHECK (tratamiento_fiscal IN (
            'S1', 'S2', 'N1', 'N2',
            'E1', 'E2', 'E3', 'E4',
            'E5', 'E6', 'E7', 'E8'
        ));

ALTER TABLE factura_lineas
    DROP CHECK chk_factura_lineas_tratamiento_fiscal;

ALTER TABLE factura_lineas
    ADD CONSTRAINT chk_factura_lineas_tratamiento_fiscal
        CHECK (tratamiento_fiscal IN (
            'S1', 'S2', 'N1', 'N2',
            'E1', 'E2', 'E3', 'E4',
            'E5', 'E6', 'E7', 'E8'
        ));
