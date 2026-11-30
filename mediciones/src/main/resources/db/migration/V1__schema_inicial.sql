CREATE TABLE mediciones (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    punto_id BIGINT UNSIGNED NOT NULL COMMENT 'ID del microservicio de Granjas y Puntos',
    registrado_por_user_id BIGINT UNSIGNED NOT NULL COMMENT 'ID del microservicio de Usuarios y Acceso',
    cloro_libre DECIMAL(8, 3) NOT NULL,
    ph DECIMAL(5, 2) NOT NULL,
    temperatura DECIMAL(6, 2) NOT NULL,
    turbidez DECIMAL(8, 3) NOT NULL DEFAULT 0.000,
    fecha_hora DATETIME(3) NOT NULL,
    estado ENUM('NORMAL', 'ADVERTENCIA', 'CRITICO') NOT NULL,
    observaciones TEXT NOT NULL,
    evidencia_uri VARCHAR(2048) NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_mediciones_punto_fecha (punto_id, fecha_hora),
    KEY idx_mediciones_usuario_fecha (registrado_por_user_id, fecha_hora),
    KEY idx_mediciones_estado_fecha (estado, fecha_hora)
) ENGINE=InnoDB;
