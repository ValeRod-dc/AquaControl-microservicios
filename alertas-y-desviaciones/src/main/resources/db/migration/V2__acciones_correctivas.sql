CREATE TABLE IF NOT EXISTS acciones_correctivas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    alerta_id BIGINT UNSIGNED NOT NULL,
    medicion_id BIGINT UNSIGNED NOT NULL,
    responsable_user_id BIGINT UNSIGNED NOT NULL,
    descripcion TEXT NOT NULL,
    registrada_en DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_acciones_alerta_fecha (alerta_id, registrada_en),
    CONSTRAINT fk_acciones_alerta
        FOREIGN KEY (alerta_id) REFERENCES alertas (id)
) ENGINE=InnoDB;
