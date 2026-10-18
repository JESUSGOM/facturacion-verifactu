-- ============================================================
-- V38 - Rectificativas con recargo de equivalencia
--
-- Añade el snapshot de la cuota de recargo rectificada para
-- rectificativas por sustitucion y lo conserva tambien en el
-- registro VERI*FACTU inmutable.
-- ============================================================

ALTER TABLE facturas
    ADD COLUMN cuota_recargo_rectificada DECIMAL(15,2) NULL
        AFTER cuota_rectificada;

ALTER TABLE registros_facturacion
    ADD COLUMN cuota_recargo_rectificada DECIMAL(15,2) NULL
        AFTER cuota_rectificada;

ALTER TABLE facturas
    DROP CHECK chk_facturas_datos_rectificacion;

ALTER TABLE facturas
    ADD CONSTRAINT chk_facturas_datos_rectificacion
        CHECK (
            (
                tipo_factura IN ('F1','F2','F3')
                    AND tipo_rectificativa IS NULL
                    AND motivo_rectificacion IS NULL
                    AND base_rectificada IS NULL
                    AND cuota_rectificada IS NULL
                    AND cuota_recargo_rectificada IS NULL
                )
                OR
            (
                tipo_factura IN ('R1','R2','R3','R4','R5')
                    AND tipo_rectificativa = 'I'
                    AND motivo_rectificacion IS NOT NULL
                    AND base_rectificada IS NULL
                    AND cuota_rectificada IS NULL
                    AND cuota_recargo_rectificada IS NULL
                )
                OR
            (
                tipo_factura IN ('R1','R2','R3','R4','R5')
                    AND tipo_rectificativa = 'S'
                    AND motivo_rectificacion IS NOT NULL
                    AND base_rectificada IS NOT NULL
                    AND cuota_rectificada IS NOT NULL
                    AND (
                        cuota_recargo_rectificada IS NULL
                        OR cuota_recargo_rectificada >= 0
                    )
                )
            );

ALTER TABLE registros_facturacion
    ADD CONSTRAINT chk_reg_fact_recargo_rectificado
        CHECK (
            (
                tipo_rectificativa = 'S'
                AND (
                    cuota_recargo_rectificada IS NULL
                    OR cuota_recargo_rectificada >= 0
                )
            )
            OR
            (
                (tipo_rectificativa IS NULL OR tipo_rectificativa = 'I')
                AND cuota_recargo_rectificada IS NULL
            )
        );
