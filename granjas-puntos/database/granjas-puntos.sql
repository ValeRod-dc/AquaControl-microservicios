CREATE DATABASE IF NOT EXISTS granjas_puntos_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE granjas_puntos_db;

CREATE TABLE IF NOT EXISTS granjas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    ubicacion VARCHAR(120) NOT NULL,
    latitud DECIMAL(9, 6) NULL,
    longitud DECIMAL(9, 6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_granjas_codigo (codigo)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS puntos_medicion (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    granja_id BIGINT UNSIGNED NOT NULL,
    codigo VARCHAR(30) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    galpon VARCHAR(80) NOT NULL,
    tipo VARCHAR(40) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_puntos_codigo (codigo),
    KEY idx_puntos_granja (granja_id),
    CONSTRAINT fk_puntos_granja
        FOREIGN KEY (granja_id) REFERENCES granjas (id)
) ENGINE=InnoDB;

INSERT INTO granjas (id, codigo, nombre, ubicacion, latitud, longitud) VALUES
    (1, 'G1', 'Granja El Roble', 'Melipilla', -33.684300, -71.216100),
    (2, 'G2', 'Granja Los Aromos', 'San Antonio', -33.594600, -71.614400),
    (3, 'G3', 'Granja La Esperanza', 'Talagante', -33.663400, -71.663700)
ON DUPLICATE KEY UPDATE nombre = VALUES(nombre);

INSERT INTO puntos_medicion (id, granja_id, codigo, nombre, galpon, tipo) VALUES
    (1, 1, 'A-1', 'Bebedero Galpón A-1', 'Galpón A', 'BEBEDERO'),
    (2, 1, 'A-2', 'Bebedero Galpón A-2', 'Galpón A', 'BEBEDERO'),
    (3, 1, 'G1-EST', 'Estanque Principal G1', 'Galpón A', 'ESTANQUE'),
    (4, 1, 'G1-LIN', 'Línea Distribución G1', 'Galpón A', 'DISTRIBUCION'),
    (5, 2, 'B-1', 'Bebedero Galpón B-1', 'Galpón B', 'BEBEDERO'),
    (6, 2, 'B-2', 'Bebedero Galpón B-2', 'Galpón B', 'BEBEDERO'),
    (7, 2, 'G2-EST', 'Estanque Principal G2', 'Galpón B', 'ESTANQUE'),
    (8, 2, 'G2-LIN', 'Línea Distribución G2', 'Galpón B', 'DISTRIBUCION'),
    (9, 3, 'C-1', 'Bebedero Galpón C-1', 'Galpón C', 'BEBEDERO'),
    (10, 3, 'C-2', 'Bebedero Galpón C-2', 'Galpón C', 'BEBEDERO'),
    (11, 3, 'G3-EST', 'Estanque Principal G3', 'Galpón C', 'ESTANQUE'),
    (12, 3, 'G3-LIN', 'Línea Distribución G3', 'Galpón C', 'DISTRIBUCION')
ON DUPLICATE KEY UPDATE nombre = VALUES(nombre);
