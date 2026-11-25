ALTER TABLE registros_facturacion
    ADD COLUMN subsanacion VARCHAR(1) NULL
        AFTER tipo_registro,
    ADD COLUMN rechazo_previo VARCHAR(1) NULL
        AFTER subsanacion;

ALTER TABLE registros_facturacion
    ADD CONSTRAINT chk_reg_fact_subsanacion
        CHECK (
            subsanacion IS NULL
            OR subsanacion IN ('S', 'N')
        ),
    ADD CONSTRAINT chk_reg_fact_rechazo_previo
        CHECK (
            rechazo_previo IS NULL
            OR rechazo_previo IN ('N', 'S', 'X')
        );