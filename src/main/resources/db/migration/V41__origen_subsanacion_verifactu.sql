ALTER TABLE registros_facturacion
    ADD COLUMN origen_subsanacion_id BIGINT NULL
        AFTER rechazo_previo;

ALTER TABLE registros_facturacion
    ADD CONSTRAINT uk_reg_fact_origen_subsanacion
        UNIQUE (origen_subsanacion_id),
    ADD CONSTRAINT fk_reg_fact_origen_subsanacion
        FOREIGN KEY (origen_subsanacion_id)
        REFERENCES registros_facturacion (id)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT;