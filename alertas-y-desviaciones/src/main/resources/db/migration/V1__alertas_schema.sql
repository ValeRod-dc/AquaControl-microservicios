CREATE TABLE IF NOT EXISTS alertas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    medicion_id BIGINT UNSIGNED NOT NULL,
    punto_id BIGINT UNSIGNED NOT NULL,
    registrada_por_user_id BIGINT UNSIGNED NOT NULL,
    severidad VARCHAR(16) NOT NULL,
    tipo VARCHAR(32) NOT NULL,
    estado VARCHAR(16) NOT NULL DEFAULT 'ABIERTA',
    fecha_hora DATETIME(3) NOT NULL,
    cerrada_en TIMESTAMP NULL,
    cerrada_por_user_id BIGINT UNSIGNED NULL,
    medicion_verificacion_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (id),
    KEY idx_alertas_punto_estado_fecha (punto_id, estado, fecha_hora)
) ENGINE=InnoDB;
