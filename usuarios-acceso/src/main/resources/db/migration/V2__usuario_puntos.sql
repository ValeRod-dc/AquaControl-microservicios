CREATE TABLE IF NOT EXISTS usuario_puntos (
    usuario_id BIGINT UNSIGNED NOT NULL,
    punto_id BIGINT UNSIGNED NOT NULL,
    asignado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (usuario_id, punto_id),
    CONSTRAINT fk_usuario_puntos_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
        ON DELETE CASCADE
) ENGINE=InnoDB;
