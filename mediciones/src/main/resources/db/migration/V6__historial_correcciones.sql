CREATE TABLE medicion_correcciones (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    medicion_id BIGINT UNSIGNED NOT NULL,
    corregido_por_user_id BIGINT UNSIGNED NOT NULL,
    corregido_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cloro_libre_anterior DECIMAL(8, 2) NOT NULL,
    cloro_libre_nuevo DECIMAL(8, 2) NOT NULL,
    ph_anterior DECIMAL(5, 2) NOT NULL,
    ph_nuevo DECIMAL(5, 2) NOT NULL,
    temperatura_anterior DECIMAL(6, 2) NULL,
    temperatura_nueva DECIMAL(6, 2) NULL,
    turbidez_anterior DECIMAL(8, 3) NULL,
    turbidez_nueva DECIMAL(8, 3) NULL,
    estado_anterior VARCHAR(16) NOT NULL,
    estado_nuevo VARCHAR(16) NOT NULL,
    observaciones_anteriores TEXT NOT NULL,
    observaciones_nuevas TEXT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_medicion_correcciones_medicion_fecha (medicion_id, corregido_en, id),
    CONSTRAINT fk_medicion_correcciones_medicion
        FOREIGN KEY (medicion_id) REFERENCES mediciones (id)
        ON DELETE RESTRICT
) ENGINE=InnoDB;
