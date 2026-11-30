CREATE DATABASE IF NOT EXISTS mediciones_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE mediciones_db;

CREATE TABLE IF NOT EXISTS granjas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_granjas_codigo (codigo)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS puntos_medicion (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    granja_id BIGINT UNSIGNED NOT NULL,
    codigo VARCHAR(30) NOT NULL,
    galpon VARCHAR(80) NOT NULL,
    ubicacion VARCHAR(160) NOT NULL,
    tipo VARCHAR(40) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_puntos_codigo (codigo),
    KEY idx_puntos_granja (granja_id),
    CONSTRAINT fk_puntos_granja
        FOREIGN KEY (granja_id) REFERENCES granjas (id)
) ENGINE=InnoDB;

INSERT INTO granjas (id, codigo, nombre) VALUES
    (1, 'G1', 'Granja El Roble'),
    (2, 'G2', 'Granja Los Aromos'),
    (3, 'G3', 'Granja La Esperanza')
ON DUPLICATE KEY UPDATE nombre = VALUES(nombre);

INSERT INTO puntos_medicion (id, granja_id, codigo, galpon, ubicacion, tipo) VALUES
    (1, 1, 'A-1', 'Galpón A', 'Bebedero Galpón A-1', 'BEBEDERO'),
    (2, 1, 'A-2', 'Galpón A', 'Bebedero Galpón A-2', 'BEBEDERO'),
    (3, 1, 'G1-EST', 'Galpón A', 'Estanque Principal G1', 'ESTANQUE'),
    (4, 1, 'G1-LIN', 'Galpón A', 'Línea Distribución G1', 'DISTRIBUCION'),
    (5, 2, 'B-1', 'Galpón B', 'Bebedero Galpón B-1', 'BEBEDERO'),
    (6, 2, 'B-2', 'Galpón B', 'Bebedero Galpón B-2', 'BEBEDERO'),
    (7, 2, 'G2-EST', 'Galpón B', 'Estanque Principal G2', 'ESTANQUE'),
    (8, 2, 'G2-LIN', 'Galpón B', 'Línea Distribución G2', 'DISTRIBUCION'),
    (9, 3, 'C-1', 'Galpón C', 'Bebedero Galpón C-1', 'BEBEDERO'),
    (10, 3, 'C-2', 'Galpón C', 'Bebedero Galpón C-2', 'BEBEDERO'),
    (11, 3, 'G3-EST', 'Galpón C', 'Estanque Principal G3', 'ESTANQUE'),
    (12, 3, 'G3-LIN', 'Galpón C', 'Línea Distribución G3', 'DISTRIBUCION')
ON DUPLICATE KEY UPDATE ubicacion = VALUES(ubicacion);

CREATE TABLE IF NOT EXISTS mediciones (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    punto_id BIGINT UNSIGNED NOT NULL COMMENT 'ID del microservicio de Granjas y Puntos',
    registrado_por_user_id BIGINT UNSIGNED NOT NULL COMMENT 'ID del microservicio de Usuarios y Acceso',
    cloro_libre DECIMAL(8, 2) NOT NULL,
    ph DECIMAL(5, 2) NOT NULL,
    temperatura DECIMAL(6, 2) NOT NULL,
    turbidez DECIMAL(8, 3) NOT NULL DEFAULT 0.000,
    fecha_hora DATETIME(3) NOT NULL,
    estado ENUM('NORMAL', 'ADVERTENCIA', 'CRITICO') NOT NULL,
    observaciones TEXT NOT NULL,
    evidencia_uri VARCHAR(2048) NULL,
    client_request_id VARCHAR(36) NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mediciones_client_request_id (client_request_id),
    KEY idx_mediciones_punto_fecha (punto_id, fecha_hora),
    KEY idx_mediciones_usuario_fecha (registrado_por_user_id, fecha_hora),
    KEY idx_mediciones_estado_fecha (estado, fecha_hora)
) ENGINE=InnoDB;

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
    KEY idx_alertas_punto_estado_fecha (punto_id, estado, fecha_hora),
    CONSTRAINT fk_alertas_medicion FOREIGN KEY (medicion_id) REFERENCES mediciones (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS acciones_correctivas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    alerta_id BIGINT UNSIGNED NOT NULL,
    medicion_id BIGINT UNSIGNED NOT NULL,
    responsable_user_id BIGINT UNSIGNED NOT NULL,
    descripcion TEXT NOT NULL,
    registrada_en DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_acciones_alerta_fecha (alerta_id, registrada_en),
    CONSTRAINT fk_acciones_alerta FOREIGN KEY (alerta_id) REFERENCES alertas (id),
    CONSTRAINT fk_acciones_medicion FOREIGN KEY (medicion_id) REFERENCES mediciones (id)
) ENGINE=InnoDB;
