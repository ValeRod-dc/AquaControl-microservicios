ALTER TABLE alertas
    ADD CONSTRAINT uk_alertas_medicion UNIQUE (medicion_id);
