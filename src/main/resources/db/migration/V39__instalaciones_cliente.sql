CREATE TABLE instalaciones_cliente (
    id BIGINT NOT NULL AUTO_INCREMENT,
    uuid VARCHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    empresa_id BIGINT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    fecha_ultimo_acceso TIMESTAMP(6) NULL,

    CONSTRAINT pk_instalaciones_cliente
        PRIMARY KEY (id),

    CONSTRAINT uk_instalaciones_cliente_uuid
        UNIQUE (uuid),

    CONSTRAINT uk_instalaciones_cliente_token_hash
        UNIQUE (token_hash),

    CONSTRAINT fk_instalaciones_cliente_empresa
        FOREIGN KEY (empresa_id)
            REFERENCES empresas(id)
);

CREATE INDEX idx_instalaciones_cliente_empresa
    ON instalaciones_cliente (empresa_id);

CREATE INDEX idx_instalaciones_cliente_activa
    ON instalaciones_cliente (activa);